package com.xtensus.passosyf.gmp.parametrage.application;

import com.xtensus.passosyf.gmp.parametrage.CategorieEtat;
import com.xtensus.passosyf.gmp.parametrage.Referentiels;
import com.xtensus.passosyf.gmp.parametrage.domain.CatalogueReferentiels;
import com.xtensus.passosyf.gmp.parametrage.infrastructure.ReferentielJdbc;
import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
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
    public Optional<Object> valeur(String code, int id, String champ) {
        return referentiels.trouver(CatalogueReferentiels.trouver(code).orElseThrow(), id).map(ligne -> ligne.get(champ));
    }

    @Override
    public Optional<BigDecimal> tauxTva(int id) {
        return valeur("taux-tva", id, "valeur").map(v -> new BigDecimal(v.toString()));
    }

    @Override
    public int etat(CategorieEtat categorie, int ordre) {
        return referentiels.etat(categorie.id(), ordre).orElseThrow(() -> new IllegalStateException(
                "État absent de la base : catégorie " + categorie + ", ordre " + ordre));
    }

    @Override
    public List<Etat> etats(CategorieEtat categorie) {
        return referentiels.etats(categorie.id());
    }
}
