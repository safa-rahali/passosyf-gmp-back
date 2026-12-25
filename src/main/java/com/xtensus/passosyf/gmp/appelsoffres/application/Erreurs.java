package com.xtensus.passosyf.gmp.appelsoffres.application;

import com.xtensus.passosyf.gmp.shared.error.BusinessException;
import org.springframework.http.HttpStatus;

/** Erreurs des appels d'offres ({@code GMP-AO-*}). */
enum Erreurs {
    INTROUVABLE("404", HttpStatus.NOT_FOUND, "Élément introuvable."),
    CODE_UTILISE("001", HttpStatus.CONFLICT, "Ce code est déjà utilisé."),
    DATES("002", HttpStatus.BAD_REQUEST, "La date limite de remise ne doit pas dépasser la séance d'ouverture des plis."),
    REFERENCE("003", HttpStatus.BAD_REQUEST, "Une valeur choisie dans une liste est inconnue."),
    DOSSIER("004", HttpStatus.CONFLICT, "Ce dossier PPM n'est pas disponible : non validé, hors de votre périmètre ou déjà lié."),
    FIGE("005", HttpStatus.CONFLICT, "Modification impossible : l'appel d'offres est annulé ou en dépouillement."),
    PUBLIE("006", HttpStatus.CONFLICT, "Action impossible : l'appel d'offres est déjà publié."),
    LIE("007", HttpStatus.CONFLICT, "Suppression impossible : des éléments sont liés, ou l'appel d'offres n'est plus à son premier état. Utilisez l'annulation."),
    NOMBRE_ATTEINT("008", HttpStatus.CONFLICT, "Le nombre prévu est déjà atteint."),
    NOMBRE_INFERIEUR("009", HttpStatus.CONFLICT, "Le nombre prévu ne peut pas être inférieur au nombre déjà saisi."),
    CAHIER_MANQUANT("010", HttpStatus.CONFLICT, "Affectez d'abord un cahier des charges."),
    LOTS_INCOMPLETS("011", HttpStatus.CONFLICT, "Tous les lots prévus ne sont pas saisis."),
    PHASES_INCOMPLETES("012", HttpStatus.CONFLICT, "Toutes les phases prévues ne sont pas saisies."),
    DEJA_AFFECTE("013", HttpStatus.CONFLICT, "Un élément est déjà affecté à cet appel d'offres."),
    COMMISSION_INCOMPLETE("014", HttpStatus.CONFLICT, "La composition de cette commission est incomplète."),
    FOURNISSEUR_EXCLU("015", HttpStatus.CONFLICT, "Un fournisseur choisi est en liste rouge."),
    CAHIER_UTILISE("016", HttpStatus.CONFLICT, "Action impossible : ce cahier des charges est affecté à un appel d'offres."),
    CRITERES("017", HttpStatus.BAD_REQUEST, "Un critère administratif va dans le CCAG, le CCAP ou le CPS ; un autre critère dans le CCTP ou le CPS, une seule fois."),
    PERIMETRE_EXISTANT("018", HttpStatus.CONFLICT, "Ce périmètre existe déjà.");

    private final String numero;
    private final HttpStatus statut;
    private final String message;

    Erreurs(String numero, HttpStatus statut, String message) {
        this.numero = numero;
        this.statut = statut;
        this.message = message;
    }

    BusinessException erreur() {
        return new BusinessException("GMP-AO-" + numero, message, statut);
    }

    void si(boolean condition) {
        if (condition) {
            throw erreur();
        }
    }
}
