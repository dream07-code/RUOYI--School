package com.ruoyi.credit.controller;

import com.ruoyi.common.annotation.Log;
import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.common.core.page.TableDataInfo;
import com.ruoyi.credit.common.util.PageTables;
import com.ruoyi.common.enums.BusinessType;
import com.ruoyi.credit.common.result.PageResult;
import com.ruoyi.credit.domain.dto.TeacherRequest;
import com.ruoyi.credit.domain.vo.TeacherVO;
import com.ruoyi.credit.service.TeacherService;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController("creditTeacherController")
@RequestMapping("/credit/teachers")
public class TeacherController extends BaseController {

    private final TeacherService teacherService;

    public TeacherController(TeacherService teacherService) {
        this.teacherService = teacherService;
    }

    @GetMapping
    @PreAuthorize("@ss.hasPermi('credit:teacher:list')")
    public TableDataInfo page(@RequestParam(defaultValue = "1") long page,
                              @RequestParam(defaultValue = "20") long size,
                              @RequestParam(required = false) String keyword) {
        PageResult<TeacherVO> result = teacherService.page(page, size, keyword);
        return PageTables.of(result.getList(), result.getTotal(), result.getPage(), result.getSize());
    }

    @PostMapping
    @PreAuthorize("@ss.hasPermi('credit:teacher:add')")
    @Log(title = "教师管理", businessType = BusinessType.INSERT)
    public AjaxResult create(@Valid @RequestBody TeacherRequest request) {
        return success(teacherService.create(request));
    }

    @PostMapping("/import")
    @PreAuthorize("@ss.hasPermi('credit:teacher:import')")
    @Log(title = "教师导入", businessType = BusinessType.IMPORT)
    public AjaxResult importExcel(@RequestParam("file") MultipartFile file) {
        return success(teacherService.importExcel(file));
    }
}
