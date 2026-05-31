package com.shebaledger.core.repository;

import com.shebaledger.core.entity.Transaction;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import jakarta.persistence.LockModeType;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Repository
public interface TransactionRepository extends JpaRepository<Transaction, UUID> {
    List<Transaction> findByGroup_Id(UUID groupId);
    List<Transaction> findByMember_Id(UUID memberId);
    List<Transaction> findBySyncStatus(Transaction.SyncStatus syncStatus);

    @Query("SELECT t FROM Transaction t WHERE t.group.id = :gid " +
           "AND t.transactionTimestamp BETWEEN :from AND :to")
    List<Transaction> findByGroupAndDateRange(@Param("gid") UUID groupId,
                                              @Param("from") Instant from,
                                              @Param("to")   Instant to);

    @Query("SELECT t FROM Transaction t WHERE t.transactionTimestamp BETWEEN :from AND :to")
    List<Transaction> findByDateRange(@Param("from") Instant from,
                                      @Param("to") Instant to);

    @Query("SELECT SUM(t.amount) FROM Transaction t " +
           "WHERE t.member.id = :mid AND t.type = 'SAVING'")
    BigDecimal sumSavingsByMember(@Param("mid") UUID memberId);

    @Query("SELECT COUNT(t) FROM Transaction t WHERE t.member.id = :mid " +
           "AND t.transactionTimestamp > :since")
    long countRecentByMember(@Param("mid") UUID memberId, @Param("since") Instant since);

    @Query("SELECT SUM(CASE WHEN t.type IN ('SAVING', 'DEPOSIT') THEN t.amount " +
           "WHEN t.type IN ('WITHDRAWAL', 'REPAYMENT', 'FINE', 'SHARE_OUT') THEN -t.amount " +
           "ELSE 0 END) FROM Transaction t WHERE t.member.id = :mid AND t.transactionTimestamp < :timestamp")
    BigDecimal getBalanceBeforeTransaction(@Param("mid") UUID memberId, @Param("timestamp") Instant timestamp);

    @Query("SELECT MAX(t.transactionTimestamp) FROM Transaction t WHERE t.member.id = :mid AND t.transactionTimestamp < :timestamp")
    Instant getLastTransactionTime(@Param("mid") UUID memberId, @Param("timestamp") Instant timestamp);

    @Query("SELECT COUNT(t) FROM Transaction t WHERE t.member.id = :mid AND t.transactionTimestamp < :timestamp")
    long getTransactionCountBefore(@Param("mid") UUID memberId, @Param("timestamp") Instant timestamp);

    List<Transaction> findTop250ByGroup_IdOrderByCreatedAtDesc(UUID groupId);

    long countByMember_IdAndGroup_IdAndCreatedAtAfter(UUID memberId, UUID groupId, java.time.Instant since);
    
    long countByMember_IdAndCreatedAtAfter(UUID memberId, java.time.Instant since);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT t FROM Transaction t WHERE t.id = :id")
    java.util.Optional<Transaction> findByIdForUpdate(@Param("id") UUID id);

    @Query("SELECT t.member.id, SUM(t.amount) FROM Transaction t " +
           "WHERE t.member.id IN :mids AND t.type = 'SAVING' GROUP BY t.member.id")
    List<Object[]> sumSavingsByMembers(@Param("mids") List<UUID> memberIds);

    @Query("SELECT t.member.id, COUNT(t) FROM Transaction t WHERE t.member.id IN :mids " +
           "AND t.transactionTimestamp > :since GROUP BY t.member.id")
    List<Object[]> countRecentByMembers(@Param("mids") List<UUID> memberIds, @Param("since") Instant since);

    @Query("SELECT t FROM Transaction t WHERE t.syncStatus = :status AND t.transactionTimestamp < :cutoff")
    List<Transaction> findStalePendingTransactions(@Param("status") Transaction.SyncStatus syncStatus, @Param("cutoff") Instant cutoff);

    @Query("SELECT COUNT(DISTINCT t.member.id) FROM Transaction t " +
           "WHERE t.originDevice = :device AND t.transactionTimestamp > :since")
    long countDistinctMembersByDevice(@Param("device") String device, @Param("since") Instant since);

    @Query("SELECT t.member.id, COUNT(t) FROM Transaction t " +
           "WHERE t.member.id IN :mids AND t.type = 'SAVING' GROUP BY t.member.id")
    List<Object[]> countSavingsByMembers(@Param("mids") List<UUID> memberIds);

    @Query("SELECT t FROM Transaction t LEFT JOIN FETCH t.member WHERE t.group.id = :groupId AND t.type = 'SHARE_OUT' ORDER BY t.transactionTimestamp DESC")
    List<Transaction> findShareoutsByGroup(@Param("groupId") UUID groupId);

    @Query("SELECT COALESCE(SUM(t.amount), 0) FROM Transaction t WHERE t.type = 'SHARE_OUT'")
    BigDecimal sumShareoutsAll();
}
