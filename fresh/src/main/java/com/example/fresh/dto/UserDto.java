package com.example.fresh.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.Set;

@Data
public class UserDto {
    private Long id;

    @NotBlank(message = "Tên người dùng là bắt buộc")
    @Size(min = 3, max = 50, message = "Tên người dùng phải từ 3 đến 50 ký tự")
    private String username;

    @NotBlank(message = "Email là bắt buộc")
    @Email(message = "Email không hợp lệ")
    private String email;

    private String password; // Chỉ dùng khi tạo/cập nhật, không trả về trong response
    private boolean enabled;
    private LocalDateTime verificationCodeExpiresAt;
    private Set<String> roles; // Danh sách tên vai trò
}