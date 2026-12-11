package com.ruoyi.kechuang.controller;

import com.ruoyi.kechuang.common.api.ApiResponse;
import com.ruoyi.kechuang.common.api.PageResult;
import com.ruoyi.kechuang.dto.ProblemCreateRequest;
import com.ruoyi.kechuang.dto.ProblemRunRequest;
import com.ruoyi.kechuang.dto.ProblemUpdateRequest;
import com.ruoyi.kechuang.dto.ProblemVersionRequest;
import com.ruoyi.kechuang.security.CurrentUser;
import com.ruoyi.kechuang.security.IdempotentResponse;
import com.ruoyi.kechuang.security.SessionPrincipal;
import com.ruoyi.kechuang.service.AssessmentProblemService;
import com.ruoyi.kechuang.vo.AssessmentProblemDetailVO;
import com.ruoyi.kechuang.vo.JudgeRunVO;
import com.ruoyi.kechuang.vo.ProblemImportResultVO;
import com.ruoyi.kechuang.vo.ProblemPracticeTestCaseSetVO;
import com.ruoyi.kechuang.vo.ProblemTestCaseSetVO;
import jakarta.validation.Valid;
import java.util.Map;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** 题库：题目 CRUD、批量导入、测试点管理、练习/试运行。 */
@RestController
@RequestMapping("/kechuang/assessment-problems")
public class AssessmentProblemController {

    private final AssessmentProblemService problems;

    public AssessmentProblemController(AssessmentProblemService problems) {
        this.problems = problems;
    }

    @GetMapping
    public ApiResponse<PageResult<AssessmentProblemDetailVO>> list(
            @CurrentUser SessionPrincipal actor,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "false") boolean mine,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String difficulty,
            @RequestParam(required = false) String ids) {
        return ApiResponse.success(problems.list(actor, page, size, mine, keyword, status, difficulty, ids));
    }

    @PostMapping
    public ResponseEntity<ApiResponse<AssessmentProblemDetailVO>> create(
            @Valid @RequestBody ProblemCreateRequest request,
            @RequestHeader("Idempotency-Key") String key,
            @CurrentUser SessionPrincipal actor) {
        IdempotentResponse<AssessmentProblemDetailVO> result = problems.create(request, actor, key);
        return ResponseEntity.status(result.status()).body(result.body());
    }

    @PostMapping("/import")
    public ResponseEntity<ApiResponse<ProblemImportResultVO>> importProblems(
            @RequestBody Map<String, Object> request,
            @RequestHeader("Idempotency-Key") String key,
            @CurrentUser SessionPrincipal actor) {
        // 批量导入的信封是 {problems:[...]}，逐条错误要按原始下标回给前端，保持 Map 形态。
        IdempotentResponse<ProblemImportResultVO> result = problems.importProblems(request, actor, key);
        return ResponseEntity.status(result.status()).body(result.body());
    }

    @GetMapping("/{problemId}")
    public ApiResponse<AssessmentProblemDetailVO> get(
            @PathVariable long problemId, @CurrentUser SessionPrincipal actor) {
        return ApiResponse.success(problems.detail(problemId, actor));
    }

    @GetMapping("/{problemId}/test-cases")
    public ApiResponse<ProblemTestCaseSetVO> testCases(
            @PathVariable long problemId, @CurrentUser SessionPrincipal actor) {
        return ApiResponse.success(problems.testCases(problemId, actor));
    }

    @GetMapping("/{problemId}/practice-test-cases")
    public ApiResponse<ProblemPracticeTestCaseSetVO> practiceTestCases(
            @PathVariable long problemId, @CurrentUser SessionPrincipal actor) {
        return ApiResponse.success(problems.practiceTestCases(problemId, actor));
    }

    @PostMapping("/{problemId}/practice-run")
    public ApiResponse<JudgeRunVO> practiceRun(
            @PathVariable long problemId,
            @Valid @RequestBody ProblemRunRequest request,
            @CurrentUser SessionPrincipal actor) {
        return ApiResponse.success(problems.practiceRun(problemId, request, actor));
    }

    @PostMapping("/{problemId}/trial-run")
    public ApiResponse<JudgeRunVO> trialRun(
            @PathVariable long problemId,
            @Valid @RequestBody ProblemRunRequest request,
            @CurrentUser SessionPrincipal actor) {
        return ApiResponse.success(problems.trialRun(problemId, request, actor));
    }

    @PatchMapping("/{problemId}")
    public ApiResponse<AssessmentProblemDetailVO> update(
            @PathVariable long problemId,
            @Valid @RequestBody ProblemUpdateRequest request,
            @CurrentUser SessionPrincipal actor) {
        return ApiResponse.success(problems.update(problemId, request, actor));
    }

    @PostMapping("/{problemId}/retire")
    public ResponseEntity<ApiResponse<AssessmentProblemDetailVO>> retire(
            @PathVariable long problemId,
            @Valid @RequestBody ProblemVersionRequest request,
            @RequestHeader("Idempotency-Key") String key,
            @CurrentUser SessionPrincipal actor) {
        IdempotentResponse<AssessmentProblemDetailVO> result = problems.retire(problemId, request, actor, key);
        return ResponseEntity.status(result.status()).body(result.body());
    }

    @PostMapping("/{problemId}/delete")
    public ResponseEntity<ApiResponse<AssessmentProblemDetailVO>> delete(
            @PathVariable long problemId,
            @Valid @RequestBody ProblemVersionRequest request,
            @RequestHeader("Idempotency-Key") String key,
            @CurrentUser SessionPrincipal actor) {
        IdempotentResponse<AssessmentProblemDetailVO> result = problems.delete(problemId, request, actor, key);
        return ResponseEntity.status(result.status()).body(result.body());
    }
}
