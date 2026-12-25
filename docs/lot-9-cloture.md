# Lot 9 : réceptions et clôture

Légende : **[R]** règle conservée, **[A]** anomalie corrigée, **[D]** décision de mise en œuvre à confirmer.

**Testé sur la base provisoire** (`db/provisoire`), pas sur les données de GMP. Script à passer : `db/scripts/007_cloture.sql` (cinq paramètres vides, aucune nouvelle table, retour arrière fourni).

## Réceptions et clôture

| N° | Règle |
|---|---|
| R1 [R] | La réception provisoire d'un lot exige que toutes ses phases soient validées. Elle ouvre la garantie. |
| R2 [A] | La garantie commence à la date de réception saisie. Avant, elle commençait le jour de la saisie. |
| R3 [D] | La réception définitive attend la fin de la garantie. L'administrateur peut y déroger, avec un motif noté au procès-verbal (Q24). |
| R4 [R] | Le contrat est réceptionné quand tous ses lots le sont, avenants compris. C'est une étape distincte, avec son propre procès-verbal. |
| R5 [A] | Un lot déjà en réception définitive ne bloque plus la réception provisoire du contrat. |
| R6 [R] | La clôture suit la réception définitive du contrat. |
| R7 [D] | Les dates se suivent et ne peuvent pas être futures. Une étape faite ne s'annule pas. |

La garantie se compte en **jours**, comme dans l'écran du contrat. Un libellé de l'ancienne application parle de mois (N39).

## Interventions

Elles se saisissent entre la réception provisoire et la réception définitive du lot **[D]**. Chacune a ses fiches, où l'intervenant se saisit **[A]** : l'ancien code y écrivait un nom fixe.

## Décompte

Il est calculé à chaque lecture, phase par phase, au millime, avenants compris.

| Ligne | Calcul |
|---|---|
| Retenue de garantie | taux × TTC [R], déduite une seule fois [A] |
| Retenue à la source, TVA | taux × TVA [R] |
| Retenue à la source, impôt | taux × (TTC moins retenue de garantie) [R] |
| Pénalité | jours de retard × taux pour mille × TTC **de la phase**, plafonnée [D] (Q21) |
| Solde du décompte | net, moins les avances et les acomptes [R] |
| Reste après factures | solde, moins les factures déjà établies [D] (N41) |

- Un retard n'est plus compensé par l'avance d'une autre phase (Q22).
- Seules les avances « Accordée » sont déduites **[D]**. Avant : la première avance du lot, quel que soit son état.
- Le décompte est dit « définitif » après la réception définitive du contrat.

**Taux à renseigner.** Ils sont dans Paramétrage, Règles de gestion. Tant qu'un seul manque, le décompte n'est pas calculé et l'écran nomme les taux absents (Q23). L'ancien code les lisait par leur position ; cette requête donne les anciennes valeurs, à relire avant de les recopier :

```sql
SELECT n - 1 AS position_ancien_code, variablesLibelle, variablesValeur
FROM (SELECT ROW_NUMBER() OVER (ORDER BY variablesId) AS n, v.* FROM variablestemplate v) t
WHERE n - 1 IN (6, 7, 10, 11);
```

| Position | Paramètre |
|---|---|
| 6 | `retenue_source_tva_pourcentage` |
| 7 | `retenue_source_impot_pourcentage` |
| 10 | `penalite_retard_jour_pour_mille` |
| 11 | `penalite_retard_plafond_pourcentage` |
| aucune | `retenue_garantie_pourcentage` : à fournir |

## Droits

Lecture : administrateur, gestionnaire des contrats, suivi, financier, lecteur, dans leur périmètre. Écriture : administrateur et suivi. Rien ne s'écrit sur un contrat résilié.

## Vérifications du 25/12/2026

- Backend : 7 tests unitaires et de modularité, 57 tests d'intégration sur MySQL 8.4.
- Frontend : 51 tests et compilation de production.
- Parcours Playwright sur de vrais serveurs avec Alfresco 26.1 : réceptions des deux lots, document du procès-verbal, intervention et sa fiche, réception après garantie, dérogation motivée, décompte avec 20 jours de retard, clôture, lecture seule, mobile.

## À faire en recette

1. Sauvegarder la base, puis exécuter `007_cloture.sql`.
2. Renseigner les cinq taux et la table des statuts d'intervention.
3. Comparer un décompte avec un dossier réel : les corrections changent les montants.
4. Lister les écarts des lots hérités, sans rien recalculer (Q25) :

```sql
SELECT l.lotReference, l.lotCode, l.lotMontantTTCMarcheAttribue AS montant_lot, SUM(p.phaseMontantTTCMarcheAttribue) AS total_phases
FROM lot l JOIN phase p ON p.lotReference = l.lotReference
WHERE l.marcheReference IS NOT NULL GROUP BY l.lotReference, l.lotCode, l.lotMontantTTCMarcheAttribue
HAVING ABS(montant_lot - total_phases) > 0.001 * total_phases;
```
