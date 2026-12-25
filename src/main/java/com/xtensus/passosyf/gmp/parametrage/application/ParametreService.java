package com.xtensus.passosyf.gmp.parametrage.application;

import com.xtensus.passosyf.gmp.parametrage.domain.JeuParametres;
import com.xtensus.passosyf.gmp.parametrage.domain.ParametreGeneral;
import com.xtensus.passosyf.gmp.parametrage.infrastructure.ParametresJdbc;
import com.xtensus.passosyf.gmp.shared.journal.ActionJournal;
import com.xtensus.passosyf.gmp.shared.journal.Journal;
import java.math.BigDecimal;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Paramètres généraux et modèle des appels d'offres : seules les valeurs se modifient, les règles lisent les libellés. */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ParametreService {

    private final ParametresJdbc parametres;
    private final Journal journal;

    public List<ParametreGeneral> lister(String jeu) {
        return parametres.lister(jeu(jeu));
    }

    @Transactional
    public ParametreGeneral modifier(String code, int id, BigDecimal valeur, String contenu) {
        JeuParametres jeu = jeu(code);
        ParametreGeneral parametre = parametres.trouver(jeu, id).orElseThrow(ErreursParametrage::introuvable);
        if (valeur != null && valeur.signum() < 0) {
            throw ErreursParametrage.saisieInvalide("La valeur doit être positive ou nulle.");
        }
        if (valeur != null && "%".equals(parametre.symbole()) && valeur.compareTo(BigDecimal.valueOf(100)) > 0) {
            throw ErreursParametrage.saisieInvalide("Le pourcentage doit être compris entre 0 et 100.");
        }
        parametres.modifier(jeu, id, valeur, Textes.nettoyer(contenu));
        journal.tracer(ActionJournal.MODIFICATION, jeu.objet() + " : " + parametre.libelle());
        return parametres.trouver(jeu, id).orElseThrow(ErreursParametrage::introuvable);
    }

    private static JeuParametres jeu(String code) {
        return JeuParametres.trouver(code).orElseThrow(ErreursParametrage::introuvable);
    }
}
