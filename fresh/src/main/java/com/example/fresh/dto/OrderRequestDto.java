package com.example.fresh.dto;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class OrderRequestDto {
    @NotNull(message = "Phương thức thanh toán là bắt buộc")
    private String method;
    @NotNull(message = "Trạng thái thanh toán là bắt buộc")
    private String paymentStatus;
    @NotEmpty(message = "Địa chỉ giao hàng là bắt buộc")
    private String shippingAddress;
    private String orderNotes;
}