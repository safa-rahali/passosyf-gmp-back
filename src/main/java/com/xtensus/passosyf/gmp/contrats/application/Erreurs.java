package com.xtensus.passosyf.gmp.contrats.application;

import com.xtensus.passosyf.gmp.shared.error.BusinessException;
import org.springframework.http.HttpStatus;

/** Erreurs des contrats ({@code GMP-CONTRAT-*}). */
enum Erreurs {
    INTROUVABLE("404", HttpStatus.NOT_FOUND, "Contrat introuvable."),
    CODE_UTILISE("001", HttpStatus.CONFLICT, "Ce code de contrat est déjà utilisé."),
    LOTS("002", HttpStatus.CONFLICT, "Un lot choisi n'est pas attribué, ou il a déjà un contrat."),
    FOURNISSEURS("003", HttpStatus.CONFLICT, "Un contrat regroupe les lots d'un seul fournisseur."),
    EXCLU("004", HttpStatus.CONFLICT, "Ce fournisseur est en liste rouge."),
    SANS_MONTANT("005", HttpStatus.CONFLICT, "L'offre retenue d'un lot n'a pas de montant."),
    DATE("006", HttpStatus.BAD_REQUEST, "La date de signature ne peut pas être dans le futur."),
    ETAT("007", HttpStatus.CONFLICT, "Action possible seulement sur un contrat signé dont l'exécution n'a pas commencé."),
    LIE("008", HttpStatus.CONFLICT, "Suppression impossible : des cautions, avances, ordres de service, avenants ou documents sont liés à ce contrat. Résiliez-le."),
    MOTIF("009", HttpStatus.BAD_REQUEST, "Le motif de résiliation est inconnu."),
    DATE_RESILIATION("010", HttpStatus.BAD_REQUEST, "La date de résiliation va de la date de signature à aujourd'hui."),
    LOTS_GARANTIE("011", HttpStatus.BAD_REQUEST, "Indiquez une période de garantie pour chaque lot du contrat."),
    RESILIE("012", HttpStatus.CONFLICT, "Ce contrat est résilié.");

    private final String numero;
    private final HttpStatus statut;
    private final String message;

    Erreurs(String numero, HttpStatus statut, String message) {
        this.numero = numero;
        this.statut = statut;
        this.message = message;
    }

    BusinessException erreur() {
        return new BusinessException("GMP-CONTRAT-" + numero, message, statut);
    }

    void si(boolean condition) {
        if (condition) {
            throw erreur();
        }
    }
}
