package com.example.fresh.dto;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Data
public class OrderDto {
    private Integer orderId;
    private Long userId;
    @NotNull(message = "Phương thức thanh toán là bắt buộc")
    private String method;
    @NotNull(message = "Tổng tiền là bắt buộc")
    @Positive(message = "Tổng tiền phải lớn hơn 0")
    private BigDecimal totalAmount;
    private String status;
    private String paymentStatus;
    @NotEmpty(message = "Địa chỉ giao hàng là bắt buộc")
    private String shippingAddress;
    private String orderNotes;
    private LocalDateTime createdAt;
    private LocalDateTime deliveredAt;
    @NotEmpty(message = "Danh sách sản phẩm là bắt buộc")
    private List<OrderItemDto> orderItems;
}