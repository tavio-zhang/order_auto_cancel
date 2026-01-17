package com.demo.om.task;

import com.alibaba.fastjson2.JSON;
import com.demo.om.common.MultiDelayMessage;
import com.demo.om.config.RabbitMQConfig;
import com.demo.om.order.entity.MqMessage;
import com.demo.om.order.mapper.MqMessageMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.connection.CorrelationData;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.List;

/**
 * 消息重试定时任务
 * 定期扫描本地消息表，重试发送失败的消息
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class MessageRetryTask {

    private final MqMessageMapper mqMessageMapper;
    private final RabbitTemplate rabbitTemplate;
    private final TransactionTemplate transactionTemplate;

    /**
     * 每分钟执行一次，重试发送失败的消息
     */
    @Scheduled(fixedDelay = 60000)
    public void retryFailedMessages() {
        log.debug("开始执行消息重试任务...");
        try {
            List<MqMessage> mqMsgList = mqMessageMapper.getFailCase();
            for (MqMessage mqMessage : mqMsgList) {
                transactionTemplate.executeWithoutResult(status -> {
                    sendFailedOrderMsg(mqMessage);
                });
            }
        } catch (Exception e) {
            log.error("消息重试任务执行失败", e);
        }
    }

    public void sendFailedOrderMsg(MqMessage mqMessage) {
        Long orderId = mqMessage.getMessageId();
        CorrelationData correlationData = new CorrelationData(String.valueOf(orderId));
        MultiDelayMessage msg = JSON.parseObject(mqMessage.getMessageContent(), MultiDelayMessage.class);

        rabbitTemplate.convertAndSend(
                RabbitMQConfig.ORDER_DELAY_EXCHANGE,
                RabbitMQConfig.ORDER_CANCEL_ROUTING_KEY,
                msg,
                // 如果有下一次延时则设置延时，否则设置为0
                message -> {
                    message.getMessageProperties().setDelayLong(msg.removeNextDelay() != null ? msg.removeNextDelay() : 0L);
                    return message;
                }, correlationData
        );
        try {
            correlationData.getFuture().get();
            mqMessageMapper.updateMessageStatus(orderId, 0);
            log.info("订单延时消息重试发送成功, orderId={}", orderId);
        } catch (Exception e) {
            // 消息发送失败，人工排查
            log.error("订单延时消息重试发送失败, orderId={}", orderId, e);
        }
    }
}
