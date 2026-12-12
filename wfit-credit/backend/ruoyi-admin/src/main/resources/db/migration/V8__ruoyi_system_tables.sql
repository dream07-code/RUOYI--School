-- ============================================================
-- V8: 若依标准系统权限与日志表（严格遵循官方 RuoYi-Vue DDL）
-- 并自动将存量 user 表同步至 sys_user 与 sys_user_role（保持相同主键）
-- 菜单 ID 统一使用 2000+ 号段，方便后期无冲突导入学校若依系统
-- ============================================================

CREATE TABLE IF NOT EXISTS `sys_user` (
  `user_id`     BIGINT(20)   NOT NULL AUTO_INCREMENT COMMENT '用户ID',
  `dept_id`     BIGINT(20)   DEFAULT NULL            COMMENT '部门ID',
  `user_name`   VARCHAR(64)  NOT NULL                COMMENT '用户账号',
  `nick_name`   VARCHAR(50)  NOT NULL                COMMENT '用户昵称',
  `user_type`   VARCHAR(2)   DEFAULT '00'            COMMENT '用户类型（00系统用户）',
  `email`       VARCHAR(50)  DEFAULT ''              COMMENT '用户邮箱',
  `phonenumber` VARCHAR(11)  DEFAULT ''              COMMENT '手机号码',
  `sex`         CHAR(1)      DEFAULT '0'             COMMENT '用户性别（0男 1女 2未知）',
  `avatar`      VARCHAR(100) DEFAULT ''              COMMENT '头像地址',
  `password`    VARCHAR(255) DEFAULT ''              COMMENT '密码',
  `status`      CHAR(1)      DEFAULT '0'             COMMENT '帐号状态（0正常 1停用）',
  `del_flag`    CHAR(1)      DEFAULT '0'             COMMENT '删除标志（0代表存在 2代表删除）',
  `login_ip`    VARCHAR(128) DEFAULT ''              COMMENT '最后登录IP',
  `login_date`  DATETIME     DEFAULT NULL            COMMENT '最后登录时间',
  `create_by`   VARCHAR(64)  DEFAULT ''              COMMENT '创建者',
  `create_time` DATETIME     DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_by`   VARCHAR(64)  DEFAULT ''              COMMENT '更新者',
  `update_time` DATETIME     DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `remark`      VARCHAR(500) DEFAULT NULL            COMMENT '备注',
  PRIMARY KEY (`user_id`),
  UNIQUE KEY `uk_sys_user_name` (`user_name`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户信息表';

CREATE TABLE IF NOT EXISTS `sys_role` (
  `role_id`     BIGINT(20)   NOT NULL AUTO_INCREMENT COMMENT '角色ID',
  `role_name`   VARCHAR(30)  NOT NULL                COMMENT '角色名称',
  `role_key`    VARCHAR(100) NOT NULL                COMMENT '角色权限字符串',
  `role_sort`   INT(4)       NOT NULL                COMMENT '显示顺序',
  `data_scope`  CHAR(1)      DEFAULT '1'             COMMENT '数据范围（1全部 2自定 3本部门 4本部门及以下 5仅本人）',
  `status`      CHAR(1)      NOT NULL DEFAULT '0'    COMMENT '角色状态（0正常 1停用）',
  `del_flag`    CHAR(1)      DEFAULT '0'             COMMENT '删除标志（0代表存在 2代表删除）',
  `create_by`   VARCHAR(64)  DEFAULT ''              COMMENT '创建者',
  `create_time` DATETIME     DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_by`   VARCHAR(64)  DEFAULT ''              COMMENT '更新者',
  `update_time` DATETIME     DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `remark`      VARCHAR(500) DEFAULT NULL            COMMENT '备注',
  PRIMARY KEY (`role_id`),
  UNIQUE KEY `uk_sys_role_key` (`role_key`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='角色信息表';

CREATE TABLE IF NOT EXISTS `sys_menu` (
  `menu_id`     BIGINT(20)   NOT NULL AUTO_INCREMENT COMMENT '菜单ID',
  `menu_name`   VARCHAR(50)  NOT NULL                COMMENT '菜单名称',
  `parent_id`   BIGINT(20)   DEFAULT 0               COMMENT '父菜单ID',
  `order_num`   INT(4)       DEFAULT 0               COMMENT '显示顺序',
  `path`        VARCHAR(200) DEFAULT ''              COMMENT '路由地址',
  `component`   VARCHAR(255) DEFAULT NULL            COMMENT '组件路径',
  `query`       VARCHAR(255) DEFAULT NULL            COMMENT '路由参数',
  `route_name`  VARCHAR(50)  DEFAULT ''              COMMENT '路由名称',
  `is_frame`    INT(1)       DEFAULT 1               COMMENT '是否为外链（0是 1否）',
  `is_cache`    INT(1)       DEFAULT 0               COMMENT '是否缓存（0缓存 1不缓存）',
  `menu_type`   CHAR(1)      DEFAULT ''              COMMENT '菜单类型（M目录 C菜单 F按钮）',
  `visible`     CHAR(1)      DEFAULT '0'             COMMENT '菜单状态（0显示 1隐藏）',
  `status`      CHAR(1)      DEFAULT '0'             COMMENT '菜单状态（0正常 1停用）',
  `perms`       VARCHAR(100) DEFAULT NULL            COMMENT '权限标识',
  `icon`        VARCHAR(100) DEFAULT '#'             COMMENT '菜单图标',
  `create_by`   VARCHAR(64)  DEFAULT ''              COMMENT '创建者',
  `create_time` DATETIME     DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_by`   VARCHAR(64)  DEFAULT ''              COMMENT '更新者',
  `update_time` DATETIME     DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `remark`      VARCHAR(500) DEFAULT ''              COMMENT '备注',
  PRIMARY KEY (`menu_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='菜单权限表';

CREATE TABLE IF NOT EXISTS `sys_user_role` (
  `user_id` BIGINT(20) NOT NULL COMMENT '用户ID',
  `role_id` BIGINT(20) NOT NULL COMMENT '角色ID',
  PRIMARY KEY (`user_id`, `role_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户和角色关联表';

CREATE TABLE IF NOT EXISTS `sys_role_menu` (
  `role_id` BIGINT(20) NOT NULL COMMENT '角色ID',
  `menu_id` BIGINT(20) NOT NULL COMMENT '菜单ID',
  PRIMARY KEY (`role_id`, `menu_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='角色和菜单关联表';

CREATE TABLE IF NOT EXISTS `sys_oper_log` (
  `oper_id`        BIGINT(20)    NOT NULL AUTO_INCREMENT COMMENT '日志主键',
  `title`          VARCHAR(50)   DEFAULT ''              COMMENT '模块标题',
  `business_type`  INT(2)        DEFAULT 0               COMMENT '业务类型（0其它 1新增 2修改 3删除）',
  `method`         VARCHAR(200)  DEFAULT ''              COMMENT '方法名称',
  `request_method` VARCHAR(10)   DEFAULT ''              COMMENT '请求方式',
  `operator_type`  INT(1)        DEFAULT 0               COMMENT '操作类别（0其它 1后台用户 2手机端用户）',
  `oper_name`      VARCHAR(50)   DEFAULT ''              COMMENT '操作人员',
  `oper_url`       VARCHAR(255)  DEFAULT ''              COMMENT '请求URL',
  `oper_ip`        VARCHAR(128)  DEFAULT ''              COMMENT '主机地址',
  `oper_param`     VARCHAR(2000) DEFAULT ''              COMMENT '请求参数',
  `json_result`    VARCHAR(2000) DEFAULT ''              COMMENT '返回参数',
  `status`         INT(1)        DEFAULT 0               COMMENT '操作状态（0正常 1异常）',
  `error_msg`      VARCHAR(2000) DEFAULT ''              COMMENT '错误消息',
  `oper_time`      DATETIME      DEFAULT CURRENT_TIMESTAMP COMMENT '操作时间',
  `cost_time`      BIGINT(20)    DEFAULT 0               COMMENT '消耗时间',
  PRIMARY KEY (`oper_id`),
  KEY `idx_sys_oper_log_bt` (`business_type`),
  KEY `idx_sys_oper_log_s` (`status`),
  KEY `idx_sys_oper_log_ot` (`oper_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='操作日志记录';

CREATE TABLE IF NOT EXISTS `sys_logininfor` (
  `info_id`    BIGINT(20)   NOT NULL AUTO_INCREMENT COMMENT '访问ID',
  `user_name`  VARCHAR(50)  DEFAULT ''              COMMENT '用户账号',
  `ipaddr`     VARCHAR(128) DEFAULT ''              COMMENT '登录IP地址',
  `status`     CHAR(1)      DEFAULT '0'             COMMENT '登录状态（0成功 1失败）',
  `msg`        VARCHAR(255) DEFAULT ''              COMMENT '提示消息',
  `login_time` DATETIME     DEFAULT CURRENT_TIMESTAMP COMMENT '访问时间',
  PRIMARY KEY (`info_id`),
  KEY `idx_sys_logininfor_s` (`status`),
  KEY `idx_sys_logininfor_lt` (`login_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='系统访问记录';

-- ============================================================
-- 初始化 5 个业务角色
-- ============================================================
INSERT IGNORE INTO `sys_role` (`role_id`, `role_name`, `role_key`, `role_sort`, `data_scope`, `status`, `del_flag`, `remark`) VALUES
  (1, '系统管理员',   'SYSTEM_ADMIN',          1, '1', '0', '0', '超级管理员'),
  (2, '学工处管理员', 'STUDENT_AFFAIRS_ADMIN', 2, '1', '0', '0', '全校终审与基础数据维护'),
  (3, '学院管理员',   'COLLEGE_ADMIN',         3, '3', '0', '0', '本学院审核与统计导出'),
  (4, '班主任',       'TEACHER',               4, '4', '0', '0', '本班初审与学生导入'),
  (5, '学生',         'STUDENT',               5, '5', '0', '0', '学分申报与进度查看');

-- ============================================================
-- 初始化菜单与按钮权限（2000+ 号段，方便后期并入学校若依）
-- ============================================================
INSERT IGNORE INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `route_name`, `menu_type`, `visible`, `status`, `perms`, `icon`) VALUES
  -- 顶层业务菜单（C：菜单项，对应侧边栏显示）
  (2000, '首页',         0, 1,  '/',                        'HomeView',                         'home',               'C', '0', '0', '',                           'home'),
  (2001, '我的申报',     0, 2,  '/my-applications',         'credit/student/MyApplicationsView','my-applications',    'C', '0', '0', 'credit:application:list',    'file-text'),
  (2002, '审核中心',     0, 3,  '/audits/teacher',          'credit/teacher/TeacherAuditView',  'teacher-audits',     'C', '0', '0', 'credit:audit:teacher',       'audit'),
  (2003, '学院审核',     0, 4,  '/audits/college',          'credit/college/CollegeAuditView',  'college-audits',     'C', '0', '0', 'credit:audit:college',       'audit'),
  (2004, '异常与不通过', 0, 5,  '/audits/college/anomalies','credit/college/CollegeAuditView',  'college-anomalies',  'C', '0', '0', 'credit:audit:college',       'warning'),
  (2005, '学分认定终审', 0, 6,  '/audits/affairs',          'credit/affairs/AffairsAuditView',  'affairs-audits',     'C', '0', '0', 'credit:audit:affairs',       'audit'),
  (2006, '批量加分',     0, 7,  '/audits/affairs/credit-grants','credit/affairs/CreditGrantView','credit-grants',     'C', '0', '0', 'credit:grant:list',          'trophy'),
  (2007, '学院管理',     0, 8,  '/admin/colleges',          'credit/admin/CollegeView',         'admin-colleges',     'C', '0', '0', 'credit:college:list',        'bank'),
  (2008, '班级管理',     0, 9,  '/admin/classes',           'credit/admin/ClassView',           'admin-classes',      'C', '0', '0', 'credit:class:list',          'apartment'),
  (2009, '教师管理',     0, 10, '/admin/teachers',          'credit/admin/TeacherView',         'admin-teachers',     'C', '0', '0', 'credit:teacher:list',        'team'),
  (2010, '学生与学分',   0, 11, '/admin/students',          'credit/admin/StudentView',         'admin-students',     'C', '0', '0', 'credit:student:list',        'solution'),
  (2011, '学期管理',     0, 12, '/admin/semesters',         'credit/admin/SemesterView',        'admin-semesters',    'C', '0', '0', 'credit:semester:list',       'field-time'),
  (2012, '竞赛目录',     0, 13, '/admin/competitions',      'credit/admin/CompetitionView',     'admin-competitions', 'C', '0', '0', 'credit:competition:list',    'trophy'),

  -- 按钮级权限（F）
  (2101, '新增申报',     2001, 1, '', NULL, '', 'F', '0', '0', 'credit:application:add',    '#'),
  (2102, '修改申报',     2001, 2, '', NULL, '', 'F', '0', '0', 'credit:application:edit',   '#'),
  (2103, '撤销申报',     2001, 3, '', NULL, '', 'F', '0', '0', 'credit:application:remove', '#'),
  (2104, '上传附件',     2001, 4, '', NULL, '', 'F', '0', '0', 'credit:upload:use',         '#'),

  (2111, '学院导出',     2003, 1, '', NULL, '', 'F', '0', '0', 'credit:export:college',     '#'),
  (2112, '全校导出',     2005, 1, '', NULL, '', 'F', '0', '0', 'credit:export:affairs',     '#'),
  (2113, 'AI审核管理',   2005, 2, '', NULL, '', 'F', '0', '0', 'credit:ai:manage',          '#'),

  (2121, '新增学院',     2007, 1, '', NULL, '', 'F', '0', '0', 'credit:college:add',        '#'),
  (2122, '修改学院',     2007, 2, '', NULL, '', 'F', '0', '0', 'credit:college:edit',       '#'),
  (2123, '删除学院',     2007, 3, '', NULL, '', 'F', '0', '0', 'credit:college:remove',     '#'),

  (2131, '新增班级',     2008, 1, '', NULL, '', 'F', '0', '0', 'credit:class:add',          '#'),
  (2132, '修改班级',     2008, 2, '', NULL, '', 'F', '0', '0', 'credit:class:edit',         '#'),
  (2133, '删除班级',     2008, 3, '', NULL, '', 'F', '0', '0', 'credit:class:remove',       '#'),

  (2141, '新增教师',     2009, 1, '', NULL, '', 'F', '0', '0', 'credit:teacher:add',        '#'),
  (2142, '导入教师',     2009, 2, '', NULL, '', 'F', '0', '0', 'credit:teacher:import',     '#'),

  (2151, '导入学生',     2010, 1, '', NULL, '', 'F', '0', '0', 'credit:student:import',     '#'),

  (2161, '新增学期',     2011, 1, '', NULL, '', 'F', '0', '0', 'credit:semester:add',       '#'),
  (2162, '修改学期',     2011, 2, '', NULL, '', 'F', '0', '0', 'credit:semester:edit',      '#'),

  (2171, '新增竞赛',     2012, 1, '', NULL, '', 'F', '0', '0', 'credit:competition:add',    '#'),
  (2172, '修改竞赛',     2012, 2, '', NULL, '', 'F', '0', '0', 'credit:competition:edit',   '#'),
  (2173, '停用竞赛',     2012, 3, '', NULL, '', 'F', '0', '0', 'credit:competition:remove', '#'),
  (2174, '导入竞赛',     2012, 4, '', NULL, '', 'F', '0', '0', 'credit:competition:import', '#'),

  (2181, '若依操作日志', 0,    98, '', NULL, '', 'F', '1', '0', 'system:operlog:list',       '#'),
  (2182, '业务审计日志', 0,    99, '', NULL, '', 'F', '1', '0', 'credit:log:list',           '#');

-- ============================================================
-- 角色-菜单授权映射
-- 注：SYSTEM_ADMIN (role_id=1) 在原系统中隐性配置、侧栏不渲染业务入口，
--     但凭 *:*:* 拥有全量接口访问权限；这里仅挂「首页」使其侧栏逻辑与原版一致。
-- ============================================================
INSERT IGNORE INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES
  -- SYSTEM_ADMIN
  (1, 2000), (1, 2181), (1, 2182),

  -- STUDENT_AFFAIRS_ADMIN
  (2, 2000), (2, 2005), (2, 2006), (2, 2007), (2, 2008), (2, 2009), (2, 2010), (2, 2011), (2, 2012),
  (2, 2112), (2, 2113),
  (2, 2121), (2, 2122), (2, 2123),
  (2, 2131), (2, 2132), (2, 2133),
  (2, 2141), (2, 2142),
  (2, 2151),
  (2, 2161), (2, 2162),
  (2, 2171), (2, 2172), (2, 2173), (2, 2174),

  -- COLLEGE_ADMIN
  (3, 2000), (3, 2003), (3, 2004), (3, 2010), (3, 2111),

  -- TEACHER
  (4, 2000), (4, 2002), (4, 2010), (4, 2151),

  -- STUDENT
  (5, 2000), (5, 2001), (5, 2101), (5, 2102), (5, 2103), (5, 2104);

-- ============================================================
-- 同步存量 user 表数据至 sys_user 与 sys_user_role（零数据丢失）
-- ============================================================
INSERT INTO `sys_user` (`user_id`, `user_name`, `nick_name`, `password`, `status`, `del_flag`, `create_time`, `update_time`)
SELECT
  u.`id`,
  u.`account`,
  u.`name`,
  u.`password_hash`,
  IF(u.`status` = 'DISABLED', '1', '0'),
  '0',
  u.`created_at`,
  u.`updated_at`
FROM `user` u
ON DUPLICATE KEY UPDATE
  `nick_name`   = VALUES(`nick_name`),
  `password`    = VALUES(`password`),
  `status`      = VALUES(`status`),
  `update_time` = VALUES(`update_time`);

INSERT IGNORE INTO `sys_user_role` (`user_id`, `role_id`)
SELECT u.`id`, r.`role_id`
FROM `user` u
INNER JOIN `sys_role` r ON r.`role_key` = u.`role`;
