package com.xtensus.passosyf.gmp.lettres.infrastructure;

import com.xtensus.passosyf.gmp.lettres.domain.Lettre;
import com.xtensus.passosyf.gmp.lettres.domain.Modele;
import com.xtensus.passosyf.gmp.lettres.domain.TypeLettre;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.stereotype.Repository;

/** Tables {@code gmp_lettre} et {@code gmp_lettre_modele}. */
@Repository
@RequiredArgsConstructor
public class LettreJdbc {

    private static final String SELECTION = """
            SELECT id, type, appel_offres_id AS appelOffresId, NULL AS appelOffresCode, marche_id AS contratId, fournisseur_id AS fournisseurId,
                   destinataire, objet, corps, delai_heures AS delaiHeures, creee_le AS creeeLe, creee_par AS creeePar
            FROM gmp_lettre\s""";

    private final JdbcClient jdbc;

    public List<Lettre> lister(Collection<TypeLettre> types) {
        return types.isEmpty() ? List.of() : jdbc.sql(SELECTION + "WHERE type IN (:types) ORDER BY id DESC")
                .param("types", types.stream().map(Enum::name).toList()).query(Lettre.class).list();
    }

    public Optional<Lettre> trouver(int id) {
        return jdbc.sql(SELECTION + "WHERE id = :id").param("id", id).query(Lettre.class).optional();
    }

    public int creer(Lettre l) {
        GeneratedKeyHolder cle = new GeneratedKeyHolder();
        jdbc.sql("""
                        INSERT INTO gmp_lettre (type, appel_offres_id, marche_id, fournisseur_id, destinataire, objet, corps, delai_heures,
                               creee_le, creee_par)
                        VALUES (:type, :ao, :marche, :fournisseur, :destinataire, LEFT(:objet, 500), :corps, :delai, :date, :par)""")
                .param("type", l.type().name()).param("ao", l.appelOffresId()).param("marche", l.contratId())
                .param("fournisseur", l.fournisseurId()).param("destinataire", l.destinataire()).param("objet", l.objet())
                .param("corps", l.corps()).param("delai", l.delaiHeures()).param("date", l.creeeLe()).param("par", l.creeePar()).update(cle);
        return cle.getKey().intValue();
    }

    public List<Modele> modeles() {
        return jdbc.sql("SELECT type, objet, corps FROM gmp_lettre_modele ORDER BY type").query(Modele.class).list();
    }

    public void modifier(Modele m) {
        jdbc.sql("UPDATE gmp_lettre_modele SET objet = :objet, corps = :corps WHERE type = :type")
                .param("objet", m.objet()).param("corps", m.corps()).param("type", m.type().name()).update();
    }
}
