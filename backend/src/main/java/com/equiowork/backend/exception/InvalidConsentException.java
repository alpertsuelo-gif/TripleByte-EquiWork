package com.equiowork.backend.exception;

public class InvalidConsentException extends RuntimeException {
    public InvalidConsentException(String message) {
        super(message);
    }
}