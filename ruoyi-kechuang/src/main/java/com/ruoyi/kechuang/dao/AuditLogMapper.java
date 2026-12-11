package com.ruoyi.kechuang.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.ruoyi.kechuang.entity.AuditLog;
import org.apache.ibatis.annotations.Mapper;

/** audit_log 表的 MyBatis-Plus 通用 Mapper。 */
@Mapper
public interface AuditLogMapper extends BaseMapper<AuditLog> {}
