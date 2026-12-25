package com.xtensus.passosyf.gmp.appelsoffres.application;

import com.xtensus.passosyf.gmp.appelsoffres.domain.Cahier;
import com.xtensus.passosyf.gmp.appelsoffres.domain.Cahier.CritereCahier;
import com.xtensus.passosyf.gmp.appelsoffres.infrastructure.CahierJdbc;
import com.xtensus.passosyf.gmp.parametrage.Referentiels;
import com.xtensus.passosyf.gmp.shared.journal.ActionJournal;
import com.xtensus.passosyf.gmp.shared.journal.Journal;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Cahiers des charges, communs à toutes les autorités. Un cahier affecté à un AO ne change plus. */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class CahierService {

    private static final int CRITERE_ADMINISTRATIF = 1;
    private static final int CCTP = 3;
    private static final int CPS = 4;

    private final CahierJdbc cahiers;
    private final Referentiels referentiels;
    private final Journal journal;

    public List<Cahier> lister() {
        return cahiers.lister();
    }

    public Cahier obtenir(int id) {
        return cahiers.trouver(id).orElseThrow(Erreurs.INTROUVABLE::erreur);
    }

    @Transactional
    public Cahier creer(String code, String libelle, List<CritereCahier> criteres) {
        controler(0, code, criteres);
        int id = cahiers.creer(code.strip(), libelle.strip());
        cahiers.remplacerCriteres(id, criteres);
        journal.tracer(ActionJournal.AJOUT, "Cahier des charges : " + code.strip());
        return obtenir(id);
    }

    @Transactional
    public Cahier modifier(int id, String code, String libelle, List<CritereCahier> criteres) {
        exigerLibre(id);
        controler(id, code, criteres);
        cahiers.modifier(id, code.strip(), libelle.strip());
        cahiers.remplacerCriteres(id, criteres);
        journal.tracer(ActionJournal.MODIFICATION, "Cahier des charges : " + code.strip());
        return obtenir(id);
    }

    @Transactional
    public void supprimer(int id) {
        Cahier cahier = exigerLibre(id);
        cahiers.supprimer(id);
        journal.tracer(ActionJournal.SUPPRESSION, "Cahier des charges : " + cahier.code());
    }

    private Cahier exigerLibre(int id) {
        Cahier cahier = obtenir(id);
        Erreurs.CAHIER_UTILISE.si(cahier.nombreAppelsOffres() > 0);
        return cahier;
    }

    private void controler(int id, String code, List<CritereCahier> criteres) {
        Erreurs.CODE_UTILISE.si(cahiers.codeUtilise(code.strip(), id));
        Erreurs.CRITERES.si(criteres.stream().map(CritereCahier::critereId).distinct().count() != criteres.size());
        for (CritereCahier c : criteres) {
            Object type = referentiels.valeur("criteres", c.critereId(), "typeId").orElseThrow(Erreurs.REFERENCE::erreur);
            boolean administratif = ((Number) type).intValue() == CRITERE_ADMINISTRATIF;
            Erreurs.CRITERES.si(c.typeId() < 1 || c.typeId() > CPS
                    || c.typeId() != CPS && administratif != c.typeId() < CCTP);
            Erreurs.REFERENCE.si(c.operateurId() != null && !referentiels.existe("operateurs", c.operateurId()));
        }
    }
}
