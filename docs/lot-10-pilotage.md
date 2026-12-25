# Lot 10 : tableau de bord, rapports et lettres

Légende : **[R]** règle conservée, **[A]** anomalie corrigée, **[D]** décision de mise en œuvre à confirmer.

**Testé sur la base provisoire** (`db/provisoire`), pas sur les données de GMP. Script à passer : `db/scripts/008_lettres.sql` (deux tables nouvelles, retour arrière fourni).

## Tableau de bord

- Appels d'offres et contrats comptés par état **[R]**, dans le périmètre de l'utilisateur **[A]** : l'ancien écran comptait toute la base.
- Montant initial TTC des contrats, hors contrats résiliés et avenants **[D]**.
- Cinq prochaines échéances (remise des offres, ouverture des plis) **[D]**.
- Fournisseurs, fournisseurs ayant soumissionné, commissions et cahiers **[R]**, pour l'administrateur, le gestionnaire des AO et le lecteur.
- Les nombres d'utilisateurs et de groupes ne sont pas repris : les comptes sont gérés dans Keycloak **[D]**.

## Rapports PDF

| Rapport | Où | Règle |
|---|---|---|
| Fiche d'appel d'offres | fiche de l'AO | Données, lots et phases **[R]** |
| Résultat du dépouillement | fiche du dépouillement | Disponible à la fin du dépouillement **[D]**. Chaque lot a ses propres lignes **[A]** (A20) |

Ils sont produits par JasperReports 7.0.8, avec la même mise en page que PPM. En-tête et pied viennent des paramètres généraux `Republique_Nom`, `Ministere_Nom`, `Nom_Societe`, `Ville_Nom` et `Footer_Nom_Projet`.

## Lettres

| N° | Règle |
|---|---|
| R1 [R] | Deux lettres : acceptation, au titulaire d'un contrat, et relance, à un fournisseur dont une pièce manque. |
| R2 [D] | Leur texte est **proposé** : les anciens modèles ne contenaient que l'en-tête (N44). L'administrateur le modifie dans l'écran « Lettres ». |
| R3 [D] | Une lettre établie garde son texte, même si le modèle change ensuite. |
| R4 [D] | La relance se fait pendant l'examen administratif, sur un dossier déjà examiné. Le délai est le paramètre général `nombre_Heures`. |
| R5 [D] | Chaque relance envoie aussi l'e-mail `relance_document_manquant`, si son modèle existe et est actif. |
| R6 [D] | Pas de lettre d'acceptation pour un contrat résilié. |

Repères du modèle : ils s'écrivent entre accolades, par exemple `{code_ao}`. Un repère inconnu est refusé à l'enregistrement.

La table héritée `lettre` ne contient ni destinataire ni appel d'offres : elle n'est ni lue ni modifiée (N45).

## Droits

| Action | Rôles |
|---|---|
| Établir une lettre d'acceptation | administrateur, gestionnaire des contrats |
| Relancer | administrateur, membres de la commission de l'AO |
| Lire les acceptations | administrateur, gestionnaire des contrats, suivi, financier, lecteur |
| Lire les relances | administrateur, gestionnaire des AO, commission, lecteur |
| Modifier les modèles | administrateur |

Tout est limité au périmètre de l'utilisateur.

## API

`GET /api/v1/pilotage`, `GET /api/v1/appels-offres/{id}/pdf`, `GET /api/v1/depouillements/{id}/pdf`, `/api/v1/lettres` (liste, `acceptation`, `relance`, `{id}/pdf`, `modeles`).

Erreurs : `GMP-LET-001` à `004` et `404`, `GMP-DEP-014` et `015`.

## À faire en recette

1. Sauvegarder la base, passer `008_lettres.sql`.
2. Renseigner `nombre_Heures` et les paramètres d'en-tête.
3. Relire les deux modèles de lettre et le modèle d'e-mail de relance. Repères de l'e-mail : `#d` code, `#n` objet, `#c` pièces, `#h` délai, `#I` organisme.
