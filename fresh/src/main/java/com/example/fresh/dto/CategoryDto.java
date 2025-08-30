package com.example.fresh.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class CategoryDto {
    private Integer id;

    @NotBlank(message = "Tên danh mục là bắt buộc")
    private String name;

    private Integer parentId;
}