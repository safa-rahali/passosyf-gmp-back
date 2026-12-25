package com.xtensus.passosyf.gmp.fournisseurs.application;

import com.xtensus.passosyf.gmp.shared.error.BusinessException;
import org.springframework.http.HttpStatus;

/** Erreurs des fournisseurs ({@code GMP-FOURN-*}). */
final class ErreursFournisseurs {

    private ErreursFournisseurs() {
    }

    static BusinessException introuvable() {
        return new BusinessException("GMP-FOURN-404", "Fournisseur ou inscription introuvable.", HttpStatus.NOT_FOUND);
    }

    static BusinessException referenceInconnue(String champ) {
        return new BusinessException("GMP-FOURN-001", champ + " : valeur inconnue.", HttpStatus.BAD_REQUEST);
    }

    static BusinessException adresseIncoherente() {
        return new BusinessException("GMP-FOURN-002",
                "La ville doit appartenir au gouvernorat choisi, et le gouvernorat au pays.", HttpStatus.BAD_REQUEST);
    }

    static BusinessException utilise() {
        return new BusinessException("GMP-FOURN-003",
                "Suppression impossible : ce fournisseur a des soumissions ou d'autres éléments liés.", HttpStatus.CONFLICT);
    }

    static BusinessException periodeInvalide() {
        return new BusinessException("GMP-FOURN-004", "La date de fin doit suivre la date de début.", HttpStatus.BAD_REQUEST);
    }

    static BusinessException decisionJointe() {
        return new BusinessException("GMP-FOURN-005",
                "Suppression impossible : un document est joint à cette inscription.", HttpStatus.CONFLICT);
    }
}
