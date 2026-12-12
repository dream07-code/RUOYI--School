package com.ruoyi.system.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.ruoyi.common.core.domain.entity.SysRole;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface SysRoleMapper extends BaseMapper<SysRole> {

    @Select("""
            SELECT DISTINCT r.*
            FROM sys_role r
            INNER JOIN sys_user_role ur ON ur.role_id = r.role_id
            WHERE ur.user_id = #{userId} AND r.del_flag = '0' AND r.status = '0'
            ORDER BY r.role_sort ASC
            """)
    List<SysRole> selectRolesByUserId(@Param("userId") Long userId);

    @Select("SELECT * FROM sys_role WHERE role_key = #{roleKey} AND del_flag = '0' LIMIT 1")
    SysRole selectRoleByKey(@Param("roleKey") String roleKey);
}
