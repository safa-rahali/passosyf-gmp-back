package com.xtensus.passosyf.gmp.depouillement.application;

import com.xtensus.passosyf.gmp.shared.error.BusinessException;
import org.springframework.http.HttpStatus;

/** Erreurs du dépouillement ({@code GMP-DEP-*}). */
enum Erreurs {
    INTROUVABLE("404", HttpStatus.NOT_FOUND, "Élément introuvable."),
    COMMISSION("001", HttpStatus.FORBIDDEN, "Seuls les membres de la commission de cet appel d'offres peuvent le dépouiller."),
    NON_PUBLIE("002", HttpStatus.CONFLICT, "Le dépouillement commence une seule fois, sur un appel d'offres publié."),
    INCOMPLET("003", HttpStatus.CONFLICT, "Cahier des charges, commission, lots, phases et fournisseurs invités sont nécessaires."),
    ETAPE("004", HttpStatus.CONFLICT, "Cette saisie n'est pas possible à l'étape actuelle du dépouillement."),
    EXCLU("005", HttpStatus.CONFLICT, "Ce fournisseur est en liste rouge."),
    CRITERE("006", HttpStatus.BAD_REQUEST, "Un critère ne fait pas partie du cahier des charges."),
    NOTES("007", HttpStatus.BAD_REQUEST, "Chaque critère reçoit une note, de zéro à son barème."),
    BAREME("008", HttpStatus.CONFLICT, "Les critères techniques du cahier des charges n'ont pas de barème."),
    NON_EVALUABLE("009", HttpStatus.CONFLICT, "Cette offre n'est pas à évaluer : éliminée, ou une offre moins chère passe avant elle."),
    PHASES("010", HttpStatus.BAD_REQUEST, "L'offre donne un montant positif et un taux de TVA connu pour chaque phase du lot."),
    LOT_CLOS("011", HttpStatus.CONFLICT, "Cette évaluation est déjà validée pour ce lot."),
    RESTE("012", HttpStatus.CONFLICT, "Une offre reste à noter avant de valider ce lot."),
    EGALITE("013", HttpStatus.CONFLICT, "Plusieurs offres sont au montant le plus bas : choisissez l'une d'elles et indiquez le motif."),
    SANS_RELANCE("014", HttpStatus.CONFLICT, "La relance suit l'examen d'un dossier où il manque au moins une pièce."),
    NON_TERMINE("015", HttpStatus.CONFLICT, "Le rapport est disponible quand le dépouillement est terminé.");

    private final String numero;
    private final HttpStatus statut;
    private final String message;

    Erreurs(String numero, HttpStatus statut, String message) {
        this.numero = numero;
        this.statut = statut;
        this.message = message;
    }

    BusinessException erreur() {
        return new BusinessException("GMP-DEP-" + numero, message, statut);
    }

    void si(boolean condition) {
        if (condition) {
            throw erreur();
        }
    }
}
