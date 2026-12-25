package com.xtensus.passosyf.gmp.execution.application;

import com.xtensus.passosyf.gmp.appelsoffres.SuiviExecution.LotMarche;
import com.xtensus.passosyf.gmp.appelsoffres.SuiviExecution.PhaseMarche;
import com.xtensus.passosyf.gmp.contrats.Marches.Marche;
import com.xtensus.passosyf.gmp.execution.domain.Avenant;
import com.xtensus.passosyf.gmp.execution.domain.FicheSuivi;
import com.xtensus.passosyf.gmp.execution.domain.OrdreService;
import java.math.BigDecimal;
import java.util.List;

/** Vue complète de l'exécution d'un contrat. */
public record Execution(Marche marche, Caution caution, PlafondAvenants avenants, List<Lot> lots) {

    /** @param requise vide si le taux manque dans les paramètres de l'appel d'offres */
    public record Caution(BigDecimal pourcentage, BigDecimal requise, BigDecimal constituee, boolean suffisante) {
    }

    /** Plafond cumulé, en part du montant HT initial ; vide si le taux manque. */
    public record PlafondAvenants(BigDecimal pourcentage, BigDecimal plafondHt, BigDecimal engageHt, BigDecimal resteHt) {
    }

    /** @param avenant vide pour un lot, et pour un avenant hérité */
    public record Lot(LotMarche lot, Avenant avenant, List<Phase> phases) {
    }

    /** @param interruptionMaximale jours que la validation peut retirer de la durée réelle ; vide avant la finalisation */
    public record Phase(PhaseMarche phase, Integer dureeReelle, Integer interruptionMaximale, List<OrdreService> ordres, List<FicheSuivi> fiches) {
    }
}
