package com.ruoyi.credit.service.impl;

import com.alibaba.excel.EasyExcel;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.ruoyi.credit.common.error.ErrorCode;
import com.ruoyi.credit.common.exception.BizException;
import com.ruoyi.credit.common.result.PageResult;
import com.ruoyi.credit.common.util.ExcelSupport;
import com.ruoyi.credit.common.util.PageSupport;
import com.ruoyi.credit.common.util.TemplateImportListener;
import com.ruoyi.credit.domain.dto.TeacherRequest;
import com.ruoyi.credit.domain.entity.SchoolClass;
import com.ruoyi.credit.domain.entity.Teacher;
import com.ruoyi.credit.domain.entity.User;
import com.ruoyi.credit.domain.enums.RoleEnum;
import com.ruoyi.credit.domain.excel.TeacherImportRow;
import com.ruoyi.credit.domain.vo.ImportResultVO;
import com.ruoyi.credit.domain.vo.TeacherVO;
import com.ruoyi.credit.mapper.SchoolClassMapper;
import com.ruoyi.credit.mapper.TeacherMapper;
import com.ruoyi.credit.mapper.UserMapper;
import com.ruoyi.credit.service.AccountService;
import com.ruoyi.credit.service.TeacherService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class TeacherServiceImpl implements TeacherService {

    private static final Logger log = LoggerFactory.getLogger(TeacherServiceImpl.class);
    private static final List<String> TEMPLATE_HEADERS = List.of("工号", "姓名");

    private final TeacherMapper teacherMapper;
    private final UserMapper userMapper;
    private final SchoolClassMapper classMapper;
    private final AccountService accountService;
    private final TransactionTemplate transactionTemplate;

    public TeacherServiceImpl(TeacherMapper teacherMapper,
                              UserMapper userMapper,
                              SchoolClassMapper classMapper,
                              AccountService accountService,
                              TransactionTemplate transactionTemplate) {
        this.teacherMapper = teacherMapper;
        this.userMapper = userMapper;
        this.classMapper = classMapper;
        this.accountService = accountService;
        this.transactionTemplate = transactionTemplate;
    }

    @Override
    public PageResult<TeacherVO> page(long current, long size, String keyword) {
        Page<Teacher> page = new Page<>(PageSupport.current(current), PageSupport.size(size));
        String kw = ExcelSupport.trimToNull(keyword);
        IPage<Teacher> result = teacherMapper.selectPage(page, Wrappers.<Teacher>lambdaQuery()
                .and(kw != null, w -> w
                        .like(Teacher::getTeacherNo, kw)
                        .or()
                        .apply("user_id IN (SELECT id FROM user WHERE name LIKE {0})", "%" + kw + "%"))
                .orderByAsc(Teacher::getId));

        List<Teacher> records = result.getRecords();
        Map<Long, String> names = records.isEmpty() ? Map.of() : userNames(
                records.stream().map(Teacher::getUserId).collect(Collectors.toSet()));
        Map<Long, Long> classCounts = classCount(records.stream().map(Teacher::getId).collect(Collectors.toSet()));
        List<TeacherVO> list = records.stream()
                .map(t -> new TeacherVO(t.getId(), t.getUserId(), t.getTeacherNo(),
                        names.get(t.getUserId()), classCounts.getOrDefault(t.getId(), 0L)))
                .toList();
        return new PageResult<>(list, result.getTotal(), result.getCurrent(), result.getSize());
    }

    @Override
    @Transactional
    public TeacherVO create(TeacherRequest request) {
        String teacherNo = request.getTeacherNo().trim();
        if (teacherMapper.exists(Wrappers.<Teacher>lambdaQuery().eq(Teacher::getTeacherNo, teacherNo))) {
            throw new BizException(ErrorCode.DUPLICATE_DATA, "工号已存在：" + teacherNo);
        }
        Long userId = accountService.createAccount(teacherNo, request.getName().trim(), RoleEnum.TEACHER);
        Teacher teacher = new Teacher();
        teacher.setUserId(userId);
        teacher.setTeacherNo(teacherNo);
        teacherMapper.insert(teacher);
        return new TeacherVO(teacher.getId(), userId, teacherNo, request.getName().trim(), 0L);
    }

    @Override
    public ImportResultVO importExcel(MultipartFile file) {
        TemplateImportListener<TeacherImportRow> listener = new TemplateImportListener<>(TEMPLATE_HEADERS);
        try (InputStream inputStream = file.getInputStream()) {
            EasyExcel.read(inputStream, TeacherImportRow.class, listener).headRowNumber(1).sheet().doRead();
        } catch (IOException e) {
            throw new BizException(ErrorCode.PARAM_INVALID, "导入文件读取失败");
        }
        List<TemplateImportListener.Row<TeacherImportRow>> rows = listener.rows();

        ImportResultVO result = new ImportResultVO();
        Set<String> seenInFile = new HashSet<>();
        for (TemplateImportListener.Row<TeacherImportRow> row : rows) {
            result.countRow();
            TeacherImportRow data = row.data();
            String teacherNo = ExcelSupport.normalizeCode(data.getTeacherNo());
            String name = ExcelSupport.trimToNull(data.getName());

            String invalid = validate(teacherNo, name, seenInFile);
            if (invalid != null) {
                result.addError(row.excelRow(), teacherNo, invalid);
                continue;
            }
            seenInFile.add(teacherNo);
            try {
                transactionTemplate.executeWithoutResult(status -> {
                    Long userId = accountService.createAccount(teacherNo, name, RoleEnum.TEACHER);
                    Teacher teacher = new Teacher();
                    teacher.setUserId(userId);
                    teacher.setTeacherNo(teacherNo);
                    teacherMapper.insert(teacher);
                });
                result.countSuccess();
            } catch (Exception e) {
                log.warn("教师导入失败：第 {} 行，工号 {}", row.excelRow(), teacherNo, e);
                result.addError(row.excelRow(), teacherNo, "导入失败：" + rootMessage(e));
            }
        }
        return result;
    }

    /** @return 错误提示，通过校验返回 null */
    private String validate(String teacherNo, String name, Set<String> seenInFile) {
        if (teacherNo == null || name == null) {
            return "工号与姓名均不能为空";
        }
        if (teacherNo.length() > 32) {
            return "工号长度不能超过 32";
        }
        if (name.length() > 50) {
            return "姓名长度不能超过 50";
        }
        if (seenInFile.contains(teacherNo)) {
            return "文件内工号重复：" + teacherNo;
        }
        if (teacherMapper.exists(Wrappers.<Teacher>lambdaQuery().eq(Teacher::getTeacherNo, teacherNo))) {
            return "工号已存在：" + teacherNo;
        }
        if (userMapper.exists(Wrappers.<User>lambdaQuery().eq(User::getAccount, teacherNo))) {
            return "账号已被占用：" + teacherNo;
        }
        return null;
    }

    private Map<Long, String> userNames(Set<Long> userIds) {
        return userMapper.selectBatchIds(userIds).stream()
                .collect(Collectors.toMap(User::getId, User::getName));
    }

    private Map<Long, Long> classCount(Set<Long> teacherIds) {
        if (teacherIds.isEmpty()) {
            return Map.of();
        }
        return classMapper.selectList(Wrappers.<SchoolClass>lambdaQuery()
                        .select(SchoolClass::getTeacherId)
                        .in(SchoolClass::getTeacherId, teacherIds))
                .stream()
                .collect(Collectors.groupingBy(SchoolClass::getTeacherId, Collectors.counting()));
    }

    private String rootMessage(Exception e) {
        Throwable cause = e;
        while (cause.getCause() != null && cause.getCause() != cause) {
            cause = cause.getCause();
        }
        return cause.getMessage() == null ? e.getClass().getSimpleName() : cause.getMessage();
    }
}
