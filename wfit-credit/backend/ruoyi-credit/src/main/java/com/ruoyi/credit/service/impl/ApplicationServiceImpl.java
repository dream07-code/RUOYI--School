package com.ruoyi.credit.service.impl;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.ruoyi.credit.common.error.ErrorCode;
import com.ruoyi.credit.common.exception.BizException;
import com.ruoyi.credit.common.result.PageResult;
import com.ruoyi.credit.common.util.ExcelSupport;
import com.ruoyi.credit.common.util.PageSupport;
import com.ruoyi.credit.domain.dto.ApplicationQuery;
import com.ruoyi.credit.domain.dto.ApplicationRequest;
import com.ruoyi.credit.domain.dto.ResubmitRequest;
import com.ruoyi.credit.domain.entity.AiAuditResult;
import com.ruoyi.credit.domain.entity.Application;
import com.ruoyi.credit.domain.entity.AuditRecord;
import com.ruoyi.credit.domain.entity.College;
import com.ruoyi.credit.domain.entity.SchoolClass;
import com.ruoyi.credit.domain.entity.Semester;
import com.ruoyi.credit.domain.entity.Student;
import com.ruoyi.credit.domain.entity.User;
import com.ruoyi.credit.domain.enums.ApplicationStateEnum;
import com.ruoyi.credit.domain.enums.AuditActionEnum;
import com.ruoyi.credit.domain.enums.PositionEnum;
import com.ruoyi.credit.domain.vo.AiResultVO;
import com.ruoyi.credit.domain.vo.ApplicantVO;
import com.ruoyi.credit.domain.vo.ApplicationDetailVO;
import com.ruoyi.credit.domain.vo.ApplicationSummaryVO;
import com.ruoyi.credit.domain.vo.ApplicationVO;
import com.ruoyi.credit.domain.vo.AuditRecordVO;
import com.ruoyi.credit.domain.vo.SemesterVO;
import com.ruoyi.credit.mapper.AiAuditResultMapper;
import com.ruoyi.credit.mapper.ApplicationMapper;
import com.ruoyi.credit.mapper.AuditRecordMapper;
import com.ruoyi.credit.mapper.CollegeMapper;
import com.ruoyi.credit.mapper.CreditGrantMapper;
import com.ruoyi.credit.mapper.SchoolClassMapper;
import com.ruoyi.credit.mapper.StudentMapper;
import com.ruoyi.credit.mapper.UserMapper;
import com.ruoyi.credit.security.SecurityUtils;
import com.ruoyi.credit.service.ApplicationService;
import com.ruoyi.credit.service.ApplicationScoringService;
import com.ruoyi.credit.service.ApplicationStateMachine;
import com.ruoyi.credit.service.ApplicationSubmittedEvent;
import com.ruoyi.credit.service.OperationLogService;
import com.ruoyi.credit.service.SemesterService;
import com.ruoyi.credit.storage.StorageProvider;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class ApplicationServiceImpl implements ApplicationService {

    private static final String TARGET_TYPE = "APPLICATION";

    private final ApplicationMapper applicationMapper;
    private final CreditGrantMapper creditGrantMapper;
    private final AiAuditResultMapper aiAuditResultMapper;
    private final AuditRecordMapper auditRecordMapper;
    private final StudentMapper studentMapper;
    private final UserMapper userMapper;
    private final SchoolClassMapper schoolClassMapper;
    private final CollegeMapper collegeMapper;
    private final SemesterService semesterService;
    private final ApplicationScoringService scoringService;
    private final StorageProvider storageProvider;
    private final OperationLogService operationLogService;
    private final ApplicationStateMachine stateMachine;
    private final ApplicationEventPublisher eventPublisher;

    public ApplicationServiceImpl(ApplicationMapper applicationMapper,
                                  CreditGrantMapper creditGrantMapper,
                                  AiAuditResultMapper aiAuditResultMapper,
                                  AuditRecordMapper auditRecordMapper,
                                  StudentMapper studentMapper,
                                  UserMapper userMapper,
                                  SchoolClassMapper schoolClassMapper,
                                  CollegeMapper collegeMapper,
                                  SemesterService semesterService,
                                  ApplicationScoringService scoringService,
                                  StorageProvider storageProvider,
                                  OperationLogService operationLogService,
                                  ApplicationStateMachine stateMachine,
                                  ApplicationEventPublisher eventPublisher) {
        this.applicationMapper = applicationMapper;
        this.creditGrantMapper = creditGrantMapper;
        this.aiAuditResultMapper = aiAuditResultMapper;
        this.auditRecordMapper = auditRecordMapper;
        this.studentMapper = studentMapper;
        this.userMapper = userMapper;
        this.schoolClassMapper = schoolClassMapper;
        this.collegeMapper = collegeMapper;
        this.semesterService = semesterService;
        this.scoringService = scoringService;
        this.storageProvider = storageProvider;
        this.operationLogService = operationLogService;
        this.stateMachine = stateMachine;
        this.eventPublisher = eventPublisher;
    }

    // ============================================================
    // 查询
    // ============================================================

    @Override
    public PageResult<ApplicationVO> myPage(ApplicationQuery query) {
        Student student = currentStudent();
        String stateValue = ExcelSupport.trimToNull(query.getState());
        ApplicationStateEnum stateFilter = stateValue == null ? null : parseState(stateValue);
        String keyword = ExcelSupport.trimToNull(query.getKeyword());

        Page<Application> page = new Page<>(PageSupport.current(query.getPage()), PageSupport.size(query.getSize()));
        IPage<Application> result = applicationMapper.selectPage(page, Wrappers.<Application>lambdaQuery()
                .eq(Application::getStudentId, student.getId())
                .eq(stateFilter != null, Application::getState, stateFilter)
                .eq(query.getSemesterId() != null, Application::getSemesterId, query.getSemesterId())
                .like(keyword != null, Application::getCompetitionName, keyword)
                .orderByDesc(Application::getCreatedAt)
                .orderByDesc(Application::getId));
        return new PageResult<>(toVOList(result.getRecords()),
                result.getTotal(), result.getCurrent(), result.getSize());
    }

    @Override
    public ApplicationSummaryVO mySummary() {
        Student student = currentStudent();
        List<Application> all = applicationMapper.selectList(Wrappers.<Application>lambdaQuery()
                .eq(Application::getStudentId, student.getId())
                .select(Application::getId, Application::getState, Application::getFinalCredit));

        long inProgress = 0;
        long approved = 0;
        long rejected = 0;
        BigDecimal totalCredit = BigDecimal.ZERO;
        for (Application item : all) {
            ApplicationStateEnum state = item.getState();
            switch (state) {
                case FINAL_APPROVED -> {
                    approved++;
                    if (item.getFinalCredit() != null) {
                        totalCredit = totalCredit.add(item.getFinalCredit());
                    }
                }
                case FINAL_REJECTED, REJECTED -> rejected++;
                default -> inProgress++;
            }
        }
        BigDecimal directCredit = creditGrantMapper.totalForStudent(student.getId());
        return new ApplicationSummaryVO(all.size(), inProgress, approved, rejected,
                totalCredit.add(directCredit).setScale(2, java.math.RoundingMode.HALF_UP), directCredit);
    }

    @Override
    public ApplicationDetailVO detail(Long id) {
        // 不做显式归属校验：数据范围由 DataScope 在 SQL 层收口（spec/05-permission.md §2），
        // 审核角色在学生数据范围内同样需要读取详情（spec/03-api.md 2.3「按数据范围」）。
        Application application = applicationMapper.selectById(id);
        if (application == null) {
            throw new BizException(ErrorCode.NOT_FOUND, "申报记录不存在");
        }
        List<AuditRecordVO> audits = auditRecords(id);
        AiAuditResult ai = aiAuditResultMapper.selectOne(Wrappers.<AiAuditResult>lambdaQuery()
                .eq(AiAuditResult::getApplicationId, id)
                .last("limit 1"));
        SemesterVO semester = semesterIndex().get(application.getSemesterId());
        String rejectRemark = audits.stream()
                .filter(a -> AuditActionEnum.REJECT.name().equals(a.action()))
                .reduce((first, second) -> second)
                .map(AuditRecordVO::remark)
                .orElse(null);

        return new ApplicationDetailVO(
                toVO(application, semester, ai, rejectRemark),
                applicantOf(application.getStudentId()),
                application.getAttachmentUrls() == null ? List.of() : application.getAttachmentUrls(),
                application.getResubmitRemark(),
                semester,
                ai == null ? null : new AiResultVO(ai.getOverall().name(), ai.getOverall().label(),
                        ai.getReasons(), ai.getDimensions(), ai.getCreatedAt()),
                audits);
    }

    /**
     * 申报人归属摘要：审核角色（班主任/学院/学生处）读详情时要看「这是谁、哪个班、哪个学院」。
     * <p>student 表同样受 DataScope 收口，因此这里顺带复核了一次归属——能看到申报就必然能
     * 读到其学生档案，读不到只可能是数据被并发删除，返回 null 由前端展示「—」。
     */
    private ApplicantVO applicantOf(Long studentId) {
        Student student = studentMapper.selectById(studentId);
        if (student == null) {
            return null;
        }
        User user = userMapper.selectById(student.getUserId());
        SchoolClass schoolClass = student.getClassId() == null
                ? null : schoolClassMapper.selectById(student.getClassId());
        College college = student.getCollegeId() == null
                ? null : collegeMapper.selectById(student.getCollegeId());
        return new ApplicantVO(student.getId(), student.getStudentNo(),
                user == null ? null : user.getName(),
                student.getClassId(), schoolClass == null ? null : schoolClass.getName(),
                student.getCollegeId(), college == null ? null : college.getName());
    }

    // ============================================================
    // 写操作
    // ============================================================

    @Override
    @Transactional
    public ApplicationVO create(ApplicationRequest request) {
        Student student = currentStudent();
        Semester semester = semesterService.requireWritable(request.getSemesterId());
        requireAwardTimeInPreviousAcademicYear(request.getAwardTime(), semester);
        var match = scoringService.match(request.getProjectCategory(), request.getCompetitionName(),
                request.getCompetitionEdition(), request.getCompetitionLevel(), request.getAwardLevel(),
                request.getPosition(), request.getAwardTime());
        requireAttachmentsOwned(request.getAttachmentUrls());
        String certificateNo = ExcelSupport.trimToNull(request.getCertificateNo());
        requireNotDuplicated(student.getId(), certificateNo, match.name(),
                request.getAwardTime(), null);

        Application entity = new Application();
        entity.setStudentId(student.getId());
        entity.setSemesterId(semester.getId());
        match.applyTo(entity);
        entity.setAwardTime(request.getAwardTime());
        entity.setCertificateNo(certificateNo);
        entity.setAttachmentUrls(List.copyOf(request.getAttachmentUrls()));
        // T1 提交：SUBMITTED 是 INSERT 的初值而非一次流转，故不经状态机
        // （决策 5 约束的是「已有的记录改状态」，见 ApplicationStateMachine 类注释）
        entity.setState(ApplicationStateEnum.SUBMITTED);
        insert(entity);

        operationLogService.record("APPLICATION_CREATE", TARGET_TYPE, entity.getId(),
                "提交申报：" + describe(entity));
        // 提交后自动触发 AI 审核（SPEC 5.8.1）：事务提交后才真正发车，见 AiAuditTrigger
        eventPublisher.publishEvent(new ApplicationSubmittedEvent(entity.getId()));
        return reload(entity.getId());
    }

    @Override
    @Transactional
    public ApplicationVO update(Long id, ApplicationRequest request) {
        Application existing = requireOwnedForUpdate(id);
        requireEditable(existing);
        requireSemesterUnchanged(existing, request.getSemesterId());
        Semester semester = semesterService.requireWritable(existing.getSemesterId());
        requireAwardTimeInPreviousAcademicYear(request.getAwardTime(), semester);
        var match = scoringService.match(request.getProjectCategory(), request.getCompetitionName(),
                request.getCompetitionEdition(), request.getCompetitionLevel(), request.getAwardLevel(),
                request.getPosition(), request.getAwardTime());
        requireAttachmentsOwned(request.getAttachmentUrls());
        String certificateNo = ExcelSupport.trimToNull(request.getCertificateNo());
        requireNotDuplicated(existing.getStudentId(), certificateNo, match.name(),
                request.getAwardTime(), id);

        Application update = new Application();
        match.applyTo(update);
        update.setAwardTime(request.getAwardTime());
        update.setCertificateNo(certificateNo);
        update.setAttachmentUrls(List.copyOf(request.getAttachmentUrls()));
        boolean restartAi = existing.getState() != ApplicationStateEnum.REJECTED;
        if (restartAi && existing.getState() != ApplicationStateEnum.SUBMITTED) {
            stateMachine.assertAllowed(existing.getState(), ApplicationStateEnum.SUBMITTED);
            update.setState(ApplicationStateEnum.SUBMITTED);
        }
        update(existing, update);

        operationLogService.record("APPLICATION_UPDATE", TARGET_TYPE, id,
                "修改申报：" + describe(update));
        if (restartAi) {
            restartAiAudit(id);
        }
        return reload(id);
    }

    @Override
    @Transactional
    public ApplicationVO resubmit(Long id, ResubmitRequest request) {
        Application existing = requireOwnedForUpdate(id);
        if (existing.getState() != ApplicationStateEnum.REJECTED) {
            throw new BizException(ErrorCode.ILLEGAL_STATE, "仅已驳回的申报可以重新提交");
        }
        // T13：REJECTED → SUBMITTED。合法性判定仍由状态机的转换表给出（决策 5），
        // 只是与内容改写合并在同一次稀疏 UPDATE 里，故用断言而非 transit
        stateMachine.assertAllowed(existing.getState(), ApplicationStateEnum.SUBMITTED);
        Semester semester = semesterService.requireWritable(existing.getSemesterId());
        requireAwardTimeInPreviousAcademicYear(existing.getAwardTime(), semester);
        requireAttachmentsOwned(existing.getAttachmentUrls());
        var match = scoringService.match(existing.getProjectCategory(), existing.getCompetitionName(),
                existing.getCompetitionEdition(), existing.getCompetitionLevel(), existing.getAwardLevel(),
                existing.getPosition(), existing.getAwardTime());

        Application update = new Application();
        match.applyTo(update);
        update.setResubmitRemark(ExcelSupport.trimToNull(request.getResubmitRemark()));
        // certificateNo 为 ALWAYS 更新策略，稀疏更新时必须显式带回原值，否则会被置空
        update.setCertificateNo(existing.getCertificateNo());
        update.setState(ApplicationStateEnum.SUBMITTED);
        update(existing, update);

        operationLogService.record("APPLICATION_RESUBMIT", TARGET_TYPE, id,
                "驳回后重新提交：" + describe(existing));
        restartAiAudit(id);
        return reload(id);
    }

    private void restartAiAudit(Long id) {
        aiAuditResultMapper.delete(Wrappers.<AiAuditResult>lambdaQuery()
                .eq(AiAuditResult::getApplicationId, id));
        eventPublisher.publishEvent(new ApplicationSubmittedEvent(id));
    }

    @Override
    @Transactional
    public void delete(Long id) {
        Application existing = requireOwnedForUpdate(id);
        if (!existing.getState().studentEditable()) {
            throw new BizException(ErrorCode.RECORD_LOCKED,
                    "记录已进入审核结果确认阶段，不可撤销或删除");
        }
        // SPEC 6-4：学期数据确认锁定后当期数据不可变更，删除同样受此约束
        semesterService.requireWritable(existing.getSemesterId());
        applicationMapper.deleteById(id);
        operationLogService.record("APPLICATION_DELETE", TARGET_TYPE, id, "撤销/删除申报：" + describe(existing));
    }

    // ============================================================
    // 校验
    // ============================================================

    /** 落库兜底：DB 唯一索引 uk_application_dup 命中时统一转为 40901（spec/02-database.md §9）。 */
    private void insert(Application entity) {
        try {
            applicationMapper.insert(entity);
        } catch (DuplicateKeyException e) {
            throw new BizException(ErrorCode.DUPLICATE_APPLICATION, "该证书已申报，请勿重复提交");
        }
    }

    private void update(Application existing, Application update) {
        try {
            int rows = applicationMapper.update(update, Wrappers.<Application>lambdaUpdate()
                    .eq(Application::getId, existing.getId())
                    .eq(Application::getState, existing.getState()));
            if (rows == 0) {
                throw new BizException(ErrorCode.ILLEGAL_STATE, "申报状态已变更，请刷新后重试");
            }
        } catch (DuplicateKeyException e) {
            throw new BizException(ErrorCode.DUPLICATE_APPLICATION, "该证书已申报，请勿重复提交");
        }
    }

    /**
     * 防重复申报（SPEC 6-6、spec/02-database.md §7.1）。
     * <p>有证书编号时按「学生 + 证书编号」判重（与唯一索引同口径）；编号为空时唯一索引不生效
     * （MySQL 允许多个 NULL），故按「同学生 + 空编号 + 同竞赛 + 同获奖时间」在应用层兜底。
     */
    private void requireNotDuplicated(Long studentId, String certificateNo, String competitionName,
                                      LocalDate awardTime, Long excludeId) {
        var wrapper = Wrappers.<Application>lambdaQuery()
                .eq(Application::getStudentId, studentId)
                .ne(excludeId != null, Application::getId, excludeId);
        if (certificateNo != null) {
            wrapper.eq(Application::getCertificateNo, certificateNo);
        } else {
            wrapper.isNull(Application::getCertificateNo)
                    .eq(Application::getCompetitionName, competitionName.trim())
                    .eq(Application::getAwardTime, awardTime);
        }
        if (applicationMapper.exists(wrapper)) {
            throw new BizException(ErrorCode.DUPLICATE_APPLICATION, certificateNo != null
                    ? "证书编号「" + certificateNo + "」已申报过，请勿重复提交"
                    : "已存在同一竞赛、同一获奖时间的申报，请填写证书编号以便区分");
        }
    }

    private void requireAwardTimeInPreviousAcademicYear(LocalDate awardTime, Semester semester) {
        var awardYear = semester.previousAcademicYear();
        if (!awardYear.contains(awardTime)) {
            throw new BizException(ErrorCode.PARAM_INVALID,
                    "获奖或结项时间须在上一学年 " + awardYear.startDate() + " ~ " + awardYear.endDate() + " 内");
        }
    }

    /** TASK-005 备注：附件 URL 必须来自本存储签发的上传凭证，拒绝任意地址。 */
    private void requireAttachmentsOwned(List<String> urls) {
        if (urls == null || urls.isEmpty()) {
            throw new BizException(ErrorCode.ILLEGAL_ATTACHMENT, "请至少上传一份证明材料");
        }
        for (String url : urls) {
            if (!storageProvider.owns(url)) {
                throw new BizException(ErrorCode.ILLEGAL_ATTACHMENT,
                        "附件地址不合法，请通过申报页面上传材料后重试");
            }
        }
    }

    private void requireEditable(Application application) {
        if (!application.getState().studentEditable()) {
            throw new BizException(ErrorCode.RECORD_LOCKED,
                    "记录当前状态为「" + application.getState().label() + "」，不可修改");
        }
    }

    /** 申报归属学期不可变更：修改只更新内容，学期由系统在提交时确定。 */
    private void requireSemesterUnchanged(Application existing, Long requestedSemesterId) {
        if (requestedSemesterId != null && !requestedSemesterId.equals(existing.getSemesterId())) {
            throw new BizException(ErrorCode.PARAM_INVALID, "申报所属学期不可变更");
        }
    }

    private Application requireOwnedForUpdate(Long id) {
        Application application = applicationMapper.selectForUpdate(id);
        if (application == null) {
            throw new BizException(ErrorCode.NOT_FOUND, "申报记录不存在");
        }
        if (!Objects.equals(application.getStudentId(), currentStudent().getId())) {
            throw new BizException(ErrorCode.DATA_SCOPE_DENIED, "无权操作他人的申报记录");
        }
        return application;
    }

    private Student currentStudent() {
        Long userId = SecurityUtils.currentUserId();
        Student student = studentMapper.selectOne(Wrappers.<Student>lambdaQuery()
                .eq(Student::getUserId, userId)
                .last("limit 1"));
        if (student == null) {
            throw new BizException(ErrorCode.DATA_SCOPE_DENIED, "当前账号未绑定学生档案，无法进行申报");
        }
        return student;
    }

    // ============================================================
    // 组装
    // ============================================================

    /** 写操作返回前重读一次：created_at / updated_at 由数据库默认值生成，插入后内存对象仍为空。 */
    private ApplicationVO reload(Long id) {
        return toVOList(List.of(applicationMapper.selectById(id))).get(0);
    }

    private List<ApplicationVO> toVOList(List<Application> records) {
        if (records.isEmpty()) {
            return List.of();
        }
        List<Long> ids = records.stream().map(Application::getId).toList();
        Map<Long, AiAuditResult> aiByApplication = aiAuditResultMapper.selectList(
                        Wrappers.<AiAuditResult>lambdaQuery().in(AiAuditResult::getApplicationId, ids))
                .stream()
                .collect(Collectors.toMap(AiAuditResult::getApplicationId, Function.identity(), (a, b) -> a));
        Map<Long, String> rejectRemarks = latestRejectRemarks(ids);
        Map<Long, SemesterVO> semesters = semesterIndex();
        return records.stream()
                .map(a -> toVO(a, semesters.get(a.getSemesterId()), aiByApplication.get(a.getId()),
                        rejectRemarks.get(a.getId())))
                .toList();
    }

    /** 每条申报取最近一次驳回备注（学生端卡片直接展示「为什么被驳回」，SPEC 5.1.4）。 */
    private Map<Long, String> latestRejectRemarks(List<Long> applicationIds) {
        Map<Long, String> remarks = new HashMap<>();
        auditRecordMapper.selectList(Wrappers.<AuditRecord>lambdaQuery()
                        .in(AuditRecord::getApplicationId, applicationIds)
                        .orderByDesc(AuditRecord::getId))
                .forEach(record -> {
                    if (record.getAction() == AuditActionEnum.REJECT) {
                        remarks.putIfAbsent(record.getApplicationId(), record.getRemark());
                    }
                });
        return remarks;
    }

    private List<AuditRecordVO> auditRecords(Long applicationId) {
        List<AuditRecord> records = auditRecordMapper.selectList(Wrappers.<AuditRecord>lambdaQuery()
                .eq(AuditRecord::getApplicationId, applicationId)
                .orderByAsc(AuditRecord::getId));
        if (records.isEmpty()) {
            return List.of();
        }
        List<Long> auditorIds = records.stream().map(AuditRecord::getAuditorId).distinct().toList();
        Map<Long, String> auditorNames = userMapper.selectList(Wrappers.<User>lambdaQuery()
                        .in(User::getId, auditorIds))
                .stream()
                .collect(Collectors.toMap(User::getId, User::getName, (a, b) -> a));
        return records.stream()
                .map(r -> new AuditRecordVO(r.getId(), r.getStage().name(), r.getStage().label(),
                        r.getAction().name(), r.getAction().label(), r.getRemark(),
                        auditorNames.get(r.getAuditorId()), r.getOverrideTargetId(), r.getCreatedAt()))
                .toList();
    }

    /** 学期索引：列表/详情都要展示学期名与「当前是否可写」，一次取全避免逐行查询。 */
    private Map<Long, SemesterVO> semesterIndex() {
        return semesterService.list(null).stream()
                .collect(Collectors.toMap(SemesterVO::id, Function.identity(), (a, b) -> a));
    }

    private ApplicationVO toVO(Application a, SemesterVO semester, AiAuditResult ai, String rejectRemark) {
        ApplicationStateEnum state = a.getState();
        // 前端显隐操作入口：状态可改 且 学期仍可写（SPEC 5.1.3 + 6-4），判定权仍在后端
        boolean editable = state.studentEditable() && semester != null && semester.writable();
        return new ApplicationVO(
                a.getId(),
                a.getSemesterId(),
                semester == null ? null : semester.name(),
                a.getProjectCategory(),
                a.getCompetitionType(),
                a.getCompetitionName(),
                a.getCompetitionEdition(),
                a.getCompetitionLevel(),
                a.getAwardLevel(),
                PositionEnum.displayLabel(a.getPosition()),
                a.getAwardTime(),
                a.getCertificateNo(),
                a.getCreditRuleGroup() == null ? null : a.getCreditSnapshot(),
                a.getFinalCredit(),
                state.name(),
                state.label(),
                ai == null ? null : ai.getOverall().name(),
                ai == null ? null : ai.getOverall().label(),
                ai == null ? null : ai.getReasons(),
                rejectRemark,
                a.getAttachmentUrls() == null ? 0 : a.getAttachmentUrls().size(),
                editable,
                a.getCreatedAt(),
                a.getUpdatedAt());
    }

    private ApplicationStateEnum parseState(String value) {
        ApplicationStateEnum state = ApplicationStateEnum.of(value);
        if (state == null) {
            throw new BizException(ErrorCode.PARAM_INVALID, "未知的申报状态：" + value);
        }
        return state;
    }

    private String describe(Application a) {
        return a.getCompetitionName() + " / " + a.getAwardLevel()
                + "（" + a.getAwardTime() + "）";
    }
}
