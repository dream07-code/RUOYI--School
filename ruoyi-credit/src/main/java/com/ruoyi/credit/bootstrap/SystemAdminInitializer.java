package com.ruoyi.credit.bootstrap;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.ruoyi.credit.config.AppProperties;
import com.ruoyi.credit.domain.entity.User;
import com.ruoyi.credit.domain.enums.RoleEnum;
import com.ruoyi.credit.domain.enums.StatusEnum;
import com.ruoyi.credit.dao.UserMapper;
import com.ruoyi.credit.security.CreditSysUserSync;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.security.SecureRandom;

/**
 * 种子数据：系统管理员账号。
 * 初始密码由配置提供，未配置则随机生成并打印一次；标记为「首次登录强制修改」，并同步写入 sys_user 与 sys_user_role。
 */
@Component
@ConditionalOnProperty(prefix = "app.init-admin", name = "enabled", havingValue = "true")
public class SystemAdminInitializer implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(SystemAdminInitializer.class);
    private static final String PASSWORD_ALPHABET =
            "ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnopqrstuvwxyz23456789@#%";

    private final UserMapper userMapper;
    private final CreditSysUserSync sysUserSync;
    private final PasswordEncoder passwordEncoder;
    private final AppProperties properties;
    private final SecureRandom random = new SecureRandom();

    public SystemAdminInitializer(UserMapper userMapper,
                                  CreditSysUserSync sysUserSync,
                                  PasswordEncoder passwordEncoder,
                                  AppProperties properties) {
        this.userMapper = userMapper;
        this.sysUserSync = sysUserSync;
        this.passwordEncoder = passwordEncoder;
        this.properties = properties;
    }

    @Override
    public void run(ApplicationArguments args) {
        User existing = userMapper.selectOne(
                Wrappers.<User>lambdaQuery().eq(User::getRole, RoleEnum.SYSTEM_ADMIN).last("LIMIT 1"));
        if (existing != null) {
            // 确保若依 sys_user / sys_user_role 中也存在该超管
            sysUserSync.sync(
                    existing.getId(),
                    existing.getAccount(),
                    existing.getName(),
                    existing.getPasswordHash(),
                    existing.getStatus() == StatusEnum.DISABLED ? "1" : "0",
                    RoleEnum.SYSTEM_ADMIN.name()
            );
            return;
        }

        AppProperties.InitAdmin config = properties.getInitAdmin();
        String rawPassword = config.getPassword();
        if (!StringUtils.hasText(rawPassword)) {
            rawPassword = randomPassword();
            log.warn("未配置 app.init-admin.password，已为账号 [{}] 生成随机初始密码：{}（仅本次打印，请立即登录修改）",
                    config.getAccount(), rawPassword);
        }

        String encoded = passwordEncoder.encode(rawPassword);
        User admin = new User();
        admin.setAccount(config.getAccount());
        admin.setPasswordHash(encoded);
        admin.setName(config.getName());
        admin.setRole(RoleEnum.SYSTEM_ADMIN);
        admin.setStatus(StatusEnum.ACTIVE);
        admin.setMustChangePassword(true);
        userMapper.insert(admin);

        sysUserSync.sync(admin.getId(), admin.getAccount(), admin.getName(),
                encoded, "0", RoleEnum.SYSTEM_ADMIN.name());

        log.info("已创建系统管理员账号 [{}]，首次登录须修改初始密码", config.getAccount());
    }

    private String randomPassword() {
        StringBuilder sb = new StringBuilder(16);
        for (int i = 0; i < 16; i++) {
            sb.append(PASSWORD_ALPHABET.charAt(random.nextInt(PASSWORD_ALPHABET.length())));
        }
        return sb.toString();
    }
}
