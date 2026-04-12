CREATE DATABASE IF NOT EXISTS flashmall;
USE flashmall;

CREATE TABLE IF NOT EXISTS `user` (
    `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '用户ID',
    `username` VARCHAR(64) NOT NULL COMMENT '用户名',
    `password` VARCHAR(128) NOT NULL COMMENT '密码',
    `nickname` VARCHAR(64) DEFAULT NULL COMMENT '昵称',
    `phone` VARCHAR(20) DEFAULT NULL COMMENT '手机号',
    `email` VARCHAR(64) DEFAULT NULL COMMENT '邮箱',
    `status` TINYINT DEFAULT 1 COMMENT '状态：0-禁用，1-启用',
    `create_time` DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_username` (`username`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户表';

CREATE TABLE IF NOT EXISTS `goods` (
    `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '商品ID',
    `name` VARCHAR(64) NOT NULL COMMENT '商品名称',
    `title` VARCHAR(128) DEFAULT NULL COMMENT '商品标题',
    `img` VARCHAR(256) DEFAULT NULL COMMENT '商品图片',
    `detail` LONGTEXT DEFAULT NULL COMMENT '商品详情',
    `price` DECIMAL(10,2) DEFAULT '0.00' COMMENT '商品单价',
    `stock` INT DEFAULT '0' COMMENT '商品库存',
    `create_time` DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='商品表';

INSERT INTO `goods` (`name`, `title`, `img`, `detail`, `price`, `stock`) VALUES 
('iPhone 15', 'Apple iPhone 15 128G 黑色', 'iphone15.jpg', '超瓷晶面板，A16 仿生芯片', 5999.00, 100),
('MacBook Air', 'Apple MacBook Air M2 13.6寸 8G+256G', 'macbook.jpg', '搭载 M2 芯片，轻盈而强大', 8999.00, 50);

-- Order tables for sharding (example for 2 databases and 2 tables each)
CREATE TABLE IF NOT EXISTS `order_0` (
    `id` BIGINT NOT NULL COMMENT '订单ID',
    `user_id` BIGINT NOT NULL COMMENT '用户ID',
    `goods_id` BIGINT NOT NULL COMMENT '商品ID',
    `price` DECIMAL(10,2) DEFAULT '0.00' COMMENT '订单金额',
    `status` TINYINT DEFAULT 0 COMMENT '订单状态：0-未支付，1-已支付，2-已取消',
    `create_time` DATETIME DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='订单表0';

CREATE TABLE IF NOT EXISTS `order_1` (
    `id` BIGINT NOT NULL COMMENT '订单ID',
    `user_id` BIGINT NOT NULL COMMENT '用户ID',
    `goods_id` BIGINT NOT NULL COMMENT '商品ID',
    `price` DECIMAL(10,2) DEFAULT '0.00' COMMENT '订单金额',
    `status` TINYINT DEFAULT 0 COMMENT '订单状态：0-未支付，1-已支付，2-已取消',
    `create_time` DATETIME DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='订单表1';
