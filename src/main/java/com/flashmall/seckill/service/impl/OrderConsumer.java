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

@Service
@Slf4j
public class OrderConsumer {

    @Autowired
    private OrderMapper orderMapper;

    @Autowired
    private GoodsMapper goodsMapper;

    @Autowired
    private ObjectMapper objectMapper;

    @KafkaListener(topics = "seckill-orders", groupId = "seckill-group")
    @Transactional
    public void receiveOrder(String message) {
        log.info("Received order message from Kafka: {}", message);
        try {
            Map<String, Object> orderMap = objectMapper.readValue(message, Map.class);
            Long orderId = Long.valueOf(orderMap.get("orderId").toString());
            Long userId = Long.valueOf(orderMap.get("userId").toString());
            Long goodsId = Long.valueOf(orderMap.get("goodsId").toString());

            // 1. Check DB stock (Final consistency check)
            Goods goods = goodsMapper.selectById(goodsId);
            if (goods == null || goods.getStock() <= 0) {
                log.error("DB Stock sold out for goods: {}", goodsId);
                return;
            }

            // 2. Reduce DB stock
            int rows = goodsMapper.updateStock(goodsId);
            if (rows <= 0) {
                log.error("Failed to update DB stock for goods: {}", goodsId);
                return;
            }

            // 3. Create DB order
            Order order = new Order();
            order.setId(orderId);
            order.setUserId(userId);
            order.setGoodsId(goodsId);
            order.setPrice(goods.getPrice());
            order.setStatus(0); // Unpaid
            orderMapper.insert(order);

            log.info("Order successfully created in DB: {}", orderId);

        } catch (Exception e) {
            log.error("Error processing Kafka order message: {}", message, e);
        }
    }
}
