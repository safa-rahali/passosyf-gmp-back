package com.xtensus.passosyf.gmp.facturation.domain;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Caution d'un contrat (table héritée {@code cautiondefinitive}).
 *
 * @param lotId vide pour une caution du contrat, et pour une caution héritée
 */
public record Caution(int id, Type type, Integer lotId, String banque, BigDecimal montant, BigDecimal pourcentage, LocalDate dateProduction,
                      LocalDate dateReception) {

    /** Les noms sont ceux de la colonne {@code cautionDefinitveType}, chacun avec son taux maximal. */
    public enum Type {
        MARCHE("Marche", "marche_caution_pourcentage"),
        AVANCE("Avance", "avance_caution_pourcentage"),
        AVENANT("Avenant", "avenant_caution_pourcentage");

        private final String libelle;
        private final String parametre;

        Type(String libelle, String parametre) {
            this.libelle = libelle;
            this.parametre = parametre;
        }

        public String libelle() {
            return libelle;
        }

        public String parametre() {
            return parametre;
        }
    }
}
