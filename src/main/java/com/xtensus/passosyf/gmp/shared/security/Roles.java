package com.xtensus.passosyf.gmp.shared.security;

/**
 * Rôles du realm Keycloak {@code gmp} (question Q4 de l'audit, proposition à confirmer). L'ancienne
 * application n'en contrôlait aucun (anomalie A1). Le périmètre par autorité contractante est appliqué
 * côté serveur, lot par lot.
 */
public final class Roles {

    /** Paramétrage et référentiels. */
    public static final String ADMIN = "GMP_ADMIN";
    /** Appels d'offres, cahiers des charges, fournisseurs, échanges. */
    public static final String GESTIONNAIRE_AO = "GMP_GESTIONNAIRE_AO";
    /** Dépouillement des soumissions. */
    public static final String COMMISSION = "GMP_COMMISSION";
    /** Contrats, résiliations et avenants. */
    public static final String GESTIONNAIRE_CONTRAT = "GMP_GESTIONNAIRE_CONTRAT";
    /** Ordres de service, fiches de suivi, réceptions. */
    public static final String SUIVI = "GMP_SUIVI";
    /** Avances, cautions, factures, décomptes. */
    public static final String FINANCIER = "GMP_FINANCIER";
    /** Consultation seule. */
    public static final String LECTEUR = "GMP_LECTEUR";

    private Roles() {
    }
}
