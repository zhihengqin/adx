CREATE DATABASE IF NOT EXISTS `adx`
    DEFAULT CHARACTER SET utf8mb4
    COLLATE utf8mb4_general_ci;

USE `adx`;

CREATE TABLE IF NOT EXISTS `adx_drama` (
    `id` BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '主键ID',
    `drama_external_id` VARCHAR(128) NOT NULL COMMENT 'NiKa 剧目ID（playletId，无则 NAME:剧名）',
    `drama_name` VARCHAR(255) NOT NULL COMMENT 'NiKa 剧名',
    `drama_type` VARCHAR(64) NOT NULL COMMENT 'NiKa 剧目来源/类型',
    `online_time` DATETIME NULL COMMENT 'ADX 素材首次出现时间',
    `video_link` VARCHAR(1000) NULL COMMENT 'ADX 视频链接',
    `video_width` INT NULL COMMENT 'ADX 视频宽度',
    `video_height` INT NULL COMMENT 'ADX 视频高度',
    `copyright_owner` VARCHAR(255) NULL COMMENT 'ADX 版权方',
    `material_external_id` VARCHAR(128) NULL COMMENT 'ADX 素材外部ID',
    `exposure` BIGINT NOT NULL DEFAULT 0 COMMENT 'ADX 曝光量',
    `batch_no` VARCHAR(32) NULL COMMENT '抓取批次号',
    `ranking_category` INT NULL COMMENT 'NiKa 榜单分类（1时速/2热力）',
    `playlet_ranking` INT NULL COMMENT 'NiKa 排名',
    `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    `deleted` TINYINT NOT NULL DEFAULT 0 COMMENT '逻辑删除标识（0=未删，1=已删）',
    KEY `idx_adx_drama_external_id` (`drama_external_id`) COMMENT 'NiKa 剧目索引',
    KEY `idx_adx_drama_batch_no` (`batch_no`) COMMENT '批次号索引',
    KEY `idx_adx_drama_name_material` (`drama_name`, `material_external_id`) COMMENT '剧名+素材ID去重查询索引'
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='NiKa 剧名搜索 ADX 最高曝光素材表';

CREATE TABLE IF NOT EXISTS `adx_capture_batch` (
    `id` BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '主键ID',
    `batch_no` VARCHAR(32) NOT NULL COMMENT '抓取批次号（yyyyMMddHHmmss）',
    `batch_status` VARCHAR(32) NOT NULL COMMENT '批次状态（RUNNING/SUCCESS/FAILED）',
    `started_at` DATETIME NOT NULL COMMENT '抓取开始时间',
    `finished_at` DATETIME NULL COMMENT '抓取结束时间',
    `total_fetched` INT NOT NULL DEFAULT 0 COMMENT '总抓取条数（含重复）',
    `new_fetched` INT NOT NULL DEFAULT 0 COMMENT '新增入库条数',
    `duplicate_filtered` INT NOT NULL DEFAULT 0 COMMENT '去重过滤条数',
    `remark` VARCHAR(500) NULL COMMENT '备注或异常信息',
    `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    `deleted` TINYINT NOT NULL DEFAULT 0 COMMENT '逻辑删除标识（0=未删，1=已删）',
    UNIQUE KEY `uk_adx_capture_batch_no` (`batch_no`) COMMENT '批次号唯一约束'
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='抓取批次表';

CREATE TABLE IF NOT EXISTS `adx_material` (
    `id` BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '主键ID',
    `material_external_id` VARCHAR(128) NOT NULL COMMENT '素材外部ID（抓取来源唯一标识）',
    `drama_id` BIGINT NULL COMMENT '保留字段，定时抓取不关联 adx_drama',
    `drama_name` VARCHAR(255) NOT NULL COMMENT '剧名',
    `drama_type` VARCHAR(64) NOT NULL COMMENT '剧目类型',
    `online_time` DATETIME NULL COMMENT '剧目上线时间',
    `video_link` VARCHAR(1000) NULL COMMENT '视频链接',
    `video_width` INT NULL COMMENT '视频宽度',
    `video_height` INT NULL COMMENT '视频高度',
    `copyright_owner` VARCHAR(255) NULL COMMENT '归属版权方（无认证则为空）',
    `source_type` VARCHAR(32) NOT NULL COMMENT '来源类型（DAILY_NEW_TOP）',
    `batch_no` VARCHAR(32) NOT NULL COMMENT '抓取批次号',
    `exposure` BIGINT NOT NULL DEFAULT 0 COMMENT '曝光量',
    `review_account` VARCHAR(128) NULL COMMENT '上传测过审账号',
    `uploaded_at` DATETIME NULL COMMENT '上传时间',
    `audit_status` VARCHAR(32) NOT NULL DEFAULT 'PENDING' COMMENT '审核状态（PENDING/PASSED/REJECTED/WATERMARK_GOVERNANCE/CLEANED）',
    `cleaned_at` DATETIME NULL COMMENT '清理时间',
    `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    `deleted` TINYINT NOT NULL DEFAULT 0 COMMENT '逻辑删除标识（0=未删，1=已删）',
    KEY `idx_adx_material_external_id` (`material_external_id`) COMMENT '素材外部ID索引',
    KEY `idx_adx_material_batch_no` (`batch_no`) COMMENT '批次号索引',
    KEY `idx_adx_material_drama_name` (`drama_name`) COMMENT '剧名索引',
    KEY `idx_adx_material_name_id` (`drama_name`, `material_external_id`) COMMENT '剧名+素材ID去重查询索引'
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='定时抓取当日新增 Top 素材表';
