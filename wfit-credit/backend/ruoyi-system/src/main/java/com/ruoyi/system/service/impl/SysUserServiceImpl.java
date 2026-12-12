package com.ruoyi.system.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.ruoyi.common.core.domain.entity.SysRole;
import com.ruoyi.common.core.domain.entity.SysUser;
import com.ruoyi.system.mapper.SysRoleMapper;
import com.ruoyi.system.mapper.SysUserMapper;
import com.ruoyi.system.service.ISysUserService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

@Service
public class SysUserServiceImpl implements ISysUserService {

    private final SysUserMapper userMapper;
    private final SysRoleMapper roleMapper;

    public SysUserServiceImpl(SysUserMapper userMapper, SysRoleMapper roleMapper) {
        this.userMapper = userMapper;
        this.roleMapper = roleMapper;
    }

    @Override
    public SysUser selectUserByUserName(String userName) {
        SysUser user = userMapper.selectUserByUserName(userName);
        if (user != null) {
            user.setRoles(roleMapper.selectRolesByUserId(user.getUserId()));
        }
        return user;
    }

    @Override
    public SysUser selectUserById(Long userId) {
        SysUser user = userMapper.selectById(userId);
        if (user != null) {
            user.setRoles(roleMapper.selectRolesByUserId(user.getUserId()));
        }
        return user;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void syncUserWithRole(Long userId, String userName, String nickName, String encodedPassword,
                                 String status, String roleKey) {
        SysUser sysUser = new SysUser();
        sysUser.setUserId(userId);
        sysUser.setUserName(userName);
        sysUser.setNickName(nickName);
        sysUser.setPassword(encodedPassword);
        sysUser.setStatus(status);
        userMapper.upsertUserWithId(sysUser);

        if (roleKey != null && !roleKey.isBlank()) {
            SysRole role = roleMapper.selectRoleByKey(roleKey);
            if (role != null) {
                userMapper.deleteUserRoles(userId);
                userMapper.insertUserRole(userId, role.getRoleId());
            }
        }
    }

    @Override
    public void updatePassword(Long userId, String encodedPassword) {
        userMapper.update(null, Wrappers.<SysUser>lambdaUpdate()
                .eq(SysUser::getUserId, userId)
                .set(SysUser::getPassword, encodedPassword)
                .set(SysUser::getUpdateTime, LocalDateTime.now()));
    }

    @Override
    public void updateStatus(Long userId, String status) {
        userMapper.update(null, Wrappers.<SysUser>lambdaUpdate()
                .eq(SysUser::getUserId, userId)
                .set(SysUser::getStatus, status)
                .set(SysUser::getUpdateTime, LocalDateTime.now()));
    }

    @Override
    public void updateLoginInfo(Long userId, String ipaddr) {
        userMapper.update(null, Wrappers.<SysUser>lambdaUpdate()
                .eq(SysUser::getUserId, userId)
                .set(SysUser::getLoginIp, ipaddr)
                .set(SysUser::getLoginDate, LocalDateTime.now()));
    }
}
