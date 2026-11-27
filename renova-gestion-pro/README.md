# RENOVA GESTION PRO

Application de gestion intégrée pour RENOVA (peinture, étanchéité, résine époxy, CNC/laser), conforme au cahier des charges fonctionnel : backend API « smart » en Java 21 / Spring Boot 3 et frontend Next.js.

## Architecture

```
renova-gestion-pro/
├── backend/    API REST Spring Boot 3.3 (Web, Data JPA, Bean Validation, Security/JWT, PostgreSQL, OpenPDF)
└── frontend/   Next.js 15 (App Router) + Tailwind CSS 4, interface française
```

- Backend : `http://127.0.0.1:8082`, package `cm.renova.gestion`
- Frontend : `http://127.0.0.1:3002`
- Base : PostgreSQL `renova_gestion_app` (conteneur Docker `renova-gestion-db`, port hôte `5433`)

## Démarrage

### 1. Base de données

```bash
docker run -d --name renova-gestion-db \
  -e POSTGRES_USER=postgres -e POSTGRES_PASSWORD=postgres \
  -p 5433:5432 postgres:16-alpine

docker exec renova-gestion-db psql -U postgres -c "CREATE DATABASE renova_gestion_app;"
```

Le schéma est créé par Hibernate (`ddl-auto: update`). Pour une base neuve, le `DataSeeder` insère un jeu de démonstration et ne s'exécute que si aucun utilisateur n'existe.

### 2. Backend

```bash
cd backend
mvn spring-boot:run
```

Variables utiles (ou `application.yml`) : `SPRING_DATASOURCE_URL`, `SPRING_DATASOURCE_USERNAME`, `SPRING_DATASOURCE_PASSWORD`, `APP_JWT_SECRET`.

### 3. Frontend

```bash
cd frontend
npm install
npm run dev        # http://127.0.0.1:3002
```

Si l'API n'est pas sur `http://127.0.0.1:8082`, créer `frontend/.env.local` avec `NEXT_PUBLIC_API_URL=http://hote:port`.

## Comptes de démonstration

Mot de passe commun : `Renova2026!`

| Identifiant | Rôle |
|---|---|
| `admin` | Administrateur |
| `direction` | Direction |
| `commercial` | Commercial |
| `comptable` | Comptable |
| `chantier` | Chef de chantier |
| `atelier` | Atelier |
| `rh` | Ressources humaines |
| `employe` | Employé |

## Modules livrés

| Module | Écrans / API |
|---|---|
| Administration & sécurité | `/parametres` : société, comptes, rôles, journal d'audit ; JWT + permissions serveur |
| Stock & showroom | `/stock` : articles, niveaux, entrées/sorties/ajustements, inventaire |
| Documents | `/documents` : devis, factures, reçus, bons de commande, PDF, encaissement, réception |
| Clients & fournisseurs | `/tiers` : fiches, encours, historique documentaire |
| Chantiers | `/chantiers` : budget, coûts réels, avancement, affectations |
| Trésorerie | `/tresorerie` : comptes, recettes/dépenses, transferts, relevés, rapprochement |
| Prestations & production | `/atelier` : interventions (peinture, étanchéité, résine, CNC, laser), consommations, file CNC |
| Formation | `/formation` : catalogue, sessions, inscriptions, présence, certificats |
| Personnel & paie | `/rh` : employés, avances, bulletins |
| Pilotage | `/dashboard` : ventes, créances, trésorerie, stock, chantiers, production |

## Règles métier implémentées

- Un brouillon est libre ; **un document émis n'est jamais supprimé** : seuls les brouillons peuvent l'être, l'annulation est tracée avec motif.
- Numérotation unique par type et par année, attribuée **à l'émission** (`DEV-2026-0001`, `FAC-…`, `REC-…`, `BC-…`), sans réutilisation.
- Un document émis ne génère **qu'un seul** effet de stock ou de trésorerie (garde `stockApplied`, `treasuryApplied`).
- Le solde de stock est **la somme signée des mouvements** ; l'inventaire crée un ajustement d'écart.
- Le solde de trésorerie = solde initial + recettes − dépenses + transferts nets ; un transfert crée une sortie et une entrée liées.
- Un encaissement crée un reçu numéroté et une écriture de trésorerie dans la même transaction ; le surpaiement est refusé.
- Une intervention validée déduit le stock une seule fois et fige le coût matières.
- Permissions **refusées par défaut** (matrice par module et par rôle côté serveur), navigation frontend filtrée.
- Journal d'audit pour les opérations sensibles (émission, annulation, paiement, réception, validation, utilisateurs).

## Points à valider avec le comptable

- Taux et assiette de TVA (le taux par défaut est paramétrable ; TVA désactivée par défaut dans les paramètres de démonstration).
- Règles de paie : cotisations sociales, impôt, indemnités. Le bulletin ne déduit que les avances non réglées et les retenues saisies manuellement.
- Plan comptable et états SYSCOHADA : l'application trace les mouvements, elle n'émet pas encore d'états comptables normalisés.
- Politique d'avoir : une facture déjà réglée ne peut pas être annulée ; l'avoir reste à modéliser.

## Limites connues

- Schéma géré par `ddl-auto: update` (pas de Flyway) : à migrer vers des migrations versionnées avant production.
- Pas de tests automatisés dans ce livrable ; validation par compilation, démarrage et parcours API de bout en bout.
- JWT stocké côté client (localStorage) : à remplacer par des cookies `HttpOnly` si le déploiement l'exige.
