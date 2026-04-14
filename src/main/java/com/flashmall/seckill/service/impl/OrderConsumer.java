package com.flashmall.seckill.service.impl;

import com.flashmall.seckill.entity.Goods;
import com.flashmall.seckill.entity.Order;
import com.flashmall.seckill.mapper.GoodsMapper;
import com.flashmall.seckill.mapper.OrderMapper;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.Map;

import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.Map;

@Component
@Slf4j
public class OrderConsumer {

    @Autowired
    private OrderMapper orderMapper;

    @Autowired
    private GoodsMapper goodsMapper;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private KafkaTemplate<String, String> kafkaTemplate;

    @Autowired
    private StringRedisTemplate redisTemplate;

    private static final String TOPIC_SECKILL_START = "seckill-start";
    private static final String TOPIC_STOCK_DEDUCTED = "stock-deducted";
    private static final String TOPIC_SECKILL_ROLLBACK = "seckill-rollback";
    private static final String STOCK_KEY_PREFIX = "seckill:stock:";
    private static final String USER_SECKILL_KEY_PREFIX = "seckill:user:";

    /**
     * STOCK SERVICE: Listen for seckill start and deduct DB stock
     */
    @KafkaListener(topics = TOPIC_SECKILL_START, groupId = "stock-service-group")
    @Transactional
    public void handleStockDeduction(String message) {
        log.info("[Stock Service] Processing stock deduction: {}", message);
        try {
            Map<String, Object> orderMap = objectMapper.readValue(message, Map.class);
            Long goodsId = Long.valueOf(orderMap.get("goodsId").toString());

            // 1. Try to deduct stock in DB
            int rows = goodsMapper.updateStock(goodsId);
            if (rows > 0) {
                log.info("[Stock Service] DB Stock deducted for goods: {}", goodsId);
                // 2. Notify success to next stage (Saga)
                kafkaTemplate.send(TOPIC_STOCK_DEDUCTED, message);
            } else {
                log.error("[Stock Service] DB Stock NOT enough for goods: {}", goodsId);
                // 3. Notify failure to rollback (Saga Compensation)
                kafkaTemplate.send(TOPIC_SECKILL_ROLLBACK, message);
            }
        } catch (Exception e) {
            log.error("[Stock Service] Error processing message: {}", message, e);
            // In a real microservice, you'd handle retries or send to a dead-letter queue
        }
    }

    /**
     * ORDER SERVICE: Listen for stock deduction success and create DB order
     */
    @KafkaListener(topics = TOPIC_STOCK_DEDUCTED, groupId = "order-service-group")
    @Transactional
    public void handleOrderCreation(String message) {
        log.info("[Order Service] Creating order in DB: {}", message);
        try {
            Map<String, Object> orderMap = objectMapper.readValue(message, Map.class);
            Long orderId = Long.valueOf(orderMap.get("orderId").toString());
            Long userId = Long.valueOf(orderMap.get("userId").toString());
            Long goodsId = Long.valueOf(orderMap.get("goodsId").toString());

            Goods goods = goodsMapper.selectById(goodsId);
            
            Order order = new Order();
            order.setId(orderId);
            order.setUserId(userId);
            order.setGoodsId(goodsId);
            order.setPrice(goods.getPrice());
            order.setStatus(0); // Unpaid
            orderMapper.insert(order);

            log.info("[Order Service] Order successfully created: {}", orderId);
        } catch (Exception e) {
            log.error("[Order Service] Critical failure in order creation: {}", message, e);
            // If this fails, we'd need a compensation for the stock deduction too
            kafkaTemplate.send(TOPIC_SECKILL_ROLLBACK, message);
        }
    }

    /**
     * COMPENSATION: Listen for seckill rollback and restore Redis stock
     */
    @KafkaListener(topics = TOPIC_SECKILL_ROLLBACK, groupId = "order-service-group")
    public void handleSeckillRollback(String message) {
        log.warn("[Compensation] Rolling back Redis seckill state: {}", message);
        try {
            Map<String, Object> orderMap = objectMapper.readValue(message, Map.class);
            Long userId = Long.valueOf(orderMap.get("userId").toString());
            Long goodsId = Long.valueOf(orderMap.get("goodsId").toString());

            String stockKey = STOCK_KEY_PREFIX + goodsId;
            String userKey = USER_SECKILL_KEY_PREFIX + userId + ":" + goodsId;

            // Restore Redis stock and allow user to try again (idempotency removal)
            redisTemplate.opsForValue().increment(stockKey);
            redisTemplate.delete(userKey);
            
            log.info("[Compensation] Redis state rolled back for user {} and goods {}", userId, goodsId);
        } catch (Exception e) {
            log.error("[Compensation] Error in seckill rollback: {}", message, e);
        }
    }
}
