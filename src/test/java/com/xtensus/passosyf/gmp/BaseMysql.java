package com.xtensus.passosyf.gmp;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;
import org.testcontainers.mysql.MySQLContainer;
import org.testcontainers.utility.MountableFile;

/**
 * Conteneur MySQL 8.4 avec les scripts versionnés (db/scripts, hors retours arrière), dans l'ordre.
 * {@link #provisoire()} ajoute avant eux le schéma tiré de l'ancien mapping et des données fictives
 * (db/provisoire), à remplacer par la base de référence anonymisée dès que le dump de GMP sera fourni.
 */
public final class BaseMysql {

    /** Lisible par l'utilisateur mysql du conteneur, quels que soient les droits du fichier source. */
    private static final int LECTURE_SEULE = 0644;

    private BaseMysql() {
    }

    /** Base vide, scripts versionnés seulement. */
    public static MySQLContainer vide() {
        return conteneur(scripts("db/scripts"));
    }

    public static MySQLContainer provisoire() {
        // Les fichiers 90 et suivants de db/provisoire remplissent les tables créées par db/scripts.
        List<Path> provisoires = scripts("db/provisoire");
        return conteneur(Stream.of(
                        provisoires.stream().filter(p -> !p.getFileName().toString().startsWith("9")),
                        scripts("db/scripts").stream(),
                        provisoires.stream().filter(p -> p.getFileName().toString().startsWith("9")))
                .flatMap(p -> p).toList());
    }

    private static MySQLContainer conteneur(List<Path> scripts) {
        MySQLContainer mysql = new MySQLContainer("mysql:8.4")
                .withDatabaseName("gmp")
                .withCommand("--character-set-server=utf8mb4", "--collation-server=utf8mb4_0900_ai_ci");
        int ordre = 10;
        for (Path script : scripts) {
            mysql.withCopyFileToContainer(MountableFile.forHostPath(script, LECTURE_SEULE),
                    "/docker-entrypoint-initdb.d/" + ordre++ + "_" + script.getFileName());
        }
        return mysql;
    }

    private static List<Path> scripts(String dossier) {
        try (Stream<Path> fichiers = Files.list(Path.of(dossier))) {
            return fichiers
                    .filter(p -> p.toString().endsWith(".sql") && !p.toString().endsWith(".rollback.sql"))
                    .sorted()
                    .toList();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
