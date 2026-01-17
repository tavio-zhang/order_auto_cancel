package com.demo.om.order.service.impl;

import com.demo.om.common.ApiException;
import com.demo.om.order.service.OrderService;
import com.demo.om.order.service.PayService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
public class PayServiceImpl implements PayService {

    private final OrderService orderService;

    @Override
    public void pay(String payNo) {
        if (payNo == null || !payNo.startsWith("pay_")) {
            log.warn("无效的支付ID: {}", payNo);
            throw new ApiException(ApiException.ApiError.INVALID_PAY_ID);
        }

        long payId = Long.parseLong(payNo.substring("pay_".length()));
        // 模拟支付逻辑....
        log.info("支付成功, payId={}", payId);

        // 支付成功后，调用订单服务更新订单状态
        orderService.payOrder(payId);
    }
}
