package com.ruoyi.common.core.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.common.core.page.TableDataInfo;
import com.ruoyi.common.utils.SecurityUtils;

import java.util.List;

/**
 * 若依 Web 层通用数据处理基类
 */
public class BaseController {

    protected TableDataInfo getDataTable(List<?> list) {
        return new TableDataInfo(list, list == null ? 0L : list.size());
    }

    protected TableDataInfo getDataTable(IPage<?> page) {
        return TableDataInfo.of(page);
    }

    protected AjaxResult success() {
        return AjaxResult.success();
    }

    protected AjaxResult success(Object data) {
        return AjaxResult.success(data);
    }

    protected AjaxResult error(String message) {
        return AjaxResult.error(message);
    }

    protected AjaxResult toAjax(int rows) {
        return rows > 0 ? AjaxResult.success() : AjaxResult.error();
    }

    protected AjaxResult toAjax(boolean result) {
        return result ? AjaxResult.success() : AjaxResult.error();
    }

    protected Long getUserId() {
        return SecurityUtils.getUserId();
    }

    protected String getUsername() {
        return SecurityUtils.getUsername();
    }
}
