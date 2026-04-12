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

    private static final String SECKILL_TOPIC = "seckill-orders";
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
        String stockKey = STOCK_KEY_PREFIX + goodsId;
        String userKey = USER_SECKILL_KEY_PREFIX + userId + ":" + goodsId;

        // 1. Execute Lua script in Redis
        DefaultRedisScript<Long> redisScript = new DefaultRedisScript<>(SECKILL_LUA, Long.class);
        Long result = redisTemplate.execute(redisScript, Collections.singletonList(stockKey), userKey);

        if (result == -1) {
            return Result.error(400, "Repeat seckill not allowed");
        } else if (result == -2) {
            return Result.error(400, "Sold out");
        }

        // 2. Generate Order ID using Snowflake
        long orderId = idWorker.nextId();

        // 3. Send message to Kafka
        Map<String, Object> orderMsg = new HashMap<>();
        orderMsg.put("orderId", orderId);
        orderMsg.put("userId", userId);
        orderMsg.put("goodsId", goodsId);

        try {
            kafkaTemplate.send(SECKILL_TOPIC, objectMapper.writeValueAsString(orderMsg));
        } catch (JsonProcessingException e) {
            log.error("Failed to serialize order message", e);
            // Rollback Redis if Kafka fails (simple rollback)
            redisTemplate.opsForValue().increment(stockKey);
            redisTemplate.delete(userKey);
            return Result.error("System error");
        }

        return Result.success(orderId);
    }
}
