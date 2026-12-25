package com.xtensus.passosyf.gmp.lettres.application;

import com.xtensus.passosyf.gmp.shared.error.BusinessException;
import org.springframework.http.HttpStatus;

/** Erreurs des lettres ({@code GMP-LET-*}). */
enum Erreurs {
    INTROUVABLE("404", HttpStatus.NOT_FOUND, "Lettre introuvable."),
    RESILIE("001", HttpStatus.CONFLICT, "Ce contrat est résilié."),
    SANS_TITULAIRE("002", HttpStatus.CONFLICT, "Ce contrat n'a pas de titulaire."),
    DELAI("003", HttpStatus.CONFLICT, "Renseignez d'abord le délai de réponse, en heures : paramètre général « nombre_Heures »."),
    REPERE("004", HttpStatus.BAD_REQUEST, "Le modèle contient un repère inconnu.");

    private final String numero;
    private final HttpStatus statut;
    private final String message;

    Erreurs(String numero, HttpStatus statut, String message) {
        this.numero = numero;
        this.statut = statut;
        this.message = message;
    }

    BusinessException erreur() {
        return new BusinessException("GMP-LET-" + numero, message, statut);
    }

    void si(boolean condition) {
        if (condition) {
            throw erreur();
        }
    }
}
