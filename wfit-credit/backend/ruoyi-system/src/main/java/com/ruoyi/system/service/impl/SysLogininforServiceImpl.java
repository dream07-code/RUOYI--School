package com.ruoyi.system.service.impl;

import com.ruoyi.system.domain.SysLogininfor;
import com.ruoyi.system.mapper.SysLogininforMapper;
import com.ruoyi.system.service.ISysLogininforService;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;

@Service
public class SysLogininforServiceImpl implements ISysLogininforService {

    private final SysLogininforMapper logininforMapper;

    public SysLogininforServiceImpl(SysLogininforMapper logininforMapper) {
        this.logininforMapper = logininforMapper;
    }

    @Override
    public void recordLogininfor(String userName, String status, String message, String ipaddr) {
        SysLogininfor info = new SysLogininfor();
        info.setUserName(userName);
        info.setStatus(status);
        info.setMsg(message);
        info.setIpaddr(ipaddr);
        info.setLoginTime(LocalDateTime.now());
        logininforMapper.insert(info);
    }
}
