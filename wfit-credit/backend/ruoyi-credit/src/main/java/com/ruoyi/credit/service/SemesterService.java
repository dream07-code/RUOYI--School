package com.ruoyi.credit.service;

import com.ruoyi.credit.domain.dto.ChannelSwitchRequest;
import com.ruoyi.credit.domain.dto.SemesterRequest;
import com.ruoyi.credit.domain.entity.Semester;
import com.ruoyi.credit.domain.vo.SemesterVO;

import java.util.List;

/**
 * 学期与申报时间控制（SPEC.md 5.7；TASK-004）。
 * <p>{@link #requireWritable} 是学生写操作的**唯一入口校验**：提交/修改/重提都必须先过这一关。
 */
public interface SemesterService {

    /** 全部学期，按申报开始时间倒序；可按状态过滤。 */
    List<SemesterVO> list(String status);

    SemesterVO create(SemesterRequest request);

    SemesterVO update(Long id, SemesterRequest request);

    /** 申报通道开关（OPEN/CLOSED），仅 ACTIVE 学期可切换。 */
    SemesterVO switchChannel(Long id, ChannelSwitchRequest request);

    /**
     * 学期数据确认锁定：ACTIVE → LOCKED（spec/04-state-machine.md T9/T10、SPEC 7）。
     * <p>这是「数据固化」的分界点（SPEC S5）：锁定后 {@link #requireWritable} 对所有角色一律
     * 40302，学生/班主任/学院都不能再改动该学期的任何申报（TASK-008 验收）。
     * <p>仅 ACTIVE 可锁定，否则 40904；已经是目标态时幂等返回。
     */
    SemesterVO lock(Long id);

    /**
     * 学期重新开启：LOCKED → ACTIVE（仅学生处管理员，spec/03-api.md §2.5.7）。
     * <p>锁定是「数据固化」而非「数据作废」：学院误确认、或确认后仍需学生补正材料时，由学生处
     * 把它退回进行中，被冻结在申报 / 审核各环节的记录重新可流转。
     * <p><b>不改动任何记录的 state</b>：已推送学生处的记录（{@code STUDENT_AFFAIRS_PENDING}
     * 及其终态）保持原态——它们本就发生在锁定之后、不受锁定约束，回退反而会丢掉推送事实。
     * <p>已归档（ARCHIVED）的学期是终态，不可重新开启（40904）。
     */
    SemesterVO reopen(Long id, String reason);

    /** 归档：LOCKED → ARCHIVED（spec/04-state-machine.md T9 之后的终态）。 */
    SemesterVO archive(Long id);

    /**
     * 统一申报入口校验：取当前学期并校验「ACTIVE + 通道 OPEN + 今天 ∈ 申报周期」。
     * <p>超期抛 40902，其余不可写情形（无学期 / 已锁定 / 通道关闭 / 未开始）抛 40302。
     *
     * @return 允许写入的学期，供调用方落 semester_id
     */
    Semester requireWritable();

    /** 指定学期的同口径校验（修改/重提既有申报时用记录自身的 semester_id）。 */
    Semester requireWritable(Long semesterId);

    /**
     * 审核写操作的闸门：学期进入 LOCKED / ARCHIVED 后，**任何角色**不得再改记录字段与状态
     * （spec/04-state-machine.md §4-3「锁定不可逆」、spec/03-api.md §2.5.7）。
     * <p>刻意区别于 {@link #requireWritable}：审核发生在申报截止之后是常态，因此这里不看通道
     * 开关、不看起止日期，只看学期是否已固化——否则「截止后照常审核」会被误判成 40902。
     * <p>学生处的终审（T11/T12）发生在锁定之后，走的是同一学期，故不适用本闸门。
     *
     * @throws com.wfit.stusys.common.exception.BizException 40302
     */
    Semester requireUnlocked(Long semesterId);

    /** 覆盖当天的学期（学生端展示申报周期用）；无则返回 null。 */
    SemesterVO current();
}
