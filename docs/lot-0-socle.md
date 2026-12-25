# Lot 0 : socle technique

Socle repris de PPM (branche `main`), sans fonction métier. **Lot incomplet** : la base de GMP manque.

## Base de données : dump attendu

Le fichier `gmp2021.sql` reçu le 25/12/2026 est lisible et complet, mais il contient la base de **PPM** (`gmpsppminefid2021`), pas celle de GMP :
- 90 des 110 tables utilisées par GMP en sont absentes (lots, marchés, soumissions, commissions, avances, cautions, phases…) ;
- sa table `appeloffres` a 4 colonnes et ne correspond pas à celle de GMP.

Il n'a pas été utilisé ni ajouté au dépôt. La configuration de l'ancienne application désigne la base `wwwgmpsppminefid` : c'est elle qu'il faut exporter (`mysqldump --single-transaction --routines`).

Aucune base de référence n'est reconstituée à partir du code (depuis le lot 1, une base provisoire de test est tirée du mapping : `db/provisoire`). En attendant le dump, `src/main/resources/schema/contrat-gmp.txt` liste les 110 tables et 717 colonnes citées par l'ancien mapping Hibernate. Il sert seulement à contrôler la base :
- `/actuator/health` reste `DOWN` et cite ce qui manque ;
- limites : ne sont pas relevées les propriétés sans nom de colonne explicite, ni les tables de liaison d'autres catalogues (`eventlog`, `eventgroupe`, `groupeuser`, `utilisateursgroupe`).

## Livré

| Sujet | Contenu |
|---|---|
| Sécurité | Jeton Keycloak obligatoire, rôles du realm, `GET /api/v1/moi` |
| Erreurs | RFC 7807, codes `GMP-<DOMAINE>-NNN`, aucun détail technique renvoyé |
| Schéma | `ddl-auto=validate`, contrôle de santé, script `000` et son retour arrière |
| Modules | Spring Modulith, `ModularityTest` |
| Keycloak | Realm `gmp`, thème `passosyf`, comptes fictifs, aucun compte importé |
| Frontend | Coquille PASSOSYF, menu et routes par rôle ; les écrans des lots suivants sont provisoires |

## Rôles (à confirmer, Q4)

| Rôle | Usage |
|---|---|
| `GMP_ADMIN` | Paramétrage et référentiels |
| `GMP_GESTIONNAIRE_AO` | Appels d'offres, fournisseurs, échanges |
| `GMP_COMMISSION` | Dépouillement |
| `GMP_GESTIONNAIRE_CONTRAT` | Contrats, avenants, résiliations |
| `GMP_SUIVI` | Ordres de service, suivi, réceptions |
| `GMP_FINANCIER` | Avances, cautions, factures, décomptes |
| `GMP_LECTEUR` | Consultation |

Le menu par rôle est une proposition. Le périmètre par autorité contractante sera appliqué côté serveur avec les premières données (à partir du lot 1).

## Vérifié le 25/12/2026

- Backend : 7 tests réussis, dont 4 sur MySQL 8.4 (accès sans jeton refusé, santé `DOWN` avec 110 tables manquantes, suivi des scripts).
- Frontend : 23 tests réussis, compilation de production réussie.
- Vrais serveurs (MySQL 8.4, Keycloak 26.8.1, backend, frontend) :
  - les 7 comptes se connectent et reçoivent le bon rôle ;
  - script `000` : retour arrière puis nouvelle application ;
  - parcours Playwright : connexion avec retour sur l'adresse demandée, menu filtré et accès au paramétrage refusé pour 4 rôles, déconnexion, affichage mobile sans débordement.

## Reste à faire avant la fusion dans `main`

1. Contrôler le bon dump avec `contrat-gmp.txt`.
2. Produire la base de référence anonymisée.
3. Écrire le script de conversion utf8mb4, son retour arrière et l'incrément pour la recette, puis les tester sur MySQL 8.4.
4. Brancher la base de référence dans `docker-compose.yml` et dans les tests.
