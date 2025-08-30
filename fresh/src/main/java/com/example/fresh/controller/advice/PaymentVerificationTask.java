package com.example.fresh.controller.advice;

import lombok.Data;

@Data
public class PaymentVerificationTask {
    private String taskId;
    private String orderCode;
    private Long userId;
    private String status;
    private String message;
    private long createdAt;
    private long lastCheckedAt;

    public PaymentVerificationTask(String taskId, String orderCode) {
        this.taskId = taskId;
        this.orderCode = orderCode;
        this.status = "PENDING";
        this.message = ""; // Khởi tạo message mặc định
        this.createdAt = System.currentTimeMillis();
        this.lastCheckedAt = this.createdAt;
    }

    public void setUserId(Long userId) {
        this.userId = userId;
    }
}
