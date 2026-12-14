package com.ruoyi.credit.controller;

import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.credit.dao.UserMapper;
import com.ruoyi.credit.domain.entity.User;
import com.ruoyi.credit.security.CreditUserPolicyAndProfileProvider;
import com.ruoyi.credit.security.SecurityUtils;
import java.util.LinkedHashMap;
import java.util.Map;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 当前登录账号在学分模块中的身份与档案。
 *
 * <p>上游工程通过若依 SPI 把这些字段挂到 {@code /getInfo}；本仓库零改动若依核心，
 * 因此由本接口单独提供，前端登录后拉取一次即可。
 */
@RestController("creditMeController")
@RequestMapping("/credit/me")
public class CreditMeController {

    private final CreditUserPolicyAndProfileProvider profileProvider;
    private final UserMapper userMapper;

    public CreditMeController(CreditUserPolicyAndProfileProvider profileProvider,
                              UserMapper userMapper) {
        this.profileProvider = profileProvider;
        this.userMapper = userMapper;
    }

    @GetMapping
    public AjaxResult me() {
        Long userId = SecurityUtils.currentUserIdOrNull();
        if (userId == null) {
            return AjaxResult.error(401, "登录已失效，请重新登录");
        }
        User user = userMapper.selectById(userId);
        if (user == null) {
            // 若依账号存在但学分模块里还没有业务身份（如学院管理员首次进入）
            return AjaxResult.error(40301, "当前账号尚未开通学分申报身份");
        }
        Map<String, Object> extra = profileProvider.loadExtraInfo(userId);
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("userId", String.valueOf(userId));
        data.put("account", user.getAccount());
        data.put("name", user.getName());
        data.put("role", user.getRole() != null ? user.getRole().name() : null);
        data.put("mustChangePassword", extra.get("mustChangePassword"));
        data.put("profile", extra.get("profile"));
        return AjaxResult.success(data);
    }

    /**
     * 若依侧改密成功后由前端调用，清掉模块内的强制改密标记并同步密码哈希。
     * （上游用 PasswordChangePolicy SPI 实现，本仓库改为显式接口。）
     */
    @PostMapping("/password-changed")
    public AjaxResult passwordChanged() {
        Long userId = SecurityUtils.currentUserIdOrNull();
        if (userId == null) {
            return AjaxResult.error(401, "登录已失效，请重新登录");
        }
        User user = userMapper.selectById(userId);
        if (user != null && Boolean.TRUE.equals(user.getMustChangePassword())) {
            User update = new User();
            update.setId(userId);
            update.setMustChangePassword(false);
            userMapper.updateById(update);
        }
        return AjaxResult.success();
    }
}
