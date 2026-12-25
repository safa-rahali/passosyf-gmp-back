package com.xtensus.passosyf.gmp.cloture.domain;

import com.xtensus.passosyf.gmp.shared.montant.Montants;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

/** Calcul du décompte d'un contrat, phase par phase, au millime. */
public final class Decompte {

    private static final BigDecimal MILLE = BigDecimal.valueOf(1000);

    private Decompte() {
    }

    /**
     * @param garantie        retenue de garantie, en pour cent du montant
     * @param sourceTva       retenue à la source, en pour cent de la TVA
     * @param sourceImpot     retenue à la source, en pour cent du TTC après retenue de garantie
     * @param penaliteJour    pénalité par jour de retard, en pour mille du montant TTC de la phase
     * @param penalitePlafond pénalité maximale, en pour cent du montant TTC de la phase
     */
    public record Taux(BigDecimal garantie, BigDecimal sourceTva, BigDecimal sourceImpot, BigDecimal penaliteJour, BigDecimal penalitePlafond) {
    }

    /** @param net montant TTC moins les retenues et la pénalité */
    public record Montant(BigDecimal ht, BigDecimal tva, BigDecimal ttc, BigDecimal garantie, BigDecimal sourceTva, BigDecimal sourceImpot,
                          int joursRetard, BigDecimal penalite, BigDecimal net) {

        static final Montant ZERO = new Montant(BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO,
                BigDecimal.ZERO, 0, BigDecimal.ZERO, BigDecimal.ZERO);

        Montant plus(Montant m) {
            return new Montant(ht.add(m.ht), tva.add(m.tva), ttc.add(m.ttc), garantie.add(m.garantie), sourceTva.add(m.sourceTva),
                    sourceImpot.add(m.sourceImpot), joursRetard + m.joursRetard, penalite.add(m.penalite), net.add(m.net));
        }
    }

    /** @param ecartJours durée prévue moins durée réelle ; vide avant la validation. Seul un retard compte (Q22). */
    public static Montant phase(BigDecimal ht, BigDecimal ttc, Integer ecartJours, Taux taux) {
        BigDecimal tva = ttc.subtract(ht);
        BigDecimal garantie = Montants.part(ttc, taux.garantie());
        BigDecimal sourceTva = Montants.part(tva, taux.sourceTva());
        BigDecimal sourceImpot = Montants.part(ttc.subtract(garantie), taux.sourceImpot());
        int retard = joursRetard(ecartJours);
        BigDecimal penalite = ttc.multiply(taux.penaliteJour()).multiply(BigDecimal.valueOf(retard)).divide(MILLE, 3, RoundingMode.HALF_UP)
                .min(Montants.part(ttc, taux.penalitePlafond()));
        return new Montant(ht, tva, ttc, garantie, sourceTva, sourceImpot, retard, penalite,
                ttc.subtract(garantie).subtract(sourceTva).subtract(sourceImpot).subtract(penalite));
    }

    public static int joursRetard(Integer ecartJours) {
        return ecartJours == null ? 0 : Math.max(0, -ecartJours);
    }

    public static Montant total(List<Montant> montants) {
        return montants.stream().reduce(Montant.ZERO, Montant::plus);
    }
}
