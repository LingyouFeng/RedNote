create
database redshop;

use
redshop;

CREATE TABLE product_category
(
    `id`          bigint unsigned  NOT NULL AUTO_INCREMENT COMMENT '主键ID',
    `parent_id`   bigint unsigned  NOT NULL DEFAULT 0 COMMENT '父级分类，0为顶级',
    `name`        varchar(100) NOT NULL DEFAULT '' COMMENT '分类名称',
    `image`       varchar(256)          DEFAULT NULL COMMENT '分类图片',
    `level`       tinyint unsigned NOT NULL COMMENT '分类层级：1/2/3',
    `sort`        int unsigned     NOT NULL DEFAULT 0 COMMENT '分类排序',
    `is_disabled` tinyint unsigned NOT NULL DEFAULT 0 COMMENT '状态：0 未禁用，1 禁用',
    `is_deleted`  tinyint unsigned NOT NULL DEFAULT 0 COMMENT '软删除：0 未删除，1 删除',
    `create_time` DATETIME              DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time` DATETIME              DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`) USING BTREE,
    KEY           `idx_parent_id` (`parent_id`) USING BTREE,
    KEY           `idx_level` (`level`) USING BTREE,
    KEY           `idx_is_disabled` (`is_disabled`) USING BTREE
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci COMMENT ='商品分类表';

CREATE TABLE product_brand
(
    `id`          bigint unsigned  NOT NULL AUTO_INCREMENT COMMENT '主键ID',
    `brand_name`  varchar(100) NOT NULL DEFAULT '' COMMENT '品牌名称',
    `brand_logo`  varchar(500) NOT NULL DEFAULT '' COMMENT '品牌logo',
    `sort`        int unsigned     NOT NULL DEFAULT 0 COMMENT '品牌排序',
    `is_disabled` tinyint unsigned NOT NULL DEFAULT 0 COMMENT '状态：0 未禁用，1 禁用',
    `is_deleted`  tinyint unsigned NOT NULL DEFAULT 0 COMMENT '软删除：0 未删除, 1 删除',
    `create_time` DATETIME              DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time` DATETIME              DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`) USING BTREE,
    KEY           `idx_is_disabled` (`is_disabled`) USING BTREE
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci COMMENT ='商品品牌表';

CREATE TABLE product_attribute_group
(
    `id`          bigint unsigned  NOT NULL AUTO_INCREMENT COMMENT '主键ID',
    `name`        varchar(100) NOT NULL COMMENT '属性组名称',
    `type`        tinyint unsigned NOT NULL COMMENT '属性组类别：1 基础属性, 2 销售属性, 3 仓库属性, 4 物流属性, 5 扩展属性',
    `is_deleted`  tinyint unsigned NOT NULL DEFAULT 0 COMMENT '软删除：0 未删除, 1 删除',
    `create_time` DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`) USING BTREE
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci COMMENT ='商品属性组表';

CREATE TABLE product_attribute
(
    `id`          bigint unsigned  NOT NULL AUTO_INCREMENT COMMENT '主键ID',
    `group_id`    bigint unsigned  NOT NULL COMMENT '属性组ID',
    `category_id` bigint unsigned  NOT NULL COMMENT '分类ID',
    `name`        varchar(64) NOT NULL COMMENT '属性名称',
    `sort`        int unsigned     NOT NULL DEFAULT 0 COMMENT '属性排序',
    `is_deleted`  tinyint unsigned NOT NULL DEFAULT 0 COMMENT '软删除：0 未删除, 1 删除',
    `create_time` DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`) USING BTREE,
    KEY           `idx_group_id` (`group_id`) USING BTREE,
    KEY           `idx_category_id` (`category_id`) USING BTREE
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci COMMENT ='商品属性表';

CREATE TABLE product_attribute_value
(
    `id`          bigint unsigned  NOT NULL AUTO_INCREMENT COMMENT '主键ID',
    `attr_id`     bigint unsigned  NOT NULL COMMENT '属性ID',
    `value`       varchar(128) NOT NULL COMMENT '属性值',
    `sort`        int unsigned     NOT NULL DEFAULT 0 COMMENT '属性排序',
    `is_deleted`  tinyint unsigned NOT NULL DEFAULT 0 COMMENT '软删除：0 未删除, 1 删除',
    `create_time` DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`) USING BTREE,
    KEY           `idx_attr_id` (`attr_id`) USING BTREE
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci COMMENT ='商品属性值表';

CREATE TABLE product_spu
(
    `id`              bigint unsigned  NOT NULL AUTO_INCREMENT COMMENT '主键ID',
    `spu_code`        varchar(64)   NOT NULL COMMENT 'SPU编码，业务唯一，格式：SPU+yyyyMMddHHmmss+四位自增码',
    `title`           varchar(255)  NOT NULL COMMENT '商品标题',
    `sub_title`       varchar(255) DEFAULT '' COMMENT '副标题/卖点',
    `category_id`     bigint unsigned  NOT NULL COMMENT '商品分类id',
    `brand_id`        bigint unsigned  NOT NULL COMMENT '商品品牌id',
    `main_image`      varchar(512)  NOT NULL COMMENT '主图URL',
    `carousel_images` varchar(2048) NOT NULL COMMENT '轮播图',
    `detail_images`   varchar(2048) NOT NULL COMMENT '详情展示图',
    `status`          tinyint unsigned NOT NULL DEFAULT 0 COMMENT '状态: 0 草稿, 1 待上架, 2 已上架, 3 已下架, 4 已售罄',
    `is_deleted`      tinyint unsigned NOT NULL DEFAULT 0 COMMENT '软删除：0 未删除, 1 删除',
    `create_time`     DATETIME     DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time`     DATETIME     DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`) USING BTREE,
    UNIQUE KEY `uk_spu_code` (`spu_code`) USING BTREE,
    KEY               `idx_category_id` (`category_id`) USING BTREE,
    KEY               `idx_brand_id` (`brand_id`) USING BTREE,
    KEY               `idx_status` (`status`) USING BTREE
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci COMMENT ='商品SPU表';

CREATE TABLE product_spu_attribute_rel
(
    `id`          bigint unsigned NOT NULL AUTO_INCREMENT COMMENT '主键ID',
    `spu_id`      bigint unsigned NOT NULL COMMENT '商品SPU ID',
    `attr_id`     bigint unsigned NOT NULL COMMENT '属性ID',
    `attr_val_id` bigint unsigned NOT NULL COMMENT '属性值ID',
    `create_time` DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`) USING BTREE,
    KEY           `idx_spu_id` (`spu_id`) USING BTREE,
    KEY           `idx_attr_id` (`attr_id`) USING BTREE,
    KEY           `idx_attr_val_id` (`attr_val_id`) USING BTREE
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci COMMENT ='商品SPU-属性关联表';

CREATE TABLE product_sku
(
    `id`          bigint unsigned  NOT NULL AUTO_INCREMENT COMMENT '主键ID',
    `spu_id`      bigint unsigned  NOT NULL COMMENT 'SPU ID',
    `sku_code`    varchar(64)    NOT NULL COMMENT 'SKU编码，业务唯一，格式：SKU+yyyyMMddHHmmss+四位自增码',
    `price`       decimal(10, 2) NOT NULL COMMENT '售价',
    `image`       varchar(512)   NOT NULL COMMENT 'SKU图片',
    `weight`      decimal(10, 2) NOT NULL DEFAULT 0.00 COMMENT '重量（kg）',
    `status`      tinyint unsigned NOT NULL DEFAULT 0 COMMENT '状态: 0 草稿, 1 待上架, 2 已上架, 3 已下架, 4 已售罄',
    `is_deleted`  tinyint unsigned NOT NULL DEFAULT 0 COMMENT '软删除：0 未删除, 1 删除',
    `create_time` DATETIME                DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time` DATETIME                DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`) USING BTREE,
    UNIQUE KEY `uk_sku_code` (`sku_code`) USING BTREE,
    KEY           `idx_spu_id` (`spu_id`) USING BTREE,
    KEY           `idx_price` (`price`) USING BTREE,
    KEY           `idx_status` (`status`) USING BTREE
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci COMMENT ='商品SKU表';

CREATE TABLE product_sku_attribute_rel
(
    `id`          bigint unsigned NOT NULL AUTO_INCREMENT COMMENT '主键ID',
    `sku_id`      bigint unsigned NOT NULL COMMENT 'SKU ID',
    `attr_id`     bigint unsigned NOT NULL COMMENT '属性ID',
    `attr_val_id` bigint unsigned NOT NULL COMMENT '属性值ID',
    `create_time` DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`) USING BTREE,
    UNIQUE KEY `idx_sku_attr_` (`sku_id`, `attr_id`) USING BTREE,
    KEY           `idx_attr_val_id` (`attr_val_id`) USING BTREE
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci COMMENT ='商品SKU-属性关联表';


CREATE TABLE `store`
(
    `id`            bigint unsigned  NOT NULL AUTO_INCREMENT COMMENT '主键ID',
    `store_name`    varchar(100)  NOT NULL COMMENT '店铺名称',
    `store_logo`    varchar(512)  NOT NULL DEFAULT '' COMMENT '店铺 logo',
    `store_desc`    varchar(500)  NOT NULL DEFAULT '' COMMENT '店铺简介',
    `store_type`    tinyint unsigned NOT NULL DEFAULT '1' COMMENT '店铺类型：1 个人店，2 企业店，3 旗舰店',
    `owner_user_id` bigint unsigned  NOT NULL DEFAULT '0' COMMENT '商家账号 ID',
    `fans_count`    int unsigned     NOT NULL DEFAULT '0' COMMENT '粉丝数',
    `product_count` int unsigned     NOT NULL DEFAULT '0' COMMENT '在售商品数',
    `rating`        decimal(2, 1) NOT NULL DEFAULT '5.0' COMMENT '店铺评分（0.0~5.0）',
    `location`      varchar(100)  NOT NULL DEFAULT '' COMMENT '发货地',
    `is_disabled`   tinyint unsigned NOT NULL DEFAULT '0' COMMENT '状态：0 未禁用，1 禁用',
    `is_deleted`    tinyint unsigned NOT NULL DEFAULT '0' COMMENT '软删除：0 未删除，1 删除',
    `create_time`   datetime               DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time`   datetime               DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`) USING BTREE,
    KEY             `idx_owner_user_id` (`owner_user_id`) USING BTREE,
    KEY             `idx_is_disabled` (`is_disabled`) USING BTREE
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci COMMENT = '商家店铺表';

CREATE TABLE `cart`
(
    `id`          bigint unsigned  NOT NULL AUTO_INCREMENT COMMENT '主键ID',
    `user_id`     bigint unsigned  NOT NULL COMMENT '用户 ID',
    `store_id`    bigint unsigned  NOT NULL DEFAULT '0' COMMENT '商家店铺 ID',
    `spu_id`      bigint unsigned  NOT NULL COMMENT '商品 SPU ID',
    `sku_id`      bigint unsigned  NOT NULL COMMENT '商品 SKU ID',
    `quantity`    int unsigned     NOT NULL DEFAULT '1' COMMENT '购买数量',
    `is_deleted`  tinyint unsigned NOT NULL DEFAULT '0' COMMENT '软删除：0 未删除，1 删除',
    `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`) USING BTREE,
    UNIQUE KEY `uk_user_sku` (`user_id`, `sku_id`) USING BTREE,
    KEY           `idx_user_id` (`user_id`) USING BTREE,
    KEY           `idx_store_id` (`store_id`) USING BTREE
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci COMMENT = '购物车表';