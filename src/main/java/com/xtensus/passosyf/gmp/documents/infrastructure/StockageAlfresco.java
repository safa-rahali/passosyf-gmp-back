package com.xtensus.passosyf.gmp.documents.infrastructure;

import com.xtensus.passosyf.gmp.documents.application.StockageDocuments;
import com.xtensus.passosyf.gmp.shared.error.BusinessException;
import java.util.function.Supplier;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

/** Alfresco 26.1 par l'API REST v1 (l'ancienne application passait par CMIS). */
@Slf4j
@Component
@EnableConfigurationProperties(ConfigurationGed.class)
class StockageAlfresco implements StockageDocuments {

    private static final String API = "/api/-default-/public/alfresco/versions/1";

    private final ConfigurationGed config;
    private final RestClient client;

    StockageAlfresco(ConfigurationGed config) {
        this.config = config;
        this.client = configuree() ? RestClient.builder().baseUrl(config.url() + API)
                .defaultHeaders(h -> h.setBasicAuth(config.utilisateur(), config.motDePasse())).build() : null;
    }

    record Noeud(Entree entry) {
        record Entree(String id) {
        }
    }

    @Override
    public String deposer(String dossier, String nom, String typeMime, byte[] contenu) {
        HttpHeaders entetes = new HttpHeaders();
        entetes.setContentType(MediaType.parseMediaType(typeMime));
        MultiValueMap<String, Object> corps = new LinkedMultiValueMap<>();
        corps.add("filedata", new HttpEntity<>(new ByteArrayResource(contenu) {
            @Override
            public String getFilename() {
                return nom;
            }
        }, entetes));
        corps.add("name", nom);
        corps.add("nodeType", "cm:content");
        corps.add("relativePath", config.racine() + "/" + dossier);
        corps.add("autoRename", "true");
        return appeler(() -> client.post().uri("/nodes/-root-/children").contentType(MediaType.MULTIPART_FORM_DATA).body(corps)
                .retrieve().body(Noeud.class)).entry().id();
    }

    @Override
    public byte[] lire(String noeudId) {
        return appeler(() -> client.get().uri("/nodes/{id}/content", noeudId).retrieve().body(byte[].class));
    }

    private <T> T appeler(Supplier<T> requete) {
        if (!configuree()) {
            throw indisponible("La gestion documentaire n'est pas configurée.");
        }
        try {
            return requete.get();
        } catch (RestClientException e) {
            log.error("Appel d'Alfresco en échec", e);
            throw indisponible("La gestion documentaire ne répond pas. Réessayez plus tard.");
        }
    }

    private boolean configuree() {
        return config.url() != null && !config.url().isBlank();
    }

    private static BusinessException indisponible(String message) {
        return new BusinessException("GMP-DOC-503", message, HttpStatus.SERVICE_UNAVAILABLE);
    }
}
