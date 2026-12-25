package com.xtensus.passosyf.gmp.execution;

import com.xtensus.passosyf.gmp.appelsoffres.SuiviExecution.PhaseMarche;
import java.math.BigDecimal;
import java.util.List;
import java.util.Objects;
import java.util.function.Function;

/** Lots et phases d'un contrat, avec leurs montants exacts. L'appelant contrôle l'accès au contrat. */
public interface LotsExecutes {

    record LotExecute(int id, String code, String libelle, boolean avenant, int etatOrdre, String etat, List<PhaseMarche> phases) {

        public BigDecimal montantHt() {
            return total(PhaseMarche::montantHt);
        }

        public BigDecimal montantTtc() {
            return total(PhaseMarche::montantTtc);
        }

        private BigDecimal total(Function<PhaseMarche, BigDecimal> montant) {
            return phases.stream().map(montant).filter(Objects::nonNull).reduce(BigDecimal.ZERO, BigDecimal::add);
        }
    }

    List<LotExecute> lots(int marcheId);
}
