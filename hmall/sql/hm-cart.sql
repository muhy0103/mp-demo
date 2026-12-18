-- ============================================================
-- hmall 购物车库（黑马微服务 day01 服务拆分 / day02 远程调用）
-- 数据库：hm-cart    表：cart
-- 说明：user_id = 1 是测试用户；item_id 对应 hm-item 库中的商品
-- ============================================================

CREATE DATABASE IF NOT EXISTS `hm-cart` DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci;

USE `hm-cart`;

DROP TABLE IF EXISTS `cart`;

CREATE TABLE `cart` (
    `id`          BIGINT       NOT NULL AUTO_INCREMENT COMMENT '购物车条目id',
    `user_id`     BIGINT       NOT NULL COMMENT '用户id',
    `item_id`     BIGINT       NOT NULL COMMENT '商品id',
    `num`         INT          NOT NULL DEFAULT 1 COMMENT '购买数量',
    `name`        VARCHAR(200) NOT NULL DEFAULT '' COMMENT '商品标题',
    `spec`        VARCHAR(200)          DEFAULT NULL COMMENT '商品动态属性键值集',
    `price`       INT          NOT NULL DEFAULT 0 COMMENT '价格（分）',
    `image`       VARCHAR(500)          DEFAULT NULL COMMENT '商品图片',
    `create_time` DATETIME              DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time` DATETIME              DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    KEY `idx_user_id` (`user_id`),
    KEY `idx_user_item` (`user_id`, `item_id`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '购物车表';

INSERT INTO `cart` (`user_id`, `item_id`, `num`, `name`, `spec`, `price`, `image`)
VALUES (1, 1, 1, '华为 Mate 60 Pro', '12GB+512GB 雅丹黑', 699900,
        'https://img.alicdn.com/imgextra/i1/O1CN01mate60.jpg'),
       (1, 2, 2, '小米 14', '12GB+256GB 黑色', 429900,
        'https://img.alicdn.com/imgextra/i2/O1CN01mi14.jpg'),
       (1, 3, 1, 'iPhone 15 Pro', '256GB 原色钛金属', 899900,
        'https://img.alicdn.com/imgextra/i3/O1CN01ip15pro.jpg');
