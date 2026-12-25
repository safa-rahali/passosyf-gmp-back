package com.xtensus.passosyf.gmp.appelsoffres;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

/** Appels d'offres vus des autres modules. */
public interface AppelsOffres {

    /** @param typeMarcheId type de marché du dossier PPM, s'il est connu */
    record Resume(int id, String code, String intitule, String objet, LocalDate dateLimiteRemise, Integer typeMarcheId) {
    }

    /** @param annule plus aucune échéance à suivre */
    record Avancement(int id, String code, String intitule, int etatId, String etat, boolean annule, boolean cahierAffecte,
                      boolean commissionAffectee, LocalDate dateLimiteRemise, LocalDate dateOuverturePlis) {
    }

    /** Appels d'offres du périmètre de l'utilisateur connecté. */
    List<Integer> accessibles();

    /** Erreur 404 hors du périmètre de l'utilisateur connecté. */
    void exigerAccessible(int appelOffresId);

    Optional<Resume> trouver(int appelOffresId);

    List<Integer> fournisseursInvites(int appelOffresId);

    /** État de chaque appel d'offres du périmètre de l'utilisateur connecté. */
    List<Avancement> avancements();

    int nombreCahiers();
}
