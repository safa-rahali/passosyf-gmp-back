package com.xtensus.passosyf.gmp.parametrage.infrastructure;

import com.xtensus.passosyf.gmp.parametrage.domain.CritereCategorie;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/** Table héritée {@code criterecategoriecritere}. */
@Repository
@RequiredArgsConstructor
public class CriteresCategorieJdbc {

    private final JdbcClient jdbc;

    public List<CritereCategorie> lister(int categorieId) {
        return jdbc.sql("""
                        SELECT cc.critereId AS id, cc.critereId, c.critereLibelle AS libelle, t.typeCritereNom AS typeLibelle,
                               n.natureCritereLibelle AS natureLibelle, cc.Operateur_id AS operateurId,
                               COALESCE(cc.Critere_typeElimination, 0) <> 0 AS eliminatoire,
                               cc.Critere_noteBareme AS noteBareme, cc.Critere_valeurLimite AS valeurLimite
                        FROM criterecategoriecritere cc
                        JOIN critere c ON c.critereId = cc.critereId
                        LEFT JOIN typecritere t ON t.typeCritereId = c.typeCritereId
                        LEFT JOIN naturecritere n ON n.natureCritereId = c.natureCritereId
                        WHERE cc.categorieProjetId = :categorie
                        ORDER BY c.typeCritereId, c.critereId""")
                .param("categorie", categorieId).query(CritereCategorie.class).list();
    }

    /** Copie les valeurs du critère. L'ancienne application oubliait l'opérateur. */
    public void affecter(int categorieId, int critereId) {
        jdbc.sql("""
                        INSERT INTO criterecategoriecritere (categorieProjetId, critereId, Operateur_id,
                               Critere_typeElimination, Critere_noteBareme, Critere_valeurLimite)
                        SELECT :categorie, critereId, operateurId, COALESCE(critereTypeElimination, 0),
                               critereNoteBareme, critereValeurLimite
                        FROM critere WHERE critereId = :critere""")
                .param("categorie", categorieId).param("critere", critereId).update();
    }

    public int modifier(int categorieId, int critereId, Integer operateurId, boolean eliminatoire, Integer noteBareme,
                        Integer valeurLimite) {
        return jdbc.sql("""
                        UPDATE criterecategoriecritere SET Operateur_id = :operateur, Critere_typeElimination = :eliminatoire,
                               Critere_noteBareme = :note, Critere_valeurLimite = :limite
                        WHERE categorieProjetId = :categorie AND critereId = :critere""")
                .param("operateur", operateurId).param("eliminatoire", eliminatoire ? 1 : 0).param("note", noteBareme)
                .param("limite", valeurLimite).param("categorie", categorieId).param("critere", critereId).update();
    }

    public int retirer(int categorieId, int critereId) {
        return jdbc.sql("DELETE FROM criterecategoriecritere WHERE categorieProjetId = :categorie AND critereId = :critere")
                .param("categorie", categorieId).param("critere", critereId).update();
    }
}
