package com.xtensus.passosyf.gmp.appelsoffres.application;

import com.xtensus.passosyf.gmp.appelsoffres.SuiviExecution;
import com.xtensus.passosyf.gmp.appelsoffres.domain.ParametreAppelOffres;
import com.xtensus.passosyf.gmp.appelsoffres.infrastructure.AppelOffresJdbc;
import com.xtensus.passosyf.gmp.appelsoffres.infrastructure.LotJdbc;
import com.xtensus.passosyf.gmp.appelsoffres.infrastructure.SuiviExecutionJdbc;
import com.xtensus.passosyf.gmp.parametrage.CategorieEtat;
import com.xtensus.passosyf.gmp.parametrage.Parametres;
import com.xtensus.passosyf.gmp.parametrage.Referentiels;
import com.xtensus.passosyf.gmp.shared.temps.Horloge;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/** Exécution des lots et des phases ; l'appelant contrôle le périmètre et les règles. */
@Service
@RequiredArgsConstructor
@Transactional(propagation = Propagation.MANDATORY)
class SuiviExecutionService implements SuiviExecution {

    private final SuiviExecutionJdbc suivi;
    private final AppelOffresJdbc appelsOffres;
    private final LotJdbc lots;
    private final Referentiels referentiels;
    private final Parametres parametres;
    private final Horloge horloge;

    @Override
    @Transactional(readOnly = true)
    public List<LotMarche> lots(int marcheId) {
        return suivi.lots(marcheId);
    }

    @Override
    @Transactional(readOnly = true)
    public List<PhaseMarche> phases(int marcheId) {
        return suivi.phases(marcheId);
    }

    @Override
    @Transactional(readOnly = true)
    public List<ReceptionLot> receptions(int marcheId) {
        return suivi.receptions(marcheId);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<BigDecimal> parametre(int appelOffresId, String libelle) {
        return appelsOffres.parametres(appelOffresId).stream().filter(p -> libelle.equals(p.libelle())).map(ParametreAppelOffres::valeur)
                .filter(Objects::nonNull).findFirst();
    }

    @Override
    @Transactional(readOnly = true)
    public boolean codeLotUtilise(String code, int saufLotId) {
        return lots.codeUtilise(code, saufLotId);
    }

    @Override
    public void demarrer(int phaseId, LocalDate date) {
        suivi.demarrer(phaseId, date);
    }

    @Override
    public void suivre(int phaseId, BigDecimal avancement, Integer dureePrevue) {
        suivi.suivre(phaseId, avancement, dureePrevue);
    }

    @Override
    public void finaliser(int phaseId, LocalDate date) {
        suivi.finaliser(phaseId, date, horloge.maintenant());
        changerEtatPhase(phaseId, FINALISE);
    }

    @Override
    public void valider(int phaseId, LocalDate date, int ecartJours) {
        suivi.valider(phaseId, date, horloge.maintenant(), ecartJours);
        changerEtatPhase(phaseId, VALIDE);
    }

    @Override
    public void noterAcomptes(int phaseId, BigDecimal pourcentage) {
        suivi.noterAcomptes(phaseId, pourcentage);
    }

    @Override
    public void changerEtatPhase(int phaseId, int etatOrdre) {
        suivi.changerEtatPhase(phaseId, referentiels.etat(CategorieEtat.PHASE, etatOrdre));
    }

    @Override
    public void changerEtatLot(int lotId, int etatOrdre) {
        suivi.changerEtatLot(lotId, referentiels.etat(CategorieEtat.LOT, etatOrdre));
    }

    @Override
    public void receptionnerProvisoirement(int lotId, LocalDate date, int ecartJours) {
        suivi.receptionnerProvisoirement(lotId, date, ecartJours);
        changerEtatLot(lotId, RECEPTION_PROVISOIRE);
    }

    @Override
    public void receptionnerDefinitivement(int lotId, LocalDate date) {
        suivi.receptionnerDefinitivement(lotId, date);
        changerEtatLot(lotId, RECEPTION_DEFINITIVE);
    }

    @Override
    public AvenantCree creerAvenant(int appelOffresId, int marcheId, int numero, SaisieAvenant saisie) {
        int lot = suivi.creerLotAvenant(appelOffresId, marcheId, numero, saisie, parametres.regle("lot_note_technique_pourcentage"),
                referentiels.etat(CategorieEtat.LOT, CREE));
        return new AvenantCree(lot, suivi.creerPhaseAvenant(appelOffresId, lot, saisie, referentiels.etat(CategorieEtat.PHASE, CREE)));
    }

    @Override
    public void modifierAvenant(int lotId, SaisieAvenant saisie) {
        suivi.modifierAvenant(lotId, saisie);
    }

    @Override
    public void supprimerAvenant(int lotId) {
        suivi.supprimerAvenant(lotId);
    }
}
