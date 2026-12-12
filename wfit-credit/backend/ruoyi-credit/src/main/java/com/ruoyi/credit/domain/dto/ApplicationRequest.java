package com.ruoyi.credit.domain.dto;

import com.ruoyi.credit.domain.enums.ApplicationCategory;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;
import java.util.List;

/**
 * 新建 / 修改申报请求（spec/03-api.md §3.2）。
 */
public class ApplicationRequest {

    /**
     * 目标学期；省略时取「覆盖当天且状态为 ACTIVE 的学期」（spec/03-api.md §3.6 ①）。
     * 无论是否传入，最终都由 {@code SemesterService.requireWritable()} 判定可写性。
     */
    private Long semesterId;

    @NotNull(message = "项目类型不能为空")
    private ApplicationCategory projectCategory = ApplicationCategory.COMPETITION;

    @NotBlank(message = "项目或竞赛名称不能为空")
    @Size(max = 200, message = "项目或竞赛名称长度不能超过 200")
    private String competitionName;

    @Pattern(regexp = "[1-9][0-9]{3}", message = "赛季年度须填写四位年份")
    private String competitionEdition;

    @NotBlank(message = "项目级别不能为空")
    @Size(max = 30, message = "项目级别长度不能超过 30")
    private String competitionLevel;

    @NotBlank(message = "项目结果不能为空")
    @Size(max = 30, message = "项目结果长度不能超过 30")
    private String awardLevel;

    @NotBlank(message = "本人角色不能为空")
    @Size(max = 20, message = "本人角色长度不能超过 20")
    private String position;

    @NotNull(message = "获奖时间不能为空")
    private LocalDate awardTime;

    @Size(max = 100, message = "证书编号长度不能超过 100")
    private String certificateNo;

    @NotEmpty(message = "请至少上传一份证明材料")
    private List<String> attachmentUrls;

    public Long getSemesterId() {
        return semesterId;
    }

    public void setSemesterId(Long semesterId) {
        this.semesterId = semesterId;
    }

    public ApplicationCategory getProjectCategory() {
        return projectCategory;
    }

    public void setProjectCategory(ApplicationCategory projectCategory) {
        this.projectCategory = projectCategory;
    }

    public String getCompetitionEdition() {
        return competitionEdition;
    }

    public void setCompetitionEdition(String competitionEdition) {
        this.competitionEdition = competitionEdition == null ? null : competitionEdition.strip();
    }

    public String getCompetitionName() {
        return competitionName;
    }

    public void setCompetitionName(String competitionName) {
        this.competitionName = competitionName;
    }

    public String getCompetitionLevel() {
        return competitionLevel;
    }

    public void setCompetitionLevel(String competitionLevel) {
        this.competitionLevel = competitionLevel;
    }

    public String getAwardLevel() {
        return awardLevel;
    }

    public void setAwardLevel(String awardLevel) {
        this.awardLevel = awardLevel;
    }

    public String getPosition() {
        return position;
    }

    public void setPosition(String position) {
        this.position = position;
    }

    public LocalDate getAwardTime() {
        return awardTime;
    }

    public void setAwardTime(LocalDate awardTime) {
        this.awardTime = awardTime;
    }

    public String getCertificateNo() {
        return certificateNo;
    }

    public void setCertificateNo(String certificateNo) {
        this.certificateNo = certificateNo;
    }

    public List<String> getAttachmentUrls() {
        return attachmentUrls;
    }

    public void setAttachmentUrls(List<String> attachmentUrls) {
        this.attachmentUrls = attachmentUrls;
    }
}
