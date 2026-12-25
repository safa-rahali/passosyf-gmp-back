package com.xtensus.passosyf.gmp.cloture.application;

import com.xtensus.passosyf.gmp.cloture.application.Cloture.DecompteMarche;
import com.xtensus.passosyf.gmp.cloture.application.Cloture.LigneLot;
import com.xtensus.passosyf.gmp.cloture.application.Cloture.LignePhase;
import com.xtensus.passosyf.gmp.cloture.application.Cloture.Solde;
import com.xtensus.passosyf.gmp.cloture.domain.Decompte;
import com.xtensus.passosyf.gmp.cloture.domain.Decompte.Montant;
import com.xtensus.passosyf.gmp.cloture.domain.Decompte.Taux;
import com.xtensus.passosyf.gmp.contrats.Marches;
import com.xtensus.passosyf.gmp.contrats.Marches.Marche;
import com.xtensus.passosyf.gmp.execution.LotsExecutes.LotExecute;
import com.xtensus.passosyf.gmp.facturation.Reglements;
import com.xtensus.passosyf.gmp.facturation.Reglements.ReglementsLot;
import com.xtensus.passosyf.gmp.parametrage.Parametres;
import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/** Décompte d'un contrat, avenants compris, recalculé à chaque lecture. */
@Service
@RequiredArgsConstructor
class DecompteService {

    private static final String GARANTIE = "retenue_garantie_pourcentage";
    private static final String SOURCE_TVA = "retenue_source_tva_pourcentage";
    private static final String SOURCE_IMPOT = "retenue_source_impot_pourcentage";
    private static final String PENALITE_JOUR = "penalite_retard_jour_pour_mille";
    private static final String PENALITE_PLAFOND = "penalite_retard_plafond_pourcentage";

    private final Parametres parametres;
    private final Reglements reglements;

    DecompteMarche calculer(Marche marche, List<LotExecute> lots) {
        Map<String, BigDecimal> valeurs = new LinkedHashMap<>();
        for (String code : List.of(GARANTIE, SOURCE_TVA, SOURCE_IMPOT, PENALITE_JOUR, PENALITE_PLAFOND)) {
            valeurs.put(code, parametres.regleFacultative(code).orElse(null));
        }
        List<String> manquants = valeurs.entrySet().stream().filter(v -> v.getValue() == null).map(Map.Entry::getKey).toList();
        boolean definitif = marche.etatOrdre() >= Marches.RECEPTION_DEFINITIVE;
        if (!manquants.isEmpty()) {
            return new DecompteMarche(manquants, definitif, null, List.of(), null);
        }
        Taux taux = new Taux(valeurs.get(GARANTIE), valeurs.get(SOURCE_TVA), valeurs.get(SOURCE_IMPOT), valeurs.get(PENALITE_JOUR),
                valeurs.get(PENALITE_PLAFOND));
        Map<Integer, ReglementsLot> regles = reglements.lire(lots.stream().map(LotExecute::id).toList()).stream()
                .collect(Collectors.toMap(ReglementsLot::lotId, r -> r));
        List<LigneLot> lignes = lots.stream().map(l -> lot(l, regles.get(l.id()), taux)).toList();
        Solde total = solde(Decompte.total(lignes.stream().map(l -> l.total().montant()).toList()), somme(lignes, Solde::avances),
                somme(lignes, Solde::acomptes), somme(lignes, Solde::factures));
        return new DecompteMarche(manquants, definitif, taux, lignes, total);
    }

    private static LigneLot lot(LotExecute lot, ReglementsLot regle, Taux taux) {
        List<LignePhase> phases = lot.phases().stream().map(p -> new LignePhase(p.id(), p.code(), p.libelle(),
                Decompte.phase(zero(p.montantHt()), zero(p.montantTtc()), p.ecartJours(), taux))).toList();
        return new LigneLot(lot.id(), phases, solde(Decompte.total(phases.stream().map(LignePhase::montant).toList()), regle.avancesTtc(),
                regle.acomptesTtc(), regle.facturesTtc()));
    }

    private static Solde solde(Montant montant, BigDecimal avances, BigDecimal acomptes, BigDecimal factures) {
        BigDecimal solde = montant.net().subtract(avances).subtract(acomptes);
        return new Solde(montant, avances, acomptes, solde, factures, solde.subtract(factures));
    }

    private static BigDecimal somme(List<LigneLot> lots, Function<Solde, BigDecimal> valeur) {
        return lots.stream().map(LigneLot::total).map(valeur).reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private static BigDecimal zero(BigDecimal montant) {
        return montant == null ? BigDecimal.ZERO : montant;
    }
}
