package com.ruoyi.system.service;

import com.ruoyi.common.core.domain.entity.SysUser;

public interface ISysUserService {

    SysUser selectUserByUserName(String userName);

    SysUser selectUserById(Long userId);

    void syncUserWithRole(Long userId, String userName, String nickName, String encodedPassword, String status, String roleKey);

    void updatePassword(Long userId, String encodedPassword);

    void updateStatus(Long userId, String status);

    void updateLoginInfo(Long userId, String ipaddr);
}
