# Lot 5 : dépouillement

Légende : **[R]** règle conservée, **[A]** anomalie corrigée, **[D]** décision de mise en œuvre à confirmer.

**Testé sur la base provisoire** (`db/provisoire`), pas sur les données de GMP. Script à passer : `db/scripts/003_depouillement.sql` (trois nouvelles tables, retour arrière fourni).

## Déroulement

La commission ouvre le dépouillement, examine les pièces, puis évalue chaque lot. L'ordre se choisit à l'ouverture et ne change plus.

| Ordre | Principe |
|---|---|
| Administratif, technique, financier (par défaut) | Seules les offres techniquement retenues sont chiffrées. La moins chère gagne. |
| Administratif, financier, technique | Toutes les offres sont chiffrées, puis notées de la moins chère à la plus chère, jusqu'à la première retenue [D]. |

## Règles

| N° | Règle |
|---|---|
| D1 [R] | L'ouverture exige un AO publié, avec cahier, commission, lots, phases et fournisseurs invités. |
| D2 [R] | Un dossier est retenu si aucune pièce administrative ne manque. Un dossier non examiné est écarté à la validation. |
| D3 [R] | Note en % = total / barème × 100. Elle doit dépasser strictement le seuil du lot : 70 % n'est pas retenu pour un seuil de 70 %. |
| D4 [R] | L'offre TTC la plus basse gagne. |
| D5 [D] | À montant égal, la commission choisit et donne un motif, conservé. |
| D6 [R] | Une étape validée ne se rouvre pas. |
| D7 [R] | Un lot sans offre retenue est infructueux. Si tous le sont, l'état de l'AO ne change pas (N22). |
| D8 [D] | Toutes les phases du lot doivent être chiffrées. Les notes sont entières. |
| D9 [D] | Un fournisseur en liste rouge ne peut pas être examiné. |
| D10 [D] | Les pièces déposées sur le portail sont listées à partir de leur étape, sans téléchargement. |

Anomalies corrigées :

- [A] Les montants hors de 1 à 10 000 000 et la TVA à 0 % étaient perdus sans message.
- [A] Le résultat technique était unique pour toute la soumission : le dernier lot noté écrasait les autres.
- [A] L'attributaire était enregistré avant l'étape financière.
- [A] Les montants en `float` perdaient les millimes. Le montant exact est conservé dans `gmp_offre_phase` ; les anciennes colonnes restent remplies.
- [A] Une nouvelle saisie remplace la précédente au lieu de créer un doublon.

## Droits

Lecture : administrateur, gestionnaire des AO, membre de commission, lecteur, dans leur périmètre. Écriture : administrateur et membres de la commission de l'AO.

Les e-mails d'attribution et de non-attribution partent au contrat, comme avant : lot 6.

## Vérifications du 25/12/2026

- Backend : tests unitaires, de modularité et d'intégration sur MySQL 8.4 (deux ordres, seuil, égalité, lot infructueux, droits).
- Frontend : 46 tests et compilation de production.
- Parcours Playwright sur de vrais serveurs : de l'ouverture à l'attribution, avec un lot infructueux, une égalité et un montant de plus de 10 millions, lecture seule, mobile.
- Non vérifié : reprise d'un dépouillement commencé dans l'ancienne application, faute de dump.

## À faire en recette

1. Sauvegarder la base, puis exécuter `003_depouillement.sql`.
2. Vérifier que l'identifiant de chaque membre de commission correspond à son compte Keycloak.
3. Dépouiller un AO fictif de deux lots et comparer avec l'ancienne application.
