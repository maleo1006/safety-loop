/*
 Navicat Premium Data Transfer

 Source Server         : mjh
 Source Server Type    : MySQL
 Source Server Version : 80024
 Source Host           : localhost:3306
 Source Schema         : safety_loop

 Target Server Type    : MySQL
 Target Server Version : 80024
 File Encoding         : 65001

 Date: 26/12/2026 17:35:47
*/

SET NAMES utf8mb4;
SET FOREIGN_KEY_CHECKS = 0;

-- ----------------------------
-- Table structure for outbox_event
-- ----------------------------
DROP TABLE IF EXISTS `outbox_event`;
CREATE TABLE `outbox_event`  (
  `id` bigint NOT NULL,
  `event_id` varchar(96) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '全局唯一事件ID',
  `aggregate_type` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT 'HAZARD',
  `aggregate_id` bigint NOT NULL COMMENT 'hazard.id',
  `project_id` bigint NOT NULL,
  `event_type` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '同时作为 routing key',
  `payload` json NOT NULL,
  `status` tinyint NOT NULL DEFAULT 0 COMMENT '0待发送 1已发送 2失败终止 3处理中',
  `retry_count` int NOT NULL DEFAULT 0,
  `next_retry_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `locked_until` datetime NULL DEFAULT NULL COMMENT '处理中租约过期时间',
  `last_error` varchar(1000) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL,
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `sent_at` datetime NULL DEFAULT NULL,
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE INDEX `uk_event_id`(`event_id`) USING BTREE,
  INDEX `idx_outbox_poll`(`status`, `next_retry_at`, `id`) USING BTREE,
  INDEX `idx_outbox_lease`(`status`, `locked_until`) USING BTREE
) ENGINE = InnoDB CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '本地消息 Outbox' ROW_FORMAT = Dynamic;

SET FOREIGN_KEY_CHECKS = 1;
