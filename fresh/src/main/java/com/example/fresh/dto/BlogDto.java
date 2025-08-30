package com.example.fresh.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

import java.time.LocalDate;

import org.springframework.web.multipart.MultipartFile;

@Data
public class BlogDto {
    private Integer blogId;

    @NotBlank(message = "Tiêu đề bài viết là bắt buộc")
    private String title;

    @NotBlank(message = "Nội dung bài viết là bắt buộc")
    private String content;

    private String imageUrl;
    private LocalDate createdAt;
    private Long userId;
    private Integer commentCount;
    private MultipartFile image;
}