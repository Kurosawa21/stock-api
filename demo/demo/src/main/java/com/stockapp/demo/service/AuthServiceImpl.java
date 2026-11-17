package com.stockapp.demo.service;

import com.stockapp.demo.dto.request.LoginRequest;
import com.stockapp.demo.dto.response.TokenResponse;
import com.stockapp.demo.security.JwtService;
import com.stockapp.demo.service.interfaces.AuthService;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;

@Service
public class AuthServiceImpl implements AuthService {

    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;

    public AuthServiceImpl(AuthenticationManager authenticationManager, JwtService jwtService) {
        this.authenticationManager = authenticationManager;
        this.jwtService = jwtService;
    }

    @Override
    public TokenResponse login(LoginRequest request) {
        // lève BadCredentialsException (ou une autre AuthenticationException) si l'identité est refusée
        Authentication authentication = authenticationManager.authenticate(
                UsernamePasswordAuthenticationToken.unauthenticated(request.username(), request.password()));
        return jwtService.emettre(authentication);
    }
}