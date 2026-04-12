package com.flashmall.seckill.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("`order`")
public class Order {
    @TableId(type = IdType.INPUT)
    private Long id;
    private Long userId;
    private Long goodsId;
    private BigDecimal price;
    private Integer status; // 0-unpaid, 1-paid, 2-cancelled
    private LocalDateTime createTime;
}
