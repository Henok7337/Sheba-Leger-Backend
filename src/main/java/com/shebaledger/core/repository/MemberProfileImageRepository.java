package com.shebaledger.core.repository;

import com.shebaledger.core.entity.MemberProfileImage;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface MemberProfileImageRepository extends JpaRepository<MemberProfileImage, UUID> {
    Optional<MemberProfileImage> findByMemberId(UUID memberId);

    void deleteByMemberId(UUID memberId);
}

