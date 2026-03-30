package com.shebaledger.core.repository;

import com.shebaledger.core.entity.Member;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface MemberRepository extends JpaRepository<Member, UUID> {
    Optional<Member> findByIdentityUserId(String identityUserId);
    Optional<Member> findByPhoneNumber(String phoneNumber);
    List<Member>     findByGroup_Id(UUID groupId);
    long             countByGroup_Id(UUID groupId);

    @Query("SELECT m FROM Member m WHERE m.group.id = :gid AND m.consistencyScore < :threshold")
    List<Member> findLowConsistencyMembers(@Param("gid") UUID groupId,
                                           @Param("threshold") int threshold);

    @Query("SELECT AVG(m.consistencyScore) FROM Member m WHERE m.group.id = :gid")
    Double avgConsistencyScore(@Param("gid") UUID groupId);
}
