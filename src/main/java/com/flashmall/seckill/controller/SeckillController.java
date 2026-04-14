package com.flashmall.seckill.controller;

import com.flashmall.seckill.common.Result;
import com.flashmall.seckill.service.OrderService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/seckill")
public class SeckillController {

    @Autowired
    private OrderService orderService;

    @PostMapping("/{goodsId}")
    public Result<Long> seckill(@RequestHeader("userId") Long userId, @PathVariable Long goodsId) {
        if (userId == null) {
            return Result.error(401, "User not logged in");
        }
        return orderService.seckill(userId, goodsId);
    }

    @PostMapping("/pay/{orderId}")
    public Result<String> pay(@PathVariable Long orderId) {
        return orderService.payOrder(orderId);
    }
}
