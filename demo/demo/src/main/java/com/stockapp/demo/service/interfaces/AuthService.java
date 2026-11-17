package com.stockapp.demo.service.interfaces;

import com.stockapp.demo.dto.request.LoginRequest;
import com.stockapp.demo.dto.response.TokenResponse;

public interface AuthService {
    TokenResponse login(LoginRequest request);
}