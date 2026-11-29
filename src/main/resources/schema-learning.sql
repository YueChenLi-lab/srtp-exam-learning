CREATE TABLE IF NOT EXISTS practice_set (
  id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
  student_id INT NOT NULL,
  name VARCHAR(255) NOT NULL,
  content JSON NOT NULL,
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  INDEX idx_practice_student (student_id, id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS wrong_question (
  id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
  student_id INT NOT NULL,
  source_type VARCHAR(16) NOT NULL,
  source_key VARCHAR(64) NOT NULL,
  question JSON NOT NULL,
  user_answer TEXT NOT NULL,
  wrong_count INT NOT NULL DEFAULT 1,
  mastered BOOLEAN NOT NULL DEFAULT FALSE,
  updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  UNIQUE KEY uniq_wrong_question (student_id, source_type, source_key),
  INDEX idx_wrong_student (student_id, mastered, updated_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

SET @learning_sql = IF(
  EXISTS(SELECT 1 FROM information_schema.columns WHERE table_schema = DATABASE() AND table_name = 'question' AND column_name = 'image_text'),
  'DO 0',
  'ALTER TABLE question ADD COLUMN image_text VARCHAR(500) CHARACTER SET utf8mb4 NULL'
);
PREPARE learning_stmt FROM @learning_sql;
EXECUTE learning_stmt;
DEALLOCATE PREPARE learning_stmt;

SET @learning_sql = IF(
  EXISTS(SELECT 1 FROM information_schema.tables WHERE table_schema = DATABASE() AND table_name = 'submission' AND engine <> 'InnoDB'),
  'ALTER TABLE submission ENGINE=InnoDB',
  'DO 0'
);
PREPARE learning_stmt FROM @learning_sql;
EXECUTE learning_stmt;
DEALLOCATE PREPARE learning_stmt;
