package com.demo.om.common;

import lombok.Data;
import lombok.experimental.Accessors;

@Data
@Accessors(chain = true)
public class ApiResp<T> {

    // 状态码
    private Integer code;

    // 消息
    private String message;

    // 数据
    private T data;

    // 时间戳
    private Long timestamp;

    private ApiResp() {
        this.timestamp = System.currentTimeMillis();
    }

    public static <T> ApiResp<T> success() {
        return new ApiResp<T>()
                .setCode(200)
                .setMessage("success");
    }

    public static <T> ApiResp<T> success(T data) {
        return new ApiResp<T>()
                .setCode(200)
                .setMessage("success")
                .setData(data);
    }

    public static <T> ApiResp<T> fail(String message) {
        return new ApiResp<T>()
                .setCode(500)
                .setMessage(message);
    }

    public static <T> ApiResp<T> fail(Integer code, String message) {
        return new ApiResp<T>()
                .setCode(code)
                .setMessage(message);
    }

    public static <T> ApiResp<T> fail(ApiException seckillException) {
        return new ApiResp<T>()
                .setCode(seckillException.getCode())
                .setMessage(seckillException.getMessage());
    }
}