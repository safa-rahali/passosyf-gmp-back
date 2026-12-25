package com.xtensus.passosyf.gmp.depouillement;

import java.math.BigDecimal;
import java.util.List;

/** Résultat du dépouillement vu des autres modules. */
public interface Attributions {

    /** @param note note technique en pour cent, vide si elle n'est pas connue */
    record Attribution(int lotId, int fournisseurId, BigDecimal note, List<PhaseAttribuee> phases) {
    }

    record PhaseAttribuee(int phaseId, int tvaId, BigDecimal montantHt, BigDecimal montantTtc) {
    }

    /** Lots attribués d'un appel d'offres ; un lot infructueux n'y figure pas. */
    List<Attribution> attributions(int appelOffresId);
}
