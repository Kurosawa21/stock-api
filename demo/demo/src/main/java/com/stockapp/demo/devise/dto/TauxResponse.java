package com.stockapp.demo.devise.dto;

import java.math.BigDecimal;

/**
 * Réponse de ton API pour une demande de taux de change.
 *
 * <p>BUT : isoler le contrat de ton API de celui du service externe (qui peut changer sans que tes clients le sachent).</p>
 *
 * @param de   devise de départ (ex. CAD)
 * @param vers devise d'arrivée (ex. USD)
 * @param taux combien d'unités de la devise d'arrivée valent 1 unité de la devise de départ
 */
public record TauxResponse(String de, String vers, BigDecimal taux) {
}