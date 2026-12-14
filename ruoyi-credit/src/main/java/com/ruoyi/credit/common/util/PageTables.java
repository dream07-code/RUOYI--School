package com.ruoyi.credit.common.util;

import com.ruoyi.common.core.page.TableDataInfo;
import java.util.List;

/**
 * 把模块的 {@link com.ruoyi.credit.common.result.PageResult} 转成若依标准的 {@code TableDataInfo}。
 *
 * <p>上游工程给若依 {@code TableDataInfo} 加了静态工厂 {@code of(...)}；本仓库不改若依源码，
 * 因此把该能力收在模块内，控制器改为调用 {@code PageTables.of(...)}。
 */
public final class PageTables {

    private PageTables() {
    }

    public static TableDataInfo of(List<?> rows, long total, long page, long size) {
        TableDataInfo table = new TableDataInfo();
        table.setCode(200);
        table.setMsg("查询成功");
        table.setRows(rows);
        table.setTotal(total);
        return table;
    }
}
