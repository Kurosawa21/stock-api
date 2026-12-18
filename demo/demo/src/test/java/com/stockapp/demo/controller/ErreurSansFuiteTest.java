package com.stockapp.demo.controller;

import com.stockapp.demo.config.SecurityConfig;
import com.stockapp.demo.service.interfaces.ProduitService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(ProduitController.class)
@Import(SecurityConfig.class)
@WithMockUser(roles = "ADMIN")
class ErreurSansFuiteTest {

    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private ProduitService produitService;

    @MockitoBean
    private JwtDecoder jwtDecoder;

    @Test
    @DisplayName("une erreur interne renvoie 500 sans révéler son message ni la pile d'appels")
    void erreur_interne_ne_fuit_pas() throws Exception {
        when(produitService.obtenir(1L))
                .thenThrow(new IllegalStateException("détail interne : table produit_secret, mot de passe db"));

        mvc.perform(get("/api/produits/1"))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.status").value(500))
                .andExpect(content().string(not(containsString("produit_secret"))))
                .andExpect(content().string(not(containsString("IllegalStateException"))))
                .andExpect(content().string(not(containsString("at com.stockapp"))));
    }
}