package com.lightyearcloud.lycimg.controller;

import com.lightyearcloud.lycimg.common.CurrentUser;
import com.lightyearcloud.lycimg.common.Result;
import com.lightyearcloud.lycimg.dto.LoginRequest;
import com.lightyearcloud.lycimg.dto.LoginResponse;
import com.lightyearcloud.lycimg.dto.RegisterRequest;
import com.lightyearcloud.lycimg.dto.UserVO;
import com.lightyearcloud.lycimg.service.AuthService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** 鉴权接口（/api/auth/** 已在拦截器中放行）。 */
@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/register")
    public Result<LoginResponse> register(@Valid @RequestBody RegisterRequest req) {
        return Result.ok(authService.register(req));
    }

    @PostMapping("/login")
    public Result<LoginResponse> login(@Valid @RequestBody LoginRequest req) {
        return Result.ok(authService.login(req));
    }

    /** 前端启动时校验 token 有效性并拉取用户信息。 */
    @GetMapping("/me")
    public Result<UserVO> me(HttpServletRequest request) {
        return Result.ok(authService.me(CurrentUser.id(request)));
    }
}