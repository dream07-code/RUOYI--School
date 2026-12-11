package com.ruoyi.kechuang.service;

import com.ruoyi.kechuang.common.api.PageResult;
import com.ruoyi.kechuang.dto.LeaderAppointRequest;
import com.ruoyi.kechuang.dto.LeaderUpdateRequest;
import com.ruoyi.kechuang.dto.MemberReasonRequest;
import com.ruoyi.kechuang.security.IdempotentResponse;
import com.ruoyi.kechuang.security.SessionPrincipal;
import com.ruoyi.kechuang.vo.MemberVO;

/** 方向负责人的任命、维护与撤销，全部仅学院管理员可用。 */
public interface LeaderService {

    PageResult<MemberVO> list(SessionPrincipal actor, int page, int size, String directionId);

    /** 任命：学生转负责人并授权方向，幂等。 */
    MemberVO appoint(long id, LeaderAppointRequest request, SessionPrincipal actor);

    MemberVO update(long id, LeaderUpdateRequest request, SessionPrincipal actor);

    /** 撤销：降回学生并清空授权，幂等。 */
    MemberVO revoke(long id, MemberReasonRequest request, SessionPrincipal actor);
}
