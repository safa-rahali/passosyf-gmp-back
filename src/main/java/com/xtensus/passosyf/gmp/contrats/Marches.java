package com.xtensus.passosyf.gmp.contrats;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/** Contrats vus des modules qui suivent leur exécution, dans le périmètre de l'utilisateur connecté. */
public interface Marches {

    /** Ordres de l'état d'un contrat, dans l'ancienne catégorie des marchés. */
    int EN_COURS = 2;
    int FINALISE = 3;
    int VALIDE = 4;
    int RECEPTION_PROVISOIRE = 5;
    int RECEPTION_DEFINITIVE = 6;
    int CLOTURE = 7;

    /**
     * @param etatOrdre rang de l'état : 1 signé, 2 en cours, 3 finalisé, 4 validé, puis réceptions et clôture
     * @param montantHt montant initial, sans les avenants
     */
    record Marche(int id, String code, String libelle, String objet, int appelOffresId, String appelOffresCode, Integer titulaireId, String titulaire,
                  int etatOrdre, String etat, boolean resilie, LocalDate dateSignature, BigDecimal montantHt, BigDecimal montantTtc) {
    }

    record MontantPhase(int phaseId, BigDecimal montantHt, BigDecimal montantTtc) {
    }

    List<Marche> lister();

    /** Erreur 404 hors du périmètre. */
    Marche lire(int id);

    /** Fait attendre les autres écritures sur ce contrat ; erreur 409 s'il est résilié. */
    Marche verrouiller(int id);

    /** Montants exacts des phases, sans les avenants ; vide pour un contrat hérité. */
    List<MontantPhase> montantsPhases(int id);

    /** Fait avancer l'état du contrat, sans jamais revenir en arrière. */
    void avancer(int id, int etatOrdre);
}
