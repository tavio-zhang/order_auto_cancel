package com.demo.om.order.controller;

import com.demo.om.common.ApiResp;
import com.demo.om.order.service.PayService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/pay")
@RequiredArgsConstructor
public class PayController {

    private final PayService payService;

    @GetMapping("/{payNo}")
    public ApiResp<String> pay(@PathVariable String payNo) {
        payService.pay(payNo);
        return ApiResp.success("模拟支付成功");
    }
}
