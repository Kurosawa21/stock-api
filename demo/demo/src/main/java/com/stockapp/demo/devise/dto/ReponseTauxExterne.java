package com.stockapp.demo.devise.dto;

import java.math.BigDecimal;
import java.util.Map;

/**
 * Forme de la réponse JSON du service externe, par exemple :
 * {"amount":1.0,"base":"CAD","date":"2026-12-21","rates":{"USD":0.72}}.
 *
 * <p>BUT : lire seulement les champs dont on a besoin ; les autres sont ignorés. Cette classe est interne
 * à la fonctionnalité : elle n'est jamais exposée par ton API.</p>
 *
 * @param base  devise de départ
 * @param rates taux par devise d'arrivée
 */
public record ReponseTauxExterne(String base, Map<String, BigDecimal> rates) {
}