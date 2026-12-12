-- ----------------------------------------------------------------------------
-- WFIT-credit（学分申报）在统一平台侧的菜单初始化
--
-- 菜单 ID 按 README《第 3 步》的分配表取自【3100 ~ 3199】段
-- （3000~3099 已分配给 ruoyi-kechuang，不得占用）。
--
-- 结构遵守若依规则：顶级必须是「目录(M) + 子菜单(C)」。
--   直接给顶级菜单配 menu_type='C' 时后端不会补 Layout，页面会脱离外壳（没有左菜单/顶栏）。
--
-- 打开方式：
--   子菜单 component = credit/WfitCreditFrame —— 统一平台前端内自研的 iframe 容器
--   （若依自带 InnerLink 的 src 写死为 prop，路由 path 传不进去，配了必定白屏）。
-- ----------------------------------------------------------------------------

-- 3100 目录：学分申报
INSERT INTO sys_menu (menu_id, menu_name, parent_id, order_num, path, component, query,
                      is_frame, is_cache, menu_type, visible, status, perms, icon,
                      create_by, create_time, remark)
VALUES (3100, '学分申报', 0, 6, '/wfit-credit', NULL, NULL,
        0, 0, 'M', '0', '0', '', 'education', 'credit', NOW(),
        'WFIT-credit 学分申报（顶级模块目录）')
ON DUPLICATE KEY UPDATE menu_name = VALUES(menu_name), parent_id = 0, order_num = 6,
                        path = VALUES(path), component = NULL, menu_type = 'M',
                        is_frame = 0, icon = VALUES(icon), status = '0';

-- 3101 子菜单：学分申报工作台
INSERT INTO sys_menu (menu_id, menu_name, parent_id, order_num, path, component, query,
                      is_frame, is_cache, menu_type, visible, status, perms, icon,
                      create_by, create_time, remark)
VALUES (3101, '学分申报', 3100, 1, 'index', 'credit/WfitCreditFrame', NULL,
        0, 0, 'C', '0', '0', '', 'education', 'credit', NOW(),
        '学分申报工作台（iframe 内嵌 WFIT-credit）')
ON DUPLICATE KEY UPDATE menu_name = VALUES(menu_name), parent_id = 3100,
                        path = VALUES(path), component = VALUES(component),
                        menu_type = 'C', is_frame = 0, status = '0';

-- 授权：学生(100) / 方向负责人(101) / 学院管理员(role 1，若依超管自动全放行)
INSERT IGNORE INTO sys_role_menu (role_id, menu_id) VALUES (100, 3100), (100, 3101), (101, 3100), (101, 3101);

-- 清理历史上误放在科创 ID 段（3000~3099）的学分申报菜单
DELETE FROM sys_role_menu WHERE menu_id IN (3030, 3031);
DELETE FROM sys_menu WHERE menu_id IN (3030, 3031);
