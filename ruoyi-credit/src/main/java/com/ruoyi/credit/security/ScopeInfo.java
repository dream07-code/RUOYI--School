package com.ruoyi.credit.security;

import com.ruoyi.credit.domain.enums.RoleEnum;

import java.util.List;

/**
 * 当前登录用户的数据范围解析结果，供 DataScope 拦截器注入过滤条件。
 *
 * @param userId    当前登录用户 user.id
 * @param role      角色
 * @param scope     数据范围
 * @param classIds  班主任负责班级（仅 CLASS 范围有值，可能为空 = 无班级）
 * @param collegeId 所属学院（仅 COLLEGE 范围有值）
 */
public record ScopeInfo(Long userId, RoleEnum role, DataScope scope, List<Long> classIds, Long collegeId) {

    public static ScopeInfo all(Long userId, RoleEnum role) {
        return new ScopeInfo(userId, role, DataScope.ALL, List.of(), null);
    }
}
