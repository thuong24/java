package com.example.fresh.dto;

public class CouponApplicationResult {
    private String code;
    private double discountAmount;
    private double discountedTotal;
    private String message;
    private boolean isValid;

    // Constructors
    public CouponApplicationResult() {
    }

    public CouponApplicationResult(String code, double discountAmount, double discountedTotal, String message, boolean isValid) {
        this.code = code;
        this.discountAmount = discountAmount;
        this.discountedTotal = discountedTotal;
        this.message = message;
        this.isValid = isValid;
    }

    // Getters and Setters
    public String getCode() {
        return code;
    }

    public void setCode(String code) {
        this.code = code;
    }

    public double getDiscountAmount() {
        return discountAmount;
    }

    public void setDiscountAmount(double discountAmount) {
        this.discountAmount = discountAmount;
    }

    public double getDiscountedTotal() {
        return discountedTotal;
    }

    public void setDiscountedTotal(double discountedTotal) {
        this.discountedTotal = discountedTotal;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }

    public boolean isValid() {
        return isValid;
    }

    public void setValid(boolean valid) {
        isValid = valid;
    }
}