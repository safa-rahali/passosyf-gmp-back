# Lot 3 : appels d'offres et documents

Légende : **[R]** règle conservée, **[A]** anomalie corrigée, **[D]** décision de mise en œuvre à confirmer.

**Testé sur la base provisoire** (`db/provisoire`), pas sur les données de GMP. Script à passer : `db/scripts/001_appels_offres_documents.sql` (nouvelles tables seulement, retour arrière fourni).

## Appels d'offres

| N° | Règle |
|---|---|
| A1 [R] | Un AO se crée depuis un dossier validé dans PPM, qui ne change plus ensuite. Un dossier ne porte qu'un AO. |
| A2 [D] | Dossiers proposés : dernière version, état et date minimale paramétrés, périmètre de l'utilisateur (Q7). L'ancien code imposait le plan 75. |
| A3 [R] | Tous les champs sont obligatoires. La remise des offres ne dépasse pas la séance d'ouverture. [A] Le code est unique aussi à la modification. |
| A4 [D] | Les plafonds du modèle sont copiés à la création et modifiables avant publication. C'était manuel et permettait des doublons. |
| A5 [R] | Cahier et commission ne s'affectent qu'une fois. [D] La commission doit être complète. |
| A6 [A] | Affecter la commission à un AO déjà publié ne le ramène plus à un état antérieur. |
| A7 [R] | Publication : cahier affecté, tous les lots et toutes les phases saisis. [A] Les phases sont comptées lot par lot. |
| A8 [R] | Données modifiables jusqu'au dépouillement. [D] Après publication, ni ajout ni suppression de lot ou de phase. |
| A9 [D] | Suppression au premier état et sans élément lié, sinon annulation avec date, raison et description (Q10). |
| A10 [A] | Un fournisseur en liste rouge ne peut pas être invité (Q9). |

Lot : TTC = HT x (1 + TVA), exact, arrondi au millime par le serveur (Q30). La note technique minimale vaut 70 % par défaut et se règle par lot (Q12).

## Cahiers des charges

Critères choisis un par un ou repris d'une catégorie de projet. [R] Un critère administratif va dans le CCAG ou le CCAP, un autre dans le CCTP, tous peuvent aller dans le CPS. Un cahier affecté ne change plus. Les identifiants 1 à 4 des types de cahier sont supposés et à vérifier sur le dump.

## Périmètre

L'administrateur voit tout. Les autres voient les AO des autorités attribuées dans « Paramétrage, Périmètres ». Un membre de commission voit ceux de ses commissions. Hors périmètre, l'API répond 404. **Sans attribution, un utilisateur ne voit rien.** Un AO dont le dossier PPM n'est pas copié n'est visible que de l'administrateur.

## Documents

Fichiers dans Alfresco 26.1 par l'API REST v1, sous `PASSOSYF/GMP`. Types et taille contrôlés (20 Mo). Retirer un document le masque, le fichier reste. Un document de l'ancienne application apparaît sans téléchargement tant que l'ancienne arborescence n'est pas fournie (Q32). La décision de liste rouge se joint depuis la fiche du fournisseur (règle F6 du lot 2). [D] Le document n'est pas exigé à l'inscription : il se dépose juste après.

Configuration : `GMP_GED_URL`, `GMP_GED_UTILISATEUR`, `GMP_GED_MOT_DE_PASSE`. En local : `docker compose --profile ged up -d`.

## Isolation

Les autres modules passent par `AppelsOffres` et les événements `AvisPublie` et `AppelOffresAnnule` : le module pourra laisser place à un service partagé. PPM n'est lu que par le port `DossiersPpm`, dont l'adaptateur lit une copie locale.

## Alimenter la copie des dossiers PPM

À exécuter en lecture sur la base de PPM, puis à importer dans `gmp_autorite` et `gmp_dossier_ppm`. **Requête écrite d'après le code de PPM, non exécutée** : à essayer hors production.

```sql
SELECT a.autoriteContractanteId, a.autoriteContractanteLibelle FROM autoritecontractante a;

SELECT r.realisationId, r.realisationCode, r.realisationReference, r.realisationLibelle, p.autoriteContractanteId,
       r.typeMarcheId, m.modePassationLibelle, r.realisationEtatId, DATE(r.realisationDate),
       DATE(r.realisationDatePrevueLancement), DATE(r.realisationDatePrevueAttribution)
FROM realisation r
JOIN ppm_planpassationmarcheautorite p ON p.planPassationMarcheAutoriteId = r.planPassationMarcheAutoriteId
LEFT JOIN modepassation m ON m.modePassationId = r.modePassationId;
```

Les identifiants des types de marché doivent être les mêmes dans les deux bases (à vérifier sur le dump).

## Vérifications du 25/12/2026

- Backend : 31 tests réussis, dont 27 sur MySQL 8.4, avec un Alfresco simulé.
- Frontend : 41 tests, compilation de production.
- Parcours Playwright sur les vrais serveurs, Alfresco 26.1 compris : du cahier des charges à l'annulation, dépôt et relecture d'un fichier, consultation seule, mobile.

## À faire en recette

1. Sauvegarder la base, passer `000` puis `001`.
2. Importer autorités et dossiers PPM, puis attribuer les périmètres.
3. Renseigner les trois variables `GMP_GED_*` avec un compte Alfresco dédié.
