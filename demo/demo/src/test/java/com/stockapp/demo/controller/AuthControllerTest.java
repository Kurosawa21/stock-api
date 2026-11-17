package com.stockapp.demo.controller;

import com.stockapp.demo.config.SecurityConfig;
import com.stockapp.demo.dto.response.TokenResponse;
import com.stockapp.demo.service.interfaces.AuthService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(AuthController.class)
@Import(SecurityConfig.class)
class AuthControllerTest {

    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private AuthService authService;

    @MockitoBean
    private JwtDecoder jwtDecoder;

    private static final String LOGIN_VALIDE = """
            {"username": "admin", "password": "admin123"}
            """;

    @Test
    @DisplayName("POST /api/auth/login : route publique (sans identité), 200 avec le jeton")
    void login_ok() throws Exception {
        when(authService.login(any())).thenReturn(new TokenResponse("abc.def.ghi", "Bearer", 1800));

        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON).content(LOGIN_VALIDE))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accessToken").value("abc.def.ghi"))
                .andExpect(jsonPath("$.tokenType").value("Bearer"));
    }

    @Test
    @DisplayName("champs vides : 400 sur chaque champ, service jamais appelé")
    void login_champs_vides() throws Exception {
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\": \"\", \"password\": \"\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.username").exists())
                .andExpect(jsonPath("$.errors.password").exists());

        verifyNoInteractions(authService);
    }

    @Test
    @DisplayName("mot de passe de plus de 72 caractères : 400")
    void login_mot_de_passe_trop_long() throws Exception {
        String corps = "{\"username\": \"admin\", \"password\": \"%s\"}".formatted("x".repeat(73));

        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON).content(corps))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.password").exists());

        verifyNoInteractions(authService);
    }

    @Test
    @DisplayName("identifiants refusés par le service : 401 avec un message générique")
    void login_refuse() throws Exception {
        when(authService.login(any())).thenThrow(new BadCredentialsException("détail interne"));

        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON).content(LOGIN_VALIDE))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.detail").value("Identifiants invalides"));
    }
}