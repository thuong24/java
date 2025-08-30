package com.example.fresh.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class ManufacturerDto {
    private Integer manufacturerId;

    @NotBlank(message = "Tên nhà sản xuất là bắt buộc")
    private String name;
}