package com.shebaledger.core.service;

import com.shebaledger.core.dto.request.InitializeDepositRequest;
import com.shebaledger.core.dto.request.LoanDisbursementRequest;
import com.shebaledger.core.dto.response.PaymentInitResponse;
import com.shebaledger.core.entity.Loan;
import com.shebaledger.core.entity.Member;
import com.shebaledger.core.entity.Transaction;
import com.shebaledger.core.entity.VSLAGroup;
import com.shebaledger.core.integration.payment.PaymentGateway;
import com.shebaledger.core.repository.LoanRepository;
import com.shebaledger.core.repository.MemberRepository;
import com.shebaledger.core.repository.TransactionRepository;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.EnumSet;
import java.util.UUID;

/**
 * Orchestrates Chapa-backed money movement on top of {@link PaymentGateway}:
 *  - cash-in deposits (member tops up their savings),
 *  - manual verification (fallback for missed webhooks),
 *  - cash-out loan disbursements (group fund -> member's bank/wallet).
 *
 * The webhook ({@code ChapaWebhookController}) and {@link PaymentProcessingService} remain the
 * authoritative path for crediting savings on a successful deposit; this service only creates the
 * PENDING ledger row and hands off to the gateway.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class PaymentService {

    private static final EnumSet<Loan.LoanStatus> DISBURSABLE =
            EnumSet.of(Loan.LoanStatus.PENDING, Loan.LoanStatus.ACTIVE);

    private final TransactionRepository transactionRepository;
    private final MemberRepository memberRepository;
    private final LoanRepository loanRepository;
    private final PaymentGateway paymentGateway;
    private final PaymentProcessingService paymentProcessingService;

    /**
     * Creates a PENDING deposit transaction for the authenticated member and returns the Chapa
     * checkout URL. The transaction id doubles as the Chapa tx reference (the adapter reloads it
     * and asserts it is PENDING before initializing).
     */
    @Transactional
    public PaymentInitResponse initializeDeposit(String identityUserId, InitializeDepositRequest request) {
        Member member = memberRepository.findByIdentityUserId(identityUserId)
                .orElseThrow(() -> new EntityNotFoundException("No member is linked to the authenticated user"));

        VSLAGroup group = member.getGroup();
        if (group == null) {
            throw new IllegalStateException("Member is not assigned to a VSLA group; cannot start a deposit");
        }

        Transaction transaction = transactionRepository.save(Transaction.builder()
                .member(member)
                .group(group)
                .amount(request.amount())
                .type(Transaction.TransactionType.DEPOSIT)
                .syncStatus(Transaction.SyncStatus.PENDING)
                .transactionTimestamp(Instant.now())
                .build());

        String txRef = transaction.getId().toString();
        String checkoutUrl = paymentGateway.initializeDeposit(
                member.getId(),
                request.amount(),
                txRef,
                request.email(),
                member.getFullName(),
                request.returnUrl());

        log.info("Initialized Chapa deposit for member {} (txRef {})", member.getId(), txRef);
        return new PaymentInitResponse(txRef, checkoutUrl);
    }

    /**
     * Manually verifies a transaction with Chapa and, when confirmed, drives the idempotent
     * settlement path. Safe to call repeatedly.
     */
    public boolean verify(String txRef) {
        boolean success = paymentGateway.verifyTransaction(txRef);
        if (success) {
            paymentProcessingService.processSuccessfulPayment(txRef);
        }
        return success;
    }

    /**
     * Disburses an approved loan to the member's bank/wallet via a Chapa transfer (cash-out).
     * Records a WITHDRAWAL transaction reflecting the money leaving the group fund and activates
     * the loan on success.
     */
    @Transactional
    public boolean disburseLoan(UUID loanId, LoanDisbursementRequest request) {
        Loan loan = loanRepository.findById(loanId)
                .orElseThrow(() -> new EntityNotFoundException("Loan not found: " + loanId));

        if (!DISBURSABLE.contains(loan.getStatus())) {
            throw new IllegalStateException("Loan " + loanId + " is not in a disbursable state: " + loan.getStatus());
        }

        Member member = loan.getMember();
        VSLAGroup group = member.getGroup();

        Transaction transaction = transactionRepository.save(Transaction.builder()
                .member(member)
                .group(group)
                .amount(loan.getPrincipal())
                .type(Transaction.TransactionType.WITHDRAWAL)
                .syncStatus(Transaction.SyncStatus.PENDING)
                .transactionTimestamp(Instant.now())
                .build());

        boolean queued = paymentGateway.transferFunds(
                member.getId(),
                loan.getPrincipal(),
                transaction.getId().toString(),
                request.accountName(),
                request.accountNumber(),
                request.bankCode());

        if (queued) {
            transaction.setSyncStatus(Transaction.SyncStatus.SYNCED);
            if (loan.getStatus() == Loan.LoanStatus.PENDING) {
                loan.setStatus(Loan.LoanStatus.ACTIVE);
                loanRepository.save(loan);
            }
            log.info("Disbursed loan {} to member {} (txRef {})", loanId, member.getId(), transaction.getId());
        } else {
            transaction.setSyncStatus(Transaction.SyncStatus.FAILED);
            log.warn("Loan disbursement transfer failed for loan {} (txRef {})", loanId, transaction.getId());
        }
        transactionRepository.save(transaction);
        return queued;
    }
}
