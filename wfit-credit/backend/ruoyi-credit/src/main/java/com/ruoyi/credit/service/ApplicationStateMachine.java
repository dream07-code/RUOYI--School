package com.ruoyi.credit.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.ruoyi.credit.common.error.ErrorCode;
import com.ruoyi.credit.common.exception.BizException;
import com.ruoyi.credit.domain.entity.Application;
import com.ruoyi.credit.domain.enums.ApplicationStateEnum;
import com.ruoyi.credit.mapper.ApplicationMapper;
import org.springframework.stereotype.Component;

import java.util.EnumMap;
import java.util.Map;
import java.util.Set;

/**
 * 申报状态机唯一入口（SPEC 01-architecture 决策 5、spec/04-state-machine.md）。
 *
 * <p>禁止业务代码直接 {@code UPDATE application SET state = ...}：所有状态变更都要经过
 * {@link #transit}，由它按 spec/04-state-machine.md §2 的转换表校验合法性 —— 非法转换统一
 * 报 {@code 40904}。这既拦住了漏改状态机的分支，也让「哪些状态能互相流转」只有一处定义。
 *
 * <p><b>例外——T1 提交</b>：新建申报时 {@code SUBMITTED} 是 INSERT 的初值而非一次流转，
 * 故由 {@code ApplicationServiceImpl#create} 直接随插入落库；此后每一次状态变更都必须走本类。
 *
 * <p>侧效动作（写 audit_record、落 AI 结果等）不在本类内，由调用方在转换前后自行完成；
 * 本类只保证状态本身的合法性。
 */
@Component
public class ApplicationStateMachine {

    /** spec/04-state-machine.md §2 转换表，键为当前态、值为允许到达的下一态 */
    private static final Map<ApplicationStateEnum, Set<ApplicationStateEnum>> TRANSITIONS =
            buildTransitions();

    private final ApplicationMapper applicationMapper;

    public ApplicationStateMachine(ApplicationMapper applicationMapper) {
        this.applicationMapper = applicationMapper;
    }

    private static Map<ApplicationStateEnum, Set<ApplicationStateEnum>> buildTransitions() {
        Map<ApplicationStateEnum, Set<ApplicationStateEnum>> map = new EnumMap<>(ApplicationStateEnum.class);
        // T2 AI 审核完成
        map.put(ApplicationStateEnum.SUBMITTED, Set.of(ApplicationStateEnum.AI_DONE));
        // T3 队列路由；人工处理前修改申报可退回 AI 审核
        map.put(ApplicationStateEnum.AI_DONE, Set.of(ApplicationStateEnum.TEACHER_PENDING, ApplicationStateEnum.SUBMITTED));
        // T4 / T5 班主任通过 / 驳回；学生编辑后重新审核
        map.put(ApplicationStateEnum.TEACHER_PENDING,
                Set.of(ApplicationStateEnum.TEACHER_PASSED, ApplicationStateEnum.REJECTED, ApplicationStateEnum.SUBMITTED));
        // T6 提交至学院
        map.put(ApplicationStateEnum.TEACHER_PASSED, Set.of(ApplicationStateEnum.COLLEGE_PENDING));
        // T7 / T8 学院通过 / 驳回
        map.put(ApplicationStateEnum.COLLEGE_PENDING,
                Set.of(ApplicationStateEnum.COLLEGE_PASSED, ApplicationStateEnum.REJECTED));
        // T9 学期数据确认锁定
        map.put(ApplicationStateEnum.COLLEGE_PASSED, Set.of(ApplicationStateEnum.SEMESTER_LOCKED));
        // T10 推送学生处
        map.put(ApplicationStateEnum.SEMESTER_LOCKED, Set.of(ApplicationStateEnum.STUDENT_AFFAIRS_PENDING));
        // T11 / T12 终审通过 / 驳回
        map.put(ApplicationStateEnum.STUDENT_AFFAIRS_PENDING,
                Set.of(ApplicationStateEnum.FINAL_APPROVED, ApplicationStateEnum.FINAL_REJECTED));
        // T13 驳回后由学生重提
        map.put(ApplicationStateEnum.REJECTED, Set.of(ApplicationStateEnum.SUBMITTED));
        // 终态不再流转
        map.put(ApplicationStateEnum.FINAL_APPROVED, Set.of());
        map.put(ApplicationStateEnum.FINAL_REJECTED, Set.of());
        return map;
    }

    /**
     * 校验一条转换是否合法；非法即抛 {@code 40904}（SPEC 03-api §4）。
     *
     * <p>供「校验与落库无法拆开」的场景使用：如重提在同一个稀疏 UPDATE 里既改内容又改状态，
     * 此时在本类完成合法性判定、由调用方连同其他字段一次写库。
     */
    public void assertAllowed(ApplicationStateEnum from, ApplicationStateEnum to) {
        Set<ApplicationStateEnum> allowed = TRANSITIONS.get(from);
        if (allowed == null || !allowed.contains(to)) {
            throw new BizException(ErrorCode.ILLEGAL_STATE,
                    "不允许的状态流转：" + label(from) + " → " + label(to));
        }
    }

    /**
     * 校验并落库：只更新 {@code application.state}，同时把内存实体的状态推进到目标态，
     * 便于调用方在同一次执行里继续使用。
     *
     * <p><b>并发下只允许一个写者成功</b>：落库是**比较并交换** —— {@code WHERE} 带 `id = ? AND state = 原态`，
     * 影响 0 行说明这条记录已被别的并发操作推进过，抛 {@code 40904} 让调用方重读
     * （spec/04-state-machine.md §5「同一记录并发审核」选用乐观锁：state 作为条件更新）。
     * 没有这道条件时，8 个并发审核会全部读到 {@code TEACHER_PENDING}、全部通过前置校验、
     * 各自写一条 {@code audit_record} —— 审核留痕被重复写入，SPEC 5.2/5.3 的「每级一条」不再成立。
     *
     * <p><b>刻意不用 {@code updateById(稀疏实体)}</b>：{@code certificateNo} 是
     * {@link com.baomidou.mybatisplus.annotation.FieldStrategy#ALWAYS}（学生可清空该字段），
     * 稀疏实体会把它的 null 一并写进 SET 子句，于是一次状态流转就把证书编号抹掉了。
     * 逐列 {@code set} 只碰状态这一列，对任何字段策略都免疫。
     */
    public void transit(Application application, ApplicationStateEnum to) {
        if (!compareAndSet(application, to)) {
            throw new BizException(ErrorCode.ILLEGAL_STATE,
                    "记录状态已被其他操作变更（期望「" + label(application.getState())
                            + "」），请刷新后重试");
        }
    }

    /**
     * {@link #transit} 的 CAS 版本：**输给并发不是错误而是已知结果**，由调用方决定怎么处理。
     *
     * <p>人工审核路径要的是 {@link #transit}（必须让人知道自己的操作没生效）；而 AI 流水线
     * 对同一条记录可能被重复触发（提交时自动跑 + 管理员手动补跑），此时「别人已经推进过」
     * 意味着状态本来就到位了，安静退出即可，不该把一次无害的竞态记成错误日志。
     *
     * @return 真的完成了这次流转返回 true；记录已被并发推进、本次未生效返回 false
     */
    public boolean compareAndSet(Application application, ApplicationStateEnum to) {
        ApplicationStateEnum from = application.getState();
        assertAllowed(from, to);
        int rows = applicationMapper.update(null, Wrappers.<Application>lambdaUpdate()
                .eq(Application::getId, application.getId())
                .eq(Application::getState, from)
                .set(Application::getState, to));
        if (rows == 0) {
            return false;
        }
        application.setState(to);
        return true;
    }

    private String label(ApplicationStateEnum state) {
        return state == null ? "—" : state.name() + "（" + state.label() + "）";
    }
}
