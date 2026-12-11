package com.ruoyi.kechuang.security;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.ruoyi.common.core.domain.entity.SysUser;
import com.ruoyi.common.core.domain.model.LoginUser;
import com.ruoyi.common.utils.SecurityUtils;
import com.ruoyi.kechuang.common.api.ErrorCode;
import com.ruoyi.kechuang.common.exception.ApiException;
import com.ruoyi.kechuang.dao.AppUserMapper;
import com.ruoyi.kechuang.dao.LeaderDirectionScopeMapper;
import com.ruoyi.kechuang.entity.AppUser;
import com.ruoyi.kechuang.entity.LeaderDirectionScope;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Component;

/**
 * 若依认证到科创业务身份（{@code app_user}）的桥接器。
 *
 * <p>登录与 JWT 校验完全由若依负责；请求进入 {@code /kechuang/**} 后，按若依当前登录名
 * （{@code sys_user.user_name}）匹配 {@code app_user.account}：
 * <ul>
 *   <li>若依超级管理员（{@code sysUser.isAdmin()}）若尚未在 {@code app_user} 建档，自动懒创建为
 *       {@code COLLEGE_ADMIN}，保证外键与审计记录完整可用；</li>
 *   <li>普通账号按 {@code app_user} 中的角色、成员关联与方向负责人授权范围解析 {@link SessionPrincipal}。</li>
 * </ul>
 */
@Component
public class KechuangIdentityResolver {

    private static final String RUOYI_DELEGATED_PASSWORD = "{ruoyi-delegated}";

    private final AppUserMapper appUserMapper;
    private final LeaderDirectionScopeMapper leaderScopeMapper;

    public KechuangIdentityResolver(
            AppUserMapper appUserMapper, LeaderDirectionScopeMapper leaderScopeMapper) {
        this.appUserMapper = appUserMapper;
        this.leaderScopeMapper = leaderScopeMapper;
    }

    public SessionPrincipal resolveCurrentUser() {
        LoginUser loginUser;
        try {
            loginUser = SecurityUtils.getLoginUser();
        } catch (Exception ex) {
            throw ApiException.unauthorized();
        }
        if (loginUser == null || loginUser.getUser() == null) {
            throw ApiException.unauthorized();
        }
        return resolveForSysUser(loginUser.getUser());
    }

    public AppUser resolveAppUser() {
        LoginUser loginUser;
        try {
            loginUser = SecurityUtils.getLoginUser();
        } catch (Exception ex) {
            throw ApiException.unauthorized();
        }
        if (loginUser == null || loginUser.getUser() == null) {
            throw ApiException.unauthorized();
        }
        return findOrProvisionAppUser(loginUser.getUser());
    }

    private SessionPrincipal resolveForSysUser(SysUser sysUser) {
        AppUser appUser = findOrProvisionAppUser(sysUser);
        if (!"ENABLED".equals(appUser.getStatus())) {
            throw ApiException.forbidden();
        }
        List<Long> managedDirections = List.of();
        if ("DIRECTION_LEADER".equals(appUser.getRole())) {
            managedDirections = leaderScopeMapper
                    .selectList(
                            Wrappers.<LeaderDirectionScope>lambdaQuery()
                                    .eq(LeaderDirectionScope::getUserId, appUser.getId())
                                    .orderByAsc(LeaderDirectionScope::getDirectionId))
                    .stream()
                    .map(LeaderDirectionScope::getDirectionId)
                    .toList();
        }
        return new SessionPrincipal(
                appUser.getId(),
                appUser.getMemberId(),
                appUser.getRole(),
                managedDirections,
                false,
                appUser.getAuthRevision() == null ? 1L : appUser.getAuthRevision(),
                0L);
    }

    private AppUser findOrProvisionAppUser(SysUser sysUser) {
        String username = sysUser.getUserName();
        AppUser existing = appUserMapper.selectOne(
                Wrappers.<AppUser>lambdaQuery().eq(AppUser::getAccount, username));
        if (existing != null) {
            return existing;
        }
        if (sysUser.isAdmin()) {
            return provisionCollegeAdmin(sysUser);
        }
        throw ApiException.forbidden();
    }

    private AppUser provisionCollegeAdmin(SysUser sysUser) {
        LocalDateTime now = LocalDateTime.now(ZoneOffset.UTC);
        AppUser admin = new AppUser();
        admin.setAccount(sysUser.getUserName());
        admin.setMemberId(null);
        admin.setPasswordHash(RUOYI_DELEGATED_PASSWORD);
        admin.setRole("COLLEGE_ADMIN");
        admin.setMustChangePassword(false);
        admin.setStatus("ENABLED");
        String displayName = sysUser.getNickName();
        admin.setDisplayName(
                displayName != null && !displayName.isBlank() ? displayName : sysUser.getUserName());
        admin.setAuthRevision(1L);
        admin.setLastLoginAt(now);
        admin.setVersion(1L);
        admin.setCreatedAt(now);
        admin.setUpdatedAt(now);
        try {
            appUserMapper.insert(admin);
            return admin;
        } catch (DuplicateKeyException ignored) {
            AppUser concurrent = appUserMapper.selectOne(
                    Wrappers.<AppUser>lambdaQuery().eq(AppUser::getAccount, sysUser.getUserName()));
            if (concurrent != null) {
                return concurrent;
            }
            throw new ApiException(500, ErrorCode.INTERNAL_ERROR);
        }
    }
}
