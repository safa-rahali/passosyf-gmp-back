package com.xtensus.passosyf.gmp.facturation.application;

import com.xtensus.passosyf.gmp.shared.error.BusinessException;
import org.springframework.http.HttpStatus;

/** Erreurs de la facturation ({@code GMP-FACT-*}). */
enum Erreurs {
    INTROUVABLE("404", HttpStatus.NOT_FOUND, "Élément introuvable dans ce contrat."),
    PARAMETRE("001", HttpStatus.CONFLICT, "Un taux manque dans les paramètres de l'appel d'offres (avance ou caution)."),
    PLAFOND("002", HttpStatus.CONFLICT, "Le total dépasse le plafond fixé par les paramètres de l'appel d'offres."),
    CAUTION_MARCHE("003", HttpStatus.CONFLICT, "La caution du contrat ne change plus : l'exécution a commencé."),
    LOT_RECEPTIONNE("004", HttpStatus.CONFLICT, "Ce lot est déjà réceptionné."),
    AVENANT_COMMENCE("005", HttpStatus.CONFLICT, "La caution d'un avenant se saisit avant le début de son exécution."),
    LOT("006", HttpStatus.BAD_REQUEST, "Indiquez un lot du contrat pour une avance, et un avenant pour une caution d'avenant."),
    DATES("007", HttpStatus.BAD_REQUEST, "Les dates doivent se suivre et ne peuvent pas être dans le futur."),
    CONTRAT_COMMENCE("008", HttpStatus.CONFLICT, "Une avance s'ajoute seulement à un contrat signé dont l'exécution n'a pas commencé."),
    REFERENCE("009", HttpStatus.BAD_REQUEST, "Le mode de règlement ou l'état est inconnu."),
    PHASES("010", HttpStatus.BAD_REQUEST, "Choisissez au moins une phase, dans un seul lot."),
    PHASE_NON_VALIDEE("011", HttpStatus.CONFLICT, "Seule une phase validée peut être facturée."),
    DEJA_FACTUREE("012", HttpStatus.CONFLICT, "Une phase choisie est déjà facturée."),
    PHASE_NON_COMMENCEE("013", HttpStatus.CONFLICT, "Un acompte porte sur une phase commencée."),
    ACOMPTE("014", HttpStatus.CONFLICT, "L'acompte dépasse l'avancement de la phase, acomptes précédents compris."),
    FACTURE_ENGAGEE("015", HttpStatus.CONFLICT, "Seul un projet peut être supprimé."),
    ACOMPTE_DEDUIT("016", HttpStatus.CONFLICT, "Cet acompte est déjà déduit d'une facture."),
    DOCUMENTS("017", HttpStatus.CONFLICT, "Suppression impossible : retirez d'abord les documents joints.");

    private final String numero;
    private final HttpStatus statut;
    private final String message;

    Erreurs(String numero, HttpStatus statut, String message) {
        this.numero = numero;
        this.statut = statut;
        this.message = message;
    }

    BusinessException erreur() {
        return new BusinessException("GMP-FACT-" + numero, message, statut);
    }

    void si(boolean condition) {
        if (condition) {
            throw erreur();
        }
    }
}
