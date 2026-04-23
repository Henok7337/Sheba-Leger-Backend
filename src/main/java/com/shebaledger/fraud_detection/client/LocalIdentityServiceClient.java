package com.shebaledger.fraud_detection.client;

import com.shebaledger.core.entity.Member;
import com.shebaledger.core.repository.MemberRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.Map;
import java.util.UUID;

@Slf4j
@Component
public class LocalIdentityServiceClient implements IdentityServiceClient {

    private final MemberRepository memberRepository;

    public LocalIdentityServiceClient(MemberRepository memberRepository) {
        this.memberRepository = memberRepository;
    }

    @Override
    @Transactional
    public void suspendUser(UUID userId, Map<String, String> payload) {
        memberRepository.findById(userId).ifPresent(member -> {
            member.setStatus(Member.MemberStatus.SUSPENDED);
            memberRepository.save(member);
        });
        log.info("Local identity suspension processed for user {} with payload keys {}", userId, payload.keySet());
    }
}

