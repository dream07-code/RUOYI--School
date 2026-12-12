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
