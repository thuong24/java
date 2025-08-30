package com.example.fresh.mapper;

import com.example.fresh.dto.UserDto;
import com.example.fresh.entity.User;
import com.example.fresh.entity.UserRole;
import org.springframework.stereotype.Component;

import java.util.stream.Collectors;

@Component
public class UserMapper {

    public UserDto toDto(User user) {
        UserDto dto = new UserDto();
        dto.setId(user.getId());
        dto.setUsername(user.getUsername());
        dto.setEmail(user.getEmail());
        dto.setEnabled(user.isEnabled());
        dto.setVerificationCodeExpiresAt(user.getVerificationCodeExpiresAt());
        dto.setRoles(user.getUserRoles().stream()
                .filter(UserRole::isStatus)
                .map(userRole -> userRole.getRole().getName())
                .collect(Collectors.toSet()));
        return dto;
    }

    public User toEntity(UserDto dto) {
        User user = new User();
        user.setId(dto.getId());
        user.setUsername(dto.getUsername());
        user.setEmail(dto.getEmail());
        user.setPassword(dto.getPassword());
        user.setEnabled(dto.isEnabled());
        user.setVerificationCodeExpiresAt(dto.getVerificationCodeExpiresAt());
        return user;
    }
}