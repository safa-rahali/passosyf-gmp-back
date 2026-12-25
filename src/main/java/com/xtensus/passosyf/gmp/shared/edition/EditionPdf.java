package com.xtensus.passosyf.gmp.shared.edition;

import com.xtensus.passosyf.gmp.shared.edition.Tableau.Alignement;
import com.xtensus.passosyf.gmp.shared.edition.Tableau.Colonne;
import com.xtensus.passosyf.gmp.shared.edition.Tableau.Ligne;
import com.xtensus.passosyf.gmp.shared.temps.Horloge;
import java.awt.Image;
import java.io.IOException;
import java.io.InputStream;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.IntStream;
import javax.imageio.ImageIO;
import lombok.RequiredArgsConstructor;
import net.sf.jasperreports.engine.JREmptyDataSource;
import net.sf.jasperreports.engine.JRException;
import net.sf.jasperreports.engine.JRParameter;
import net.sf.jasperreports.engine.JasperCompileManager;
import net.sf.jasperreports.engine.JasperExportManager;
import net.sf.jasperreports.engine.JasperFillManager;
import net.sf.jasperreports.engine.JasperReport;
import net.sf.jasperreports.engine.data.JRMapCollectionDataSource;
import net.sf.jasperreports.engine.design.JRDesignBand;
import net.sf.jasperreports.engine.design.JRDesignElement;
import net.sf.jasperreports.engine.design.JRDesignExpression;
import net.sf.jasperreports.engine.design.JRDesignSection;
import net.sf.jasperreports.engine.design.JRDesignStaticText;
import net.sf.jasperreports.engine.design.JRDesignTextElement;
import net.sf.jasperreports.engine.design.JRDesignTextField;
import net.sf.jasperreports.engine.design.JasperDesign;
import net.sf.jasperreports.engine.type.HorizontalTextAlignEnum;
import net.sf.jasperreports.engine.type.SplitTypeEnum;
import net.sf.jasperreports.engine.type.StretchTypeEnum;
import net.sf.jasperreports.engine.type.TextAdjustEnum;
import net.sf.jasperreports.engine.xml.JRXmlLoader;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;

/**
 * Production des rapports PDF avec JasperReports 7. La page et le style des tableaux sont dans
 * {@code resources/rapports/*.jrxml} ; les colonnes, qui varient, sont ajoutées ici. Un modèle est compilé
 * au premier usage, puis gardé en mémoire.
 */
@Component
@RequiredArgsConstructor
public class EditionPdf {

    private static final DateTimeFormatter EDITION = DateTimeFormatter.ofPattern("dd/MM/yyyy 'à' HH:mm");
    private static final int LARGEUR_PORTRAIT = 555;
    private static final int LARGEUR_PAYSAGE = 802;
    private static final int HAUTEUR_ENTETE = 24;
    private static final int HAUTEUR_GROUPE = 18;
    private static final int HAUTEUR_LIGNE = 17;
    /** Les en-têtes dépendent des données (critères, étapes…) : seules les dernières formes sont gardées. */
    private static final int MODELES_GARDES = 60;

    private final EnTetes entetes;
    private final Horloge horloge;
    private final Map<String, JasperReport> pages = new ConcurrentHashMap<>();
    private final Map<Forme, JasperReport> tableaux = new LinkedHashMap<>(16, 0.75f, true) {
        @Override
        protected boolean removeEldestEntry(Map.Entry<Forme, JasperReport> plusAncien) {
            return size() > MODELES_GARDES;
        }
    };
    private volatile Image logo;

    /** Ce qui distingue deux modèles de tableau. */
    private record Forme(List<Colonne> colonnes, boolean paysage) {
    }

    public byte[] produire(Rapport rapport) {
        try {
            Map<String, Object> parametres = parametres();
            parametres.put("TITRE", rapport.titre());
            parametres.put("SOUS_TITRE", rapport.sousTitre());
            parametres.put("EDITION", horloge.maintenant().format(EDITION));
            List<Map<String, ?>> sections = new ArrayList<>();
            for (Tableau tableau : rapport.tableaux()) {
                sections.add(section(tableau, rapport.paysage()));
            }
            return JasperExportManager.exportReportToPdf(JasperFillManager.fillReport(
                    page(rapport.paysage() ? "page-paysage" : "page-portrait"), parametres, new JRMapCollectionDataSource(sections)));
        } catch (JRException | IOException e) {
            throw new IllegalStateException("Production du rapport « " + rapport.titre() + " » impossible", e);
        }
    }

    public byte[] produire(Lettre lettre) {
        try {
            Map<String, Object> parametres = parametres();
            parametres.put("REFERENCE", lettre.reference());
            parametres.put("DATE", Formats.date(lettre.date()));
            parametres.put("DESTINATAIRE", lettre.destinataire());
            parametres.put("OBJET", lettre.objet());
            // Un guillemet ne se sépare pas de son mot en fin de ligne.
            parametres.put("CORPS", lettre.corps().replace("« ", "«\u00A0").replace(" »", "\u00A0»"));
            return JasperExportManager.exportReportToPdf(JasperFillManager.fillReport(page("lettre"), parametres, new JREmptyDataSource()));
        } catch (JRException | IOException e) {
            throw new IllegalStateException("Production de la lettre " + lettre.reference() + " impossible", e);
        }
    }

    /** En-tête et pied communs à tous les documents. */
    private Map<String, Object> parametres() throws IOException {
        Map<String, Object> parametres = new HashMap<>();
        EnTetes.Textes textes = entetes.textes();
        parametres.put(JRParameter.REPORT_LOCALE, Locale.FRANCE);
        parametres.put("LOGO", logo());
        parametres.put("REPUBLIQUE", textes.republique());
        parametres.put("INSTITUTION", textes.institution());
        parametres.put("PIED", textes.pied().isBlank() ? "" : textes.pied() + ", ");
        return parametres;
    }

    private Map<String, Object> section(Tableau tableau, boolean paysage) throws JRException, IOException {
        List<Map<String, ?>> lignes = tableau.lignes().stream().<Map<String, ?>>map(EditionPdf::ligne).toList();
        Map<String, Object> section = new HashMap<>();
        section.put("modele", modele(new Forme(tableau.colonnes(), paysage)));
        section.put("donnees", new JRMapCollectionDataSource(lignes));
        section.put("titre", tableau.titre());
        section.put("note", tableau.note());
        return section;
    }

    private static Map<String, ?> ligne(Ligne ligne) {
        return Map.of("cellules", ligne.cellules(), "forte", ligne.forte());
    }

    private JasperReport page(String nom) throws JRException, IOException {
        JasperReport compilee = pages.get(nom);
        if (compilee == null) {
            compilee = JasperCompileManager.compileReport(charger(nom));
            pages.put(nom, compilee);
        }
        return compilee;
    }

    private JasperReport modele(Forme forme) throws JRException, IOException {
        synchronized (tableaux) {
            JasperReport compile = tableaux.get(forme);
            if (compile == null) {
                compile = JasperCompileManager.compileReport(dessiner(forme));
                tableaux.put(forme, compile);
            }
            return compile;
        }
    }

    private static JasperDesign dessiner(Forme forme) throws JRException, IOException {
        JasperDesign dessin = charger("tableau");
        int largeur = forme.paysage() ? LARGEUR_PAYSAGE : LARGEUR_PORTRAIT;
        dessin.setPageWidth(largeur);
        dessin.setColumnWidth(largeur);
        List<Colonne> colonnes = forme.colonnes();
        int[] positions = positions(colonnes, largeur);
        if (colonnes.stream().anyMatch(c -> c.libelle() != null)) {
            dessin.setColumnHeader(entetes(dessin, colonnes, positions));
        }
        JRDesignBand bande = new JRDesignBand();
        bande.setHeight(HAUTEUR_LIGNE);
        bande.setSplitType(SplitTypeEnum.PREVENT);
        for (int i = 0; i < colonnes.size(); i++) {
            JRDesignTextField cellule = new JRDesignTextField(dessin);
            cellule.setExpression(new JRDesignExpression("(String) $F{cellules}.get(" + i + ")"));
            cellule.setBlankWhenNull(true);
            cellule.setTextAdjust(TextAdjustEnum.STRETCH_HEIGHT);
            cellule.setStretchType(StretchTypeEnum.CONTAINER_HEIGHT);
            placer(cellule, dessin, "Cellule", colonnes.get(i).alignement(), positions[i], positions[i + 1], 0, HAUTEUR_LIGNE);
            bande.addElement(cellule);
        }
        ((JRDesignSection) dessin.getDetailSection()).addBand(bande);
        return dessin;
    }

    /** Une rangée pour les groupes de colonnes, s'il y en a, et une pour les colonnes. Une colonne sans groupe occupe les deux. */
    private static JRDesignBand entetes(JasperDesign dessin, List<Colonne> colonnes, int[] positions) {
        boolean groupes = colonnes.stream().anyMatch(c -> c.groupe() != null);
        int haut = groupes ? HAUTEUR_GROUPE : 0;
        JRDesignBand bande = new JRDesignBand();
        bande.setHeight(haut + HAUTEUR_ENTETE);
        for (int i = 0; i < colonnes.size(); i++) {
            Colonne colonne = colonnes.get(i);
            int y = colonne.groupe() == null ? 0 : haut;
            bande.addElement(texteFixe(dessin, colonne.libelle(), colonne.alignement(), positions[i], positions[i + 1], y,
                    haut + HAUTEUR_ENTETE - y));
            if (colonne.groupe() != null && (i == 0 || !colonne.groupe().equals(colonnes.get(i - 1).groupe()))) {
                int fin = i + 1;
                while (fin < colonnes.size() && Objects.equals(colonnes.get(fin).groupe(), colonne.groupe())) {
                    fin++;
                }
                bande.addElement(texteFixe(dessin, colonne.groupe(), Alignement.CENTRE, positions[i], positions[fin], 0, haut));
            }
        }
        return bande;
    }

    private static JRDesignStaticText texteFixe(JasperDesign dessin, String texte, Alignement alignement, int debut, int fin, int y,
                                                int hauteur) {
        JRDesignStaticText element = new JRDesignStaticText(dessin);
        element.setText(texte == null ? "" : texte);
        placer(element, dessin, "Entete", alignement, debut, fin, y, hauteur);
        return element;
    }

    private static void placer(JRDesignTextElement element, JasperDesign dessin, String style, Alignement alignement, int debut, int fin,
                               int y, int hauteur) {
        element.setHorizontalTextAlign(switch (alignement) {
            case GAUCHE -> HorizontalTextAlignEnum.LEFT;
            case CENTRE -> HorizontalTextAlignEnum.CENTER;
            case DROITE -> HorizontalTextAlignEnum.RIGHT;
        });
        JRDesignElement cadre = element;
        cadre.setStyle(dessin.getStylesMap().get(style));
        cadre.setX(debut);
        cadre.setWidth(fin - debut);
        cadre.setY(y);
        cadre.setHeight(hauteur);
    }

    /** Début de chaque colonne, puis fin de la dernière. */
    private static int[] positions(List<Colonne> colonnes, int largeur) {
        int total = colonnes.stream().mapToInt(Colonne::largeur).sum();
        return IntStream.rangeClosed(0, colonnes.size())
                .map(i -> colonnes.subList(0, i).stream().mapToInt(Colonne::largeur).sum() * largeur / total).toArray();
    }

    private Image logo() throws IOException {
        Image image = logo;
        if (image == null) {
            try (InputStream source = new ClassPathResource("rapports/passosyf-logo.png").getInputStream()) {
                image = ImageIO.read(source);
            }
            logo = image;
        }
        return image;
    }

    private static JasperDesign charger(String nom) throws JRException, IOException {
        try (InputStream source = new ClassPathResource("rapports/" + nom + ".jrxml").getInputStream()) {
            return JRXmlLoader.load(source);
        }
    }
}
