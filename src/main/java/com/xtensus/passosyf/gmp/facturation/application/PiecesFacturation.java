package com.xtensus.passosyf.gmp.facturation.application;

import com.xtensus.passosyf.gmp.contrats.Marches;
import com.xtensus.passosyf.gmp.documents.Rattachement;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Élément auquel des documents sont joints, contrôlé avant tout accès aux fichiers. */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class PiecesFacturation {

    private final Marches marches;
    private final GarantiesService garanties;
    private final FacturesService factures;

    public Rattachement rattachement(int marcheId, Rattachement.Type type, int id) {
        marches.lire(marcheId);
        switch (type) {
            case CAUTION -> garanties.caution(marcheId, id);
            case AVANCE -> garanties.avance(marcheId, id);
            case FACTURE -> factures.facture(marcheId, id);
            default -> throw Erreurs.INTROUVABLE.erreur();
        }
        return new Rattachement(type, id);
    }
}
