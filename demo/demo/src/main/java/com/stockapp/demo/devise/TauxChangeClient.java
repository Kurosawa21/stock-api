package com.stockapp.demo.devise;

import com.stockapp.demo.devise.dto.ReponseTauxExterne;
import com.stockapp.demo.devise.exception.DeviseInvalideException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.HttpStatusCode;
import org.springframework.resilience.annotation.Retryable;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpServerErrorException;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;

import java.math.BigDecimal;

/**
 * Client du service externe de taux de change.
 *
 * <p>BUT : faire UN appel HTTP et le rendre fiable face aux pannes passagères. Cette classe porte les
 * NOUVELLES TENTATIVES (couche interne). Le disjoncteur est dans TauxChangeService (couche externe).</p>
 */
@Component
@Qualifier("tauxChangeRestClient")
public class TauxChangeClient {

    private static final Logger log = LoggerFactory.getLogger(TauxChangeClient.class);

    /** Client HTTP configuré avec ses délais (voir RestClientConfig). */
    private final RestClient restClient;

    /** @param restClient client HTTP dédié au service de taux de change */
    public TauxChangeClient(RestClient restClient) {
        this.restClient = restClient;
    }

    /**
     * Demande le taux de change au service externe.
     *
     * <p>Réessaie 2 fois (3 essais au total) avec recul exponentiel (200 ms, 400 ms) et un peu de jitter,
     * SEULEMENT pour les erreurs passagères : réponse 5xx ou problème réseau/délai. Une erreur 4xx n'est
     * jamais réessayée. L'appel est un GET, donc idempotent : le répéter est sans danger.</p>
     *
     * @param de   devise de départ (3 lettres majuscules)
     * @param vers devise d'arrivée (3 lettres majuscules)
     * @return le taux de change
     * @throws DeviseInvalideException si le service externe refuse la demande (4xx) ou ne connaît pas la devise
     */
    @Retryable(
            includes = {HttpServerErrorException.class, ResourceAccessException.class},
            maxRetries = 2,
            delay = 200,
            multiplier = 2,
            jitter = 50,
            maxDelay = 2000)
    public BigDecimal obtenirTaux(String de, String vers) {
        log.debug("Appel du service de taux de change : {} vers {}", de, vers);
        ReponseTauxExterne reponse = restClient.get()
                .uri(uri -> uri.path("/v1/latest")
                        .queryParam("base", de)
                        .queryParam("symbols", vers)
                        .build())
                .retrieve()
                // 4xx : la demande est fausse ; inutile de réessayer et ce n'est pas une panne.
                .onStatus(HttpStatusCode::is4xxClientError, (requete, resp) -> {
                    throw new DeviseInvalideException("Devise non reconnue : " + de + " vers " + vers);
                })
                .body(ReponseTauxExterne.class);

        BigDecimal taux = (reponse == null || reponse.rates() == null) ? null : reponse.rates().get(vers);
        if (taux == null) {
            throw new DeviseInvalideException("Aucun taux disponible pour " + de + " vers " + vers);
        }
        return taux;
    }
}