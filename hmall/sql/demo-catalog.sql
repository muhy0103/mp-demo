SET NAMES utf8mb4;
-- Dedicated course demo schemas; rerun without overwriting existing rows.

CREATE DATABASE IF NOT EXISTS `hmall_demo_item` DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci;

USE `hmall_demo_item`;


CREATE TABLE IF NOT EXISTS `item` (
    `id`            BIGINT       NOT NULL AUTO_INCREMENT COMMENT '商品id',
    `name`          VARCHAR(200) NOT NULL DEFAULT '' COMMENT '商品名称',
    `price`         INT          NOT NULL DEFAULT 0 COMMENT '价格（分）',
    `stock`         INT          NOT NULL DEFAULT 0 COMMENT '库存',
    `image`         VARCHAR(500)          DEFAULT NULL COMMENT '商品图片',
    `category`      VARCHAR(100)          DEFAULT NULL COMMENT '类目名称',
    `brand`         VARCHAR(100)          DEFAULT NULL COMMENT '品牌名称',
    `spec`          VARCHAR(200)          DEFAULT NULL COMMENT '规格',
    `sold`          INT          NOT NULL DEFAULT 0 COMMENT '销量',
    `comment_count` INT          NOT NULL DEFAULT 0 COMMENT '评价数',
    `is_ad`         TINYINT(1)   NOT NULL DEFAULT 0 COMMENT '是否推广：1是 0否',
    `status`        INT          NOT NULL DEFAULT 1 COMMENT '状态：1上架 2下架 3删除',
    `create_time`   DATETIME(6)              DEFAULT CURRENT_TIMESTAMP(6) COMMENT '创建时间',
    `update_time`   DATETIME(6)              DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6) COMMENT '更新时间',
    PRIMARY KEY (`id`),
    KEY `idx_status` (`status`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '商品表';

CREATE TABLE IF NOT EXISTS demo_seed (name VARCHAR(64) PRIMARY KEY) ENGINE=InnoDB;
START TRANSACTION;
INSERT IGNORE INTO demo_seed(name) VALUES ('item-v1');
SET @seed_new = ROW_COUNT();
INSERT IGNORE INTO `item` (`id`, `name`, `price`, `stock`, `image`, `category`, `brand`, `spec`, `sold`, `comment_count`, `is_ad`, `status`)
SELECT * FROM (VALUES ROW(1, '华为 Mate 60 Pro', 699900, 100,
        '/products/huawei-mate-60-pro.jpg', '手机', '华为', '{"规格": "12GB+512GB 雅丹黑"}', 1200, 320, 1, 1),
       ROW(2, '小米 14', 429900, 200,
        '/products/xiaomi-14.jpg', '手机', '小米', '{"规格": "12GB+256GB 黑色"}', 2300, 560, 1, 1),
       ROW(3, 'iPhone 15 Pro', 899900, 50,
        '/products/apple-iphone-15-pro.jpg', '手机', 'Apple', '{"规格": "256GB 原色钛金属"}', 800, 210, 0, 1),
       ROW(4, 'OPPO Find X7', 499900, 80,
        '/products/oppo-find-x7.jpg', '手机', 'OPPO', '{"规格": "16GB+512GB 大漠银月"}', 600, 150, 0, 1),
       ROW(5, 'vivo X100 Pro', 649900, 60,
        '/products/vivo-x100-pro.jpg', '手机', 'vivo', '{"规格": "16GB+1TB 星迹蓝"}', 500, 120, 0, 1),
       ROW(6, '荣耀 Magic6 Pro', 569900, 90,
        '/products/honor-magic6-pro.jpg', '手机', '荣耀', '{"规格": "16GB+512GB 绒黑色"}', 700, 180, 1, 1),
       ROW(7, '三星 Galaxy S24 Ultra', 969900, 30,
        '/products/samsung-galaxy-s24-ultra-5g-sm-s928.jpg', '手机', '三星', '{"规格": "12GB+512GB 钛灰"}', 300, 80, 0, 1),
       ROW(8, '一加 12', 479900, 70,
        '/products/oneplus-12.jpg', '手机', '一加', '{"规格": "16GB+512GB 岩板绿"}', 400, 90, 0, 1),
       ROW(9, 'Redmi K70 Pro', 329900, 150,
        '/products/xiaomi-redmi-k70-pro.jpg', '手机', '小米', '{"规格": "12GB+256GB 墨羽"}', 1500, 400, 0, 1),
       ROW(10, '魅族 21', 339900, 120,
        '/products/meizu-21.jpg', '手机', '魅族', '{"规格": "12GB+256GB 定白"}', 200, 60, 0, 2)) AS initial_rows WHERE @seed_new = 1;
COMMIT;

CREATE DATABASE IF NOT EXISTS `hmall_demo_cart` DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci;

USE `hmall_demo_cart`;


CREATE TABLE IF NOT EXISTS `cart` (
    `id`          BIGINT       NOT NULL AUTO_INCREMENT COMMENT '购物车条目id',
    `user_id`     BIGINT       NOT NULL COMMENT '用户id',
    `item_id`     BIGINT       NOT NULL COMMENT '商品id',
    `num`         INT          NOT NULL DEFAULT 1 COMMENT '购买数量',
    `name`        VARCHAR(200) NOT NULL DEFAULT '' COMMENT '商品标题',
    `spec`        VARCHAR(200)          DEFAULT NULL COMMENT '商品动态属性键值集',
    `price`       INT          NOT NULL DEFAULT 0 COMMENT '价格（分）',
    `image`       VARCHAR(500)          DEFAULT NULL COMMENT '商品图片',
    `create_time` DATETIME(6)              DEFAULT CURRENT_TIMESTAMP(6) COMMENT '创建时间',
    `update_time` DATETIME(6)              DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6) COMMENT '更新时间',
    PRIMARY KEY (`id`),
    KEY `idx_user_id` (`user_id`),
    UNIQUE KEY `idx_user_item` (`user_id`, `item_id`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '购物车表';

CREATE TABLE IF NOT EXISTS demo_seed (name VARCHAR(64) PRIMARY KEY) ENGINE=InnoDB;
START TRANSACTION;
INSERT IGNORE INTO demo_seed(name) VALUES ('cart-v1');
SET @seed_new = ROW_COUNT();
INSERT IGNORE INTO `cart` (`user_id`, `item_id`, `num`, `name`, `spec`, `price`, `image`)
SELECT * FROM (VALUES ROW(1, 1, 1, '华为 Mate 60 Pro', '{"规格": "12GB+512GB 雅丹黑"}', 699900,
        '/products/huawei-mate-60-pro.jpg'),
       ROW(1, 2, 2, '小米 14', '{"规格": "12GB+256GB 黑色"}', 429900,
        '/products/xiaomi-14.jpg'),
       ROW(1, 3, 1, 'iPhone 15 Pro', '{"规格": "256GB 原色钛金属"}', 899900,
        '/products/apple-iphone-15-pro.jpg')) AS initial_rows WHERE @seed_new = 1;
COMMIT;

CREATE TABLE IF NOT EXISTS cart_owner (user_id BIGINT PRIMARY KEY) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS cart_processed_order (
    order_id BIGINT PRIMARY KEY,
    processed_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB;

USE hmall_demo_item;
CREATE TABLE IF NOT EXISTS undo_log (
    branch_id BIGINT NOT NULL, xid VARCHAR(128) NOT NULL, context VARCHAR(128) NOT NULL,
    rollback_info LONGBLOB NOT NULL, log_status INT NOT NULL,
    log_created DATETIME(6) NOT NULL, log_modified DATETIME(6) NOT NULL,
    UNIQUE KEY ux_undo_log (xid, branch_id)
) ENGINE=InnoDB;
