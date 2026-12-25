package com.xtensus.passosyf.gmp.shared.schema;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * Tables et colonnes héritées lues ou écrites par l'ancienne application GMP, relevées dans son
 * mapping Hibernate ({@code schema/contrat-gmp.txt}, une ligne {@code table: colonne, colonne…}).
 */
final class ContratSchema {

    private static final String FICHIER = "/schema/contrat-gmp.txt";

    private ContratSchema() {
    }

    static Map<String, List<String>> lire() {
        try (InputStream flux = ContratSchema.class.getResourceAsStream(FICHIER)) {
            Map<String, List<String>> contrat = new TreeMap<>();
            new String(flux.readAllBytes(), StandardCharsets.UTF_8).lines()
                    .filter(ligne -> !ligne.isBlank() && !ligne.startsWith("#"))
                    .map(ligne -> ligne.split(":\\s*", 2))
                    .forEach(parties -> contrat.put(parties[0], List.of(parties[1].split(",\\s*"))));
            return contrat;
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
