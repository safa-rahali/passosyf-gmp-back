package com.xtensus.passosyf.gmp.appelsoffres;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * Ce que le dépouillement lit et modifie sur un appel d'offres. Les écritures demandent une
 * transaction ouverte par l'appelant.
 */
public interface SuiviDepouillement {

    /**
     * @param publie     publié, dépouillement non commencé
     * @param complet    cahier, commission, lots, phases et fournisseurs présents
     */
    record Dossier(int id, String code, String intitule, String objet, LocalDate dateOuverturePlis, String etat,
                   EtapeDepouillement etape, boolean publie, boolean complet, Integer commissionId, List<Critere> criteres,
                   List<LotDepouille> lots) {
    }

    /** @param bareme note maximale, 0 si elle n'est pas renseignée */
    record Critere(int id, String libelle, boolean administratif, int bareme) {
    }

    /** @param seuil note technique, en pour cent, qu'une offre doit dépasser */
    record LotDepouille(int id, String code, String libelle, BigDecimal seuil, boolean techniqueClos, boolean financierClos,
                        List<PhaseLot> phases) {
    }

    record PhaseLot(int id, String code, String libelle, int tvaId) {
    }

    /** @param etape {@code AVANT} : publié et prêt à être ouvert, ou pas encore complet */
    record Avancement(int id, String code, String intitule, LocalDate dateOuverturePlis, String etat, EtapeDepouillement etape) {
    }

    /** Appels d'offres publiés ou en dépouillement, dans le périmètre de l'utilisateur connecté. */
    List<Avancement> suivis();

    /** Erreur 404 hors du périmètre de l'utilisateur connecté. */
    Dossier dossier(int appelOffresId);

    /** Fait attendre les autres écritures sur cet appel d'offres jusqu'à la fin de la transaction. */
    void verrouiller(int appelOffresId);

    void ouvrir(int appelOffresId);

    void commencer(int appelOffresId, EtapeDepouillement etape);

    void terminer(int appelOffresId, EtapeDepouillement etape);

    /** @param infructueux aucun lot attribué : l'appel d'offres ne passe pas à l'état « dépouillé » */
    void conclure(int appelOffresId, boolean infructueux);

    void cloreLot(int lotId, EtapeDepouillement etape);
}
