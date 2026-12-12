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
