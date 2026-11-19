CREATE TABLE IF NOT EXISTS `tb_comment_like` (
  `comment_id` bigint NOT NULL COMMENT '评论 id',
  `user_id` bigint NOT NULL COMMENT '点赞用户 id',
  `create_time` datetime NOT NULL COMMENT '点赞时间',
  PRIMARY KEY (`comment_id`, `user_id`),
  INDEX `idx_comment_like_user_id` (`user_id`),
  CONSTRAINT `fk_comment_like_comment_id` FOREIGN KEY (`comment_id`) REFERENCES `tb_comment` (`id`) ON DELETE CASCADE ON UPDATE CASCADE,
  CONSTRAINT `fk_comment_like_user_id` FOREIGN KEY (`user_id`) REFERENCES `tb_user` (`id`) ON DELETE CASCADE ON UPDATE CASCADE
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci ROW_FORMAT = Dynamic;
