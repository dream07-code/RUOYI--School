package com.ruoyi.credit.domain.vo;

import com.ruoyi.credit.domain.enums.ApplicationCategory;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 我的申报列表项（spec/03-api.md 2.3）：含状态、AI 结果摘要与最近一次驳回备注。
 *
 * @param editable 当前是否可由学生修改/删除（SPEC 5.1.3），前端据此显隐操作入口；
 *                 最终判定仍在后端。
 */
public record ApplicationVO(
        Long id,
        Long semesterId,
        String semesterName,
        ApplicationCategory projectCategory,
        String competitionType,
        String competitionName,
        String competitionEdition,
        String competitionLevel,
        String awardLevel,
        String position,
        LocalDate awardTime,
        String certificateNo,
        BigDecimal creditSnapshot,
        BigDecimal finalCredit,
        String state,
        String stateText,
        String aiOverall,
        String aiOverallText,
        String aiReasons,
        String rejectRemark,
        int attachmentCount,
        boolean editable,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {
}
