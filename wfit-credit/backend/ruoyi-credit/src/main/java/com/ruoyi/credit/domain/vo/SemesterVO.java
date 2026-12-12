package com.ruoyi.credit.domain.vo;

import java.time.LocalDate;

public record SemesterVO(
        Long id,
        String name,
        LocalDate startDate,
        LocalDate endDate,
        LocalDate awardStartDate,
        LocalDate awardEndDate,
        String channelStatus,
        String status,
        /** 是否覆盖当天（前端「当前学期」标记） */
        boolean current,
        /** 申报窗口是否对当前时间开放：status=ACTIVE 且通道 OPEN 且 start ≤ today ≤ end */
        boolean writable) {
}
