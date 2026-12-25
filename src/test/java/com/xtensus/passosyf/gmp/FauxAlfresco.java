package com.xtensus.passosyf.gmp;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/** Alfresco simulé pour les tests : dépôt et lecture d'un nœud par l'API REST v1. Le vrai est vérifié avec Playwright. */
public final class FauxAlfresco {

    private static final String NOEUDS = "/alfresco/api/-default-/public/alfresco/versions/1/nodes/";
    private final Map<String, String> contenus = new ConcurrentHashMap<>();
    private final HttpServer serveur;

    public FauxAlfresco() {
        try {
            serveur = HttpServer.create(new InetSocketAddress("localhost", 0), 0);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        serveur.createContext(NOEUDS, this::repondre);
        serveur.start();
    }

    public String url() {
        return "http://localhost:" + serveur.getAddress().getPort() + "/alfresco";
    }

    private void repondre(HttpExchange echange) throws IOException {
        String chemin = echange.getRequestURI().getPath().substring(NOEUDS.length());
        String autorisation = echange.getRequestHeaders().getFirst("Authorization");
        if (autorisation == null || !autorisation.startsWith("Basic ")) {
            envoyer(echange, 401, "");
        } else if (chemin.equals("-root-/children")) {
            String corps = new String(echange.getRequestBody().readAllBytes(), StandardCharsets.ISO_8859_1);
            boolean complet = corps.contains("name=\"filedata\"") && corps.contains("name=\"relativePath\"");
            String id = UUID.randomUUID().toString();
            // Le contenu du fichier suit la première ligne vide après « filedata ».
            String fichier = corps.substring(corps.indexOf("name=\"filedata\""));
            contenus.put(id, fichier.substring(fichier.indexOf("\r\n\r\n") + 4, fichier.indexOf("\r\n--")));
            echange.getResponseHeaders().add("Content-Type", "application/json");
            envoyer(echange, complet ? 201 : 400, "{\"entry\":{\"id\":\"" + id + "\"}}");
        } else {
            String contenu = contenus.get(chemin.replace("/content", ""));
            envoyer(echange, contenu == null ? 404 : 200, contenu == null ? "" : contenu);
        }
    }

    private static void envoyer(HttpExchange echange, int statut, String corps) throws IOException {
        byte[] octets = corps.getBytes(StandardCharsets.ISO_8859_1);
        echange.sendResponseHeaders(statut, octets.length == 0 ? -1 : octets.length);
        if (octets.length > 0) {
            echange.getResponseBody().write(octets);
        }
        echange.close();
    }
}
