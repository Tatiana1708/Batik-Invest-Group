# Batik Invest Group

Application web pour **Batik Invest Group** (Douala, Cameroun) : site public présentant les prestations (électricité, sanitaire, jardinage, peinture), la vente et la location de véhicules, et le dépôt de demandes ; plus un back-office pour gérer les demandes, les véhicules, les offres et les utilisateurs.

## Stack

- **Backend** : Spring Boot 3.3.5 (Java 21), Spring Security + JWT, Spring Data JPA, Flyway, PostgreSQL (H2 en tests).
- **Frontend** : Next.js 15 (React 19, App Router, TypeScript, Tailwind CSS 4).
- **Base de données** : PostgreSQL 16 (via Docker Compose).

## Structure

```
.
├── backend/          # API Spring Boot (port 8083 par défaut)
├── frontend/         # Application Next.js (port 3000)
├── docker-compose.yml # Service PostgreSQL
└── README.md
```

## Prérequis

- Java 21
- Maven 3.9+
- Node.js 20+ (et npm)
- Docker (pour PostgreSQL)

## Démarrage

### 1. Base de données

```bash
docker compose up -d db
```

PostgreSQL écoute sur `localhost:5400` par défaut (`batik_invest` / `batik` / `batik`), surchargeable via `POSTGRES_PORT`, `POSTGRES_DB`, `POSTGRES_USER`, `POSTGRES_PASSWORD`.

### 2. Backend (profil dev)

Le profil `dev` charge un jeu de données de démonstration au démarrage si la base est vide.

```bash
cd backend
mvn -q compile
mvn -q spring-boot:run -Dspring-boot.run.profiles=dev
```

L'API est disponible sur `http://127.0.0.1:8083`. Vérifier : `GET /api/public/services`.

> `mvn spring-boot:run` ne recompile pas toujours : lancer `mvn -q compile` avant de relancer après un changement Java.

### 3. Frontend

```bash
cd frontend
npm install
npm run dev
```

L'application est disponible sur `http://localhost:3000`. L'URL de l'API est configurable via `NEXT_PUBLIC_API_URL` (défaut `http://127.0.0.1:8083`).

## Configuration

Variables d'environnement principales (voir `backend/src/main/resources/application.yml`) :

| Variable | Défaut | Description |
|---|---|---|
| `SERVER_PORT` | `8083` | Port du backend |
| `DB_URL` | `jdbc:postgresql://localhost:5400/batik_invest` | URL JDBC |
| `DB_USERNAME` | `postgres` | Utilisateur DB |
| `DB_PASSWORD` | *(vide)* | Mot de passe DB |
| `CORS_ORIGINS` | `http://localhost:3000,http://127.0.0.1:3000` | Origines CORS autorisées |
| `JWT_SECRET` | *(dev)* | Secret JWT (à changer en prod) |
| `JWT_TTL_MINUTES` | `480` | Durée de vie du token |
| `SEED_ENABLED` | `false` (`true` en profil dev) | Charge les données de démonstration |
| `ATTACHMENTS_DIR` | `./storage/attachments` | Dossier des pièces jointes |
| `SLA_HOURS` | `24` | Délai de première réponse |

En profil dev, `DB_*` doit correspondre à la base du compose (`localhost:5400`, `batik` / `batik`).

## Comptes de démonstration (profil dev)

- Direction / Admin : `direction@batikinvest.cm` et `admin@batikinvest.cm` — mot de passe `BatikAdmin2026!`
- Agents : `service@`, `ventes@`, `location@`, `contenu@batikinvest.cm` — mot de passe `BatikAgent2026!`

## Tests

```bash
cd backend && mvn -B test
```

Les tests utilisent H2 en mode PostgreSQL (seed désactivé).

## Stockage

Les pièces jointes sont écrites dans `backend/storage/attachments/` (ignoré par git). Le schéma est géré par Flyway (`backend/src/main/resources/db/migration`), Hibernate est en `ddl-auto: validate`.

> **Note — migration `V2` retirée.** Les fiches de prestations sont désormais maintenues depuis le back-office (`PUT /api/admin/services`) et la migration `V2__update_service_offers_copy.sql` a été supprimée du dépôt. Sur une base où elle a déjà été appliquée (recette, production), il faut supprimer sa ligne dans `flyway_schema_history`, sinon Flyway bloque au démarrage (« Detected applied migration not resolved locally ») :
>
> ```sql
> delete from flyway_schema_history where version = '2';
> ```
>
> Cette suppression ne touche pas aux données : le contenu des fiches reste en base.
