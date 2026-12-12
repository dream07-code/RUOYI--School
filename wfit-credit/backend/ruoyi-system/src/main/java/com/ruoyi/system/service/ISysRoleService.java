package com.ruoyi.system.service;

import java.util.Set;

public interface ISysRoleService {

    Set<String> selectRolePermissionByUserId(Long userId);
}
