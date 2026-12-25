package com.xtensus.passosyf.gmp.parametrage.infrastructure;

import com.xtensus.passosyf.gmp.parametrage.domain.JeuParametres;
import com.xtensus.passosyf.gmp.parametrage.domain.ParametreGeneral;
import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/** Tables héritées {@code variables} et {@code variablestemplate}, et table {@code gmp_parametre}. */
@Repository
@RequiredArgsConstructor
public class ParametresJdbc {

    private final JdbcClient jdbc;

    public List<ParametreGeneral> lister(JeuParametres jeu) {
        String ordre = jeu.colonne("ordre");
        return jdbc.sql(selection(jeu) + " ORDER BY " + ordre + " IS NULL, " + ordre + ", " + jeu.colonne("id"))
                .query(ParametreGeneral.class).list();
    }

    public Optional<ParametreGeneral> trouver(JeuParametres jeu, int id) {
        return jdbc.sql(selection(jeu) + " WHERE " + jeu.colonne("id") + " = :id").param("id", id)
                .query(ParametreGeneral.class).optional();
    }

    public Optional<ParametreGeneral> trouver(JeuParametres jeu, String libelle) {
        return jdbc.sql(selection(jeu) + " WHERE " + jeu.colonneLibelle() + " = :libelle LIMIT 1").param("libelle", libelle)
                .query(ParametreGeneral.class).optional();
    }

    public void modifier(JeuParametres jeu, int id, BigDecimal valeur, String contenu) {
        jdbc.sql("UPDATE " + jeu.table() + " SET " + jeu.colonne("valeur") + " = :valeur, " + jeu.colonne("contenu")
                        + " = :contenu WHERE " + jeu.colonne("id") + " = :id")
                .param("valeur", valeur).param("contenu", contenu).param("id", id).update();
    }

    private static String selection(JeuParametres jeu) {
        return "SELECT " + jeu.colonne("id") + " AS id, " + jeu.colonneLibelle() + " AS libelle, CAST(" + jeu.colonne("valeur")
                + " AS CHAR) AS valeur, " + jeu.colonne("symbole") + " AS symbole, " + jeu.colonne("contenu") + " AS contenu, "
                + jeu.colonne("ordre") + " AS ordre FROM " + jeu.table();
    }
}
