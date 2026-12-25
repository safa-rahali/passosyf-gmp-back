package com.xtensus.passosyf.gmp.appelsoffres.application;

import com.xtensus.passosyf.gmp.appelsoffres.EtapeDepouillement;
import com.xtensus.passosyf.gmp.appelsoffres.SuiviDepouillement;
import com.xtensus.passosyf.gmp.appelsoffres.domain.AppelOffres;
import com.xtensus.passosyf.gmp.appelsoffres.infrastructure.AppelOffresJdbc;
import com.xtensus.passosyf.gmp.appelsoffres.infrastructure.CahierJdbc;
import com.xtensus.passosyf.gmp.appelsoffres.infrastructure.LotJdbc;
import com.xtensus.passosyf.gmp.appelsoffres.infrastructure.SuiviDepouillementJdbc;
import com.xtensus.passosyf.gmp.appelsoffres.infrastructure.SuiviDepouillementJdbc.EtatLot;
import com.xtensus.passosyf.gmp.parametrage.CategorieEtat;
import com.xtensus.passosyf.gmp.parametrage.Referentiels;
import com.xtensus.passosyf.gmp.shared.temps.Horloge;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/** Avancement du dépouillement sur l'appel d'offres et ses lots. */
@Service
@RequiredArgsConstructor
@Transactional(propagation = Propagation.MANDATORY)
class SuiviDepouillementService implements SuiviDepouillement {

    /** États secondaires écrits par identifiant dans l'ancien code. */
    private static final int A_FAIRE = 1;
    private static final int TERMINEE = 3;
    private static final int INFRUCTUEUX = 7;
    /** Types 1 et 2 d'un cahier des charges : CCAG et CCAP. */
    private static final int DERNIER_TYPE_ADMINISTRATIF = 2;

    private final AppelOffresService appelsOffres;
    private final AppelOffresJdbc donnees;
    private final CahierJdbc cahiers;
    private final LotJdbc lots;
    private final SuiviDepouillementJdbc suivi;
    private final Referentiels referentiels;
    private final Horloge horloge;

    @Override
    @Transactional(readOnly = true)
    public List<Avancement> suivis() {
        return appelsOffres.lister().stream().filter(ao -> ao.annulation() == null && (appelsOffres.publie(ao) || etape(ao) != EtapeDepouillement.AVANT))
                .map(ao -> new Avancement(ao.id(), ao.code(), ao.intitule(), ao.dateOuverturePlis(), ao.etat(), etape(ao))).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public Dossier dossier(int id) {
        AppelOffres ao = appelsOffres.lire(id);
        List<Critere> criteres = ao.cahierId() == null ? List.of() : cahiers.trouver(ao.cahierId()).orElseThrow().criteres().stream()
                .map(c -> new Critere(c.critereId(), c.libelle(), c.typeId() <= DERNIER_TYPE_ADMINISTRATIF,
                        c.noteBareme() == null ? 0 : c.noteBareme())).toList();
        Map<Integer, EtatLot> etats = suivi.etatsLots(id, TERMINEE).stream().collect(Collectors.toMap(EtatLot::lotId, Function.identity()));
        List<LotDepouille> lotsDepouilles = lots.lots(id).stream().map(l -> new LotDepouille(l.id(), l.code(), l.libelle(), l.noteTechnique(),
                etats.get(l.id()).techniqueClos(), etats.get(l.id()).financierClos(), lots.phases(l.id()).stream()
                        .map(p -> new PhaseLot(p.id(), p.code(), p.libelle(), p.tvaId())).toList())).toList();
        boolean complet = ao.cahierId() != null && ao.commissionId() != null && ao.lotsComplets() && ao.phasesCompletes()
                && ao.nombreFournisseurs() > 0;
        return new Dossier(id, ao.code(), ao.intitule(), ao.objet(), ao.dateOuverturePlis(), ao.etat(), etape(ao), appelsOffres.publie(ao),
                complet, ao.commissionId(), criteres, lotsDepouilles);
    }

    @Override
    public void verrouiller(int id) {
        suivi.verrouiller(id);
    }

    @Override
    public void ouvrir(int id) {
        donnees.changerEtat(id, referentiels.etat(CategorieEtat.APPEL_OFFRES, 4));
        commencer(id, EtapeDepouillement.ADMINISTRATIF);
    }

    @Override
    public void commencer(int id, EtapeDepouillement etape) {
        suivi.avancer(id, etape, A_FAIRE, horloge.maintenant());
    }

    @Override
    public void terminer(int id, EtapeDepouillement etape) {
        suivi.avancer(id, etape, TERMINEE, horloge.maintenant());
    }

    @Override
    public void conclure(int id, boolean infructueux) {
        suivi.avancer(id, EtapeDepouillement.TERMINE, infructueux ? INFRUCTUEUX : TERMINEE, horloge.maintenant());
        if (!infructueux) {
            donnees.changerEtat(id, referentiels.etat(CategorieEtat.APPEL_OFFRES, 6));
        }
    }

    @Override
    public void cloreLot(int lotId, EtapeDepouillement etape) {
        suivi.changerEtatLot(lotId, etape, TERMINEE);
    }

    private static EtapeDepouillement etape(AppelOffres ao) {
        return EtapeDepouillement.de(ao.etapeDepouillement());
    }
}
