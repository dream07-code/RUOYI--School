-- ----------------------------------------------------------------------------
-- WFIT-credit（学分申报）业务库建表与初始数据
--
-- 来源：wfit-credit 子项目自带的 Flyway 迁移 V1~V7（按其原样汇总，便于独立部署时一次性建库）。
-- 说明：
--   1. 本文件只包含 credit 自有业务表（user/student/teacher/college/class/semester/
--      competition/credit_rule/application/audit_record/ai_audit_result），
--      **不含**若依 sys_* 表——统一平台侧这些表已存在，无需重复创建。
--   2. credit 自身的 RBAC 种子（sys_role 1~5、sys_menu 2000~2012）在其 V8 迁移中，
--      与若依 sys_role 1/2 存在主键冲突。阶段一为独立库运行，仍由该子项目的 Flyway 管理；
--      若将来把后端合并进本仓库（阶段二），需要重映射这部分 ID。
--   3. 执行顺序：本文件 → 02_ruoyi_menu.sql（统一平台菜单）
-- ----------------------------------------------------------------------------


-- ======== V1__init_schema.sql ========
-- ============================================================
-- 建表脚本，逐字段对齐 spec/02-database.md §2（其上游为 SPEC.md 7.1）
-- 约定：InnoDB / utf8mb4；主键 BIGINT UNSIGNED 自增；逻辑外键只建普通索引，不建 FOREIGN KEY
-- ============================================================

-- ============================================================
-- 1. User（用户 / 认证表）
-- ============================================================
CREATE TABLE `user` (
  `id`                   BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
  `account`              VARCHAR(64)  NOT NULL COMMENT '登录账号（学生=学号，教师/管理员=工号）',
  `password_hash`        VARCHAR(255) NOT NULL COMMENT '密码哈希（bcrypt）',
  `name`                 VARCHAR(50)  NOT NULL COMMENT '姓名',
  `role`                 ENUM('STUDENT','TEACHER','COLLEGE_ADMIN','STUDENT_AFFAIRS_ADMIN','SYSTEM_ADMIN') NOT NULL COMMENT '角色',
  `status`               ENUM('ACTIVE','DISABLED') NOT NULL DEFAULT 'ACTIVE' COMMENT '启用/停用',
  `must_change_password` TINYINT(1)   NOT NULL DEFAULT 0 COMMENT '是否须强制修改密码（TASK-001 种子账号）',
  `created_at`           DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at`           DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  UNIQUE KEY `uk_user_account` (`account`),
  KEY `idx_user_role` (`role`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户认证表';

-- ============================================================
-- 2. Student（学生档案）
-- ============================================================
CREATE TABLE `student` (
  `id`         BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
  `user_id`    BIGINT UNSIGNED NOT NULL COMMENT 'FK(逻辑) 关联 user',
  `student_no` VARCHAR(32)  NOT NULL COMMENT '学号（登录账号）',
  `college_id` BIGINT UNSIGNED NOT NULL COMMENT 'FK(逻辑) 所属学院（导入锁定）',
  `major`      VARCHAR(100) NOT NULL COMMENT '专业（导入锁定）',
  `class_id`   BIGINT UNSIGNED NOT NULL COMMENT 'FK(逻辑) 所在班级（导入锁定）',
  `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  UNIQUE KEY `uk_student_user` (`user_id`),
  UNIQUE KEY `uk_student_no` (`student_no`),
  KEY `idx_student_college` (`college_id`),
  KEY `idx_student_class` (`class_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='学生档案';

-- ============================================================
-- 3. Teacher（教师档案）
-- ============================================================
CREATE TABLE `teacher` (
  `id`         BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
  `user_id`    BIGINT UNSIGNED NOT NULL COMMENT 'FK(逻辑) 关联 user',
  `teacher_no` VARCHAR(32) NOT NULL COMMENT '工号（登录账号）',
  `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  UNIQUE KEY `uk_teacher_user` (`user_id`),
  UNIQUE KEY `uk_teacher_no` (`teacher_no`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='教师档案';

-- ============================================================
-- 4. College（学院）
-- ============================================================
CREATE TABLE `college` (
  `id`         BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
  `name`       VARCHAR(100) NOT NULL COMMENT '学院名称',
  `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  UNIQUE KEY `uk_college_name` (`name`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='学院';

-- ============================================================
-- 5. Class（班级）
-- ============================================================
CREATE TABLE `class` (
  `id`         BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
  `college_id` BIGINT UNSIGNED NOT NULL COMMENT 'FK(逻辑) 所属学院',
  `name`       VARCHAR(100) NOT NULL COMMENT '班级名称',
  `grade`      VARCHAR(20)  NOT NULL COMMENT '年级（按年级筛选统计）',
  `teacher_id` BIGINT UNSIGNED NULL COMMENT 'FK(逻辑) 班主任（管理关系，可暂缺）',
  `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  KEY `idx_class_college` (`college_id`),
  KEY `idx_class_grade` (`grade`),
  KEY `idx_class_teacher` (`teacher_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='班级';

-- ============================================================
-- 6. Semester（学期）
-- ============================================================
CREATE TABLE `semester` (
  `id`             BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
  `name`           VARCHAR(50) NOT NULL COMMENT '学期名称（手动配置）',
  `start_date`     DATE NOT NULL COMMENT '申报开始时间',
  `end_date`       DATE NOT NULL COMMENT '申报截止时间',
  `channel_status` ENUM('OPEN','CLOSED') NOT NULL DEFAULT 'OPEN' COMMENT '申报通道开/关',
  `status`         ENUM('ACTIVE','LOCKED','ARCHIVED') NOT NULL DEFAULT 'ACTIVE' COMMENT '进行中/已锁定/已归档',
  `created_at`     DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at`     DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  UNIQUE KEY `uk_semester_name` (`name`),
  CONSTRAINT `chk_semester_range` CHECK (`end_date` >= `start_date`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='学期';

-- ============================================================
-- 7. Competition（竞赛目录，源自附件4名单 124 项）
-- ============================================================
CREATE TABLE `competition` (
  `id`         BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
  `name`       VARCHAR(200) NOT NULL COMMENT '竞赛名称（附件4名单规范化）',
  `type`       ENUM('创新创业竞赛','专业学科竞赛') NOT NULL COMMENT '竞赛类型（与 credit_rule.project_type 对齐）',
  `level`      ENUM('A1','A2','A3','B1','B2') NOT NULL COMMENT '竞赛级别（附件4原样）',
  `org`        VARCHAR(200) NULL COMMENT '主办单位（附件4）',
  `is_key`     TINYINT(1) NOT NULL DEFAULT 0 COMMENT '是否全国竞赛排行榜/绩效考核赛事（带*标注）',
  `status`     ENUM('ACTIVE','DISABLED') NOT NULL DEFAULT 'ACTIVE' COMMENT '启用/停用',
  `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  UNIQUE KEY `uk_competition_name` (`name`),
  KEY `idx_competition_type` (`type`),
  KEY `idx_competition_level` (`level`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='竞赛目录';

-- ============================================================
-- 8. CreditRule（学分加分规则，源自附件1；计算口径见 spec/credit-rule.md）
-- ============================================================
CREATE TABLE `credit_rule` (
  `id`             BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
  `project_type`   VARCHAR(50) NOT NULL COMMENT '项目类型（创新创业竞赛/专业学科竞赛等）',
  `level`          VARCHAR(30) NOT NULL COMMENT '比赛级别（国家级/省部级/市厅级/校级等）',
  `award_level`    VARCHAR(30) NOT NULL COMMENT '获奖等级（一等奖/二等奖/三等奖/结项优秀/结项合格等）',
  `credit`         DECIMAL(5,2) NOT NULL COMMENT '基础学分分值',
  `position_mode`  ENUM('NONE','HALF','LINEAR_DECAY') NOT NULL DEFAULT 'NONE' COMMENT '位次计分模式',
  `decay_step`     DECIMAL(4,2) NULL COMMENT '线性递减步长（仅 LINEAR_DECAY 必填）',
  `floor_credit`   DECIMAL(5,2) NULL DEFAULT 0 COMMENT '位次衰减下限（仅 LINEAR_DECAY，不得为负）',
  `effective_from` DATE NOT NULL COMMENT '生效时间（规则时效）',
  `status`         ENUM('ACTIVE','DISABLED') NOT NULL DEFAULT 'ACTIVE' COMMENT '启用/停用（逻辑停用）',
  `created_at`     DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at`     DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  KEY `idx_credit_rule_match` (`project_type`,`level`,`award_level`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='学分加分规则';
-- 注：同组合多条（换版本）允许共存；同一组合仅一条启用由应用层保证（SPEC 7.1 ①）

-- ============================================================
-- 9. Application（申报记录）
-- ============================================================
CREATE TABLE `application` (
  `id`                BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
  `student_id`        BIGINT UNSIGNED NOT NULL COMMENT 'FK(逻辑) 申报学生',
  `semester_id`       BIGINT UNSIGNED NOT NULL COMMENT 'FK(逻辑) 所属学期',
  `competition_type`  VARCHAR(50) NOT NULL COMMENT '竞赛类型（由竞赛名称带出，快照冗余）',
  `competition_name`  VARCHAR(200) NOT NULL COMMENT '竞赛名称（快照）',
  `competition_level` VARCHAR(30) NOT NULL COMMENT '比赛级别',
  `award_level`       VARCHAR(30) NOT NULL COMMENT '获奖等级',
  `position`          VARCHAR(20) NOT NULL DEFAULT '负责人/第一作者' COMMENT '本人位次/身份',
  `award_time`        DATE NOT NULL COMMENT '获奖时间（须在学期申报周期内）',
  `certificate_no`    VARCHAR(100) NULL COMMENT '证书编号（非必填）',
  `attachment_urls`   JSON NOT NULL COMMENT '材料附件地址列表（COS，JPG/PNG/PDF）',
  `credit_snapshot`   DECIMAL(5,2) NOT NULL COMMENT '提交时应得学分快照（见 credit-rule.md）',
  `final_credit`      DECIMAL(5,2) NULL COMMENT '最终认定学分（学生处通过后回填）',
  `state`             ENUM('SUBMITTED','AI_DONE','TEACHER_PENDING','TEACHER_PASSED','REJECTED',
                           'COLLEGE_PENDING','COLLEGE_PASSED','SEMESTER_LOCKED',
                           'STUDENT_AFFAIRS_PENDING','FINAL_APPROVED','FINAL_REJECTED')
                      NOT NULL DEFAULT 'SUBMITTED' COMMENT '申报状态（见 04-state-machine.md）',
  `resubmit_remark`   VARCHAR(500) NULL COMMENT '重提备注说明',
  `created_at`        DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at`        DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  UNIQUE KEY `uk_application_dup` (`student_id`,`certificate_no`) COMMENT '防同一证书重复申报（NULL 行为见 SPEC 7.1）',
  KEY `idx_application_semester_state` (`semester_id`,`state`),
  KEY `idx_application_cert` (`certificate_no`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='申报记录';

-- ============================================================
-- 10. AuditRecord（审核记录）
-- ============================================================
CREATE TABLE `audit_record` (
  `id`                 BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
  `application_id`     BIGINT UNSIGNED NOT NULL COMMENT 'FK(逻辑) 申报记录',
  `auditor_id`         BIGINT UNSIGNED NOT NULL COMMENT 'FK(逻辑) 审核人（user.id）',
  `stage`              ENUM('TEACHER','COLLEGE','STUDENT_AFFAIRS') NOT NULL COMMENT '审核层级',
  `action`             ENUM('PASS','REJECT') NOT NULL COMMENT '通过/驳回',
  `remark`             VARCHAR(500) NULL COMMENT '驳回备注（非必填）',
  `override_target_id` BIGINT UNSIGNED NULL COMMENT '被推翻的审核记录 ID（纠错场景）',
  `created_at`         DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '审核时间',
  KEY `idx_audit_application` (`application_id`),
  KEY `idx_audit_auditor` (`auditor_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='审核记录';

-- ============================================================
-- 11. AIAuditResult（AI 审核结果，永久留存）
-- ============================================================
CREATE TABLE `ai_audit_result` (
  `id`             BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
  `application_id` BIGINT UNSIGNED NOT NULL COMMENT 'FK(逻辑) 申报记录（一对一）',
  `overall`        ENUM('NORMAL','ANOMALY','SYSTEM_ERROR') NOT NULL COMMENT '综合判定（见 SPEC 5.8.1）',
  `dimensions`     JSON NOT NULL COMMENT '各阶段明细：OCR文本、结构化字段、规则校验、AI判定',
  `reasons`        VARCHAR(2000) NULL COMMENT '异常原因说明',
  `raw_payload`    JSON NULL COMMENT 'AI 接口原始返回（留存追溯）',
  `created_at`     DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '审核时间',
  UNIQUE KEY `uk_ai_application` (`application_id`),
  KEY `idx_ai_overall` (`overall`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='AI审核结果';

-- ======== V2__college_admin_and_operation_log.sql ========
-- ============================================================
-- V2：学院管理员归属学院 + 操作日志表 + 竞赛名称长度放宽
-- 上游依据（已回写）：
--   1. SPEC.md 7.1 User / spec/02-database.md §2：user 新增 college_id。
--      原因：COLLEGE_ADMIN 需绑定学院，DataScope 才能解析本院范围；
--      否则 05-permission.md §2 的 COLLEGE 注入条件无数据来源（TASK-008/TASK-010 依赖）。
--   2. SPEC.md 5.5 / spec/03-api.md 2.6：新增 operation_log 承载全量操作日志与规则修改审计
--      （原设计散见于 §8 可追溯性与 TASK-003「规则修改记录审计」，无表承载）。
--   3. SPEC.md 7.1 Competition.name / Application.competition_name：VARCHAR(200) → VARCHAR(500)。
--      原因：附件4 第 69 项「山东省大学生科技节」原文 382 字符，200 会截断原文。
-- ============================================================

-- ============================================================
-- 1. User：学院管理员的学院归属（仅 COLLEGE_ADMIN 使用，其余角色为 NULL）
-- ============================================================
ALTER TABLE `user`
  ADD COLUMN `college_id` BIGINT UNSIGNED NULL
      COMMENT 'FK(逻辑) 所属学院（仅 COLLEGE_ADMIN 使用，TASK-008）' AFTER `role`,
  ADD KEY `idx_user_college` (`college_id`);

-- ============================================================
-- 2. OperationLog：全量操作日志（系统管理员可查；规则/目录变更留痕）
-- ============================================================
CREATE TABLE `operation_log` (
  `id`               BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
  `operator_id`      BIGINT UNSIGNED NULL COMMENT 'FK(逻辑) 操作人 user.id（未登录场景为 NULL）',
  `operator_account` VARCHAR(64)  NULL COMMENT '操作人账号（冗余，便于账号删除后追溯）',
  `role`             VARCHAR(30)  NULL COMMENT '操作时角色',
  `action`           VARCHAR(50)  NOT NULL COMMENT '操作类型（如 COMPETITION_IMPORT / CREDIT_RULE_DISABLE / DATA_SCOPE_DENIED）',
  `target_type`      VARCHAR(50)  NULL COMMENT '目标对象类型（如 COMPETITION / CREDIT_RULE / SEMESTER）',
  `target_id`        BIGINT UNSIGNED NULL COMMENT '目标对象 ID',
  `detail`           VARCHAR(1000) NULL COMMENT '变更明细',
  `ip`               VARCHAR(64)  NULL COMMENT '来源 IP',
  `created_at`       DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '操作时间',
  KEY `idx_log_operator` (`operator_id`),
  KEY `idx_log_action` (`action`),
  KEY `idx_log_created` (`created_at`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='操作日志';

-- ============================================================
-- 3. 竞赛名称长度放宽（附件4 原文最长 382 字符）
-- ============================================================
ALTER TABLE `competition`
  MODIFY COLUMN `name` VARCHAR(500) NOT NULL COMMENT '竞赛名称（附件4名单原文）';

ALTER TABLE `application`
  MODIFY COLUMN `competition_name` VARCHAR(500) NOT NULL COMMENT '竞赛名称（快照）';

-- ======== V3__seed_competition_and_credit_rule.sql ========
-- ============================================================
-- V3：附件4 竞赛目录（124 项）+ 附件1 学分规则（竞赛类）
-- 上游依据：SPEC.md 7.1 Competition/CreditRule、spec/credit-rule.md §5（录入口径唯一权威）、
--           TASK-003「数据入库脚本与人工维护界面双通道」
-- 说明：
--   1. 竞赛名称取附件4 原文（含 * 者 is_key=1，名称去掉 * 号）；级别为附件4 原样 A1~B2。
--   2. 124 项中 12 项归「创新创业竞赛」，其余 112 项归「专业学科竞赛」（SPEC 11 开放问题 #5 口径）。
--   3. 学分规则仅录入竞赛类（创新创业竞赛 / 专业学科竞赛），与 Competition.type 枚举一致；
--      附件1 其余项目类型（训练计划/创业/论文/专利等）待「申报范围」口径确认后再录入
--      （SPEC 11-5、spec/credit-rule.md §6-2）。
--   4. 竞赛团队一律 HALF（负责人满分、队员减半，SPEC 11-2）。
-- 执行方式：Flyway 迁移一次性执行；竞赛名录按 uk_competition_name 加 IGNORE 防重复。
-- ============================================================

-- ============================================================
-- 1. Competition 竞赛目录（附件4 名单 124 项）
-- ============================================================
INSERT IGNORE INTO `competition` (`name`, `type`, `level`, `org`, `is_key`, `status`) VALUES
  ('中国国际大学生创新大赛', '创新创业竞赛', 'A1', '教育部、中央统战部、中央网络安全和信息化委员会办公室、国家发展和改革委员会、工业和信息化部、人力资源和社会保障部、农业农村部、中国科学院、中国工程院、国家知识产权局、国家乡村振兴局、共青团中央、同年确定的承办学校所在地省人民政府', 1, 'ACTIVE'),
  ('“挑战杯”全国大学生课外学术科技作品竞赛', '创新创业竞赛', 'A1', '共青团中央、中国科协、教育部、全国学联', 1, 'ACTIVE'),
  ('“挑战杯”中国大学生创业计划大赛', '创新创业竞赛', 'A1', '共青团中央、中国科协、教育部、全国学联', 1, 'ACTIVE'),
  ('ACM-ICPC国际大学生程序设计竞赛', '专业学科竞赛', 'A2', '美国计算机协会(ACM)', 1, 'ACTIVE'),
  ('世界技能大赛', '专业学科竞赛', 'A2', '世界技能组织', 1, 'ACTIVE'),
  ('iCAN大学生创新创业大赛', '创新创业竞赛', 'A2', '国际iCAN联合会、教育部创新方法教学指导分委员会、全球华人微纳米分子系统学会、北京大学、中国信息协会', 1, 'ACTIVE'),
  ('全国大学生化工实验大赛', '专业学科竞赛', 'A3', '中国化工学会、中国化工教育协会、教育部', 1, 'ACTIVE'),
  ('一带一路暨金砖国家技能发展与技术创新大赛', '专业学科竞赛', 'A2', '金砖国家工商理事会(BRICS BC)、一带一路暨金砖国家技能发展国际联盟(IASDB)、教育部中外人文交流中心等单位', 1, 'ACTIVE'),
  ('全国大学生机械创新设计大赛', '专业学科竞赛', 'A3', '全国大学生机械创新设计大赛组织委员会、教育部高等学校机械基础课程教学指导分委员会', 1, 'ACTIVE'),
  ('全国大学生结构设计竞赛', '专业学科竞赛', 'A3', '中国高等教育学会工程教育专业委员会、高等学校土木工程学科专业指导委员会、中国土木工程学会教育工作委员会、教育部科学技术委员会环境与土木水利学部', 1, 'ACTIVE'),
  ('全国大学生广告艺术大赛', '专业学科竞赛', 'A3', '教育部高等教育司、中国高等教育学会、教育部高等学校新闻传播学类专业教学指导委员会', 1, 'ACTIVE'),
  ('全国大学生智能汽车竞赛', '专业学科竞赛', 'A3', '教育部高等学校自动化专业教学指导分委员会', 1, 'ACTIVE'),
  ('全国大学生电子商务“创新、创意及创业”挑战赛', '创新创业竞赛', 'A3', '中华人民共和国教育部主管、教育部高等学校电子商务类专业教学指导委员会', 1, 'ACTIVE'),
  ('全国大学生物流设计大赛', '专业学科竞赛', 'A3', '教育部高等学校物流管理与工程类专业教学指导委员会、中国物流与采购', 1, 'ACTIVE'),
  ('全国职业院校技能大赛', '专业学科竞赛', 'A3', '教育部发起并牵头，联合国务院有关部门、有关行业、人民团体、学术团体、地方', 1, 'ACTIVE'),
  ('全国大学生机器人大赛-RoboMaster、RoboCon、RoboTac', '专业学科竞赛', 'A3', '共青团中央、全国学联、深圳市人民政府', 1, 'ACTIVE'),
  ('“西门子杯”中国智能制造挑战赛', '专业学科竞赛', 'B2', '中国仿真学会、西门子（中国）有限公司', 1, 'ACTIVE'),
  ('全国大学生化工设计竞赛', '专业学科竞赛', 'A3', '中国化工学会化学工程专业委员会、教育部、中国化工教育协会', 1, 'ACTIVE'),
  ('全国大学生先进成图技术与产品信息建模创新大赛', '专业学科竞赛', 'A3', '教育部高等学校工程图学教学指导委员会、中国图学学会制图技术专业委员会、中国图学学会产品信息建模专业委员会', 1, 'ACTIVE'),
  ('中国大学生计算机设计大赛', '专业学科竞赛', 'A3', '北京语言大学、中国人民大学、华东师范大学、东南大学、厦门大学、山东大学、东北大学等高校、清华大学、北京大学等高校的教师组成的中国大学生计算机设计大赛组织委员会', 1, 'ACTIVE'),
  ('中国大学生服务外包创新创业大赛', '创新创业竞赛', 'A3', '中华人民共和国教育部、中华人民共和国商务部、无锡市人民政府', 1, 'ACTIVE'),
  ('两岸新锐设计竞赛•华灿奖', '专业学科竞赛', 'A3', '中国高等教育学会、中华中山文化交流协会、北京歌华传媒集团有限责任公司', 1, 'ACTIVE'),
  ('中国高校计算机大赛-大数据挑战赛', '专业学科竞赛', 'A3', '教育部高等学校计算机类专业教学指导委员会、教育部高等学校软件工程专业教学指导委员会、教育部高等学校大学计算机课程教学指导委员会、全国高等学校计算机教育研究会', 1, 'ACTIVE'),
  ('中国高校计算机大赛-①大数据挑战赛、②团体程序设计天梯赛、③移动应用创新赛、④网络技术挑战赛、⑤人工智能创意赛', '专业学科竞赛', 'A3', '教育部高等学校计算机类专业教学指导委员会、教育部高等学校软件工程专业教学指导委员会、教育部高等学校大学计算机课程教学指导委员会、全国高等学校计算机教育研究会', 1, 'ACTIVE'),
  ('世界技能大赛中国选拔赛', '专业学科竞赛', 'A3', '中华人民共和国人力资源、社会保障部', 1, 'ACTIVE'),
  ('全国周培源大学生力学竞赛', '专业学科竞赛', 'A3', '教育部高等学校力学教学指导委员会力学基础课程教学指导分委员会、中国力学学会、周培源基金会', 1, 'ACTIVE'),
  ('蓝桥杯全国软件和信息技术专业人才大赛', '专业学科竞赛', 'A3', '工业和信息化部人才交流中心', 1, 'ACTIVE'),
  ('全国大学生金相技能大赛', '专业学科竞赛', 'A3', '教育部高等学校材料类专业教学指导委员会', 1, 'ACTIVE'),
  ('“中国软件杯”大学生软件设计大赛', '专业学科竞赛', 'A3', '工业和信息化部、教育部、江苏省人民政府', 1, 'ACTIVE'),
  ('全国大学生光电设计竞赛', '专业学科竞赛', 'B2', '中国光学学会', 1, 'ACTIVE'),
  ('未来设计师·全国高校数字艺术设计大赛', '专业学科竞赛', 'A3', '工业和信息化部人才交流中心', 1, 'ACTIVE'),
  ('中美青年创客大赛', '专业学科竞赛', 'A3', '中华人民共和国教育部', 1, 'ACTIVE'),
  ('全国大学生地质技能竞赛', '专业学科竞赛', 'A3', '中国地质学会、教育部高等学校地质学专业教学指导委员会、教育部高等学校地质类专业教学指导委员会', 1, 'ACTIVE'),
  ('米兰设计周--中国高校设计学科师生优秀作品展', '专业学科竞赛', 'A3', '中国教育国际交流协会、中国高等教育学会', 1, 'ACTIVE'),
  ('全国大学生集成电路创新创业大赛', '创新创业竞赛', 'A3', '工业和信息化部人才交流中心', 1, 'ACTIVE'),
  ('全国高校商业精英挑战赛-①品牌策划竞赛、②会展专业创新创业实践竞赛、③国际贸易竞赛、④创新创业竞赛、⑤会计与商业管理案例竞赛', '专业学科竞赛', 'A3', '中国国际贸易促进委员会商业行业委员会', 1, 'ACTIVE'),
  ('睿抗机器人开发者大赛（RAICOM）', '专业学科竞赛', 'A3', '工业和信息化部人才交流中心、RoboCom国际公开赛组委会', 1, 'ACTIVE'),
  ('“大唐杯”全国大学生新一代信息通信技术大赛', '专业学科竞赛', 'A3', '工业和信息化部人才交流中心、中国通信企业协会', 1, 'ACTIVE'),
  ('全国大学生物理实验竞赛', '专业学科竞赛', 'A3', '国家级实验教学示范中心联席会物理学科组、全国高等学校实验物理教学研究会、教育部大学物理课程教学指导委员会大学物理实验专项委员会、中国物理学会物理教学委员会', 1, 'ACTIVE'),
  ('中国高校智能机器人创意大赛', '专业学科竞赛', 'A3', '中国高等教育学会、教育部工程图学课程教学指导委员会、中国高校智能机器人创意大赛组委会', 1, 'ACTIVE'),
  ('“21世纪杯”全国英语演讲比赛', '专业学科竞赛', 'A3', '中国日报社', 1, 'ACTIVE'),
  ('“工行杯”全国大学生金融科技创新大赛', '专业学科竞赛', 'A3', '中国工商银行', 1, 'ACTIVE'),
  ('百度之星·程序设计大赛', '专业学科竞赛', 'A3', '百度在线网络技术（北京）有限公司', 1, 'ACTIVE'),
  ('全国大学生水利创新设计大赛', '专业学科竞赛', 'A3', '中国水利教育协会', 1, 'ACTIVE'),
  ('全国大学生化学实验创新设计大赛', '专业学科竞赛', 'A3', '中国化学会、高等学校国家级实验教学示范中心联席会', 1, 'ACTIVE'),
  ('全国大学生艺术展演', '专业学科竞赛', 'A3', '教育部', 1, 'ACTIVE'),
  ('东方设计奖·全国高校创新设计大赛', '专业学科竞赛', 'A3', '国家工业设计研究院(生态设计领域)、中国国际贸易促进委员会商业行业委员会', 0, 'ACTIVE'),
  ('“外教社·词达人杯”全国大学生英语词汇能力大赛', '专业学科竞赛', 'A3', '中国外语战略研究中心、中国外语教材与教法研究中心、上海外语教育出版社', 0, 'ACTIVE'),
  ('外研社俄语朗读大赛', '专业学科竞赛', 'A3', '教育部高等学校大学外语教学指导委员会、教育部高等学校英语专业教学指导分委员会、中国外语与教育研究中心、外语教学与研究出版社', 0, 'ACTIVE'),
  ('“中装杯”全国大学生环境设计大赛', '专业学科竞赛', 'A3', '中国建筑装饰协会学术与教育委员会', 0, 'ACTIVE'),
  ('全国大学生电子设计竞赛', '专业学科竞赛', 'B1', '教育部高等教育司、工业和信息化部人事司', 1, 'ACTIVE'),
  ('中国大学生医学技术技能大赛', '专业学科竞赛', 'A3', '教育部', 1, 'ACTIVE'),
  ('全国大学生节能减排社会实践与科技竞赛', '专业学科竞赛', 'B1', '教育部高等教育司、全国大学生节能减排社会实践与科技竞赛委员会', 1, 'ACTIVE'),
  ('中国大学生工程实践与创新能力大赛', '创新创业竞赛', 'B1', '教育部高等教育司', 1, 'ACTIVE'),
  ('全国大学生创新创业训练计划年会展示', '创新创业竞赛', 'B1', '教育部高等教育司', 1, 'ACTIVE'),
  ('全国大学生生命科学竞赛(CULSC)', '专业学科竞赛', 'B1', '全国大学生生命科学竞赛委员会、高等学校国家级实验教学示范中心联席会、《高校生物学教学研究(电子版)》杂志社', 1, 'ACTIVE'),
  ('山东省高校音乐舞蹈专业师生基本功展演', '专业学科竞赛', 'B1', '山东省教育厅', 0, 'ACTIVE'),
  ('山东省大学生校园艺术节', '专业学科竞赛', 'B1', '山东省教育厅', 0, 'ACTIVE'),
  ('全国健身瑜伽锦标赛', '专业学科竞赛', 'B1', '国家体育总局', 0, 'ACTIVE'),
  ('全国健身瑜伽公开赛', '专业学科竞赛', 'B1', '国家体育总局', 0, 'ACTIVE'),
  ('大学生讲思政课比赛', '专业学科竞赛', 'B1', '教育部高校思政课教学指导委员会', 0, 'ACTIVE'),
  ('山东省职业院校技能大赛', '专业学科竞赛', 'B1', '山东省教育厅、山东省工业和信息化厅、山东省人力资源、社会保障厅、山东省农业农村厅', 0, 'ACTIVE'),
  ('山东省大学生心理学应用技能大赛', '专业学科竞赛', 'B1', '山东省科学技术协会、山东省教育厅、共青团山东省委、山东省发展和改革委员会、山东省工业、信息化厅、山东省人力资源、社会保障厅', 0, 'ACTIVE'),
  ('山东省美术与设计教学基本功大赛', '专业学科竞赛', 'B1', '山东省教育厅', 0, 'ACTIVE'),
  ('山东省大学生软件设计大赛', '专业学科竞赛', 'B1', '山东省教育厅、山东省科学技术协会、山东省工业、信息化厅', 0, 'ACTIVE'),
  ('山东省新媒体艺术大赛', '专业学科竞赛', 'B1', '山东省教育厅、山东省科学技术协会、山东省工业、信息化厅', 0, 'ACTIVE'),
  ('CAR-ASHRAE学生设计竞赛', '专业学科竞赛', 'B1', '中国制冷学会（CAR）、教育部高等学校建筑环境与能源应用工程专业教学指导分委员会、美国供热制冷空调工程师学会（ASHRAE）', 0, 'ACTIVE'),
  ('中国制冷空调行业大学生科技竞赛', '专业学科竞赛', 'B1', '中国制冷空调工业协会、教育部高等学校能源动力类专业教学指导委员会', 0, 'ACTIVE'),
  ('山东省大学生科技节-①山东省大学生节能减排社会实践与科技竞赛、②山东省大学生制冷空调创新设计大赛、③山东省大学生智能制造大赛、④东省大学生乡村环境与能源应用创新设计大赛、⑤山东省大学生生物化学实验技能与创新创业大赛（生物化学实验技能赛道）（创新创业赛道）、⑥山东省大学生化学实验大赛、⑦山东省大学生生物学教学技能大赛、⑧“鲁青园艺杯”山东省大学生智慧园艺创新创业大赛、⑨山东省大学生生物学大赛（实验技能赛道）、⑩山东省大学生化工过程创新设计竞赛、⑪ 山东省大学生昆虫创意作品设计大赛、⑫ 山东省大学生环境设计创新创意大赛、⑬ 山东省大学生数学与数学建模竞赛、⑭ 山东省大学生科普创新设计与展示大赛、⑮ 山东省大学生光电设计科技创新大赛、⑯ 山东省大学生物理创新大赛、⑰ 山东省大学生物理实验大赛、⑱ 山东省大学生创新方法大赛、⑲ 山东省大学生数据分析与创新应用大赛', '专业学科竞赛', 'B1', '山东省教育厅、山东省科学技术协会、共青团山东省委员会、山东省发展和改革委员会、山东省经济和信息化委员会、山东省人力资源、社会保障厅', 0, 'ACTIVE'),
  ('“华文杯”高校生物教育师范生教学技能测试与交流展示活动', '专业学科竞赛', 'B1', '中国教育技术协会微格教学专业委员会', 0, 'ACTIVE'),
  ('中国人居环境设计学年奖', '专业学科竞赛', 'B1', '清华大学、教育部高等学校设计学类专业教学指导委员会', 0, 'ACTIVE'),
  ('全国大学生数学建模竞赛', '专业学科竞赛', 'B2', '中国工业与应用数学学会', 1, 'ACTIVE'),
  ('外研社全国大学生英语系列赛-①英语演讲、②英语辩论、③英语写作、④英语阅读、⑤英语口译、⑥英语笔译', '专业学科竞赛', 'B2', '外语教学与研究出版社', 1, 'ACTIVE'),
  ('全国大学生市场调查与分析大赛', '专业学科竞赛', 'B2', '中国商业统计学会', 1, 'ACTIVE'),
  ('中国机器人大赛暨RoboCup机器人世界杯中国赛', '专业学科竞赛', 'B2', '中国自动化学会', 1, 'ACTIVE'),
  ('全国大学生信息安全竞赛', '专业学科竞赛', 'A3', '中国互联网发展基金会', 1, 'ACTIVE'),
  ('中国大学生机械工程创新创意大赛', '专业学科竞赛', 'B2', '中国机械工程学会', 1, 'ACTIVE'),
  ('中国机器人及人工智能大赛', '专业学科竞赛', 'B2', '中国人工智能学会', 1, 'ACTIVE'),
  ('中国好创意暨全国数字艺术设计大赛', '专业学科竞赛', 'B2', '工信部中国电子视像行业协会、创维集团、全国高等院校计算机基础教育研究会', 1, 'ACTIVE'),
  ('全国三维数字化创新设计大赛', '专业学科竞赛', 'A3', '3D动力、国家制造业信息化培训中心、全国三维数字化技术推广服务与教育培训联盟（3D动力）、光华设计发展基金会', 1, 'ACTIVE'),
  ('“学创杯”全国大学生创业综合摸拟大赛', '创新创业竞赛', 'B2', '高等学校国家级实验教学示范中心联席会经济与管理学科组、中国陶行知研究会', 1, 'ACTIVE'),
  ('全国高校B1M毕业设计创新大赛', '专业学科竞赛', 'B2', '中国土木工程学会建筑市场与招标投标研究分会、广联达科技股份有限公司', 1, 'ACTIVE'),
  ('华为ICT大赛', '专业学科竞赛', 'B2', '华为技术有限公司', 1, 'ACTIVE'),
  ('全国大学生嵌入式芯片与系统设计竞赛', '专业学科竞赛', 'B2', '中国电子学会', 1, 'ACTIVE'),
  ('山东省大学生科技创新大赛', '创新创业竞赛', 'B1', '山东省教育厅', 1, 'ACTIVE'),
  ('中华经典诵写讲大赛', '专业学科竞赛', 'A3', '教育部、国家语委', 1, 'ACTIVE'),
  ('“外教社杯”全国高校学生跨文化能力大赛', '专业学科竞赛', 'B2', '上海外国语大学', 1, 'ACTIVE'),
  ('全国大学生工业设计大赛', '专业学科竞赛', 'B1', '教育部高等教育司、教育部高等学校工业设计专业教学指导分委员会、广东省教育厅、广东省经济和信息化委员会、广东省东莞市人民政府', 1, 'ACTIVE'),
  ('全国大学生计算机系统能力大赛', '专业学科竞赛', 'B2', '全国高等学校计算机教育研究会、系统能力培养研究专家组、教育部高等学校计算机类专业教学指导委员会', 1, 'ACTIVE'),
  ('全国大学生花园设计建造竞赛', '专业学科竞赛', 'B2', '深圳市城市管理和综合执法局、中国风景园林学会风景园林规划设计分会、广东园林学会', 1, 'ACTIVE'),
  ('全国大学生物联网设计竞赛', '专业学科竞赛', 'B2', '全国高等学校计算机教育研究会', 1, 'ACTIVE'),
  ('全国大学生信息安全与对抗技术竞赛', '专业学科竞赛', 'A3', '中国兵工学会、中国兵工学会信息安全与对抗专业委员会', 1, 'ACTIVE'),
  ('全国大学生测绘学科创新创业智能大赛', '创新创业竞赛', 'A3', '中国测绘学会教育工作委员会', 1, 'ACTIVE'),
  ('全国大学生统计建模大赛', '专业学科竞赛', 'A3', '中国统计教育学会、教育部高等学校统计学类专业教学指导委员会、全国应用统计专业学位研究生教育指导委员会', 1, 'ACTIVE'),
  ('全国大学生能源经济学术创意大赛', '专业学科竞赛', 'B2', '中国优选法统筹法与经济数学研究会', 1, 'ACTIVE'),
  ('全国大学生基础医学创新研究暨实验设计论坛（大赛）', '专业学科竞赛', 'B2', '高等学校国家级实验教学示范中心联席会(基础医学组)', 1, 'ACTIVE'),
  ('全国大学生数字媒体科技作品及创意竞赛', '专业学科竞赛', 'B2', '全国大学生数字媒体科技作品竞赛组委会、中国人工智能学会', 1, 'ACTIVE'),
  ('全国本科院校税收风险管控案例大赛', '专业学科竞赛', 'B2', '中国注册税务师协会', 1, 'ACTIVE'),
  ('全国企业竞争模拟大赛', '专业学科竞赛', 'A3', '中国管理现代化研究会决策模拟专业委员会', 1, 'ACTIVE'),
  ('全国高等院校数智化企业经营沙盘大赛', '专业学科竞赛', 'B2', '中国商业联合会、新道科技股份有限公司', 1, 'ACTIVE'),
  ('全国数字建筑创新应用大赛', '专业学科竞赛', 'B2', '中国建设教育协会', 1, 'ACTIVE'),
  ('全球校园人工智能算法精英大赛', '专业学科竞赛', 'B2', '江苏省人工智能学会', 1, 'ACTIVE'),
  ('国际大学生智能农业装备创新大赛', '专业学科竞赛', 'B2', '国际农业和生物系统工程委员会(CIGR)、中国农业机械学会、中国农业工程学会、省部共建现代农业装备与技术协同创新中心、农业工程大学国际联盟', 1, 'ACTIVE'),
  ('“科云杯”全国大学生财会职业能力大赛', '专业学科竞赛', 'B2', '中国商业会计学会', 1, 'ACTIVE'),
  ('码蹄杯全国职业院校程序设计大赛', '专业学科竞赛', 'B2', '全国高等学校计算机教育研究会', 1, 'ACTIVE'),
  ('山东省师范类高校学生从业技能大赛', '专业学科竞赛', 'B1', '山东省教育厅', 1, 'ACTIVE'),
  ('孔雀奖全国高等艺术院校声乐大赛', '专业学科竞赛', 'B2', '中国声乐家协会、孔雀杯展演组委会', 1, 'ACTIVE'),
  ('齐越朗诵艺术节暨全国大学生朗诵大会', '专业学科竞赛', 'B2', '国家语言文字推广基地(中国传媒大学)、中国高等院校影视学会', 1, 'ACTIVE'),
  ('“色彩中华”中国百家金陵画展', '专业学科竞赛', 'B2', '中国美术家协会、中共江苏省委宣传部、江苏省文化厅、江苏省文学艺术界联合会', 1, 'ACTIVE'),
  ('全国“桃李杯”舞蹈教育教学成果展示活动', '专业学科竞赛', 'A3', '文化和旅游部', 1, 'ACTIVE'),
  ('中国大学生广告艺术节学院奖', '专业学科竞赛', 'B2', '中国广告协会', 1, 'ACTIVE'),
  ('中国国际室内设计双年展', '专业学科竞赛', 'B2', '中国室内装饰协会', 1, 'ACTIVE'),
  ('全国美术作品展入选作品', '专业学科竞赛', 'B2', '上海市文化和旅游局、上海市文学艺术界联合会、上海市美术家协会', 1, 'ACTIVE'),
  ('全国大学生语言文字能力大赛', '专业学科竞赛', 'B2', '中国语文报刊协会读写教学分会', 0, 'ACTIVE'),
  ('全国青少年民族器乐教育教学成果展示', '专业学科竞赛', 'B2', '文化和旅游部、中国民族管弦乐协会', 0, 'ACTIVE'),
  ('中国大学生田径锦标赛', '专业学科竞赛', 'B2', '中国大学生体育协会、中国田径协会', 0, 'ACTIVE'),
  ('山东省体育教育专业学生基本功大赛', '专业学科竞赛', 'B1', '山东省教育厅', 0, 'ACTIVE'),
  ('山东省高校体育教师基本功大赛', '专业学科竞赛', 'B1', '山东省教育厅', 0, 'ACTIVE'),
  ('全国大学生数学竞赛', '专业学科竞赛', 'B2', '中国数学会', 0, 'ACTIVE'),
  ('“学宪法 讲宪法”演讲比赛、知识竞赛', '专业学科竞赛', 'B1', '教育部办公厅', 0, 'ACTIVE'),
  ('全国高等学校民航服务技能大赛', '专业学科竞赛', 'B2', '高校毕业生就业协会', 0, 'ACTIVE'),
  ('全国高校计算机能力挑战赛', '专业学科竞赛', 'B2', '全国高等院校计算机基础教育研究会', 0, 'ACTIVE'),
  ('全国高校经济决策虚仿实验大赛', '专业学科竞赛', 'B2', '中国商业经济学会', 0, 'ACTIVE'),
  ('全国大学生化学实验大赛', '专业学科竞赛', 'B2', '中国化学会、高等学校国家级实验教学示范中心联席会', 0, 'ACTIVE');

-- ============================================================
-- 2. CreditRule 学分规则（附件1 竞赛类，18 条）
-- ============================================================
INSERT INTO `credit_rule`
  (`project_type`, `level`, `award_level`, `credit`, `position_mode`, `decay_step`, `floor_credit`, `effective_from`, `status`)
VALUES
  ('创新创业竞赛', '国家级', '一等奖', 6, 'HALF', NULL, 0, '2024-06-01', 'ACTIVE'),
  ('创新创业竞赛', '国家级', '二等奖', 5.5, 'HALF', NULL, 0, '2024-06-01', 'ACTIVE'),
  ('创新创业竞赛', '国家级', '三等奖', 5, 'HALF', NULL, 0, '2024-06-01', 'ACTIVE'),
  ('创新创业竞赛', '省部级', '一等奖', 4.5, 'HALF', NULL, 0, '2024-06-01', 'ACTIVE'),
  ('创新创业竞赛', '省部级', '二等奖', 4, 'HALF', NULL, 0, '2024-06-01', 'ACTIVE'),
  ('创新创业竞赛', '省部级', '三等奖', 3.5, 'HALF', NULL, 0, '2024-06-01', 'ACTIVE'),
  ('创新创业竞赛', '市厅级', '一等奖', 3, 'HALF', NULL, 0, '2024-06-01', 'ACTIVE'),
  ('创新创业竞赛', '市厅级', '二等奖', 2.5, 'HALF', NULL, 0, '2024-06-01', 'ACTIVE'),
  ('创新创业竞赛', '市厅级', '三等奖', 2, 'HALF', NULL, 0, '2024-06-01', 'ACTIVE'),
  ('创新创业竞赛', '校级', '一等奖', 1.5, 'HALF', NULL, 0, '2024-06-01', 'ACTIVE'),
  ('创新创业竞赛', '校级', '二等奖', 1, 'HALF', NULL, 0, '2024-06-01', 'ACTIVE'),
  ('创新创业竞赛', '校级', '三等奖', 0.5, 'HALF', NULL, 0, '2024-06-01', 'ACTIVE'),
  ('专业学科竞赛', '国家级', '一等奖', 6, 'HALF', NULL, 0, '2024-06-01', 'ACTIVE'),
  ('专业学科竞赛', '国家级', '二等奖', 5, 'HALF', NULL, 0, '2024-06-01', 'ACTIVE'),
  ('专业学科竞赛', '国家级', '三等奖', 4, 'HALF', NULL, 0, '2024-06-01', 'ACTIVE'),
  ('专业学科竞赛', '省部级', '一等奖', 3, 'HALF', NULL, 0, '2024-06-01', 'ACTIVE'),
  ('专业学科竞赛', '省部级', '二等奖', 2, 'HALF', NULL, 0, '2024-06-01', 'ACTIVE'),
  ('专业学科竞赛', '省部级', '三等奖', 1, 'HALF', NULL, 0, '2024-06-01', 'ACTIVE');

-- ======== V4__application_logical_delete.sql ========
-- ============================================================
-- V4：申报记录改为逻辑删除
-- 上游依据（已回写 spec/01-architecture.md 决策 8、spec/03-api.md 2.3）：
--   学生「撤销/删除」原为物理删除。SPEC 8 要求 AI 审核结果永久留存、支持追溯
--   （SPEC.md 344/513），而 TASK-006 上线后删除一条 AI_DONE / TEACHER_PENDING 记录
--   会连带孤儿化 ai_audit_result 与 audit_record，与可追溯性冲突。
--   决策 8 的原文即「申报的删除为逻辑删除」，此前实现偏离，此处对齐规格。
-- ============================================================

-- ------------------------------------------------------------
-- 1. 逻辑删除标记（MyBatis-Plus @TableLogic 默认口径：0 正常 / 1 已删除）
-- ------------------------------------------------------------
ALTER TABLE `application`
  ADD COLUMN `deleted` TINYINT(1) NOT NULL DEFAULT 0
      COMMENT '逻辑删除：0 正常 / 1 学生已撤销（SPEC 8 留痕）' AFTER `state`;

-- ------------------------------------------------------------
-- 2. 防重唯一索引改为只约束「未撤销」的行
--    原口径 UNIQUE(student_id, certificate_no) 在引入逻辑删除后会永久占用证书号，
--    学生撤销后无法用同一证书重新申报。改用函数索引（MySQL 8.0.13+）：
--    已撤销行的键值为 NULL，而 MySQL 唯一索引允许 NULL 重复，于是
--      · 正常行之间照旧防重（40901）
--      · 同一证书可被反复撤销
--      · 撤销后同证书可重新申报
-- ------------------------------------------------------------
ALTER TABLE `application`
  DROP INDEX `uk_application_dup`,
  ADD UNIQUE KEY `uk_application_dup` (`student_id`, (IF(`deleted` = 0, `certificate_no`, NULL)))
      COMMENT '防同一证书重复申报；已撤销行不占用证书号（SPEC 7.1）';

-- ======== V5__retire_credit_rule_matching.sql ========
-- 停用旧规则，保留历史规则和申报学分供追溯。
UPDATE `credit_rule` SET `status` = 'DISABLED' WHERE `status` = 'ACTIVE';

ALTER TABLE `application`
  MODIFY COLUMN `credit_snapshot` DECIMAL(5,2) NULL DEFAULT NULL COMMENT '历史申报的学分快照';

-- ======== V6__import_april_2026_credit_rules.sql ========
-- 附件1《潍坊理工学院创新创业实践学分认定标准（2026年4月修订）》Sheet1 第 3–29 行。
CREATE TABLE `application_credit_rule` (
  `rule_group` VARCHAR(24) NOT NULL,
  `level`      VARCHAR(30) NOT NULL,
  `award_level` VARCHAR(30) NOT NULL,
  `base_credit` DECIMAL(5,2) NOT NULL,
  PRIMARY KEY (`rule_group`, `level`, `award_level`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='现行申报学分规则';

INSERT INTO `application_credit_rule` (`rule_group`, `level`, `award_level`, `base_credit`) VALUES
  ('TRAINING', '国家级', '结项优秀', 3.00),
  ('TRAINING', '国家级', '结项合格', 2.50),
  ('TRAINING', '省部级', '结项优秀', 2.00),
  ('TRAINING', '省部级', '结项合格', 1.50),
  ('TRAINING', '校级', '结项优秀', 1.00),
  ('TRAINING', '校级', '结项合格', 0.50),
  ('DESIGNATED_COMPETITION', '国家级', '一等奖', 6.00),
  ('DESIGNATED_COMPETITION', '国家级', '二等奖', 5.50),
  ('DESIGNATED_COMPETITION', '国家级', '三等奖', 5.00),
  ('DESIGNATED_COMPETITION', '省部级', '一等奖', 4.50),
  ('DESIGNATED_COMPETITION', '省部级', '二等奖', 4.00),
  ('DESIGNATED_COMPETITION', '省部级', '三等奖', 3.50),
  ('DESIGNATED_COMPETITION', '校级', '一等奖', 2.00),
  ('DESIGNATED_COMPETITION', '校级', '二等奖', 1.50),
  ('DESIGNATED_COMPETITION', '校级', '三等奖', 1.00),
  ('OTHER_COMPETITION', '国家级', '一等奖', 5.00),
  ('OTHER_COMPETITION', '国家级', '二等奖', 4.50),
  ('OTHER_COMPETITION', '国家级', '三等奖', 4.00),
  ('OTHER_COMPETITION', '省部级', '一等奖', 3.50),
  ('OTHER_COMPETITION', '省部级', '二等奖', 3.00),
  ('OTHER_COMPETITION', '省部级', '三等奖', 2.50),
  ('OTHER_COMPETITION', '市厅级', '一等奖', 2.00),
  ('OTHER_COMPETITION', '市厅级', '二等奖', 1.50),
  ('OTHER_COMPETITION', '市厅级', '三等奖', 1.00),
  ('OTHER_COMPETITION', '校级', '一等奖', 1.20),
  ('OTHER_COMPETITION', '校级', '二等奖', 0.80),
  ('OTHER_COMPETITION', '校级', '三等奖', 0.50);

ALTER TABLE `application`
  ADD COLUMN `credit_rule_group` VARCHAR(24) NULL COMMENT '申报匹配的现行规则组',
  ADD COLUMN `competition_edition` VARCHAR(30) NULL COMMENT '赛事届次或赛季年度',
  ADD KEY `idx_application_student_state` (`student_id`, `state`),
  MODIFY COLUMN `credit_snapshot` DECIMAL(5,2) NULL DEFAULT NULL COMMENT '申报单项预计学分';

-- 修订名单第 4 项为旧目录中缺少的指定赛事。
ALTER TABLE `competition`
  MODIFY COLUMN `level` ENUM('A1','A2','A3','B1','B2','A+') NOT NULL COMMENT '竞赛目录级别';

INSERT INTO `competition` (`name`, `type`, `level`, `org`, `is_key`, `status`)
VALUES ('全国大学生职业规划大赛', '创新创业竞赛', 'A+', '教育部', 1, 'ACTIVE')
ON DUPLICATE KEY UPDATE `id` = `id`;

-- ======== V7__add_student_credit_grants.sql ========
CREATE TABLE credit_grant_batch (
    id CHAR(36) CHARACTER SET ascii PRIMARY KEY,
    semester_id BIGINT UNSIGNED NOT NULL,
    operator_id BIGINT UNSIGNED NOT NULL,
    preview_rows JSON NOT NULL,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    confirmed_at DATETIME NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE student_credit_grant (
    id BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
    batch_id CHAR(36) CHARACTER SET ascii NOT NULL,
    student_id BIGINT UNSIGNED NOT NULL,
    semester_id BIGINT UNSIGNED NOT NULL,
    credit DECIMAL(9,2) NOT NULL,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    UNIQUE KEY uk_credit_grant_batch_student (batch_id, student_id),
    KEY idx_credit_grant_student_semester (student_id, semester_id),
    KEY idx_credit_grant_semester (semester_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
