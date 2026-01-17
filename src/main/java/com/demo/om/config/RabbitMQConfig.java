package com.demo.om.config;

import org.springframework.amqp.core.*;
import org.springframework.amqp.rabbit.connection.ConnectionFactory;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.HashMap;
import java.util.Map;

/**
 * RabbitMQ配置 - 使用延时队列插件实现订单延迟关闭（看门狗机制）
 * 需要安装 rabbitmq_delayed_message_exchange 插件
 * 递增延迟检查：20s -> 20s -> 25s -> 30s -> ... -> 10min，总计30分钟，之后直接取消订单
 */
@Configuration
public class RabbitMQConfig {

    public static final String ORDER_DELAY_EXCHANGE = "order.delay.exchange";
    public static final String ORDER_CANCEL_QUEUE = "order.cancel.queue";
    public static final String ORDER_CANCEL_ROUTING_KEY = "order.cancel";

    /**
     * 延迟时间配置（毫秒）- 类似看门狗递增检查
     * 延迟时间数组：20s, 20s, 20s, 20s, 25s, 25s, 25s, 25s, 30s, 30s,
     *               60s, 60s, 2min, 2min, 5min, 5min, 5min, 5min
     * 总计30分钟， 之后订单将被强制取消
     * 此处仅配置前2个20秒，方便测试，可自行配置时间
     */
    public static final Long[] DELAY_LEVELS = {
            20 * 1000L,
            20 * 1000L,
            /*20 * 1000L,
            20 * 1000L,

            25 * 1000L,
            25 * 1000L,
            25 * 1000L,
            25 * 1000L,

            30 * 1000L,
            30 * 1000L,

            60 * 1000L,
            60 * 1000L,

            2 * 60 * 1000L,
            2 * 60 * 1000L,

            5 * 60 * 1000L,
            5 * 60 * 1000L,
            5 * 60 * 1000L,
            5 * 60 * 1000L*/
    };

    /**
     * 消息转换器
     */
    @Bean
    public MessageConverter jsonMessageConverter() {
        return new Jackson2JsonMessageConverter();
    }

    /**
     * RabbitTemplate配置
     */
    @Bean
    public RabbitTemplate rabbitTemplate(ConnectionFactory connectionFactory) {
        RabbitTemplate rabbitTemplate = new RabbitTemplate(connectionFactory);
        rabbitTemplate.setMessageConverter(jsonMessageConverter());
        rabbitTemplate.setMandatory(true);
        return rabbitTemplate;
    }

    /**
     * 延时交换机 - 使用 x-delayed-message 类型
     * 需要安装 rabbitmq_delayed_message_exchange 插件
     */
    @Bean
    public CustomExchange orderDelayExchange() {
        Map<String, Object> args = new HashMap<>();
        args.put("x-delayed-type", "direct");
        return new CustomExchange(ORDER_DELAY_EXCHANGE, "x-delayed-message", true, false, args);
    }

    /**
     * 订单检查队列
     */
    @Bean
    public Queue orderCancelQueue() {
        return QueueBuilder.durable(ORDER_CANCEL_QUEUE).build();
    }

    /**
     * 绑定队列到延时交换机
     */
    @Bean
    public Binding orderCancelBinding() {
        return BindingBuilder.bind(orderCancelQueue())
                .to(orderDelayExchange())
                .with(ORDER_CANCEL_ROUTING_KEY)
                .noargs();
    }
}
