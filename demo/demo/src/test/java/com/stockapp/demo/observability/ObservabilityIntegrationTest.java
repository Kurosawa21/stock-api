package com.stockapp.demo.observability;

import com.stockapp.demo.IntegrationTestBase;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Tests d'intégration de la supervision : sondes de santé, protection d'Actuator, métriques et identifiant de requête.
 *
 * <p>BUT : prouver que la supervision est utile (sondes joignables par l'orchestrateur) ET sûre (aucun
 * détail interne exposé à un anonyme, endpoints sensibles fermés), et que cela reste vrai après chaque modification.</p>
 */
class ObservabilityIntegrationTest extends IntegrationTestBase {

    /** Un anonyme voit seulement UP ou DOWN : jamais la liste des composants (base de données, disque...). */
    @Test
    @DisplayName("santé publique : statut UP sans aucun détail")
    void sante_publique_sans_detail() throws Exception {
        mvc.perform(get("/actuator/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"))
                .andExpect(jsonPath("$.components").doesNotExist());
    }

    /** Liveness : « le processus est-il vivant ? ». Readiness : « peut-il recevoir du trafic ? ». */
    @Test
    @DisplayName("sondes liveness et readiness publiques")
    void sondes_liveness_et_readiness() throws Exception {
        mvc.perform(get("/actuator/health/liveness"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"));
        mvc.perform(get("/actuator/health/readiness"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"));
    }

    /** L'ADMIN voit le détail des composants (base de données, espace disque...). */
    @Test
    @DisplayName("santé détaillée visible par l'ADMIN seulement")
    void sante_detaillee_pour_admin() throws Exception {
        mvc.perform(get("/actuator/health").with(jetonAvecRole("ADMIN")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.components").exists());
    }

    /** Les métriques sont sensibles : sans jeton, 401. */
    @Test
    @DisplayName("prometheus sans jeton : 401")
    void prometheus_refuse_sans_jeton() throws Exception {
        mvc.perform(get("/actuator/prometheus"))
                .andExpect(status().isUnauthorized());
    }

    /** Le GESTIONNAIRE est identifié mais n'a pas le droit de lire les métriques : 403. */
    @Test
    @DisplayName("prometheus pour un gestionnaire : 403")
    void prometheus_refuse_au_gestionnaire() throws Exception {
        mvc.perform(get("/actuator/prometheus").with(jetonAvecRole("GESTIONNAIRE")))
                .andExpect(status().isForbidden());
    }

    /** L'ADMIN lit les métriques au format texte Prometheus ; les métriques de la JVM y figurent. */
    @Test
    @DisplayName("prometheus pour un ADMIN : 200 avec les métriques JVM")
    void prometheus_autorise_a_admin() throws Exception {
        mvc.perform(get("/actuator/prometheus").with(jetonAvecRole("ADMIN")))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("jvm_memory_used_bytes")));
    }

    /** La métrique métier existe dès le démarrage (valeur 0) : preuve que StockMetrics est bien enregistré. */
    @Test
    @DisplayName("métrique métier stock_transferts exposée")
    void metrique_metier_exposee() throws Exception {
        mvc.perform(get("/actuator/prometheus").with(jetonAvecRole("ADMIN")))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("stock_transferts")));
    }

    /** /actuator/env révèle la configuration (donc des secrets) : il ne doit même pas être exposé. */
    @Test
    @DisplayName("endpoint env non exposé, même pour l'ADMIN")
    void endpoint_env_non_expose() throws Exception {
        mvc.perform(get("/actuator/env").with(jetonAvecRole("ADMIN")))
                .andExpect(status().isNotFound());
    }

    /** Sans en-tête fourni, le filtre génère un identifiant et le renvoie. */
    @Test
    @DisplayName("un identifiant de requête est généré et renvoyé")
    void identifiant_genere() throws Exception {
        mvc.perform(get("/actuator/health/liveness"))
                .andExpect(header().exists("X-Request-Id"));
    }

    /** Un identifiant valide fourni par le client est conservé tel quel. */
    @Test
    @DisplayName("un identifiant de requête valide est conservé")
    void identifiant_conserve() throws Exception {
        mvc.perform(get("/actuator/health/liveness").header("X-Request-Id", "mon-id-1234567"))
                .andExpect(header().string("X-Request-Id", "mon-id-1234567"));
    }

    /** Un identifiant suspect (caractères interdits) est remplacé : protection contre l'injection dans les logs. */
    @Test
    @DisplayName("un identifiant de requête suspect est remplacé")
    void identifiant_suspect_remplace() throws Exception {
        mvc.perform(get("/actuator/health/liveness").header("X-Request-Id", "<script>alert(1)</script>"))
                .andExpect(header().string("X-Request-Id", not(equalTo("<script>alert(1)</script>"))));
    }
}
