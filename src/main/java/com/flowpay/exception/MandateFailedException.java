package com.flowpay.exception;

public class MandateFailedException extends RuntimeException {
    public MandateFailedException(String message) {
        super(message);
    }
}
