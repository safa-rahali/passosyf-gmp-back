package com.xtensus.passosyf.gmp.shared.edition;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Tableau d'un rapport PDF. Les valeurs sont déjà mises en forme.
 *
 * @param titre ou {@code null}
 * @param note  texte sous le tableau, ou {@code null}
 */
public record Tableau(String titre, List<Colonne> colonnes, List<Ligne> lignes, String note) {

    public enum Alignement { GAUCHE, CENTRE, DROITE }

    /**
     * @param groupe  en-tête commun à des colonnes voisines, ou {@code null}
     * @param libelle en-tête ; un tableau dont aucune colonne n'en a s'affiche sans en-têtes
     * @param largeur part de la largeur du tableau, relative aux autres colonnes
     */
    public record Colonne(String groupe, String libelle, int largeur, Alignement alignement) {

        public static Colonne texte(String libelle, int largeur) {
            return new Colonne(null, libelle, largeur, Alignement.GAUCHE);
        }

        public static Colonne centree(String libelle, int largeur) {
            return new Colonne(null, libelle, largeur, Alignement.CENTRE);
        }

        public static Colonne nombre(String libelle, int largeur) {
            return new Colonne(null, libelle, largeur, Alignement.DROITE);
        }

        public Colonne dans(String nouveauGroupe) {
            return new Colonne(nouveauGroupe, libelle, largeur, alignement);
        }
    }

    /** @param cellules une par colonne ; {@code forte}, ligne mise en valeur */
    public record Ligne(List<String> cellules, boolean forte) {

        public static Ligne de(String... cellules) {
            return new Ligne(Arrays.asList(cellules), false);
        }
    }

    public static Tableau de(String titre, List<Colonne> colonnes, List<Ligne> lignes) {
        return new Tableau(titre, colonnes, lignes, lignes.isEmpty() ? "Aucun élément." : null);
    }

    /** Fiche : un libellé et sa valeur par ligne. Les valeurs vides ne sont pas affichées. */
    public static Fiche fiche(String titre) {
        return new Fiche(titre);
    }

    public static final class Fiche {

        private final String titre;
        private final List<Ligne> lignes = new ArrayList<>();

        private Fiche(String titre) {
            this.titre = titre;
        }

        public Fiche ligne(String libelle, String valeur) {
            if (valeur != null && !valeur.isBlank()) {
                lignes.add(Ligne.de(libelle, valeur));
            }
            return this;
        }

        public Tableau tableau() {
            return new Tableau(titre, List.of(Colonne.texte(null, 3), Colonne.texte(null, 7)), List.copyOf(lignes), null);
        }
    }
}
