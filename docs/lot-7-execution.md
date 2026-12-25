# Lot 7 : exécution

Légende : **[R]** règle conservée, **[A]** anomalie corrigée, **[D]** décision de mise en œuvre à confirmer.

**Testé sur la base provisoire** (`db/provisoire`), pas sur les données de GMP. Script à passer : `db/scripts/005_execution.sql` (une nouvelle table, retour arrière fourni).

## Phases

| N° | Règle |
|---|---|
| X1 [R] | Une phase commence par un ordre de service de début, une fois la caution définitive du contrat constituée : taux de l'appel d'offres, appliqué au montant TTC. |
| X2 [A] | La date saisie est respectée. L'ancienne application la remplaçait par celle du jour. |
| X3 [R] | Une fiche de suivi exige cet ordre de service. La première met la phase, le lot et le contrat « en cours ». |
| X4 [A] | Elle ne fait plus reculer un lot ou un contrat déjà plus avancé. |
| X5 [R] | La finalisation porte l'avancement à 100 %. Une réserve non levée affiche un avertissement, sans bloquer. |
| X6 [D] | Une phase sans ordre de service de début ne se finalise pas : sa durée réelle serait inconnue. |
| X7 [R] | La validation suit la finalisation. Elle crée le procès-verbal `PV_<code>` et l'ordre de service de fin. |
| X8 [R] | Durée réelle : de la date de début à la fin des travaux, moins les jours d'interruption saisis à la validation. |
| X9 [A] | Le lot avance quand toutes ses phases ont **au moins** atteint l'état, et le contrat de même. Avant, des phases finalisées et validées mélangées bloquaient le lot. |
| X10 [D] | La durée prévue se saisit dans « Avancement et durée ». L'ancienne application la lisait sans jamais la remplir (N30). |

L'écart enregistré garde le sens de l'ancienne application : durée prévue moins durée réelle, donc négatif en cas de retard. Le lot 9 s'en sert pour les pénalités.

## Avenants

| N° | Règle |
|---|---|
| V1 [D] | Un contrat peut avoir plusieurs avenants, numérotés (Q20). |
| V2 [D] | Leur total est plafonné au taux de l'appel d'offres, appliqué au montant HT **initial du contrat** (Q19). Avant : chaque avenant séparément, sur le coût estimé de l'appel d'offres. |
| V3 [R] | Un avenant est un lot du contrat avec une seule phase, suivie comme les autres. |
| V4 [R] | Il se corrige ou se supprime tant que son exécution n'a pas commencé. |
| V5 [A] | Il n'apparaît plus parmi les lots de l'appel d'offres et ne change pas le montant initial du contrat. |

Les documents se joignent à l'ordre de service, à la fiche de suivi, au procès-verbal et à l'avenant.

## Droits

Lecture : administrateur, gestionnaire des contrats, suivi, financier, lecteur, dans leur périmètre. Phases : administrateur et suivi. Avenants : administrateur et gestionnaire des contrats. Rien ne s'écrit sur un contrat résilié.

## Vérifications du 25/12/2026

- Backend : 4 tests unitaires et de modularité, 48 tests d'intégration sur MySQL 8.4.
- Frontend : 49 tests et compilation de production.
- Parcours Playwright sur de vrais serveurs avec Alfresco 26.1 : caution manquante, ordre de service et son document, fiche avec réserve, finalisation, validation avec 20 jours de retard, deux avenants et plafond, lecture seule, mobile. La caution a été insérée en base, car son écran arrive au lot 8.

## À faire en recette

1. Sauvegarder la base, puis exécuter `005_execution.sql`.
2. Contrôler les phases sans durée prévue : `SELECT COUNT(*) FROM phase WHERE phaseDureeExecution IS NULL`.
3. Suivre une phase d'un contrat fictif jusqu'à sa validation.
