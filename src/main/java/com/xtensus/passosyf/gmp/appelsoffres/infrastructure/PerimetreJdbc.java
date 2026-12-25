package com.xtensus.passosyf.gmp.appelsoffres.infrastructure;

import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/** Autorités contractantes et droits des utilisateurs sur elles. */
@Repository
@RequiredArgsConstructor
public class PerimetreJdbc {

    private final JdbcClient jdbc;

    public record Autorite(int id, String libelle) {
    }

    public record Perimetre(int id, String identifiant, int autoriteId) {
    }

    public List<Integer> autorites(String identifiant) {
        return jdbc.sql("SELECT autorite_id FROM gmp_utilisateur_autorite WHERE LOWER(identifiant) = LOWER(:identifiant)")
                .param("identifiant", identifiant).query(Integer.class).list();
    }

    public List<Autorite> autorites() {
        return jdbc.sql("SELECT id, libelle FROM gmp_autorite ORDER BY libelle").query(Autorite.class).list();
    }

    public List<Perimetre> lister() {
        return jdbc.sql("SELECT id, identifiant, autorite_id FROM gmp_utilisateur_autorite ORDER BY identifiant, id")
                .query(Perimetre.class).list();
    }

    public void creer(String identifiant, int autoriteId) {
        jdbc.sql("INSERT INTO gmp_utilisateur_autorite (identifiant, autorite_id) VALUES (:identifiant, :autorite)")
                .param("identifiant", identifiant).param("autorite", autoriteId).update();
    }

    public int modifier(int id, String identifiant, int autoriteId) {
        return jdbc.sql("UPDATE gmp_utilisateur_autorite SET identifiant = :identifiant, autorite_id = :autorite WHERE id = :id")
                .param("identifiant", identifiant).param("autorite", autoriteId).param("id", id).update();
    }

    public int supprimer(int id) {
        return jdbc.sql("DELETE FROM gmp_utilisateur_autorite WHERE id = :id").param("id", id).update();
    }
}
