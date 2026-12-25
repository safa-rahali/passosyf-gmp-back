package com.xtensus.passosyf.gmp.documents.infrastructure;

import java.util.Set;
import org.springframework.boot.context.properties.ConfigurationProperties;

/** Accès à Alfresco ({@code gmp.ged}). */
@ConfigurationProperties("gmp.ged")
public record ConfigurationGed(String url, String utilisateur, String motDePasse, String racine, Set<String> extensions) {

    /** Le mot de passe ne doit jamais apparaître dans un journal. */
    @Override
    public String toString() {
        return "ConfigurationGed[url=" + url + ", racine=" + racine + "]";
    }
}
