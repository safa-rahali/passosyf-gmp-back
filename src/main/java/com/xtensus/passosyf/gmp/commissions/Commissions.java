package com.xtensus.passosyf.gmp.commissions;

/** Commissions vues des autres modules. */
public interface Commissions {

    /** Vrai si la commission a un président et le nombre de membres prévu. */
    boolean complete(int commissionId);

    /** Vrai si l'utilisateur connecté préside la commission ou en est membre. */
    boolean utilisateurMembre(int commissionId);
}
