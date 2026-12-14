package com.ruoyi.credit.controller;

import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.page.TableDataInfo;
import com.ruoyi.credit.common.util.PageTables;
import com.ruoyi.credit.common.result.PageResult;
import com.ruoyi.credit.domain.vo.OperationLogVO;
import com.ruoyi.credit.service.OperationLogService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController("creditAdminLogController")
@RequestMapping("/credit/logs")
public class AdminLogController extends BaseController {

    private final OperationLogService operationLogService;

    public AdminLogController(OperationLogService operationLogService) {
        this.operationLogService = operationLogService;
    }

    @GetMapping
    @PreAuthorize("@ss.hasPermi('credit:log:list')")
    public TableDataInfo page(@RequestParam(defaultValue = "1") long page,
                              @RequestParam(defaultValue = "20") long size,
                              @RequestParam(required = false) String action,
                              @RequestParam(required = false) String operatorAccount) {
        PageResult<OperationLogVO> result = operationLogService.page(page, size, action, operatorAccount);
        return PageTables.of(result.getList(), result.getTotal(), result.getPage(), result.getSize());
    }
}
