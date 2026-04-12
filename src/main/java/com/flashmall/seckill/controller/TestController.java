package com.flashmall.seckill.controller;

import com.flashmall.seckill.common.Result;
import com.flashmall.seckill.entity.Goods;
import com.flashmall.seckill.service.GoodsService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.List;

@RestController
@RequestMapping("/api/v1/test")
public class TestController {

    @Autowired
    private GoodsService goodsService;

    @PostMapping("/write")
    public Result<String> write() {
        Goods goods = new Goods();
        goods.setName("RW-Test-Goods");
        goods.setTitle("Read-Write Splitting Test");
        goods.setPrice(new BigDecimal("9.99"));
        goods.setStock(1);
        goodsService.save(goods);
        return Result.success("Write operation successful! Check logs to see 'master' data source usage.");
    }

    @GetMapping("/read")
    public Result<List<Goods>> read() {
        List<Goods> goodsList = goodsService.list();
        return Result.success(goodsList);
    }
}
