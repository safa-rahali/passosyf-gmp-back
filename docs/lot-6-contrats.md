# Lot 6 : contrats

Légende : **[R]** règle conservée, **[A]** anomalie corrigée, **[D]** décision de mise en œuvre à confirmer.

**Testé sur la base provisoire** (`db/provisoire`), pas sur les données de GMP. Script à passer : `db/scripts/004_contrats.sql` (trois nouvelles tables, retour arrière fourni).

## Règles

| N° | Règle |
|---|---|
| C1 [R] | Un contrat regroupe des lots attribués à un seul fournisseur, dans un appel d'offres dépouillé. |
| C2 [R] | Son montant est la somme des offres retenues. Il n'est pas saisi. |
| C3 [R] | Chaque lot a sa période de garantie, en jours. La date de signature n'est pas dans le futur. |
| C4 [A] | Le code est unique. Le contrôle existait, mais acceptait toujours les doublons. |
| C5 [A] | L'appel d'offres passe à « contrat conclu » quand tous ses lots **attribués** ont un contrat (N25). |
| C6 [D] | Un fournisseur en liste rouge ne signe pas de contrat (Q9). |
| C7 [D] | Un contrat à l'état « Signé » se corrige, se résilie avec un motif, ou se supprime si rien ne lui est lié (N26). |
| C8 [R] | L'annonce de l'attribution prévient le titulaire et les fournisseurs non retenus. |

Autres anomalies corrigées :

- [A] Les montants par phase et par lot étaient calculés à la première ouverture du suivi, et le total d'un lot s'ajoutait au suivant. Ils sont maintenant fixés à la création du contrat, au millime (`gmp_marche_phase`).
- [A] Un fournisseur attributaire d'un autre lot recevait l'e-mail « non attribué ».
- [A] La suppression d'un contrat libère ses lots et rouvre l'appel d'offres aux contrats.

Le contrat signé et la décision de résiliation se déposent dans « Documents ».

## Droits

Lecture : administrateur, gestionnaire des contrats, suivi, financier, lecteur, dans leur périmètre. Écriture : administrateur et gestionnaire des contrats.

## Contrôle des contrats existants

Cette requête liste les lots dont le montant attribué ne correspond pas à l'offre retenue. Elle ne modifie rien.

```sql
SELECT l.marcheReference, l.lotReference, l.lotMontantTTCMarcheAttribue, SUM(o.detaisOffreFinancierMontantTTC) AS offre
FROM lot l
JOIN resultat r ON r.resultatReferenceLot = l.lotReference
JOIN detailsoffrefinancier o ON o.lotId = l.lotReference AND o.soumissionId = r.soumissionReference
WHERE l.marcheReference IS NOT NULL
GROUP BY l.marcheReference, l.lotReference, l.lotMontantTTCMarcheAttribue
HAVING ABS(l.lotMontantTTCMarcheAttribue - offre) > 1;
```

## Vérifications du 25/12/2026

- Backend : tests unitaires, de modularité et d'intégration sur MySQL 8.4 (regroupement, montant exact, doublon, lot infructueux, liste rouge, résiliation, contrat hérité, périmètre).
- Frontend : 48 tests et compilation de production.
- Parcours Playwright sur de vrais serveurs, avec Alfresco 26.1 et Mailpit : deux contrats, document, e-mails reçus, code en double refusé, résiliation, lecture seule, mobile.

## À faire en recette

1. Sauvegarder la base, puis exécuter `004_contrats.sql`.
2. Lancer la requête de contrôle ci-dessus et celle des codes en double (`docs/questions-et-remarques.md`).
3. Relire les modèles d'e-mail « Attribution » et « Non attribution », puis conclure un contrat fictif.
