-- ============================================================
-- 安巡 SafetyLoop · 施工隐患闭环管理平台
-- schema.sql  V1.1 建表脚本（v1.2 权限模型：成员用 status 离场/回归，不用逻辑删除）
-- 数据库: MySQL 8.0  字符集: utf8mb4  引擎: InnoDB
-- 用法: mysql -uroot -p < schema.sql
-- ⚠️ 本脚本含 DROP DATABASE，仅限本地开发环境重建库用，严禁进入生产部署流程
-- ============================================================

DROP DATABASE IF EXISTS safety_loop;
CREATE DATABASE safety_loop DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci;
USE safety_loop;

-- ------------------------------------------------------------
-- 1. 用户
-- ------------------------------------------------------------
CREATE TABLE sys_user (
  id            BIGINT       NOT NULL COMMENT '主键(雪花)',
  username      VARCHAR(32)  NOT NULL COMMENT '登录名',
  password      VARCHAR(100) NOT NULL COMMENT 'BCrypt密文',
  real_name     VARCHAR(32)  DEFAULT NULL COMMENT '真实姓名',
  phone         VARCHAR(20)  DEFAULT NULL COMMENT '手机号',
  job_title     VARCHAR(32)  DEFAULT NULL COMMENT '职务展示用',
  status        TINYINT      NOT NULL DEFAULT 1 COMMENT '1启用 0禁用',
  platform_admin TINYINT     NOT NULL DEFAULT 0 COMMENT '1=平台管理员: 可跨项目只读, 不能代替项目角色做业务动作',
  created_at    DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at    DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  created_by    BIGINT       DEFAULT NULL,
  updated_by    BIGINT       DEFAULT NULL,
  deleted       TINYINT      NOT NULL DEFAULT 0 COMMENT '逻辑删除',
  PRIMARY KEY (id),
  UNIQUE KEY uk_username (username)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户';

-- ------------------------------------------------------------
-- 2. 项目(工地)
-- ------------------------------------------------------------
CREATE TABLE project (
  id                 BIGINT       NOT NULL,
  project_code       VARCHAR(32)  NOT NULL COMMENT '项目编号,台账前缀',
  project_name       VARCHAR(64)  NOT NULL COMMENT '工程名称',
  address            VARCHAR(255) DEFAULT NULL,
  construction_unit  VARCHAR(128) DEFAULT NULL COMMENT '施工单位',
  manager_user_id    BIGINT       DEFAULT NULL COMMENT '项目经理',
  start_date         DATE         DEFAULT NULL,
  end_date           DATE         DEFAULT NULL,
  status             TINYINT      NOT NULL DEFAULT 1 COMMENT '1在建 2停工 3竣工',
  created_at         DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at         DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  created_by         BIGINT       DEFAULT NULL,
  updated_by         BIGINT       DEFAULT NULL,
  deleted            TINYINT      NOT NULL DEFAULT 0,
  PRIMARY KEY (id),
  UNIQUE KEY uk_project_code (project_code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='项目/工地';

-- ------------------------------------------------------------
-- 3. 项目成员(权限核心: 项目维度角色)
-- ------------------------------------------------------------
CREATE TABLE project_member (
  id          BIGINT      NOT NULL,
  project_id  BIGINT      NOT NULL,
  user_id     BIGINT      NOT NULL,
  role_code   VARCHAR(32) NOT NULL COMMENT '项目角色: MANAGER/SAFETY/TEAM_LEADER/SUPERVISOR（平台管理员不是角色，是 sys_user.platform_admin）',
  team_id     BIGINT      DEFAULT NULL COMMENT '仅班组长绑定班组',
  status      TINYINT     NOT NULL DEFAULT 1 COMMENT '1在岗 0离场',
  joined_at   DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP,
  created_at  DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at  DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  created_by  BIGINT      DEFAULT NULL,
  updated_by  BIGINT      DEFAULT NULL,
  deleted     TINYINT     NOT NULL DEFAULT 0,
  PRIMARY KEY (id),
  UNIQUE KEY uk_project_user (project_id, user_id),
  KEY idx_user (user_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='项目成员与项目内角色';

-- ------------------------------------------------------------
-- 4. 班组
-- ------------------------------------------------------------
CREATE TABLE project_team (
  id              BIGINT      NOT NULL,
  project_id      BIGINT      NOT NULL,
  team_name       VARCHAR(64) NOT NULL COMMENT '如木工班/架子班',
  leader_user_id  BIGINT      DEFAULT NULL COMMENT '班组长',
  phone           VARCHAR(20) DEFAULT NULL,
  created_at      DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at      DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  created_by      BIGINT      DEFAULT NULL,
  updated_by      BIGINT      DEFAULT NULL,
  deleted         TINYINT     NOT NULL DEFAULT 0,
  PRIMARY KEY (id),
  KEY idx_project (project_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='施工班组';

-- ------------------------------------------------------------
-- 5. 隐患主表
-- ------------------------------------------------------------
CREATE TABLE hazard (
  id                 BIGINT        NOT NULL,
  hazard_no          VARCHAR(48)   NOT NULL COMMENT '业务编号',
  project_id         BIGINT        NOT NULL,
  title              VARCHAR(128)  NOT NULL COMMENT '隐患简述',
  description        VARCHAR(1024) DEFAULT NULL COMMENT '详细描述',
  hazard_type_code   VARCHAR(32)   DEFAULT NULL COMMENT '隐患类型字典码',
  part_code          VARCHAR(32)   DEFAULT NULL COMMENT '分项工程字典码',
  level              TINYINT       NOT NULL DEFAULT 1 COMMENT '1一般 2重大',
  location_text      VARCHAR(255)  DEFAULT NULL,
  lng                DECIMAL(10,6) DEFAULT NULL,
  lat                DECIMAL(10,6) DEFAULT NULL,
  report_user_id     BIGINT        NOT NULL COMMENT '上报人',
  report_time        DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP,
  status             TINYINT       NOT NULL DEFAULT 10 COMMENT '10待派发 20整改中 30待复查 40已闭环 50已作废 60已升级',
  assignee_user_id   BIGINT        DEFAULT NULL COMMENT '当前责任班组长',
  assignee_team_id   BIGINT        DEFAULT NULL,
  deadline           DATETIME      DEFAULT NULL COMMENT '整改期限',
  rectify_round      INT           NOT NULL DEFAULT 0,
  rectify_fund       DECIMAL(12,2) DEFAULT 0.00 COMMENT '整改资金(五定之一,选填)',
  overdue_flag       TINYINT       NOT NULL DEFAULT 0,
  escalate_flag      TINYINT       NOT NULL DEFAULT 0,
  escalated_time     DATETIME      DEFAULT NULL,
  closed_time        DATETIME      DEFAULT NULL,
  void_reason        VARCHAR(512)  DEFAULT NULL,
  ai_suggested       JSON          DEFAULT NULL COMMENT 'AI预填建议,人工确认后才写正式字段',
  ai_accepted        TINYINT       NOT NULL DEFAULT 0 COMMENT '1采纳 0未采纳',
  version            INT           NOT NULL DEFAULT 0 COMMENT '乐观锁',
  created_at         DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at         DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  created_by         BIGINT        DEFAULT NULL,
  updated_by         BIGINT        DEFAULT NULL,
  deleted            TINYINT       NOT NULL DEFAULT 0,
  PRIMARY KEY (id),
  UNIQUE KEY uk_hazard_no (hazard_no),
  KEY idx_project_status (project_id, status),
  KEY idx_project_deadline (project_id, deadline, status),
  KEY idx_assignee (assignee_user_id, status),
  KEY idx_type (project_id, hazard_type_code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='隐患';

-- ------------------------------------------------------------
-- 6. 隐患流转记录(状态机日志/证据链)
-- ------------------------------------------------------------
CREATE TABLE hazard_flow (
  id             BIGINT       NOT NULL,
  hazard_id      BIGINT       NOT NULL,
  action_code    VARCHAR(32)  NOT NULL COMMENT 'REPORT/DISPATCH/RECTIFY/INSPECT_PASS/INSPECT_REJECT/VOID/ESCALATE/URGE',
  from_status    TINYINT      DEFAULT NULL,
  to_status      TINYINT      DEFAULT NULL,
  operator_id    BIGINT       NOT NULL,
  operator_role  VARCHAR(32)  DEFAULT NULL COMMENT '操作时角色快照',
  remark         VARCHAR(512) DEFAULT NULL,
  new_deadline   DATETIME     DEFAULT NULL,
  created_at     DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  KEY idx_hazard_time (hazard_id, created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='隐患流程流转记录';

-- ------------------------------------------------------------
-- 7. 统一文件表
-- ------------------------------------------------------------
CREATE TABLE sys_file (
  id           BIGINT       NOT NULL,
  file_name    VARCHAR(255) NOT NULL COMMENT '原始文件名',
  storage_key  VARCHAR(512) NOT NULL COMMENT '存储相对路径/对象键',
  url          VARCHAR(512) DEFAULT NULL,
  file_size    BIGINT       NOT NULL DEFAULT 0,
  mime_type    VARCHAR(64)  DEFAULT NULL,
  sha256       CHAR(64)     DEFAULT NULL COMMENT '秒传/去重',
  biz_type     VARCHAR(32)  DEFAULT NULL COMMENT 'HAZARD/CERT/AVATAR',
  uploader_id  BIGINT       DEFAULT NULL,
  created_at   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  deleted      TINYINT      NOT NULL DEFAULT 0,
  PRIMARY KEY (id),
  KEY idx_sha256 (sha256),
  KEY idx_uploader (uploader_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='统一附件';

-- ------------------------------------------------------------
-- 8. 隐患附件关联
-- ------------------------------------------------------------
CREATE TABLE hazard_file (
  id         BIGINT  NOT NULL,
  hazard_id  BIGINT  NOT NULL,
  file_id    BIGINT  NOT NULL,
  file_type  TINYINT NOT NULL DEFAULT 1 COMMENT '1上报 2整改 3复查',
  sort       INT     NOT NULL DEFAULT 0,
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  KEY idx_hazard (hazard_id, file_type)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='隐患附件';

-- ------------------------------------------------------------
-- 9. 复查记录
-- ------------------------------------------------------------
CREATE TABLE inspect_record (
  id           BIGINT       NOT NULL,
  hazard_id    BIGINT       NOT NULL,
  round        INT          NOT NULL DEFAULT 1 COMMENT '第几轮复查',
  inspector_id BIGINT       NOT NULL,
  result       TINYINT      NOT NULL COMMENT '1通过 2驳回',
  remark       VARCHAR(512) DEFAULT NULL,
  file_ids     JSON         DEFAULT NULL,
  created_at   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  KEY idx_hazard (hazard_id, created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='隐患复查记录';

-- ------------------------------------------------------------
-- 10. 通知/预警记录
-- ------------------------------------------------------------
CREATE TABLE notify_record (
  id           BIGINT       NOT NULL,
  project_id   BIGINT       NOT NULL,
  hazard_id    BIGINT       DEFAULT NULL,
  receiver_id  BIGINT       NOT NULL,
  type         VARCHAR(32)  NOT NULL COMMENT 'DEADLINE_24H/OVERDUE/ESCALATE/URGE',
  title        VARCHAR(128) NOT NULL,
  content      VARCHAR(512) DEFAULT NULL,
  channel      VARCHAR(16)  NOT NULL DEFAULT 'INAPP',
  read_flag    TINYINT      NOT NULL DEFAULT 0,
  biz_key      VARCHAR(96)  NOT NULL COMMENT '幂等键 type+hazardId+round',
  sent_at      DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  UNIQUE KEY uk_biz_key (biz_key),
  KEY idx_receiver (receiver_id, read_flag)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='通知与预警';

-- ------------------------------------------------------------
-- 11. 审计日志
-- ------------------------------------------------------------
CREATE TABLE audit_log (
  id          BIGINT       NOT NULL,
  project_id  BIGINT       DEFAULT NULL,
  user_id     BIGINT       DEFAULT NULL,
  module      VARCHAR(32)  NOT NULL COMMENT 'AUTH/PROJECT/HAZARD/FILE/EXPORT',
  action      VARCHAR(64)  NOT NULL,
  target_id   BIGINT       DEFAULT NULL,
  request_uri VARCHAR(255) DEFAULT NULL,
  http_method VARCHAR(8)   DEFAULT NULL,
  ip          VARCHAR(64)  DEFAULT NULL,
  detail      JSON         DEFAULT NULL,
  created_at  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  KEY idx_user_time (user_id, created_at),
  KEY idx_module_time (module, created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='操作审计';

-- ------------------------------------------------------------
-- 12. 字典
-- ------------------------------------------------------------
CREATE TABLE sys_dict (
  id         BIGINT      NOT NULL,
  dict_type  VARCHAR(32) NOT NULL COMMENT 'hazard_type/part/role',
  code       VARCHAR(32) NOT NULL,
  name       VARCHAR(64) NOT NULL,
  sort       INT         NOT NULL DEFAULT 0,
  status     TINYINT     NOT NULL DEFAULT 1,
  created_at DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  UNIQUE KEY uk_type_code (dict_type, code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='字典';

-- ------------------------------------------------------------
-- 13. 特种作业人员证书 (V2)
-- ------------------------------------------------------------
CREATE TABLE certificate (
  id            BIGINT       NOT NULL,
  project_id    BIGINT       NOT NULL,
  holder_name   VARCHAR(32)  NOT NULL,
  id_card_no    VARCHAR(32)  DEFAULT NULL COMMENT '加密存储',
  cert_type     VARCHAR(32)  NOT NULL COMMENT '塔吊/电工/焊工/架子工',
  cert_no       VARCHAR(64)  DEFAULT NULL,
  issue_date    DATE         DEFAULT NULL,
  expire_date   DATE         NOT NULL,
  file_id       BIGINT       DEFAULT NULL,
  warn_days     INT          NOT NULL DEFAULT 30 COMMENT '到期前N天预警',
  created_at    DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at    DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  deleted       TINYINT      NOT NULL DEFAULT 0,
  PRIMARY KEY (id),
  KEY idx_expire (project_id, expire_date)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='特种作业证书';

-- ------------------------------------------------------------
-- 14. AI 识别记录 (V2, YOLO 辅助)
-- ------------------------------------------------------------
CREATE TABLE ai_detect_record (
  id            BIGINT       NOT NULL,
  project_id    BIGINT       DEFAULT NULL,
  file_id       BIGINT       NOT NULL,
  model_version VARCHAR(32)  NOT NULL,
  result_json   JSON         DEFAULT NULL COMMENT '检测框+类别+置信度',
  cost_ms       INT          DEFAULT NULL,
  accepted_flag TINYINT      NOT NULL DEFAULT 0 COMMENT '人工是否采纳',
  created_at    DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  KEY idx_file (file_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='YOLO辅助识别记录';
