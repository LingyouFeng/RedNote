create database redshop;
use redshop;

CREATE TABLE product_category
(
    `id`          bigint unsigned  NOT NULL AUTO_INCREMENT COMMENT '主键ID',
    `parent_id`   bigint unsigned  NOT NULL DEFAULT 0 COMMENT '父级分类，0为顶级',
    `name`        varchar(100)     NOT NULL DEFAULT '' COMMENT '分类名称',
    `image`       varchar(256)              DEFAULT NULL COMMENT '分类图片',
    `level`       tinyint unsigned NOT NULL COMMENT '分类层级：1/2/3',
    `sort`        int unsigned     NOT NULL DEFAULT 0 COMMENT '分类排序',
    `is_disabled` tinyint unsigned NOT NULL DEFAULT 0 COMMENT '状态：0 未禁用，1 禁用',
    `is_deleted`  tinyint unsigned NOT NULL DEFAULT 0 COMMENT '软删除：0 未删除，1 删除',
    `create_time` DATETIME                  DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time` DATETIME                  DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`) USING BTREE,
    KEY `idx_parent_id` (`parent_id`) USING BTREE,
    KEY `idx_level` (`level`) USING BTREE,
    KEY `idx_is_disabled` (`is_disabled`) USING BTREE
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci COMMENT ='商品分类表';