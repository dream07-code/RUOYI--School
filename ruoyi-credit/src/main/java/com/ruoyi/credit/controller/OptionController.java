package com.ruoyi.credit.controller;

import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.credit.domain.vo.OptionVO;
import com.ruoyi.credit.service.ApplicationScoringService;
import com.ruoyi.credit.service.OptionService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.ArrayList;
import java.util.List;

/** 申报表单下拉项：登录即可访问。 */
@RestController("creditOptionController")
@RequestMapping("/credit/options")
public class OptionController extends BaseController {

    private final OptionService optionService;
    private final ApplicationScoringService scoringService;

    public OptionController(OptionService optionService, ApplicationScoringService scoringService) {
        this.optionService = optionService;
        this.scoringService = scoringService;
    }

    @GetMapping("/application-scoring")
    public AjaxResult applicationScoring() {
        return success(scoringService.options());
    }

    @GetMapping("/competitions")
    public AjaxResult competitions(@RequestParam(required = false) String type,
                                   @RequestParam(required = false) String keyword) {
        return success(optionService.competitions(type, keyword));
    }

    @GetMapping("/competition-type")
    public AjaxResult competitionType(@RequestParam String name) {
        return success(optionService.competitionType(name));
    }

    @GetMapping("/project-types")
    public AjaxResult projectTypes(@RequestParam(defaultValue = "false") boolean includeTraining) {
        List<OptionVO> types = optionService.projectTypes();
        if (includeTraining) {
            types = new ArrayList<>(types);
            types.add(OptionVO.of(ApplicationScoringService.TRAINING_LABEL));
        }
        return success(types);
    }

    @GetMapping("/positions")
    public AjaxResult positions() {
        return success(optionService.positions());
    }

    @GetMapping("/semester")
    public AjaxResult currentSemester() {
        return success(optionService.currentSemester());
    }

    @GetMapping("/semesters")
    public AjaxResult semesters(@RequestParam(required = false) String status) {
        return success(optionService.semesters(status));
    }
}
