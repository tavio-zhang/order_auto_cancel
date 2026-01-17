package com.demo.om.order.mapper;

import com.demo.om.order.entity.Order;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface OrderMapper {
    /**
     * 创建订单
     */
    int createOrder(Order order);

    /**
     * 支付订单（只能支付待支付状态的订单）
     */
    int payOrder(@Param("payId") Long payId);

    /**
     * 取消订单（只能取消待支付状态的订单）
     */
    int cancelOrder(@Param("orderId") Long orderId);

    /**
     * 根据支付ID查询订单
     */
    Order getByPayId(@Param("payId") Long payId);

    /**
     * 根据订单ID查询订单
     */
    Order getByOrderId(Long orderId);
}
