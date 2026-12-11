package com.ruoyi.kechuang.controller;

import com.ruoyi.kechuang.common.api.ApiResponse;
import com.ruoyi.kechuang.dao.MemberMapper;
import com.ruoyi.kechuang.entity.AppUser;
import com.ruoyi.kechuang.entity.Member;
import com.ruoyi.kechuang.security.CurrentUser;
import com.ruoyi.kechuang.security.KechuangIdentityResolver;
import com.ruoyi.kechuang.security.SessionPrincipal;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** 当前登录用户在科创中枢中的业务身份信息（基于若依登录态自动桥接）。 */
@RestController
@RequestMapping("/kechuang")
@Tag(name = "科创身份")
public class KechuangMeController {

    private final KechuangIdentityResolver identityResolver;
    private final MemberMapper memberMapper;

    public KechuangMeController(
            KechuangIdentityResolver identityResolver, MemberMapper memberMapper) {
        this.identityResolver = identityResolver;
        this.memberMapper = memberMapper;
    }

    @GetMapping("/me")
    @Operation(summary = "获取当前用户的科创业务身份")
    public ApiResponse<KechuangProfile> me(@CurrentUser SessionPrincipal principal) {
        AppUser appUser = identityResolver.resolveAppUser();
        Long directionId = null;
        String studentNo = null;
        if (principal.memberId() != null) {
            Member member = memberMapper.selectById(principal.memberId());
            if (member != null) {
                directionId = member.getDirectionId();
                studentNo = member.getStudentNo();
            }
        }
        return ApiResponse.success(
                new KechuangProfile(
                        principal.userId(),
                        principal.memberId(),
                        appUser.getAccount(),
                        appUser.getDisplayName(),
                        principal.role(),
                        directionId,
                        studentNo,
                        principal.managedDirectionIds()));
    }

    public record KechuangProfile(
            long userId,
            Long memberId,
            String account,
            String displayName,
            String role,
            Long directionId,
            String studentNo,
            List<Long> managedDirectionIds) {}
}
