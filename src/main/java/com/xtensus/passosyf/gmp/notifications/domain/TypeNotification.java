package com.xtensus.passosyf.gmp.notifications.domain;

import java.util.List;
import java.util.stream.Stream;
import lombok.Getter;

/** Notifications de l'ancienne application, repérées par {@code notification.notificationNomVariable}. */
@Getter
public enum TypeNotification {

    AVIS("ajout_appel_offre", "Avis d'appel d'offres", "Aux fournisseurs du type de marché, à l'enregistrement de l'avis.",
            "#p", "organisme", "#I", "organisme", "#d", "code de l'appel d'offres", "#n", "objet de l'appel d'offres",
            "#c", "date limite de remise des offres", "#r", "adresse du portail", "#v", "lien de l'appel d'offres"),
    ANNULATION("annulation_appel_offre", "Annulation d'un appel d'offres", "Aux fournisseurs invités, à l'annulation.",
            "#p", "organisme", "#I", "organisme", "#d", "code de l'appel d'offres", "#n", "objet de l'appel d'offres"),
    CLARIFICATION("ajout_clarification", "Réponse à une clarification", "À tous les fournisseurs invités, à chaque réponse.",
            "#p", "organisme", "#I", "organisme", "#d", "code de l'appel d'offres"),
    ATTRIBUTION("attribution_appel_offre", "Attribution d'un contrat", "Au titulaire, quand l'attribution est annoncée.",
            "#p", "intitulé de l'appel d'offres", "#I", "organisme", "#n", "code du contrat", "#d", "code de l'appel d'offres"),
    NON_ATTRIBUTION("non_attribution_appel_offre", "Offre non retenue", "Aux fournisseurs invités sans lot attribué, une fois par appel d'offres.",
            "#p", "intitulé de l'appel d'offres", "#I", "organisme", "#n", "code du contrat", "#d", "code de l'appel d'offres"),
    COMPTE_ACTIVE("activation_Compte", "Activation d'un compte", "Au fournisseur, à l'activation de son compte.",
            "#p", "organisme", "#I", "organisme", "#d", "date et heure"),
    COMPTE_DESACTIVE("desactivation_Compte", "Désactivation d'un compte", "Au fournisseur, à la désactivation de son compte.",
            "#p", "organisme", "#I", "organisme", "#d", "date et heure"),
    RELANCE("relance_document_manquant", "Relance pour pièces manquantes", "Au fournisseur, avec chaque lettre de relance.",
            "#p", "organisme", "#I", "organisme", "#d", "code de l'appel d'offres", "#n", "objet de l'appel d'offres",
            "#c", "pièces manquantes", "#h", "délai en heures");

    /** Repère remplacé dans l'objet et le message. */
    public record Repere(String code, String libelle) {
    }

    private final String code;
    private final String libelle;
    private final String description;
    private final List<Repere> reperes;

    /** @param reperes code et libellé de chaque repère, à la suite */
    TypeNotification(String code, String libelle, String description, String... reperes) {
        this.code = code;
        this.libelle = libelle;
        this.description = description;
        this.reperes = Stream.iterate(0, i -> i < reperes.length, i -> i + 2).map(i -> new Repere(reperes[i], reperes[i + 1])).toList();
    }

    public static List<String> codes() {
        return Stream.of(values()).map(TypeNotification::getCode).toList();
    }

    /** MySQL compare les textes sans tenir compte de la casse. */
    public static TypeNotification de(String code) {
        return Stream.of(values()).filter(t -> t.code.equalsIgnoreCase(code)).findFirst().orElseThrow();
    }
}
