package com.xtensus.passosyf.gmp.cloture.application;

import com.xtensus.passosyf.gmp.cloture.domain.Decompte.Montant;
import com.xtensus.passosyf.gmp.cloture.domain.Decompte.Taux;
import com.xtensus.passosyf.gmp.cloture.domain.FicheIntervention;
import com.xtensus.passosyf.gmp.cloture.domain.Intervention;
import com.xtensus.passosyf.gmp.cloture.domain.ProcesVerbal;
import com.xtensus.passosyf.gmp.contrats.Marches.Marche;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/** Réceptions, garantie, interventions et décompte d'un contrat. */
public record Cloture(Marche marche, List<ProcesVerbal> procesVerbaux, List<Lot> lots, DecompteMarche decompte) {

    /** @param finGarantie vide si la durée est inconnue */
    public record Lot(int id, String code, String libelle, boolean avenant, int etatOrdre, String etat, LocalDate receptionProvisoire,
                      LocalDate receptionDefinitive, Integer garantieJours, LocalDate debutGarantie, LocalDate finGarantie, int joursRetard,
                      List<ProcesVerbal> procesVerbaux, List<SuiviIntervention> interventions) {
    }

    public record SuiviIntervention(Intervention intervention, List<FicheIntervention> fiches) {
    }

    /**
     * @param tauxManquants codes des paramètres à renseigner ; le décompte n'est calculé que si la liste est vide
     * @param definitif     faux tant que le contrat n'est pas réceptionné définitivement
     */
    public record DecompteMarche(List<String> tauxManquants, boolean definitif, Taux taux, List<LigneLot> lots, Solde total) {
    }

    public record LigneLot(int lotId, List<LignePhase> phases, Solde total) {
    }

    public record LignePhase(int phaseId, String code, String libelle, Montant montant) {
    }

    /**
     * @param solde montant net moins les avances et les acomptes, comme dans l'ancienne application
     * @param reste solde moins les factures déjà établies
     */
    public record Solde(Montant montant, BigDecimal avances, BigDecimal acomptes, BigDecimal solde, BigDecimal factures, BigDecimal reste) {
    }
}
