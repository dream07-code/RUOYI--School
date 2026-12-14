package com.ruoyi.credit.controller;

import com.ruoyi.common.annotation.Log;
import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.common.enums.BusinessType;
import com.ruoyi.credit.domain.dto.ClassRequest;
import com.ruoyi.credit.service.ClassService;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController("creditClassController")
@RequestMapping("/credit/classes")
public class ClassController extends BaseController {

    private final ClassService classService;

    public ClassController(ClassService classService) {
        this.classService = classService;
    }

    @GetMapping
    @PreAuthorize("@ss.hasPermi('credit:class:list')")
    public AjaxResult list(@RequestParam(required = false) Long collegeId,
                           @RequestParam(required = false) String grade) {
        return success(classService.list(collegeId, grade));
    }

    @PostMapping
    @PreAuthorize("@ss.hasPermi('credit:class:add')")
    @Log(title = "班级管理", businessType = BusinessType.INSERT)
    public AjaxResult create(@Valid @RequestBody ClassRequest request) {
        return success(classService.create(request));
    }

    @PutMapping("/{id}")
    @PreAuthorize("@ss.hasPermi('credit:class:edit')")
    @Log(title = "班级管理", businessType = BusinessType.UPDATE)
    public AjaxResult update(@PathVariable Long id, @Valid @RequestBody ClassRequest request) {
        return success(classService.update(id, request));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("@ss.hasPermi('credit:class:remove')")
    @Log(title = "班级管理", businessType = BusinessType.DELETE)
    public AjaxResult delete(@PathVariable Long id) {
        classService.delete(id);
        return success();
    }
}
