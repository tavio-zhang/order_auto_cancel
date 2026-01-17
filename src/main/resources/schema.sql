
-- 创建订单表, 仅做测试实例,实际需把商品ID与订单ID单独表关联, 支付服务单独表关联，此次简化处理,一个订单一个商品
CREATE TABLE IF NOT EXISTS `order_info` (
    `order_id` BIGINT NOT NULL COMMENT '订单ID',
    `user_id` BIGINT NOT NULL COMMENT '用户ID',
    `product_id` BIGINT NOT NULL COMMENT '商品ID',
    `amount` DECIMAL(10,2) NOT NULL COMMENT '订单金额',
    `pay_id` BIGINT  NOT NULL COMMENT '支付流水号',
    `status` TINYINT NOT NULL DEFAULT 0 COMMENT '订单状态: 0-待支付, 1-已支付, 2-已取消',
    `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`order_id`)
);

-- 商品库存表
CREATE TABLE IF NOT EXISTS `product` (
    `product_id` BIGINT NOT NULL COMMENT '商品ID',
    `stock` INT NOT NULL DEFAULT 0 COMMENT '库存数量',
    `amount` DECIMAL(10,2) NOT NULL COMMENT '商品单价',
    `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`product_id`)
);

INSERT INTO `product` (`product_id`, `stock`, `amount`) VALUES
(1001, 100, 29.99),
(1002, 50, 49.99),
(1003, 200, 9.99);

-- mq消息表
CREATE TABLE IF NOT EXISTS `mq_message`
(
    `message_id`      BIGINT       NOT NULL COMMENT '消息ID',
    `message_content` TEXT         NOT NULL COMMENT '消息内容JSON',
    `exchange`        VARCHAR(128) NOT NULL COMMENT '交换机名称',
    `routing_key`     VARCHAR(128) NOT NULL COMMENT '路由键',
    `status`          TINYINT      NOT NULL DEFAULT 0 COMMENT '消息状态: 0-待发送, 1-已发送, 2-发送失败',
    `create_time`     DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time`     DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`message_id`)
);
