package com.xtensus.passosyf.gmp.commissions;

import java.util.List;
import java.util.Optional;

/** Commissions vues des autres modules. */
public interface Commissions {

    int nombre();

    Optional<String> intitule(int commissionId);

    /** Commissions où siège l'utilisateur connecté. */
    List<Integer> commissionsDeLUtilisateur();

    /** Vrai si la commission a un président et le nombre de membres prévu. */
    boolean complete(int commissionId);
}
