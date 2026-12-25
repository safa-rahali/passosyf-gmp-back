package com.xtensus.passosyf.gmp.depouillement.domain;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.Map;

/**
 * Offre d'un fournisseur pour un lot. Seules les soumissions au dossier administratif accepté en ont une.
 *
 * @param notes  note par critère ; vide tant que l'offre n'est pas notée
 * @param lignes montants par phase ; vide tant que l'offre n'est pas chiffrée
 */
public record OffreLot(int soumissionId, Map<Integer, Integer> notes, int baremeTotal, BigDecimal seuil, List<Ligne> lignes) {

    public enum Evaluation { A_EVALUER, RETENUE, ELIMINEE }

    public record Ligne(int phaseId, int tvaId, BigDecimal montantHt, BigDecimal montantTtc) {
    }

    public Evaluation technique() {
        if (notes.isEmpty()) {
            return Evaluation.A_EVALUER;
        }
        // Comparaison exacte, sans passer par le pourcentage arrondi : la note doit dépasser le seuil (Q12).
        return BigDecimal.valueOf(100L * total()).compareTo(seuil.multiply(BigDecimal.valueOf(baremeTotal))) > 0
                ? Evaluation.RETENUE : Evaluation.ELIMINEE;
    }

    public int total() {
        return notes.values().stream().mapToInt(Integer::intValue).sum();
    }

    public BigDecimal pourcentage() {
        return notes.isEmpty() ? null
                : BigDecimal.valueOf(100L * total()).divide(BigDecimal.valueOf(baremeTotal), 2, RoundingMode.HALF_UP);
    }

    public boolean chiffree() {
        return !lignes.isEmpty();
    }

    public BigDecimal montantHt() {
        return chiffree() ? lignes.stream().map(Ligne::montantHt).reduce(BigDecimal.ZERO, BigDecimal::add) : null;
    }

    public BigDecimal montantTtc() {
        return chiffree() ? lignes.stream().map(Ligne::montantTtc).reduce(BigDecimal.ZERO, BigDecimal::add) : null;
    }
}
