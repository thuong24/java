package com.example.fresh.dto;

import lombok.Builder;

public abstract class PaymentDto {
    @Builder
    public static class VNPayResponse {
        public String code;
        public String message;
        public String paymentUrl;
    }
}