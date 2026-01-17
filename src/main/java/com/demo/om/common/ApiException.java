package com.demo.om.common;

import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public class ApiException extends RuntimeException {
    private Integer code;

    private String message;

    public ApiException(ApiError error) {
        this.code = error.getCode();
        this.message = error.getMessage();
    }

    @AllArgsConstructor
    @Getter
    public enum ApiError {
        INSUFFICIENT_STOCK(1001, "库存不足"),
        ORDER_CREATION_FAILED(1002, "订单创建失败"),
        INVALID_PAY_ID(1003, "无效的支付ID"),
        ORDER_PAYMENT_FAILED(1004, "订单支付失败"),
        APP_ERROR(1005, "应用异常"),


        ;

        private final Integer code;
        private final String message;
    }
}
