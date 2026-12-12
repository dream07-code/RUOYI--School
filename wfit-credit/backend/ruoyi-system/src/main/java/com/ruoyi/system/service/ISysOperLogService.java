package com.ruoyi.system.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.ruoyi.system.domain.SysOperLog;

public interface ISysOperLogService {

    void insertOperlog(SysOperLog operLog);

    IPage<SysOperLog> selectOperLogPage(int page, int size, String title, String operName, Integer status);
}
