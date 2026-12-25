package com.xtensus.passosyf.gmp.appelsoffres.application;

import com.xtensus.passosyf.gmp.appelsoffres.application.AppelOffresService.Fiche;
import com.xtensus.passosyf.gmp.appelsoffres.domain.AppelOffres;
import com.xtensus.passosyf.gmp.appelsoffres.domain.Lot;
import com.xtensus.passosyf.gmp.appelsoffres.domain.Phase;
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

/** Fiche d'un appel d'offres, avec ses lots et leurs phases. */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class RapportAppelOffres {

    private final AppelOffresService appelsOffres;
    private final LotService lots;

    public Rapport produire(int id) {
        Fiche fiche = appelsOffres.obtenir(id);
        AppelOffres ao = fiche.appelOffres();
        List<Tableau> tableaux = new ArrayList<>();
        tableaux.add(Tableau.fiche("Appel d'offres").ligne("Référence", ao.code()).ligne("Intitulé", ao.intitule()).ligne("Objet", ao.objet())
                .ligne("État", ao.etat()).ligne("Commission", fiche.commission()).ligne("Cahier des charges", fiche.cahier())
                .ligne("Publication", Formats.date(ao.datePublication())).ligne("Limite de retrait", Formats.date(ao.dateLimiteRetrait()))
                .ligne("Limite de remise", Formats.date(ao.dateLimiteRemise())).ligne("Ouverture des plis", Formats.date(ao.dateOuverturePlis()))
                .ligne("Coût estimé", Formats.montant(ao.coutEstime())).ligne("Nombre de lots", Formats.nombre(ao.nombreLots())).tableau());
        for (Lot lot : lots.lister(id)) {
            tableaux.add(Tableau.fiche("Lot " + lot.code() + " : " + lot.libelle()).ligne("Objet", lot.objet())
                    .ligne("Durée d'exécution (jours)", Formats.nombre(lot.dureeExecution())).ligne("Nombre de phases", Formats.nombre(lot.nombrePhases()))
                    .ligne("Montant HT", Formats.montant(lot.montantHt())).ligne("Montant TTC", Formats.montant(lot.montantTtc())).tableau());
            tableaux.add(Tableau.de("Phases du lot " + lot.code(), List.of(Colonne.centree("N°", 1), Colonne.texte("Code", 3),
                    Colonne.texte("Libellé", 4), Colonne.texte("Objet", 5), Colonne.nombre("Montant HT", 3), Colonne.nombre("Montant TTC", 3)),
                    lots.phases(id, lot.id()).stream().map(RapportAppelOffres::ligne).toList()));
        }
        return new Rapport("AO_" + ao.code(), "Fiche d'appel d'offres", ao.code(), false, tableaux);
    }

    private static Ligne ligne(Phase p) {
        return Ligne.de(Formats.nombre(p.numero()), p.code(), p.libelle(), p.objet(), Formats.montant(p.montantHt()), Formats.montant(p.montantTtc()));
    }
}
