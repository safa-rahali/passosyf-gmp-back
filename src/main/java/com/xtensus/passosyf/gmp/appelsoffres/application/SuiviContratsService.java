package com.xtensus.passosyf.gmp.appelsoffres.application;

import com.xtensus.passosyf.gmp.appelsoffres.AppelsOffres;
import com.xtensus.passosyf.gmp.appelsoffres.SuiviContrats;
import com.xtensus.passosyf.gmp.appelsoffres.infrastructure.AppelOffresJdbc;
import com.xtensus.passosyf.gmp.appelsoffres.infrastructure.SuiviContratsJdbc;
import com.xtensus.passosyf.gmp.appelsoffres.infrastructure.SuiviDepouillementJdbc;
import com.xtensus.passosyf.gmp.parametrage.CategorieEtat;
import com.xtensus.passosyf.gmp.parametrage.Referentiels;
import java.util.List;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/** Rattachement des lots à leur contrat. */
@Service
@RequiredArgsConstructor
@Transactional(propagation = Propagation.MANDATORY)
class SuiviContratsService implements SuiviContrats {

    private static final int DEPOUILLE = 6;
    private static final int CONTRAT_CONCLU = 7;

    private final AppelOffresService appelsOffres;
    private final AppelOffresJdbc donnees;
    private final SuiviContratsJdbc suivi;
    private final SuiviDepouillementJdbc depouillement;
    private final Referentiels referentiels;

    @Override
    @Transactional(readOnly = true)
    public List<AppelsOffres.Resume> depouilles() {
        int etat = etat(DEPOUILLE);
        return appelsOffres.lister().stream().filter(ao -> ao.etatId() == etat).map(ao -> appelsOffres.trouver(ao.id()))
                .flatMap(Optional::stream).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<LotDepouille> lots(int appelOffresId) {
        return suivi.lots(appelOffresId);
    }

    @Override
    public void verrouiller(int appelOffresId) {
        depouillement.verrouiller(appelOffresId);
    }

    @Override
    public void rattacher(int lotId, int marcheId, int garantieJours, List<MontantPhase> montants) {
        suivi.rattacher(lotId, marcheId, garantieJours, montants);
    }

    @Override
    public void changerGarantie(int lotId, int garantieJours) {
        suivi.changerGarantie(lotId, garantieJours);
    }

    @Override
    public void detacher(int appelOffresId, int marcheId) {
        suivi.detacher(marcheId);
        donnees.changerEtat(appelOffresId, etat(DEPOUILLE));
    }

    @Override
    public void conclure(int appelOffresId) {
        donnees.changerEtat(appelOffresId, etat(CONTRAT_CONCLU));
    }

    private int etat(int ordre) {
        return referentiels.etat(CategorieEtat.APPEL_OFFRES, ordre);
    }
}
