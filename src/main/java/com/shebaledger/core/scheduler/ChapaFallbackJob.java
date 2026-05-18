package com.shebaledger.core.scheduler;

import com.shebaledger.core.entity.Transaction;
import com.shebaledger.core.repository.TransactionRepository;
import com.shebaledger.core.integration.payment.PaymentGateway;
import com.shebaledger.core.service.PaymentProcessingService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;

@Component
@RequiredArgsConstructor
@Slf4j
public class ChapaFallbackJob {

    private final TransactionRepository transactionRepository;
    private final PaymentGateway paymentGateway;
    private final PaymentProcessingService paymentProcessingService;
    @Qualifier("taskExecutor")
    private final Executor executor;

    // Runs every 30 minutes
    @Scheduled(cron = "0 0/30 * * * *")
    public void pollPendingTransactions() {
        log.info("[SCHEDULER] Sweeping for stale PENDING digital transactions...");

        // Find transactions older than 15 minutes that are still PENDING
        Instant cutoff = Instant.now().minus(15, ChronoUnit.MINUTES);
        List<Transaction> staleTransactions = transactionRepository
            .findStalePendingTransactions(Transaction.SyncStatus.PENDING, cutoff);

        // Process transactions asynchronously using virtual threads
        List<CompletableFuture<Void>> futures = staleTransactions.stream()
            .map(tx -> CompletableFuture.runAsync(() -> processTransactionAsync(tx), executor))
            .toList();

        // Wait for all to complete
        CompletableFuture.allOf(futures.toArray(new CompletableFuture[0])).join();
        log.info("[SCHEDULER] Completed processing {} stale transactions", staleTransactions.size());
    }

    public void processTransactionAsync(Transaction tx) {
        try {
            boolean isSuccess = paymentGateway.verifyTransaction(tx.getId().toString());
            if (isSuccess) {
                log.info("Fallback Job recovered missed successful payment: {}", tx.getId());
                paymentProcessingService.processSuccessfulPayment(tx.getId().toString());
            }
        } catch (Exception e) {
            log.error("Failed to verify transaction {} with Chapa", tx.getId(), e);
        }
    }
}