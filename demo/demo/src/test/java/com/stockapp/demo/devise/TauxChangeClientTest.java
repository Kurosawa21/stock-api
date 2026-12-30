package com.stockapp.demo.devise;

import com.stockapp.demo.devise.exception.DeviseInvalideException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

/**
 * Tests unitaires du TauxChangeClient avec un faux serveur HTTP (MockRestServiceServer).
 *
 * <p>BUT : vérifier la lecture de la réponse et la traduction des erreurs 4xx, sans réseau ni Spring.
 * (Les nouvelles tentatives, qui exigent Spring, sont testées dans TauxChangeClientRetryTest.)</p>
 */
class TauxChangeClientTest {

    /** Faux serveur : on déclare les requêtes attendues et les réponses à renvoyer. */
    private MockRestServiceServer serveur;

    /** Client testé, branché sur le faux serveur. */
    private TauxChangeClient client;

    @BeforeEach
    void preparer() {
        RestClient.Builder builder = RestClient.builder().baseUrl("http://taux.test");
        serveur = MockRestServiceServer.bindTo(builder).build(); // remplace le transport réseau par le faux serveur
        client = new TauxChangeClient(builder.build());
    }

    @Test
    @DisplayName("lit le taux dans la réponse du service externe")
    void lit_le_taux() {
        serveur.expect(requestTo("http://taux.test/v1/latest?base=CAD&symbols=USD"))
                .andExpect(method(HttpMethod.GET))
                .andRespond(withSuccess(
                        "{\"amount\":1.0,\"base\":\"CAD\",\"date\":\"2026-12-21\",\"rates\":{\"USD\":0.72}}",
                        MediaType.APPLICATION_JSON));

        assertThat(client.obtenirTaux("CAD", "USD")).isEqualByComparingTo("0.72");
        serveur.verify(); // l'appel attendu a bien eu lieu
    }

    @Test
    @DisplayName("une erreur 404 devient DeviseInvalideException")
    void erreur_client_devient_devise_invalide() {
        serveur.expect(requestTo("http://taux.test/v1/latest?base=CAD&symbols=ZZZ"))
                .andRespond(withStatus(HttpStatus.NOT_FOUND));

        assertThatThrownBy(() -> client.obtenirTaux("CAD", "ZZZ"))
                .isInstanceOf(DeviseInvalideException.class);
    }
}