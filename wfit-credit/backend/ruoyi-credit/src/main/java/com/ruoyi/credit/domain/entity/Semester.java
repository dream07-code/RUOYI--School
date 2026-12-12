package com.ruoyi.credit.domain.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.ruoyi.credit.domain.enums.ChannelStatusEnum;
import com.ruoyi.credit.domain.enums.SemesterStatusEnum;

import java.time.LocalDate;
import java.time.LocalDateTime;

@TableName("semester")
public class Semester {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String name;

    private LocalDate startDate;

    private LocalDate endDate;

    private ChannelStatusEnum channelStatus;

    private SemesterStatusEnum status;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public LocalDate getStartDate() {
        return startDate;
    }

    public void setStartDate(LocalDate startDate) {
        this.startDate = startDate;
    }

    public LocalDate getEndDate() {
        return endDate;
    }

    public void setEndDate(LocalDate endDate) {
        this.endDate = endDate;
    }

    public AcademicYear previousAcademicYear() {
        return AcademicYear.previous(startDate);
    }

    public ChannelStatusEnum getChannelStatus() {
        return channelStatus;
    }

    public void setChannelStatus(ChannelStatusEnum channelStatus) {
        this.channelStatus = channelStatus;
    }

    public SemesterStatusEnum getStatus() {
        return status;
    }

    public void setStatus(SemesterStatusEnum status) {
        this.status = status;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(LocalDateTime updatedAt) {
        this.updatedAt = updatedAt;
    }
}
