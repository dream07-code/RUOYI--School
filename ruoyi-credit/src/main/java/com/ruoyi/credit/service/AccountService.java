package com.ruoyi.credit.service;

import com.ruoyi.credit.domain.enums.RoleEnum;

/**
 * 登录账号创建：学生/教师档案导入时按角色自动建号（SPEC 5.6「登录账号为学号」）。
 */
public interface AccountService {

    /**
     * 创建登录账号，初始密码按部署配置推导（app.import-settings.initial-password），
     * 一律置为首次登录须修改密码。
     *
     * @return 新建 user.id
     */
    Long createAccount(String account, String name, RoleEnum role);
}
