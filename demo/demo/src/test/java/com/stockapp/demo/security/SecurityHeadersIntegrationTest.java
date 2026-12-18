package com.stockapp.demo.security;

import com.stockapp.demo.IntegrationTestBase;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class SecurityHeadersIntegrationTest extends IntegrationTestBase {

    @Test
    @DisplayName("une réponse protégée porte les en-têtes de sécurité par défaut")
    void en_tetes_de_securite_presents() throws Exception {
        mvc.perform(get("/api/produits").with(jetonAvecRole("ADMIN")))
                .andExpect(status().isOk())
                .andExpect(header().string("X-Content-Type-Options", "nosniff"))
                .andExpect(header().string("Cache-Control", containsString("no-store")));
    }
}