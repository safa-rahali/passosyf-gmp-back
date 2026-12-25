# Lot 8 : facturation

Légende : **[R]** règle conservée, **[A]** anomalie corrigée, **[D]** décision de mise en œuvre à confirmer.

**Testé sur la base provisoire** (`db/provisoire`), pas sur les données de GMP. Script à passer : `db/scripts/006_facturation.sql` (trois nouvelles tables de montants exacts, retour arrière fourni).

## Cautions

| N° | Règle |
|---|---|
| C1 [R] | La caution du contrat est plafonnée au taux de l'appel d'offres, appliqué au montant TTC initial. Elle se modifie jusqu'au premier ordre de service. |
| C2 [A] | La caution d'avance est plafonnée **par lot**. Avant, le cumul portait sur tout le contrat. |
| C3 [R] | Le cumul des cautions d'avenant est plafonné au taux, appliqué au montant TTC initial du contrat (N36). Elles se saisissent avant l'exécution de l'avenant. |
| C4 [D] | On saisit le montant, le pourcentage est calculé. |

## Avances

| N° | Règle |
|---|---|
| A1 [R] | Une avance s'ajoute tant que le contrat est « Signé ». |
| A2 [A] | Le plafond s'applique au cumul par lot (Q17). Avant, seule la dernière avance comptait. |
| A3 [A] | Le HT et le TTC sont la même part du HT et du TTC du lot (Q18). Avant, la TVA était ajoutée à un montant déjà TTC. |

## Acomptes et factures

| N° | Règle |
|---|---|
| F1 [R] | Un acompte porte sur une phase commencée, dans la limite de son avancement moins les acomptes précédents. |
| F2 [A] | Une facture porte sur des phases **validées**, une seule fois, à 100 %. Avant, une phase validée débloquait tout le lot. |
| F3 [D] | Les acomptes déjà facturés sont déduits du montant à payer (N35). |
| F4 [D] | Un acompte ou une facture ne concerne qu'un lot. |
| F5 [R] | Seul un « Projet » se supprime. |
| F6 [A] | Supprimer un acompte ne retire que sa part. Avant, tous les acomptes de la phase revenaient à zéro. |
| F7 [D] | Un acompte déjà déduit d'une facture ne se supprime plus. |

L'avance n'est pas récupérée sur les factures : l'ancienne application ne le faisait pas (N34).

Les documents se joignent à chaque caution, avance, acompte et facture.

## Droits

Lecture : administrateur, financier, lecteur, dans leur périmètre. Écriture : administrateur et financier. Rien ne s'écrit sur un contrat résilié.

## Vérifications du 25/12/2026

- Backend : 4 tests unitaires et de modularité, 53 tests d'intégration sur MySQL 8.4.
- Frontend : 49 tests et compilation de production.
- Parcours Playwright sur de vrais serveurs avec Alfresco 26.1 : trois types de caution et un plafond refusé, avance, ordre de service débloqué par la caution, acompte de 30 %, facture avec acompte déduit, suppression refusée, approbation, lecture seule, mobile.

## À faire en recette

1. Sauvegarder la base, puis exécuter `006_facturation.sql`.
2. Comparer les libellés des états de facture et d'avance avec ceux de l'écran (N37).
3. Établir un acompte puis une facture sur un contrat fictif.
