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
