-- ----------------------------------------------------------------------------
-- ruoyi-credit（学分申报）在统一平台侧的角色与菜单初始化
--
-- 规则（README《第 3 步》）：
--   * 菜单 ID 取 **3100 ~ 3199**（3000~3099 属 ruoyi-kechuang，不得占用）
--   * 顶级为「目录(M) + 子菜单(C)」，否则若依不会补 Layout，页面会脱离外壳
--
-- 角色：role_key 必须与业务枚举 RoleEnum 的精确名字一致（STUDENT / TEACHER /
-- COLLEGE_ADMIN / STUDENT_AFFAIRS_ADMIN），系统管理员由若依超管 admin 承担。
-- ----------------------------------------------------------------------------

-- 1. 角色 ---------------------------------------------------------------------
INSERT INTO sys_role (role_id, role_name, role_key, role_sort, data_scope, menu_check_strictly,
                      dept_check_strictly, status, del_flag, create_by, create_time, remark)
VALUES (110, '学分-学生', 'STUDENT', 20, '5', 1, 1, '0', '0', 'credit', NOW(), '学分申报：本人申报与进度'),
       (111, '学分-班主任', 'TEACHER', 21, '4', 1, 1, '0', '0', 'credit', NOW(), '学分申报：本班初审与学生导入'),
       (112, '学分-学院管理员', 'COLLEGE_ADMIN', 22, '3', 1, 1, '0', '0', 'credit', NOW(), '学分申报：本学院审核与导出'),
       (113, '学分-学工处管理员', 'STUDENT_AFFAIRS_ADMIN', 23, '2', 1, 1, '0', '0', 'credit', NOW(), '学分申报：全校终审与基础数据')
ON DUPLICATE KEY UPDATE role_name = VALUES(role_name), role_key = VALUES(role_key),
                        data_scope = VALUES(data_scope), status = '0', del_flag = '0';

-- 2. 菜单：3100 目录 + 3101~3112 页面 + 3121~3194 按钮权限 ------------------------
DELETE FROM sys_role_menu WHERE menu_id BETWEEN 3100 AND 3199;
DELETE FROM sys_menu WHERE menu_id BETWEEN 3100 AND 3199;

-- 2.1 顶级目录（M）
INSERT INTO sys_menu (menu_id, menu_name, parent_id, order_num, path, component, query,
                      is_frame, is_cache, menu_type, visible, status, perms, icon,
                      create_by, create_time, remark)
VALUES (3100, '学分申报', 0, 7, '/credit', NULL, NULL, 0, 0, 'M', '0', '0', '', 'education',
        'credit', NOW(), '创新创业工程学分申报审核（ruoyi-credit）');

-- 2.2 业务页面（C）
INSERT INTO sys_menu (menu_id, menu_name, parent_id, order_num, path, component, query,
                      is_frame, is_cache, menu_type, visible, status, perms, icon,
                      create_by, create_time, remark)
VALUES
 (3101, '我的申报',     3100, 1,  'my-applications',         'credit/student/MyApplicationsView', NULL, 0, 0, 'C', '0', '0', 'credit:application:list', 'documentation', 'credit', NOW(), '学生申报列表'),
 (3102, '审核中心',     3100, 2,  'audits/teacher',          'credit/teacher/TeacherAuditView',   NULL, 0, 0, 'C', '0', '0', 'credit:audit:teacher',    'audit',         'credit', NOW(), '班主任初审'),
 (3103, '学院审核',     3100, 3,  'audits/college',          'credit/college/CollegeAuditView',   NULL, 0, 0, 'C', '0', '0', 'credit:audit:college',    'audit',         'credit', NOW(), '学院审核'),
 (3104, '异常与不通过', 3100, 4,  'audits/college/anomalies','credit/college/CollegeAuditView',   NULL, 0, 0, 'C', '0', '0', 'credit:audit:college',    'warning',       'credit', NOW(), '学院审核-异常视图'),
 (3105, '学分认定终审', 3100, 5,  'audits/affairs',          'credit/affairs/AffairsAuditView',   NULL, 0, 0, 'C', '0', '0', 'credit:audit:affairs',    'audit',         'credit', NOW(), '学工处终审'),
 (3106, '批量加分',     3100, 6,  'audits/affairs/credit-grants','credit/affairs/CreditGrantView',NULL, 0, 0, 'C', '0', '0', 'credit:grant:list',      'trophy',        'credit', NOW(), '批量加分'),
 (3107, '学院管理',     3100, 7,  'admin/colleges',          'credit/admin/CollegeView',          NULL, 0, 0, 'C', '0', '0', 'credit:college:list',     'bank',          'credit', NOW(), '学院基础数据'),
 (3108, '班级管理',     3100, 8,  'admin/classes',           'credit/admin/ClassView',            NULL, 0, 0, 'C', '0', '0', 'credit:class:list',       'tree',          'credit', NOW(), '班级基础数据'),
 (3109, '教师管理',     3100, 9,  'admin/teachers',          'credit/admin/TeacherView',          NULL, 0, 0, 'C', '0', '0', 'credit:teacher:list',     'peoples',       'credit', NOW(), '教师基础数据'),
 (3110, '学生与学分',   3100, 10, 'admin/students',          'credit/admin/StudentView',          NULL, 0, 0, 'C', '0', '0', 'credit:student:list',     'user',          'credit', NOW(), '学生与学分总览'),
 (3111, '学期管理',     3100, 11, 'admin/semesters',         'credit/admin/SemesterView',         NULL, 0, 0, 'C', '0', '0', 'credit:semester:list',    'date',          'credit', NOW(), '学期设置'),
 (3112, '竞赛目录',     3100, 12, 'admin/competitions',      'credit/admin/CompetitionView',      NULL, 0, 0, 'C', '0', '0', 'credit:competition:list', 'skill',         'credit', NOW(), '竞赛目录维护');

-- 2.3 按钮权限（F）
INSERT INTO sys_menu (menu_id, menu_name, parent_id, order_num, path, component, query,
                      is_frame, is_cache, menu_type, visible, status, perms, icon,
                      create_by, create_time, remark)
VALUES
 (3121, '新增申报', 3101, 1, '', NULL, NULL, 0, 0, 'F', '0', '0', 'credit:application:add',    '#', 'credit', NOW(), ''),
 (3122, '修改申报', 3101, 2, '', NULL, NULL, 0, 0, 'F', '0', '0', 'credit:application:edit',   '#', 'credit', NOW(), ''),
 (3123, '撤销申报', 3101, 3, '', NULL, NULL, 0, 0, 'F', '0', '0', 'credit:application:remove', '#', 'credit', NOW(), ''),
 (3124, '上传附件', 3101, 4, '', NULL, NULL, 0, 0, 'F', '0', '0', 'credit:upload:use',         '#', 'credit', NOW(), ''),
 (3131, '学院导出', 3103, 1, '', NULL, NULL, 0, 0, 'F', '0', '0', 'credit:export:college',     '#', 'credit', NOW(), ''),
 (3132, '全校导出', 3105, 1, '', NULL, NULL, 0, 0, 'F', '0', '0', 'credit:export:affairs',     '#', 'credit', NOW(), ''),
 (3133, 'AI审核管理', 3105, 2, '', NULL, NULL, 0, 0, 'F', '0', '0', 'credit:ai:manage',        '#', 'credit', NOW(), ''),
 (3141, '新增学院', 3107, 1, '', NULL, NULL, 0, 0, 'F', '0', '0', 'credit:college:add',        '#', 'credit', NOW(), ''),
 (3142, '修改学院', 3107, 2, '', NULL, NULL, 0, 0, 'F', '0', '0', 'credit:college:edit',       '#', 'credit', NOW(), ''),
 (3143, '删除学院', 3107, 3, '', NULL, NULL, 0, 0, 'F', '0', '0', 'credit:college:remove',     '#', 'credit', NOW(), ''),
 (3151, '新增班级', 3108, 1, '', NULL, NULL, 0, 0, 'F', '0', '0', 'credit:class:add',          '#', 'credit', NOW(), ''),
 (3152, '修改班级', 3108, 2, '', NULL, NULL, 0, 0, 'F', '0', '0', 'credit:class:edit',         '#', 'credit', NOW(), ''),
 (3153, '删除班级', 3108, 3, '', NULL, NULL, 0, 0, 'F', '0', '0', 'credit:class:remove',       '#', 'credit', NOW(), ''),
 (3161, '新增教师', 3109, 1, '', NULL, NULL, 0, 0, 'F', '0', '0', 'credit:teacher:add',        '#', 'credit', NOW(), ''),
 (3162, '导入教师', 3109, 2, '', NULL, NULL, 0, 0, 'F', '0', '0', 'credit:teacher:import',     '#', 'credit', NOW(), ''),
 (3171, '导入学生', 3110, 1, '', NULL, NULL, 0, 0, 'F', '0', '0', 'credit:student:import',     '#', 'credit', NOW(), ''),
 (3181, '新增学期', 3111, 1, '', NULL, NULL, 0, 0, 'F', '0', '0', 'credit:semester:add',       '#', 'credit', NOW(), ''),
 (3182, '修改学期', 3111, 2, '', NULL, NULL, 0, 0, 'F', '0', '0', 'credit:semester:edit',      '#', 'credit', NOW(), ''),
 (3191, '新增竞赛', 3112, 1, '', NULL, NULL, 0, 0, 'F', '0', '0', 'credit:competition:add',    '#', 'credit', NOW(), ''),
 (3192, '修改竞赛', 3112, 2, '', NULL, NULL, 0, 0, 'F', '0', '0', 'credit:competition:edit',   '#', 'credit', NOW(), ''),
 (3193, '停用竞赛', 3112, 3, '', NULL, NULL, 0, 0, 'F', '0', '0', 'credit:competition:remove', '#', 'credit', NOW(), ''),
 (3194, '导入竞赛', 3112, 4, '', NULL, NULL, 0, 0, 'F', '0', '0', 'credit:competition:import', '#', 'credit', NOW(), '');

-- 3. 角色 → 菜单授权（与上游 V8 的授权关系一一对应） ------------------------------
INSERT INTO sys_role_menu (role_id, menu_id) VALUES
-- 学生：我的申报（含 4 个按钮）
 (110, 3100), (110, 3101), (110, 3121), (110, 3122), (110, 3123), (110, 3124),
-- 班主任：审核中心 + 学生与学分（导入学生）
 (111, 3100), (111, 3102), (111, 3110), (111, 3171),
-- 学院管理员：学院审核 + 异常 + 学生与学分（学院导出）
 (112, 3100), (112, 3103), (112, 3104), (112, 3110), (112, 3131),
-- 学工处管理员：终审 + 批量加分 + 全部基础数据（含导出/AI 审核）
 (113, 3100), (113, 3105), (113, 3106), (113, 3107), (113, 3108), (113, 3109),
 (113, 3110), (113, 3111), (113, 3112), (113, 3132), (113, 3133),
 (113, 3141), (113, 3142), (113, 3143), (113, 3151), (113, 3152), (113, 3153),
 (113, 3161), (113, 3162), (113, 3171), (113, 3181), (113, 3182),
 (113, 3191), (113, 3192), (113, 3193), (113, 3194),
-- 若依超管（role 1）：全量可见，便于运维排查
 (1, 3100), (1, 3101), (1, 3102), (1, 3103), (1, 3104), (1, 3105), (1, 3106),
 (1, 3107), (1, 3108), (1, 3109), (1, 3110), (1, 3111), (1, 3112);

-- 4. 若依超管的学分业务身份 ---------------------------------------------------
-- 学分模块用自有 `user` 表判定业务角色（RoleEnum），与若依 sys_user 是 1:1（id = user_id）。
-- 缺这条时：admin 能登录若依、能看到菜单，但 GET /credit/me 返回 40301「尚未开通学分申报身份」，
-- 页面取不到角色与档案。这一步之前是手工 SQL，现收进初始化脚本，保证「跑完脚本即可用」。
-- 其余角色（学生/班主任/学院/学工处）由模块的账号同步在创建账号时自动写入，无需脚本。
INSERT INTO `user` (id, account, password_hash, name, role, status, must_change_password)
SELECT u.user_id, u.user_name, u.password, u.nick_name, 'SYSTEM_ADMIN', 'ACTIVE', 0
FROM sys_user u
JOIN sys_user_role ur ON ur.user_id = u.user_id
JOIN sys_role r ON r.role_id = ur.role_id
WHERE r.role_key = 'admin'
  AND u.del_flag = '0'
  AND NOT EXISTS (SELECT 1 FROM `user` x WHERE x.id = u.user_id);
