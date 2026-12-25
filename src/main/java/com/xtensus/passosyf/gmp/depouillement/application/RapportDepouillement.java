package com.xtensus.passosyf.gmp.depouillement.application;

import com.xtensus.passosyf.gmp.appelsoffres.EtapeDepouillement;
import com.xtensus.passosyf.gmp.depouillement.application.DepouillementService.Fiche;
import com.xtensus.passosyf.gmp.depouillement.application.DepouillementService.Issue;
import com.xtensus.passosyf.gmp.depouillement.application.DepouillementService.LotFiche;
import com.xtensus.passosyf.gmp.depouillement.application.DepouillementService.Offre;
import com.xtensus.passosyf.gmp.depouillement.domain.OffreLot.Evaluation;
import com.xtensus.passosyf.gmp.shared.edition.Formats;
import com.xtensus.passosyf.gmp.shared.edition.Rapport;
import com.xtensus.passosyf.gmp.shared.edition.Tableau;
import com.xtensus.passosyf.gmp.shared.edition.Tableau.Colonne;
import com.xtensus.passosyf.gmp.shared.edition.Tableau.Ligne;
import java.util.ArrayList;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Résultat du dépouillement. Chaque lot a ses propres tableaux : l'ancien rapport répétait le premier (A20). */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class RapportDepouillement {

    private final DepouillementService depouillements;

    public Rapport produire(int id) {
        Fiche f = depouillements.obtenir(id);
        Erreurs.NON_TERMINE.si(f.etape() != EtapeDepouillement.TERMINE);
        List<Tableau> tableaux = new ArrayList<>();
        tableaux.add(Tableau.fiche("Appel d'offres").ligne("Référence", f.code()).ligne("Intitulé", f.intitule()).ligne("Objet", f.objet())
                .ligne("Ouverture des plis", Formats.date(f.dateOuverturePlis())).ligne("Nombre de lots", Formats.nombre(f.lots().size()))
                .tableau());
        tableaux.add(Tableau.de("Résultat administratif", List.of(Colonne.texte("Soumissionnaire", 5), Colonne.texte("Résultat", 2)),
                f.candidats().stream().filter(c -> c.soumissionId() != null)
                        .map(c -> Ligne.de(c.raisonSociale(), resultat(c.administratif()))).toList()));
        f.lots().forEach(l -> tableaux.add(Tableau.de("Lot " + l.lot().code() + " : " + l.lot().libelle(),
                List.of(Colonne.texte("Soumissionnaire", 5), Colonne.nombre("Moyenne", 2), Colonne.texte("Technique", 2),
                        Colonne.nombre("Montant HT", 3), Colonne.nombre("Montant TTC", 3)),
                l.offres().stream().map(o -> ligne(l, o)).toList())));
        tableaux.add(Tableau.de("Soumissions retenues", List.of(Colonne.texte("Lot", 4), Colonne.texte("Soumissionnaire", 4),
                Colonne.nombre("Montant TTC", 3), Colonne.texte("Motif du choix", 4)), f.lots().stream().map(RapportDepouillement::issue).toList()));
        return new Rapport("Depouillement_" + f.code(), "Résultat du dépouillement", f.code(), false, tableaux);
    }

    private static Ligne ligne(LotFiche lot, Offre o) {
        return new Ligne(List.of(o.raisonSociale(), o.pourcentage() == null ? "" : Formats.nombre(o.pourcentage(), 2) + "\u00A0%",
                o.technique() == Evaluation.A_EVALUER ? "Non évaluée" : resultat(o.technique()), Formats.montant(o.montantHt()),
                Formats.montant(o.montantTtc())), retenue(lot, o));
    }

    private static Ligne issue(LotFiche lot) {
        String montant = lot.offres().stream().filter(o -> retenue(lot, o)).map(o -> Formats.montant(o.montantTtc())).findFirst().orElse("");
        return Ligne.de(lot.lot().code() + " : " + lot.lot().libelle(), lot.issue() == Issue.ATTRIBUE ? lot.attributaire() : "Infructueux",
                montant, lot.motif());
    }

    private static boolean retenue(LotFiche lot, Offre offre) {
        return lot.soumissionRetenue() != null && lot.soumissionRetenue() == offre.soumissionId();
    }

    private static String resultat(Evaluation evaluation) {
        return evaluation == Evaluation.RETENUE ? "Accepté" : "Refusé";
    }
}
