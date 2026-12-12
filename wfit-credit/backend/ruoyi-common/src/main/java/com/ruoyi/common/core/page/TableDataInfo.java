package com.ruoyi.common.core.page;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.ruoyi.common.constant.HttpStatus;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * 若依标准表格分页数据对象
 */
public class TableDataInfo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    private long total;
    private List<?> rows;
    private int code;
    private String msg;
    private long page;
    private long size;

    public TableDataInfo() {
    }

    public TableDataInfo(List<?> list, long total) {
        this.rows = list;
        this.total = total;
        this.code = HttpStatus.SUCCESS;
        this.msg = "查询成功";
    }

    public static TableDataInfo of(IPage<?> page) {
        return of(page.getRecords(), page.getTotal(), page.getCurrent(), page.getSize());
    }

    public static TableDataInfo of(List<?> rows, long total, long page, long size) {
        TableDataInfo info = new TableDataInfo(rows, total);
        info.setPage(page);
        info.setSize(size);
        return info;
    }

    public long getTotal() {
        return total;
    }

    public void setTotal(long total) {
        this.total = total;
    }

    public List<?> getRows() {
        return rows;
    }

    public void setRows(List<?> rows) {
        this.rows = rows;
    }

    public int getCode() {
        return code;
    }

    public void setCode(int code) {
        this.code = code;
    }

    public String getMsg() {
        return msg;
    }

    public void setMsg(String msg) {
        this.msg = msg;
    }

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
}
