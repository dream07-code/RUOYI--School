package com.ruoyi.web.controller.system;

import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.page.TableDataInfo;
import com.ruoyi.system.service.ISysOperLogService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 若依标准操作日志控制器
 */
@RestController
@RequestMapping("/system/operlog")
public class SysOperlogController extends BaseController {

    private final ISysOperLogService operLogService;

    public SysOperlogController(ISysOperLogService operLogService) {
        this.operLogService = operLogService;
    }

    @GetMapping("/list")
    @PreAuthorize("@ss.hasPermi('system:operlog:list')")
    public TableDataInfo list(@RequestParam(defaultValue = "1") int page,
                              @RequestParam(defaultValue = "20") int size,
                              @RequestParam(required = false) String title,
                              @RequestParam(required = false) String operName,
                              @RequestParam(required = false) Integer status) {
        return getDataTable(operLogService.selectOperLogPage(page, size, title, operName, status));
    }
}
