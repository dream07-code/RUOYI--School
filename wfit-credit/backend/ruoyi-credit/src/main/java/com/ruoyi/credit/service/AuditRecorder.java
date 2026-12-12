package com.ruoyi.credit.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.ruoyi.credit.common.error.ErrorCode;
import com.ruoyi.credit.common.exception.BizException;
import com.ruoyi.credit.domain.entity.Application;
import com.ruoyi.credit.domain.entity.AuditRecord;
import com.ruoyi.credit.domain.enums.ApplicationStateEnum;
import com.ruoyi.credit.domain.enums.AuditActionEnum;
import com.ruoyi.credit.domain.enums.AuditStageEnum;
import com.ruoyi.credit.mapper.ApplicationMapper;
import com.ruoyi.credit.mapper.AuditRecordMapper;
import com.ruoyi.credit.security.SecurityUtils;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * 审核写入（SPEC 5.2 / 5.3；spec/04-state-machine.md §3 侧效动作）。三级审核（班主任 / 学院 /
 * 学生处）共用这一处落库：各级的差别只是「本层级待审态 + 通过后的下一态 + 留痕 stage」，
 * 由 {@link #decide} 的参数表达，避免三份几乎相同的状态流转代码各自漂移。
 *
 * <p><b>为什么单独一个 Bean</b>：批量审核要求「逐条独立事务」——一条越权或状态不符只应
 * 让那条失败，不能把整批一起回滚。Spring 的事务代理只在跨 Bean 调用时生效，把写入放进
 * 独立组件、由 {@link AuditService} 逐条调用，每个方法就是一个事务；
 * 若写在 AuditServiceImpl 里自调用，{@code @Transactional} 会被绕过，
 * 整批退化成一个事务（一侧失败全批作废）。
 *
 * <p><b>校验与写入同事务</b>：归属与状态校验放在事务内、写入之前。任何一条不通过都会在
 * 写库前抛出，回滚的是一个还没写过东西的空事务，不会留下半条留痕。
 */
@Component
public class AuditRecorder {

    private static final String TARGET_TYPE = "APPLICATION";

    private final ApplicationMapper applicationMapper;
    private final AuditRecordMapper auditRecordMapper;
    private final ApplicationStateMachine stateMachine;
    private final OperationLogService operationLogService;
    private final SemesterService semesterService;
    private final ApplicationScoringService scoringService;

    public AuditRecorder(ApplicationMapper applicationMapper,
                         AuditRecordMapper auditRecordMapper,
                         ApplicationStateMachine stateMachine,
                         OperationLogService operationLogService,
                         SemesterService semesterService,
                         ApplicationScoringService scoringService) {
        this.applicationMapper = applicationMapper;
        this.auditRecordMapper = auditRecordMapper;
        this.stateMachine = stateMachine;
        this.operationLogService = operationLogService;
        this.semesterService = semesterService;
        this.scoringService = scoringService;
    }

    /**
     * 班主任单条判定（T4/T5）：通过 → {@code TEACHER_PASSED}，驳回 → {@code REJECTED}，
     * 并写一条 {@code audit_record(TEACHER)}。
     */
    @Transactional
    public void teacherDecide(Long applicationId, AuditActionEnum action, String remark) {
        decide(applicationId, AuditStageEnum.TEACHER, ApplicationStateEnum.TEACHER_PENDING,
                ApplicationStateEnum.TEACHER_PASSED, ApplicationStateEnum.REJECTED,
                "该申报不在本人负责班级范围内", action, remark);
    }

    /**
     * 学院单条判定（T7/T8）：通过 → {@code COLLEGE_PASSED}，驳回 → {@code REJECTED}，
     * 并写一条 {@code audit_record(COLLEGE)}。
     *
     * <p>本次判定与班主任结论相反时，留痕带上 {@code override_target_id} 指向被推翻的那条
     * 班主任记录——这就是 SPEC 5.3「可推翻班主任审核结果」的纠错凭据（见 {@link #findOverrideTarget}）。
     */
    @Transactional
    public void collegeDecide(Long applicationId, AuditActionEnum action, String remark) {
        decide(applicationId, AuditStageEnum.COLLEGE, ApplicationStateEnum.COLLEGE_PENDING,
                ApplicationStateEnum.COLLEGE_PASSED, ApplicationStateEnum.REJECTED,
                "该申报不在本院范围内", action, remark);
    }

    /**
     * 学生处终审（T11/T12）：通过 → {@code FINAL_APPROVED}，
     * 驳回 → {@code FINAL_REJECTED}，并写一条 {@code audit_record(STUDENT_AFFAIRS)}。
     *
     * <p>与学院结论相反时留痕带 {@code override_target_id}，即 SPEC 5.4 的「可推翻学院结果」。
     */
    @Transactional
    public void affairsDecide(Long applicationId, AuditActionEnum action, String remark) {
        decide(applicationId, AuditStageEnum.STUDENT_AFFAIRS, ApplicationStateEnum.STUDENT_AFFAIRS_PENDING,
                ApplicationStateEnum.FINAL_APPROVED, ApplicationStateEnum.FINAL_REJECTED,
                "该申报不在全校数据范围内", action, remark);
    }

    /**
     * 学院「学期数据确认」的逐条流转：{@code COLLEGE_PASSED →(T9) SEMESTER_LOCKED →(T10)
     * STUDENT_AFFAIRS_PENDING}，不产生审核留痕（T9/T10 的触发者是系统，不是一次人工判定）。
     */
    @Transactional
    public void collegeConfirm(Long applicationId) {
        Application application = requireState(applicationId, ApplicationStateEnum.COLLEGE_PASSED,
                "该申报不在本院范围内");
        stateMachine.transit(application, ApplicationStateEnum.SEMESTER_LOCKED);
        stateMachine.transit(application, ApplicationStateEnum.STUDENT_AFFAIRS_PENDING);
        operationLogService.record("AUDIT_COLLEGE_CONFIRM", TARGET_TYPE, application.getId(),
                "学期数据确认，推送学生处：" + describe(application));
    }

    /** 班主任提交本班结果至学院（T6）：{@code TEACHER_PASSED → COLLEGE_PENDING}，不产生审核留痕。 */
    @Transactional
    public void teacherSubmitToCollege(Long applicationId) {
        Application application = requireInScope(applicationId);
        // T6 同样是一次状态写入，锁定后不得再发生（否则会把冻结记录推进学院链路）
        semesterService.requireUnlocked(application.getSemesterId());
        stateMachine.transit(application, ApplicationStateEnum.COLLEGE_PENDING);
        operationLogService.record("AUDIT_TEACHER_SUBMIT", TARGET_TYPE, application.getId(),
                "提交至学院审核：" + describe(application));
    }

    /**
     * 各级审核判定的公共主体：三重防线（spec/04-state-machine.md §4）。
     * <ol>
     *   <li>数据范围：{@link #requireInScope} 读不到即越权/不存在</li>
     *   <li>层级态：当前态必须等于本层级的待审态，否则 40904 —— 状态机只认边、不认人，
     *       而 {@code COLLEGE_PENDING → REJECTED}（T8）本身是一条合法边，不显式校验就会放行
     *       班主任去驳回一条已流转到学院的记录</li>
     *   <li>单跳：{@code stateMachine.transit} 校验下一态是否可达</li>
     * </ol>
     */
    private void decide(Long applicationId, AuditStageEnum stage, ApplicationStateEnum expected,
                        ApplicationStateEnum passed, ApplicationStateEnum rejected, String scopeHint,
                        AuditActionEnum action, String remark) {
        Application application = requireState(applicationId, expected, scopeHint);
        // 学期一经 LOCKED，任何角色不得再改记录状态（spec/04-state-machine.md §4-3）。
        // 学生处（终审）刻意不在此列：T11/T12 本来就发生在锁定之后。
        if (stage != AuditStageEnum.STUDENT_AFFAIRS) {
            semesterService.requireUnlocked(application.getSemesterId());
        }
        ApplicationStateEnum target = action == AuditActionEnum.PASS ? passed : rejected;
        boolean recognizeCredit = target == ApplicationStateEnum.FINAL_APPROVED && application.getCreditRuleGroup() != null;
        if (recognizeCredit) {
            scoringService.lockStudent(application.getStudentId());
        }
        Long overrideTargetId = findOverrideTarget(applicationId, stage, action);
        stateMachine.transit(application, target);
        if (recognizeCredit) {
            scoringService.recognize(application.getStudentId());
        }
        insertRecord(application.getId(), stage, action, remark, overrideTargetId);
        operationLogService.record("AUDIT_" + stage.name() + "_" + action.name(), TARGET_TYPE,
                application.getId(),
                stage.label() + action.label() + "：" + describe(application)
                        + (remark == null ? "" : "，备注：" + remark)
                        + (overrideTargetId == null ? "" : "（推翻下级审核记录 #" + overrideTargetId + "）"));
    }

    /**
     * 找出一条「被本次判定推翻」的下级审核留痕 id：本级结论与下级结论相反时成立
     * （下级通过与本级驳回、下级驳回与本级通过）。
     *
     * <p>只查有下级留痕、且结论相反的场景。同一记录的留痕可能有多条（驳回 → 学生重提 →
     * 再次流转），取最近一条即可——它才是本级要推翻的那个结论。
     *
     * @return 被推翻记录的 id；无下级留痕、结论一致、或本级就是最下一级时返回 null
     */
    private Long findOverrideTarget(Long applicationId, AuditStageEnum stage, AuditActionEnum action) {
        AuditStageEnum lower = switch (stage) {
            case COLLEGE -> AuditStageEnum.TEACHER;
            case STUDENT_AFFAIRS -> AuditStageEnum.COLLEGE;
            case TEACHER -> null;
        };
        if (lower == null) {
            return null;
        }
        AuditRecord last = auditRecordMapper.selectOne(Wrappers.<AuditRecord>lambdaQuery()
                .eq(AuditRecord::getApplicationId, applicationId)
                .eq(AuditRecord::getStage, lower)
                .orderByDesc(AuditRecord::getId)
                .last("limit 1"));
        if (last == null || last.getAction() == action) {
            return null;
        }
        return last.getId();
    }

    private void insertRecord(Long applicationId, AuditStageEnum stage, AuditActionEnum action,
                              String remark, Long overrideTargetId) {
        AuditRecord record = new AuditRecord();
        record.setApplicationId(applicationId);
        record.setAuditorId(SecurityUtils.currentUserId());
        record.setStage(stage);
        record.setAction(action);
        record.setRemark(remark);
        record.setOverrideTargetId(overrideTargetId);
        auditRecordMapper.insert(record);
    }

    /**
     * 取本级待审核记录：先按数据范围读取，读不到再探测存在性以给出准确错误码
     * （spec/05-permission.md §5-2 越权 40303、§2 单条写操作同样校验归属）。
     *
     * <p>状态前置条件必须在此显式校验：状态机只认「边」是否合法，不知道是谁在哪个层级触发，
     * 而 {@code COLLEGE_PENDING → REJECTED}（T8）本身是一条合法边 —— 只靠状态机会放行
     * 班主任去驳回一条已经流转到学院的记录。
     *
     * @param expected  本层级的待审态（班主任 TEACHER_PENDING / 学院 COLLEGE_PENDING / …）
     * @param scopeHint 越权时的提示语，例如「该申报不在本院范围内」
     */
    private Application requireState(Long applicationId, ApplicationStateEnum expected, String scopeHint) {
        // 班主任审核与学生编辑并发时，先锁定并读取最新状态，再决定是否可以写入。
        Application application = requireInScope(applicationId, scopeHint, expected == ApplicationStateEnum.TEACHER_PENDING);
        if (application.getState() != expected) {
            throw new BizException(ErrorCode.ILLEGAL_STATE,
                    "记录当前状态为「" + application.getState().label() + "」，不在「"
                            + expected.label() + "」状态，无法在此层级处理");
        }
        return application;
    }

    /**
     * 按数据范围读取单条申报。两种失败必须分开：收口后的查询对「记录不存在」与「不在本人
     * 管理范围」都返回 null，靠一次绕过数据范围的存在性探测才能给出 404 / 40303
     * （spec/03-api.md §4、spec/05-permission.md §5-2）。
     */
    private Application requireInScope(Long applicationId, String scopeHint, boolean lock) {
        Application application = lock ? applicationMapper.selectForUpdate(applicationId)
                : applicationMapper.selectById(applicationId);
        if (application != null) {
            return application;
        }
        if (applicationMapper.selectIdIgnoringScope(applicationId) == null) {
            throw new BizException(ErrorCode.NOT_FOUND, "申报记录不存在");
        }
        throw new BizException(ErrorCode.DATA_SCOPE_DENIED, scopeHint);
    }

    /** 不限定状态、只校验归属（提交至学院这类「记录已由本级处理过」的场景用）。 */
    private Application requireInScope(Long applicationId) {
        return requireInScope(applicationId, "该申报不在本人负责班级范围内", false);
    }

    private String describe(Application application) {
        return application.getCompetitionName() + " / " + application.getAwardLevel()
                + "（" + application.getAwardTime() + "）";
    }
}
