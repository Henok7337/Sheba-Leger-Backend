package com.shebaledger.core.service;

import com.shebaledger.core.entity.Member;
import com.shebaledger.core.entity.Transaction;
import com.shebaledger.core.entity.VSLAGroup;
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
            .orElseThrow(() -> new EntityNotFoundException("Transaction not found: " + txRef));

        // 2. Only process strictly PENDING transactions
        if (tx.getSyncStatus() != Transaction.SyncStatus.PENDING) {
            log.info("Transaction {} is already finalized with status {}. Ignoring webhook.", txRef, tx.getSyncStatus());
            return;
        }

        // 3. Update Status and Balances with member-level pessimistic locking
        tx.setSyncStatus(Transaction.SyncStatus.SYNCED);
        
        // Update Member Savings Balance
        Member member = tx.getMember();
        if (member != null) {
            member.setTotalSavings(member.getTotalSavings().add(tx.getAmount()));
            
            // Sync Group Capital Balance to prevent aggregate ledger drift
            VSLAGroup group = member.getGroup();
            if (group != null) {
                group.setTotalCapital(group.getTotalCapital().add(tx.getAmount()));
                log.info("Updated VSLA Group {} total capital with amount: {}", group.getId(), tx.getAmount());
            } else {
                log.warn("Member {} does not belong to a VSLA group. Group capital update skipped.", member.getId());
            }
        } else {
            log.error("Transaction {} is missing an associated Member reference!", txRef);
        }
        
        transactionRepository.save(tx);
        log.info("Successfully processed successful payment for transaction {}", txRef);
    }

    @Transactional
    public void processFailedPayment(String txRef) {
        try {
            UUID transactionId = UUID.fromString(txRef);

            // Fetch transaction within an active database transaction context using a row-level lock
            Transaction tx = transactionRepository.findByIdForUpdate(transactionId).orElse(null);

            if (tx != null) {
                // If the transaction is already marked synced or failed, skip modifications
                if (tx.getSyncStatus() == Transaction.SyncStatus.SYNCED) {
                    log.info("Transaction {} is already marked SYNCED. Ignoring failure update.", txRef);
                    return;
                }
                
                tx.setSyncStatus(Transaction.SyncStatus.FAILED);
                transactionRepository.save(tx);
                log.warn("Transaction {} sync status updated to FAILED in database.", txRef);
            } else {
                log.warn("Transaction {} not found for failure processing update.", txRef);
            }
        } catch (IllegalArgumentException invalidUuid) {
            log.error("Invalid transaction reference string format inside webhook: {}", txRef, invalidUuid);
        }
    }
}
