package com.ruoyi.system.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.ruoyi.common.core.domain.entity.SysUser;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface SysUserMapper extends BaseMapper<SysUser> {

    @Select("SELECT * FROM sys_user WHERE user_name = #{userName} AND del_flag = '0' LIMIT 1")
    SysUser selectUserByUserName(@Param("userName") String userName);

    @Insert("INSERT INTO sys_user (user_id, user_name, nick_name, password, status, del_flag, create_time, update_time) " +
            "VALUES (#{userId}, #{userName}, #{nickName}, #{password}, #{status}, '0', NOW(), NOW()) " +
            "ON DUPLICATE KEY UPDATE nick_name = VALUES(nick_name), password = VALUES(password), status = VALUES(status), del_flag = '0', update_time = NOW()")
    int upsertUserWithId(SysUser user);

    @Delete("DELETE FROM sys_user_role WHERE user_id = #{userId}")
    int deleteUserRoles(@Param("userId") Long userId);

    @Insert("INSERT IGNORE INTO sys_user_role (user_id, role_id) VALUES (#{userId}, #{roleId})")
    int insertUserRole(@Param("userId") Long userId, @Param("roleId") Long roleId);
}
