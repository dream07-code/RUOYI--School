package com.ruoyi.kechuang.service;

import com.ruoyi.kechuang.security.SessionPrincipal;
import com.ruoyi.kechuang.vo.DashboardStudentVO;

/** 学生看板，仅 STUDENT 本人可读。 */
public interface DashboardStudentService {

    DashboardStudentVO summary(SessionPrincipal actor, String rangeValue);
}
