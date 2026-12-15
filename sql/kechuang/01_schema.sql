-- =============================================================================
-- 科创中枢（ruoyi-kechuang）数据库表结构初始化脚本
-- 说明：完整保留原科创中枢 V1~V20 全部表结构与初始方向数据，表结构未作任何修改。
-- 请在导入若依基础库脚本（sql/ry_*.sql、sql/quartz.sql）之后执行本脚本。
-- =============================================================================

-- ---------------------------- V1__create_auth_member_tables.sql ----------------------------
CREATE TABLE direction (
    id BIGINT NOT NULL AUTO_INCREMENT,
    code VARCHAR(64) NOT NULL,
    name VARCHAR(128) NOT NULL,
    enabled BOOLEAN NOT NULL DEFAULT TRUE,
    created_at DATETIME(6) NOT NULL,
    updated_at DATETIME(6) NOT NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uk_direction_code (code),
    UNIQUE KEY uk_direction_name (name)
);

CREATE TABLE member (
    id BIGINT NOT NULL AUTO_INCREMENT,
    student_no VARCHAR(64) NOT NULL,
    direction_id BIGINT NOT NULL,
    name VARCHAR(128) NOT NULL,
    major VARCHAR(128) NULL,
    class_name VARCHAR(128) NULL,
    grade INT NULL,
    contact VARCHAR(128) NULL,
    membership_status VARCHAR(32) NOT NULL DEFAULT 'ACTIVE',
    joined_at DATETIME(6) NOT NULL,
    membership_started_at DATETIME(6) NOT NULL,
    removed_at DATETIME(6) NULL,
    removal_reason VARCHAR(1000) NULL,
    version BIGINT NOT NULL DEFAULT 1,
    created_at DATETIME(6) NOT NULL,
    updated_at DATETIME(6) NOT NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uk_member_student_no (student_no),
    KEY idx_member_direction_status (direction_id, membership_status),
    CONSTRAINT fk_member_direction FOREIGN KEY (direction_id) REFERENCES direction (id),
    CONSTRAINT ck_member_status CHECK (membership_status IN ('ACTIVE', 'REMOVED')),
    CONSTRAINT ck_member_version CHECK (version >= 1)
);

CREATE TABLE app_user (
    id BIGINT NOT NULL AUTO_INCREMENT,
    member_id BIGINT NULL,
    account VARCHAR(128) NOT NULL,
    password_hash VARCHAR(255) NOT NULL,
    role VARCHAR(32) NOT NULL,
    must_change_password BOOLEAN NOT NULL DEFAULT TRUE,
    status VARCHAR(32) NOT NULL DEFAULT 'ENABLED',
    display_name VARCHAR(128) NOT NULL,
    auth_revision BIGINT NOT NULL DEFAULT 1,
    last_login_at DATETIME(6) NULL,
    version BIGINT NOT NULL DEFAULT 1,
    created_at DATETIME(6) NOT NULL,
    updated_at DATETIME(6) NOT NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uk_app_user_account (account),
    UNIQUE KEY uk_app_user_member (member_id),
    CONSTRAINT fk_app_user_member FOREIGN KEY (member_id) REFERENCES member (id),
    CONSTRAINT ck_user_role CHECK (role IN ('COLLEGE_ADMIN', 'DIRECTION_LEADER', 'STUDENT')),
    CONSTRAINT ck_user_identity CHECK ((role = 'COLLEGE_ADMIN' AND member_id IS NULL) OR (role <> 'COLLEGE_ADMIN' AND member_id IS NOT NULL)),
    CONSTRAINT ck_user_status CHECK (status IN ('ENABLED', 'DISABLED')),
    CONSTRAINT ck_user_revisions CHECK (version >= 1 AND auth_revision >= 1)
);

CREATE TABLE leader_direction_scope (
    user_id BIGINT NOT NULL,
    direction_id BIGINT NOT NULL,
    granted_at DATETIME(6) NOT NULL,
    granted_by BIGINT NULL,
    PRIMARY KEY (user_id, direction_id),
    CONSTRAINT fk_scope_user FOREIGN KEY (user_id) REFERENCES app_user (id),
    CONSTRAINT fk_scope_direction FOREIGN KEY (direction_id) REFERENCES direction (id),
    CONSTRAINT fk_scope_granted_by FOREIGN KEY (granted_by) REFERENCES app_user (id)
);

CREATE TABLE auth_session (
    id BIGINT NOT NULL AUTO_INCREMENT,
    user_id BIGINT NOT NULL,
    access_token_hash BINARY(32) NOT NULL,
    refresh_token_hash BINARY(32) NULL,
    refresh_family_id CHAR(36) NULL,
    session_type VARCHAR(32) NOT NULL,
    auth_revision BIGINT NOT NULL,
    access_expires_at DATETIME(6) NOT NULL,
    refresh_expires_at DATETIME(6) NULL,
    rotated_at DATETIME(6) NULL,
    revoked_at DATETIME(6) NULL,
    revoke_reason VARCHAR(255) NULL,
    created_at DATETIME(6) NOT NULL,
    last_used_at DATETIME(6) NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uk_session_access_hash (access_token_hash),
    UNIQUE KEY uk_session_refresh_hash (refresh_token_hash),
    KEY idx_session_user_status (user_id, revoked_at, access_expires_at),
    KEY idx_session_refresh_family (refresh_family_id),
    CONSTRAINT fk_session_user FOREIGN KEY (user_id) REFERENCES app_user (id),
    CONSTRAINT ck_session_type CHECK (session_type IN ('NORMAL', 'PASSWORD_CHANGE')),
    CONSTRAINT ck_session_refresh CHECK ((session_type = 'PASSWORD_CHANGE' AND refresh_token_hash IS NULL AND refresh_family_id IS NULL AND refresh_expires_at IS NULL) OR (session_type = 'NORMAL' AND refresh_token_hash IS NOT NULL AND refresh_family_id IS NOT NULL AND refresh_expires_at IS NOT NULL))
);

CREATE TABLE api_idempotency (
    id BIGINT NOT NULL AUTO_INCREMENT,
    actor_user_id BIGINT NOT NULL,
    http_method VARCHAR(16) NOT NULL,
    normalized_path VARCHAR(512) NOT NULL,
    idempotency_key CHAR(36) NOT NULL,
    request_digest BINARY(32) NOT NULL,
    response_status INT NULL,
    response_body JSON NULL,
    resource_id BIGINT NULL,
    created_at DATETIME(6) NOT NULL,
    expires_at DATETIME(6) NOT NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uk_idempotency_request (actor_user_id, http_method, normalized_path, idempotency_key),
    CONSTRAINT fk_idempotency_user FOREIGN KEY (actor_user_id) REFERENCES app_user (id)
);

CREATE TABLE audit_log (
    id BIGINT NOT NULL AUTO_INCREMENT,
    actor_user_id BIGINT NULL,
    action VARCHAR(128) NOT NULL,
    resource_type VARCHAR(64) NOT NULL,
    resource_id BIGINT NULL,
    reason VARCHAR(1000) NULL,
    detail JSON NULL,
    summary VARCHAR(1000) NOT NULL,
    result VARCHAR(32) NOT NULL,
    occurred_at DATETIME(6) NOT NULL,
    PRIMARY KEY (id),
    KEY idx_audit_occurred (occurred_at),
    KEY idx_audit_resource (resource_type, resource_id),
    CONSTRAINT fk_audit_user FOREIGN KEY (actor_user_id) REFERENCES app_user (id)
);

-- ---------------------------- V2__seed_directions.sql ----------------------------
INSERT INTO direction (code, name, enabled, created_at, updated_at) VALUES
('AI_FULLSTACK', 'AI 全栈', TRUE, UTC_TIMESTAMP(6), UTC_TIMESTAMP(6)),
('HARMONY_OS', '鸿蒙', TRUE, UTC_TIMESTAMP(6), UTC_TIMESTAMP(6)),
('CYBER_SECURITY', '网络安全', TRUE, UTC_TIMESTAMP(6), UTC_TIMESTAMP(6)),
('CPP', 'C++', TRUE, UTC_TIMESTAMP(6), UTC_TIMESTAMP(6)),
('BIG_DATA', '大数据', TRUE, UTC_TIMESTAMP(6), UTC_TIMESTAMP(6)),
('ARTIFICIAL_INTELLIGENCE', '人工智能', TRUE, UTC_TIMESTAMP(6), UTC_TIMESTAMP(6)),
('PROJECT_DESIGN', '项目创意设计', TRUE, UTC_TIMESTAMP(6), UTC_TIMESTAMP(6));

-- ---------------------------- V3__create_bootstrap_lock.sql ----------------------------
CREATE TABLE bootstrap_lock (
    lock_name VARCHAR(64) NOT NULL,
    created_at DATETIME(6) NOT NULL,
    PRIMARY KEY (lock_name)
);

INSERT INTO bootstrap_lock (lock_name, created_at) VALUES ('ADMIN_BOOTSTRAP', UTC_TIMESTAMP(6));

-- ---------------------------- V4__create_report_scoring_points_tables.sql ----------------------------
CREATE TABLE report (
 id BIGINT NOT NULL AUTO_INCREMENT, member_id BIGINT NOT NULL, direction_id BIGINT NOT NULL,
 report_type VARCHAR(16) NOT NULL, report_date DATE NULL, week_start DATE NULL, week_end DATE NULL,
 status VARCHAR(16) NOT NULL, current_version BIGINT NOT NULL DEFAULT 1, first_submitted_at DATETIME(6) NULL,
 score_status VARCHAR(32) NOT NULL DEFAULT 'NOT_REQUESTED', final_score INT NULL, score_reason VARCHAR(1000) NULL,
 awarded_points INT NOT NULL DEFAULT 0, editable_until DATETIME(6) NULL, rubric_version VARCHAR(64) NULL,
 created_at DATETIME(6) NOT NULL, updated_at DATETIME(6) NOT NULL, PRIMARY KEY(id),
 UNIQUE KEY uk_report_daily (member_id, report_type, report_date), UNIQUE KEY uk_report_weekly (member_id, report_type, week_start),
 KEY idx_report_scope (direction_id,status,report_type), CONSTRAINT fk_report_member FOREIGN KEY(member_id) REFERENCES member(id), CONSTRAINT fk_report_direction FOREIGN KEY(direction_id) REFERENCES direction(id),
 CONSTRAINT ck_report_type CHECK(report_type IN ('DAILY','WEEKLY')), CONSTRAINT ck_report_status CHECK(status IN ('DRAFT','SUBMITTED')),
 CONSTRAINT ck_score_status CHECK(score_status IN ('NOT_REQUESTED','QUEUED','PROCESSING','SCORED','RETRYING','REVIEW_REQUIRED','MANUAL','STALE')),
 CONSTRAINT ck_report_score CHECK(final_score IS NULL OR final_score BETWEEN 1 AND 3)
);
CREATE TABLE report_version (
 id BIGINT NOT NULL AUTO_INCREMENT, report_id BIGINT NOT NULL, version BIGINT NOT NULL, content_json JSON NOT NULL,
 content_hash BINARY(32) NOT NULL, edited_by BIGINT NOT NULL, created_at DATETIME(6) NOT NULL, is_current BOOLEAN NOT NULL DEFAULT TRUE,
 PRIMARY KEY(id), UNIQUE KEY uk_report_version(report_id,version), CONSTRAINT fk_report_version_report FOREIGN KEY(report_id) REFERENCES report(id), CONSTRAINT fk_report_version_user FOREIGN KEY(edited_by) REFERENCES app_user(id)
);
CREATE TABLE report_scoring_task (
 id BIGINT NOT NULL AUTO_INCREMENT, report_id BIGINT NOT NULL, report_version_id BIGINT NOT NULL, status VARCHAR(32) NOT NULL,
 provider VARCHAR(64) NULL, model VARCHAR(128) NULL, rubric_version VARCHAR(64) NULL, attempt INT NOT NULL DEFAULT 0,
 score INT NULL, reason VARCHAR(1000) NULL, safe_error_code VARCHAR(64) NULL, next_retry_at DATETIME(6) NULL,
 started_at DATETIME(6) NULL, finished_at DATETIME(6) NULL, created_at DATETIME(6) NOT NULL, updated_at DATETIME(6) NOT NULL,
 PRIMARY KEY(id), UNIQUE KEY uk_scoring_active(report_version_id), KEY idx_scoring_claim(status,next_retry_at), CONSTRAINT fk_scoring_report FOREIGN KEY(report_id) REFERENCES report(id), CONSTRAINT fk_scoring_version FOREIGN KEY(report_version_id) REFERENCES report_version(id), CONSTRAINT ck_scoring_status CHECK(status IN ('QUEUED','PROCESSING','SCORED','RETRYING','REVIEW_REQUIRED','FAILED','STALE'))
);
CREATE TABLE point_ledger (
 id BIGINT NOT NULL AUTO_INCREMENT, member_id BIGINT NOT NULL, report_id BIGINT NULL, report_version_id BIGINT NULL, delta INT NOT NULL,
 source VARCHAR(32) NOT NULL, business_effective_at DATETIME(6) NOT NULL, recorded_at DATETIME(6) NOT NULL, rule_version VARCHAR(64) NULL, event_key VARCHAR(255) NOT NULL,
 PRIMARY KEY(id), UNIQUE KEY uk_point_event(event_key), KEY idx_points_member_effective(member_id,business_effective_at), CONSTRAINT fk_points_member FOREIGN KEY(member_id) REFERENCES member(id), CONSTRAINT fk_points_report FOREIGN KEY(report_id) REFERENCES report(id), CONSTRAINT fk_points_version FOREIGN KEY(report_version_id) REFERENCES report_version(id), CONSTRAINT ck_points_source CHECK(source IN ('SUBMISSION_BASE','AI_ADJUSTMENT','MANUAL_ADJUSTMENT','REVERSAL'))
);
CREATE TABLE report_review (
 id BIGINT NOT NULL AUTO_INCREMENT, report_id BIGINT NOT NULL, report_version_id BIGINT NOT NULL, status VARCHAR(32) NOT NULL,
 original_score INT NULL, resolved_score INT NULL, reason VARCHAR(1000) NULL, resolved_by BIGINT NULL, version BIGINT NOT NULL DEFAULT 1, created_at DATETIME(6) NOT NULL, resolved_at DATETIME(6) NULL,
 PRIMARY KEY(id), UNIQUE KEY uk_report_review_version(report_version_id), CONSTRAINT fk_review_report FOREIGN KEY(report_id) REFERENCES report(id), CONSTRAINT fk_review_version FOREIGN KEY(report_version_id) REFERENCES report_version(id), CONSTRAINT fk_review_user FOREIGN KEY(resolved_by) REFERENCES app_user(id), CONSTRAINT ck_review_status CHECK(status IN ('PENDING','RESOLVED','STALE'))
);

-- ---------------------------- V5__add_membership_activity_indexes.sql ----------------------------
CREATE INDEX idx_report_member_activity
  ON report(member_id, report_type, status, first_submitted_at);

CREATE INDEX idx_member_auto_removal
  ON member(membership_status, membership_started_at);

-- ---------------------------- V6__create_assessment_system.sql ----------------------------
CREATE TABLE assessment (
  id BIGINT NOT NULL AUTO_INCREMENT,
  title VARCHAR(120) NOT NULL,
  description TEXT NOT NULL,
  direction_id BIGINT NOT NULL,
  status VARCHAR(16) NOT NULL DEFAULT 'DRAFT',
  start_at DATETIME(6) NOT NULL,
  end_at DATETIME(6) NOT NULL,
  allowed_languages JSON NOT NULL,
  version BIGINT NOT NULL DEFAULT 1,
  created_by BIGINT NOT NULL,
  created_at DATETIME(6) NOT NULL,
  updated_at DATETIME(6) NOT NULL,
  PRIMARY KEY(id),
  KEY idx_assessment_status_time(status,start_at,end_at),
  CONSTRAINT fk_assessment_direction FOREIGN KEY(direction_id) REFERENCES direction(id),
  CONSTRAINT fk_assessment_creator FOREIGN KEY(created_by) REFERENCES app_user(id),
  CONSTRAINT ck_assessment_status CHECK(status IN ('DRAFT','PUBLISHED','CLOSED','ARCHIVED')),
  CONSTRAINT ck_assessment_window CHECK(end_at > start_at)
);

CREATE TABLE assessment_problem (
  id BIGINT NOT NULL AUTO_INCREMENT,
  title VARCHAR(120) NOT NULL,
  summary VARCHAR(300) NOT NULL,
  description TEXT NOT NULL,
  input_format TEXT NOT NULL,
  output_format TEXT NOT NULL,
  examples JSON NOT NULL,
  difficulty VARCHAR(16) NOT NULL,
  tags JSON NOT NULL,
  time_limit_ms INT NOT NULL,
  memory_limit_kb INT NOT NULL,
  allowed_languages JSON NOT NULL,
  test_data_locator VARCHAR(512) NULL,
  status VARCHAR(16) NOT NULL DEFAULT 'DRAFT',
  version BIGINT NOT NULL DEFAULT 1,
  created_by BIGINT NOT NULL,
  created_at DATETIME(6) NOT NULL,
  updated_at DATETIME(6) NOT NULL,
  PRIMARY KEY(id),
  KEY idx_assessment_problem_status(status,difficulty),
  CONSTRAINT fk_assessment_problem_creator FOREIGN KEY(created_by) REFERENCES app_user(id),
  CONSTRAINT ck_assessment_problem_status CHECK(status IN ('DRAFT','PUBLISHED','RETIRED')),
  CONSTRAINT ck_assessment_problem_difficulty CHECK(difficulty IN ('EASY','MEDIUM','HARD')),
  CONSTRAINT ck_assessment_problem_time CHECK(time_limit_ms BETWEEN 100 AND 30000),
  CONSTRAINT ck_assessment_problem_memory CHECK(memory_limit_kb BETWEEN 1024 AND 1048576)
);

CREATE TABLE assessment_problem_link (
  assessment_id BIGINT NOT NULL,
  problem_id BIGINT NOT NULL,
  position INT NOT NULL,
  PRIMARY KEY(assessment_id,problem_id),
  UNIQUE KEY uk_assessment_problem_position(assessment_id,position),
  CONSTRAINT fk_assessment_link_assessment FOREIGN KEY(assessment_id) REFERENCES assessment(id),
  CONSTRAINT fk_assessment_link_problem FOREIGN KEY(problem_id) REFERENCES assessment_problem(id)
);

CREATE TABLE assessment_submission (
  id BIGINT NOT NULL AUTO_INCREMENT,
  assessment_id BIGINT NOT NULL,
  problem_id BIGINT NOT NULL,
  member_id BIGINT NOT NULL,
  language VARCHAR(16) NOT NULL,
  code_locator VARCHAR(512) NULL,
  code_hash BINARY(32) NULL,
  status VARCHAR(16) NOT NULL DEFAULT 'RECEIVED',
  version BIGINT NOT NULL DEFAULT 1,
  submitted_at DATETIME(6) NOT NULL,
  updated_at DATETIME(6) NOT NULL,
  PRIMARY KEY(id),
  KEY idx_assessment_submission_scope(assessment_id,problem_id,member_id,submitted_at),
  CONSTRAINT fk_submission_assessment FOREIGN KEY(assessment_id) REFERENCES assessment(id),
  CONSTRAINT fk_submission_problem FOREIGN KEY(problem_id) REFERENCES assessment_problem(id),
  CONSTRAINT fk_submission_member FOREIGN KEY(member_id) REFERENCES member(id),
  CONSTRAINT ck_submission_status CHECK(status IN ('RECEIVED','JUDGING','JUDGED','FAILED','NEEDS_REVIEW')),
  CONSTRAINT ck_submission_language CHECK(language IN ('java','python','cpp','javascript','go','rust'))
);

CREATE TABLE oj_judge_result (
  submission_id BIGINT NOT NULL,
  verdict VARCHAR(32) NOT NULL,
  passed_test_cases INT NOT NULL,
  total_test_cases INT NOT NULL,
  time_ms INT NOT NULL,
  memory_kb INT NOT NULL,
  safe_error VARCHAR(500) NULL,
  created_at DATETIME(6) NOT NULL,
  PRIMARY KEY(submission_id),
  CONSTRAINT fk_oj_result_submission FOREIGN KEY(submission_id) REFERENCES assessment_submission(id),
  CONSTRAINT ck_oj_verdict CHECK(verdict IN ('ACCEPTED','WRONG_ANSWER','TIME_LIMIT_EXCEEDED','MEMORY_LIMIT_EXCEEDED','RUNTIME_ERROR','COMPILATION_ERROR','INTERNAL_ERROR'))
);

CREATE TABLE ai_evaluation (
  id BIGINT NOT NULL AUTO_INCREMENT,
  submission_id BIGINT NOT NULL,
  version BIGINT NOT NULL,
  status VARCHAR(20) NOT NULL,
  score INT NULL,
  reason VARCHAR(1000) NULL,
  model VARCHAR(128) NULL,
  rubric_version VARCHAR(64) NOT NULL,
  created_at DATETIME(6) NOT NULL,
  PRIMARY KEY(id),
  UNIQUE KEY uk_ai_evaluation_version(submission_id,version),
  CONSTRAINT fk_ai_evaluation_submission FOREIGN KEY(submission_id) REFERENCES assessment_submission(id),
  CONSTRAINT ck_ai_evaluation_status CHECK(status IN ('PENDING','COMPLETE','FAILED','NEEDS_REVIEW')),
  CONSTRAINT ck_ai_evaluation_score CHECK(score IS NULL OR score BETWEEN 0 AND 100)
);

CREATE TABLE assessment_review (
  id BIGINT NOT NULL AUTO_INCREMENT,
  submission_id BIGINT NOT NULL,
  member_id BIGINT NOT NULL,
  reviewer_id BIGINT NOT NULL,
  score INT NOT NULL,
  comment VARCHAR(2000) NOT NULL,
  status VARCHAR(16) NOT NULL DEFAULT 'ACTIVE',
  version BIGINT NOT NULL,
  created_at DATETIME(6) NOT NULL,
  updated_at DATETIME(6) NOT NULL,
  PRIMARY KEY(id),
  UNIQUE KEY uk_assessment_review_version(submission_id,version),
  CONSTRAINT fk_review_submission FOREIGN KEY(submission_id) REFERENCES assessment_submission(id),
  CONSTRAINT fk_review_member FOREIGN KEY(member_id) REFERENCES member(id),
  CONSTRAINT fk_review_reviewer FOREIGN KEY(reviewer_id) REFERENCES app_user(id),
  CONSTRAINT ck_assessment_review_status CHECK(status IN ('ACTIVE','SUPERSEDED')),
  CONSTRAINT ck_assessment_review_score CHECK(score BETWEEN 0 AND 100)
);

CREATE TABLE assessment_result (
  submission_id BIGINT NOT NULL,
  technical_verdict VARCHAR(32) NOT NULL,
  passed_test_cases INT NOT NULL,
  total_test_cases INT NOT NULL,
  time_ms INT NOT NULL,
  memory_kb INT NOT NULL,
  ai_score INT NULL,
  human_score INT NULL,
  final_score INT NULL,
  score_source VARCHAR(16) NOT NULL,
  result_status VARCHAR(16) NOT NULL,
  published_at DATETIME(6) NULL,
  updated_at DATETIME(6) NOT NULL,
  PRIMARY KEY(submission_id),
  CONSTRAINT fk_assessment_result_submission FOREIGN KEY(submission_id) REFERENCES assessment_submission(id),
  CONSTRAINT ck_assessment_result_source CHECK(score_source IN ('HUMAN','AI','PENDING','UNAVAILABLE')),
  CONSTRAINT ck_assessment_result_status CHECK(result_status IN ('PENDING','COMPLETE','NEEDS_REVIEW'))
);

CREATE TABLE assessment_audit (
  id BIGINT NOT NULL AUTO_INCREMENT,
  actor_user_id BIGINT NULL,
  action VARCHAR(128) NOT NULL,
  resource_type VARCHAR(32) NOT NULL,
  resource_id BIGINT NULL,
  detail JSON NULL,
  summary VARCHAR(1000) NOT NULL,
  result VARCHAR(16) NOT NULL,
  occurred_at DATETIME(6) NOT NULL,
  PRIMARY KEY(id),
  KEY idx_assessment_audit_resource(resource_type,resource_id,occurred_at),
  CONSTRAINT fk_assessment_audit_actor FOREIGN KEY(actor_user_id) REFERENCES app_user(id)
);

-- ---------------------------- V7__store_assessment_submission_code.sql ----------------------------
CREATE TABLE assessment_submission_code (
  submission_id BIGINT NOT NULL,
  code_text LONGTEXT NOT NULL,
  created_at DATETIME(6) NOT NULL,
  PRIMARY KEY(submission_id),
  CONSTRAINT fk_submission_code_submission FOREIGN KEY(submission_id) REFERENCES assessment_submission(id) ON DELETE CASCADE
);

-- ---------------------------- V8__create_oj_test_cases.sql ----------------------------
CREATE TABLE assessment_problem_assessment_test_case (
  id BIGINT NOT NULL AUTO_INCREMENT,
  problem_id BIGINT NOT NULL,
  position INT NOT NULL,
  input MEDIUMTEXT NOT NULL,
  expected_output MEDIUMTEXT NOT NULL,
  created_at DATETIME(6) NOT NULL,
  updated_at DATETIME(6) NOT NULL,
  PRIMARY KEY(id),
  UNIQUE KEY uk_assessment_test_case_position(problem_id, position),
  CONSTRAINT fk_assessment_test_case_problem FOREIGN KEY(problem_id) REFERENCES assessment_problem(id) ON DELETE CASCADE,
  CONSTRAINT ck_assessment_test_case_position CHECK(position BETWEEN 1 AND 100)
);

CREATE TABLE assessment_problem_practice_test_case (
  id BIGINT NOT NULL AUTO_INCREMENT,
  problem_id BIGINT NOT NULL,
  position INT NOT NULL,
  input MEDIUMTEXT NOT NULL,
  expected_output MEDIUMTEXT NOT NULL,
  created_at DATETIME(6) NOT NULL,
  updated_at DATETIME(6) NOT NULL,
  PRIMARY KEY(id),
  UNIQUE KEY uk_practice_test_case_position(problem_id, position),
  CONSTRAINT fk_practice_test_case_problem FOREIGN KEY(problem_id) REFERENCES assessment_problem(id) ON DELETE CASCADE,
  CONSTRAINT ck_practice_test_case_position CHECK(position BETWEEN 1 AND 100)
);

-- ---------------------------- V9__create_oj_test_case_results.sql ----------------------------
CREATE TABLE oj_test_case_result (
  submission_id BIGINT NOT NULL,
  position INT NOT NULL,
  verdict VARCHAR(32) NOT NULL,
  time_ms INT NOT NULL,
  memory_kb INT NOT NULL,
  safe_error VARCHAR(500) NULL,
  created_at DATETIME(6) NOT NULL,
  PRIMARY KEY(submission_id,position),
  CONSTRAINT fk_oj_test_case_result_submission FOREIGN KEY(submission_id) REFERENCES assessment_submission(id) ON DELETE CASCADE,
  CONSTRAINT ck_oj_test_case_result_position CHECK(position BETWEEN 1 AND 100),
  CONSTRAINT ck_oj_test_case_result_verdict CHECK(verdict IN ('ACCEPTED','WRONG_ANSWER','TIME_LIMIT_EXCEEDED','MEMORY_LIMIT_EXCEEDED','RUNTIME_ERROR','COMPILATION_ERROR','INTERNAL_ERROR')),
  CONSTRAINT ck_oj_test_case_result_time CHECK(time_ms >= 0),
  CONSTRAINT ck_oj_test_case_result_memory CHECK(memory_kb >= 0)
);

-- ---------------------------- V10__oj_function_mode_and_case_preview.sql ----------------------------
-- 函数式判题（力扣风格）：题目声明函数签名，判题侧生成调用桩。
ALTER TABLE assessment_problem
  ADD COLUMN judge_mode VARCHAR(16) NOT NULL DEFAULT 'STDIO' AFTER allowed_languages,
  ADD COLUMN function_name VARCHAR(64) NULL AFTER judge_mode,
  ADD COLUMN parameter_types JSON NULL AFTER function_name,
  ADD COLUMN return_type VARCHAR(32) NULL AFTER parameter_types,
  ADD CONSTRAINT ck_assessment_problem_judge_mode CHECK (judge_mode IN ('STDIO','FUNCTION'));

-- 逐测试点结果保留安全截断的输入/实际输出/期望输出，用于给学生展示一个参考测试点。
ALTER TABLE oj_test_case_result
  ADD COLUMN input_preview VARCHAR(2000) NULL AFTER safe_error,
  ADD COLUMN actual_output VARCHAR(2000) NULL AFTER input_preview,
  ADD COLUMN expected_output VARCHAR(2000) NULL AFTER actual_output;

-- ---------------------------- V11__replace_ai_score_with_test_case_score.sql ----------------------------
-- 取消 AI 评分：自动分改为按通过的测试点计算。
-- ai_score 重命名为 auto_score；历史 AI 分数直接按测试点重算，不再保留旧模型给出的分数。
ALTER TABLE assessment_result
  RENAME COLUMN ai_score TO auto_score;

-- 旧约束只允许 HUMAN/AI/PENDING/UNAVAILABLE，必须先移除，否则下面写入 AUTO 会违反约束。
ALTER TABLE assessment_result DROP CHECK ck_assessment_result_source;

UPDATE assessment_result
SET auto_score = CASE
    WHEN total_test_cases > 0 AND technical_verdict <> 'INTERNAL_ERROR'
      THEN ROUND(passed_test_cases * 100.0 / total_test_cases)
    ELSE NULL
  END;

UPDATE assessment_result SET final_score = COALESCE(human_score, auto_score);

UPDATE assessment_result
SET score_source = CASE
    WHEN human_score IS NOT NULL THEN 'HUMAN'
    WHEN auto_score IS NOT NULL THEN 'AUTO'
    ELSE 'PENDING'
  END;

UPDATE assessment_result
SET result_status = CASE
    WHEN final_score IS NOT NULL THEN 'COMPLETE'
    ELSE 'NEEDS_REVIEW'
  END;

ALTER TABLE assessment_result
  ADD CONSTRAINT ck_assessment_result_source CHECK (score_source IN ('HUMAN','AUTO','PENDING'));

-- ai_evaluation 保留为历史表，不再产生新记录：评审已改为人工调整分数。

-- ---------------------------- V12__create_quiz_questions_and_assessment_items.sql ----------------------------
-- V12 混合试卷：客观题库、考核条目（替代 assessment_problem_link）、答题卡。
-- 设计口径见 docs/superpowers/specs/2026-10-24-mixed-exam-quiz-design.md §5。

CREATE TABLE quiz_question (
  id BIGINT NOT NULL AUTO_INCREMENT,
  type VARCHAR(16) NOT NULL,
  stem TEXT NOT NULL,
  options JSON NULL,
  answer JSON NOT NULL,
  analysis VARCHAR(1000) NULL,
  tags JSON NOT NULL,
  status VARCHAR(16) NOT NULL DEFAULT 'DRAFT',
  created_by BIGINT NOT NULL,
  created_at DATETIME(6) NOT NULL,
  updated_at DATETIME(6) NOT NULL,
  PRIMARY KEY(id),
  KEY idx_quiz_question_status_type(status,type),
  CONSTRAINT fk_quiz_question_creator FOREIGN KEY(created_by) REFERENCES app_user(id),
  CONSTRAINT ck_quiz_question_type CHECK(type IN ('SINGLE_CHOICE','MULTI_CHOICE','TRUE_FALSE','FILL_BLANK')),
  CONSTRAINT ck_quiz_question_status CHECK(status IN ('DRAFT','PUBLISHED','RETIRED'))
);

CREATE TABLE assessment_item (
  assessment_id BIGINT NOT NULL,
  position INT NOT NULL,
  item_type VARCHAR(8) NOT NULL,
  problem_id BIGINT NULL,
  question_id BIGINT NULL,
  score INT NOT NULL,
  PRIMARY KEY(assessment_id,position),
  UNIQUE KEY uk_item_problem(assessment_id,problem_id),
  UNIQUE KEY uk_item_question(assessment_id,question_id),
  CONSTRAINT fk_item_assessment FOREIGN KEY(assessment_id) REFERENCES assessment(id),
  CONSTRAINT fk_item_problem FOREIGN KEY(problem_id) REFERENCES assessment_problem(id),
  CONSTRAINT fk_item_question FOREIGN KEY(question_id) REFERENCES quiz_question(id),
  CONSTRAINT ck_item_type CHECK(item_type IN ('PROGRAM','QUIZ')),
  CONSTRAINT ck_item_score CHECK(score BETWEEN 1 AND 100),
  CONSTRAINT ck_item_exactly_one_ref CHECK(
    (item_type = 'PROGRAM' AND problem_id IS NOT NULL AND question_id IS NULL)
    OR (item_type = 'QUIZ' AND question_id IS NOT NULL AND problem_id IS NULL)
  )
);

CREATE TABLE assessment_answer_sheet (
  id BIGINT NOT NULL AUTO_INCREMENT,
  assessment_id BIGINT NOT NULL,
  member_id BIGINT NOT NULL,
  answers JSON NULL,
  status VARCHAR(16) NOT NULL DEFAULT 'DRAFT',
  submitted_at DATETIME(6) NULL,
  total_score INT NULL,
  graded_at DATETIME(6) NULL,
  created_at DATETIME(6) NOT NULL,
  updated_at DATETIME(6) NOT NULL,
  PRIMARY KEY(id),
  UNIQUE KEY uk_answer_sheet(assessment_id,member_id),
  KEY idx_answer_sheet_status(status),
  CONSTRAINT fk_sheet_assessment FOREIGN KEY(assessment_id) REFERENCES assessment(id),
  CONSTRAINT fk_sheet_member FOREIGN KEY(member_id) REFERENCES member(id),
  CONSTRAINT ck_sheet_status CHECK(status IN ('DRAFT','SUBMITTED'))
);

CREATE TABLE assessment_answer_sheet_item (
  sheet_id BIGINT NOT NULL,
  position INT NOT NULL,
  question_id BIGINT NOT NULL,
  answer JSON NULL,
  correct TINYINT NOT NULL,
  awarded INT NOT NULL,
  PRIMARY KEY(sheet_id,position),
  CONSTRAINT fk_sheet_item_sheet FOREIGN KEY(sheet_id) REFERENCES assessment_answer_sheet(id) ON DELETE CASCADE,
  CONSTRAINT fk_sheet_item_question FOREIGN KEY(question_id) REFERENCES quiz_question(id),
  CONSTRAINT ck_sheet_item_awarded CHECK(awarded >= 0)
);

-- 旧挂题关系全量搬入条目表：分值 100 兼容旧口径（每题满分 100，历史总分不变）。
INSERT INTO assessment_item(assessment_id,position,item_type,problem_id,score)
SELECT assessment_id,position,'PROGRAM',problem_id,100
FROM assessment_problem_link
ORDER BY assessment_id,position;

DROP TABLE assessment_problem_link;

-- ---------------------------- V13__problem_judge_mode_function_default.sql ----------------------------
-- 新建题目只允许函数传参判题：列默认值从 STDIO 收敛为 FUNCTION。
-- CHECK 约束仍保留 STDIO/FUNCTION 双值，存量命令行读写题目继续可判题。
ALTER TABLE assessment_problem
  MODIFY judge_mode VARCHAR(16) NOT NULL DEFAULT 'FUNCTION';

-- ---------------------------- V14__create_announcements.sql ----------------------------
-- 站内公告：学院级（direction_id IS NULL）与方向级（direction_id 非空）。
CREATE TABLE announcement (
    id BIGINT NOT NULL AUTO_INCREMENT,
    title VARCHAR(120) NOT NULL,
    content VARCHAR(2000) NOT NULL,
    direction_id BIGINT NULL,
    created_by BIGINT NOT NULL,
    created_at DATETIME(6) NOT NULL,
    withdrawn_at DATETIME(6) NULL,
    PRIMARY KEY (id),
    CONSTRAINT fk_announcement_direction FOREIGN KEY (direction_id) REFERENCES direction (id),
    CONSTRAINT fk_announcement_creator FOREIGN KEY (created_by) REFERENCES app_user (id),
    KEY idx_announcement_created (created_at)
);

-- ---------------------------- V15__assessment_points_reward.sql ----------------------------
-- 考核积分奖励：考核可选开启积分，关闭时按成绩比例发放（第一名 20 分封顶）。
ALTER TABLE assessment
  ADD COLUMN points_enabled BOOLEAN NOT NULL DEFAULT FALSE AFTER status;

ALTER TABLE point_ledger DROP CHECK ck_points_source;
ALTER TABLE point_ledger
  ADD CONSTRAINT ck_points_source CHECK (source IN ('SUBMISSION_BASE','AI_ADJUSTMENT','MANUAL_ADJUSTMENT','REVERSAL','ASSESSMENT_REWARD'));

-- ---------------------------- V16__quiz_manual_grading_and_result_publication.sql ----------------------------
-- V16：填空人工阅卷与成绩发布。
-- 设计见 docs/superpowers/specs/2026-11-04-quiz-manual-grading-design.md §7.1。

ALTER TABLE assessment
  ADD COLUMN results_published_at DATETIME(6) NULL,
  ADD COLUMN results_published_by BIGINT NULL,
  ADD CONSTRAINT fk_assessment_results_publisher
    FOREIGN KEY (results_published_by) REFERENCES app_user (id);

ALTER TABLE assessment_answer_sheet_item
  ADD COLUMN auto_awarded INT NOT NULL DEFAULT 0,
  ADD COLUMN manual_score INT NULL,
  ADD COLUMN review_comment VARCHAR(500) NULL,
  ADD COLUMN reviewed_by BIGINT NULL,
  ADD COLUMN reviewed_at DATETIME(6) NULL,
  ADD COLUMN version BIGINT NOT NULL DEFAULT 1,
  ADD CONSTRAINT fk_sheet_item_reviewer
    FOREIGN KEY (reviewed_by) REFERENCES app_user (id),
  ADD CONSTRAINT ck_sheet_item_manual_score
    CHECK (manual_score IS NULL OR manual_score >= 0),
  ADD CONSTRAINT ck_sheet_item_review_state CHECK (
    (manual_score IS NULL AND reviewed_by IS NULL AND reviewed_at IS NULL)
    OR (manual_score IS NOT NULL AND reviewed_by IS NOT NULL AND reviewed_at IS NOT NULL));

-- 历史明细：交卷时的得分就是自动分；人工分留空。
UPDATE assessment_answer_sheet_item SET auto_awarded = awarded;

-- 已归档的历史考核视为成绩已发布，避免升级后学生突然看不到旧成绩。
UPDATE assessment
   SET results_published_at = updated_at
 WHERE status = 'ARCHIVED'
   AND results_published_at IS NULL;

-- ---------------------------- V17__create_tutor_conversation_and_profile.sql ----------------------------
-- V17：AI 助教多会话与学习画像。
-- 只新增表，不改动任何既有表结构：会话/消息/画像都是助教自己的数据，
-- 判题与成绩仍以 assessment_submission / oj_judge_result / assessment_result 为准。

-- 会话：一个学生可以开多个话题；problem_id 为空表示纯知识点问答。
CREATE TABLE tutor_conversation (
  id BIGINT NOT NULL AUTO_INCREMENT,
  member_id BIGINT NOT NULL,
  title VARCHAR(120) NOT NULL,
  problem_id BIGINT NULL,
  created_at DATETIME(6) NOT NULL,
  updated_at DATETIME(6) NOT NULL,
  PRIMARY KEY (id),
  -- 列表按「最近更新」倒序取本人会话，索引前缀就是 member_id。
  KEY idx_tutor_conversation_member (member_id, updated_at),
  -- 管理员物理删除学生时，会话跟着走；否则外键会把「删成员」挡成 500。
  CONSTRAINT fk_tutor_conversation_member FOREIGN KEY (member_id) REFERENCES member (id)
    ON DELETE CASCADE,
  -- 题目被删时只断开关联，不删学生问过的对话；会话随后变成纯知识点问答。
  CONSTRAINT fk_tutor_conversation_problem FOREIGN KEY (problem_id)
    REFERENCES assessment_problem (id) ON DELETE SET NULL
);

-- 消息：只允许 user / assistant 两种角色；删会话时消息一起删，不留孤儿行。
CREATE TABLE tutor_message (
  id BIGINT NOT NULL AUTO_INCREMENT,
  conversation_id BIGINT NOT NULL,
  role VARCHAR(16) NOT NULL,
  content TEXT NOT NULL,
  created_at DATETIME(6) NOT NULL,
  PRIMARY KEY (id),
  KEY idx_tutor_message_conversation (conversation_id, id),
  CONSTRAINT fk_tutor_message_conversation FOREIGN KEY (conversation_id)
    REFERENCES tutor_conversation (id) ON DELETE CASCADE,
  CONSTRAINT ck_tutor_message_role CHECK (role IN ('user', 'assistant'))
);

-- 学习画像：每个学生一行聚合快照，由后端在读取画像时按提交/判题/得分重新算并覆盖写入。
-- 存快照而不是视图，是为了让「同一份数据读两次结果一致」，也便于以后做趋势对比。
CREATE TABLE tutor_learning_profile (
  member_id BIGINT NOT NULL,
  attempted_problems INT NOT NULL,
  passed_problems INT NOT NULL,
  pass_rate INT NOT NULL,
  submission_count INT NOT NULL,
  average_score INT NULL,
  last_submitted_at DATETIME(6) NULL,
  weak_points JSON NOT NULL,
  recommendations JSON NOT NULL,
  snapshot_at DATETIME(6) NOT NULL,
  PRIMARY KEY (member_id),
  CONSTRAINT fk_tutor_profile_member FOREIGN KEY (member_id) REFERENCES member (id)
    ON DELETE CASCADE,
  CONSTRAINT ck_tutor_profile_counts CHECK (
    attempted_problems >= 0
    AND passed_problems >= 0
    AND passed_problems <= attempted_problems
    AND pass_rate BETWEEN 0 AND 100
    AND submission_count >= 0),
  CONSTRAINT ck_tutor_profile_score CHECK (average_score IS NULL OR average_score BETWEEN 0 AND 100)
);

-- ---------------------------- V18__create_problem_practice_attempt.sql ----------------------------
-- V18：题库练习的运行记录。
-- 练习（practice-run）原来只判题不留痕，学习画像因此完全看不到练习活动：
-- 学生把题刷通了，画像的提交数/做题数还是 0。这里补一张只记判题结论的表。
--
-- 刻意与考核链路分开：练习不写 assessment_submission、不写 oj_judge_result、
-- 不产生 assessment_result，所以「已发布成绩均分」的口径完全不受影响。
CREATE TABLE problem_practice_attempt (
  id BIGINT NOT NULL AUTO_INCREMENT,
  problem_id BIGINT NOT NULL,
  member_id BIGINT NOT NULL,
  language VARCHAR(16) NOT NULL,
  -- 与 OjVerdict 的枚举名一致（ACCEPTED / WRONG_ANSWER / TIME_LIMIT_EXCEEDED …）；
  -- 只存名字不建枚举，新增判定时不必改表。
  verdict VARCHAR(32) NOT NULL,
  passed_test_cases INT NOT NULL,
  total_test_cases INT NOT NULL,
  created_at DATETIME(6) NOT NULL,
  PRIMARY KEY (id),
  -- 画像按「本人 + 题目」聚合，索引前缀就是 member_id，problem_id 紧随其后。
  KEY idx_practice_attempt_member_problem (member_id, problem_id, created_at),
  -- 删学生或删题目时练习记录跟着走，不能把删除挡成 500。
  CONSTRAINT fk_practice_attempt_problem FOREIGN KEY (problem_id) REFERENCES assessment_problem (id)
    ON DELETE CASCADE,
  CONSTRAINT fk_practice_attempt_member FOREIGN KEY (member_id) REFERENCES member (id)
    ON DELETE CASCADE,
  CONSTRAINT ck_practice_attempt_cases CHECK (
    passed_test_cases >= 0
    AND total_test_cases >= 0
    AND passed_test_cases <= total_test_cases),
  CONSTRAINT ck_practice_attempt_language CHECK (CHAR_LENGTH(language) > 0)
);

-- ---------------------------- V19__ai_generated_problems.sql ----------------------------
-- AI 出题：题目来源与归属。
--
-- source 区分人工作题（导入/后台创建）与 AI 生成，前端据此打「AI 生成」标签；
-- owner_member_id 只在 AI 生成时填，指向出题的学生，用于「我的题库」过滤。
-- 存量题目一律按 MANUAL 处理，owner 为空表示公共题库。
ALTER TABLE assessment_problem
  ADD COLUMN source VARCHAR(16) NOT NULL DEFAULT 'MANUAL' AFTER test_data_locator,
  ADD COLUMN owner_member_id BIGINT NULL AFTER source,
  ADD CONSTRAINT ck_assessment_problem_source CHECK (source IN ('MANUAL','AI')),
  ADD CONSTRAINT fk_assessment_problem_owner FOREIGN KEY (owner_member_id) REFERENCES member(id),
  ADD KEY idx_assessment_problem_owner (owner_member_id, status, id);

-- ---------------------------- V20__practice_attempt_code.sql ----------------------------
-- V20：练习记录保存提交的代码。
--
-- 错题本要能「重做」：回到做题页时把上次写的代码带回编辑器，还要让 AI 说清错在哪。
-- V18 只记了判题结论，没有代码，两个能力都做不了，这里补一列。
--
-- 只存原始代码文本，不参与判题与计分；练习不是考核提交，历史数据允许为空。
ALTER TABLE problem_practice_attempt
  ADD COLUMN code MEDIUMTEXT NULL AFTER language;

-- ---------------------------- V21__practice_attempt_report_snapshot.sql ----------------------------
-- V21：练习留痕补齐批改报告所需的判题快照。
--
-- 练习判题不写 oj_test_case_result，而 AI 批改报告需要失败用例才能解释错在哪：
-- 判完那一刻手里就有逐用例结果，取最多 3 条失败用例（字段截断）存成 JSON 快照，
-- 不事后重跑补算——学生代码和测试点都可能已经变了。
-- 另存 safe_error 与耗时/内存，让练习报告与考核提交报告的信息量一致。
--
-- 这些都是判题事实，不是分数：练习仍然不写成绩、不写积分、不产生提交号。
ALTER TABLE problem_practice_attempt
  ADD COLUMN safe_error VARCHAR(500) NULL AFTER verdict,
  ADD COLUMN failed_cases JSON NULL AFTER total_test_cases,
  ADD COLUMN time_ms INT NOT NULL DEFAULT 0 AFTER failed_cases,
  ADD COLUMN memory_kb INT NOT NULL DEFAULT 0 AFTER time_ms;
