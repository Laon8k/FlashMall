package com.flashmall.seckill.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.flashmall.seckill.entity.Goods;
import com.flashmall.seckill.mapper.GoodsMapper;
import com.flashmall.seckill.service.GoodsService;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.util.concurrent.TimeUnit;
import java.util.Random;

@Service
@Slf4j
public class GoodsServiceImpl extends ServiceImpl<GoodsMapper, Goods> implements GoodsService {

    @Autowired
    private StringRedisTemplate redisTemplate;

    @Autowired
    private ObjectMapper objectMapper;

    private static final String GOODS_CACHE_PREFIX = "goods:detail:";
    private static final String LOCK_PREFIX = "lock:goods:";

    @Override
    public Goods getGoodsById(Long id) {
        String key = GOODS_CACHE_PREFIX + id;
        
        // 1. 从缓存获取
        String json = redisTemplate.opsForValue().get(key);
        if (json != null) {
            // 处理缓存穿透：如果是空对象标识，直接返回 null
            if ("".equals(json)) {
                return null;
            }
            try {
                return objectMapper.readValue(json, Goods.class);
            } catch (Exception e) {
                log.error("Deserialize error", e);
            }
        }

        // 2. 缓存未命中，尝试获取锁（处理缓存击穿）
        String lockKey = LOCK_PREFIX + id;
        boolean isLock = Boolean.TRUE.equals(redisTemplate.opsForValue().setIfAbsent(lockKey, "1", 10, TimeUnit.SECONDS));
        
        try {
            if (isLock) {
                // 双重检查：再次查缓存
                json = redisTemplate.opsForValue().get(key);
                if (json != null) {
                    return objectMapper.readValue(json, Goods.class);
                }

                // 查库
                Goods goods = getById(id);
                
                // 3. 处理缓存雪崩：过期时间随机化 (10-20min)
                long expire = 10 + new Random().nextInt(10);
                
                if (goods == null) {
                    // 4. 处理缓存穿透：存储空字符串标记，设置较短过期时间 (5min)
                    redisTemplate.opsForValue().set(key, "", 5, TimeUnit.MINUTES);
                } else {
                    redisTemplate.opsForValue().set(key, objectMapper.writeValueAsString(goods), expire, TimeUnit.MINUTES);
                }
                return goods;
            } else {
                // 未获取到锁，重试
                Thread.sleep(100);
                return getGoodsById(id);
            }
        } catch (Exception e) {
            log.error("Cache process error", e);
            return null;
        } finally {
            // 释放锁
            redisTemplate.delete(lockKey);
        }
    }
}
