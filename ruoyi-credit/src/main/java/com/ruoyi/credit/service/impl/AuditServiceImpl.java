package com.ruoyi.credit.service.impl;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.ruoyi.credit.common.error.ErrorCode;
import com.ruoyi.credit.common.exception.BizException;
import com.ruoyi.credit.common.result.PageResult;
import com.ruoyi.credit.common.util.ExcelSupport;
import com.ruoyi.credit.common.util.PageSupport;
import com.ruoyi.credit.domain.dto.AuditBatchRequest;
import com.ruoyi.credit.domain.dto.AuditQueueQuery;
import com.ruoyi.credit.domain.entity.Application;
import com.ruoyi.credit.domain.entity.Semester;
import com.ruoyi.credit.domain.enums.AiOverallEnum;
import com.ruoyi.credit.domain.enums.ApplicationStateEnum;
import com.ruoyi.credit.domain.enums.AuditActionEnum;
import com.ruoyi.credit.domain.enums.AuditStageEnum;
import com.ruoyi.credit.domain.enums.SemesterStatusEnum;
import com.ruoyi.credit.domain.vo.AuditQueueItemVO;
import com.ruoyi.credit.domain.vo.AuditStatsVO;
import com.ruoyi.credit.domain.vo.BatchResultVO;
import com.ruoyi.credit.domain.vo.ClassProgressVO;
import com.ruoyi.credit.dao.ApplicationMapper;
import com.ruoyi.credit.dao.SemesterMapper;
import com.ruoyi.credit.service.AuditRecorder;
import com.ruoyi.credit.service.AuditService;
import com.ruoyi.credit.service.OperationLogService;
import com.ruoyi.credit.service.SemesterService;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;

/**
 * 三级审核实现（spec/03-api.md §2.5）。本任务落地班主任一级（T4/T5/T6）。
 *
 * <p>数据范围不在本类里写：队列查询走 {@code application} 表的 DataScope 注入，单条写操作走
 * {@link AuditRecorder} 内的一次探测读取，两条路径都以「数据不可见」为最终防线
 * （spec/05-permission.md §2、§4）。
 */
@Service("creditAuditServiceImpl")
public class AuditServiceImpl implements AuditService {

    /** 「不限状态」的哨兵值，供审核角色回看本班历史（前端筛选下拉用） */
    private static final String STATE_ALL = "ALL";
    /** 40903 提示里最多列出几条未审核记录，避免消息过长 */
    private static final int PENDING_PREVIEW = 3;

    private final ApplicationMapper applicationMapper;
    private final SemesterMapper semesterMapper;
    private final AuditRecorder auditRecorder;
    private final OperationLogService operationLogService;
    private final SemesterService semesterService;

    public AuditServiceImpl(ApplicationMapper applicationMapper,
                            SemesterMapper semesterMapper,
                            AuditRecorder auditRecorder,
                            OperationLogService operationLogService,
                            SemesterService semesterService) {
        this.applicationMapper = applicationMapper;
        this.semesterMapper = semesterMapper;
        this.auditRecorder = auditRecorder;
        this.operationLogService = operationLogService;
        this.semesterService = semesterService;
    }

    // ============================================================
    // 队列
    // ============================================================

    @Override
    public PageResult<AuditQueueItemVO> teacherQueue(AuditQueueQuery query) {
        return page(query, ApplicationStateEnum.TEACHER_PENDING, query.getAbnormalOnly());
    }

    @Override
    public PageResult<AuditQueueItemVO> collegeQueue(AuditQueueQuery query) {
        return page(query, ApplicationStateEnum.COLLEGE_PENDING, query.getAbnormalOnly());
    }

    @Override
    public PageResult<AuditQueueItemVO> collegeAnomalies(AuditQueueQuery query) {
        // 专项页看的是「问题数据」，不默认收敛到某一状态：AI 异常多发生在审核链早期，
        // 而不通过记录已经落在 REJECTED，任何单一状态都会漏掉另一半。
        return page(query, null, true);
    }

    /** 三级队列共用的一次分页查询：差别只有「默认状态」与是否只取问题数据。 */
    private PageResult<AuditQueueItemVO> page(AuditQueueQuery query,
                                              ApplicationStateEnum defaultState,
                                              Boolean abnormalOnly) {
        Page<AuditQueueItemVO> page = new Page<>(PageSupport.current(query.getPage()),
                PageSupport.size(query.getSize()));
        IPage<AuditQueueItemVO> result = applicationMapper.selectAuditQueue(page,
                resolveState(query.getState(), defaultState),
                resolveAiOverall(query.getAiOverall()),
                query.getSemesterId(),
                ExcelSupport.trimToNull(query.getKeyword()),
                query.getClassId(),
                query.getCollegeId(),
                ExcelSupport.trimToNull(query.getGrade()),
                ExcelSupport.trimToNull(query.getCompetitionType()),
                abnormalOnly);
        List<AuditQueueItemVO> list = result.getRecords();
        list.forEach(AuditQueueItemVO::fillLabels);
        return new PageResult<>(list, result.getTotal(), result.getCurrent(), result.getSize());
    }

    /**
     * 状态筛选取值：省略 → 该层级的待审核态（队列默认只看「待我处理」）；
     * {@code ALL} → 不限（回看历史）；其余按枚举码解析，未知值报 40001 而非静默返回空列表。
     *
     * @param defaultState 省略时的默认态；传 null 表示省略即不限（异常专项页用）
     */
    private String resolveState(String raw, ApplicationStateEnum defaultState) {
        String value = ExcelSupport.trimToNull(raw);
        if (value == null) {
            return defaultState == null ? null : defaultState.name();
        }
        if (STATE_ALL.equalsIgnoreCase(value)) {
            return null;
        }
        ApplicationStateEnum state = ApplicationStateEnum.of(value);
        if (state == null) {
            throw new BizException(ErrorCode.PARAM_INVALID, "未知的申报状态：" + value);
        }
        return state.name();
    }

    private String resolveAiOverall(String raw) {
        String value = ExcelSupport.trimToNull(raw);
        if (value == null || STATE_ALL.equalsIgnoreCase(value)) {
            return null;
        }
        AiOverallEnum overall = AiOverallEnum.of(value);
        if (overall == null) {
            throw new BizException(ErrorCode.PARAM_INVALID, "未知的 AI 审核结论：" + value);
        }
        return overall.name();
    }

    // ============================================================
    // 审核
    // ============================================================

    @Override
    public BatchResultVO teacherBatch(AuditBatchRequest request) {
        AuditActionEnum action = parseAction(request.getAction());
        String remark = ExcelSupport.trimToNull(request.getRemark());
        List<BatchResultVO.Failure> failed = new ArrayList<>();
        int succeeded = 0;
        for (Long id : request.getIds()) {
            // 逐条隔离：任一条越权或状态不符只记入 failed，不牵连同批次其余记录
            try {
                auditRecorder.teacherDecide(id, action, remark);
                succeeded++;
            } catch (BizException e) {
                failed.add(new BatchResultVO.Failure(id, e.getErrorCode().code(), e.getMessage()));
            }
        }
        return new BatchResultVO(succeeded, failed);
    }

    @Override
    public int submitToCollege(Long semesterId) {
        Semester semester = requireSemester(semesterId);

        // 前置条件：本班该学期的申报全部审核完毕（SPEC 5.2「提交本班全部审核结果」）。
        // 数据范围由 DataScope 注入，这里查到的就是本班数据。
        List<Application> pending = applicationMapper.selectList(Wrappers.<Application>lambdaQuery()
                .eq(Application::getSemesterId, semester.getId())
                .in(Application::getState, ApplicationStateEnum.SUBMITTED,
                        ApplicationStateEnum.AI_DONE, ApplicationStateEnum.TEACHER_PENDING)
                .orderByAsc(Application::getId));
        if (!pending.isEmpty()) {
            throw new BizException(ErrorCode.UNAUDITED_DATA_EXISTS,
                    "本班还有 " + pending.size() + " 条申报未完成审核，无法提交至学院：" + preview(pending));
        }

        List<Application> passed = applicationMapper.selectList(Wrappers.<Application>lambdaQuery()
                .eq(Application::getSemesterId, semester.getId())
                .eq(Application::getState, ApplicationStateEnum.TEACHER_PASSED)
                .orderByAsc(Application::getId));
        int submitted = 0;
        for (Application application : passed) {
            try {
                auditRecorder.teacherSubmitToCollege(application.getId());
                submitted++;
            } catch (BizException e) {
                // 理论上不可达（同事务外无并发改状态的入口）；记日志而非中断整批
                operationLogService.record("AUDIT_TEACHER_SUBMIT_SKIP", "APPLICATION", application.getId(),
                        "提交至学院被跳过：" + e.getMessage());
            }
        }
        operationLogService.record("AUDIT_TEACHER_SUBMIT", "SEMESTER", semester.getId(),
                "班主任提交本班审核结果至学院：" + semester.getName() + "，共 " + submitted + " 条");
        return submitted;
    }

    // ============================================================
    // 学院一级（SPEC 5.3）
    // ============================================================

    @Override
    public AuditStatsVO collegeStats(Long semesterId) {
        return applicationMapper.selectAuditStats(semesterId,
                AuditStageEnum.COLLEGE.name(), ApplicationStateEnum.COLLEGE_PENDING.name());
    }

    @Override
    public List<ClassProgressVO> collegeProgress(Long semesterId) {
        List<ClassProgressVO> progress = applicationMapper.selectClassProgress(semesterId);
        progress.forEach(ClassProgressVO::fillPercent);
        return progress;
    }

    @Override
    public BatchResultVO collegeBatch(AuditBatchRequest request) {
        AuditActionEnum action = parseAction(request.getAction());
        String remark = ExcelSupport.trimToNull(request.getRemark());
        List<BatchResultVO.Failure> failed = new ArrayList<>();
        int succeeded = 0;
        for (Long id : request.getIds()) {
            try {
                auditRecorder.collegeDecide(id, action, remark);
                succeeded++;
            } catch (BizException e) {
                failed.add(new BatchResultVO.Failure(id, e.getErrorCode().code(), e.getMessage()));
            }
        }
        return new BatchResultVO(succeeded, failed);
    }

    @Override
    public int confirmSemester(Long semesterId) {
        Semester semester = requireSemester(semesterId);
        // 先校验后写入：学期已锁定/已归档时立刻失败，不能推完一批记录才发现锁不上
        // （此处刻意不用 requireWritable——确认锁定通常发生在申报截止之后，校验它会误判 40902）。
        if (semester.getStatus() != SemesterStatusEnum.ACTIVE) {
            throw new BizException(ErrorCode.SEMESTER_LOCKED,
                    "学期「" + semester.getName() + "」当前为 " + semester.getStatus() + "，无法再次确认");
        }

        // 前置条件：本院该学期的申报在学院这一层不能有遗留（SPEC 5.3「完成全院审核后执行学期数据确认」）。
        List<Application> pending = applicationMapper.selectList(Wrappers.<Application>lambdaQuery()
                .eq(Application::getSemesterId, semester.getId())
                .eq(Application::getState, ApplicationStateEnum.COLLEGE_PENDING)
                .orderByAsc(Application::getId));
        if (!pending.isEmpty()) {
            throw new BizException(ErrorCode.UNAUDITED_DATA_EXISTS,
                    "本院还有 " + pending.size() + " 条申报未完成学院审核，无法确认锁定：" + preview(pending));
        }

        List<Application> passed = applicationMapper.selectList(Wrappers.<Application>lambdaQuery()
                .eq(Application::getSemesterId, semester.getId())
                .eq(Application::getState, ApplicationStateEnum.COLLEGE_PASSED)
                .orderByAsc(Application::getId));
        int pushed = 0;
        List<Long> skipped = new ArrayList<>();
        for (Application application : passed) {
            try {
                auditRecorder.collegeConfirm(application.getId());
                pushed++;
            } catch (BizException e) {
                skipped.add(application.getId());
            }
        }
        // 确认锁定是不可逆的（spec/04-state-machine.md §4-3），有记录没推成功就不能往下锁：
        // 否则学期被冻结，遗留记录却停在 COLLEGE_PASSED 永远等不到学生处。
        if (!skipped.isEmpty()) {
            throw new BizException(ErrorCode.ILLEGAL_STATE,
                    "有 " + skipped.size() + " 条记录在确认过程中状态发生变化，未完成推送，请刷新后重试");
        }

        semesterService.lock(semester.getId());
        operationLogService.record("SEMESTER_CONFIRM", "SEMESTER", semester.getId(),
                "学院完成学期数据确认：「" + semester.getName() + "」，推送学生处 " + pushed + " 条");
        return pushed;
    }

    // ============================================================
    // 学生处一级（SPEC 5.4）
    // ============================================================

    @Override
    public PageResult<AuditQueueItemVO> affairsQueue(AuditQueueQuery query) {
        return page(query, ApplicationStateEnum.STUDENT_AFFAIRS_PENDING, query.getAbnormalOnly());
    }

    @Override
    public AuditStatsVO affairsStats(Long semesterId) {
        return applicationMapper.selectAuditStats(semesterId,
                AuditStageEnum.STUDENT_AFFAIRS.name(), ApplicationStateEnum.STUDENT_AFFAIRS_PENDING.name());
    }

    @Override
    public BatchResultVO affairsBatch(AuditBatchRequest request) {
        AuditActionEnum action = parseAction(request.getAction());
        String remark = ExcelSupport.trimToNull(request.getRemark());
        List<BatchResultVO.Failure> failed = new ArrayList<>();
        int succeeded = 0;
        for (Long id : request.getIds()) {
            try {
                auditRecorder.affairsDecide(id, action, remark);
                succeeded++;
            } catch (BizException e) {
                failed.add(new BatchResultVO.Failure(id, e.getErrorCode().code(), e.getMessage()));
            }
        }
        return new BatchResultVO(succeeded, failed);
    }

    /** 学期解析：指定 id 取该学期；未指定取覆盖当天的学期（无则 40302）。 */
    private Semester requireSemester(Long semesterId) {
        if (semesterId != null) {
            Semester semester = semesterMapper.selectById(semesterId);
            if (semester == null) {
                throw new BizException(ErrorCode.NOT_FOUND, "学期不存在");
            }
            return semester;
        }
        Semester current = semesterMapper.selectOne(Wrappers.<Semester>lambdaQuery()
                .le(Semester::getStartDate, LocalDate.now())
                .ge(Semester::getEndDate, LocalDate.now())
                .last("limit 1"));
        if (current == null) {
            throw new BizException(ErrorCode.SEMESTER_LOCKED, "当前没有进行中的学期，无法提交至学院");
        }
        return current;
    }

    private String preview(List<Application> pending) {
        String names = pending.stream()
                .limit(PENDING_PREVIEW)
                .map(Application::getCompetitionName)
                .collect(Collectors.joining("、"));
        return pending.size() > PENDING_PREVIEW ? names + " 等" : names;
    }

    private AuditActionEnum parseAction(String raw) {
        String value = ExcelSupport.trimToNull(raw);
        try {
            return AuditActionEnum.valueOf(value == null ? "" : value.toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            throw new BizException(ErrorCode.PARAM_INVALID, "未知的审核动作：" + raw);
        }
    }
}
