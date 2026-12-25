package com.xtensus.passosyf.gmp.cloture.application;

import com.xtensus.passosyf.gmp.appelsoffres.SuiviExecution;
import com.xtensus.passosyf.gmp.appelsoffres.SuiviExecution.PhaseMarche;
import com.xtensus.passosyf.gmp.appelsoffres.SuiviExecution.ReceptionLot;
import com.xtensus.passosyf.gmp.cloture.application.Cloture.SuiviIntervention;
import com.xtensus.passosyf.gmp.cloture.domain.Decompte;
import com.xtensus.passosyf.gmp.cloture.domain.FicheIntervention;
import com.xtensus.passosyf.gmp.cloture.domain.Intervention;
import com.xtensus.passosyf.gmp.cloture.domain.PeriodeGarantie;
import com.xtensus.passosyf.gmp.cloture.domain.ProcesVerbal;
import com.xtensus.passosyf.gmp.cloture.infrastructure.InterventionJdbc;
import com.xtensus.passosyf.gmp.cloture.infrastructure.ReceptionJdbc;
import com.xtensus.passosyf.gmp.contrats.Marches;
import com.xtensus.passosyf.gmp.contrats.Marches.Marche;
import com.xtensus.passosyf.gmp.execution.LotsExecutes;
import com.xtensus.passosyf.gmp.execution.LotsExecutes.LotExecute;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Lecture des réceptions, de la garantie et du décompte. */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ClotureService {

    private final Marches marches;
    private final LotsExecutes execution;
    private final SuiviExecution suivi;
    private final ReceptionJdbc receptions;
    private final InterventionJdbc interventions;
    private final DecompteService decompte;

    /** @param finGarantie fin la plus proche parmi les lots en garantie */
    public record LigneContrat(Marche marche, int nombreLots, int lotsProvisoires, int lotsDefinitifs, LocalDate finGarantie) {
    }

    public List<LigneContrat> lister() {
        return marches.lister().stream().map(m -> {
            List<LotExecute> lots = execution.lots(m.id());
            List<Integer> enGarantie = lots.stream().filter(l -> l.etatOrdre() == SuiviExecution.RECEPTION_PROVISOIRE).map(LotExecute::id).toList();
            LocalDate fin = receptions.periodes(enGarantie).stream().map(PeriodeGarantie::fin).filter(Objects::nonNull)
                    .min(LocalDate::compareTo).orElse(null);
            return new LigneContrat(m, lots.size(), nombre(lots, SuiviExecution.RECEPTION_PROVISOIRE), nombre(lots, SuiviExecution.RECEPTION_DEFINITIVE),
                    fin);
        }).toList();
    }

    public Cloture obtenir(int marcheId) {
        Marche marche = marches.lire(marcheId);
        List<LotExecute> lots = execution.lots(marcheId);
        List<Integer> ids = lots.stream().map(LotExecute::id).toList();
        Map<Integer, ReceptionLot> dates = suivi.receptions(marcheId).stream().collect(Collectors.toMap(ReceptionLot::lotId, r -> r));
        // Une réception refaite dans l'ancienne application laisse deux périodes : la dernière compte.
        Map<Integer, PeriodeGarantie> periodes = receptions.periodes(ids).stream()
                .collect(Collectors.toMap(PeriodeGarantie::lotId, p -> p, (ancienne, derniere) -> derniere));
        List<ProcesVerbal> pv = receptions.pvLots(ids);
        List<Intervention> demandes = interventions.lister(ids);
        Map<Integer, List<FicheIntervention>> fiches = interventions.fiches(demandes.stream().map(Intervention::id).toList()).stream()
                .collect(Collectors.groupingBy(FicheIntervention::interventionId));
        return new Cloture(marche, receptions.pvMarche(marcheId), lots.stream().map(l -> lot(l, dates.get(l.id()), periodes.get(l.id()),
                pv.stream().filter(p -> p.lotId() == l.id()).toList(), demandes.stream().filter(i -> i.lotId() == l.id())
                        .map(i -> new SuiviIntervention(i, fiches.getOrDefault(i.id(), List.of()))).toList())).toList(),
                decompte.calculer(marche, lots));
    }

    static int joursRetard(LotExecute lot) {
        return lot.phases().stream().map(PhaseMarche::ecartJours).mapToInt(Decompte::joursRetard).sum();
    }

    private static Cloture.Lot lot(LotExecute l, ReceptionLot dates, PeriodeGarantie periode, List<ProcesVerbal> pv, List<SuiviIntervention> interventions) {
        return new Cloture.Lot(l.id(), l.code(), l.libelle(), l.avenant(), l.etatOrdre(), l.etat(), dates.provisoire(), dates.definitive(),
                periode == null ? dates.garantieJours() : periode.dureeJours(), periode == null ? null : periode.debut(),
                periode == null ? null : periode.fin(), joursRetard(l), pv, interventions);
    }

    private static int nombre(List<LotExecute> lots, int etat) {
        return (int) lots.stream().filter(l -> l.etatOrdre() >= etat).count();
    }
}
