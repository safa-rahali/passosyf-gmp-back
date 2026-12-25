package com.xtensus.passosyf.gmp.depouillement.application;

import com.xtensus.passosyf.gmp.appelsoffres.AppelsOffres;
import com.xtensus.passosyf.gmp.appelsoffres.EtapeDepouillement;
import com.xtensus.passosyf.gmp.appelsoffres.SuiviDepouillement.Critere;
import com.xtensus.passosyf.gmp.depouillement.Candidatures;
import com.xtensus.passosyf.gmp.depouillement.application.DepouillementService.Candidat;
import com.xtensus.passosyf.gmp.depouillement.application.DepouillementService.Fiche;
import com.xtensus.passosyf.gmp.depouillement.domain.OffreLot.Evaluation;
import com.xtensus.passosyf.gmp.depouillement.infrastructure.DepouillementJdbc;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
class CandidaturesService implements Candidatures {

    private final DepouillementService depouillements;
    private final DepouillementJdbc donnees;
    private final AppelsOffres appelsOffres;

    @Override
    public List<String> piecesARelancer(int appelOffresId, int fournisseurId) {
        Fiche f = depouillements.obtenir(appelOffresId);
        Erreurs.COMMISSION.si(!f.ecriture());
        Erreurs.ETAPE.si(f.etape() != EtapeDepouillement.ADMINISTRATIF);
        Candidat candidat = f.candidats().stream().filter(c -> c.fournisseurId() == fournisseurId).findFirst()
                .orElseThrow(Erreurs.INTROUVABLE::erreur);
        Erreurs.EXCLU.si(candidat.exclu());
        List<String> manquantes = f.criteres().stream().filter(c -> c.administratif() && !candidat.pieces().contains(c.id()))
                .map(Critere::libelle).toList();
        Erreurs.SANS_RELANCE.si(candidat.administratif() != Evaluation.ELIMINEE || manquantes.isEmpty());
        return manquantes;
    }

    @Override
    public int fournisseursAyantSoumissionne() {
        return donnees.fournisseursAvecSoumission(appelsOffres.accessibles());
    }
}
