package com.ruoyi.system.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.ruoyi.common.core.domain.entity.SysMenu;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface SysMenuMapper extends BaseMapper<SysMenu> {

    @Select("""
            SELECT DISTINCT m.perms
            FROM sys_menu m
            INNER JOIN sys_role_menu rm ON m.menu_id = rm.menu_id
            INNER JOIN sys_user_role ur ON rm.role_id = ur.role_id
            INNER JOIN sys_role r ON ur.role_id = r.role_id
            WHERE ur.user_id = #{userId}
              AND m.status = '0'
              AND r.status = '0'
              AND r.del_flag = '0'
              AND m.perms IS NOT NULL
              AND m.perms <> ''
            """)
    List<String> selectMenuPermsByUserId(@Param("userId") Long userId);

    @Select("""
            SELECT DISTINCT m.*
            FROM sys_menu m
            INNER JOIN sys_role_menu rm ON m.menu_id = rm.menu_id
            INNER JOIN sys_user_role ur ON rm.role_id = ur.role_id
            INNER JOIN sys_role r ON ur.role_id = r.role_id
            WHERE ur.user_id = #{userId}
              AND m.menu_type IN ('M', 'C')
              AND m.status = '0'
              AND r.status = '0'
              AND r.del_flag = '0'
            ORDER BY m.parent_id ASC, m.order_num ASC
            """)
    List<SysMenu> selectMenuTreeByUserId(@Param("userId") Long userId);
}
