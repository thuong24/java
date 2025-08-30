package com.example.fresh.entity;

import jakarta.persistence.*;
import lombok.Data;
import java.time.LocalDateTime;

@Entity
@Table(name = "Coupons")
@Data
public class Coupon {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "code", nullable = false, unique = true)
    private String code;

    @Column(name = "discount_percentage", nullable = false)
    private double discountPercentage;

    @Column(name = "min_order_value", nullable = false)
    private double minOrderValue;

    @Column(name = "max_discount_value", nullable = false)
    private double maxDiscountValue;

    @Column(name = "expires_at", nullable = false)
    private LocalDateTime expiresAt;

    @Column(name = "max_usage") // Số lượt sử dụng tối đa
    private Integer maxUsage; // null nếu không giới hạn (dành cho mã cá nhân)

    @Column(name = "used_count") // Số lượt đã sử dụng
    private int usedCount = 0;

}
