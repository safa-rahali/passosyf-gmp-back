package com.xtensus.passosyf.gmp.facturation.application;

import com.xtensus.passosyf.gmp.appelsoffres.SuiviExecution;
import com.xtensus.passosyf.gmp.appelsoffres.SuiviExecution.PhaseMarche;
import com.xtensus.passosyf.gmp.contrats.Marches;
import com.xtensus.passosyf.gmp.contrats.Marches.Marche;
import com.xtensus.passosyf.gmp.execution.LotsExecutes;
import com.xtensus.passosyf.gmp.execution.LotsExecutes.LotExecute;
import com.xtensus.passosyf.gmp.facturation.application.Facturation.Plafond;
import com.xtensus.passosyf.gmp.facturation.domain.Avance;
import com.xtensus.passosyf.gmp.facturation.domain.Caution;
import com.xtensus.passosyf.gmp.facturation.domain.Facture;
import com.xtensus.passosyf.gmp.facturation.domain.Facture.Ligne;
import com.xtensus.passosyf.gmp.facturation.domain.Facture.Type;
import com.xtensus.passosyf.gmp.facturation.infrastructure.AvanceJdbc;
import com.xtensus.passosyf.gmp.facturation.infrastructure.CautionJdbc;
import com.xtensus.passosyf.gmp.facturation.infrastructure.FactureJdbc;
import com.xtensus.passosyf.gmp.parametrage.CategorieEtat;
import com.xtensus.passosyf.gmp.parametrage.Referentiels;
import com.xtensus.passosyf.gmp.shared.montant.Montants;
import java.math.BigDecimal;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Lecture de la facturation : plafonds, cautions, avances, acomptes et factures. */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class FacturationService {

    private static final String TAUX_AVANCE = "lot_avance_pourcentage";

    private final Marches marches;
    private final LotsExecutes execution;
    private final SuiviExecution suivi;
    private final CautionJdbc cautions;
    private final AvanceJdbc avances;
    private final FactureJdbc factures;
    private final Referentiels referentiels;

    /** @param factureTtc acomptes et factures, sans compter deux fois les acomptes déduits */
    public record LigneContrat(Marche marche, BigDecimal totalTtc, BigDecimal factureTtc, int nombreFactures) {
    }

    public List<LigneContrat> lister() {
        return marches.lister().stream().map(m -> {
            List<LotExecute> lots = execution.lots(m.id());
            List<Facture> liste = factures.lister(ids(lots));
            BigDecimal facture = liste.stream().flatMap(f -> f.lignes().stream()).map(l -> l.montantTtc().subtract(l.acomptesTtc()))
                    .reduce(BigDecimal.ZERO, BigDecimal::add);
            return new LigneContrat(m, lots.stream().map(LotExecute::montantTtc).reduce(BigDecimal.ZERO, BigDecimal::add), facture, liste.size());
        }).toList();
    }

    public Facturation obtenir(int marcheId) {
        Marche marche = marches.lire(marcheId);
        List<LotExecute> lots = execution.lots(marcheId);
        List<Avance> listeAvances = avances.lister(ids(lots));
        List<Facture> listeFactures = factures.lister(ids(lots));
        return new Facturation(marche, execute(marche, lots), plafondCaution(marche, Caution.Type.MARCHE, null, 0),
                plafondCaution(marche, Caution.Type.AVENANT, null, 0), cautions.lister(marcheId),
                lots.stream().map(l -> lot(marche, l, listeFactures)).toList(), listeAvances, listeFactures,
                referentiels.etats(CategorieEtat.AVANCE), referentiels.etats(CategorieEtat.FACTURE));
    }

    /** Un ordre de service de début suffit : la caution du contrat l'a conditionné. */
    boolean execute(Marche marche, List<LotExecute> lots) {
        return marche.etatOrdre() >= Marches.EN_COURS || lots.stream().flatMap(l -> l.phases().stream()).anyMatch(p -> p.dateDemarrage() != null);
    }

    /** La caution d'une avance se rapporte au lot ; celles du contrat et des avenants, au montant initial du contrat. */
    Plafond plafondCaution(Marche marche, Caution.Type type, LotExecute lot, int saufId) {
        BigDecimal taux = suivi.parametre(marche.appelOffresId(), type.parametre()).orElse(null);
        BigDecimal base = lot == null ? marche.montantTtc() : lot.montantTtc();
        BigDecimal engage = cautions.lister(marche.id()).stream()
                .filter(c -> c.type() == type && c.id() != saufId && (lot == null || c.lotId() == null || c.lotId() == lot.id()))
                .map(Caution::montant).reduce(BigDecimal.ZERO, BigDecimal::add);
        return Plafond.de(taux, taux == null || base == null ? null : Montants.part(base, taux), engage);
    }

    /** En pour cent du montant du lot. */
    Plafond plafondAvance(Marche marche, int lotId, int saufId) {
        BigDecimal taux = suivi.parametre(marche.appelOffresId(), TAUX_AVANCE).orElse(null);
        BigDecimal engage = avances.lister(List.of(lotId)).stream().filter(a -> a.id() != saufId && a.pourcentage() != null)
                .map(Avance::pourcentage).reduce(BigDecimal.ZERO, BigDecimal::add);
        return Plafond.de(taux, taux, engage);
    }

    static List<Integer> ids(List<LotExecute> lots) {
        return lots.stream().map(LotExecute::id).toList();
    }

    static List<Ligne> lignes(List<Facture> factures, Type type, int phaseId) {
        return factures.stream().filter(f -> f.type() == type).flatMap(f -> f.lignes().stream()).filter(l -> l.phaseId() == phaseId).toList();
    }

    static BigDecimal pourcentage(List<Ligne> lignes) {
        return lignes.stream().map(Ligne::pourcentage).reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    static BigDecimal montantTtc(List<Ligne> lignes) {
        return lignes.stream().map(Ligne::montantTtc).reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    static BigDecimal acompteMaximal(PhaseMarche phase, List<Facture> factures) {
        if (phase.etatOrdre() < SuiviExecution.EN_COURS || !lignes(factures, Type.FACTURE, phase.id()).isEmpty()) {
            return BigDecimal.ZERO;
        }
        return phase.avancement().subtract(pourcentage(lignes(factures, Type.ACOMPTE, phase.id()))).max(BigDecimal.ZERO);
    }

    private Facturation.Lot lot(Marche marche, LotExecute l, List<Facture> factures) {
        return new Facturation.Lot(l.id(), l.code(), l.libelle(), l.avenant(), l.etatOrdre(), l.etat(), l.montantHt(), l.montantTtc(),
                plafondAvance(marche, l.id(), 0), plafondCaution(marche, Caution.Type.AVANCE, l, 0),
                l.phases().stream().map(p -> phase(p, factures)).toList());
    }

    private static Facturation.Phase phase(PhaseMarche p, List<Facture> factures) {
        List<Ligne> acomptes = lignes(factures, Type.ACOMPTE, p.id());
        return new Facturation.Phase(p.id(), p.code(), p.libelle(), p.etatOrdre(), p.etat(), p.montantTtc(), p.avancement(), pourcentage(acomptes),
                montantTtc(acomptes), acompteMaximal(p, factures), !lignes(factures, Type.FACTURE, p.id()).isEmpty());
    }
}
