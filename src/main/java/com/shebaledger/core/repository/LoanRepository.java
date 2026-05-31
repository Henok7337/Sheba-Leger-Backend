package com.shebaledger.core.repository;

import com.shebaledger.core.entity.Loan;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Repository
public interface LoanRepository extends JpaRepository<Loan, UUID> {
    List<Loan> findByMember_Id(UUID memberId);
    List<Loan> findByStatus(Loan.LoanStatus status);
    List<Loan> findByMeeting_Id(UUID meetingId);

    @Query("SELECT l FROM Loan l WHERE l.member.group.id = :gid")
    List<Loan> findByGroupId(@Param("gid") UUID groupId);

    List<Loan> findByMember_IdAndStatus(UUID memberId, Loan.LoanStatus status);

    @Query("SELECT l FROM Loan l WHERE l.status = 'OVERDUE' OR " +
           "(l.status = 'ACTIVE' AND l.dueDate < :now)")
    List<Loan> findOverdueLoans(@Param("now") Instant now);

    @Query("SELECT COUNT(l) FROM Loan l WHERE l.member.group.id = :gid AND l.status = 'ACTIVE'")
    long countActiveByGroup(@Param("gid") UUID groupId);

    @Query("SELECT SUM(l.principal) FROM Loan l WHERE l.member.group.id = :gid " +
           "AND l.status IN ('ACTIVE','OVERDUE')")
    BigDecimal sumOutstandingByGroup(@Param("gid") UUID groupId);

    @Query("SELECT AVG(l.riskScore) FROM Loan l WHERE l.member.group.id = :gid")
    Double avgRiskScoreByGroup(@Param("gid") UUID groupId);

    @Query("SELECT l FROM Loan l WHERE l.member.group.id = :gid " +
           "AND (l.status = 'ACTIVE' OR l.status = 'OVERDUE')")
    List<Loan> findActiveOrOverdueByGroupId(@Param("gid") UUID groupId);
    @Query("SELECT l FROM Loan l WHERE l.status = 'ACTIVE' AND l.dueDate >= :start AND l.dueDate <= :end")
    List<Loan> findUpcomingRepayments(@Param("start") Instant start, @Param("end") Instant end);

    @Query("SELECT l FROM Loan l WHERE (l.dueDate BETWEEN :from AND :to) OR (l.createdAt BETWEEN :from AND :to)")
    List<Loan> findByDateRange(@Param("from") Instant from, @Param("to") Instant to);

    @Query("SELECT COUNT(l) FROM Loan l WHERE l.member.id = :memberId AND l.status = 'PAID'")
    long countPaidByMember(@Param("memberId") UUID memberId);

    @Query("SELECT COUNT(l) FROM Loan l WHERE l.member.id = :memberId AND l.status IN ('PAID','OVERDUE','DEFAULTED')")
    long countClosedByMember(@Param("memberId") UUID memberId);

    @Query("SELECT COUNT(l) FROM Loan l WHERE l.member.group.id = :gid")
    long countAllByGroup(@Param("gid") UUID groupId);

    @Query("SELECT COALESCE(SUM(l.principal), 0) FROM Loan l WHERE l.member.group.id = :gid")
    BigDecimal sumTotalPrincipalByGroup(@Param("gid") UUID groupId);

    @Query("SELECT l FROM Loan l JOIN FETCH l.member m JOIN FETCH m.group WHERE l.status = 'DEFAULTED'")
    List<Loan> findAllDefaulted();

    @Query("SELECT COALESCE(SUM(l.principal - l.amountRepaid), 0) FROM Loan l WHERE l.status IN ('ACTIVE', 'OVERDUE')")
    BigDecimal sumOutstandingAllGroups();

    @Query("SELECT l FROM Loan l JOIN FETCH l.member m JOIN FETCH m.group g ORDER BY g.groupName, m.fullName")
    List<Loan> findAllWithMemberAndGroup();
}
