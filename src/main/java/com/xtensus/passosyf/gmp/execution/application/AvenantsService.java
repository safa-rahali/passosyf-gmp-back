package com.xtensus.passosyf.gmp.execution.application;

import com.xtensus.passosyf.gmp.appelsoffres.SuiviExecution;
import com.xtensus.passosyf.gmp.appelsoffres.SuiviExecution.AvenantCree;
import com.xtensus.passosyf.gmp.appelsoffres.SuiviExecution.LotMarche;
import com.xtensus.passosyf.gmp.appelsoffres.SuiviExecution.SaisieAvenant;
import com.xtensus.passosyf.gmp.contrats.Marches;
import com.xtensus.passosyf.gmp.contrats.Marches.Marche;
import com.xtensus.passosyf.gmp.documents.Documents;
import com.xtensus.passosyf.gmp.documents.Rattachement;
import com.xtensus.passosyf.gmp.execution.application.Execution.PlafondAvenants;
import com.xtensus.passosyf.gmp.execution.domain.Avenant;
import com.xtensus.passosyf.gmp.execution.infrastructure.AvenantJdbc;
import com.xtensus.passosyf.gmp.execution.infrastructure.SuiviTechniqueJdbc;
import com.xtensus.passosyf.gmp.parametrage.Referentiels;
import com.xtensus.passosyf.gmp.shared.journal.ActionJournal;
import com.xtensus.passosyf.gmp.shared.journal.Journal;
import com.xtensus.passosyf.gmp.shared.montant.Montants;
import com.xtensus.passosyf.gmp.shared.security.UtilisateurCourant;
import com.xtensus.passosyf.gmp.shared.temps.Horloge;
import java.math.BigDecimal;
import java.util.List;
import java.util.Objects;
import java.util.stream.Stream;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Avenants numérotés d'un contrat, plafonnés ensemble à une part du montant HT initial. */
@Service
@RequiredArgsConstructor
@Transactional
public class AvenantsService {

    private final Marches marches;
    private final SuiviExecution suivi;
    private final ExecutionService execution;
    private final AvenantJdbc avenants;
    private final SuiviTechniqueJdbc technique;
    private final Documents documents;
    private final Referentiels referentiels;
    private final UtilisateurCourant utilisateur;
    private final Journal journal;
    private final Horloge horloge;

    /** @param pourcentage part du montant HT initial du contrat */
    public record Saisie(String code, String libelle, String objet, int secteurId, int tvaId, Integer dureeExecution, BigDecimal pourcentage) {
    }

    public Execution creer(int marcheId, Saisie s) {
        Marche marche = marches.verrouiller(marcheId);
        Erreurs.CONTRAT_RECEPTIONNE.si(marche.etatOrdre() > Marches.VALIDE);
        SaisieAvenant saisie = controler(marche, 0, s);
        int numero = Stream.concat(avenants.lister(marcheId).stream().map(Avenant::numero),
                        suivi.lots(marcheId).stream().filter(LotMarche::avenant).map(LotMarche::numero))
                .filter(Objects::nonNull).mapToInt(n -> n).max().orElse(0) + 1;
        AvenantCree cree = suivi.creerAvenant(marche.appelOffresId(), marcheId, numero, saisie);
        avenants.creer(marcheId, new Avenant(cree.lotId(), cree.phaseId(), numero, s.pourcentage(), saisie.montantHt(), saisie.montantTtc()),
                s.tvaId(), horloge.maintenant(), utilisateur.identifiant());
        return tracer(marcheId, ActionJournal.AJOUT, saisie.code());
    }

    public Execution modifier(int marcheId, int lotId, Saisie s) {
        Marche marche = marches.verrouiller(marcheId);
        modifiable(marcheId, lotId);
        SaisieAvenant saisie = controler(marche, lotId, s);
        suivi.modifierAvenant(lotId, saisie);
        avenants.modifier(lotId, s.pourcentage(), s.tvaId(), saisie.montantHt(), saisie.montantTtc());
        return tracer(marcheId, ActionJournal.MODIFICATION, saisie.code());
    }

    public Execution supprimer(int marcheId, int lotId) {
        marches.verrouiller(marcheId);
        LotMarche lot = modifiable(marcheId, lotId);
        Erreurs.DOCUMENTS.si(!documents.lister(new Rattachement(Rattachement.Type.AVENANT, lotId)).isEmpty());
        avenants.supprimer(lotId);
        suivi.supprimerAvenant(lotId);
        return tracer(marcheId, ActionJournal.SUPPRESSION, lot.code());
    }

    LotMarche avenant(int marcheId, int lotId) {
        return suivi.lots(marcheId).stream().filter(l -> l.id() == lotId && l.avenant()).findFirst().orElseThrow(Erreurs.INTROUVABLE::erreur);
    }

    /** Un ordre de service suffit à engager l'avenant, même avant la première fiche de suivi. */
    private LotMarche modifiable(int marcheId, int lotId) {
        LotMarche lot = avenant(marcheId, lotId);
        List<Integer> phases = suivi.phases(marcheId).stream().filter(p -> p.lotId() == lotId).map(SuiviExecution.PhaseMarche::id).toList();
        Erreurs.AVENANT_COMMENCE.si(lot.etatOrdre() > SuiviExecution.CREE || !technique.ordres(phases).isEmpty());
        return lot;
    }

    private SaisieAvenant controler(Marche marche, int lotId, Saisie s) {
        String code = s.code().strip();
        Erreurs.CODE_UTILISE.si(suivi.codeLotUtilise(code, lotId));
        BigDecimal taux = referentiels.tauxTva(s.tvaId()).orElseThrow(Erreurs.REFERENCE::erreur);
        Erreurs.REFERENCE.si(!referentiels.existe("secteurs-activite", s.secteurId()));
        PlafondAvenants plafond = execution.plafond(marche);
        Erreurs.PARAMETRE.si(plafond.plafondHt() == null);
        BigDecimal ht = ExecutionService.part(marche.montantHt(), s.pourcentage());
        Erreurs.PLAFOND.si(execution.phasesAvenant(marche.id(), lotId).add(ht).compareTo(plafond.plafondHt()) > 0);
        return new SaisieAvenant(code, s.libelle().strip(), s.objet().strip(), s.secteurId(), s.tvaId(), s.dureeExecution(), ht,
                Montants.ttc(ht, taux));
    }

    private Execution tracer(int marcheId, ActionJournal action, String code) {
        journal.tracer(action, "Avenant : " + code);
        return execution.obtenir(marcheId);
    }
}
