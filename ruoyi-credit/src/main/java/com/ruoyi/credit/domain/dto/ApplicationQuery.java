package com.ruoyi.credit.domain.dto;

/** 我的申报列表筛选（spec/03-api.md 2.3）。 */
public class ApplicationQuery {

    private long page = 1;
    private long size = 20;

    /** 按状态过滤；不传表示全部 */
    private String state;

    private Long semesterId;

    /** 竞赛名称模糊匹配 */
    private String keyword;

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

    public String getState() {
        return state;
    }

    public void setState(String state) {
        this.state = state;
    }

    public Long getSemesterId() {
        return semesterId;
    }

    public void setSemesterId(Long semesterId) {
        this.semesterId = semesterId;
    }

    public String getKeyword() {
        return keyword;
    }

    public void setKeyword(String keyword) {
        this.keyword = keyword;
    }
}
