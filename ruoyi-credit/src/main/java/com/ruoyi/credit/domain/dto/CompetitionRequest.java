package com.ruoyi.credit.domain.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public class CompetitionRequest {

    @NotBlank(message = "竞赛名称不能为空")
    @Size(max = 500, message = "竞赛名称长度不能超过 500")
    private String name;

    /** 竞赛类型，取值 See {@code CompetitionTypeEnum}（创新创业竞赛 / 专业学科竞赛） */
    @NotBlank(message = "竞赛类型不能为空")
    private String type;

    /** 竞赛级别 A1~B2（附件4 原样） */
    @NotBlank(message = "竞赛级别不能为空")
    private String level;

    @Size(max = 200, message = "主办单位长度不能超过 200")
    private String org;

    /** 是否全国竞赛排行榜/绩效考核赛事（附件4 带 * 标注） */
    private Boolean isKey;

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getType() {
        return type;
    }

    public void setType(String type) {
        this.type = type;
    }

    public String getLevel() {
        return level;
    }

    public void setLevel(String level) {
        this.level = level;
    }

    public String getOrg() {
        return org;
    }

    public void setOrg(String org) {
        this.org = org;
    }

    public Boolean getIsKey() {
        return isKey;
    }

    public void setIsKey(Boolean isKey) {
        this.isKey = isKey;
    }
}
