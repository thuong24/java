package com.example.fresh.exception;

public class InvalidCouponDataException extends RuntimeException {
    public InvalidCouponDataException(String message) {
        super(message);
    }
}