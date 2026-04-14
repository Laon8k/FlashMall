package com.flashmall.seckill.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.flashmall.seckill.common.Result;
import com.flashmall.seckill.entity.Goods;
import com.flashmall.seckill.entity.Order;
import com.flashmall.seckill.mapper.OrderMapper;
import com.flashmall.seckill.service.GoodsService;
import com.flashmall.seckill.service.OrderService;
import com.flashmall.seckill.util.SnowflakeIdWorker;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

import org.springframework.transaction.annotation.Transactional;

@Service
@Slf4j
public class OrderServiceImpl extends ServiceImpl<OrderMapper, Order> implements OrderService {

    @Autowired
    private StringRedisTemplate redisTemplate;

    @Autowired
    private KafkaTemplate<String, String> kafkaTemplate;

    @Autowired
    private GoodsService goodsService;

    @Autowired
    private SnowflakeIdWorker idWorker;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private OrderMapper orderMapper;

    private static final String TOPIC_SECKILL_START = "seckill-start";
    private static final String STOCK_KEY_PREFIX = "seckill:stock:";
    private static final String USER_SECKILL_KEY_PREFIX = "seckill:user:";

    // Lua script for atomic stock reduction and idempotency check
    private static final String SECKILL_LUA = 
        "local stockKey = KEYS[1]; " +
        "local userKey = KEYS[2]; " +
        "if (redis.call('exists', userKey) == 1) then return -1; end; " +
        "local stock = tonumber(redis.call('get', stockKey) or '0'); " +
        "if (stock <= 0) then return -2; end; " +
        "redis.call('decr', stockKey); " +
        "redis.call('set', userKey, '1'); " +
        "return 1;";

    @Override
    public Result<Long> seckill(Long userId, Long goodsId) {
        // (same as before)
        String stockKey = STOCK_KEY_PREFIX + goodsId;
        String userKey = USER_SECKILL_KEY_PREFIX + userId + ":" + goodsId;

        // 1. Execute Lua script in Redis (Pre-deduct)
        DefaultRedisScript<Long> redisScript = new DefaultRedisScript<>(SECKILL_LUA, Long.class);
        Long result = redisTemplate.execute(redisScript, Collections.singletonList(stockKey), userKey);

        if (result == -1) {
            return Result.error(400, "Repeat seckill not allowed");
        } else if (result == -2) {
            return Result.error(400, "Sold out");
        }

        // 2. Generate Order ID using Snowflake
        long orderId = idWorker.nextId();

        // 3. Send message to start Distributed Transaction (Saga)
        Map<String, Object> orderMsg = new HashMap<>();
        orderMsg.put("orderId", orderId);
        orderMsg.put("userId", userId);
        orderMsg.put("goodsId", goodsId);

        try {
            // Send to 'seckill-start' topic
            kafkaTemplate.send(TOPIC_SECKILL_START, objectMapper.writeValueAsString(orderMsg));
        } catch (JsonProcessingException e) {
            log.error("Failed to serialize order message", e);
            // Rollback Redis if Kafka fails
            redisTemplate.opsForValue().increment(stockKey);
            redisTemplate.delete(userKey);
            return Result.error("System error");
        }

        return Result.success(orderId);
    }

    /**
     * Order Payment: Ensuring status update consistency with State Machine
     */
    @Override
    @Transactional
    public Result<String> payOrder(Long orderId) {
        log.info("[Payment Service] Processing payment for order: {}", orderId);
        
        // 1. Check if order exists and its current status
        Order order = orderMapper.selectById(orderId);
        if (order == null) {
            return Result.error("Order not found");
        }
        
        if (order.getStatus() != 0) {
            return Result.error("Order already paid or cancelled");
        }

        // 2. Simulate external payment (e.g., Alipay/WeChat)
        boolean paySuccess = simulateExternalPayment(orderId);
        
        if (paySuccess) {
            // 3. Use State Machine for consistent status update:
            // Only update to 'Paid' (1) if it's currently 'Unpaid' (0)
            int rows = orderMapper.updateStatus(orderId, 1, 0);
            if (rows > 0) {
                log.info("[Payment Service] Order {} status updated to PAID", orderId);
                return Result.success("Payment successful");
            } else {
                log.error("[Payment Service] Order {} status update failed (Race condition?)", orderId);
                return Result.error("Order status update failed");
            }
        } else {
            return Result.error("Payment failed");
        }
    }

    private boolean simulateExternalPayment(Long orderId) {
        // Simulation of payment gateway response
        return true;
    }
}
