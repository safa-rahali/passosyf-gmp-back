package com.xtensus.passosyf.gmp.execution.application;

import com.xtensus.passosyf.gmp.contrats.Marches;
import com.xtensus.passosyf.gmp.documents.Rattachement;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Élément d'un contrat auquel des documents sont joints, contrôlé avant tout accès aux fichiers. */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class PiecesService {

    private final Marches marches;
    private final PhasesService phases;
    private final AvenantsService avenants;

    public Rattachement rattachement(int marcheId, Rattachement.Type type, int id) {
        marches.lire(marcheId);
        switch (type) {
            case ORDRE_SERVICE -> phases.ordre(marcheId, id);
            case FICHE_SUIVI -> phases.fiche(marcheId, id);
            case PHASE -> phases.phase(marcheId, id);
            case AVENANT -> avenants.avenant(marcheId, id);
            default -> throw Erreurs.INTROUVABLE.erreur();
        }
        return new Rattachement(type, id);
    }
}
