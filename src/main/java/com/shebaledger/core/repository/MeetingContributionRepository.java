package com.shebaledger.core.repository;

import com.shebaledger.core.entity.MeetingContribution;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public interface MeetingContributionRepository extends JpaRepository<MeetingContribution, UUID> {
    List<MeetingContribution> findByMeeting_Id(UUID meetingId);
    long countByMeeting_Id(UUID meetingId);

    @Query("select coalesce(sum(c.amount), 0) from MeetingContribution c where c.meeting.id = :meetingId")
    BigDecimal sumAmountByMeeting(@Param("meetingId") UUID meetingId);

    @Query("select coalesce(sum(c.shares), 0) from MeetingContribution c where c.meeting.id = :meetingId")
    BigDecimal sumSharesByMeeting(@Param("meetingId") UUID meetingId);

    @Query("select coalesce(sum(c.amount), 0) from MeetingContribution c where c.meeting.id = :meetingId and c.createdAt between :from and :to")
    BigDecimal sumAmountByMeetingAndDateRange(@Param("meetingId") UUID meetingId,
                                              @Param("from") Instant from,
                                              @Param("to") Instant to);

    @Query("select coalesce(sum(c.amount), 0) from MeetingContribution c where c.meeting.id = :meetingId and c.member.id = :memberId")
    BigDecimal sumAmountByMeetingAndMember(@Param("meetingId") UUID meetingId, @Param("memberId") UUID memberId);

    @Query("select new map(c.member.id as memberId, coalesce(sum(c.amount), 0) as totalAmount) " +
           "from MeetingContribution c where c.meeting.id = :meetingId group by c.member.id")
    List<Map<String, Object>> sumAmountByMeetingGroupedByMember(@Param("meetingId") UUID meetingId);

    List<MeetingContribution> findByMeeting_IdAndCreatedAtBetween(UUID meetingId, Instant from, Instant to);

    @Query("select count(distinct c.meeting.id) from MeetingContribution c " +
           "where c.member.id = :memberId and c.meeting.status = 'CLOSED'")
    long countClosedMeetingsWithContribution(@Param("memberId") UUID memberId);

    @Query("select coalesce(avg(c.shares), 0) from MeetingContribution c " +
           "where c.member.id = :memberId and c.meeting.status = 'CLOSED'")
    BigDecimal avgSharesByMember(@Param("memberId") UUID memberId);

    @Query("select count(distinct m.id) from Member m " +
           "where m.group.id = :groupId and " +
           "(select coalesce(avg(c.shares), 0) from MeetingContribution c " +
           "where c.member.id = m.id and c.meeting.status = 'CLOSED') < :memberAvgShares")
    long countGroupMembersWithLowerAvgShares(@Param("groupId") UUID groupId, @Param("memberAvgShares") BigDecimal memberAvgShares);

    @Query("select coalesce(sum(c.amount), 0) from MeetingContribution c where c.meeting.group.id = :groupId")
    BigDecimal sumAmountByGroup(@Param("groupId") UUID groupId);

    @Query("select count(distinct c.meeting.id) from MeetingContribution c where c.meeting.group.id = :groupId")
    long countDistinctMeetingsByGroup(@Param("groupId") UUID groupId);

    @Query("select coalesce(sum(c.amount), 0) from MeetingContribution c")
    BigDecimal sumAmountAll();
}
