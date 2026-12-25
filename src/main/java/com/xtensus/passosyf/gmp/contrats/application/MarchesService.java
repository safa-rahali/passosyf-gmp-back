package com.xtensus.passosyf.gmp.contrats.application;

import com.xtensus.passosyf.gmp.contrats.Marches;
import com.xtensus.passosyf.gmp.contrats.application.ContratService.Ligne;
import com.xtensus.passosyf.gmp.contrats.domain.Contrat;
import com.xtensus.passosyf.gmp.contrats.infrastructure.ContratJdbc;
import com.xtensus.passosyf.gmp.parametrage.CategorieEtat;
import com.xtensus.passosyf.gmp.parametrage.Referentiels;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(propagation = Propagation.MANDATORY)
class MarchesService implements Marches {

    private final ContratService contrats;
    private final ContratJdbc donnees;
    private final Referentiels referentiels;

    @Override
    @Transactional(readOnly = true)
    public List<Marche> lister() {
        return contrats.lister().stream().map(MarchesService::marche).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public Marche lire(int id) {
        return marche(contrats.ligne(id));
    }

    @Override
    public Marche verrouiller(int id) {
        donnees.verrouiller(id);
        Marche m = lire(id);
        Erreurs.RESILIE.si(m.resilie());
        return m;
    }

    @Override
    @Transactional(readOnly = true)
    public List<MontantPhase> montantsPhases(int id) {
        return donnees.montantsPhases(id);
    }

    @Override
    public void avancer(int id, int etatOrdre) {
        if (contrats.lire(id).etatOrdre() < etatOrdre) {
            donnees.changerEtat(id, referentiels.etat(CategorieEtat.MARCHE, etatOrdre));
        }
    }

    private static Marche marche(Ligne ligne) {
        Contrat c = ligne.contrat();
        return new Marche(c.id(), c.code(), c.libelle(), c.objet(), c.appelOffresId(), c.appelOffresCode(), c.fournisseurId(), ligne.titulaire(), c.etatOrdre(),
                c.etat(), c.etatId() == ContratService.ETAT_RESILIE, c.dateSignature(), c.montantHt(), c.montantTtc());
    }
}
