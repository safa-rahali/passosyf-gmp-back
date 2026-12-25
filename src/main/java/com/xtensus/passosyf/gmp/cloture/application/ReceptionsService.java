package com.xtensus.passosyf.gmp.cloture.application;

import com.xtensus.passosyf.gmp.appelsoffres.SuiviExecution;
import com.xtensus.passosyf.gmp.appelsoffres.SuiviExecution.PhaseMarche;
import com.xtensus.passosyf.gmp.cloture.domain.ProcesVerbal;
import com.xtensus.passosyf.gmp.cloture.infrastructure.ReceptionJdbc;
import com.xtensus.passosyf.gmp.contrats.Marches;
import com.xtensus.passosyf.gmp.contrats.Marches.Marche;
import com.xtensus.passosyf.gmp.shared.journal.ActionJournal;
import com.xtensus.passosyf.gmp.shared.journal.Journal;
import com.xtensus.passosyf.gmp.shared.security.Roles;
import com.xtensus.passosyf.gmp.shared.security.UtilisateurCourant;
import com.xtensus.passosyf.gmp.shared.temps.Horloge;
import java.time.LocalDate;
import java.util.List;
import java.util.Objects;
import java.util.stream.Stream;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Réceptions des lots et du contrat, puis clôture. Chaque étape laisse un procès-verbal. */
@Service
@RequiredArgsConstructor
@Transactional
public class ReceptionsService {

    private final Marches marches;
    private final SuiviExecution suivi;
    private final ClotureService cloture;
    private final ReceptionJdbc receptions;
    private final UtilisateurCourant utilisateur;
    private final Journal journal;
    private final Horloge horloge;

    public record Saisie(LocalDate date, String libelle, String description) {
    }

    /**
     * Ouvre la garantie du lot à la date de réception.
     *
     * @param garantieJours durée pour un lot dont le contrat n'en fixe pas, comme un avenant ; sinon ignorée
     */
    public Cloture provisoire(int marcheId, int lotId, Saisie s, Integer garantieJours) {
        Marche marche = marches.verrouiller(marcheId);
        Cloture.Lot lot = lot(marcheId, lotId);
        Erreurs.DEJA_FAIT.si(lot.etatOrdre() >= SuiviExecution.RECEPTION_PROVISOIRE);
        Erreurs.LOT_NON_VALIDE.si(lot.etatOrdre() < SuiviExecution.VALIDE);
        controler(s.date(), suivi.phases(marcheId).stream().filter(p -> p.lotId() == lotId).map(PhaseMarche::dateValidation));
        suivi.receptionnerProvisoirement(lotId, s.date(), -lot.joursRetard());
        creerPv(marche, lotId, ProcesVerbal.LOT_PROVISOIRE, s);
        receptions.ouvrirGarantie(marche.appelOffresId(), lotId, lot.code(), s.date(), lot.garantieJours() == null ? garantieJours : lot.garantieJours());
        return tracer(marcheId, "Réception provisoire du lot", lot.code());
    }

    /** L'administrateur peut réceptionner avant la fin de la garantie, avec un motif (Q24). */
    public Cloture definitive(int marcheId, int lotId, Saisie s) {
        Marche marche = marches.verrouiller(marcheId);
        Cloture.Lot lot = lot(marcheId, lotId);
        Erreurs.DEJA_FAIT.si(lot.etatOrdre() >= SuiviExecution.RECEPTION_DEFINITIVE);
        Erreurs.LOT_PROVISOIRE.si(lot.etatOrdre() < SuiviExecution.RECEPTION_PROVISOIRE);
        controler(s.date(), Stream.of(lot.receptionProvisoire()));
        boolean garantieEnCours = lot.finGarantie() == null || s.date().isBefore(lot.finGarantie());
        Erreurs.GARANTIE.si(garantieEnCours && (!utilisateur.aRole(Roles.ADMIN) || texte(s.description()) == null));
        suivi.receptionnerDefinitivement(lotId, s.date());
        creerPv(marche, lotId, ProcesVerbal.LOT_DEFINITIF, s);
        return tracer(marcheId, garantieEnCours ? "Réception définitive par dérogation du lot" : "Réception définitive du lot", lot.code());
    }

    public Cloture provisoire(int marcheId, Saisie s) {
        Marche marche = marches.verrouiller(marcheId);
        Erreurs.DEJA_FAIT.si(marche.etatOrdre() >= Marches.RECEPTION_PROVISOIRE);
        List<Cloture.Lot> lots = cloture.obtenir(marcheId).lots();
        Erreurs.LOTS_PROVISOIRES.si(lots.stream().anyMatch(l -> l.etatOrdre() < SuiviExecution.RECEPTION_PROVISOIRE));
        controler(s.date(), lots.stream().map(Cloture.Lot::receptionProvisoire));
        return avancer(marche, Marches.RECEPTION_PROVISOIRE, ProcesVerbal.MARCHE_PROVISOIRE, s, "Réception provisoire du contrat");
    }

    public Cloture definitive(int marcheId, Saisie s) {
        Marche marche = marches.verrouiller(marcheId);
        Erreurs.DEJA_FAIT.si(marche.etatOrdre() >= Marches.RECEPTION_DEFINITIVE);
        Erreurs.LOT_PROVISOIRE.si(marche.etatOrdre() < Marches.RECEPTION_PROVISOIRE);
        List<Cloture.Lot> lots = cloture.obtenir(marcheId).lots();
        Erreurs.LOTS_DEFINITIFS.si(lots.stream().anyMatch(l -> l.etatOrdre() < SuiviExecution.RECEPTION_DEFINITIVE));
        controler(s.date(), Stream.concat(lots.stream().map(Cloture.Lot::receptionDefinitive), datesPv(marcheId)));
        return avancer(marche, Marches.RECEPTION_DEFINITIVE, ProcesVerbal.MARCHE_DEFINITIF, s, "Réception définitive du contrat");
    }

    public Cloture cloturer(int marcheId, Saisie s) {
        Marche marche = marches.verrouiller(marcheId);
        Erreurs.DEJA_FAIT.si(marche.etatOrdre() >= Marches.CLOTURE);
        Erreurs.CLOTURE.si(marche.etatOrdre() < Marches.RECEPTION_DEFINITIVE);
        controler(s.date(), datesPv(marcheId));
        return avancer(marche, Marches.CLOTURE, ProcesVerbal.MARCHE_CLOTURE, s, "Clôture du contrat");
    }

    private Cloture avancer(Marche marche, int etat, int typePv, Saisie s, String objet) {
        marches.avancer(marche.id(), etat);
        receptions.creerPvMarche(marche.id(), typePv, s.libelle().strip(), s.date(), horloge.maintenant(), texte(s.description()));
        return tracer(marche.id(), objet, marche.code());
    }

    private void creerPv(Marche marche, int lotId, int typePv, Saisie s) {
        receptions.creerPvLot(marche.appelOffresId(), lotId, typePv, s.libelle().strip(), s.date(), horloge.maintenant(), texte(s.description()));
    }

    private Stream<LocalDate> datesPv(int marcheId) {
        return receptions.pvMarche(marcheId).stream().map(ProcesVerbal::date);
    }

    private void controler(LocalDate date, Stream<LocalDate> precedentes) {
        Erreurs.DATE.si(date.isAfter(horloge.aujourdhui()) || precedentes.filter(Objects::nonNull).anyMatch(date::isBefore));
    }

    private Cloture.Lot lot(int marcheId, int lotId) {
        return cloture.obtenir(marcheId).lots().stream().filter(l -> l.id() == lotId).findFirst().orElseThrow(Erreurs.INTROUVABLE::erreur);
    }

    private static String texte(String valeur) {
        return valeur == null || valeur.isBlank() ? null : valeur.strip();
    }

    private Cloture tracer(int marcheId, String objet, String code) {
        journal.tracer(ActionJournal.VALIDATION, objet + " : " + code);
        return cloture.obtenir(marcheId);
    }
}
