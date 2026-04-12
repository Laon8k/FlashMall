package com.flashmall.seckill.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.flashmall.seckill.common.Result;
import com.flashmall.seckill.entity.User;

public interface UserService extends IService<User> {
    Result<String> register(User user);
    Result<String> login(String username, String password);
}
