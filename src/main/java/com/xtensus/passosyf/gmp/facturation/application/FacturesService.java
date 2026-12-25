package com.xtensus.passosyf.gmp.facturation.application;

import com.xtensus.passosyf.gmp.appelsoffres.SuiviExecution;
import com.xtensus.passosyf.gmp.appelsoffres.SuiviExecution.PhaseMarche;
import com.xtensus.passosyf.gmp.contrats.Marches;
import com.xtensus.passosyf.gmp.contrats.Marches.Marche;
import com.xtensus.passosyf.gmp.documents.Documents;
import com.xtensus.passosyf.gmp.documents.Rattachement;
import com.xtensus.passosyf.gmp.execution.LotsExecutes;
import com.xtensus.passosyf.gmp.facturation.domain.Facture;
import com.xtensus.passosyf.gmp.facturation.domain.Facture.Ligne;
import com.xtensus.passosyf.gmp.facturation.domain.Facture.Type;
import com.xtensus.passosyf.gmp.facturation.infrastructure.FactureJdbc;
import com.xtensus.passosyf.gmp.parametrage.CategorieEtat;
import com.xtensus.passosyf.gmp.parametrage.Referentiels;
import com.xtensus.passosyf.gmp.shared.journal.ActionJournal;
import com.xtensus.passosyf.gmp.shared.journal.Journal;
import com.xtensus.passosyf.gmp.shared.montant.Montants;
import com.xtensus.passosyf.gmp.shared.temps.Horloge;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Acomptes sur l'avancement d'une phase, puis facture de la phase validée. */
@Service
@RequiredArgsConstructor
@Transactional
public class FacturesService {

    private static final BigDecimal CENT = BigDecimal.valueOf(100);

    private final Marches marches;
    private final LotsExecutes execution;
    private final SuiviExecution suivi;
    private final FacturationService facturation;
    private final FactureJdbc factures;
    private final Documents documents;
    private final Referentiels referentiels;
    private final Journal journal;
    private final Horloge horloge;

    public record Entete(String numero, String intitule, String objet, LocalDate dateEdition) {
    }

    /** @param acomptes part de chaque phase, en pour cent ; une facture porte toujours sur la phase entière */
    public Facturation creer(int marcheId, Type type, Entete s, Map<Integer, BigDecimal> acomptes) {
        Marche marche = marches.verrouiller(marcheId);
        controler(marche, s);
        List<PhaseMarche> phases = execution.lots(marcheId).stream().flatMap(l -> l.phases().stream()).filter(p -> acomptes.containsKey(p.id()))
                .toList();
        Erreurs.INTROUVABLE.si(phases.size() != acomptes.size());
        Erreurs.PHASES.si(phases.stream().map(PhaseMarche::lotId).distinct().count() != 1);
        List<Facture> existantes = lister(marcheId);
        List<Ligne> lignes = phases.stream().map(p -> type == Type.ACOMPTE ? acompte(p, acomptes.get(p.id()), existantes) : solde(p, existantes))
                .toList();
        int id = factures.creer(type, referentiels.etat(CategorieEtat.FACTURE, 1), texte(s.numero()), s.intitule().strip(), s.objet().strip(),
                s.dateEdition());
        for (int i = 0; i < lignes.size(); i++) {
            factures.ajouterLigne(id, type, marche.appelOffresId(), phases.get(i), tauxTva(phases.get(i)), lignes.get(i));
        }
        noterAcomptes(marcheId, phases.stream().map(PhaseMarche::id).toList());
        return tracer(marcheId, ActionJournal.AJOUT, type, s.intitule());
    }

    public Facturation modifier(int marcheId, int id, Entete s, int etatId) {
        Marche marche = marches.verrouiller(marcheId);
        Facture facture = facture(marcheId, id);
        controler(marche, s);
        Erreurs.REFERENCE.si(referentiels.etats(CategorieEtat.FACTURE).stream().noneMatch(e -> e.id() == etatId));
        factures.modifier(id, etatId, texte(s.numero()), s.intitule().strip(), s.objet().strip(), s.dateEdition());
        return tracer(marcheId, ActionJournal.MODIFICATION, facture.type(), s.intitule());
    }

    public Facturation supprimer(int marcheId, int id) {
        marches.verrouiller(marcheId);
        Facture facture = facture(marcheId, id);
        Erreurs.FACTURE_ENGAGEE.si(facture.etatOrdre() > 1);
        List<Integer> phases = facture.lignes().stream().map(Ligne::phaseId).toList();
        List<Facture> existantes = lister(marcheId);
        Erreurs.ACOMPTE_DEDUIT.si(facture.type() == Type.ACOMPTE
                && phases.stream().anyMatch(p -> !FacturationService.lignes(existantes, Type.FACTURE, p).isEmpty()));
        Erreurs.DOCUMENTS.si(!documents.lister(new Rattachement(Rattachement.Type.FACTURE, id)).isEmpty());
        factures.supprimer(id);
        noterAcomptes(marcheId, phases);
        return tracer(marcheId, ActionJournal.SUPPRESSION, facture.type(), facture.intitule());
    }

    Facture facture(int marcheId, int id) {
        return lister(marcheId).stream().filter(f -> f.id() == id).findFirst().orElseThrow(Erreurs.INTROUVABLE::erreur);
    }

    private List<Facture> lister(int marcheId) {
        return factures.lister(FacturationService.ids(execution.lots(marcheId)));
    }

    private static Ligne acompte(PhaseMarche p, BigDecimal pourcentage, List<Facture> existantes) {
        Erreurs.PHASE_NON_COMMENCEE.si(p.etatOrdre() < SuiviExecution.EN_COURS);
        Erreurs.DEJA_FACTUREE.si(!FacturationService.lignes(existantes, Type.FACTURE, p.id()).isEmpty());
        Erreurs.ACOMPTE.si(pourcentage == null || pourcentage.signum() <= 0
                || pourcentage.compareTo(FacturationService.acompteMaximal(p, existantes)) > 0);
        return new Ligne(0, 0, p.id(), pourcentage, Montants.part(p.montantHt(), pourcentage), Montants.part(p.montantTtc(), pourcentage),
                BigDecimal.ZERO);
    }

    private static Ligne solde(PhaseMarche p, List<Facture> existantes) {
        Erreurs.PHASE_NON_VALIDEE.si(p.etatOrdre() < SuiviExecution.VALIDE);
        Erreurs.DEJA_FACTUREE.si(!FacturationService.lignes(existantes, Type.FACTURE, p.id()).isEmpty());
        return new Ligne(0, 0, p.id(), CENT, p.montantHt(), p.montantTtc(),
                FacturationService.montantTtc(FacturationService.lignes(existantes, Type.ACOMPTE, p.id())));
    }

    /** La phase garde le total de ses acomptes, comme dans l'ancienne application. */
    private void noterAcomptes(int marcheId, List<Integer> phases) {
        List<Facture> existantes = lister(marcheId);
        phases.forEach(p -> suivi.noterAcomptes(p, FacturationService.pourcentage(FacturationService.lignes(existantes, Type.ACOMPTE, p))));
    }

    private static BigDecimal tauxTva(PhaseMarche p) {
        return p.montantHt().signum() == 0 ? BigDecimal.ZERO
                : p.montantTtc().subtract(p.montantHt()).multiply(CENT).divide(p.montantHt(), 2, RoundingMode.HALF_UP);
    }

    private void controler(Marche marche, Entete s) {
        Erreurs.DATES.si(s.dateEdition().isAfter(horloge.aujourdhui())
                || marche.dateSignature() != null && s.dateEdition().isBefore(marche.dateSignature()));
    }

    private static String texte(String valeur) {
        return valeur == null || valeur.isBlank() ? null : valeur.strip();
    }

    private Facturation tracer(int marcheId, ActionJournal action, Type type, String intitule) {
        journal.tracer(action, type.categorie() + " : " + intitule);
        return facturation.obtenir(marcheId);
    }
}
