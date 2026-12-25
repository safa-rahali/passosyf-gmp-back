package com.xtensus.passosyf.gmp.execution.application;

import com.xtensus.passosyf.gmp.appelsoffres.SuiviExecution;
import com.xtensus.passosyf.gmp.appelsoffres.SuiviExecution.LotMarche;
import com.xtensus.passosyf.gmp.appelsoffres.SuiviExecution.PhaseMarche;
import com.xtensus.passosyf.gmp.contrats.Marches;
import com.xtensus.passosyf.gmp.contrats.Marches.Marche;
import com.xtensus.passosyf.gmp.contrats.Marches.MontantPhase;
import com.xtensus.passosyf.gmp.execution.CautionsDefinitives;
import com.xtensus.passosyf.gmp.execution.LotsExecutes;
import com.xtensus.passosyf.gmp.execution.application.Execution.Caution;
import com.xtensus.passosyf.gmp.execution.application.Execution.PlafondAvenants;
import com.xtensus.passosyf.gmp.execution.domain.Avenant;
import com.xtensus.passosyf.gmp.execution.domain.Duree;
import com.xtensus.passosyf.gmp.execution.domain.FicheSuivi;
import com.xtensus.passosyf.gmp.execution.domain.OrdreService;
import com.xtensus.passosyf.gmp.execution.infrastructure.AvenantJdbc;
import com.xtensus.passosyf.gmp.execution.infrastructure.SuiviTechniqueJdbc;
import com.xtensus.passosyf.gmp.shared.montant.Montants;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Lecture de l'exécution d'un contrat et de ce qui la conditionne. */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ExecutionService implements LotsExecutes {

    private static final String TAUX_CAUTION = "marche_caution_pourcentage";
    private static final String TAUX_AVENANT = "marche_avenant_pourcentage";
    /** Les cautions héritées sont en FLOAT, à 7 chiffres environ : un écart de cet ordre n'est pas un manque. */
    private static final BigDecimal PRECISION_FLOAT = new BigDecimal("0.9999995");

    private final Marches marches;
    private final SuiviExecution suivi;
    private final SuiviTechniqueJdbc technique;
    private final AvenantJdbc avenants;
    private final CautionsDefinitives cautions;

    /** @param avancement moyenne des phases, pondérée par leur montant */
    public record Ligne(Marche marche, int nombrePhases, int phasesValidees, int nombreAvenants, BigDecimal avancement) {
    }

    public List<Ligne> lister() {
        return marches.lister().stream().map(m -> {
            List<PhaseMarche> phases = phases(m.id());
            return new Ligne(m, phases.size(), (int) phases.stream().filter(p -> p.etatOrdre() >= SuiviExecution.VALIDE).count(),
                    (int) suivi.lots(m.id()).stream().filter(LotMarche::avenant).count(), avancement(phases));
        }).toList();
    }

    public Execution obtenir(int marcheId) {
        Marche marche = marches.lire(marcheId);
        List<PhaseMarche> phases = phases(marcheId);
        List<Integer> ids = phases.stream().map(PhaseMarche::id).toList();
        Map<Integer, List<OrdreService>> ordres = technique.ordres(ids).stream().collect(Collectors.groupingBy(OrdreService::phaseId));
        Map<Integer, List<FicheSuivi>> fiches = technique.fiches(ids).stream().collect(Collectors.groupingBy(FicheSuivi::phaseId));
        Map<Integer, Avenant> details = avenants.lister(marcheId).stream().collect(Collectors.toMap(Avenant::lotId, a -> a));
        List<Execution.Lot> lots = suivi.lots(marcheId).stream().map(l -> new Execution.Lot(l, details.get(l.id()),
                phases.stream().filter(p -> p.lotId() == l.id()).map(p -> phase(p, ordres.getOrDefault(p.id(), List.of()),
                        fiches.getOrDefault(p.id(), List.of()))).toList())).toList();
        return new Execution(marche, caution(marche), plafond(marche), lots);
    }

    @Override
    public List<LotExecute> lots(int marcheId) {
        List<PhaseMarche> phases = phases(marcheId);
        return suivi.lots(marcheId).stream().map(l -> new LotExecute(l.id(), l.code(), l.libelle(), l.avenant(), l.etatOrdre(), l.etat(),
                phases.stream().filter(p -> p.lotId() == l.id()).toList())).toList();
    }

    Caution caution(Marche marche) {
        BigDecimal taux = suivi.parametre(marche.appelOffresId(), TAUX_CAUTION).orElse(null);
        BigDecimal constituee = cautions.total(marche.id());
        if (taux == null || marche.montantTtc() == null) {
            return new Caution(taux, null, constituee, false);
        }
        BigDecimal requise = Montants.part(marche.montantTtc(), taux);
        return new Caution(taux, requise, constituee, constituee.compareTo(requise.multiply(PRECISION_FLOAT)) >= 0);
    }

    PlafondAvenants plafond(Marche marche) {
        BigDecimal engage = phasesAvenant(marche.id(), 0);
        BigDecimal taux = suivi.parametre(marche.appelOffresId(), TAUX_AVENANT).orElse(null);
        if (taux == null || marche.montantHt() == null) {
            return new PlafondAvenants(taux, null, engage, null);
        }
        BigDecimal plafond = Montants.part(marche.montantHt(), taux);
        return new PlafondAvenants(taux, plafond, engage, plafond.subtract(engage).max(BigDecimal.ZERO));
    }

    /** Total HT des avenants, sauf celui du lot indiqué. */
    BigDecimal phasesAvenant(int marcheId, int saufLotId) {
        List<Integer> lots = suivi.lots(marcheId).stream().filter(l -> l.avenant() && l.id() != saufLotId).map(LotMarche::id).toList();
        return phases(marcheId).stream().filter(p -> lots.contains(p.lotId())).map(PhaseMarche::montantHt).reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    /** Phases du contrat, avec leurs montants exacts quand ils sont connus. */
    List<PhaseMarche> phases(int marcheId) {
        Map<Integer, MontantPhase> exacts = new HashMap<>();
        marches.montantsPhases(marcheId).forEach(m -> exacts.put(m.phaseId(), m));
        avenants.lister(marcheId).forEach(a -> exacts.put(a.phaseId(), new MontantPhase(a.phaseId(), a.montantHt(), a.montantTtc())));
        return suivi.phases(marcheId).stream().map(p -> exacts.containsKey(p.id()) ? avecMontant(p, exacts.get(p.id())) : p).toList();
    }

    private static PhaseMarche avecMontant(PhaseMarche p, MontantPhase m) {
        return new PhaseMarche(p.id(), p.lotId(), p.numero(), p.code(), p.libelle(), p.etatOrdre(), p.etat(), m.montantHt(), m.montantTtc(),
                p.dureePrevue(), p.avancement(), p.dateDemarrage(), p.dateFinalisation(), p.dateValidation(), p.ecartJours());
    }

    private static Execution.Phase phase(PhaseMarche p, List<OrdreService> ordres, List<FicheSuivi> fiches) {
        if (p.dateDemarrage() == null || p.dateFinalisation() == null) {
            return new Execution.Phase(p, null, null, ordres, fiches);
        }
        int interruption = ordres.stream().filter(o -> !o.debut() && o.interruptionJours() != null).mapToInt(OrdreService::interruptionJours).sum();
        return new Execution.Phase(p, Duree.brute(p.dateDemarrage(), p.dateFinalisation()) - interruption,
                Duree.interruptionMaximale(p.dateDemarrage(), p.dateFinalisation()), ordres, fiches);
    }

    private static BigDecimal avancement(List<PhaseMarche> phases) {
        BigDecimal total = BigDecimal.ZERO;
        BigDecimal fait = BigDecimal.ZERO;
        for (PhaseMarche p : phases) {
            BigDecimal montant = p.montantHt() == null ? BigDecimal.ZERO : p.montantHt();
            total = total.add(montant);
            fait = fait.add(montant.multiply(p.avancement()));
        }
        return total.signum() == 0 ? BigDecimal.ZERO : fait.divide(total, 1, RoundingMode.HALF_UP);
    }
}
