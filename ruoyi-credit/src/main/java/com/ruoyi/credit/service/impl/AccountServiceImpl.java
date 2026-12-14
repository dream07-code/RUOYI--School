package com.ruoyi.credit.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.ruoyi.credit.common.error.ErrorCode;
import com.ruoyi.credit.common.exception.BizException;
import com.ruoyi.credit.config.AppProperties;
import com.ruoyi.credit.dao.SchoolClassMapper;
import com.ruoyi.credit.dao.StudentMapper;
import com.ruoyi.credit.dao.UserMapper;
import com.ruoyi.credit.domain.entity.SchoolClass;
import com.ruoyi.credit.domain.entity.Student;
import com.ruoyi.credit.domain.entity.User;
import com.ruoyi.credit.domain.enums.RoleEnum;
import com.ruoyi.credit.domain.enums.StatusEnum;
import com.ruoyi.credit.service.AccountService;
import com.ruoyi.credit.security.CreditSysUserSync;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AccountServiceImpl implements AccountService {

    private static final Logger log = LoggerFactory.getLogger(AccountServiceImpl.class);

    private final UserMapper userMapper;
    private final StudentMapper studentMapper;
    private final SchoolClassMapper schoolClassMapper;
    private final CreditSysUserSync sysUserSync;
    private final PasswordEncoder passwordEncoder;
    private final AppProperties appProperties;

    public AccountServiceImpl(UserMapper userMapper,
                              StudentMapper studentMapper,
                              SchoolClassMapper schoolClassMapper,
                              CreditSysUserSync sysUserSync,
                              PasswordEncoder passwordEncoder,
                              AppProperties appProperties) {
        this.userMapper = userMapper;
        this.studentMapper = studentMapper;
        this.schoolClassMapper = schoolClassMapper;
        this.sysUserSync = sysUserSync;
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
        sysUserSync.sync(user.getId(), account, name, encoded, "0", role.name());
        return user.getId();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public ProvisionResult provisionStudentFromExternal(Long sysUserId, String account, String name,
                                                        String encodedPassword, String className, String major) {
        if (sysUserId == null || account == null || account.isBlank()) {
            return new ProvisionResult(false, false, "若依 user_id 或账号为空，跳过学分身份同步");
        }
        if (userMapper.exists(Wrappers.<User>lambdaQuery().eq(User::getAccount, account))) {
            // 幂等：已有学分身份（如先走过学分导入）时不覆盖档案
            return new ProvisionResult(false, false, null);
        }
        String displayName = name != null && !name.isBlank() ? name : account;
        String hash = encodedPassword != null && !encodedPassword.isBlank()
                ? encodedPassword : "{ruoyi-delegated}";

        // user.id 必须与 sys_user.user_id 对齐（/credit/me 按 user_id 查这张表）
        userMapper.insertWithId(sysUserId, account, hash, displayName,
                RoleEnum.STUDENT.name(), StatusEnum.ACTIVE.name(), true);
        // 补绑学分-学生角色（只动本模块 4 个角色，不影响科创角色绑定）
        sysUserSync.sync(sysUserId, account, displayName, hash, "0", RoleEnum.STUDENT.name());

        SchoolClass schoolClass = resolveClassByName(className);
        if (schoolClass == null) {
            String message = (className == null || className.isBlank())
                    ? "未填写班级：学分身份已开通，但未建学生档案，请在「学分申报-班级管理」补班级后导入"
                    : "班级「" + className + "」在学分模块不存在或重名：已开通学分身份，档案待补";
            log.warn("补开学分身份但未建档：account={} {}", account, message);
            return new ProvisionResult(true, false, message);
        }

        Student student = new Student();
        student.setUserId(sysUserId);
        student.setStudentNo(account);
        student.setCollegeId(schoolClass.getCollegeId());
        student.setClassId(schoolClass.getId());
        student.setMajor(major != null && !major.isBlank() ? major : "未填写");
        studentMapper.insert(student);
        return new ProvisionResult(true, true, null);
    }

    /** 班级名唯一匹配才建档：班级跨学院可重名，零个或多个都视为「待补」。 */
    private SchoolClass resolveClassByName(String className) {
        if (className == null || className.isBlank()) {
            return null;
        }
        List<SchoolClass> matches = schoolClassMapper.selectList(
                Wrappers.<SchoolClass>lambdaQuery().eq(SchoolClass::getName, className.trim()));
        return matches.size() == 1 ? matches.get(0) : null;
    }
}
