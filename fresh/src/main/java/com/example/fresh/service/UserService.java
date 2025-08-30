package com.example.fresh.service;

import com.example.fresh.dto.UserDto;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface UserService {
    UserDto getUserById(Long id);
    UserDto getUserByEmail(String email);
    Page<UserDto> getAllUsers(Pageable pageable);
    Page<UserDto> searchUsersByUsername(String username, Pageable pageable);
    UserDto updateUser(Long id, UserDto userDto);
    void deleteUser(Long id);
    void assignRole(Long userId, String roleName);
    void removeRole(Long userId, String roleName);
}