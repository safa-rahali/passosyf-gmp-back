package com.xtensus.passosyf.gmp.execution.application;

import com.xtensus.passosyf.gmp.appelsoffres.SuiviExecution;
import com.xtensus.passosyf.gmp.appelsoffres.SuiviExecution.LotMarche;
import com.xtensus.passosyf.gmp.appelsoffres.SuiviExecution.PhaseMarche;
import com.xtensus.passosyf.gmp.contrats.Marches;
import com.xtensus.passosyf.gmp.contrats.Marches.Marche;
import com.xtensus.passosyf.gmp.documents.Documents;
import com.xtensus.passosyf.gmp.documents.Rattachement;
import com.xtensus.passosyf.gmp.execution.application.Execution.Caution;
import com.xtensus.passosyf.gmp.execution.domain.Duree;
import com.xtensus.passosyf.gmp.execution.domain.FicheSuivi;
import com.xtensus.passosyf.gmp.execution.domain.OrdreService;
import com.xtensus.passosyf.gmp.execution.infrastructure.SuiviTechniqueJdbc;
import com.xtensus.passosyf.gmp.parametrage.Referentiels;
import com.xtensus.passosyf.gmp.shared.journal.ActionJournal;
import com.xtensus.passosyf.gmp.shared.journal.Journal;
import com.xtensus.passosyf.gmp.shared.temps.Horloge;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Objects;
import java.util.stream.Stream;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Vie d'une phase : ordre de service de début, fiches de suivi, avancement, finalisation, validation. */
@Service
@RequiredArgsConstructor
@Transactional
public class PhasesService {

    private final Marches marches;
    private final SuiviExecution suivi;
    private final ExecutionService execution;
    private final SuiviTechniqueJdbc technique;
    private final Documents documents;
    private final Referentiels referentiels;
    private final Journal journal;
    private final Horloge horloge;

    public record SaisieOrdre(String libelle, LocalDate dateEffet, LocalDate dateEdition) {
    }

    public record SaisieFiche(int typeId, String libelle, String objet, LocalDate dateEdition, boolean reserve) {
    }

    /** La phase ne commence qu'une fois la caution définitive du contrat constituée. */
    public Execution creerOrdre(int marcheId, int phaseId, SaisieOrdre s) {
        Marche marche = marches.verrouiller(marcheId);
        PhaseMarche phase = ouverte(marcheId, phaseId);
        Erreurs.DEJA_COMMENCEE.si(ordreDebut(phaseId) != null);
        Caution caution = execution.caution(marche);
        Erreurs.PARAMETRE.si(caution.requise() == null);
        Erreurs.CAUTION.si(!caution.suffisante());
        controler(marche, phaseId, s);
        technique.creerOrdre(marche.appelOffresId(), phase, OrdreService.DEBUT, s.libelle().strip(), s.dateEffet(), s.dateEdition(), null);
        suivi.demarrer(phaseId, s.dateEffet());
        return tracer(marcheId, ActionJournal.AJOUT, "Ordre de service", s.libelle());
    }

    public Execution modifierOrdre(int marcheId, int ordreId, SaisieOrdre s) {
        Marche marche = marches.verrouiller(marcheId);
        OrdreService ordre = ordreModifiable(marcheId, ordreId);
        controler(marche, ordre.phaseId(), s);
        technique.modifierOrdre(ordreId, s.libelle().strip(), s.dateEffet(), s.dateEdition());
        suivi.demarrer(ordre.phaseId(), s.dateEffet());
        return tracer(marcheId, ActionJournal.MODIFICATION, "Ordre de service", s.libelle());
    }

    public Execution supprimerOrdre(int marcheId, int ordreId) {
        marches.verrouiller(marcheId);
        OrdreService ordre = ordreModifiable(marcheId, ordreId);
        Erreurs.FICHES.si(!technique.fiches(List.of(ordre.phaseId())).isEmpty());
        exigerSansDocument(Rattachement.Type.ORDRE_SERVICE, ordreId);
        technique.supprimerOrdre(ordreId);
        suivi.demarrer(ordre.phaseId(), null);
        return tracer(marcheId, ActionJournal.SUPPRESSION, "Ordre de service", ordre.libelle());
    }

    /** La première fiche met la phase, son lot et le contrat « en cours ». */
    public Execution creerFiche(int marcheId, int phaseId, SaisieFiche s) {
        Marche marche = marches.verrouiller(marcheId);
        PhaseMarche phase = ouverte(marcheId, phaseId);
        controler(phase, s);
        technique.creerFiche(marche.appelOffresId(), phase, s.typeId(), s.libelle().strip(), s.objet().strip(), s.dateEdition(), s.reserve(),
                horloge.maintenant());
        if (phase.etatOrdre() < SuiviExecution.EN_COURS) {
            suivi.changerEtatPhase(phaseId, SuiviExecution.EN_COURS);
        }
        if (lot(marcheId, phase.lotId()).etatOrdre() < SuiviExecution.EN_COURS) {
            suivi.changerEtatLot(phase.lotId(), SuiviExecution.EN_COURS);
        }
        marches.avancer(marcheId, Marches.EN_COURS);
        return tracer(marcheId, ActionJournal.AJOUT, "Fiche de suivi", s.libelle());
    }

    public Execution modifierFiche(int marcheId, int ficheId, SaisieFiche s) {
        marches.verrouiller(marcheId);
        FicheSuivi fiche = fiche(marcheId, ficheId);
        controler(ouverte(marcheId, fiche.phaseId()), s);
        technique.modifierFiche(ficheId, s.typeId(), s.libelle().strip(), s.objet().strip(), s.dateEdition(), s.reserve());
        return tracer(marcheId, ActionJournal.MODIFICATION, "Fiche de suivi", s.libelle());
    }

    public Execution supprimerFiche(int marcheId, int ficheId) {
        marches.verrouiller(marcheId);
        FicheSuivi fiche = fiche(marcheId, ficheId);
        ouverte(marcheId, fiche.phaseId());
        exigerSansDocument(Rattachement.Type.FICHE_SUIVI, ficheId);
        technique.supprimerFiche(ficheId);
        return tracer(marcheId, ActionJournal.SUPPRESSION, "Fiche de suivi", fiche.libelle());
    }

    public Execution suivre(int marcheId, int phaseId, BigDecimal avancement, Integer dureePrevue) {
        marches.verrouiller(marcheId);
        PhaseMarche phase = ouverte(marcheId, phaseId);
        suivi.suivre(phaseId, avancement, dureePrevue);
        return tracer(marcheId, ActionJournal.MODIFICATION, "Avancement de la phase", phase.code());
    }

    /** Une réserve encore ouverte n'empêche pas la finalisation : l'écran prévient l'utilisateur. */
    public Execution finaliser(int marcheId, int phaseId, LocalDate date) {
        marches.verrouiller(marcheId);
        PhaseMarche phase = ouverte(marcheId, phaseId);
        Erreurs.PAS_COMMENCEE.si(phase.dateDemarrage() == null);
        LocalDate debut = Stream.concat(Stream.of(phase.dateDemarrage()), datesFiches(phaseId)).max(LocalDate::compareTo).orElseThrow();
        Erreurs.DATE_FINALISATION.si(horsPeriode(date, debut));
        suivi.finaliser(phaseId, date);
        avancer(marcheId, phase.lotId(), SuiviExecution.FINALISE);
        return tracer(marcheId, ActionJournal.VALIDATION, "Finalisation de la phase", phase.code());
    }

    /** Fixe l'écart avec la durée prévue, qui servira aux pénalités, et ferme la phase par un ordre de service de fin. */
    public Execution valider(int marcheId, int phaseId, LocalDate date, int interruption, String description) {
        Marche marche = marches.verrouiller(marcheId);
        PhaseMarche phase = phase(marcheId, phaseId);
        Erreurs.NON_FINALISEE.si(phase.etatOrdre() != SuiviExecution.FINALISE);
        LocalDate demarrage = phase.dateDemarrage();
        LocalDate finalisation = phase.dateFinalisation();
        Erreurs.PAS_COMMENCEE.si(demarrage == null || finalisation == null);
        Erreurs.DATE_VALIDATION.si(horsPeriode(date, finalisation));
        Erreurs.DUREE.si(phase.dureePrevue() == null);
        Erreurs.INTERRUPTION.si(interruption > Duree.interruptionMaximale(demarrage, finalisation));
        suivi.valider(phaseId, date, Duree.ecart(phase.dureePrevue(), demarrage, finalisation, interruption));
        technique.creerPvValidation(marche.appelOffresId(), phase, date, horloge.maintenant(),
                description == null || description.isBlank() ? null : description.strip());
        technique.creerOrdre(marche.appelOffresId(), phase, OrdreService.FIN, "Fin de la phase " + phase.code(), date, date, interruption);
        avancer(marcheId, phase.lotId(), SuiviExecution.VALIDE);
        return tracer(marcheId, ActionJournal.VALIDATION, "Validation de la phase", phase.code());
    }

    /** Le lot suit quand toutes ses phases ont atteint l'état, puis le contrat quand tous ses lots l'ont atteint. */
    private void avancer(int marcheId, int lotId, int etat) {
        if (suivi.phases(marcheId).stream().anyMatch(p -> p.lotId() == lotId && p.etatOrdre() < etat)) {
            return;
        }
        if (lot(marcheId, lotId).etatOrdre() < etat) {
            suivi.changerEtatLot(lotId, etat);
        }
        if (suivi.lots(marcheId).stream().allMatch(l -> l.etatOrdre() >= etat)) {
            marches.avancer(marcheId, etat == SuiviExecution.VALIDE ? Marches.VALIDE : Marches.FINALISE);
        }
    }

    private void controler(Marche marche, int phaseId, SaisieOrdre s) {
        LocalDate signature = marche.dateSignature();
        Erreurs.DATE_ORDRE.si(signature != null && s.dateEffet().isBefore(signature)
                || datesFiches(phaseId).anyMatch(f -> f.isBefore(s.dateEffet())));
        Erreurs.DATE_EDITION.si(s.dateEdition().isAfter(horloge.aujourdhui()) || signature != null && s.dateEdition().isBefore(signature));
    }

    private void controler(PhaseMarche phase, SaisieFiche s) {
        Erreurs.PAS_COMMENCEE.si(ordreDebut(phase.id()) == null || phase.dateDemarrage() == null);
        Erreurs.TYPE_FICHE.si(!referentiels.existe("types-fiche-suivi", s.typeId()));
        Erreurs.DATE_FICHE.si(horsPeriode(s.dateEdition(), phase.dateDemarrage()));
    }

    private boolean horsPeriode(LocalDate date, LocalDate debut) {
        return date.isBefore(debut) || date.isAfter(horloge.aujourdhui());
    }

    private Stream<LocalDate> datesFiches(int phaseId) {
        return technique.fiches(List.of(phaseId)).stream().map(FicheSuivi::dateEdition).filter(Objects::nonNull);
    }

    /** Ordre de service de début en vigueur, ou {@code null}. */
    private OrdreService ordreDebut(int phaseId) {
        List<OrdreService> ordres = technique.ordres(List.of(phaseId));
        return ordres.isEmpty() || !ordres.getLast().debut() ? null : ordres.getLast();
    }

    private OrdreService ordreModifiable(int marcheId, int ordreId) {
        OrdreService ordre = ordre(marcheId, ordreId);
        Erreurs.ORDRE_FIN.si(!ordre.debut());
        ouverte(marcheId, ordre.phaseId());
        return ordre;
    }

    private PhaseMarche ouverte(int marcheId, int phaseId) {
        PhaseMarche phase = phase(marcheId, phaseId);
        Erreurs.PHASE_CLOSE.si(phase.etatOrdre() >= SuiviExecution.FINALISE);
        return phase;
    }

    PhaseMarche phase(int marcheId, int phaseId) {
        return suivi.phases(marcheId).stream().filter(p -> p.id() == phaseId).findFirst().orElseThrow(Erreurs.INTROUVABLE::erreur);
    }

    OrdreService ordre(int marcheId, int id) {
        return technique.ordres(phases(marcheId)).stream().filter(o -> o.id() == id).findFirst().orElseThrow(Erreurs.INTROUVABLE::erreur);
    }

    FicheSuivi fiche(int marcheId, int id) {
        return technique.fiches(phases(marcheId)).stream().filter(f -> f.id() == id).findFirst().orElseThrow(Erreurs.INTROUVABLE::erreur);
    }

    private LotMarche lot(int marcheId, int lotId) {
        return suivi.lots(marcheId).stream().filter(l -> l.id() == lotId).findFirst().orElseThrow(Erreurs.INTROUVABLE::erreur);
    }

    private List<Integer> phases(int marcheId) {
        return suivi.phases(marcheId).stream().map(PhaseMarche::id).toList();
    }

    private void exigerSansDocument(Rattachement.Type type, int id) {
        Erreurs.DOCUMENTS.si(!documents.lister(new Rattachement(type, id)).isEmpty());
    }

    private Execution tracer(int marcheId, ActionJournal action, String objet, String code) {
        journal.tracer(action, objet + " : " + code);
        return execution.obtenir(marcheId);
    }
}
