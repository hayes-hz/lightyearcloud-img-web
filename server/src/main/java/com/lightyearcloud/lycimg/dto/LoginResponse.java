package com.lightyearcloud.lycimg.dto;

/** 登录成功响应：token + 用户信息。 */
public record LoginResponse(String token, UserVO user) {}