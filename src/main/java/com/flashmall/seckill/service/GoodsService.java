package com.flashmall.seckill.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.flashmall.seckill.entity.Goods;

public interface GoodsService extends IService<Goods> {
    Goods getGoodsById(Long id);
}
