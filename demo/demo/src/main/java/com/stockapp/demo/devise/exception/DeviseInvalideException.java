package com.stockapp.demo.devise.exception;

/**
 * Erreur causée par la REQUÊTE (code de devise mal formé ou inconnu), pas par une panne.
 *
 * <p>BUT : la distinguer d'une panne. Elle est ignorée par le disjoncteur (voir application.yaml),
 * n'est jamais réessayée, et devient une réponse HTTP 400.</p>
 */
public class DeviseInvalideException extends RuntimeException {

    /** @param message explication destinée au client de l'API (sans détail interne) */
    public DeviseInvalideException(String message) {
        super(message);
    }
}