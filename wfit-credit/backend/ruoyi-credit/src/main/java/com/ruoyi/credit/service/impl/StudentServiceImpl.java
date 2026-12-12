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
import com.ruoyi.credit.domain.dto.StudentQuery;
import com.ruoyi.credit.domain.entity.Application;
import com.ruoyi.credit.domain.entity.College;
import com.ruoyi.credit.domain.entity.SchoolClass;
import com.ruoyi.credit.domain.entity.Semester;
import com.ruoyi.credit.domain.entity.Student;
import com.ruoyi.credit.domain.entity.User;
import com.ruoyi.credit.domain.enums.RoleEnum;
import com.ruoyi.credit.domain.enums.ApplicationStateEnum;
import com.ruoyi.credit.domain.enums.PositionEnum;
import com.ruoyi.credit.domain.excel.StudentImportRow;
import com.ruoyi.credit.domain.vo.ImportResultVO;
import com.ruoyi.credit.domain.vo.StudentClassOptionVO;
import com.ruoyi.credit.domain.vo.StudentCreditDetailVO;
import com.ruoyi.credit.domain.vo.StudentCreditDetailVO.CreditItem;
import com.ruoyi.credit.domain.vo.StudentCreditSummaryVO;
import com.ruoyi.credit.domain.vo.StudentVO;
import com.ruoyi.credit.mapper.ApplicationMapper;
import com.ruoyi.credit.mapper.CollegeMapper;
import com.ruoyi.credit.mapper.CreditGrantMapper;
import com.ruoyi.credit.mapper.SchoolClassMapper;
import com.ruoyi.credit.mapper.SemesterMapper;
import com.ruoyi.credit.mapper.StudentMapper;
import com.ruoyi.credit.mapper.UserMapper;
import com.ruoyi.credit.security.DataScopeResolver;
import com.ruoyi.credit.security.ScopeInfo;
import com.ruoyi.credit.service.AccountService;
import com.ruoyi.credit.service.StudentService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class StudentServiceImpl implements StudentService {

    private static final Logger log = LoggerFactory.getLogger(StudentServiceImpl.class);
    private static final List<String> TEMPLATE_HEADERS = List.of("学院", "专业", "班级", "姓名", "学号");

    private final StudentMapper studentMapper;
    private final ApplicationMapper applicationMapper;
    private final CreditGrantMapper creditGrantMapper;
    private final SemesterMapper semesterMapper;
    private final UserMapper userMapper;
    private final CollegeMapper collegeMapper;
    private final SchoolClassMapper classMapper;
    private final AccountService accountService;
    private final DataScopeResolver dataScopeResolver;
    private final TransactionTemplate transactionTemplate;

    public StudentServiceImpl(StudentMapper studentMapper,
                              ApplicationMapper applicationMapper,
                              CreditGrantMapper creditGrantMapper,
                              SemesterMapper semesterMapper,
                              UserMapper userMapper,
                              CollegeMapper collegeMapper,
                              SchoolClassMapper classMapper,
                              AccountService accountService,
                              DataScopeResolver dataScopeResolver,
                              TransactionTemplate transactionTemplate) {
        this.studentMapper = studentMapper;
        this.applicationMapper = applicationMapper;
        this.creditGrantMapper = creditGrantMapper;
        this.semesterMapper = semesterMapper;
        this.userMapper = userMapper;
        this.collegeMapper = collegeMapper;
        this.classMapper = classMapper;
        this.accountService = accountService;
        this.dataScopeResolver = dataScopeResolver;
        this.transactionTemplate = transactionTemplate;
    }

    @Override
    @Transactional(readOnly = true)
    public PageResult<StudentVO> page(StudentQuery query) {
        String studentNo = ExcelSupport.trimToNull(query.getStudentNo());
        String name = ExcelSupport.trimToNull(query.getName());
        String grade = ExcelSupport.trimToNull(query.getGrade());
        String major = ExcelSupport.trimToNull(query.getMajor());

        Page<Student> page = new Page<>(PageSupport.current(query.getPage()), PageSupport.size(query.getSize()));
        var filters = Wrappers.<Student>lambdaQuery()
                .eq(query.getCollegeId() != null, Student::getCollegeId, query.getCollegeId())
                .eq(query.getClassId() != null, Student::getClassId, query.getClassId())
                .like(studentNo != null, Student::getStudentNo, studentNo)
                .like(major != null, Student::getMajor, major)
                // 年级/姓名分属 class/user 表，用参数化子查询保持单表主查询与参数绑定
                .apply(grade != null, "class_id IN (SELECT id FROM class WHERE grade = {0})", grade)
                .apply(name != null, "user_id IN (SELECT id FROM user WHERE name LIKE {0})", "%" + name + "%");
        IPage<Student> result = query.getCreditAscending() == null
                ? studentMapper.selectPage(page, filters.orderByAsc(Student::getStudentNo))
                : studentMapper.selectPageByCredit(page, filters, query.getSemesterId(), query.getCreditAscending());

        return new PageResult<>(toVOs(result.getRecords(), query.getSemesterId()),
                result.getTotal(), result.getCurrent(), result.getSize());
    }

    @Override
    public List<StudentClassOptionVO> classOptions() {
        ScopeInfo scope = dataScopeResolver.current();
        if (scope == null) {
            return List.of();
        }
        var classes = Wrappers.<SchoolClass>lambdaQuery()
                .select(SchoolClass::getId, SchoolClass::getCollegeId, SchoolClass::getName, SchoolClass::getGrade)
                .orderByDesc(SchoolClass::getGrade)
                .orderByAsc(SchoolClass::getName, SchoolClass::getId);
        switch (scope.scope()) {
            case CLASS -> {
                if (scope.classIds().isEmpty()) {
                    return List.of();
                }
                classes.in(SchoolClass::getId, scope.classIds());
            }
            case COLLEGE -> {
                if (scope.collegeId() == null) {
                    return List.of();
                }
                classes.eq(SchoolClass::getCollegeId, scope.collegeId());
            }
            case SELF -> { return List.of(); }
            case ALL -> { }
        }
        return classMapper.selectList(classes).stream()
                .map(c -> new StudentClassOptionVO(c.getId(), c.getCollegeId(), c.getName(), c.getGrade()))
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public StudentCreditDetailVO credits(Long studentId, Long semesterId) {
        if (studentMapper.selectById(studentId) == null) {
            throw new BizException(ErrorCode.NOT_FOUND, "学生不存在或不在当前管理范围内");
        }
        List<Application> records = applicationMapper.selectList(Wrappers.<Application>lambdaQuery()
                .select(Application::getId, Application::getSemesterId, Application::getCompetitionName,
                        Application::getCompetitionLevel, Application::getAwardLevel, Application::getPosition,
                        Application::getAwardTime, Application::getFinalCredit)
                .eq(Application::getStudentId, studentId)
                .eq(Application::getState, ApplicationStateEnum.FINAL_APPROVED)
                .eq(semesterId != null, Application::getSemesterId, semesterId)
                .orderByDesc(Application::getAwardTime, Application::getId));
        Map<Long, String> semesters = records.isEmpty() ? Map.of() : namesById(semesterMapper.selectBatchIds(
                records.stream().map(Application::getSemesterId).collect(Collectors.toSet())),
                Semester::getId, Semester::getName);
        List<CreditItem> items = new ArrayList<>();
        creditGrantMapper.selectGranted(studentId, semesterId).forEach(grant -> items.add(
                new CreditItem(grant.id(), grant.semesterName(), CreditGrantMapper.DIRECT_CREDIT_LABEL,
                        null, null, null, grant.createdAt().toLocalDate(), grant.credit(), true)));
        records.forEach(a -> items.add(new CreditItem(a.getId(), semesters.get(a.getSemesterId()), a.getCompetitionName(),
                a.getCompetitionLevel(), a.getAwardLevel(), PositionEnum.displayLabel(a.getPosition()),
                a.getAwardTime(), a.getFinalCredit(), false)));
        BigDecimal total = items.stream().map(CreditItem::finalCredit).filter(Objects::nonNull)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        return new StudentCreditDetailVO(total, items);
    }

    @Override
    public ImportResultVO importExcel(MultipartFile file) {
        TemplateImportListener<StudentImportRow> listener = new TemplateImportListener<>(TEMPLATE_HEADERS);
        try (InputStream inputStream = file.getInputStream()) {
            EasyExcel.read(inputStream, StudentImportRow.class, listener).headRowNumber(1).sheet().doRead();
        } catch (IOException e) {
            throw new BizException(ErrorCode.PARAM_INVALID, "导入文件读取失败");
        }
        List<TemplateImportListener.Row<StudentImportRow>> rows = listener.rows();

        Map<String, Long> collegeIds = collegeMapper.selectList(Wrappers.<College>lambdaQuery()).stream()
                .collect(Collectors.toMap(College::getName, College::getId, (a, b) -> a));
        Map<String, SchoolClass> classes = classMapper.selectList(Wrappers.<SchoolClass>lambdaQuery()).stream()
                .collect(Collectors.toMap(c -> classKey(c.getCollegeId(), c.getName()), Function.identity(), (a, b) -> a));
        Set<Long> permittedClassIds = permittedClassIds();

        ImportResultVO result = new ImportResultVO();
        Set<String> seenInFile = new HashSet<>();
        for (TemplateImportListener.Row<StudentImportRow> row : rows) {
            result.countRow();
            StudentImportRow data = row.data();
            String collegeName = ExcelSupport.trimToNull(data.getCollegeName());
            String className = ExcelSupport.trimToNull(data.getClassName());
            String major = ExcelSupport.trimToNull(data.getMajor());
            String name = ExcelSupport.trimToNull(data.getName());
            String studentNo = ExcelSupport.normalizeCode(data.getStudentNo());

            Long collegeId = collegeName == null ? null : collegeIds.get(collegeName);
            SchoolClass schoolClass = classes.get(classKey(collegeId, className));
            // 先校验字段与班级归属，再查重：越权行不应因查重而暴露学号是否存在
            RowValidation invalid = validateFields(collegeName, collegeId, className, major, name, studentNo);
            if (invalid == null) {
                invalid = validateClass(schoolClass, permittedClassIds);
            }
            if (invalid == null) {
                invalid = validateDuplicates(studentNo, seenInFile);
            }
            if (invalid != null) {
                result.addError(row.excelRow(), studentNo, invalid.code(), invalid.message());
                continue;
            }

            seenInFile.add(studentNo);
            try {
                transactionTemplate.executeWithoutResult(status -> {
                    Long userId = accountService.createAccount(studentNo, name, RoleEnum.STUDENT);
                    Student student = new Student();
                    student.setUserId(userId);
                    student.setStudentNo(studentNo);
                    student.setCollegeId(collegeId);
                    student.setMajor(major);
                    student.setClassId(schoolClass.getId());
                    studentMapper.insert(student);
                });
                result.countSuccess();
            } catch (Exception e) {
                log.warn("学生导入失败：第 {} 行，学号 {}", row.excelRow(), studentNo, e);
                result.addError(row.excelRow(), studentNo, "导入失败：" + rootMessage(e));
            }
        }
        return result;
    }

    private RowValidation validateFields(String collegeName, Long collegeId, String className, String major,
                                         String name, String studentNo) {
        if (collegeName == null || className == null || major == null || name == null || studentNo == null) {
            return new RowValidation(null, "学院、专业、班级、姓名、学号均不能为空");
        }
        if (collegeId == null) {
            return new RowValidation(null, "学院不存在：" + collegeName);
        }
        if (name.length() > 50 || major.length() > 100 || studentNo.length() > 32) {
            return new RowValidation(null, "字段长度超出限制");
        }
        return null;
    }

    private RowValidation validateDuplicates(String studentNo, Set<String> seenInFile) {
        if (seenInFile.contains(studentNo)) {
            return new RowValidation(null, "文件内学号重复：" + studentNo);
        }
        // user.account 唯一且与学号一致，查账号即可拦住跨数据范围的重复学号
        if (userMapper.exists(Wrappers.<User>lambdaQuery().eq(User::getAccount, studentNo))
                || studentMapper.exists(Wrappers.<Student>lambdaQuery().eq(Student::getStudentNo, studentNo))) {
            return new RowValidation(null, "学号已存在：" + studentNo);
        }
        return null;
    }

    /** 班级必须预先存在：模板无年级字段而 class.grade 非空，故不自动建班。 */
    private RowValidation validateClass(SchoolClass schoolClass, Set<Long> permittedClassIds) {
        if (schoolClass == null) {
            return new RowValidation(null, "班级不存在（请先在班级维护中创建）");
        }
        if (permittedClassIds != null && !permittedClassIds.contains(schoolClass.getId())) {
            return new RowValidation(ErrorCode.DATA_SCOPE_DENIED.code(), "非本人负责班级，无权导入");
        }
        return null;
    }

    /** 班主任返回本人班级集合；其余角色返回 null 表示不限（DataScope 已表达范围）。 */
    private Set<Long> permittedClassIds() {
        ScopeInfo scopeInfo = dataScopeResolver.current();
        if (scopeInfo == null || scopeInfo.role() != RoleEnum.TEACHER) {
            return null;
        }
        return new HashSet<>(scopeInfo.classIds());
    }

    private List<StudentVO> toVOs(List<Student> students, Long semesterId) {
        if (students.isEmpty()) {
            return List.of();
        }
        Map<Long, String> names = namesById(userMapper.selectBatchIds(
                students.stream().map(Student::getUserId).collect(Collectors.toSet())), User::getId, User::getName);
        Map<Long, String> collegeNames = namesById(collegeMapper.selectBatchIds(
                students.stream().map(Student::getCollegeId).collect(Collectors.toSet())), College::getId, College::getName);
        Map<Long, SchoolClass> classes = classMapper.selectBatchIds(
                        students.stream().map(Student::getClassId).collect(Collectors.toSet()))
                .stream().collect(Collectors.toMap(SchoolClass::getId, Function.identity()));
        Map<Long, StudentCreditSummaryVO> creditsByStudent = applicationMapper.selectStudentCreditSummaries(
                        students.stream().map(Student::getId).toList(), semesterId)
                .stream().collect(Collectors.toMap(StudentCreditSummaryVO::studentId, Function.identity()));

        return students.stream()
                .map(s -> {
                    SchoolClass schoolClass = classes.get(s.getClassId());
                    return StudentVO.of(s,
                            names.get(s.getUserId()),
                            collegeNames.get(s.getCollegeId()),
                            schoolClass == null ? null : schoolClass.getName(),
                            schoolClass == null ? null : schoolClass.getGrade(),
                            creditsByStudent.get(s.getId()));
                })
                .toList();
    }

    private String classKey(Long collegeId, String className) {
        return collegeId + "#" + className;
    }

    private <T> Map<Long, String> namesById(List<T> rows, Function<T, Long> id, Function<T, String> name) {
        return rows.stream().collect(Collectors.toMap(id, name));
    }

    private String rootMessage(Exception e) {
        Throwable cause = e;
        while (cause.getCause() != null && cause.getCause() != cause) {
            cause = cause.getCause();
        }
        return cause.getMessage() == null ? e.getClass().getSimpleName() : cause.getMessage();
    }

    /** 行级校验结果：code 为空表示模板/业务校验错误，非空表示越权等契约错误码。 */
    private record RowValidation(Integer code, String message) {
    }
}
