package com.example.fresh.service.impl;

import com.example.fresh.dto.UserDto;
import com.example.fresh.entity.Role;
import com.example.fresh.entity.User;
import com.example.fresh.entity.UserRole;
import com.example.fresh.exception.InvalidUserDataException;
import com.example.fresh.exception.UserNotFoundException;
import com.example.fresh.mapper.UserMapper;
import com.example.fresh.repository.CartRepository;
import com.example.fresh.repository.IRoleRepository;
import com.example.fresh.repository.IUserRepository;
import com.example.fresh.repository.IUserRoleRepository;
import com.example.fresh.service.UserService;

import java.util.Optional;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
public class UserServiceImpl implements UserService {

    private final IUserRepository userRepository;
    private final IRoleRepository roleRepository;
    private final IUserRoleRepository userRoleRepository;
    private final CartRepository cartRepository;
    private final UserMapper userMapper;
    private final PasswordEncoder passwordEncoder;

    public UserServiceImpl(IUserRepository userRepository, IRoleRepository roleRepository,
                           IUserRoleRepository userRoleRepository, CartRepository cartRepository,
                           UserMapper userMapper, PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.userRoleRepository = userRoleRepository;
        this.cartRepository = cartRepository;
        this.userMapper = userMapper;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public UserDto getUserById(Long id) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> new UserNotFoundException(id));
        return userMapper.toDto(user);
    }

    @Override
    public UserDto getUserByEmail(String email) {
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new UserNotFoundException("Không tìm thấy người dùng với email: " + email));
        return userMapper.toDto(user);
    }

    @Override
    public Page<UserDto> getAllUsers(Pageable pageable) {
        return userRepository.findAll(pageable)
                .map(userMapper::toDto);
    }

    @Override
    public Page<UserDto> searchUsersByUsername(String username, Pageable pageable) {
        return userRepository.findByUsernameContainingIgnoreCase(username, pageable)
                .map(userMapper::toDto);
    }

    @Override
    public UserDto updateUser(Long id, UserDto userDto) {
        User existingUser = userRepository.findById(id)
                .orElseThrow(() -> new UserNotFoundException(id));
        validateUserData(userDto, id);
        try {
            User updatedUser = userMapper.toEntity(userDto);
            updatedUser.setId(id);
            if (userDto.getPassword() != null && !userDto.getPassword().isEmpty()) {
                updatedUser.setPassword(passwordEncoder.encode(userDto.getPassword()));
            } else {
                updatedUser.setPassword(existingUser.getPassword());
            }
            updatedUser.setVerificationCode(existingUser.getVerificationCode());
            updatedUser.setVerificationCodeExpiresAt(existingUser.getVerificationCodeExpiresAt());
            updatedUser.setEnabled(existingUser.isEnabled());
            User savedUser = userRepository.save(updatedUser);
            return userMapper.toDto(savedUser);
        } catch (DataIntegrityViolationException e) {
            throw new InvalidUserDataException("Username hoặc email đã tồn tại");
        }
    }

    @Override
    public void deleteUser(Long id) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> new UserNotFoundException(id));
        cartRepository.findByUserId(id).ifPresent(cart -> cartRepository.delete(cart));
        userRepository.delete(user);
    }

    @Override
    public void assignRole(Long userId, String roleName) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new UserNotFoundException(userId));
        Role role = roleRepository.findByName(roleName)
                .orElseThrow(() -> new InvalidUserDataException("Không tìm thấy vai trò: " + roleName));
        Optional<UserRole> existingUserRole = userRoleRepository.findByUserIdAndRoleId(userId, role.getId());
        if (existingUserRole.isPresent()) {
            throw new InvalidUserDataException("Người dùng đã có vai trò này");
        }
        UserRole userRole = new UserRole();
        userRole.setUser(user);
        userRole.setRole(role);
        userRole.setStatus(true);
        userRoleRepository.save(userRole);
    }

    @Override
    public void removeRole(Long userId, String roleName) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new UserNotFoundException(userId));
        Role role = roleRepository.findByName(roleName)
                .orElseThrow(() -> new InvalidUserDataException("Không tìm thấy vai trò: " + roleName));
        UserRole userRole = userRoleRepository.findByUserIdAndRoleId(userId, role.getId())
                .orElseThrow(() -> new InvalidUserDataException("Người dùng không có vai trò này"));
        userRoleRepository.delete(userRole);
    }

    private void validateUserData(UserDto userDto, Long id) {
        if (userDto.getUsername() == null || userDto.getUsername().trim().isEmpty()) {
            throw new InvalidUserDataException("Tên người dùng không được để trống");
        }
        if (userDto.getEmail() == null || userDto.getEmail().trim().isEmpty()) {
            throw new InvalidUserDataException("Email không được để trống");
        }      
        Optional<User> existingUserByEmail = userRepository.findByEmail(userDto.getEmail());
        if (existingUserByEmail.isPresent() && !existingUserByEmail.get().getId().equals(id)) {
            throw new InvalidUserDataException("Email đã tồn tại");
        }
    }
}