package com.stockapp.demo.devise;

import com.stockapp.demo.IntegrationTestBase;
import com.stockapp.demo.devise.exception.DeviseInvalideException;
import com.stockapp.demo.devise.exception.ServiceExterneIndisponibleException;
import com.stockapp.demo.devise.service.TauxChangeService;
import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import io.github.resilience4j.circuitbreaker.CircuitBreakerRegistry;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.web.client.ResourceAccessException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * Tests du disjoncteur de TauxChangeService.
 *
 * <p>BUT : prouver qu'après des pannes répétées le circuit s'ouvre (les appels suivants échouent
 * immédiatement, sans toucher le client), et qu'une saisie invalide n'est jamais comptée comme une panne.</p>
 */
class TauxChangeServiceCircuitBreakerTest extends IntegrationTestBase {

    /** Faux client : on lui fait simuler une panne réseau. */
    @MockitoBean
    private TauxChangeClient client;

    @Autowired
    private TauxChangeService service;

    /** Registre des disjoncteurs : permet de lire et de réinitialiser l'état. */
    @Autowired
    private CircuitBreakerRegistry registre;

    /** L'état du disjoncteur survit d'un test à l'autre : on le remet à zéro avant chacun. */
    @BeforeEach
    void reinitialiser() {
        registre.circuitBreaker("tauxChange").reset();
    }

    @Test
    @DisplayName("trois pannes : le circuit s'ouvre et le 4e appel n'atteint plus le client")
    void le_circuit_s_ouvre() {
        when(client.obtenirTaux("CAD", "USD")).thenThrow(new ResourceAccessException("réseau coupé"));

        for (int i = 0; i < 3; i++) {
            assertThatThrownBy(() -> service.taux("CAD", "USD"))
                    .isInstanceOf(ServiceExterneIndisponibleException.class);
        }
        assertThat(registre.circuitBreaker("tauxChange").getState()).isEqualTo(CircuitBreaker.State.OPEN);

        // 4e appel : refusé immédiatement par le disjoncteur.
        assertThatThrownBy(() -> service.taux("CAD", "USD"))
                .isInstanceOf(ServiceExterneIndisponibleException.class);
        verify(client, times(3)).obtenirTaux("CAD", "USD"); // le 4e appel n'a pas touché le client
    }

    @Test
    @DisplayName("une devise invalide n'est pas une panne : le circuit reste fermé")
    void devise_invalide_ne_compte_pas() {
        for (int i = 0; i < 5; i++) {
            assertThatThrownBy(() -> service.taux("XX", "USD"))
                    .isInstanceOf(DeviseInvalideException.class);
        }
        assertThat(registre.circuitBreaker("tauxChange").getState()).isEqualTo(CircuitBreaker.State.CLOSED);
        verifyNoInteractions(client);
    }
}