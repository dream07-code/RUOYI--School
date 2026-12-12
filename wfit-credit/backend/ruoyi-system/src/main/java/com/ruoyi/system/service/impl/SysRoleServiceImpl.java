package com.ruoyi.system.service.impl;

import com.ruoyi.common.core.domain.entity.SysRole;
import com.ruoyi.system.mapper.SysRoleMapper;
import com.ruoyi.system.service.ISysRoleService;
import org.springframework.stereotype.Service;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

@Service
public class SysRoleServiceImpl implements ISysRoleService {

    private final SysRoleMapper roleMapper;

    public SysRoleServiceImpl(SysRoleMapper roleMapper) {
        this.roleMapper = roleMapper;
    }

    @Override
    public Set<String> selectRolePermissionByUserId(Long userId) {
        List<SysRole> roles = roleMapper.selectRolesByUserId(userId);
        Set<String> permsSet = new LinkedHashSet<>();
        for (SysRole role : roles) {
            if (role.getRoleKey() != null && !role.getRoleKey().isBlank()) {
                permsSet.add(role.getRoleKey().trim());
            }
        }
        return permsSet;
    }
}
