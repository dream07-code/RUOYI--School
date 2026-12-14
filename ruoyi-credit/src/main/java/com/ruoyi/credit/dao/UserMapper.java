package com.ruoyi.credit.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.ruoyi.credit.domain.entity.User;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Param;

public interface UserMapper extends BaseMapper<User> {

    /**
     * 按指定主键插入（学分身份要求 {@code user.id == sys_user.user_id}）。
     *
     * <p>实体是 {@code IdType.AUTO}，走 {@code insert()} 不会带上外部已生成的若依 user_id，
     * 因此科创等外部模块补开学分身份时用这条显式主键的插入。role/status 传枚举名字符串，
     * 避免依赖底层 TypeHandler 对枚举的处理差异。
     */
    @Insert("INSERT INTO `user` (id, account, password_hash, name, role, status, must_change_password) "
            + "VALUES (#{id}, #{account}, #{passwordHash}, #{name}, #{role}, #{status}, #{mustChangePassword})")
    int insertWithId(@Param("id") Long id,
                     @Param("account") String account,
                     @Param("passwordHash") String passwordHash,
                     @Param("name") String name,
                     @Param("role") String role,
                     @Param("status") String status,
                     @Param("mustChangePassword") Boolean mustChangePassword);
}
