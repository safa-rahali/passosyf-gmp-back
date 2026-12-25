package com.xtensus.passosyf.gmp.shared.montant;

import java.math.BigDecimal;
import java.math.RoundingMode;

/** Calculs en dinars, exacts, arrondis au millime (Q30). */
public final class Montants {

    private static final BigDecimal CENT = BigDecimal.valueOf(100);

    private Montants() {
    }

    public static BigDecimal ttc(BigDecimal ht, BigDecimal taux) {
        return ht.add(ht.multiply(taux).divide(CENT)).setScale(3, RoundingMode.HALF_UP);
    }

    /** Pourcentage d'un montant. */
    public static BigDecimal part(BigDecimal montant, BigDecimal taux) {
        return montant.multiply(taux).divide(CENT, 3, RoundingMode.HALF_UP);
    }
}
