package com.ruoyi.credit.controller;

import com.ruoyi.common.annotation.Log;
import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.common.core.page.TableDataInfo;
import com.ruoyi.credit.common.util.PageTables;
import com.ruoyi.common.enums.BusinessType;
import com.ruoyi.credit.common.result.PageResult;
import com.ruoyi.credit.domain.dto.StudentQuery;
import com.ruoyi.credit.domain.vo.StudentVO;
import com.ruoyi.credit.service.StudentService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController("creditStudentController")
@RequestMapping("/credit/students")
public class StudentController extends BaseController {

    private final StudentService studentService;

    public StudentController(StudentService studentService) {
        this.studentService = studentService;
    }

    @GetMapping
    @PreAuthorize("@ss.hasPermi('credit:student:list')")
    public TableDataInfo page(StudentQuery query) {
        PageResult<StudentVO> result = studentService.page(query);
        return PageTables.of(result.getList(), result.getTotal(), result.getPage(), result.getSize());
    }

    @GetMapping("/class-options")
    @PreAuthorize("@ss.hasPermi('credit:student:list')")
    public AjaxResult classOptions() {
        return success(studentService.classOptions());
    }

    @GetMapping("/{studentId}/credits")
    @PreAuthorize("@ss.hasPermi('credit:student:list')")
    public AjaxResult credits(@PathVariable Long studentId,
                              @RequestParam(required = false) Long semesterId) {
        return success(studentService.credits(studentId, semesterId));
    }

    @PostMapping("/import")
    @PreAuthorize("@ss.hasPermi('credit:student:import')")
    @Log(title = "学生导入", businessType = BusinessType.IMPORT)
    public AjaxResult importExcel(@RequestParam("file") MultipartFile file) {
        return success(studentService.importExcel(file));
    }
}
