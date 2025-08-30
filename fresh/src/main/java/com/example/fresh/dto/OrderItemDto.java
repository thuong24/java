package com.example.fresh.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.Data;

import java.math.BigDecimal;

@Data
public class OrderItemDto {
    private Integer orderItemId;
    @NotNull(message = "ID đơn hàng là bắt buộc")
    private Integer orderId;
    @NotNull(message = "ID sản phẩm là bắt buộc")
    private Integer productId;
    @NotNull(message = "Số lượng là bắt buộc")
    @Positive(message = "Số lượng phải lớn hơn 0")
    private Integer quantity;
    @NotNull(message = "Đơn giá là bắt buộc")
    @Positive(message = "Đơn giá phải lớn hơn 0")
    private BigDecimal unitPrice;
}