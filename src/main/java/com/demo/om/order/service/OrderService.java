package com.demo.om.order.service;

import com.demo.om.order.dto.OrderDTO;
import jakarta.validation.Valid;

public interface OrderService {
    String createOrder(@Valid OrderDTO orderInfo);

    void payOrder(Long payId);

    /**
     * 取消订单（超时未支付自动取消）
     * @param orderId 订单ID
     * @return 是否取消成功
     */
    boolean cancelOrder(Long orderId);
}
