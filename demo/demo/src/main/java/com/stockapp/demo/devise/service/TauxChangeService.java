package com.stockapp.demo.devise.service;

import com.stockapp.demo.devise.TauxChangeClient;
import com.stockapp.demo.devise.exception.DeviseInvalideException;
import com.stockapp.demo.devise.exception.ServiceExterneIndisponibleException;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;

/**
 * Service métier des taux de change.
 *
 * <p>BUT : valider la demande, puis appeler le client derrière un DISJONCTEUR. Le disjoncteur est
 * volontairement dans une autre classe que les nouvelles tentatives : il ne compte une panne qu'APRÈS
 * épuisement des tentatives, et chaque protection reste lisible séparément.</p>
 */
@Service
public class TauxChangeService {

    private static final Logger log = LoggerFactory.getLogger(TauxChangeService.class);

    /** Forme d'un code de devise : 3 lettres majuscules (norme ISO 4217, ex. CAD, USD). */
    private static final String FORMAT_DEVISE = "[A-Z]{3}";

    /** Client qui fait l'appel HTTP (avec ses nouvelles tentatives). */
    private final TauxChangeClient client;

    /** @param client client du service externe */
    public TauxChangeService(TauxChangeClient client) {
        this.client = client;
    }

    /**
     * Retourne le taux de change entre deux devises.
     * "tauxChange" désigne le réglage du disjoncteur dans application.yaml.
     *
     * @param de   devise de départ
     * @param vers devise d'arrivée
     * @return le taux
     */
    @CircuitBreaker(name = "tauxChange", fallbackMethod = "tauxIndisponible")
    public BigDecimal taux(String de, String vers) {
        verifierDevise(de);
        verifierDevise(vers);
        return client.obtenirTaux(de, vers);
    }

    /** Refuse un code qui n'a pas la forme de 3 lettres majuscules. */
    private void verifierDevise(String code) {
        if (code == null || !code.matches(FORMAT_DEVISE)) {
            throw new DeviseInvalideException("Code de devise invalide (attendu : 3 lettres, ex. CAD) : " + code);
        }
    }

    /**
     * Plan B pour une saisie invalide : ce n'est pas une panne, on relance l'erreur telle quelle (400).
     * Resilience4j choisit cette méthode quand l'exception est de ce type (la plus précise gagne).
     */
    private BigDecimal tauxIndisponible(String de, String vers, DeviseInvalideException e) {
        throw e;
    }

    /**
     * Plan B pour toute autre erreur : échec après nouvelles tentatives, ou circuit ouvert
     * (CallNotPermittedException). On journalise la cause technique et on renvoie une erreur métier propre.
     */
    private BigDecimal tauxIndisponible(String de, String vers, Throwable cause) {
        log.warn("Service de taux de change indisponible ({} vers {}) : {}", de, vers, cause.toString());
        throw new ServiceExterneIndisponibleException("Service de taux de change indisponible", cause);
    }
}