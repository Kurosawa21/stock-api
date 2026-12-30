package com.stockapp.demo.devise;

import com.stockapp.demo.devise.exception.DeviseInvalideException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.resilience.annotation.EnableResilientMethods;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.HttpServerErrorException;
import org.springframework.web.client.RestClient;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServerError;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

/**
 * Tests des NOUVELLES TENTATIVES du TauxChangeClient.
 *
 * <p>BUT : prouver que @Retryable réessaie les pannes passagères (5xx), s'arrête après 3 essais au total,
 * et ne réessaie jamais une erreur 4xx. @Retryable agit par un proxy Spring : il faut donc un mini-contexte
 * Spring (ci-dessous), mais ni base de données ni Docker.</p>
 */
@SpringJUnitConfig
class TauxChangeClientRetryTest {

    private static final String URL = "http://taux.test/v1/latest?base=CAD&symbols=USD";
    private static final String REPONSE_OK =
            "{\"amount\":1.0,\"base\":\"CAD\",\"date\":\"2026-12-21\",\"rates\":{\"USD\":0.72}}";

    /** Mini-contexte : active @Retryable, fabrique un faux serveur et le client à tester. */
    @Configuration
    @EnableResilientMethods
    static class Config {

        @Bean
        RestClient.Builder restClientBuilder() {
            return RestClient.builder().baseUrl("http://taux.test");
        }

        @Bean
        MockRestServiceServer serveur(RestClient.Builder builder) {
            return MockRestServiceServer.bindTo(builder).build();
        }

        // Le paramètre "serveur" force Spring à créer le faux serveur AVANT de construire le client.
        @Bean
        RestClient restClient(RestClient.Builder builder, MockRestServiceServer serveur) {
            return builder.build();
        }

        @Bean
        TauxChangeClient tauxChangeClient(RestClient restClient) {
            return new TauxChangeClient(restClient);
        }
    }

    @Autowired
    private MockRestServiceServer serveur;

    @Autowired
    private TauxChangeClient client;

    @BeforeEach
    void reinitialiser() {
        serveur.reset(); // efface les attentes du test précédent
    }

    @Test
    @DisplayName("deux pannes 500 puis un succès : le client réessaie et réussit")
    void retente_puis_reussit() {
        serveur.expect(requestTo(URL)).andRespond(withServerError());
        serveur.expect(requestTo(URL)).andRespond(withServerError());
        serveur.expect(requestTo(URL)).andRespond(withSuccess(REPONSE_OK, MediaType.APPLICATION_JSON));

        assertThat(client.obtenirTaux("CAD", "USD")).isEqualByComparingTo("0.72");
        serveur.verify(); // les 3 appels ont eu lieu
    }

    @Test
    @DisplayName("trois pannes 500 : abandon avec l'exception d'origine")
    void abandonne_apres_trois_essais() {
        serveur.expect(requestTo(URL)).andRespond(withServerError());
        serveur.expect(requestTo(URL)).andRespond(withServerError());
        serveur.expect(requestTo(URL)).andRespond(withServerError());

        assertThatThrownBy(() -> client.obtenirTaux("CAD", "USD"))
                .isInstanceOf(HttpServerErrorException.class);
        serveur.verify(); // exactement 3 essais : un 4e appel ferait échouer le test
    }

    @Test
    @DisplayName("erreur 404 : aucune nouvelle tentative")
    void ne_retente_pas_une_erreur_client() {
        serveur.expect(requestTo(URL)).andRespond(withStatus(HttpStatus.NOT_FOUND));

        assertThatThrownBy(() -> client.obtenirTaux("CAD", "USD"))
                .isInstanceOf(DeviseInvalideException.class);
        serveur.verify(); // un seul appel
    }
}