package com.shebaledger.core.i18n.repository;

import com.shebaledger.core.i18n.entity.TranslationMessage;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface TranslationMessageRepository extends JpaRepository<TranslationMessage, Long> {

    /**
     * Looks up an active translation record by its message code key and standard language locale tag.
     */
    Optional<TranslationMessage> findByMessageKeyAndLocaleAndIsActiveTrue(String messageKey, String locale);
}
