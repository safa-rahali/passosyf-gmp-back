package com.xtensus.passosyf.gmp.appelsoffres.application;

import com.xtensus.passosyf.gmp.appelsoffres.domain.AppelOffres;
import com.xtensus.passosyf.gmp.appelsoffres.domain.Lot;
import com.xtensus.passosyf.gmp.appelsoffres.domain.Montants;
import com.xtensus.passosyf.gmp.appelsoffres.domain.Phase;
import com.xtensus.passosyf.gmp.appelsoffres.domain.SaisieLot;
import com.xtensus.passosyf.gmp.appelsoffres.domain.SaisiePhase;
import com.xtensus.passosyf.gmp.appelsoffres.infrastructure.LotJdbc;
import com.xtensus.passosyf.gmp.parametrage.CategorieEtat;
import com.xtensus.passosyf.gmp.parametrage.Parametres;
import com.xtensus.passosyf.gmp.parametrage.Referentiels;
import com.xtensus.passosyf.gmp.shared.journal.ActionJournal;
import com.xtensus.passosyf.gmp.shared.journal.Journal;
import java.math.BigDecimal;
import java.util.List;
import java.util.Objects;
import java.util.stream.Stream;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Lots et phases, en nombre fixé à l'avance. Après publication, ils se corrigent sans ajout ni retrait. */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class LotService {

    private final AppelOffresService appelsOffres;
    private final LotJdbc lots;
    private final Referentiels referentiels;
    private final Parametres parametres;
    private final Journal journal;

    public List<Lot> lister(int appelOffresId) {
        appelsOffres.exigerAccessible(appelOffresId);
        return lots.lots(appelOffresId);
    }

    @Transactional
    public List<Lot> creer(int appelOffresId, SaisieLot saisie) {
        AppelOffres ao = structureModifiable(appelOffresId);
        Erreurs.NOMBRE_ATTEINT.si(ao.lotsSaisis() >= ao.nombreLots());
        controler(0, saisie);
        lots.creer(appelOffresId, saisie, suivant(lots.lots(appelOffresId).stream().map(Lot::numero)), ttc(saisie.montantHt(), saisie.tvaId()),
                note(saisie), referentiels.etat(CategorieEtat.LOT, 1));
        journal.tracer(ActionJournal.AJOUT, "Lot : " + saisie.code());
        return lots.lots(appelOffresId);
    }

    @Transactional
    public List<Lot> modifier(int appelOffresId, int lotId, SaisieLot saisie) {
        AppelOffres ao = appelsOffres.modifiable(appelOffresId);
        Lot lot = lot(appelOffresId, lotId);
        controler(lotId, saisie);
        Erreurs.NOMBRE_INFERIEUR.si(saisie.nombrePhases() < lot.phasesSaisies());
        Erreurs.PUBLIE.si(appelsOffres.publie(ao) && saisie.nombrePhases() != lot.nombrePhases());
        lots.modifier(lotId, saisie, ttc(saisie.montantHt(), saisie.tvaId()), note(saisie));
        journal.tracer(ActionJournal.MODIFICATION, "Lot : " + saisie.code());
        return lots.lots(appelOffresId);
    }

    @Transactional
    public void supprimer(int appelOffresId, int lotId) {
        structureModifiable(appelOffresId);
        Lot lot = lot(appelOffresId, lotId);
        Erreurs.LIE.si(lot.phasesSaisies() > 0);
        lots.supprimer(lotId);
        journal.tracer(ActionJournal.SUPPRESSION, "Lot : " + lot.code());
    }

    public List<Phase> phases(int appelOffresId, int lotId) {
        lot(appelOffresId, lotId);
        return lots.phases(lotId);
    }

    @Transactional
    public List<Phase> creerPhase(int appelOffresId, int lotId, SaisiePhase saisie) {
        structureModifiable(appelOffresId);
        Lot lot = lot(appelOffresId, lotId);
        Erreurs.NOMBRE_ATTEINT.si(lot.phasesSaisies() >= lot.nombrePhases());
        lots.creerPhase(lot, saisie, suivant(lots.phases(lotId).stream().map(Phase::numero)), ttc(saisie.montantHt(), saisie.tvaId()),
                referentiels.etat(CategorieEtat.PHASE, 1));
        journal.tracer(ActionJournal.AJOUT, "Phase : " + saisie.code() + " du lot " + lot.code());
        return lots.phases(lotId);
    }

    @Transactional
    public List<Phase> modifierPhase(int appelOffresId, int lotId, int phaseId, SaisiePhase saisie) {
        appelsOffres.modifiable(appelOffresId);
        phase(appelOffresId, lotId, phaseId);
        lots.modifierPhase(phaseId, saisie, ttc(saisie.montantHt(), saisie.tvaId()));
        journal.tracer(ActionJournal.MODIFICATION, "Phase : " + saisie.code());
        return lots.phases(lotId);
    }

    @Transactional
    public void supprimerPhase(int appelOffresId, int lotId, int phaseId) {
        structureModifiable(appelOffresId);
        Phase phase = phase(appelOffresId, lotId, phaseId);
        lots.supprimerPhase(phaseId);
        journal.tracer(ActionJournal.SUPPRESSION, "Phase : " + phase.code());
    }

    private AppelOffres structureModifiable(int appelOffresId) {
        AppelOffres ao = appelsOffres.modifiable(appelOffresId);
        Erreurs.PUBLIE.si(appelsOffres.publie(ao));
        return ao;
    }

    /** Le lot doit appartenir à l'AO de l'URL, dont l'accès est contrôlé. */
    private Lot lot(int appelOffresId, int lotId) {
        appelsOffres.exigerAccessible(appelOffresId);
        return lots.lot(lotId).filter(l -> l.appelOffresId() == appelOffresId).orElseThrow(Erreurs.INTROUVABLE::erreur);
    }

    private Phase phase(int appelOffresId, int lotId, int phaseId) {
        return phases(appelOffresId, lotId).stream().filter(p -> p.id() == phaseId).findFirst()
                .orElseThrow(Erreurs.INTROUVABLE::erreur);
    }

    private void controler(int lotId, SaisieLot s) {
        Erreurs.CODE_UTILISE.si(lots.codeUtilise(s.code().strip(), lotId));
        Erreurs.REFERENCE.si(!referentiels.existe("secteurs-activite", s.secteurId()));
    }

    private BigDecimal ttc(BigDecimal ht, int tvaId) {
        return Montants.ttc(ht, referentiels.tauxTva(tvaId).orElseThrow(Erreurs.REFERENCE::erreur));
    }

    private BigDecimal note(SaisieLot s) {
        return s.noteTechnique() != null ? s.noteTechnique() : parametres.regle("lot_note_technique_pourcentage");
    }

    /** Un numéro libéré par une suppression ne crée pas de doublon. */
    private static int suivant(Stream<Integer> numeros) {
        return numeros.filter(Objects::nonNull).mapToInt(n -> n).max().orElse(0) + 1;
    }
}
