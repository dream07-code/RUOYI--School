package com.ruoyi.system.service;

public interface ISysLogininforService {

    void recordLogininfor(String userName, String status, String message, String ipaddr);
}
