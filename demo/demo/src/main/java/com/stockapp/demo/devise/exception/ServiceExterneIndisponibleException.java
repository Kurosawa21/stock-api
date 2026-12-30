package com.stockapp.demo.devise.exception;

/**
 * Le service externe de taux de change est injoignable, trop lent ou en erreur (ou le circuit est ouvert).
 *
 * <p>BUT : une seule exception métier pour toutes les pannes, afin que le reste de l'application
 * n'ait pas à connaître les détails techniques (réseau, délai, statut 5xx). Devient une réponse HTTP 503.</p>
 */
public class ServiceExterneIndisponibleException extends RuntimeException {

    /**
     * @param message explication courte
     * @param cause   erreur technique d'origine (gardée pour les logs)
     */
    public ServiceExterneIndisponibleException(String message, Throwable cause) {
        super(message, cause);
    }
}