package com.zepto.qc.exception;

public class DuplicateOrderException extends RuntimeException {
    public DuplicateOrderException(String idempotencyKey) {
        super("Order with idempotencyKey=" + idempotencyKey + " is already being processed");
    }
}
