package com.flashmall.seckill.controller;

import com.flashmall.seckill.common.Result;
import com.flashmall.seckill.entity.User;
import com.flashmall.seckill.service.UserService;
import lombok.Data;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/user")
public class UserController {

    @Autowired
    private UserService userService;

    @PostMapping("/register")
    public Result<String> register(@RequestBody User user) {
        if (user.getUsername() == null || user.getPassword() == null) {
            return Result.error("Username and password are required");
        }
        return userService.register(user);
    }

    @PostMapping("/login")
    public Result<String> login(@RequestBody LoginDTO loginDTO) {
        if (loginDTO.getUsername() == null || loginDTO.getPassword() == null) {
            return Result.error("Username and password are required");
        }
        return userService.login(loginDTO.getUsername(), loginDTO.getPassword());
    }

    @Data
    public static class LoginDTO {
        private String username;
        private String password;
    }
}
