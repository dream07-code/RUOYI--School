package com.ruoyi.credit.security;

import com.ruoyi.common.core.domain.entity.SysRole;
import com.ruoyi.common.core.domain.entity.SysUser;
import com.ruoyi.system.domain.SysUserRole;
import com.ruoyi.system.mapper.SysRoleMapper;
import com.ruoyi.system.mapper.SysUserRoleMapper;
import com.ruoyi.system.service.ISysUserService;
import java.util.List;
import java.util.Objects;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/**
 * 把学分申报的业务账号同步为若依 {@code sys_user} + {@code sys_user_role}。
 *
 * <p>上游工程给 {@code ISysUserService} 加了 {@code syncUserWithRole(...)} 方法（改了若依源码）；
 * 本仓库遵循「零改动若依」约束，因此用若依**现有**接口在本模块内实现同样语义：
 * <ul>
 *   <li>账号不存在 → {@code insertUser}（业务 {@code user.id} 与 {@code sys_user.user_id} 对齐，保持上游主键约定）</li>
 *   <li>账号已存在 → 覆盖昵称/密码/状态（不改 roles，避免连带清空其它角色绑定）</li>
 *   <li>角色 → 按 {@code role_key} 查 {@code sys_role}，再重建该账号在**本模块角色**上的绑定</li>
 * </ul>
 *
 * <p>若目标角色不存在（未执行 {@code sql/credit/02_ruoyi_menu.sql}），只告警不阻断业务。
 */
@Component
public class CreditSysUserSync {

    private static final Logger log = LoggerFactory.getLogger(CreditSysUserSync.class);

    /** 本模块自己的角色 key（与 sql/credit/02_ruoyi_menu.sql 一致）。 */
    private static final List<String> CREDIT_ROLE_KEYS =
            List.of("STUDENT", "TEACHER", "COLLEGE_ADMIN", "STUDENT_AFFAIRS_ADMIN");

    private final ISysUserService sysUserService;
    private final SysRoleMapper sysRoleMapper;
    private final SysUserRoleMapper sysUserRoleMapper;

    public CreditSysUserSync(ISysUserService sysUserService,
                             SysRoleMapper sysRoleMapper,
                             SysUserRoleMapper sysUserRoleMapper) {
        this.sysUserService = sysUserService;
        this.sysRoleMapper = sysRoleMapper;
        this.sysUserRoleMapper = sysUserRoleMapper;
    }

    /**
     * @param userId          业务 user.id（作为 sys_user.user_id，保持上游一致）
     * @param account         登录名
     * @param nickName        显示名
     * @param encodedPassword 已编码的密码（BCrypt）
     * @param status          "0" 正常 / "1" 停用
     * @param businessRole    业务角色枚举名（STUDENT / TEACHER / COLLEGE_ADMIN / STUDENT_AFFAIRS_ADMIN / SYSTEM_ADMIN）
     */
    public void sync(Long userId, String account, String nickName, String encodedPassword,
                     String status, String businessRole) {
        if (account == null || account.isBlank()) {
            return;
        }
        SysUser existing = sysUserService.selectUserByUserName(account);
        if (existing == null) {
            SysUser sysUser = new SysUser();
            if (userId != null) {
                sysUser.setUserId(userId);
            }
            sysUser.setUserName(account);
            sysUser.setNickName(nickName != null && !nickName.isBlank() ? nickName : account);
            sysUser.setPassword(encodedPassword);
            sysUser.setStatus(status);
            sysUser.setCreateBy("credit");
            sysUserService.insertUser(sysUser);
            existing = sysUserService.selectUserByUserName(account);
        } else {
            SysUser patch = new SysUser();
            patch.setUserId(existing.getUserId());
            patch.setNickName(nickName != null && !nickName.isBlank() ? nickName : existing.getNickName());
            patch.setPassword(encodedPassword);
            patch.setStatus(status);
            sysUserService.updateUserProfile(patch);
        }
        if (existing != null) {
            bindRole(existing.getUserId(), businessRole);
        }
    }

    /** 按业务角色绑定 sys_user_role（先清本模块的 4 个角色，再插目标角色）。 */
    private void bindRole(Long userId, String businessRole) {
        String roleKey = toRoleKey(businessRole);
        if (userId == null || roleKey == null) {
            return;
        }
        Long roleId = findRoleId(roleKey);
        if (roleId == null) {
            log.warn("未找到若依角色 [{}]，跳过账号 {} 的角色绑定（请先执行 sql/credit/02_ruoyi_menu.sql）",
                    roleKey, userId);
            return;
        }
        for (String key : CREDIT_ROLE_KEYS) {
            Long other = findRoleId(key);
            if (other != null) {
                SysUserRole link = new SysUserRole();
                link.setUserId(userId);
                link.setRoleId(other);
                sysUserRoleMapper.deleteUserRoleInfo(link);
            }
        }
        SysUserRole link = new SysUserRole();
        link.setUserId(userId);
        link.setRoleId(roleId);
        sysUserRoleMapper.batchUserRole(List.of(link));
    }

    private Long findRoleId(String roleKey) {
        SysRole probe = new SysRole();
        probe.setRoleKey(roleKey);
        List<SysRole> roles = sysRoleMapper.selectRoleList(probe);
        return roles.stream()
                .filter(r -> Objects.equals(roleKey, r.getRoleKey()))
                .map(SysRole::getRoleId)
                .findFirst()
                .orElse(null);
    }

    /** 业务角色 → 若依 role_key；SYSTEM_ADMIN 由若依超管承担，不另建角色。 */
    private static String toRoleKey(String businessRole) {
        return switch (businessRole) {
            // role_key 与 RoleEnum 同名（SecurityUtils.currentRole 依赖精确匹配）
            case "STUDENT" -> "STUDENT";
            case "TEACHER" -> "TEACHER";
            case "COLLEGE_ADMIN" -> "COLLEGE_ADMIN";
            case "STUDENT_AFFAIRS_ADMIN" -> "STUDENT_AFFAIRS_ADMIN";
            case "SYSTEM_ADMIN" -> "admin";
            default -> null;
        };
    }
}
