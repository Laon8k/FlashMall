package com.flashmall.seckill.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.flashmall.seckill.common.Result;
import com.flashmall.seckill.entity.Order;

public interface OrderService extends IService<Order> {
    Result<Long> seckill(Long userId, Long goodsId);
    Result<String> payOrder(Long orderId);
}
