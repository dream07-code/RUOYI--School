package com.ruoyi.kechuang.controller;

import com.ruoyi.kechuang.common.api.ApiResponse;
import com.ruoyi.kechuang.dto.AnnouncementCreateRequest;
import com.ruoyi.kechuang.security.CurrentUser;
import com.ruoyi.kechuang.security.IdempotentResponse;
import com.ruoyi.kechuang.security.SessionPrincipal;
import com.ruoyi.kechuang.service.AnnouncementService;
import com.ruoyi.kechuang.vo.AnnouncementListVO;
import com.ruoyi.kechuang.vo.AnnouncementVO;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** 站内公告：两级可见性列表、发布与撤回。 */
@RestController
@RequestMapping("/kechuang/announcements")
public class AnnouncementController {
    private final AnnouncementService announcements;

    public AnnouncementController(AnnouncementService announcements) {
        this.announcements = announcements;
    }

    @GetMapping
    public ApiResponse<AnnouncementListVO> list(@CurrentUser SessionPrincipal actor) {
        return ApiResponse.success(announcements.list(actor));
    }

    @PostMapping
    public ResponseEntity<ApiResponse<AnnouncementVO>> create(
            @Valid @RequestBody AnnouncementCreateRequest request,
            @RequestHeader("Idempotency-Key") String key,
            @CurrentUser SessionPrincipal actor) {
        IdempotentResponse<AnnouncementVO> result = announcements.create(request, actor, key);
        return ResponseEntity.status(result.status()).body(result.body());
    }

    @PostMapping("/{announcementId}/withdraw")
    public ResponseEntity<ApiResponse<AnnouncementVO>> withdraw(
            @PathVariable long announcementId,
            @RequestHeader("Idempotency-Key") String key,
            @CurrentUser SessionPrincipal actor) {
        IdempotentResponse<AnnouncementVO> result = announcements.withdraw(announcementId, actor, key);
        return ResponseEntity.status(result.status()).body(result.body());
    }
}
