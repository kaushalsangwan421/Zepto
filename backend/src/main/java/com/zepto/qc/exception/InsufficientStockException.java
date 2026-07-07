package com.zepto.qc.exception;

public class InsufficientStockException extends RuntimeException {
    public InsufficientStockException(int sku, long darkStoreId) {
        super("Insufficient stock for sku=" + sku + " at darkStoreId=" + darkStoreId);
    }
}
