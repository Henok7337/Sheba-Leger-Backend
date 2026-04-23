package com.shebaledger.core.repository;

import com.shebaledger.core.entity.SmsTemplate;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface SmsTemplateRepository extends JpaRepository<SmsTemplate, UUID> {
    Optional<SmsTemplate> findByTemplateName(String name);
    List<SmsTemplate>     findByType(SmsTemplate.TemplateType type);
    Optional<SmsTemplate> findFirstByTypeAndActiveTrue(SmsTemplate.TemplateType type);
    List<SmsTemplate>     findByActiveTrue();
}
