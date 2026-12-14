package com.ruoyi.credit.service;

import com.ruoyi.credit.domain.enums.RoleEnum;

/**
 * 登录账号创建：学生/教师档案导入时按角色自动建号（SPEC 5.6「登录账号为学号」）。
 */
public interface AccountService {

    /**
     * 创建登录账号，初始密码按部署配置推导（app.import-settings.initial-password），
     * 一律置为首次登录须修改密码。
     *
     * @return 新建 user.id
     */
    Long createAccount(String account, String name, RoleEnum role);

    /**
     * 外部模块（科创中枢「添加学生」）建号后补开学分身份。
     *
     * <p>科创的建档链路只落科创身份（member/app_user + kechuang_student 角色），
     * 学分申报还要：credit {@code user}（id = 若依 user_id）、{@code STUDENT} 角色、
     * 以及 {@code student} 学生档案（学院/班级，决定申报与审核归属）。
     *
     * <p>这里按「能建多少建多少」补齐：
     * <ul>
     *   <li>始终补 {@code user} + {@code STUDENT} 角色 → 侧边栏立刻出现「学分申报」；</li>
     *   <li>班级名能在「班级管理」唯一匹配 → 连 {@code student} 档案一起建，可直接申报；</li>
     *   <li>班级缺失/不存在/重名 → 只开账号，结果里说明原因，由学工处补班级档案。</li>
     * </ul>
     *
     * <p>幂等：账号已有学分身份时直接跳过，不覆盖既有档案。
     *
     * @param sysUserId       若依 {@code sys_user.user_id}（学分 user 主键必须与之对齐）
     * @param account         登录账号（学生=学号）
     * @param name            姓名
     * @param encodedPassword 已编码密码（与若依侧一致，仅存档用）
     * @param className       班级名（科创成员的 className，可空）
     * @param major           专业（可空，档案缺省填「未填写」）
     */
    ProvisionResult provisionStudentFromExternal(Long sysUserId, String account, String name,
                                                 String encodedPassword, String className, String major);

    /**
     * @param opened        是否补开了学分账号（幂等跳过时为 false）
     * @param profileLinked 是否连带建了 student 学生档案
     * @param message       需要提示给操作者的原因（如班级未匹配），无则为 null
     */
    record ProvisionResult(boolean opened, boolean profileLinked, String message) {
    }
}
