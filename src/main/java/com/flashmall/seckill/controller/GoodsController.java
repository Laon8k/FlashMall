package com.flashmall.seckill.controller;

import com.flashmall.seckill.common.Result;
import com.flashmall.seckill.entity.Goods;
import com.flashmall.seckill.service.GoodsService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/goods")
public class GoodsController {

    @Autowired
    private GoodsService goodsService;

    @GetMapping("/{id}")
    public Result<Goods> getGoods(@PathVariable Long id) {
        Goods goods = goodsService.getGoodsById(id);
        if (goods == null) {
            return Result.error(404, "Goods not found");
        }
        return Result.success(goods);
    }
}
