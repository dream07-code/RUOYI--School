package com.ruoyi.credit.security;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.ruoyi.common.core.spi.PasswordChangePolicy;
import com.ruoyi.common.core.spi.UserProfileExtProvider;
import com.ruoyi.credit.domain.entity.SchoolClass;
import com.ruoyi.credit.domain.entity.Student;
import com.ruoyi.credit.domain.entity.Teacher;
import com.ruoyi.credit.domain.entity.User;
import com.ruoyi.credit.domain.enums.RoleEnum;
import com.ruoyi.credit.domain.vo.ProfileVO;
import com.ruoyi.credit.mapper.SchoolClassMapper;
import com.ruoyi.credit.mapper.StudentMapper;
import com.ruoyi.credit.mapper.TeacherMapper;
import com.ruoyi.credit.mapper.UserMapper;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 实现若依框架 SPI：
 * 1) PasswordChangePolicy：检查与同步 user.must_change_password 及密码哈希
 * 2) UserProfileExtProvider：为 /getInfo 附加 role、mustChangePassword 与学生/教师档案 profile
 */
@Component
public class CreditUserPolicyAndProfileProvider implements PasswordChangePolicy, UserProfileExtProvider {

    private final UserMapper userMapper;
    private final StudentMapper studentMapper;
    private final TeacherMapper teacherMapper;
    private final SchoolClassMapper schoolClassMapper;

    public CreditUserPolicyAndProfileProvider(UserMapper userMapper,
                                              StudentMapper studentMapper,
                                              TeacherMapper teacherMapper,
                                              SchoolClassMapper schoolClassMapper) {
        this.userMapper = userMapper;
        this.studentMapper = studentMapper;
        this.teacherMapper = teacherMapper;
        this.schoolClassMapper = schoolClassMapper;
    }

    @Override
    public boolean mustChangePassword(Long userId) {
        if (userId == null) {
            return false;
        }
        User user = userMapper.selectById(userId);
        return user != null && Boolean.TRUE.equals(user.getMustChangePassword());
    }

    @Override
    public void onPasswordChanged(Long userId, String encodedPassword) {
        if (userId == null) {
            return;
        }
        User update = new User();
        update.setId(userId);
        update.setPasswordHash(encodedPassword);
        update.setMustChangePassword(false);
        userMapper.updateById(update);
    }

    @Override
    public Map<String, Object> loadExtraInfo(Long userId) {
        Map<String, Object> extra = new HashMap<>();
        User user = userMapper.selectById(userId);
        if (user == null) {
            extra.put("mustChangePassword", false);
            return extra;
        }
        extra.put("role", user.getRole() != null ? user.getRole().name() : null);
        extra.put("mustChangePassword", Boolean.TRUE.equals(user.getMustChangePassword()));
        ProfileVO profile = buildProfile(user);
        if (profile != null) {
            extra.put("profile", profile);
        }
        return extra;
    }

    private ProfileVO buildProfile(User user) {
        if (user.getRole() == RoleEnum.STUDENT) {
            Student student = studentMapper.selectOne(
                    Wrappers.<Student>lambdaQuery().eq(Student::getUserId, user.getId()));
            return student == null ? null : ProfileVO.forStudent(
                    student.getStudentNo(), student.getMajor(), student.getClassId(), student.getCollegeId());
        }
        if (user.getRole() == RoleEnum.TEACHER) {
            Teacher teacher = teacherMapper.selectOne(
                    Wrappers.<Teacher>lambdaQuery().eq(Teacher::getUserId, user.getId()));
            if (teacher == null) {
                return null;
            }
            List<Long> classIds = schoolClassMapper
                    .selectList(Wrappers.<SchoolClass>lambdaQuery().eq(SchoolClass::getTeacherId, teacher.getId()))
                    .stream().map(SchoolClass::getId).toList();
            return ProfileVO.forTeacher(teacher.getTeacherNo(), classIds);
        }
        return null;
    }
}
