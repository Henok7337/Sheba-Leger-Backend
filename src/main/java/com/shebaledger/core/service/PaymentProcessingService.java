package com.shebaledger.core.service;

import com.shebaledger.core.entity.Member;
import com.shebaledger.core.entity.Transaction;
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

    @Transactional
    public void processSuccessfulPayment(String txRef) {
        UUID transactionId = UUID.fromString(txRef);

        // 1. Fetch transaction with a PESSIMISTIC_WRITE lock to block concurrent webhooks
        Transaction tx = transactionRepository.findByIdForUpdate(transactionId)
            .orElseThrow(() -> new EntityNotFoundException("Transaction not found"));

        // 2. Idempotency Check: If already synced, ignore duplicate webhook
        if (tx.getSyncStatus() == Transaction.SyncStatus.SYNCED) {
            log.info("Transaction {} already processed. Ignoring duplicate webhook.", txRef);
            return;
        }

        // 3. Update Status and Balances
        tx.setSyncStatus(Transaction.SyncStatus.SYNCED);
        
        Member member = tx.getMember();
        member.setTotalSavings(member.getTotalSavings().add(tx.getAmount()));
        
        transactionRepository.save(tx);
        log.info("Successfully processed payment for transaction {}", txRef);
    }
}