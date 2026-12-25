package com.xtensus.passosyf.gmp.parametrage.infrastructure;

import com.xtensus.passosyf.gmp.parametrage.domain.JeuParametres;
import com.xtensus.passosyf.gmp.parametrage.domain.ParametreGeneral;
import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/** Tables héritées {@code variables} et {@code variablestemplate}. */
@Repository
@RequiredArgsConstructor
public class ParametresJdbc {

    private static final String SELECTION = """
            SELECT variablesId AS id, variablesLibelle AS libelle, CAST(variablesValeur AS CHAR) AS valeur,
                   variablesSymbole AS symbole, variablesContenu AS contenu, variablesOrdre AS ordre
            FROM\s""";

    private final JdbcClient jdbc;

    public List<ParametreGeneral> lister(JeuParametres jeu) {
        return jdbc.sql(SELECTION + jeu.table() + " ORDER BY variablesOrdre IS NULL, variablesOrdre, variablesId")
                .query(ParametreGeneral.class).list();
    }

    public Optional<ParametreGeneral> trouver(JeuParametres jeu, int id) {
        return jdbc.sql(SELECTION + jeu.table() + " WHERE variablesId = :id").param("id", id)
                .query(ParametreGeneral.class).optional();
    }

    public void modifier(JeuParametres jeu, int id, BigDecimal valeur, String contenu) {
        jdbc.sql("UPDATE " + jeu.table() + " SET variablesValeur = :valeur, variablesContenu = :contenu WHERE variablesId = :id")
                .param("valeur", valeur).param("contenu", contenu).param("id", id).update();
    }
}
