package com.xtensus.passosyf.gmp.parametrage.infrastructure;

import com.xtensus.passosyf.gmp.parametrage.Referentiels;
import com.xtensus.passosyf.gmp.parametrage.domain.Referentiel;
import com.xtensus.passosyf.gmp.parametrage.domain.Referentiel.Champ;
import com.xtensus.passosyf.gmp.parametrage.domain.Referentiel.TypeChamp;
import com.xtensus.passosyf.gmp.parametrage.domain.Referentiel.Usage;
import java.math.BigDecimal;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.stereotype.Repository;

/**
 * Accès aux référentiels simples. Les noms de tables et de colonnes viennent du catalogue (constantes),
 * les valeurs passent toujours en paramètres.
 */
@Repository
@RequiredArgsConstructor
public class ReferentielJdbc {

    private final JdbcClient jdbc;

    public List<Map<String, Object>> lister(Referentiel ref) {
        return jdbc.sql(selection(ref) + " ORDER BY " + ref.tri()).query((rs, n) -> ligne(ref, rs)).list();
    }

    public Optional<Map<String, Object>> trouver(Referentiel ref, int id) {
        return jdbc.sql(selection(ref) + " WHERE " + ref.colonneId() + " = :id").param("id", id)
                .query((rs, n) -> ligne(ref, rs)).optional();
    }

    /** @param valeurs valeurs par nom de champ, déjà contrôlées */
    public int creer(Referentiel ref, Map<String, Object> valeurs) {
        String colonnes = ref.champs().stream().map(Champ::colonne).collect(Collectors.joining(", "));
        String parametres = ref.champs().stream().map(c -> ":" + c.nom()).collect(Collectors.joining(", "));
        GeneratedKeyHolder cle = new GeneratedKeyHolder();
        jdbc.sql("INSERT INTO " + ref.table() + " (" + colonnes + ") VALUES (" + parametres + ")")
                .params(enBase(ref, valeurs)).update(cle);
        return cle.getKey().intValue();
    }

    public void modifier(Referentiel ref, int id, Map<String, Object> valeurs) {
        String affectations = ref.champs().stream().map(c -> c.colonne() + " = :" + c.nom()).collect(Collectors.joining(", "));
        jdbc.sql("UPDATE " + ref.table() + " SET " + affectations + " WHERE " + ref.colonneId() + " = :id")
                .params(enBase(ref, valeurs)).param("id", id).update();
    }

    public void supprimer(Referentiel ref, int id) {
        jdbc.sql("DELETE FROM " + ref.table() + " WHERE " + ref.colonneId() + " = :id").param("id", id).update();
    }

    /** L'usage est contrôlé ici : rien ne garantit que la base héritée porte toutes les clés étrangères. */
    public boolean utilise(Referentiel ref, int id) {
        for (Usage usage : ref.usages()) {
            boolean trouve = !jdbc.sql("SELECT 1 FROM " + usage.table() + " WHERE " + usage.colonne() + " = :id LIMIT 1")
                    .param("id", id).query(Integer.class).list().isEmpty();
            if (trouve) {
                return true;
            }
        }
        return false;
    }

    public Optional<Integer> etat(int categorieId, int ordre) {
        return jdbc.sql("SELECT MIN(etatId) FROM etat WHERE etatcategorieId = :categorie AND etatOrdre = :ordre")
                .param("categorie", categorieId).param("ordre", ordre).query(Integer.class).optional();
    }

    public List<Referentiels.Etat> etats(int categorieId) {
        return jdbc.sql("SELECT etatId AS id, etatLibelle AS libelle, etatOrdre AS ordre FROM etat WHERE etatcategorieId = :id ORDER BY etatOrdre, etatId")
                .param("id", categorieId).query(Referentiels.Etat.class).list();
    }

    private static String selection(Referentiel ref) {
        return "SELECT * FROM " + ref.table();
    }

    private static Map<String, Object> enBase(Referentiel ref, Map<String, Object> valeurs) {
        Map<String, Object> parametres = new LinkedHashMap<>();
        for (Champ champ : ref.champs()) {
            Object valeur = valeurs.get(champ.nom());
            parametres.put(champ.nom(), switch (champ.type()) {
                case BOOLEEN -> Boolean.TRUE.equals(valeur) ? 1 : 0;
                default -> valeur;
            });
        }
        return parametres;
    }

    private static Map<String, Object> ligne(Referentiel ref, ResultSet rs) throws SQLException {
        Map<String, Object> ligne = new LinkedHashMap<>();
        int id = rs.getInt(ref.colonneId());
        ligne.put("id", id);
        for (Champ champ : ref.champs()) {
            ligne.put(champ.nom(), valeur(champ, rs));
        }
        ligne.put("protege", ref.lectureSeule() || ref.proteges().contains(id));
        return ligne;
    }

    private static Object valeur(Champ champ, ResultSet rs) throws SQLException {
        if (champ.type() == TypeChamp.TEXTE) {
            return rs.getString(champ.colonne());
        }
        if (champ.type() == TypeChamp.DECIMAL) {
            // Lu en texte : la colonne héritée est un nombre flottant.
            String nombre = rs.getString(champ.colonne());
            return nombre == null ? null : new BigDecimal(nombre);
        }
        int nombre = rs.getInt(champ.colonne());
        boolean absent = rs.wasNull();
        return switch (champ.type()) {
            case BOOLEEN -> !absent && nombre != 0;
            default -> absent ? null : nombre;
        };
    }
}
