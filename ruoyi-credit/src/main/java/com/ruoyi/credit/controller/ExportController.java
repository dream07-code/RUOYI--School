package com.ruoyi.credit.controller;

import com.ruoyi.common.annotation.Log;
import com.ruoyi.common.enums.BusinessType;
import com.ruoyi.credit.service.ExportService;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

@RestController("creditExportController")
@RequestMapping("/credit/exports")
public class ExportController {

    private static final String XLSX_MIME =
            "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet";

    private final ExportService exportService;

    public ExportController(ExportService exportService) {
        this.exportService = exportService;
    }

    @GetMapping("/college")
    @PreAuthorize("@creditGuard.hasExactRole('COLLEGE_ADMIN') and @ss.hasPermi('credit:export:college')")
    @Log(title = "学院导出", businessType = BusinessType.EXPORT, isSaveResponseData = false)
    public ResponseEntity<byte[]> college(@RequestParam(required = false) Long semesterId) {
        return file(exportService.collegeExport(semesterId));
    }

    @GetMapping("/affairs")
    @PreAuthorize("@creditGuard.hasExactRole('STUDENT_AFFAIRS_ADMIN') and @ss.hasPermi('credit:export:affairs')")
    @Log(title = "全校导出", businessType = BusinessType.EXPORT, isSaveResponseData = false)
    public ResponseEntity<byte[]> affairs(@RequestParam(required = false) Long semesterId) {
        return file(exportService.affairsExport(semesterId));
    }

    @GetMapping("/affairs/summary")
    @PreAuthorize("@creditGuard.hasExactRole('STUDENT_AFFAIRS_ADMIN') and @ss.hasPermi('credit:export:affairs')")
    @Log(title = "全校汇总导出", businessType = BusinessType.EXPORT, isSaveResponseData = false)
    public ResponseEntity<byte[]> affairsSummary(@RequestParam(required = false) Long semesterId) {
        return file(exportService.affairsSummary(semesterId));
    }

    @GetMapping("/affairs/academic-summary")
    @PreAuthorize("@creditGuard.hasExactRole('STUDENT_AFFAIRS_ADMIN') and @ss.hasPermi('credit:export:affairs')")
    @Log(title = "学年汇总导出", businessType = BusinessType.EXPORT, isSaveResponseData = false)
    public ResponseEntity<byte[]> affairsAcademicSummary(@RequestParam(required = false) Long semesterId) {
        return file(exportService.affairsAcademicSummary(semesterId));
    }

    private ResponseEntity<byte[]> file(ExportService.ExportedFile exported) {
        String encoded = URLEncoder.encode(exported.fileName(), StandardCharsets.UTF_8)
                .replace("+", "%20");
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=\"export.xlsx\"; filename*=UTF-8''" + encoded)
                .header(HttpHeaders.CACHE_CONTROL, "no-store")
                .contentType(MediaType.parseMediaType(XLSX_MIME))
                .body(exported.content());
    }
}
