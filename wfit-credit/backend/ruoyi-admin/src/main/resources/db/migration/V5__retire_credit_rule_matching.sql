-- 停用旧规则，保留历史规则和申报学分供追溯。
UPDATE `credit_rule` SET `status` = 'DISABLED' WHERE `status` = 'ACTIVE';

ALTER TABLE `application`
  MODIFY COLUMN `credit_snapshot` DECIMAL(5,2) NULL DEFAULT NULL COMMENT '历史申报的学分快照';
