package com.auth.service.exception;

public class ResetTokenNotFoundException extends RuntimeException {
    public ResetTokenNotFoundException(String message) {
        super(message);
    }
}
