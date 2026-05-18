package com.shebaledger.fraud_detection.engine;

import java.util.*;

/**
 * EvaluationContext
 * OPTIMIZATION: Passed to RuleFilter.evaluate() to provide pre-fetched datasets.
 * 
 * This avoids redundant database queries when the scheduler or batch processor
 * has already loaded the data once for a group/member.
 * 
 * Filters check if data is available in context before querying the database.
 */
public class EvaluationContext {
    
    /**
     * Pre-fetched transaction data: memberId -> List of transactions
     * Used by XGBoostFilter, VelocityFilter, etc. to avoid N+1 queries
     */
    private final Map<UUID, List<?>> transactionCache = new HashMap<>();
    
    /**
     * Pre-computed member statistics: memberId -> (txCount, totalAmount, etc.)
     */
    private final Map<UUID, Map<String, Object>> memberStatsCache = new HashMap<>();
    
    /**
     * Group-level transaction history (used by BenfordLawFilter)
     * groupId -> List of recent transactions
     */
    private final Map<UUID, List<?>> groupTransactionHistory = new HashMap<>();
    
    /**
     * Temporary cache for member transaction counts per time window
     * key: "memberId:windowSeconds" -> count
     */
    private final Map<String, Long> txCountByWindow = new HashMap<>();
    private UUID memberId;
    
    public void putTransactions(UUID memberId, List<?> transactions) {
        transactionCache.put(memberId, transactions);
    }
    
    public List<?> getTransactions(UUID memberId) {
        return transactionCache.get(memberId);
    }
    
    public boolean hasTransactions(UUID memberId) {
        return transactionCache.containsKey(memberId);
    }
    
    public void putMemberStats(UUID memberId, Map<String, Object> stats) {
        memberStatsCache.put(memberId, stats);
    }
    
    public Map<String, Object> getMemberStats(UUID memberId) {
        return memberStatsCache.get(memberId);
    }
    
    public boolean hasMemberStats(UUID memberId) {
        return memberStatsCache.containsKey(memberId);
    }
    
    public void putGroupTransactionHistory(UUID groupId, List<?> history) {
        groupTransactionHistory.put(groupId, history);
    }
    
    public List<?> getGroupTransactionHistory(UUID groupId) {
        return groupTransactionHistory.get(groupId);
    }
    
    public boolean hasGroupHistory(UUID groupId) {
        return groupTransactionHistory.containsKey(groupId);
    }
    
    public void putTxCountByWindow(UUID memberId, long seconds, long count) {
        String key = memberId + ":" + seconds;
        txCountByWindow.put(key, count);
    }
    
    public Long getTxCountByWindow(UUID memberId, long seconds) {
        String key = memberId + ":" + seconds;
        return txCountByWindow.get(key);
    }
    
    public boolean hasTxCountByWindow(UUID memberId, long seconds) {
        String key = memberId + ":" + seconds;
        return txCountByWindow.containsKey(key);
    }
    
    public void clear() {
        transactionCache.clear();
        memberStatsCache.clear();
        groupTransactionHistory.clear();
        txCountByWindow.clear();
    }

    public void setMemberId(UUID memberId) {
        this.memberId = memberId;
    }

    public UUID getMemberId() {
        return this.memberId;
    }

    public int computeRecentTransactionCountIfAbsent(UUID memberId, UUID tenantId, int hours, java.util.function.Supplier<Integer> supplier) {
        String key = memberId + ":" + hours;
        if (txCountByWindow.containsKey(key)) {
            return txCountByWindow.get(key).intValue();
        }
        try {
            Integer val = supplier.get();
            long v = val == null ? 0L : val.longValue();
            txCountByWindow.put(key, v);
            return (int) v;
        } catch (Exception e) {
            return 0;
        }
    }
}
