package com.xtensus.passosyf.gmp.parametrage.application;

import com.xtensus.passosyf.gmp.parametrage.CategorieEtat;
import com.xtensus.passosyf.gmp.parametrage.Referentiels;
import com.xtensus.passosyf.gmp.parametrage.domain.CatalogueReferentiels;
import com.xtensus.passosyf.gmp.parametrage.infrastructure.ReferentielJdbc;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
class ReferentielsPartages implements Referentiels {

    private final ReferentielJdbc referentiels;

    @Override
    public boolean existe(String code, int id) {
        return referentiels.trouver(CatalogueReferentiels.trouver(code).orElseThrow(), id).isPresent();
    }

    @Override
    public int etat(CategorieEtat categorie, int ordre) {
        return referentiels.etat(categorie.id(), ordre).orElseThrow(() -> new IllegalStateException(
                "État absent de la base : catégorie " + categorie + ", ordre " + ordre));
    }
}
