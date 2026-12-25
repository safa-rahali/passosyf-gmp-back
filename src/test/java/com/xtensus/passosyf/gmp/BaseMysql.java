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
 * La base de référence anonymisée sera chargée avant eux dès que le dump de GMP sera fourni.
 */
public final class BaseMysql {

    /** Lisible par l'utilisateur mysql du conteneur, quels que soient les droits du fichier source. */
    private static final int LECTURE_SEULE = 0644;

    private BaseMysql() {
    }

    public static MySQLContainer conteneur() {
        MySQLContainer mysql = new MySQLContainer("mysql:8.4")
                .withDatabaseName("gmp")
                .withCommand("--character-set-server=utf8mb4", "--collation-server=utf8mb4_0900_ai_ci");
        int ordre = 10;
        for (Path script : scripts()) {
            mysql.withCopyFileToContainer(MountableFile.forHostPath(script, LECTURE_SEULE),
                    "/docker-entrypoint-initdb.d/" + ordre++ + "_" + script.getFileName());
        }
        return mysql;
    }

    private static List<Path> scripts() {
        try (Stream<Path> fichiers = Files.list(Path.of("db/scripts"))) {
            return fichiers
                    .filter(p -> p.toString().endsWith(".sql") && !p.toString().endsWith(".rollback.sql"))
                    .sorted()
                    .toList();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
