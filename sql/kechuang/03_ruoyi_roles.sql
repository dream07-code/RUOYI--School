-- ----------------------------------------------------------------------------
-- 科创中枢：若依角色与菜单授权（ruoyi-kechuang）
--
-- 背景：02_ruoyi_menu.sql 只插入了 sys_menu，没有写任何 sys_role_menu；
--       而成员同步创建的 sys_user 也没有绑定角色。
--       结果是只有超管（若依对 admin 放行）能看到「科创中枢」菜单，
--       学生登录后 getRouters 返回空数组，侧边栏完全空白。
--
-- 本脚本做三件事：
--   1) 建立两个业务角色：学生(100) / 方向负责人(101)
--   2) 按角色分配科创菜单（3000~3099）
--   3) 回填存量账号的角色绑定（按 app_user.role 纠正）
--
-- 可重复执行（INSERT ... ON DUPLICATE KEY UPDATE / 先删后插）。
-- ----------------------------------------------------------------------------

-- 1. 角色 ---------------------------------------------------------------------
INSERT INTO sys_role (role_id, role_name, role_key, role_sort, data_scope, menu_check_strictly,
                      dept_check_strictly, status, del_flag, create_by, create_time, remark)
VALUES (100, '科创学生', 'kechuang_student', 10, '5', 1, 1, '0', '0', 'kechuang', NOW(),
        '科创中枢：仅可访问本人日报/周报/积分与 OJ 练习'),
       (101, '科创方向负责人', 'kechuang_leader', 11, '5', 1, 1, '0', '0', 'kechuang', NOW(),
        '科创中枢：学生权限 + 所辖方向的成员/报告批阅/公告')
ON DUPLICATE KEY UPDATE
    role_name  = VALUES(role_name),
    role_key   = VALUES(role_key),
    role_sort  = VALUES(role_sort),
    status     = '0',
    del_flag   = '0',
    remark     = VALUES(remark),
    update_time = NOW();

-- 2. 菜单授权：先清空这两个角色的科创菜单，再按需插入 ---------------------------
DELETE FROM sys_role_menu WHERE role_id IN (100, 101) AND menu_id BETWEEN 3000 AND 3099;

-- 学生：目录 + 首页/AI 助教/我的日报/我的周报/我的积分/排行榜 + OJ 考核/题库/提交/错题本
INSERT INTO sys_role_menu (role_id, menu_id)
SELECT 100, menu_id FROM sys_menu
WHERE menu_id IN (3000, 3001, 3002, 3003, 3004, 3005, 3006,
                  3010, 3011, 3012, 3013);

-- 方向负责人：学生通用页 + 成员管理 / 公告管理 / 日报批阅 / 周报批阅
-- 不含 3013(错题本)：后端 MistakeBookService 只放行 STUDENT（requireStudent），负责人点进去会 403。
-- 保留 3002(AI 助教)：后端按 memberId 放行，负责人本身也是成员，可用。
INSERT INTO sys_role_menu (role_id, menu_id)
SELECT 101, menu_id FROM sys_menu
WHERE menu_id IN (3000, 3001, 3002, 3003, 3004, 3005, 3006,
                  3010, 3011, 3012,
                  3021, 3023, 3024, 3025);

-- 3. 回填存量账号 ---------------------------------------------------------------
-- 先清掉这两个角色在「科创成员账号」上的旧绑定，避免学生/负责人身份重复
DELETE ur FROM sys_user_role ur
    JOIN sys_user u ON u.user_id = ur.user_id
    JOIN app_user a ON a.account = u.user_name
WHERE ur.role_id IN (100, 101);

-- 学生（未任命负责人）
INSERT IGNORE INTO sys_user_role (user_id, role_id)
SELECT u.user_id, 100
FROM sys_user u
         JOIN app_user a ON a.account = u.user_name
WHERE a.role = 'STUDENT';

-- 方向负责人
INSERT IGNORE INTO sys_user_role (user_id, role_id)
SELECT u.user_id, 101
FROM sys_user u
         JOIN app_user a ON a.account = u.user_name
WHERE a.role = 'DIRECTION_LEADER';

-- 4. 学分申报入口（WFIT-credit 子项目） -----------------------------------------
-- 结构必须与若依其它顶级模块一致：【目录(M) + 子菜单(C)】。
-- 若直接把顶级菜单配成 C，后端不会套 Layout，页面会脱离外壳（没有左侧菜单/顶栏），
-- 所以这里用 3030 目录 + 3031 子菜单：
--   3030 学分申报(M) parent=0，component 留空（后端自动填 Layout）
--   3031 学分申报(C) parent=3030，component = 本项目自己的 iframe 容器
-- 单子菜单目录在若依侧栏会折叠成一项，视觉上仍是"一个独立模块"。
INSERT INTO sys_menu (menu_id, menu_name, parent_id, order_num, path, component, query,
                      is_frame, is_cache, menu_type, visible, status, perms, icon,
                      create_by, create_time, remark)
VALUES (3030, '学分申报', 0, 6, '/wfit-credit', NULL, NULL,
        0, 0, 'M', '0', '0', '', 'education', 'kechuang', NOW(),
        'WFIT-credit 学分申报（顶级模块目录）')
ON DUPLICATE KEY UPDATE menu_name = VALUES(menu_name), parent_id = 0, order_num = 6,
                        path = VALUES(path), component = NULL, menu_type = 'M',
                        is_frame = 0, icon = VALUES(icon), status = '0';

INSERT INTO sys_menu (menu_id, menu_name, parent_id, order_num, path, component, query,
                      is_frame, is_cache, menu_type, visible, status, perms, icon,
                      create_by, create_time, remark)
VALUES (3031, '学分申报', 3030, 1, 'index', 'kechuang/wfit/WfitCreditFrame', NULL,
        0, 0, 'C', '0', '0', '', 'education', 'kechuang', NOW(),
        '学分申报工作台（iframe 内嵌 WFIT-credit）')
ON DUPLICATE KEY UPDATE menu_name = VALUES(menu_name), parent_id = 3030,
                        path = VALUES(path), component = VALUES(component),
                        menu_type = 'C', is_frame = 0, status = '0';

-- 学生 / 负责人 / 管理员都能看到入口（学分系统有自己的一套账号）
INSERT IGNORE INTO sys_role_menu (role_id, menu_id) VALUES (100, 3030), (100, 3031), (101, 3030), (101, 3031);
