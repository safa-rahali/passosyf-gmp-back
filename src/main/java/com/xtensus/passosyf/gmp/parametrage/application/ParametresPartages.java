package com.xtensus.passosyf.gmp.parametrage.application;

import com.xtensus.passosyf.gmp.parametrage.Parametres;
import com.xtensus.passosyf.gmp.parametrage.domain.JeuParametres;
import com.xtensus.passosyf.gmp.parametrage.domain.ParametreGeneral;
import com.xtensus.passosyf.gmp.parametrage.infrastructure.ParametresJdbc;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
class ParametresPartages implements Parametres {

    private final ParametresJdbc parametres;

    @Override
    public BigDecimal regle(String code) {
        return regleFacultative(code).orElseThrow(() -> ErreursParametrage.regleNonRenseignee(code));
    }

    @Override
    public Optional<BigDecimal> regleFacultative(String code) {
        return trouver(code).map(ParametreGeneral::valeur);
    }

    @Override
    public LocalDate dateRegle(String code) {
        return trouver(code).map(ParametreGeneral::contenu).map(LocalDate::parse)
                .orElseThrow(() -> ErreursParametrage.regleNonRenseignee(code));
    }

    @Override
    public Optional<String> texte(String libelle) {
        return parametres.trouver(JeuParametres.GENERAUX, libelle).map(ParametreGeneral::contenu);
    }

    @Override
    public Optional<BigDecimal> valeur(String libelle) {
        return parametres.trouver(JeuParametres.GENERAUX, libelle).map(ParametreGeneral::valeur);
    }

    @Override
    public List<Modele> modeleAppelOffres() {
        return parametres.lister(JeuParametres.MODELE_AO).stream()
                .map(p -> new Modele(p.libelle(), p.valeur(), p.symbole(), p.contenu(), p.ordre())).toList();
    }

    private Optional<ParametreGeneral> trouver(String code) {
        return parametres.trouver(JeuParametres.REGLES, code);
    }
}
