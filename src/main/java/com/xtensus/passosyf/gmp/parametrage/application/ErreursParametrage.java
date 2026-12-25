package com.xtensus.passosyf.gmp.parametrage.application;

import com.xtensus.passosyf.gmp.shared.error.BusinessException;
import org.springframework.http.HttpStatus;

/** Erreurs du paramétrage ({@code GMP-PARAM-*}). */
final class ErreursParametrage {

    private ErreursParametrage() {
    }

    static BusinessException introuvable() {
        return new BusinessException("GMP-PARAM-404", "Élément introuvable.", HttpStatus.NOT_FOUND);
    }

    static BusinessException saisieInvalide(String message) {
        return new BusinessException("GMP-PARAM-001", message, HttpStatus.BAD_REQUEST);
    }

    static BusinessException utilise() {
        return new BusinessException("GMP-PARAM-002", "Suppression impossible : cet élément est utilisé.",
                HttpStatus.CONFLICT);
    }

    static BusinessException protege() {
        return new BusinessException("GMP-PARAM-003",
                "Suppression impossible : les règles de l'application s'appuient sur cet élément.", HttpStatus.CONFLICT);
    }

    static BusinessException lectureSeule() {
        return new BusinessException("GMP-PARAM-004", "Ce référentiel technique est en lecture seule.",
                HttpStatus.CONFLICT);
    }

    static BusinessException regleNonRenseignee(String code) {
        return new BusinessException("GMP-PARAM-006",
                "La règle de gestion « " + code + " » n'est pas renseignée dans le paramétrage.", HttpStatus.CONFLICT);
    }

    static BusinessException dejaAffecte() {
        return new BusinessException("GMP-PARAM-005", "Ce critère est déjà affecté à la catégorie.", HttpStatus.CONFLICT);
    }
}
