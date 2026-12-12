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
