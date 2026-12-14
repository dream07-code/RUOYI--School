package com.ruoyi.credit.domain.dto;

/** 竞赛目录列表筛选（spec/03-api.md 2.2）。 */
public class CompetitionQuery {

    private long page = 1;
    private long size = 20;
    private String type;
    private String level;
    private String keyword;
    /** ACTIVE / DISABLED；不传表示全部 */
    private String status;

    public long getPage() {
        return page;
    }

    public void setPage(long page) {
        this.page = page;
    }

    public long getSize() {
        return size;
    }

    public void setSize(long size) {
        this.size = size;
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

    public String getKeyword() {
        return keyword;
    }

    public void setKeyword(String keyword) {
        this.keyword = keyword;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }
}
