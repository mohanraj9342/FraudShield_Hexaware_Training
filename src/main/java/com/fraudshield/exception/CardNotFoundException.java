package com.fraudshield.exception;

/**
 * Thrown when a transaction or lookup references a cardId that does not exist.
 */
public class CardNotFoundException extends Exception {

    public CardNotFoundException(String message) {
        super(message);
    }

    public CardNotFoundException(String message, Throwable cause) {
        super(message, cause);
    }
}
