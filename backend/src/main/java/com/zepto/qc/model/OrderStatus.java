package com.zepto.qc.model;

public enum OrderStatus {
    CREATED,
    CONFIRMED,      // inventory reserved successfully
    OUT_FOR_DELIVERY,
    DELIVERED,
    FAILED,         // inventory reservation failed - insufficient stock
    CANCELLED
}
