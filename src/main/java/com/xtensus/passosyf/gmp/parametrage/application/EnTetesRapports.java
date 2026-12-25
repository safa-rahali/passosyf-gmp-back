package com.xtensus.passosyf.gmp.parametrage.application;

import com.xtensus.passosyf.gmp.parametrage.Parametres;
import com.xtensus.passosyf.gmp.shared.edition.EnTetes;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/** En-têtes des rapports et des lettres : paramètres généraux de l'ancienne application. */
@Component
@RequiredArgsConstructor
class EnTetesRapports implements EnTetes {

    private final Parametres parametres;

    @Override
    public Textes textes() {
        return new Textes(valeur("Republique_Nom"),
                Stream.of("Ministere_Nom", "Nom_Societe", "Ville_Nom").map(this::valeur).filter(v -> !v.isEmpty()).collect(Collectors.joining("\n")),
                valeur("Footer_Nom_Projet"));
    }

    private String valeur(String parametre) {
        return parametres.texte(parametre).orElse("");
    }
}
