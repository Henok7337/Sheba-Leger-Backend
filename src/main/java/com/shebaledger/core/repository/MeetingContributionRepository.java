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

    @Query("select coalesce(sum(c.amount), 0) from MeetingContribution c where c.member.id = :memberId")
    BigDecimal sumAmountByMember(@Param("memberId") UUID memberId);

    /** How many CLOSED meetings did this member make any contribution to? */
    @Query("SELECT COUNT(DISTINCT c.meeting.id) FROM MeetingContribution c " +
           "WHERE c.member.id = :memberId AND c.meeting.status = 'CLOSED'")
    long countClosedMeetingsWithContribution(@Param("memberId") UUID memberId);

    /** Average shares per meeting for this member across all their contributions. */
    @Query("SELECT COALESCE(AVG(c.shares), 0) FROM MeetingContribution c WHERE c.member.id = :memberId")
    BigDecimal avgSharesByMember(@Param("memberId") UUID memberId);

    /**
     * How many members in this group have a strictly lower average shares-per-meeting
     * than the given threshold? Used to compute percentile rank.
     */
    @Query(value = "SELECT COUNT(*) FROM (" +
           "    SELECT mc.member_id FROM meeting_contributions mc " +
           "    JOIN members m ON m.id = mc.member_id " +
           "    WHERE m.group_id = :groupId " +
           "    GROUP BY mc.member_id " +
           "    HAVING AVG(mc.shares) < :threshold" +
           ") sub",
           nativeQuery = true)
    long countGroupMembersWithLowerAvgShares(@Param("groupId") UUID groupId,
                                              @Param("threshold") BigDecimal threshold);
}

