package com.ruoyi.kechuang.service;

import com.ruoyi.kechuang.common.api.PageResult;
import com.ruoyi.kechuang.dto.MemberCorrectionRequest;
import com.ruoyi.kechuang.dto.MemberCreateRequest;
import com.ruoyi.kechuang.dto.MemberPointsRequest;
import com.ruoyi.kechuang.dto.MemberReasonRequest;
import com.ruoyi.kechuang.dto.MemberRestoreRequest;
import com.ruoyi.kechuang.dto.MemberUpdateRequest;
import com.ruoyi.kechuang.dto.Versioned;
import com.ruoyi.kechuang.security.IdempotentResponse;
import com.ruoyi.kechuang.security.SessionPrincipal;
import com.ruoyi.kechuang.vo.MemberVO;
import java.util.function.Supplier;

/** 人员管理：学生账号只能由负责人或管理员创建；所有越权访问一律 404，避免用 id 探测。 */
public interface MemberService {

    PageResult<MemberVO> list(
            SessionPrincipal actor, int page, int size, String directionId, String keyword, String status);

    MemberVO get(long id, SessionPrincipal actor);

    IdempotentResponse<MemberVO> create(MemberCreateRequest request, SessionPrincipal actor, String key);

    MemberVO update(long id, MemberUpdateRequest request, SessionPrincipal actor);

    /**
     * 管理操作的统一外壳：管理员校验 + 幂等 + 行锁与版本校验，然后执行 operation。
     * 供人员与负责人两个模块的管理端点复用。
     */
    IdempotentResponse<MemberVO> adminAction(
            long memberId, Versioned request, SessionPrincipal actor, String key, String path, Supplier<MemberVO> operation);

    MemberVO correct(long id, MemberCorrectionRequest request, SessionPrincipal actor);

    MemberVO reset(long id, MemberReasonRequest request, SessionPrincipal actor);

    MemberVO restore(long id, MemberRestoreRequest request, SessionPrincipal actor);

    MemberVO addPoints(long id, MemberPointsRequest request, SessionPrincipal actor);

    /** 物理删除，有业务记录时 409；成功后资源已不存在，data 为 null。 */
    MemberVO delete(long id, MemberReasonRequest request, SessionPrincipal actor);

    MemberVO resetPoints(long id, MemberReasonRequest request, SessionPrincipal actor);
}
