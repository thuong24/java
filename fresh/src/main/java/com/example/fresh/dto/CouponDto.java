package com.example.fresh.dto;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class CouponDto {
    private Long id;
    private String code;
    private double discountPercentage;
    private double minOrderValue;
    private double maxDiscountValue;
    private LocalDateTime expiresAt;
    private Integer maxUsage;
    private int usedCount;
}