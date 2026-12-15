package com.ruoyi.kechuang.service;

import com.ruoyi.kechuang.common.api.PageResult;
import com.ruoyi.kechuang.dto.ProblemCreateRequest;
import com.ruoyi.kechuang.dto.ProblemRunRequest;
import com.ruoyi.kechuang.dto.ProblemUpdateRequest;
import com.ruoyi.kechuang.dto.ProblemVersionRequest;
import com.ruoyi.kechuang.security.IdempotentResponse;
import com.ruoyi.kechuang.security.SessionPrincipal;
import com.ruoyi.kechuang.vo.AssessmentProblemDetailVO;
import com.ruoyi.kechuang.vo.JudgeRunVO;
import com.ruoyi.kechuang.vo.PracticeAttemptDetailVO;
import com.ruoyi.kechuang.vo.ProblemImportResultVO;
import com.ruoyi.kechuang.vo.ProblemPracticeTestCaseSetVO;
import com.ruoyi.kechuang.vo.ProblemTestCaseSetVO;
import java.util.Map;

/**
 * 题库：题目 CRUD、批量导入、测试点管理、练习/试运行。
 *
 * <p>学生看公共题与本人 AI 专属题；管理端全量可见。导语的深度校验
 * （函数签名与测试点匹配、批量导入逐条报错）在服务层完成。
 */
public interface AssessmentProblemService {

    IdempotentResponse<AssessmentProblemDetailVO> create(
            ProblemCreateRequest request, SessionPrincipal actor, String key);

    /** 批量导入。请求体是 {problems:[...]} 信封；逐条校验失败返回 400 与错误清单。 */
    IdempotentResponse<ProblemImportResultVO> importProblems(
            Map<String, Object> request, SessionPrincipal actor, String key);

    /** 类型化详情（管理端与学生可见性校验同旧实现）。 */
    AssessmentProblemDetailVO detail(long id, SessionPrincipal actor);

    /**
     * 题库分页查询。keyword 会匹配标题、摘要、标签与题面；status/difficulty 由后台筛选使用，
     * 学生侧状态固定为已发布。搜索与筛选都在 SQL 里完成，作用于全库。
     */
    PageResult<AssessmentProblemDetailVO> list(
            SessionPrincipal actor,
            int page,
            int size,
            boolean mine,
            String keyword,
            String status,
            String difficulty,
            String ids);

    /**
     * 旧式详情（Map 形态）：给尚未迁移的依赖方（提交报告、助教）过渡用，
     * 全部迁移后删除。
     */
    Map<String, Object> get(long id, SessionPrincipal actor);

    AssessmentProblemDetailVO update(long id, ProblemUpdateRequest request, SessionPrincipal actor);

    ProblemTestCaseSetVO testCases(long id, SessionPrincipal actor);

    ProblemPracticeTestCaseSetVO practiceTestCases(long id, SessionPrincipal actor);

    JudgeRunVO practiceRun(long id, ProblemRunRequest request, SessionPrincipal actor);

    /** 单次练习记录详情（仅本人），给「批改报告 → 重做本题」回填代码用。 */
    PracticeAttemptDetailVO practiceAttempt(long attemptId, SessionPrincipal actor);

    JudgeRunVO trialRun(long id, ProblemRunRequest request, SessionPrincipal actor);

    IdempotentResponse<AssessmentProblemDetailVO> retire(
            long id, ProblemVersionRequest request, SessionPrincipal actor, String key);

    /** 物理删除未被引用的题目；被考核或提交引用时 409，只能退役。 */
    IdempotentResponse<AssessmentProblemDetailVO> delete(
            long id, ProblemVersionRequest request, SessionPrincipal actor, String key);
}
