package com.ruoyi.credit.domain.vo;

/**
 * 申报人归属摘要（spec/05-permission.md 的 CLASS / COLLEGE 数据范围对应的展示维度）。
 *
 * <p>审核角色读申报详情时必须知道「这是谁、哪个班、哪个学院」——队列行有这些字段，详情
 * 若不带就只能靠前端从列表行里拼，一旦刷新或直连详情就丢了归属信息。
 */
public record ApplicantVO(
        Long studentId,
        String studentNo,
        String studentName,
        Long classId,
        String className,
        Long collegeId,
        String collegeName
) {
}
