package com.ruoyi.credit.controller;

import com.ruoyi.common.annotation.Log;
import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.common.core.page.TableDataInfo;
import com.ruoyi.credit.common.util.PageTables;
import com.ruoyi.common.enums.BusinessType;
import com.ruoyi.credit.common.result.PageResult;
import com.ruoyi.credit.domain.dto.AuditBatchRequest;
import com.ruoyi.credit.domain.dto.AuditQueueQuery;
import com.ruoyi.credit.domain.dto.SemesterRefRequest;
import com.ruoyi.credit.domain.vo.AuditQueueItemVO;
import com.ruoyi.credit.service.AuditService;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 三级审核控制器（班主任 / 学院 / 学生处）
 */
@RestController("creditAuditController")
@RequestMapping("/credit/audits")
public class AuditController extends BaseController {

    private final AuditService auditService;

    public AuditController(AuditService auditService) {
        this.auditService = auditService;
    }

    @GetMapping("/teacher/queue")
    @PreAuthorize("@creditGuard.hasExactRole('TEACHER') and @ss.hasPermi('credit:audit:teacher')")
    public TableDataInfo teacherQueue(AuditQueueQuery query) {
        PageResult<AuditQueueItemVO> page = auditService.teacherQueue(query);
        return PageTables.of(page.getList(), page.getTotal(), page.getPage(), page.getSize());
    }

    @PostMapping("/teacher/batch")
    @PreAuthorize("@creditGuard.hasExactRole('TEACHER') and @ss.hasPermi('credit:audit:teacher')")
    @Log(title = "班主任批量审核", businessType = BusinessType.UPDATE)
    public AjaxResult teacherBatch(@Valid @RequestBody AuditBatchRequest request) {
        return success(auditService.teacherBatch(request));
    }

    @PostMapping("/teacher/submit")
    @PreAuthorize("@creditGuard.hasExactRole('TEACHER') and @ss.hasPermi('credit:audit:teacher')")
    @Log(title = "班主任提交学院审核", businessType = BusinessType.UPDATE)
    public AjaxResult teacherSubmit(@RequestBody(required = false) SemesterRefRequest request) {
        return success(auditService.submitToCollege(request == null ? null : request.getSemesterId()));
    }

    @GetMapping("/college/queue")
    @PreAuthorize("@creditGuard.hasExactRole('COLLEGE_ADMIN') and @ss.hasPermi('credit:audit:college')")
    public TableDataInfo collegeQueue(AuditQueueQuery query) {
        PageResult<AuditQueueItemVO> page = auditService.collegeQueue(query);
        return PageTables.of(page.getList(), page.getTotal(), page.getPage(), page.getSize());
    }

    @GetMapping("/college/stats")
    @PreAuthorize("@creditGuard.hasExactRole('COLLEGE_ADMIN') and @ss.hasPermi('credit:audit:college')")
    public AjaxResult collegeStats(@RequestParam(required = false) Long semesterId) {
        return success(auditService.collegeStats(semesterId));
    }

    @GetMapping("/college/anomalies")
    @PreAuthorize("@creditGuard.hasExactRole('COLLEGE_ADMIN') and @ss.hasPermi('credit:audit:college')")
    public TableDataInfo collegeAnomalies(AuditQueueQuery query) {
        PageResult<AuditQueueItemVO> page = auditService.collegeAnomalies(query);
        return PageTables.of(page.getList(), page.getTotal(), page.getPage(), page.getSize());
    }

    @GetMapping("/college/progress")
    @PreAuthorize("@creditGuard.hasExactRole('COLLEGE_ADMIN') and @ss.hasPermi('credit:audit:college')")
    public AjaxResult collegeProgress(@RequestParam(required = false) Long semesterId) {
        return success(auditService.collegeProgress(semesterId));
    }

    @PostMapping("/college/batch")
    @PreAuthorize("@creditGuard.hasExactRole('COLLEGE_ADMIN') and @ss.hasPermi('credit:audit:college')")
    @Log(title = "学院批量审核", businessType = BusinessType.UPDATE)
    public AjaxResult collegeBatch(@Valid @RequestBody AuditBatchRequest request) {
        return success(auditService.collegeBatch(request));
    }

    @PostMapping("/college/confirm-semester")
    @PreAuthorize("@creditGuard.hasExactRole('COLLEGE_ADMIN') and @ss.hasPermi('credit:audit:college')")
    @Log(title = "学院确认学期数据", businessType = BusinessType.UPDATE)
    public AjaxResult collegeConfirmSemester(@RequestBody(required = false) SemesterRefRequest request) {
        return success(auditService.confirmSemester(request == null ? null : request.getSemesterId()));
    }

    @GetMapping("/affairs/queue")
    @PreAuthorize("@creditGuard.hasExactRole('STUDENT_AFFAIRS_ADMIN') and @ss.hasPermi('credit:audit:affairs')")
    public TableDataInfo affairsQueue(AuditQueueQuery query) {
        PageResult<AuditQueueItemVO> page = auditService.affairsQueue(query);
        return PageTables.of(page.getList(), page.getTotal(), page.getPage(), page.getSize());
    }

    @GetMapping("/affairs/stats")
    @PreAuthorize("@creditGuard.hasExactRole('STUDENT_AFFAIRS_ADMIN') and @ss.hasPermi('credit:audit:affairs')")
    public AjaxResult affairsStats(@RequestParam(required = false) Long semesterId) {
        return success(auditService.affairsStats(semesterId));
    }

    @PostMapping("/affairs/batch")
    @PreAuthorize("@creditGuard.hasExactRole('STUDENT_AFFAIRS_ADMIN') and @ss.hasPermi('credit:audit:affairs')")
    @Log(title = "学生处终审", businessType = BusinessType.UPDATE)
    public AjaxResult affairsBatch(@Valid @RequestBody AuditBatchRequest request) {
        return success(auditService.affairsBatch(request));
    }
}
