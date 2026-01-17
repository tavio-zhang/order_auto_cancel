package com.demo.om.order.entity;

import lombok.Data;
import lombok.experimental.Accessors;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@Accessors(chain = true)
public class Order {
    private long orderId;

    private long userId;

    private long productId;

    private long payId;

    private BigDecimal amount;

    private Integer status; // 0-待支付, 1-已支付, 2-已取消

    private LocalDateTime createTime;

    private LocalDateTime updateTime;
}