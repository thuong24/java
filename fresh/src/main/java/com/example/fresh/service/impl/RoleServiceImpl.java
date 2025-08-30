package com.example.fresh.service.impl;

import com.example.fresh.dto.RoleDto;
import com.example.fresh.mapper.RoleMapper;
import com.example.fresh.repository.IRoleRepository;
import com.example.fresh.service.RoleService;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.stream.Collectors;

@Service
public class RoleServiceImpl implements RoleService {

    private final IRoleRepository roleRepository;
    private final RoleMapper roleMapper;

    public RoleServiceImpl(IRoleRepository roleRepository, RoleMapper roleMapper) {
        this.roleRepository = roleRepository;
        this.roleMapper = roleMapper;
    }

    @Override
    public List<RoleDto> getAllRoles() {
        return roleRepository.findAll()
                .stream()
                .map(roleMapper::toDto)
                .collect(Collectors.toList());
    }
}