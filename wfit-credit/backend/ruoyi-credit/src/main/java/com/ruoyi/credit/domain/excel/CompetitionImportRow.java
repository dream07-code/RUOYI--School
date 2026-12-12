package com.ruoyi.credit.domain.excel;

import com.alibaba.excel.annotation.ExcelProperty;

/**
 * 竞赛名单导入行（附件4 原样四列；「竞赛类型」为可选附加列）。
 * <p>附件4 第 1 行为标题、第 2 行为表头，读取时须 {@code headRowNumber(2)}。
 * 未提供「竞赛类型」列时沿用库中同名记录的类型，新记录按专业学科竞赛归档，均可在维护界面修改。
 */
public class CompetitionImportRow {

    @ExcelProperty("序号")
    private String seq;

    @ExcelProperty("竞赛名称")
    private String name;

    @ExcelProperty("主办单位")
    private String org;

    @ExcelProperty("级别")
    private String level;

    @ExcelProperty("竞赛类型")
    private String type;

    public String getSeq() {
        return seq;
    }

    public void setSeq(String seq) {
        this.seq = seq;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getOrg() {
        return org;
    }

    public void setOrg(String org) {
        this.org = org;
    }

    public String getLevel() {
        return level;
    }

    public void setLevel(String level) {
        this.level = level;
    }

    public String getType() {
        return type;
    }

    public void setType(String type) {
        this.type = type;
    }
}
