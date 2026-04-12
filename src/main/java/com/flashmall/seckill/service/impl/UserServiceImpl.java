package com.flashmall.seckill.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.flashmall.seckill.common.Result;
import com.flashmall.seckill.entity.User;
import com.flashmall.seckill.mapper.UserMapper;
import com.flashmall.seckill.service.UserService;
import com.flashmall.seckill.util.JwtUtil;
import org.mindrot.jbcrypt.BCrypt;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

@Service
public class UserServiceImpl extends ServiceImpl<UserMapper, User> implements UserService {

    @Autowired
    private JwtUtil jwtUtil;

    @Override
    public Result<String> register(User user) {
        // Check if username already exists
        User existingUser = getOne(new LambdaQueryWrapper<User>().eq(User::getUsername, user.getUsername()));
        if (existingUser != null) {
            return Result.error("Username already exists");
        }

        // Hash password
        user.setPassword(BCrypt.hashpw(user.getPassword(), BCrypt.gensalt()));
        user.setStatus(1); // Enable by default

        if (save(user)) {
            return Result.success("Registration successful");
        }
        return Result.error("Registration failed");
    }

    @Override
    public Result<String> login(String username, String password) {
        User user = getOne(new LambdaQueryWrapper<User>().eq(User::getUsername, username));
        if (user == null) {
            return Result.error("User not found");
        }

        if (user.getStatus() == 0) {
            return Result.error("User account is disabled");
        }

        // Check password
        if (BCrypt.checkpw(password, user.getPassword())) {
            // Generate JWT
            String token = jwtUtil.createToken(user.getId(), user.getUsername());
            return Result.success(token);
        }
        return Result.error("Invalid password");
    }
}
