CREATE TABLE `short_dramas_ranking`
(
    `id`               bigint                                                        NOT NULL AUTO_INCREMENT COMMENT '主键',
    `playlet_id`       bigint                                                        DEFAULT NULL COMMENT '短句id',
    `playlet_name`     varchar(256) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '短剧名称',
    `playlet_source`   varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci DEFAULT NULL COMMENT '短剧来源（fanqie）',
    `playlet_ranking`  int                                                           DEFAULT NULL COMMENT '排名',
    `message_id`       varchar(150) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci DEFAULT NULL COMMENT 'message_id',
    `ranking_category` tinyint(1)                                                    DEFAULT NULL COMMENT '排行榜分类（1.时速榜，2.热力榜，3.下架）',
    `create_user`      bigint                                                        NOT NULL COMMENT '创建人',
    `create_user_name` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci  NOT NULL COMMENT '创建人名称',
    `create_time`      datetime                                                      NOT NULL COMMENT '创建时间',
    `update_user`      bigint                                                        DEFAULT NULL COMMENT '修改人',
    `update_user_name` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci  DEFAULT NULL COMMENT '修改人名称',
    `update_time`      datetime                                                      DEFAULT NULL COMMENT '修改时间',
    `adx_crawl_status` varchar(32)                                                   DEFAULT 'PENDING',
    PRIMARY KEY (`id`)
) ENGINE = InnoDB
  AUTO_INCREMENT = 3002
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_0900_ai_ci COMMENT ='短剧排名记录表';