package com.xtensus.passosyf.gmp.cloture.application;

import com.xtensus.passosyf.gmp.shared.error.BusinessException;
import org.springframework.http.HttpStatus;

/** Erreurs des réceptions et de la clôture ({@code GMP-CLOT-*}). */
enum Erreurs {
    INTROUVABLE("404", HttpStatus.NOT_FOUND, "Élément introuvable dans ce contrat."),
    LOT_NON_VALIDE("001", HttpStatus.CONFLICT, "La réception provisoire exige que toutes les phases du lot soient validées."),
    LOT_PROVISOIRE("002", HttpStatus.CONFLICT, "La réception définitive exige la réception provisoire."),
    DEJA_FAIT("003", HttpStatus.CONFLICT, "Cette étape est déjà faite."),
    GARANTIE("004", HttpStatus.CONFLICT, "La période de garantie n'est pas terminée. Seul un administrateur peut y déroger, en indiquant le motif."),
    LOTS_PROVISOIRES("005", HttpStatus.CONFLICT, "Tous les lots doivent d'abord être réceptionnés provisoirement."),
    LOTS_DEFINITIFS("006", HttpStatus.CONFLICT, "Tous les lots doivent d'abord être réceptionnés définitivement."),
    CLOTURE("007", HttpStatus.CONFLICT, "La clôture exige la réception définitive du contrat."),
    DATE("008", HttpStatus.BAD_REQUEST, "La date doit suivre l'étape précédente et ne peut pas être dans le futur."),
    GARANTIE_FERMEE("009", HttpStatus.CONFLICT, "Les interventions se saisissent entre la réception provisoire et la réception définitive du lot."),
    REFERENCE("010", HttpStatus.BAD_REQUEST, "Le type, la priorité ou le statut de l'intervention est inconnu."),
    FICHES("011", HttpStatus.CONFLICT, "Suppression impossible : retirez d'abord les fiches de l'intervention."),
    DOCUMENTS("012", HttpStatus.CONFLICT, "Suppression impossible : retirez d'abord les documents joints.");

    private final String numero;
    private final HttpStatus statut;
    private final String message;

    Erreurs(String numero, HttpStatus statut, String message) {
        this.numero = numero;
        this.statut = statut;
        this.message = message;
    }

    BusinessException erreur() {
        return new BusinessException("GMP-CLOT-" + numero, message, statut);
    }

    void si(boolean condition) {
        if (condition) {
            throw erreur();
        }
    }
}
