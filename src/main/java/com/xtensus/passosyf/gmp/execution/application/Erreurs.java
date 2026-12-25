package com.xtensus.passosyf.gmp.execution.application;

import com.xtensus.passosyf.gmp.shared.error.BusinessException;
import org.springframework.http.HttpStatus;

/** Erreurs de l'exécution ({@code GMP-EXEC-*}). */
enum Erreurs {
    INTROUVABLE("404", HttpStatus.NOT_FOUND, "Élément introuvable dans ce contrat."),
    CAUTION("001", HttpStatus.CONFLICT, "La caution définitive du contrat n'est pas constituée en totalité."),
    DEJA_COMMENCEE("002", HttpStatus.CONFLICT, "Cette phase a déjà un ordre de service de début."),
    PAS_COMMENCEE("003", HttpStatus.CONFLICT, "Cette phase n'a pas d'ordre de service de début."),
    PHASE_CLOSE("004", HttpStatus.CONFLICT, "Cette phase est déjà finalisée ou validée."),
    NON_FINALISEE("005", HttpStatus.CONFLICT, "Seule une phase finalisée peut être validée."),
    DATE_ORDRE("006", HttpStatus.BAD_REQUEST, "L'ordre de service prend effet après la signature du contrat et avant la première fiche de suivi."),
    DATE_EDITION("007", HttpStatus.BAD_REQUEST, "La date d'édition ne peut pas être dans le futur, ni avant la signature du contrat."),
    DATE_FICHE("008", HttpStatus.BAD_REQUEST, "La date de la fiche va du démarrage de la phase à aujourd'hui."),
    DATE_FINALISATION("009", HttpStatus.BAD_REQUEST,
            "La date de finalisation va de la dernière fiche de suivi, ou du démarrage de la phase, à aujourd'hui."),
    DATE_VALIDATION("010", HttpStatus.BAD_REQUEST, "La date de validation va de la finalisation à aujourd'hui."),
    DUREE("011", HttpStatus.CONFLICT, "Indiquez d'abord la durée prévue de la phase."),
    INTERRUPTION("012", HttpStatus.BAD_REQUEST, "Les jours d'interruption doivent laisser au moins un jour d'exécution."),
    FICHES("013", HttpStatus.CONFLICT, "Suppression impossible : la phase a des fiches de suivi."),
    DOCUMENTS("014", HttpStatus.CONFLICT, "Suppression impossible : retirez d'abord les documents joints."),
    TYPE_FICHE("015", HttpStatus.BAD_REQUEST, "Le type de fiche est inconnu."),
    PLAFOND("016", HttpStatus.CONFLICT, "Le total des avenants dépasse le plafond du contrat."),
    AVENANT_COMMENCE("017", HttpStatus.CONFLICT, "Cet avenant ne peut plus changer : son exécution a commencé."),
    CONTRAT_RECEPTIONNE("018", HttpStatus.CONFLICT, "Ce contrat est déjà réceptionné."),
    CODE_UTILISE("019", HttpStatus.CONFLICT, "Ce code est déjà utilisé par un lot ou un avenant."),
    REFERENCE("020", HttpStatus.BAD_REQUEST, "Le secteur d'activité ou le taux de TVA est inconnu."),
    PARAMETRE("021", HttpStatus.CONFLICT, "Un taux manque dans les paramètres de l'appel d'offres (caution définitive ou avenant)."),
    ORDRE_FIN("022", HttpStatus.CONFLICT, "L'ordre de service de fin est créé par la validation de la phase : il ne se modifie pas.");

    private final String numero;
    private final HttpStatus statut;
    private final String message;

    Erreurs(String numero, HttpStatus statut, String message) {
        this.numero = numero;
        this.statut = statut;
        this.message = message;
    }

    BusinessException erreur() {
        return new BusinessException("GMP-EXEC-" + numero, message, statut);
    }

    void si(boolean condition) {
        if (condition) {
            throw erreur();
        }
    }
}
