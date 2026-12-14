package com.ruoyi.credit.controller;

import com.ruoyi.common.annotation.Log;
import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.common.core.page.TableDataInfo;
import com.ruoyi.credit.common.util.PageTables;
import com.ruoyi.common.enums.BusinessType;
import com.ruoyi.credit.common.result.PageResult;
import com.ruoyi.credit.domain.dto.CompetitionQuery;
import com.ruoyi.credit.domain.dto.CompetitionRequest;
import com.ruoyi.credit.domain.vo.CompetitionVO;
import com.ruoyi.credit.service.CompetitionService;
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
import org.springframework.web.multipart.MultipartFile;

@RestController("creditCompetitionController")
@RequestMapping("/credit/competitions")
public class CompetitionController extends BaseController {

    private final CompetitionService competitionService;

    public CompetitionController(CompetitionService competitionService) {
        this.competitionService = competitionService;
    }

    @GetMapping
    @PreAuthorize("@ss.hasPermi('credit:competition:list')")
    public TableDataInfo page(CompetitionQuery query) {
        PageResult<CompetitionVO> result = competitionService.page(query);
        return PageTables.of(result.getList(), result.getTotal(), result.getPage(), result.getSize());
    }

    @PostMapping
    @PreAuthorize("@ss.hasPermi('credit:competition:add')")
    @Log(title = "竞赛目录", businessType = BusinessType.INSERT)
    public AjaxResult create(@Valid @RequestBody CompetitionRequest request) {
        return success(competitionService.create(request));
    }

    @PutMapping("/{id}")
    @PreAuthorize("@ss.hasPermi('credit:competition:edit')")
    @Log(title = "竞赛目录", businessType = BusinessType.UPDATE)
    public AjaxResult update(@PathVariable Long id, @Valid @RequestBody CompetitionRequest request) {
        return success(competitionService.update(id, request));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("@ss.hasPermi('credit:competition:remove')")
    @Log(title = "停用竞赛", businessType = BusinessType.DELETE)
    public AjaxResult disable(@PathVariable Long id, @RequestParam(required = false) String reason) {
        competitionService.disable(id, reason);
        return success();
    }

    @PostMapping("/import")
    @PreAuthorize("@ss.hasPermi('credit:competition:import')")
    @Log(title = "导入竞赛目录", businessType = BusinessType.IMPORT)
    public AjaxResult importExcel(@RequestParam("file") MultipartFile file) {
        return success(competitionService.importExcel(file));
    }
}
