package com.xtensus.passosyf.gmp.parametrage.application;

import com.xtensus.passosyf.gmp.parametrage.domain.CritereCategorie;
import com.xtensus.passosyf.gmp.parametrage.infrastructure.CriteresCategorieJdbc;
import com.xtensus.passosyf.gmp.shared.journal.ActionJournal;
import com.xtensus.passosyf.gmp.shared.journal.Journal;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Critères d'une catégorie de projet : ils servent de modèle aux cahiers des charges. */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class CriteresCategorieService {

    private final CriteresCategorieJdbc criteres;
    private final ReferentielService referentiels;
    private final Journal journal;

    public List<CritereCategorie> lister(int categorieId) {
        referentiels.obtenir("categories-projet", categorieId);
        return criteres.lister(categorieId);
    }

    @Transactional
    public List<CritereCategorie> affecter(int categorieId, int critereId) {
        List<CritereCategorie> affectes = lister(categorieId);
        referentiels.obtenir("criteres", critereId);
        if (affectes.stream().anyMatch(c -> c.critereId() == critereId)) {
            throw ErreursParametrage.dejaAffecte();
        }
        criteres.affecter(categorieId, critereId);
        tracer(ActionJournal.AJOUT, categorieId, critereId);
        return criteres.lister(categorieId);
    }

    @Transactional
    public List<CritereCategorie> modifier(int categorieId, int critereId, Integer operateurId, boolean eliminatoire,
                                           Integer noteBareme, Integer valeurLimite) {
        affecte(categorieId, critereId);
        if (operateurId != null) {
            referentiels.obtenir("operateurs", operateurId);
        }
        criteres.modifier(categorieId, critereId, operateurId, eliminatoire, noteBareme, valeurLimite);
        tracer(ActionJournal.MODIFICATION, categorieId, critereId);
        return criteres.lister(categorieId);
    }

    @Transactional
    public void retirer(int categorieId, int critereId) {
        affecte(categorieId, critereId);
        criteres.retirer(categorieId, critereId);
        tracer(ActionJournal.SUPPRESSION, categorieId, critereId);
    }

    private void affecte(int categorieId, int critereId) {
        if (lister(categorieId).stream().noneMatch(c -> c.critereId() == critereId)) {
            throw ErreursParametrage.introuvable();
        }
    }

    private void tracer(ActionJournal action, int categorieId, int critereId) {
        journal.tracer(action, "Critère de catégorie de projet : " + categorieId + "-" + critereId);
    }
}
