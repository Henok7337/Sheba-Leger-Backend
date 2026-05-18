package com.shebaledger.core.scheduler;

import com.shebaledger.core.entity.Transaction;
import com.shebaledger.core.repository.TransactionRepository;
import com.shebaledger.core.integration.payment.PaymentGateway;
import com.shebaledger.core.service.PaymentProcessingService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.task.TaskExecutor;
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
    private final TaskExecutor taskExecutor; // Injecting Spring's configured Virtual Thread TaskExecutor

    // Runs every 30 minutes
    @Scheduled(cron = "0 0/30 * * * *")
    public void pollPendingTransactions() {
        log.info("[SCHEDULER] Sweeping for stale PENDING digital transactions...");

        // Find transactions older than 15 minutes that are still PENDING
        Instant cutoff = Instant.now().minus(15, ChronoUnit.MINUTES);
        List<Transaction> staleTransactions = transactionRepository
            .findStalePendingTransactions(Transaction.SyncStatus.PENDING, cutoff);

        if (staleTransactions.isEmpty()) {
            log.info("[SCHEDULER] No stale pending transactions discovered during sweep.");
            return;
        }

        // Process transactions asynchronously using true Virtual Threads via the injected taskExecutor
        List<CompletableFuture<Void>> futures = staleTransactions.stream()
            .map(tx -> CompletableFuture.runAsync(() -> processTransactionAsync(tx), taskExecutor)
                .exceptionally(ex -> {
                    log.error("[SCHEDULER] Execution pipeline failure for transaction ID: {}", tx.getId(), ex);
                    return null;
                }))
            .toList();

        // Wait for all to complete
        CompletableFuture.allOf(futures.toArray(new CompletableFuture[0])).join();
        log.info("[SCHEDULER] Completed processing {} stale transactions", staleTransactions.size());
    }

    public void processTransactionAsync(Transaction tx) {
        try {
            boolean isSuccess = paymentGateway.verifyTransaction(tx.getId().toString());
            if (isSuccess) {
                log.info("Fallback Job recovered missed successful payment for transaction reference: {}", tx.getId());
                paymentProcessingService.processSuccessfulPayment(tx.getId().toString());
            } else {
                log.debug("Verification confirmed transaction {} remains un-executed on gateway", tx.getId());
            }
        } catch (Exception e) {
            log.error("Failed to verify transaction {} with Chapa during fallback audit loop", tx.getId(), e);
        }
    }
}
