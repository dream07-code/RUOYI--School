package com.ruoyi.credit.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.ruoyi.credit.common.error.ErrorCode;
import com.ruoyi.credit.common.exception.BizException;
import com.ruoyi.credit.domain.dto.ChannelSwitchRequest;
import com.ruoyi.credit.domain.dto.SemesterRequest;
import com.ruoyi.credit.domain.entity.Semester;
import com.ruoyi.credit.domain.enums.ChannelStatusEnum;
import com.ruoyi.credit.domain.enums.SemesterStatusEnum;
import com.ruoyi.credit.domain.vo.SemesterVO;
import com.ruoyi.credit.mapper.SemesterMapper;
import com.ruoyi.credit.service.OperationLogService;
import com.ruoyi.credit.service.SemesterService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

@Service
public class SemesterServiceImpl implements SemesterService {

    private static final String TARGET_TYPE = "SEMESTER";

    private final SemesterMapper semesterMapper;
    private final OperationLogService operationLogService;

    public SemesterServiceImpl(SemesterMapper semesterMapper, OperationLogService operationLogService) {
        this.semesterMapper = semesterMapper;
        this.operationLogService = operationLogService;
    }

    @Override
    public List<SemesterVO> list(String status) {
        SemesterStatusEnum statusFilter = status == null || status.isBlank() ? null : parseStatus(status);
        LocalDate today = LocalDate.now();
        return semesterMapper.selectList(Wrappers.<Semester>lambdaQuery()
                        .eq(statusFilter != null, Semester::getStatus, statusFilter)
                        .orderByDesc(Semester::getStartDate)
                        .orderByDesc(Semester::getId))
                .stream()
                .map(s -> toVO(s, today))
                .toList();
    }

    @Override
    @Transactional
    public SemesterVO create(SemesterRequest request) {
        String name = request.getName().trim();
        validateRange(request);
        requireNameAvailable(name, null);
        requireNoOverlap(request.getStartDate(), request.getEndDate(), null);

        Semester semester = new Semester();
        semester.setName(name);
        semester.setStartDate(request.getStartDate());
        semester.setEndDate(request.getEndDate());
        semester.setChannelStatus(ChannelStatusEnum.OPEN);
        semester.setStatus(SemesterStatusEnum.ACTIVE);
        semesterMapper.insert(semester);

        operationLogService.record("SEMESTER_CREATE", TARGET_TYPE, semester.getId(),
                "新增学期「" + name + "」申报周期 " + semester.getStartDate() + " ~ " + semester.getEndDate());
        return toVO(semester, LocalDate.now());
    }

    @Override
    @Transactional
    public SemesterVO update(Long id, SemesterRequest request) {
        Semester existing = require(id);
        requireActive(existing);
        String name = request.getName().trim();
        validateRange(request);
        requireNameAvailable(name, id);
        requireNoOverlap(request.getStartDate(), request.getEndDate(), id);

        Semester update = new Semester();
        update.setId(id);
        update.setName(name);
        update.setStartDate(request.getStartDate());
        update.setEndDate(request.getEndDate());
        semesterMapper.updateById(update);

        operationLogService.record("SEMESTER_UPDATE", TARGET_TYPE, id,
                "学期「" + name + "」申报周期 " + existing.getStartDate() + " ~ " + existing.getEndDate()
                        + " → " + request.getStartDate() + " ~ " + request.getEndDate());
        return toVO(semesterMapper.selectById(id), LocalDate.now());
    }

    @Override
    @Transactional
    public SemesterVO switchChannel(Long id, ChannelSwitchRequest request) {
        Semester existing = require(id);
        requireActive(existing);
        ChannelStatusEnum target = parseChannel(request.getChannelStatus());
        if (existing.getChannelStatus() == target) {
            throw new BizException(ErrorCode.PARAM_INVALID,
                    "学期「" + existing.getName() + "」申报通道已经是「" + channelText(target) + "」");
        }

        Semester update = new Semester();
        update.setId(id);
        update.setChannelStatus(target);
        semesterMapper.updateById(update);

        String detail = "学期「" + existing.getName() + "」申报通道 " + channelText(existing.getChannelStatus())
                + " → " + channelText(target);
        if (request.getReason() != null && !request.getReason().isBlank()) {
            detail += "；原因：" + request.getReason().trim();
        }
        operationLogService.record("SEMESTER_CHANNEL_" + target.name(), TARGET_TYPE, id, detail);
        return toVO(semesterMapper.selectById(id), LocalDate.now());
    }

    @Override
    @Transactional
    public SemesterVO lock(Long id) {
        Semester existing = require(id);
        if (existing.getStatus() == SemesterStatusEnum.LOCKED) {
            // 幂等：两个学院先后确认同一学期时，第二个不该报错
            return toVO(existing, LocalDate.now());
        }
        if (existing.getStatus() != SemesterStatusEnum.ACTIVE) {
            throw new BizException(ErrorCode.ILLEGAL_STATE,
                    "仅进行中的学期可锁定，学期「" + existing.getName() + "」当前为 " + existing.getStatus());
        }
        Semester update = new Semester();
        update.setId(id);
        update.setStatus(SemesterStatusEnum.LOCKED);
        semesterMapper.updateById(update);

        operationLogService.record("SEMESTER_LOCK", TARGET_TYPE, id,
                "学期「" + existing.getName() + "」数据已确认锁定");
        return toVO(semesterMapper.selectById(id), LocalDate.now());
    }

    @Override
    @Transactional
    public SemesterVO reopen(Long id, String reason) {
        Semester existing = require(id);
        if (existing.getStatus() == SemesterStatusEnum.ARCHIVED) {
            throw new BizException(ErrorCode.ILLEGAL_STATE,
                    "学期「" + existing.getName() + "」已归档，不可重新开启");
        }
        if (existing.getStatus() == SemesterStatusEnum.ACTIVE) {
            // 幂等：重复点击或重试不该报错，也不该重复留痕
            return toVO(existing, LocalDate.now());
        }
        // 学期锁定时允许与它重叠的新学期存在（requireNoOverlap 只比 ACTIVE），重开后会出现两个
        // 同时进行中的学期，「当前学期」的解析将产生歧义，故在此复检。
        requireNoOverlap(existing.getStartDate(), existing.getEndDate(), id);

        Semester update = new Semester();
        update.setId(id);
        update.setStatus(SemesterStatusEnum.ACTIVE);
        semesterMapper.updateById(update);

        String detail = "学期「" + existing.getName() + "」数据已由学生处重新开启，学生申报与各级审核恢复流转";
        if (reason != null && !reason.isBlank()) {
            detail += "；原因：" + reason.trim();
        }
        operationLogService.record("SEMESTER_REOPEN", TARGET_TYPE, id, detail);
        return toVO(semesterMapper.selectById(id), LocalDate.now());
    }

    @Override
    @Transactional
    public SemesterVO archive(Long id) {
        Semester existing = require(id);
        if (existing.getStatus() != SemesterStatusEnum.LOCKED) {
            throw new BizException(ErrorCode.ILLEGAL_STATE,
                    "仅已锁定（LOCKED）的学期可归档，学期「" + existing.getName() + "」当前为 " + existing.getStatus());
        }
        Semester update = new Semester();
        update.setId(id);
        update.setStatus(SemesterStatusEnum.ARCHIVED);
        semesterMapper.updateById(update);

        operationLogService.record("SEMESTER_ARCHIVE", TARGET_TYPE, id, "学期「" + existing.getName() + "」已归档");
        return toVO(semesterMapper.selectById(id), LocalDate.now());
    }

    @Override
    public Semester requireWritable() {
        return requireWritable(null);
    }

    @Override
    public Semester requireWritable(Long semesterId) {
        LocalDate today = LocalDate.now();
        Semester semester = semesterId == null ? resolveCurrent(today) : semesterMapper.selectById(semesterId);
        if (semester == null) {
            throw new BizException(ErrorCode.SEMESTER_LOCKED, "当前没有进行中的学期，请联系学生处配置申报周期");
        }
        if (semester.getStatus() != SemesterStatusEnum.ACTIVE) {
            throw new BizException(ErrorCode.SEMESTER_LOCKED,
                    "学期「" + semester.getName() + "」已锁定，数据不可变更");
        }
        if (semester.getChannelStatus() != ChannelStatusEnum.OPEN) {
            throw new BizException(ErrorCode.SEMESTER_LOCKED,
                    "学期「" + semester.getName() + "」申报通道已关闭");
        }
        if (today.isBefore(semester.getStartDate())) {
            throw new BizException(ErrorCode.SEMESTER_LOCKED,
                    "学期「" + semester.getName() + "」尚未开始申报，开放时间为 " + semester.getStartDate());
        }
        if (today.isAfter(semester.getEndDate())) {
            throw new BizException(ErrorCode.DEADLINE_PASSED,
                    "学期「" + semester.getName() + "」申报已截止（截止时间 " + semester.getEndDate() + "）");
        }
        return semester;
    }

    @Override
    public Semester requireUnlocked(Long semesterId) {
        Semester semester = semesterMapper.selectById(semesterId);
        if (semester == null) {
            throw new BizException(ErrorCode.NOT_FOUND, "申报所属学期不存在");
        }
        if (semester.getStatus() != SemesterStatusEnum.ACTIVE) {
            throw new BizException(ErrorCode.SEMESTER_LOCKED,
                    "学期「" + semester.getName() + "」已锁定，数据不可变更");
        }
        return semester;
    }

    @Override
    public SemesterVO current() {
        LocalDate today = LocalDate.now();
        Semester semester = resolveCurrent(today);
        return semester == null ? null : toVO(semester, today);
    }

    /**
     * 解析「当前学期」：优先取覆盖当天的 ACTIVE 学期；否则取最近的 ACTIVE 学期，
     * 以便 {@link #requireWritable()} 给出「未开始 / 已截止」的准确原因而非笼统的「无学期」。
     */
    private Semester resolveCurrent(LocalDate today) {
        List<Semester> actives = semesterMapper.selectList(Wrappers.<Semester>lambdaQuery()
                .eq(Semester::getStatus, SemesterStatusEnum.ACTIVE)
                .orderByAsc(Semester::getStartDate)
                .orderByAsc(Semester::getId));
        for (Semester s : actives) {
            if (!today.isBefore(s.getStartDate()) && !today.isAfter(s.getEndDate())) {
                return s;
            }
        }
        Semester upcoming = actives.stream().filter(s -> today.isBefore(s.getStartDate())).findFirst().orElse(null);
        return upcoming != null ? upcoming : actives.stream().reduce((a, b) -> b).orElse(null);
    }

    private void validateRange(SemesterRequest request) {
        if (request.getEndDate().isBefore(request.getStartDate())) {
            throw new BizException(ErrorCode.PARAM_INVALID, "申报截止时间不能早于申报开始时间");
        }
    }

    private void requireNameAvailable(String name, Long excludeId) {
        boolean duplicated = semesterMapper.exists(Wrappers.<Semester>lambdaQuery()
                .eq(Semester::getName, name)
                .ne(excludeId != null, Semester::getId, excludeId));
        if (duplicated) {
            throw new BizException(ErrorCode.DUPLICATE_DATA, "学期名称已存在：" + name);
        }
    }

    /**
     * 同一时段只允许一个 ACTIVE 学期，否则「当前学期」将出现歧义（resolveCurrent 只能任取其一）。
     * 已锁定/已归档的学期不再接受申报，允许与新学期重叠。
     */
    private void requireNoOverlap(LocalDate startDate, LocalDate endDate, Long excludeId) {
        Semester overlap = semesterMapper.selectOne(Wrappers.<Semester>lambdaQuery()
                .eq(Semester::getStatus, SemesterStatusEnum.ACTIVE)
                .ne(excludeId != null, Semester::getId, excludeId)
                .le(Semester::getStartDate, endDate)
                .ge(Semester::getEndDate, startDate)
                .last("limit 1"));
        if (overlap != null) {
            throw new BizException(ErrorCode.DUPLICATE_DATA,
                    "申报周期与进行中的学期「" + overlap.getName() + "」（" + overlap.getStartDate()
                            + " ~ " + overlap.getEndDate() + "）重叠，请先锁定或调整该学期");
        }
    }

    private void requireActive(Semester semester) {
        if (semester.getStatus() != SemesterStatusEnum.ACTIVE) {
            throw new BizException(ErrorCode.SEMESTER_LOCKED,
                    "学期「" + semester.getName() + "」已锁定或归档，不可再修改配置");
        }
    }

    private Semester require(Long id) {
        Semester semester = semesterMapper.selectById(id);
        if (semester == null) {
            throw new BizException(ErrorCode.NOT_FOUND, "学期不存在");
        }
        return semester;
    }

    private SemesterStatusEnum parseStatus(String value) {
        try {
            return SemesterStatusEnum.valueOf(value);
        } catch (IllegalArgumentException e) {
            throw new BizException(ErrorCode.PARAM_INVALID, "未知的学期状态：" + value);
        }
    }

    private ChannelStatusEnum parseChannel(String value) {
        try {
            return ChannelStatusEnum.valueOf(value);
        } catch (IllegalArgumentException e) {
            throw new BizException(ErrorCode.PARAM_INVALID, "未知的通道状态：" + value);
        }
    }

    private String channelText(ChannelStatusEnum status) {
        return status == ChannelStatusEnum.OPEN ? "开启" : "关闭";
    }

    private SemesterVO toVO(Semester s, LocalDate today) {
        boolean current = s.getStatus() == SemesterStatusEnum.ACTIVE
                && !today.isBefore(s.getStartDate())
                && !today.isAfter(s.getEndDate());
        boolean writable = current && s.getChannelStatus() == ChannelStatusEnum.OPEN;
        var awardYear = s.previousAcademicYear();
        return new SemesterVO(s.getId(), s.getName(), s.getStartDate(), s.getEndDate(),
                awardYear.startDate(), awardYear.endDate(),
                s.getChannelStatus().name(), s.getStatus().name(), current, writable);
    }
}
