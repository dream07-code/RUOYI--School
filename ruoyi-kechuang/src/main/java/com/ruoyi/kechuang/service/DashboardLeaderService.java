package com.ruoyi.kechuang.service;

import com.ruoyi.kechuang.security.SessionPrincipal;
import com.ruoyi.kechuang.vo.DashboardLeaderVO;

/** 方向负责人看板，仅 DIRECTION_LEADER 可读，数据限定所辖方向。 */
public interface DashboardLeaderService {

    DashboardLeaderVO summary(SessionPrincipal actor, String rangeValue);
}
