package com.ruoyi.credit.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.ruoyi.credit.common.error.ErrorCode;
import com.ruoyi.credit.common.exception.BizException;
import com.ruoyi.credit.config.AppProperties;
import com.ruoyi.credit.domain.entity.User;
import com.ruoyi.credit.domain.enums.RoleEnum;
import com.ruoyi.credit.domain.enums.StatusEnum;
import com.ruoyi.credit.mapper.UserMapper;
import com.ruoyi.credit.service.AccountService;
import com.ruoyi.system.service.ISysUserService;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AccountServiceImpl implements AccountService {

    private final UserMapper userMapper;
    private final ISysUserService sysUserService;
    private final PasswordEncoder passwordEncoder;
    private final AppProperties appProperties;

    public AccountServiceImpl(UserMapper userMapper,
                              ISysUserService sysUserService,
                              PasswordEncoder passwordEncoder,
                              AppProperties appProperties) {
        this.userMapper = userMapper;
        this.sysUserService = sysUserService;
        this.passwordEncoder = passwordEncoder;
        this.appProperties = appProperties;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long createAccount(String account, String name, RoleEnum role) {
        if (userMapper.exists(Wrappers.<User>lambdaQuery().eq(User::getAccount, account))) {
            throw new BizException(ErrorCode.DUPLICATE_DATA, "账号已存在：" + account);
        }

        String encoded = passwordEncoder.encode(
                appProperties.getImportSettings().resolveInitialPassword(account));

        User user = new User();
        user.setAccount(account);
        user.setName(name);
        user.setRole(role);
        user.setStatus(StatusEnum.ACTIVE);
        user.setMustChangePassword(true);
        user.setPasswordHash(encoded);
        userMapper.insert(user);

        // 同步写入若依标准 sys_user 与 sys_user_role（保持相同主键 user_id = user.id）
        sysUserService.syncUserWithRole(user.getId(), account, name, encoded, "0", role.name());
        return user.getId();
    }
}
