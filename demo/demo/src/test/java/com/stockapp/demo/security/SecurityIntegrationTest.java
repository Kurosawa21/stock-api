package com.stockapp.demo.security;

import com.stockapp.demo.IntegrationTestBase;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.security.oauth2.jwt.BadJwtException;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.startsWith;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class SecurityIntegrationTest extends IntegrationTestBase {

    @Test
    @DisplayName("sans jeton : 401 ProblemDetail avec WWW-Authenticate")
    void sans_jeton() throws Exception {
        mvc.perform(get("/api/produits"))
                .andExpect(status().isUnauthorized())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(header().string("WWW-Authenticate", startsWith("Bearer")));
    }

    @Test
    @DisplayName("jeton invalide : 401 ProblemDetail avec invalid_token")
    void jeton_invalide() throws Exception {
        when(jwtDecoder.decode(any())).thenThrow(new BadJwtException("jeton invalide"));

        mvc.perform(get("/api/produits").header("Authorization", "Bearer n-importe-quoi"))
                .andExpect(status().isUnauthorized())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(header().string("WWW-Authenticate", containsString("invalid_token")));//resource_metadata
    }

    @Test
    @DisplayName("authentification Basic refusée : 401")
    void basic_refuse() throws Exception {
        mvc.perform(get("/api/produits").header("Authorization", "Basic YWRtaW46YWRtaW4="))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("admin : lecture autorisée")
    void admin_peut_lire() throws Exception {
        mvc.perform(get("/api/produits").with(jetonAvecRole("ADMIN")))
                .andExpect(status().isOk());
    }

    @Test
    @DisplayName("gestionnaire : lecture autorisée")
    void gestionnaire_peut_lire() throws Exception {
        mvc.perform(get("/api/produits").with(jetonAvecRole("GESTIONNAIRE")))
                .andExpect(status().isOk());
    }

    @Test
    @DisplayName("rôle inconnu : 403 ProblemDetail (filet de sécurité sur /api/**)")
    void role_inconnu_refuse() throws Exception {
        mvc.perform(get("/api/produits").with(jetonAvecRole("VISITEUR")))
                .andExpect(status().isForbidden())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(403));
    }

    @Test
    @DisplayName("gestionnaire : suppression refusée en 403 ProblemDetail (et non 500)")
    void gestionnaire_suppression_403() throws Exception {
        mvc.perform(delete("/api/produits/999999").with(jetonAvecRole("GESTIONNAIRE")))
                .andExpect(status().isForbidden())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(403));
    }

    @Test
    @DisplayName("admin : suppression autorisée (404 car l'id n'existe pas)")
    void admin_suppression_autorisee() throws Exception {
        mvc.perform(delete("/api/produits/999999").with(jetonAvecRole("ADMIN")))
                .andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("documentation OpenAPI publique")
    void documentation_publique() throws Exception {
        mvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk());
    }

    @Test
    @DisplayName("CORS : le pré-vol d'une origine autorisée est accepté sans jeton")
    void cors_origine_autorisee() throws Exception {
        mvc.perform(options("/api/produits")
                        .header("Origin", "http://localhost:3000")
                        .header("Access-Control-Request-Method", "GET")
                        .header("Access-Control-Request-Headers", "authorization"))
                .andExpect(status().isOk())
                .andExpect(header().string("Access-Control-Allow-Origin", "http://localhost:3000"));
    }

    @Test
    @DisplayName("CORS : une origine inconnue est refusée")
    void cors_origine_refusee() throws Exception {
        mvc.perform(options("/api/produits")
                        .header("Origin", "http://site-inconnu.example")
                        .header("Access-Control-Request-Method", "GET"))
                .andExpect(status().isForbidden());
    }
}