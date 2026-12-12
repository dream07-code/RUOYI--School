package com.ruoyi.common.core.spi;

import java.util.Map;

/**
 * 用户扩展档案 SPI：在 /getInfo 响应中附加业务模块的用户档案（如学生学号/班级、教师工号等）。
 */
public interface UserProfileExtProvider {

    Map<String, Object> loadExtraInfo(Long userId);
}
