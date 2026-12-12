package com.ruoyi.credit.security;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.ruoyi.credit.domain.entity.SchoolClass;
import com.ruoyi.credit.domain.entity.Teacher;
import com.ruoyi.credit.domain.entity.User;
import com.ruoyi.credit.mapper.SchoolClassMapper;
import com.ruoyi.credit.mapper.TeacherMapper;
import com.ruoyi.credit.mapper.UserMapper;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * 解析当前登录用户的数据范围（spec/05-permission.md §2）。
 * 结果按请求缓存在 {@link DataScopeContext}，一次请求只查一次库。
 */
@Component
public class DataScopeResolver {

    private final UserMapper userMapper;
    private final TeacherMapper teacherMapper;
    private final SchoolClassMapper classMapper;

    public DataScopeResolver(UserMapper userMapper, TeacherMapper teacherMapper, SchoolClassMapper classMapper) {
        this.userMapper = userMapper;
        this.teacherMapper = teacherMapper;
        this.classMapper = classMapper;
    }

    /** 未登录返回 null（不注入条件）；登录用户按角色解析。 */
    public ScopeInfo current() {
        ScopeInfo cached = DataScopeContext.get();
        if (cached != null) {
            return cached;
        }
        ScopeInfo resolved = resolve(SecurityUtils.currentUserIdOrNull());
        if (resolved != null) {
            DataScopeContext.set(resolved);
        }
        return resolved;
    }

    public ScopeInfo resolve(Long userId) {
        if (userId == null) {
            return null;
        }
        User user = userMapper.selectById(userId);
        if (user == null || user.getRole() == null) {
            return null;
        }
        DataScope scope = DataScope.of(user.getRole());
        if (scope == DataScope.ALL) {
            return ScopeInfo.all(userId, user.getRole());
        }
        if (scope == DataScope.CLASS) {
            // class.teacher_id 关联 teacher.id（spec/02-database.md §3），不是 user.id
            Teacher teacher = teacherMapper.selectOne(
                    Wrappers.<Teacher>lambdaQuery().eq(Teacher::getUserId, userId));
            List<Long> classIds = teacher == null
                    ? List.of()
                    : classMapper
                            .selectList(Wrappers.<SchoolClass>lambdaQuery().eq(SchoolClass::getTeacherId, teacher.getId()))
                            .stream()
                            .map(SchoolClass::getId)
                            .toList();
            return new ScopeInfo(userId, user.getRole(), scope, classIds, null);
        }
        if (scope == DataScope.COLLEGE) {
            // 学院管理员归属见 user.college_id（SPEC.md 7.1、spec/02-database.md §2）；
            // 未绑定学院时 collegeId 为 null，StudentDataScopeHandler 会兜底为拒绝而非放行
            return new ScopeInfo(userId, user.getRole(), scope, List.of(), user.getCollegeId());
        }
        // SELF：以 user_id 为界
        return new ScopeInfo(userId, user.getRole(), scope, List.of(), null);
    }
}
