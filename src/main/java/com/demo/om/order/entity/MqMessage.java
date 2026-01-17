package com.demo.om.order.entity;

import lombok.Data;
import lombok.experimental.Accessors;

import java.time.LocalDateTime;

@Data
@Accessors(chain = true)
public class MqMessage {
    private Long messageId;

    private String messageContent;

    private String exchange;

    private String routingKey;

    private int status; // 0.待确认 1.已确认 2.已失败

    private LocalDateTime createTime;

    private LocalDateTime updateTime;
}
