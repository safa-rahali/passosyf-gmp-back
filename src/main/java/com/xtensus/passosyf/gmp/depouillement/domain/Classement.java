package com.xtensus.passosyf.gmp.depouillement.domain;

import com.xtensus.passosyf.gmp.depouillement.domain.OffreLot.Evaluation;
import java.math.BigDecimal;
import java.util.List;

/** Classement des offres d'un lot : la moins chère, TTC, parmi celles que la technique retient (R8, Q15). */
public record Classement(List<OffreLot> offres) {

    /** Offres retenues au montant le plus bas : plusieurs en cas d'égalité, aucune si le lot est infructueux. */
    public List<OffreLot> gagnantes() {
        List<OffreLot> retenues = offres.stream().filter(o -> o.technique() == Evaluation.RETENUE && o.chiffree()).toList();
        BigDecimal minimum = retenues.stream().map(OffreLot::montantTtc).min(BigDecimal::compareTo).orElse(null);
        return retenues.stream().filter(o -> o.montantTtc().compareTo(minimum) == 0).toList();
    }

    /** Ordre AFT : une offre se note quand toutes les offres moins chères sont éliminées. */
    public boolean aNoter(OffreLot offre) {
        return offre.chiffree() && offres.stream().noneMatch(o -> o.chiffree() && o.technique() != Evaluation.ELIMINEE
                && o.montantTtc().compareTo(offre.montantTtc()) < 0);
    }
}
