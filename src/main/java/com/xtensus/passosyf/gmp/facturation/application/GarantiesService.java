package com.xtensus.passosyf.gmp.facturation.application;

import com.xtensus.passosyf.gmp.contrats.Marches;
import com.xtensus.passosyf.gmp.contrats.Marches.Marche;
import com.xtensus.passosyf.gmp.documents.Documents;
import com.xtensus.passosyf.gmp.documents.Rattachement;
import com.xtensus.passosyf.gmp.execution.LotsExecutes;
import com.xtensus.passosyf.gmp.execution.LotsExecutes.LotExecute;
import com.xtensus.passosyf.gmp.facturation.application.Facturation.Plafond;
import com.xtensus.passosyf.gmp.facturation.domain.Avance;
import com.xtensus.passosyf.gmp.facturation.domain.Caution;
import com.xtensus.passosyf.gmp.facturation.infrastructure.AvanceJdbc;
import com.xtensus.passosyf.gmp.facturation.infrastructure.CautionJdbc;
import com.xtensus.passosyf.gmp.parametrage.CategorieEtat;
import com.xtensus.passosyf.gmp.parametrage.Referentiels;
import com.xtensus.passosyf.gmp.shared.journal.ActionJournal;
import com.xtensus.passosyf.gmp.shared.journal.Journal;
import com.xtensus.passosyf.gmp.shared.montant.Montants;
import com.xtensus.passosyf.gmp.shared.temps.Horloge;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Cautions définitives et avances, plafonnées par les paramètres de l'appel d'offres. */
@Service
@RequiredArgsConstructor
@Transactional
public class GarantiesService {

    /** Rang de l'état « réceptionné provisoirement » d'un lot. */
    private static final int LOT_RECEPTIONNE = 5;
    private static final int LOT_CREE = 1;

    private final Marches marches;
    private final LotsExecutes execution;
    private final FacturationService facturation;
    private final CautionJdbc cautions;
    private final AvanceJdbc avances;
    private final Documents documents;
    private final Referentiels referentiels;
    private final Journal journal;
    private final Horloge horloge;

    /** @param lotId lot de l'avance ou avenant ; vide pour une caution du contrat */
    public record SaisieCaution(Caution.Type type, Integer lotId, String banque, BigDecimal montant, LocalDate dateProduction,
                                LocalDate dateReception) {
    }

    /** @param pourcentage part du montant du lot */
    public record SaisieAvance(int lotId, String intitule, String description, LocalDate dateDemande, LocalDate dateAccord, int modeReglementId,
                               int etatId, BigDecimal pourcentage) {
    }

    public Facturation creerCaution(int marcheId, SaisieCaution s) {
        Marche marche = marches.verrouiller(marcheId);
        cautions.creer(marcheId, referentiels.etat(CategorieEtat.CAUTION, 1), controler(marche, 0, s), horloge.maintenant());
        return tracer(marcheId, ActionJournal.AJOUT, "Caution", s.banque());
    }

    /** Le type et le lot ne changent pas ; une caution héritée, sans lot, en reçoit un. */
    public Facturation modifierCaution(int marcheId, int id, SaisieCaution s) {
        Marche marche = marches.verrouiller(marcheId);
        Caution c = caution(marcheId, id);
        SaisieCaution complete = new SaisieCaution(c.type(), c.lotId() == null ? s.lotId() : c.lotId(), s.banque(), s.montant(), s.dateProduction(), s.dateReception());
        cautions.modifier(controler(marche, id, complete));
        return tracer(marcheId, ActionJournal.MODIFICATION, "Caution", s.banque());
    }

    public Facturation supprimerCaution(int marcheId, int id) {
        Marche marche = marches.verrouiller(marcheId);
        Caution c = caution(marcheId, id);
        if (c.type() == Caution.Type.MARCHE || c.lotId() != null) {
            lotOuvert(marche, c.type(), c.lotId());
        }
        exigerSansDocument(Rattachement.Type.CAUTION, id);
        cautions.supprimer(id);
        return tracer(marcheId, ActionJournal.SUPPRESSION, "Caution", c.banque());
    }

    public Facturation creerAvance(int marcheId, SaisieAvance s) {
        Marche marche = marches.verrouiller(marcheId);
        Erreurs.CONTRAT_COMMENCE.si(marche.etatOrdre() >= Marches.EN_COURS);
        avances.creer(marche.appelOffresId(), controler(marche, 0, s));
        return tracer(marcheId, ActionJournal.AJOUT, "Avance", s.intitule());
    }

    public Facturation modifierAvance(int marcheId, int id, SaisieAvance s) {
        Marche marche = marches.verrouiller(marcheId);
        Avance a = avance(marcheId, id);
        avances.modifier(controler(marche, id, new SaisieAvance(a.lotId(), s.intitule(), s.description(), s.dateDemande(), s.dateAccord(),
                s.modeReglementId(), s.etatId(), s.pourcentage())));
        return tracer(marcheId, ActionJournal.MODIFICATION, "Avance", s.intitule());
    }

    public Facturation supprimerAvance(int marcheId, int id) {
        marches.verrouiller(marcheId);
        Avance a = avance(marcheId, id);
        Erreurs.LOT_RECEPTIONNE.si(lot(marcheId, a.lotId()).etatOrdre() >= LOT_RECEPTIONNE);
        exigerSansDocument(Rattachement.Type.AVANCE, id);
        avances.supprimer(id);
        return tracer(marcheId, ActionJournal.SUPPRESSION, "Avance", a.intitule());
    }

    Caution caution(int marcheId, int id) {
        return cautions.lister(marcheId).stream().filter(c -> c.id() == id).findFirst().orElseThrow(Erreurs.INTROUVABLE::erreur);
    }

    Avance avance(int marcheId, int id) {
        return avances.lister(FacturationService.ids(execution.lots(marcheId))).stream().filter(a -> a.id() == id).findFirst()
                .orElseThrow(Erreurs.INTROUVABLE::erreur);
    }

    private Caution controler(Marche marche, int id, SaisieCaution s) {
        LotExecute lot = lotOuvert(marche, s.type(), s.lotId());
        Erreurs.DATES.si(s.dateReception().isBefore(s.dateProduction()) || s.dateReception().isAfter(horloge.aujourdhui()));
        Plafond plafond = facturation.plafondCaution(marche, s.type(), s.type() == Caution.Type.AVANCE ? lot : null, id);
        Erreurs.PARAMETRE.si(plafond.montant() == null);
        Erreurs.PLAFOND.si(s.montant().compareTo(plafond.reste()) > 0);
        BigDecimal base = s.type() == Caution.Type.AVANCE && lot != null ? lot.montantTtc() : marche.montantTtc();
        BigDecimal pourcentage = s.montant().multiply(BigDecimal.valueOf(100)).divide(base, 2, RoundingMode.HALF_UP);
        return new Caution(id, s.type(), lot == null ? null : lot.id(), s.banque().strip(), s.montant(), pourcentage, s.dateProduction(),
                s.dateReception());
    }

    /** Lot de la caution, encore ouvert ; vide pour une caution du contrat ou une caution héritée. */
    private LotExecute lotOuvert(Marche marche, Caution.Type type, Integer lotId) {
        if (type == Caution.Type.MARCHE) {
            Erreurs.CAUTION_MARCHE.si(facturation.execute(marche, execution.lots(marche.id())));
            return null;
        }
        Erreurs.LOT.si(lotId == null);
        LotExecute lot = lot(marche.id(), lotId);
        if (type == Caution.Type.AVANCE) {
            Erreurs.LOT_RECEPTIONNE.si(lot.etatOrdre() >= LOT_RECEPTIONNE);
        } else {
            Erreurs.LOT.si(!lot.avenant());
            Erreurs.AVENANT_COMMENCE.si(lot.etatOrdre() > LOT_CREE);
        }
        return lot;
    }

    private Avance controler(Marche marche, int id, SaisieAvance s) {
        LotExecute lot = lot(marche.id(), s.lotId());
        Erreurs.LOT_RECEPTIONNE.si(lot.etatOrdre() >= LOT_RECEPTIONNE);
        LocalDate aujourdhui = horloge.aujourdhui();
        Erreurs.DATES.si(s.dateDemande().isAfter(aujourdhui)
                || s.dateAccord() != null && (s.dateAccord().isBefore(s.dateDemande()) || s.dateAccord().isAfter(aujourdhui)));
        Erreurs.REFERENCE.si(!referentiels.existe("modes-reglement", s.modeReglementId())
                || referentiels.etats(CategorieEtat.AVANCE).stream().noneMatch(e -> e.id() == s.etatId()));
        Plafond plafond = facturation.plafondAvance(marche, lot.id(), id);
        Erreurs.PARAMETRE.si(plafond.montant() == null);
        Erreurs.PLAFOND.si(s.pourcentage().compareTo(plafond.reste()) > 0);
        return new Avance(id, lot.id(), s.intitule().strip(), s.description() == null ? null : s.description().strip(), s.dateDemande(),
                s.dateAccord(), s.modeReglementId(), null, s.etatId(), null, s.pourcentage(), Montants.part(lot.montantHt(), s.pourcentage()),
                Montants.part(lot.montantTtc(), s.pourcentage()));
    }

    private LotExecute lot(int marcheId, int lotId) {
        return execution.lots(marcheId).stream().filter(l -> l.id() == lotId).findFirst().orElseThrow(Erreurs.INTROUVABLE::erreur);
    }

    private void exigerSansDocument(Rattachement.Type type, int id) {
        Erreurs.DOCUMENTS.si(!documents.lister(new Rattachement(type, id)).isEmpty());
    }

    private Facturation tracer(int marcheId, ActionJournal action, String objet, String nom) {
        journal.tracer(action, objet + " : " + nom);
        return facturation.obtenir(marcheId);
    }
}
