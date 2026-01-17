package com.demo.om.order.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.math.BigDecimal;

@Data
public class OrderDTO {
    @NotNull(message = "用户ID不能为空")
    private long userId;

    @NotNull(message = "商品ID不能为空")
    private long productId;

    @NotNull(message = "订单金额不能为空")
    private BigDecimal amount;
}
