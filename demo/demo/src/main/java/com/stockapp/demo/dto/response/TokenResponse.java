package com.stockapp.demo.dto.response;

public record TokenResponse(String accessToken, String tokenType, long expiresIn) {
}