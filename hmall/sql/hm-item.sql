-- ============================================================
-- hmall 商品库（黑马微服务 day01 服务拆分）
-- 数据库：hm-item    表：item
-- 说明：价格为「分」，例如 699900 表示 6999.00 元
-- ============================================================

CREATE DATABASE IF NOT EXISTS `hm-item` DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci;

USE `hm-item`;

DROP TABLE IF EXISTS `item`;

CREATE TABLE `item` (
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
    `create_time`   DATETIME              DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time`   DATETIME              DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    KEY `idx_status` (`status`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '商品表';

INSERT INTO `item` (`id`, `name`, `price`, `stock`, `image`, `category`, `brand`, `spec`, `sold`, `comment_count`, `is_ad`, `status`)
VALUES (1, '华为 Mate 60 Pro', 699900, 100,
        'https://img.alicdn.com/imgextra/i1/O1CN01mate60.jpg', '手机', '华为', '12GB+512GB 雅丹黑', 1200, 320, 1, 1),
       (2, '小米 14', 429900, 200,
        'https://img.alicdn.com/imgextra/i2/O1CN01mi14.jpg', '手机', '小米', '12GB+256GB 黑色', 2300, 560, 1, 1),
       (3, 'iPhone 15 Pro', 899900, 50,
        'https://img.alicdn.com/imgextra/i3/O1CN01ip15pro.jpg', '手机', 'Apple', '256GB 原色钛金属', 800, 210, 0, 1),
       (4, 'OPPO Find X7', 499900, 80,
        'https://img.alicdn.com/imgextra/i4/O1CN01oppo.jpg', '手机', 'OPPO', '16GB+512GB 大漠银月', 600, 150, 0, 1),
       (5, 'vivo X100 Pro', 649900, 60,
        'https://img.alicdn.com/imgextra/i5/O1CN01vivo.jpg', '手机', 'vivo', '16GB+1TB 星迹蓝', 500, 120, 0, 1),
       (6, '荣耀 Magic6 Pro', 569900, 90,
        'https://img.alicdn.com/imgextra/i6/O1CN01honor.jpg', '手机', '荣耀', '16GB+512GB 绒黑色', 700, 180, 1, 1),
       (7, '三星 Galaxy S24 Ultra', 969900, 30,
        'https://img.alicdn.com/imgextra/i7/O1CN01samsung.jpg', '手机', '三星', '12GB+512GB 钛灰', 300, 80, 0, 1),
       (8, '一加 12', 479900, 70,
        'https://img.alicdn.com/imgextra/i8/O1CN01oneplus.jpg', '手机', '一加', '16GB+512GB 岩板绿', 400, 90, 0, 1),
       (9, 'Redmi K70 Pro', 329900, 150,
        'https://img.alicdn.com/imgextra/i9/O1CN01redmi.jpg', '手机', '小米', '12GB+256GB 墨羽', 1500, 400, 0, 1),
       (10, '魅族 21', 339900, 120,
        'https://img.alicdn.com/imgextra/i10/O1CN01meizu.jpg', '手机', '魅族', '12GB+256GB 定白', 200, 60, 0, 2);
