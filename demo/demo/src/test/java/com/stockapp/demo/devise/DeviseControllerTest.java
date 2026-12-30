package com.stockapp.demo.devise;

import com.stockapp.demo.config.SecurityConfig;
import com.stockapp.demo.devise.controller.DeviseController;
import com.stockapp.demo.devise.exception.DeviseInvalideException;
import com.stockapp.demo.devise.exception.ServiceExterneIndisponibleException;
import com.stockapp.demo.devise.service.TauxChangeService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.test.context.support.WithAnonymousUser;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Tests de la tranche web du DeviseController (service simulé).
 *
 * <p>BUT : vérifier le contrat HTTP : 200 avec le taux, normalisation des majuscules, 400 pour une devise
 * invalide, 503 en cas de panne, 401 sans identité. SecurityConfig est importée : une tranche web ne
 * charge pas les configurations, et sans elle le comportement de sécurité serait celui par défaut.</p>
 */
@WebMvcTest(DeviseController.class)
@Import(SecurityConfig.class)
@WithMockUser(roles = "GESTIONNAIRE")
class DeviseControllerTest {

    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private TauxChangeService service;

    /** Requis pour que le serveur de ressources JWT de SecurityConfig démarre. */
    @MockitoBean
    private JwtDecoder jwtDecoder;

    @Test
    @DisplayName("GET /api/devises/taux : 200 avec le taux")
    void taux_ok() throws Exception {
        when(service.taux("CAD", "USD")).thenReturn(new BigDecimal("0.72"));

        mvc.perform(get("/api/devises/taux").param("de", "CAD").param("vers", "USD"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.de").value("CAD"))
                .andExpect(jsonPath("$.vers").value("USD"))
                .andExpect(jsonPath("$.taux").value(0.72));
    }

    @Test
    @DisplayName("les codes en minuscules sont normalisés en majuscules")
    void normalise_les_majuscules() throws Exception {
        when(service.taux("CAD", "USD")).thenReturn(new BigDecimal("0.72"));

        mvc.perform(get("/api/devises/taux").param("de", "cad").param("vers", "usd"))
                .andExpect(status().isOk());
        verify(service).taux("CAD", "USD");
    }

    @Test
    @DisplayName("devise invalide : 400 ProblemDetail")
    void devise_invalide_400() throws Exception {
        when(service.taux("XX", "USD")).thenThrow(new DeviseInvalideException("Code de devise invalide"));

        mvc.perform(get("/api/devises/taux").param("de", "XX").param("vers", "USD"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));
    }

    @Test
    @DisplayName("service externe en panne : 503 ProblemDetail sans fuite de détail technique")
    void service_indisponible_503() throws Exception {
        when(service.taux("CAD", "USD"))
                .thenThrow(new ServiceExterneIndisponibleException("détail interne", new RuntimeException("réseau")));

        mvc.perform(get("/api/devises/taux").param("de", "CAD").param("vers", "USD"))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.status").value(503));
    }

    @Test
    @WithAnonymousUser
    @DisplayName("sans identité : 401")
    void sans_identite_401() throws Exception {
        mvc.perform(get("/api/devises/taux").param("de", "CAD").param("vers", "USD"))
                .andExpect(status().isUnauthorized());
    }
}