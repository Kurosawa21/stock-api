package com.stockapp.demo.observability;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import org.springframework.stereotype.Component;

/**
 * Métriques MÉTIER du stock (par opposition aux métriques techniques que Spring Boot publie seul :
 * mémoire, requêtes HTTP, pool de connexions...).
 *
 * <p>BUT : répondre à des questions d'exploitation comme « combien de transferts de stock réussissent
 * ou échouent ? ». Les compteurs apparaissent dans /actuator/metrics et /actuator/prometheus sous le
 * nom {@code stock_transferts_total}, avec l'étiquette {@code resultat} (succes ou echec).</p>
 *
 * <p>Micrometer est à la supervision ce que SLF4J est aux logs : le code mesure une fois, et le « registre »
 * choisi (ici Prometheus) décide du format d'exposition.</p>
 */
@Component
public class StockMetrics {

    /** Nombre de transferts de stock terminés avec succès depuis le démarrage. */
    private final Counter transfertsReussis;

    /** Nombre de transferts de stock refusés ou en erreur depuis le démarrage. */
    private final Counter transfertsEchoues;

    /**
     * Crée et enregistre les deux compteurs dès le démarrage : ils apparaissent donc à 0, même avant le premier transfert.
     *
     * @param registry registre Micrometer fourni par Spring Boot
     */
    public StockMetrics(MeterRegistry registry) {
        this.transfertsReussis = Counter.builder("stock.transferts")
                .description("Nombre de transferts de stock selon leur résultat")
                .tag("resultat", "succes")
                .register(registry);
        this.transfertsEchoues = Counter.builder("stock.transferts")
                .description("Nombre de transferts de stock selon leur résultat")
                .tag("resultat", "echec")
                .register(registry);
    }

    /** À appeler quand un transfert se termine correctement. */
    public void transfertReussi() {
        transfertsReussis.increment();
    }

    /** À appeler quand un transfert est refusé (stock insuffisant...) ou échoue. */
    public void transfertEchoue() {
        transfertsEchoues.increment();
    }
}
