package com.ruoyi.kechuang.service;

import com.ruoyi.kechuang.security.SessionPrincipal;
import com.ruoyi.kechuang.vo.DashboardAdminVO;

/** 学院管理员看板，仅 COLLEGE_ADMIN 可读。 */
public interface DashboardAdminService {

    DashboardAdminVO summary(SessionPrincipal actor, String rangeValue);
}
