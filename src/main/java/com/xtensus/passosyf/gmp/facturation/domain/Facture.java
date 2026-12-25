package com.xtensus.passosyf.gmp.facturation.domain;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/** Projet de facture ou d'acompte d'un lot (table héritée {@code ficheverificationfacture}). */
public record Facture(int id, Type type, int lotId, String numero, String intitule, String objet, LocalDate dateEdition, int etatId, String etat,
                      int etatOrdre, List<Ligne> lignes) {

    /** Identifiants des types écrits dans l'ancien code, et catégorie portée par les lignes. */
    public enum Type {
        ACOMPTE(1, "Acompte"),
        FACTURE(2, "Facture");

        private final int id;
        private final String categorie;

        Type(int id, String categorie) {
            this.id = id;
            this.categorie = categorie;
        }

        public int id() {
            return id;
        }

        public String categorie() {
            return categorie;
        }
    }

    /** @param acomptesTtc acomptes de la phase déjà facturés, déduits du montant à payer */
    public record Ligne(int id, int factureId, int phaseId, BigDecimal pourcentage, BigDecimal montantHt, BigDecimal montantTtc,
                        BigDecimal acomptesTtc) {
    }
}
