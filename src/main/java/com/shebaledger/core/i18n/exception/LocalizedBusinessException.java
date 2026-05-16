package com.shebaledger.core.i18n.exception;

import lombok.Getter;

/**
 * LocalizedBusinessException: A base exception for business logic failures
 * that must be communicated to the user in their preferred language.
 */
@Getter
public class LocalizedBusinessException extends RuntimeException {

    private final String messageKey;
    private final Object[] args;

    /**
     * @param messageKey The key found in messages.properties (e.g., "error.loan.ineligible")
     */
    public LocalizedBusinessException(String messageKey) {
        super(messageKey);
        this.messageKey = messageKey;
        this.args = null;
    }

    /**
     * @param messageKey The key found in messages.properties
     * @param args Dynamic variables for the message (e.g., the specific risk score)
     */
    public LocalizedBusinessException(String messageKey, Object... args) {
        super(messageKey);
        this.messageKey = messageKey;
        this.args = args;
    }
}
