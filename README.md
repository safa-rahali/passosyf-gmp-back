# PASSOSYF GMP : backend

Gestion des marchés publics : API REST qui remplace l'application JSF **GMP** (appels d'offres, dépouillement, contrats, exécution, facturation, clôture).
Le front Angular se trouve dans le dépôt `passosyf-gmp-front`.

| Composant | Version |
|---|---|
| Java | 25 (LTS) |
| Spring Boot | 4.1.2 |
| Spring Modulith | 2.1.2 |
| MySQL | 8.4 LTS |
| Keycloak | 26.8.1 (realm dédié `gmp`) |
| Build | Maven 3.9 (wrapper `./mvnw`) |

- Audit de l'application héritée, questions et lots : [`docs/analyse-application-heritee.md`](docs/analyse-application-heritee.md)
- Lot 0 (socle) : [`docs/lot-0-socle.md`](docs/lot-0-socle.md)
- Lot 1 (paramétrage) : [`docs/lot-1-parametrage.md`](docs/lot-1-parametrage.md)
- Lot 2 (fournisseurs, commissions) : [`docs/lot-2-fournisseurs-commissions.md`](docs/lot-2-fournisseurs-commissions.md)
- Lot 3 (appels d'offres, documents) : [`docs/lot-3-appels-offres-documents.md`](docs/lot-3-appels-offres-documents.md)
- Lot 4 (échanges, notifications) : [`docs/lot-4-echanges-notifications.md`](docs/lot-4-echanges-notifications.md)
- Lot 5 (dépouillement) : [`docs/lot-5-depouillement.md`](docs/lot-5-depouillement.md)
- Lot 6 (contrats) : [`docs/lot-6-contrats.md`](docs/lot-6-contrats.md)
- Lot 7 (exécution) : [`docs/lot-7-execution.md`](docs/lot-7-execution.md)
- Lot 8 (facturation) : [`docs/lot-8-facturation.md`](docs/lot-8-facturation.md)
- Lot 9 (réceptions et clôture) : [`docs/lot-9-cloture.md`](docs/lot-9-cloture.md)
- Lot 10 (tableau de bord, rapports et lettres) : [`docs/lot-10-pilotage.md`](docs/lot-10-pilotage.md)
- Questions et remarques à traiter : [`docs/questions-et-remarques.md`](docs/questions-et-remarques.md)
- Recette : [`docs/deploiement-recette.md`](docs/deploiement-recette.md)

[État des lots, tests et questions ouvertes](docs/etat-des-lots.md).

**État : lots 0 à 10 développés sur une base provisoire.** Le dump de GMP est attendu : voir [`db/provisoire`](db/provisoire/README.md). Rien n'est fusionné dans `main` avant.

## Modules

| Module | Périmètre | Dépendances autorisées |
|---|---|---|
| `shared` | Sécurité, erreurs RFC 7807, journal, montants, contrôle du schéma hérité, `GET /api/v1/moi` | aucune |
| `parametrage` | Référentiels, critères des catégories de projet, paramètres | `shared` |
| `documents` | Pièces jointes, Alfresco | `shared` |
| `fournisseurs` | Fournisseurs, comptes, liste rouge | `shared`, `parametrage`, `documents` |
| `commissions` | Commissions et leurs membres | `shared`, `parametrage` |
| `appelsoffres` | Appels d'offres, lots, phases, cahiers des charges, périmètres, copie des dossiers PPM | les précédents |
| `echanges` | Clarifications, correspondances, plaintes | `appelsoffres`, `fournisseurs`, `documents` et leurs bases |
| `depouillement` | Examen des soumissions, attribution des lots | `appelsoffres`, `fournisseurs`, `commissions` et leurs bases |
| `contrats` | Contrats, résiliation, annonce de l'attribution | `depouillement`, `appelsoffres`, `fournisseurs`, `documents` et leurs bases |
| `execution` | Ordres de service, fiches de suivi, phases, avenants | `contrats`, `appelsoffres`, `documents` et leurs bases |
| `facturation` | Cautions, avances, acomptes, factures | `execution`, `contrats`, `appelsoffres`, `documents` et leurs bases |
| `cloture` | Réceptions, garantie, interventions, décompte, clôture | `facturation`, `execution`, `contrats`, `appelsoffres`, `documents` et leurs bases |
| `lettres` | Lettres d'acceptation et de relance, modèles | `contrats`, `depouillement`, `appelsoffres`, `fournisseurs`, `parametrage` |
| `pilotage` | Tableau de bord, sans table propre | `contrats`, `depouillement`, `appelsoffres`, `commissions`, `fournisseurs` |
| `notifications` | E-mails aux fournisseurs | `appelsoffres`, `echanges`, `contrats`, `lettres`, `fournisseurs` et leurs bases |

## Démarrer en local

```bash
docker compose up -d
```

```bash
SPRING_PROFILES_ACTIVE=dev ./mvnw spring-boot:run
```

- API : http://localhost:8080 (documentation : `/swagger-ui.html`) ; Keycloak : http://localhost:8180 ; Mailpit : http://localhost:8025.
- Comptes fictifs, mot de passe `Gmp!2026` : `admin.gmp`, `gestionnaire.ao.gmp`, `commission.gmp`, `gestionnaire.contrat.gmp`, `suivi.gmp`, `financier.gmp`, `lecteur.gmp`.
- Si `quay.io` est bloqué : `KEYCLOAK_IMAGE=keycloak/keycloak:26.8.1`.

## Tests

```bash
./mvnw verify
```

Docker est nécessaire (MySQL 8.4 par Testcontainers).
