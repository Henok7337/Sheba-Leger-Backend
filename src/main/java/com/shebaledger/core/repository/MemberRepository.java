package com.shebaledger.core.repository;

import com.shebaledger.core.entity.Member;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface MemberRepository extends JpaRepository<Member, UUID> {
    Optional<Member> findByIdentityUserId(String identityUserId);
    Optional<Member> findByPhoneNumber(String phoneNumber);
    List<Member>     findByGroup_Id(UUID groupId);
    long             countByGroup_Id(UUID groupId);

    interface MemberAccordionTotals {
        UUID getMemberId();
        String getFullName();
        String getIdentityUserId();
        Integer getConsistencyScore();
        BigDecimal getTotalContribution();
        Long getActiveLoanCount();
    }

    @Query("SELECT m FROM Member m WHERE m.group.id = :gid AND m.consistencyScore < :threshold")
    List<Member> findLowConsistencyMembers(@Param("gid") UUID groupId,
                                           @Param("threshold") int threshold);

    @Query("SELECT m.id as memberId, m.fullName as fullName, m.identityUserId as identityUserId, " +
           "m.consistencyScore as consistencyScore, " +
           "(SELECT COALESCE(SUM(c.amount), 0) FROM MeetingContribution c WHERE c.member = m AND c.meeting.id = :meetingId) as totalContribution, " +
           "(SELECT COUNT(l) FROM Loan l WHERE l.member = m AND (l.status = 'ACTIVE' OR l.status = 'OVERDUE')) as activeLoanCount " +
           "FROM Member m WHERE m.group.id = :groupId")
    List<MemberAccordionTotals> findAccordionTotalsByGroupIdAndMeetingId(@Param("groupId") UUID groupId,
                                                                        @Param("meetingId") UUID meetingId);

    @Query("SELECT AVG(m.consistencyScore) FROM Member m WHERE m.group.id = :gid")
    Double avgConsistencyScore(@Param("gid") UUID groupId);

    @Query("SELECT COALESCE(SUM(m.totalSavings), 0) FROM Member m")
    BigDecimal sumTotalSavingsAll();

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT m FROM Member m WHERE m.id = :id")
    java.util.Optional<Member> findByIdForUpdate(@Param("id") UUID id);
}
