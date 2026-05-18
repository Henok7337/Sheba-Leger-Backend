package com.shebaledger.core.service;

import com.shebaledger.core.entity.Member;
import com.shebaledger.core.entity.Transaction;
import com.shebaledger.core.repository.MemberRepository;
import com.shebaledger.core.repository.TransactionRepository;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class PaymentProcessingService {

    private final TransactionRepository transactionRepository;
    private final MemberRepository memberRepository;

    @Transactional
    public void processSuccessfulPayment(String txRef) {
        UUID transactionId = UUID.fromString(txRef);

        // 1. Fetch transaction with a PESSIMISTIC_WRITE lock to block concurrent webhooks
        Transaction tx = transactionRepository.findByIdForUpdate(transactionId)
            .orElseThrow(() -> new EntityNotFoundException("Transaction not found"));

        // 2. Only process strictly PENDING transactions
        if (tx.getSyncStatus() != Transaction.SyncStatus.PENDING) {
            log.info("Transaction {} is already finalized with status {}. Ignoring webhook.", txRef, tx.getSyncStatus());
            return;
        }

        // 3. Update Status and Balances with member-level pessimistic locking
        tx.setSyncStatus(Transaction.SyncStatus.SYNCED);

        Member member = tx.getMember();
        Member lockedMember = memberRepository.findByIdForUpdate(member.getId())
                .orElseThrow(() -> new EntityNotFoundException("Member not found for transaction " + txRef));
        lockedMember.setTotalSavings(lockedMember.getTotalSavings().add(tx.getAmount()));

        transactionRepository.save(tx);
        memberRepository.save(lockedMember);
        log.info("Successfully processed payment for transaction {}", txRef);
    }
}