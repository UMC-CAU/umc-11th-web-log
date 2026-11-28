package com.umc.study.dto;

public record LoginResponse(Long memberId, String tokenType, String accessToken, long expiresIn) {}
