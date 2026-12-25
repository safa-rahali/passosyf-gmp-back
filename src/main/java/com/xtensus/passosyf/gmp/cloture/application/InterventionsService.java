package com.xtensus.passosyf.gmp.cloture.application;

import com.xtensus.passosyf.gmp.appelsoffres.SuiviExecution;
import com.xtensus.passosyf.gmp.cloture.domain.FicheIntervention;
import com.xtensus.passosyf.gmp.cloture.domain.Intervention;
import com.xtensus.passosyf.gmp.cloture.domain.PeriodeGarantie;
import com.xtensus.passosyf.gmp.cloture.domain.ProcesVerbal;
import com.xtensus.passosyf.gmp.cloture.infrastructure.InterventionJdbc;
import com.xtensus.passosyf.gmp.cloture.infrastructure.ReceptionJdbc;
import com.xtensus.passosyf.gmp.contrats.Marches;
import com.xtensus.passosyf.gmp.documents.Documents;
import com.xtensus.passosyf.gmp.documents.Rattachement;
import com.xtensus.passosyf.gmp.execution.LotsExecutes;
import com.xtensus.passosyf.gmp.execution.LotsExecutes.LotExecute;
import com.xtensus.passosyf.gmp.parametrage.Referentiels;
import com.xtensus.passosyf.gmp.shared.journal.ActionJournal;
import com.xtensus.passosyf.gmp.shared.journal.Journal;
import com.xtensus.passosyf.gmp.shared.security.UtilisateurCourant;
import com.xtensus.passosyf.gmp.shared.temps.Horloge;
import java.time.LocalDate;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Interventions pendant la garantie et leurs fiches ; élément auquel un document est joint. */
@Service
@RequiredArgsConstructor
@Transactional
public class InterventionsService {

    private final Marches marches;
    private final LotsExecutes execution;
    private final ClotureService cloture;
    private final InterventionJdbc interventions;
    private final ReceptionJdbc receptions;
    private final Documents documents;
    private final Referentiels referentiels;
    private final UtilisateurCourant utilisateur;
    private final Journal journal;
    private final Horloge horloge;

    public record Saisie(String libelle, String objet, LocalDate dateDemande, int typeId, int prioriteId, int statutId) {
    }

    public record SaisieFiche(LocalDate date, String intervenant, String commentaire) {
    }

    public Cloture creer(int marcheId, int lotId, Saisie s) {
        marches.verrouiller(marcheId);
        PeriodeGarantie periode = garantieOuverte(marcheId, lotId);
        interventions.creer(periode.id(), controler(periode, 0, s), horloge.maintenant());
        return tracer(marcheId, ActionJournal.AJOUT, "Intervention", s.libelle());
    }

    public Cloture modifier(int marcheId, int id, Saisie s) {
        marches.verrouiller(marcheId);
        Intervention ancienne = intervention(marcheId, id);
        PeriodeGarantie periode = garantieOuverte(marcheId, ancienne.lotId());
        Erreurs.DATE.si(fiches(id).stream().anyMatch(f -> f.date() != null && f.date().isBefore(s.dateDemande())));
        interventions.modifier(controler(periode, id, s), horloge.maintenant());
        return tracer(marcheId, ActionJournal.MODIFICATION, "Intervention", s.libelle());
    }

    public Cloture supprimer(int marcheId, int id) {
        marches.verrouiller(marcheId);
        Intervention i = intervention(marcheId, id);
        garantieOuverte(marcheId, i.lotId());
        Erreurs.FICHES.si(!fiches(id).isEmpty());
        exigerSansDocument(Rattachement.Type.INTERVENTION, id);
        interventions.supprimer(id);
        return tracer(marcheId, ActionJournal.SUPPRESSION, "Intervention", i.libelle());
    }

    public Cloture creerFiche(int marcheId, int interventionId, SaisieFiche s) {
        marches.verrouiller(marcheId);
        Intervention i = intervention(marcheId, interventionId);
        interventions.creerFiche(controler(marcheId, i, 0, s), horloge.maintenant());
        return tracer(marcheId, ActionJournal.AJOUT, "Fiche d'intervention", i.libelle());
    }

    public Cloture modifierFiche(int marcheId, int id, SaisieFiche s) {
        marches.verrouiller(marcheId);
        Intervention i = intervention(marcheId, fiche(marcheId, id).interventionId());
        interventions.modifierFiche(controler(marcheId, i, id, s), horloge.maintenant());
        return tracer(marcheId, ActionJournal.MODIFICATION, "Fiche d'intervention", i.libelle());
    }

    public Cloture supprimerFiche(int marcheId, int id) {
        marches.verrouiller(marcheId);
        Intervention i = intervention(marcheId, fiche(marcheId, id).interventionId());
        garantieOuverte(marcheId, i.lotId());
        exigerSansDocument(Rattachement.Type.FICHE_INTERVENTION, id);
        interventions.supprimerFiche(id);
        return tracer(marcheId, ActionJournal.SUPPRESSION, "Fiche d'intervention", i.libelle());
    }

    /** Contrôle l'accès avant toute lecture ou écriture de document. */
    @Transactional(readOnly = true)
    public Rattachement rattachement(int marcheId, Rattachement.Type type, int id) {
        marches.lire(marcheId);
        boolean connu = switch (type) {
            case PV_LOT -> contient(receptions.pvLots(lots(marcheId)), id);
            case PV_MARCHE -> contient(receptions.pvMarche(marcheId), id);
            case INTERVENTION -> intervention(marcheId, id) != null;
            case FICHE_INTERVENTION -> fiche(marcheId, id) != null;
            default -> false;
        };
        Erreurs.INTROUVABLE.si(!connu);
        return new Rattachement(type, id);
    }

    private static boolean contient(List<ProcesVerbal> pv, int id) {
        return pv.stream().anyMatch(p -> p.id() == id);
    }

    private Intervention controler(PeriodeGarantie periode, int id, Saisie s) {
        Erreurs.DATE.si(s.dateDemande().isAfter(horloge.aujourdhui()) || periode.debut() != null && s.dateDemande().isBefore(periode.debut()));
        Erreurs.REFERENCE.si(!referentiels.existe("types-intervention", s.typeId()) || !referentiels.existe("priorites", s.prioriteId())
                || !referentiels.existe("statuts-intervention", s.statutId()));
        return new Intervention(id, periode.lotId(), s.libelle().strip(), s.objet().strip(), s.dateDemande(), demandeur(), s.typeId(), null,
                s.prioriteId(), null, s.statutId(), null);
    }

    /** La colonne héritée est limitée à 45 caractères. */
    private String demandeur() {
        String identifiant = utilisateur.identifiant();
        return identifiant.length() > 45 ? identifiant.substring(0, 45) : identifiant;
    }

    private FicheIntervention controler(int marcheId, Intervention i, int id, SaisieFiche s) {
        garantieOuverte(marcheId, i.lotId());
        Erreurs.DATE.si(s.date().isAfter(horloge.aujourdhui()) || s.date().isBefore(i.dateDemande()));
        return new FicheIntervention(id, i.id(), s.date(), s.intervenant().strip(), s.commentaire().strip());
    }

    private PeriodeGarantie garantieOuverte(int marcheId, int lotId) {
        LotExecute lot = execution.lots(marcheId).stream().filter(l -> l.id() == lotId).findFirst().orElseThrow(Erreurs.INTROUVABLE::erreur);
        List<PeriodeGarantie> periodes = receptions.periodes(List.of(lotId));
        Erreurs.GARANTIE_FERMEE.si(lot.etatOrdre() != SuiviExecution.RECEPTION_PROVISOIRE || periodes.isEmpty());
        return periodes.getLast();
    }

    private Intervention intervention(int marcheId, int id) {
        return interventions.lister(lots(marcheId)).stream().filter(i -> i.id() == id).findFirst().orElseThrow(Erreurs.INTROUVABLE::erreur);
    }

    private FicheIntervention fiche(int marcheId, int id) {
        return interventions.fiches(interventions.lister(lots(marcheId)).stream().map(Intervention::id).toList()).stream()
                .filter(f -> f.id() == id).findFirst().orElseThrow(Erreurs.INTROUVABLE::erreur);
    }

    private List<FicheIntervention> fiches(int interventionId) {
        return interventions.fiches(List.of(interventionId));
    }

    private List<Integer> lots(int marcheId) {
        return execution.lots(marcheId).stream().map(LotExecute::id).toList();
    }

    private void exigerSansDocument(Rattachement.Type type, int id) {
        Erreurs.DOCUMENTS.si(!documents.lister(new Rattachement(type, id)).isEmpty());
    }

    private Cloture tracer(int marcheId, ActionJournal action, String objet, String nom) {
        journal.tracer(action, objet + " : " + nom);
        return cloture.obtenir(marcheId);
    }
}
