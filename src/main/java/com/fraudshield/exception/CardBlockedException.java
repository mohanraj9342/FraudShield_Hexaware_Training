package com.fraudshield.exception;

/**
 * Thrown when a transaction is submitted against a card that is currently Blocked.
 */
public class CardBlockedException extends Exception {

    public CardBlockedException(String message) {
        super(message);
    }

    public CardBlockedException(String message, Throwable cause) {
        super(message, cause);
    }
}
