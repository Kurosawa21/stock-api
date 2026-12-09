package com.stockapp.demo.controller;

import com.stockapp.demo.config.SecurityConfig;
import com.stockapp.demo.dto.response.UserResponse;
import com.stockapp.demo.exception.DuplicateUsernameException;
import com.stockapp.demo.model.Role;
import com.stockapp.demo.service.interfaces.UserService;
import org.hamcrest.Matchers;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.endsWith;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.mock.http.server.reactive.MockServerHttpRequest.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(UserController.class)
@Import(SecurityConfig.class)
class UserControllerTest {

    @Autowired
    private MockMvc mvc;
    @MockitoBean
    private UserService userService;
    @MockitoBean private JwtDecoder jwtDecoder;

    private static final String VALIDE = """
            {"username": "alice", "password": "MotDePasse12345", "role": "GESTIONNAIRE"}
            """;

    @Test
    @WithMockUser(roles = "ADMIN")
    @DisplayName("création par un admin : 201, Location, aucun mot de passe dans la réponse")
    void creer_ok() throws Exception {
        when(userService.creer(any())).thenReturn(new UserResponse(1L, "alice", Role.GESTIONNAIRE, true));

        mvc.perform(MockMvcRequestBuilders.post("/api/users").contentType(MediaType.APPLICATION_JSON).content(VALIDE))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", endsWith("/api/users/1")))
                .andExpect(jsonPath("$.username").value("alice"))
                .andExpect(jsonPath("$.password").doesNotExist())
                .andExpect(jsonPath("$.passwordHash").doesNotExist());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    @DisplayName("mot de passe trop court : 400 sur le champ, service jamais appelé")
    void mot_de_passe_court() throws Exception {
        String court = """
                {"username": "alice", "password": "court", "role": "GESTIONNAIRE"}
                """;

        mvc.perform(MockMvcRequestBuilders.post("/api/users").contentType(MediaType.APPLICATION_JSON).content(court))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.password").exists());

        verifyNoInteractions(userService);
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    @DisplayName("rôle inconnu : 400")
    void role_inconnu() throws Exception {
        String corps = """
                {"username": "alice", "password": "MotDePasse12345", "role": "SUPERADMIN"}
                """;

        mvc.perform(MockMvcRequestBuilders.post("/api/users").contentType(MediaType.APPLICATION_JSON).content(corps))
                .andExpect(status().isBadRequest());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    @DisplayName("nom déjà pris : 409")
    void doublon() throws Exception {
        when(userService.creer(any())).thenThrow(new DuplicateUsernameException("alice"));

        mvc.perform(MockMvcRequestBuilders.post("/api/users").contentType(MediaType.APPLICATION_JSON).content(VALIDE))
                .andExpect(status().isConflict());
    }

    @Test
    @WithMockUser(roles = "GESTIONNAIRE")
    @DisplayName("un gestionnaire ne peut pas créer d'utilisateur : 403 ProblemDetail")
    void interdit_au_gestionnaire() throws Exception {
        mvc.perform(MockMvcRequestBuilders.post("/api/users").contentType(MediaType.APPLICATION_JSON).content(VALIDE))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403));

        verifyNoInteractions(userService);
    }

    @Test
    @DisplayName("sans identité : 401 ProblemDetail")
    void anonyme() throws Exception {

        mvc.perform(MockMvcRequestBuilders.post("/api/users").contentType(MediaType.APPLICATION_JSON).content(VALIDE))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401));
    }
}