package com.example.fresh.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class TagDto {
    private Integer id;

    @NotBlank(message = "Tên tag là bắt buộc")
    private String name;
}