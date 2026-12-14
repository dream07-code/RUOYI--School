package com.ruoyi.kechuang.security;

import com.ruoyi.common.core.domain.entity.SysUser;
import com.ruoyi.common.core.domain.entity.SysRole;
import com.ruoyi.system.domain.SysUserRole;
import com.ruoyi.system.mapper.SysRoleMapper;
import com.ruoyi.system.mapper.SysUserRoleMapper;
import com.ruoyi.system.service.ISysUserService;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/**
 * 把科创业务身份（{@code app_user.role}）同步到若依的 {@code sys_user_role}。
 *
 * <p>为什么需要：科创的权限判定发生在业务层（{@code SessionPrincipal} + 各 *ScopePolicy），
 * 但**前端侧边栏来自若依的 {@code getRouters}**，而若依按 {@code sys_role_menu} 授权出菜单。
 * 若账号没有绑定角色，登录后 {@code getRouters} 返回空数组，科创模块的菜单一个都不显示。
 *
 * <p>角色约定（与 {@code sql/kechuang/03_ruoyi_roles.sql} 保持一致）：
 * <ul>
 *   <li>{@link #STUDENT_ROLE_ID}=100：科创学生</li>
 *   <li>{@link #LEADER_ROLE_ID}=101：科创方向负责人</li>
 * </ul>
 *
 * <p>学院管理员（{@code COLLEGE_ADMIN}，即若依超管）不绑定这两个角色——若依对超管直接放行全部菜单。
 */
@Component
public class KechuangRoleBinding {

    private static final Logger log = LoggerFactory.getLogger(KechuangRoleBinding.class);

    public static final long STUDENT_ROLE_ID = 100L;
    public static final long LEADER_ROLE_ID = 101L;

    /** 初始化脚本缺失时的提示语，日志里直接给出可执行命令。 */
    private static final String MISSING_ROLE_HINT =
            "若依角色 [{}] 不存在，账号 {} 将无法显示科创菜单。请先执行 "
                    + "sql/kechuang/03_ruoyi_roles.sql（README《二、快速启动 / 初始化数据库》），再让用户重新登录。";

    private final SysUserRoleMapper userRoleMapper;
    private final ISysUserService sysUserService;
    private final SysRoleMapper sysRoleMapper;

    public KechuangRoleBinding(SysUserRoleMapper userRoleMapper, ISysUserService sysUserService,
                               SysRoleMapper sysRoleMapper) {
        this.userRoleMapper = userRoleMapper;
        this.sysUserService = sysUserService;
        this.sysRoleMapper = sysRoleMapper;
    }

    /**
     * 按科创业务角色重绑若依角色：先清掉 100/101 的旧绑定，再插入目标角色。
     * 账号不存在或为学院管理员时静默跳过（不影响主流程）。
     */
    public void syncForAccount(String account, String appRole) {
        if (account == null || account.isBlank()) {
            return;
        }
        SysUser sysUser = sysUserService.selectUserByUserName(account);
        if (sysUser == null || sysUser.getUserId() == null) {
            log.debug("skip role binding: sys_user not found for account={}", account);
            return;
        }
        Long userId = sysUser.getUserId();
        Long target = targetRole(appRole);
        for (Long roleId : List.of(STUDENT_ROLE_ID, LEADER_ROLE_ID)) {
            SysUserRole existing = new SysUserRole();
            existing.setUserId(userId);
            existing.setRoleId(roleId);
            userRoleMapper.deleteUserRoleInfo(existing);
        }
        if (target == null) {
            return;
        }
        if (!roleExists(target)) {
            // 早期版本会直接插入悬空 role_id，结果账号能登录但侧边栏全空，排查成本极高。
            log.error(MISSING_ROLE_HINT, target, account);
            return;
        }
        SysUserRole link = new SysUserRole();
        link.setUserId(userId);
        link.setRoleId(target);
        userRoleMapper.batchUserRole(List.of(link));
    }

    /** 新建成员账号后绑定学生角色。 */
    public void bindStudent(String account) {
        syncForAccount(account, "STUDENT");
    }

    /** 任命负责人后切换为负责人角色。 */
    public void bindLeader(String account) {
        syncForAccount(account, "DIRECTION_LEADER");
    }

    private boolean roleExists(long roleId) {
        SysRole probe = new SysRole();
        probe.setRoleId(roleId);
        return sysRoleMapper.selectRoleList(probe).stream()
                .anyMatch(r -> roleId == (r.getRoleId() == null ? -1 : r.getRoleId()));
    }

    private static Long targetRole(String appRole) {
        if ("DIRECTION_LEADER".equals(appRole)) {
            return LEADER_ROLE_ID;
        }
        if ("STUDENT".equals(appRole)) {
            return STUDENT_ROLE_ID;
        }
        return null;
    }
}
