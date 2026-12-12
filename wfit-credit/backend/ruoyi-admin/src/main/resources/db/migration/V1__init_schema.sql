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
