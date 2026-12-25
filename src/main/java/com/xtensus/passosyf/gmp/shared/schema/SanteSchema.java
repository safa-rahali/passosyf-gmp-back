package com.xtensus.passosyf.gmp.shared.schema;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import org.springframework.boot.health.contributor.AbstractHealthIndicator;
import org.springframework.boot.health.contributor.Health;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;

/**
 * Indicateur de santé « schema » : la base contient toutes les tables et colonnes héritées dont GMP
 * a besoin ({@link ContratSchema}). Les entités JPA, ajoutées lot par lot, sont vérifiées en plus au
 * démarrage ({@code ddl-auto=validate}) ; ce contrôle couvre dès maintenant les tables des lots suivants.
 */
@Component("schema")
class SanteSchema extends AbstractHealthIndicator {

    private final JdbcClient jdbc;

    SanteSchema(JdbcClient jdbc) {
        super("Base de GMP indisponible");
        this.jdbc = jdbc;
    }

    @Override
    protected void doHealthCheck(Health.Builder etat) {
        Map<String, List<String>> contrat = ContratSchema.lire();
        List<String> manquants = manquants(contrat);
        if (manquants.isEmpty()) {
            etat.up().withDetail("tables", contrat.size());
        } else {
            etat.down().withDetail("manquants", manquants);
        }
    }

    private List<String> manquants(Map<String, List<String>> contrat) {
        Set<String> tables = new HashSet<>();
        Set<String> colonnes = new HashSet<>();
        jdbc.sql("""
                        SELECT table_name AS nom_table, column_name AS nom_colonne
                        FROM information_schema.columns WHERE table_schema = DATABASE()""")
                .query((ligne, _) -> {
                    String table = ligne.getString("nom_table").toLowerCase(Locale.ROOT);
                    tables.add(table);
                    colonnes.add(table + "." + ligne.getString("nom_colonne").toLowerCase(Locale.ROOT));
                    return table;
                })
                .list();
        List<String> manquants = new ArrayList<>();
        contrat.forEach((table, attendues) -> {
            if (!tables.contains(table)) {
                manquants.add(table);
                return;
            }
            attendues.stream()
                    .map(colonne -> table + "." + colonne)
                    .filter(colonne -> !colonnes.contains(colonne.toLowerCase(Locale.ROOT)))
                    .forEach(manquants::add);
        });
        return manquants;
    }
}
