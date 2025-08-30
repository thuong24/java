package com.example.fresh.mapper;

import com.example.fresh.dto.RoleDto;
import com.example.fresh.entity.Role;
import org.springframework.stereotype.Component;

@Component
public class RoleMapper {

    public RoleDto toDto(Role role) {
        RoleDto dto = new RoleDto();
        dto.setId(role.getId());
        dto.setName(role.getName());
        dto.setStatus(role.isStatus());
        return dto;
    }

    public Role toEntity(RoleDto dto) {
        Role role = new Role();
        role.setId(dto.getId());
        role.setName(dto.getName());
        role.setStatus(dto.isStatus());
        return role;
    }
}