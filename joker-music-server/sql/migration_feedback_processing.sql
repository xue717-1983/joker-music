ALTER TABLE `tb_feedback`
  ADD COLUMN `status` tinyint NOT NULL DEFAULT 0 COMMENT '处理状态：0待处理，1处理中，2已处理' AFTER `create_time`,
  ADD COLUMN `admin_reply` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '管理员回复' AFTER `status`,
  ADD COLUMN `handled_by` bigint NULL DEFAULT NULL COMMENT '处理管理员 id' AFTER `admin_reply`,
  ADD COLUMN `handled_time` datetime NULL DEFAULT NULL COMMENT '最近处理时间' AFTER `handled_by`,
  ADD INDEX `idx_feedback_status_time` (`status`, `create_time`);
