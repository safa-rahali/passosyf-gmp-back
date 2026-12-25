package com.xtensus.passosyf.gmp.parametrage.application;

import com.xtensus.passosyf.gmp.parametrage.domain.CatalogueReferentiels;
import com.xtensus.passosyf.gmp.parametrage.domain.Referentiel;
import com.xtensus.passosyf.gmp.parametrage.domain.Referentiel.Champ;
import com.xtensus.passosyf.gmp.parametrage.infrastructure.ReferentielJdbc;
import com.xtensus.passosyf.gmp.shared.journal.ActionJournal;
import com.xtensus.passosyf.gmp.shared.journal.Journal;
import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Référentiels simples : un seul service pour les écrans quasi identiques de l'ancienne application. */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ReferentielService {

    private final ReferentielJdbc referentiels;
    private final Journal journal;

    public List<Map<String, Object>> lister(String code) {
        return referentiels.lister(referentiel(code));
    }

    public Map<String, Object> obtenir(String code, int id) {
        return obtenir(referentiel(code), id);
    }

    @Transactional
    public Map<String, Object> creer(String code, Map<String, Object> saisie) {
        Referentiel ref = modifiable(code);
        Map<String, Object> valeurs = controler(ref, saisie);
        int id = referentiels.creer(ref, valeurs);
        journal.tracer(ActionJournal.AJOUT, objet(ref, valeurs));
        return obtenir(ref, id);
    }

    @Transactional
    public Map<String, Object> modifier(String code, int id, Map<String, Object> saisie) {
        Referentiel ref = modifiable(code);
        obtenir(ref, id);
        Map<String, Object> valeurs = controler(ref, saisie);
        referentiels.modifier(ref, id, valeurs);
        journal.tracer(ActionJournal.MODIFICATION, objet(ref, valeurs));
        return obtenir(ref, id);
    }

    @Transactional
    public void supprimer(String code, int id) {
        Referentiel ref = modifiable(code);
        Map<String, Object> ligne = obtenir(ref, id);
        if (ref.proteges().contains(id)) {
            throw ErreursParametrage.protege();
        }
        if (referentiels.utilise(ref, id)) {
            throw ErreursParametrage.utilise();
        }
        try {
            referentiels.supprimer(ref, id);
        } catch (DataIntegrityViolationException e) {
            throw ErreursParametrage.utilise();
        }
        journal.tracer(ActionJournal.SUPPRESSION, objet(ref, ligne));
    }

    private Map<String, Object> obtenir(Referentiel ref, int id) {
        return referentiels.trouver(ref, id).orElseThrow(ErreursParametrage::introuvable);
    }

    private static Referentiel referentiel(String code) {
        return CatalogueReferentiels.trouver(code).orElseThrow(ErreursParametrage::introuvable);
    }

    private static Referentiel modifiable(String code) {
        Referentiel ref = referentiel(code);
        if (ref.lectureSeule()) {
            throw ErreursParametrage.lectureSeule();
        }
        return ref;
    }

    private static String objet(Referentiel ref, Map<String, Object> valeurs) {
        return ref.objet() + " : " + valeurs.getOrDefault("libelle", valeurs.get("valeur"));
    }

    private Map<String, Object> controler(Referentiel ref, Map<String, Object> saisie) {
        for (String nom : saisie.keySet()) {
            if (ref.champ(nom).isEmpty()) {
                throw ErreursParametrage.saisieInvalide("Champ inconnu : " + nom + ".");
            }
        }
        Map<String, Object> valeurs = new LinkedHashMap<>();
        for (Champ champ : ref.champs()) {
            Object valeur = switch (champ.type()) {
                case TEXTE -> texte(champ, saisie.get(champ.nom()));
                case ENTIER -> entier(champ, saisie.get(champ.nom()));
                case DECIMAL -> decimal(champ, saisie.get(champ.nom()));
                case BOOLEEN -> booleen(champ, saisie.get(champ.nom()));
                case REFERENCE -> reference(champ, saisie.get(champ.nom()));
            };
            if (valeur == null && champ.obligatoire()) {
                throw ErreursParametrage.saisieInvalide(champ.intitule() + " : champ obligatoire.");
            }
            valeurs.put(champ.nom(), valeur);
        }
        return valeurs;
    }

    private static String texte(Champ champ, Object valeur) {
        if (valeur == null) {
            return null;
        }
        if (!(valeur instanceof String texte)) {
            throw invalide(champ);
        }
        String nettoye = texte.strip();
        if (nettoye.length() > champ.max()) {
            throw ErreursParametrage.saisieInvalide(champ.intitule() + " : " + champ.max() + " caractères au plus.");
        }
        return nettoye.isEmpty() ? null : nettoye;
    }

    private static Integer entier(Champ champ, Object valeur) {
        if (valeur == null) {
            return null;
        }
        if (!(valeur instanceof Integer nombre)) {
            throw invalide(champ);
        }
        if (champ.max() > 0 && (nombre < 0 || nombre > champ.max())) {
            throw ErreursParametrage.saisieInvalide(champ.intitule() + " : valeur entre 0 et " + champ.max() + ".");
        }
        return nombre;
    }

    private static BigDecimal decimal(Champ champ, Object valeur) {
        if (valeur == null) {
            return null;
        }
        if (!(valeur instanceof Number nombre)) {
            throw invalide(champ);
        }
        BigDecimal decimal = new BigDecimal(nombre.toString());
        if (decimal.signum() < 0 || decimal.compareTo(BigDecimal.valueOf(champ.max())) > 0) {
            throw ErreursParametrage.saisieInvalide(champ.intitule() + " : valeur entre 0 et " + champ.max() + ".");
        }
        return decimal;
    }

    private static Boolean booleen(Champ champ, Object valeur) {
        if (valeur == null || valeur instanceof Boolean) {
            return (Boolean) valeur;
        }
        throw invalide(champ);
    }

    private Integer reference(Champ champ, Object valeur) {
        Integer id = entier(champ, valeur);
        if (id != null && referentiels.trouver(referentiel(champ.reference()), id).isEmpty()) {
            throw invalide(champ);
        }
        return id;
    }

    private static RuntimeException invalide(Champ champ) {
        return ErreursParametrage.saisieInvalide(champ.intitule() + " : valeur invalide.");
    }
}
