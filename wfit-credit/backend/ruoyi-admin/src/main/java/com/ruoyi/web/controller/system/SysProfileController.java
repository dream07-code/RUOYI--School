package com.ruoyi.web.controller.system;

import com.ruoyi.common.annotation.Log;
import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.common.core.domain.entity.SysUser;
import com.ruoyi.common.core.spi.PasswordChangePolicy;
import com.ruoyi.common.enums.BusinessType;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.common.utils.SecurityUtils;
import com.ruoyi.system.service.ISysUserService;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * 若依个人中心控制器（密码修改同步维护 sys_user 与 user）
 */
@RestController
@RequestMapping("/system/user/profile")
public class SysProfileController extends BaseController {

    private final ISysUserService userService;
    private final PasswordEncoder passwordEncoder;
    private final ObjectProvider<PasswordChangePolicy> passwordPolicyProvider;

    public SysProfileController(ISysUserService userService,
                                PasswordEncoder passwordEncoder,
                                ObjectProvider<PasswordChangePolicy> passwordPolicyProvider) {
        this.userService = userService;
        this.passwordEncoder = passwordEncoder;
        this.passwordPolicyProvider = passwordPolicyProvider;
    }

    @PutMapping("/updatePwd")
    @Log(title = "修改密码", businessType = BusinessType.UPDATE, isSaveRequestData = false)
    @Transactional(rollbackFor = Exception.class)
    public AjaxResult updatePwd(@RequestBody Map<String, String> body) {
        String oldPassword = body.get("oldPassword");
        String newPassword = body.get("newPassword");
        if (!StringUtils.hasText(oldPassword) || !StringUtils.hasText(newPassword)) {
            throw new ServiceException("原密码和新密码不能为空", 40001);
        }
        if (newPassword.length() < 6 || newPassword.length() > 64) {
            throw new ServiceException("新密码长度须在 6~64 个字符之间", 40001);
        }

        Long userId = SecurityUtils.getUserId();
        SysUser user = userService.selectUserById(userId);
        if (user == null) {
            throw new ServiceException("用户不存在", 401);
        }
        if (!passwordEncoder.matches(oldPassword, user.getPassword())) {
            throw new ServiceException("原密码错误", 40001);
        }
        if (passwordEncoder.matches(newPassword, user.getPassword())) {
            throw new ServiceException("新密码不能与原密码相同", 40001);
        }

        String encoded = passwordEncoder.encode(newPassword);
        userService.updatePassword(userId, encoded);

        PasswordChangePolicy policy = passwordPolicyProvider.getIfAvailable();
        if (policy != null) {
            policy.onPasswordChanged(userId, encoded);
        }
        return success();
    }
}
