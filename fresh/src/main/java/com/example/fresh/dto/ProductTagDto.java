package com.example.fresh.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class ProductTagDto {
    @NotNull(message = "ID sản phẩm là bắt buộc")
    private Integer productId;

    @NotNull(message = "ID tag là bắt buộc")
    private Integer tagId;
}