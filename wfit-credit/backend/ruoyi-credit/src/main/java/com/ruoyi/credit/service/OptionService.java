package com.ruoyi.credit.service;

import com.ruoyi.credit.domain.vo.OptionVO;
import com.ruoyi.credit.domain.vo.SemesterVO;

import java.util.List;

/** 申报表单与审核筛选的下拉选项。 */
public interface OptionService {

    /** 竞赛名称下拉：competition 启用项，可按类型/关键字过滤。 */
    List<OptionVO> competitions(String type, String keyword);

    /** 根据竞赛名称获取目录中的竞赛类型，竞赛不存在或已停用时返回 null。 */
    OptionVO competitionType(String name);

    /** 竞赛类型下拉。 */
    List<OptionVO> projectTypes();

    /** 本人位次/身份下拉（SPEC.md 5.1.2 字段 8）。 */
    List<OptionVO> positions();

    /**
     * 学生端申报入口展示用：覆盖当天的学期及其申报窗口是否开放（SPEC.md 5.7）。
     * 无学期覆盖当天时返回 null，前端据此展示「暂无进行中的申报周期」。
     */
    SemesterVO currentSemester();

    /**
     * 学期下拉（审核端筛选用）：三级审核各端都要按学期回看历史，而 {@code GET /api/semesters}
     * 是学生处 / 系统管理员的基础数据维护入口（spec/03-api.md §2.2），审核角色无权访问。
     *
     * @param status 按状态过滤（ACTIVE / LOCKED / ARCHIVED）；null 表示全部
     */
    List<SemesterVO> semesters(String status);
}
