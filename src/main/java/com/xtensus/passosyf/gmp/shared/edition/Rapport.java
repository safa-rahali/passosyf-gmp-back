package com.xtensus.passosyf.gmp.shared.edition;

import java.util.List;

/**
 * Rapport à produire en PDF : l'en-tête, le pied de page et la pagination sont ajoutés par {@link EditionPdf}.
 *
 * @param fichier   nom du fichier, sans extension
 * @param sousTitre ou {@code null}
 */
public record Rapport(String fichier, String titre, String sousTitre, boolean paysage, List<Tableau> tableaux) {
}
