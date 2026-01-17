package com.demo.om.consumer;

import com.alibaba.fastjson2.JSON;
import com.demo.om.common.ApiException;
import com.demo.om.common.MultiDelayMessage;
import com.demo.om.config.RabbitMQConfig;
import com.demo.om.order.entity.MqMessage;
import com.demo.om.order.entity.Order;
import com.demo.om.order.mapper.MqMessageMapper;
import com.demo.om.order.mapper.OrderMapper;
import com.demo.om.order.service.OrderService;
import com.rabbitmq.client.Channel;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.amqp.rabbit.connection.CorrelationData;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.io.IOException;
import java.time.Duration;
import java.time.LocalDateTime;

@Slf4j
@Component
@RequiredArgsConstructor
public class MsgConsumer {
    private final OrderService orderService;
    private final OrderMapper orderMapper;
    private final RabbitTemplate rabbitTemplate;
    private final MqMessageMapper mqMessageMapper;

    @RabbitListener(queues = RabbitMQConfig.ORDER_CANCEL_QUEUE)
    @Transactional(rollbackFor = {Exception.class})
    public void handleOrderCancel(MultiDelayMessage<Long> msg, Message amqpMessage, Channel channel) throws IOException {
        // 获取消息的 deliveryTag
        long deliveryTag = amqpMessage.getMessageProperties().getDeliveryTag();
        Long orderId = msg.getData();
        Order orderInfo = orderMapper.getByOrderId(orderId);
        // 情况1. 订单不存在，直接返回
        if (orderInfo == null) {
            log.warn("订单不存在, orderId={}", orderId);
            // 更新消息状态为已处理
            mqMessageMapper.updateMessageStatus(orderId, 1);
            channel.basicAck(deliveryTag, false);
            return;
        }

        // 情况2. 订单已支付，直接返回
        if (orderInfo.getStatus() != 0) {
            log.info("订单非待支付订单, orderId={}", orderId);
            // 更新消息状态为已处理
            mqMessageMapper.updateMessageStatus(orderId, 1);
            channel.basicAck(deliveryTag, false);
            return;
        }

        // 情况3. 订单未支付，取消订单
        Long delayMs = msg.removeNextDelay();
        long orderAge = Duration.between(orderInfo.getCreateTime(), LocalDateTime.now()).toMinutes();
        if (delayMs == null || orderAge >= 30) {
            log.info("订单超过30分钟未支付, 取消订单, orderId={}", orderId);
            orderService.cancelOrder(orderId);
            // 更新消息状态为已处理
            mqMessageMapper.updateMessageStatus(orderId, 1);
            channel.basicAck(deliveryTag, false);
            return;
        }

        // 情况4. 订单未超过30分钟未支付，重新发送延时消息
        channel.basicAck(deliveryTag, false);
        CorrelationData correlationData = new CorrelationData(String.valueOf(orderId));
        log.info("订单未超过30分钟未支付, 重新发送延时消息, orderId={}, nextDelayMs={}", orderId, delayMs);
        rabbitTemplate.convertAndSend(
                RabbitMQConfig.ORDER_DELAY_EXCHANGE,
                RabbitMQConfig.ORDER_CANCEL_ROUTING_KEY,
                msg,
                message -> {
                    message.getMessageProperties().setDelayLong(delayMs);
                    return message;
                },
                correlationData
        );
        try {
            correlationData.getFuture().get();
            log.info("订单延时消息发送成功, orderId={}", orderId);
        } catch (Exception e) {
            log.error("订单延时消息发送失败, orderId={}", orderId, e);
            // 更新消息状态为发送失败,定时任务兜底重发
            mqMessageMapper.updFailedMessage(orderId, JSON.toJSONString(msg));
        }
    }

}
