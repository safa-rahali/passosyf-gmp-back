package com.xtensus.passosyf.gmp.commissions.application;

import com.xtensus.passosyf.gmp.shared.error.BusinessException;
import org.springframework.http.HttpStatus;

/** Erreurs des commissions ({@code GMP-COMMISSION-*}). */
final class ErreursCommissions {

    private ErreursCommissions() {
    }

    static BusinessException introuvable() {
        return new BusinessException("GMP-COMMISSION-404", "Commission ou personne introuvable.", HttpStatus.NOT_FOUND);
    }

    static BusinessException effectif(int attendu) {
        return new BusinessException("GMP-COMMISSION-001",
                "Choisissez un président et " + (attendu - 1) + " autre(s) membre(s), tous différents.");
    }

    static BusinessException affectee() {
        return new BusinessException("GMP-COMMISSION-002",
                "Action impossible : cette commission est affectée à un appel d'offres.", HttpStatus.CONFLICT);
    }

    static BusinessException matriculeExistant() {
        return new BusinessException("GMP-COMMISSION-003", "Ce matricule existe déjà.", HttpStatus.CONFLICT);
    }

    static BusinessException identifiantExistant() {
        return new BusinessException("GMP-COMMISSION-004", "Cet identifiant de connexion est déjà rattaché à une personne.",
                HttpStatus.CONFLICT);
    }

    static BusinessException siege() {
        return new BusinessException("GMP-COMMISSION-005", "Suppression impossible : cette personne siège dans une commission.",
                HttpStatus.CONFLICT);
    }
}
