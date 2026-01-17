package com.demo.om.order.service.impl;

import com.alibaba.fastjson2.JSON;
import com.demo.om.common.ApiException;
import com.demo.om.common.MultiDelayMessage;
import com.demo.om.config.RabbitMQConfig;
import com.demo.om.order.dto.OrderDTO;
import com.demo.om.order.entity.MqMessage;
import com.demo.om.order.entity.Order;
import com.demo.om.order.mapper.MqMessageMapper;
import com.demo.om.order.mapper.OrderMapper;
import com.demo.om.order.mapper.ProductMapper;
import com.demo.om.order.service.OrderService;
import com.demo.om.util.SnowflakeIdUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.connection.CorrelationData;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
public class OrderServiceImpl implements OrderService {

    private final OrderMapper orderMapper;
    private final ProductMapper productMapper;
    private final RabbitTemplate rabbitTemplate;
    private final MqMessageMapper mqMessageMapper;

    @Value("${app.domain}")
    private String domain;

    @Override
    @Transactional(rollbackFor = {ApiException.class, Exception.class})
    public String createOrder(OrderDTO orderInfo) {
        // 1. 扣减库存, 仅作示例，库存仅减1
        int rows = productMapper.reduceStock(orderInfo.getProductId());
        if (rows == 0) {
            log.warn("库存不足, productId={}", orderInfo.getProductId());
            throw new ApiException(ApiException.ApiError.INSUFFICIENT_STOCK);
        }

        // 2. 创建订单
        long orderId = SnowflakeIdUtil.generateId();
        long payId = SnowflakeIdUtil.generateId();
        Order order = new Order()
                .setOrderId(orderId)
                .setUserId(orderInfo.getUserId())
                .setProductId(orderInfo.getProductId())
                .setAmount(orderInfo.getAmount())
                .setPayId(payId)
                .setStatus(0);
        int orderRows = orderMapper.createOrder(order);
        if (orderRows == 0) {
            log.error("创建订单失败, orderInfo={}", orderInfo);
            throw new ApiException(ApiException.ApiError.ORDER_CREATION_FAILED);
        }

        // 3. 发送延时消息
        MultiDelayMessage<Long> msg = MultiDelayMessage.of(orderId, RabbitMQConfig.DELAY_LEVELS);

        CorrelationData correlationData = new CorrelationData(String.valueOf(orderId));
        rabbitTemplate.convertAndSend(
                RabbitMQConfig.ORDER_DELAY_EXCHANGE,
                RabbitMQConfig.ORDER_CANCEL_ROUTING_KEY,
                msg,
                message -> {
                    message.getMessageProperties().setDelayLong(msg.removeNextDelay());
                    return message;
                }, correlationData
        );
        try {
            correlationData.getFuture().get();
            log.info("订单延时消息发送成功, orderId={}", orderId);

            // 3.1保存消息到数据库
            MqMessage mqMessage = new MqMessage()
                    .setMessageId(orderId)
                    .setMessageContent(JSON.toJSONString(msg))
                    .setExchange(RabbitMQConfig.ORDER_DELAY_EXCHANGE)
                    .setRoutingKey(RabbitMQConfig.ORDER_CANCEL_ROUTING_KEY)
                    .setStatus(0);
            mqMessageMapper.insertMessage(mqMessage);
        } catch (Exception e) {
            // 消息发送失败，抛出异常回滚事务
            log.error("订单延时消息发送失败, orderId={}", orderId, e);
            throw new ApiException(ApiException.ApiError.APP_ERROR);
        }

        // 4. 返回支付链接
        return String.format("%s/pay/pay_%d", domain, payId);
    }

    @Override
    @Transactional(rollbackFor = {ApiException.class, Exception.class})
    public void payOrder(Long payId) {
        // 1. 查询订单信息
        Order order = orderMapper.getByPayId(payId);
        if (order == null) {
            log.error("订单不存在, payId={}", payId);
            throw new ApiException(ApiException.ApiError.ORDER_PAYMENT_FAILED);
        }

        // 2. 更新订单状态
        int payRows = orderMapper.payOrder(payId);
        if (payRows == 0) {
            log.error("支付订单失败, payId={}", payId);
            throw new ApiException(ApiException.ApiError.ORDER_PAYMENT_FAILED);
        }

        log.info("支付成功, payId={}, orderId={}", payId, order.getOrderId());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean cancelOrder(Long orderId) {
        // 1. 取消订单（只取消待支付状态的订单）
        int rows = orderMapper.cancelOrder(orderId);
        if (rows == 0) {
            log.info("订单无法取消(已支付或已取消), orderId={}", orderId);
            return false;
        }

        // 2. 恢复库存
        Order orderInfo = orderMapper.getByOrderId(orderId);
        int stockRows = productMapper.restoreStock(orderInfo.getProductId());
        if (stockRows == 0) {
            log.warn("恢复库存失败, productId={}", orderInfo.getProductId());
        }

        log.info("订单已自动取消, orderId={}, 库存已恢复", orderId);
        return true;
    }
}
