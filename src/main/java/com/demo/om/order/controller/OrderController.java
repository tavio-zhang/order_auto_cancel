package com.demo.om.order.controller;

import com.demo.om.common.ApiResp;
import com.demo.om.order.dto.OrderDTO;
import com.demo.om.order.service.OrderService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/orders")
@RequiredArgsConstructor
public class OrderController {

    private final OrderService orderService;

    @PostMapping("/create")
    public ApiResp<String> createOrder(@Valid @RequestBody OrderDTO orderInfo) {
        String payPath = orderService.createOrder(orderInfo);
        return ApiResp.success(payPath);
    }
}
