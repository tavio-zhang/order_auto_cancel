package com.demo.om.order.entity;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
public class Product {
    private long productId;

    private int stock;

    private BigDecimal amount;

    private LocalDateTime createTime;

    private LocalDateTime updateTime;
}