package com.example.financialbank.exception;

// Vira 429 no GlobalExceptionHandler.
public class TooManyRequestsException extends RuntimeException {
    public TooManyRequestsException(String message) {
        super(message);
    }
}
