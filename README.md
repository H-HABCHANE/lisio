# LISIO

**LISIO** est un site de cours et d'exercices de mathématiques, du primaire au lycée, construit comme un service
de production : Java 25, Spring Boot 4, pages rendues côté serveur avec Thymeleaf, tests automatisés, puis
conteneurisation, CI/CD, supervision et un service de recommandation par machine learning.

## Choix d'architecture

- **Rendu côté serveur (Thymeleaf)** plutôt qu'une application JavaScript séparée : un site éducatif vit de son
  contenu ; les pages arrivent complètes dans le navigateur (référencement, chargement rapide) et il n'y a qu'une
  application à déployer. L'interactivité (quiz) viendra de htmx, sans framework JavaScript.
- **Bibliothèques front gérées par Maven** (webjars) : Bootstrap a une version fixée dans `pom.xml`, est servi par
  l'application elle-même et reste visible des outils d'analyse de dépendances.
- **Une exception, l'espace enseignant** (`interface/`) : rédiger des leçons demande un formulaire riche, sans besoin de
  référencement. C'est une application Angular 22 qui passe par l'API REST ; le site public n'en dépend pas.
- **Le machine learning dans un service séparé**, ajouté quand des données existent ; le site doit toujours
  fonctionner sans lui.

## Lancer en local

Prérequis : un JDK 25. Maven n'est pas nécessaire : le Maven Wrapper (`./mvnw`) télécharge la version fixée.

```bash
./mvnw test              # compiler et lancer les tests
./mvnw spring-boot:run   # puis http://localhost:8080 et http://localhost:8080/actuator/health
```

## Espace enseignant et API REST

```
 navigateur ──► /             pages Thymeleaf (public)
            ──► /enseignant/  Angular 22 ──► /api/... Spring Boot ──► PostgreSQL
```

- **Lecture libre, écriture réservée** au compte `enseignant`. Sans `ENSEIGNANT_MOT_DE_PASSE`, ce compte n'existe pas et
  personne ne peut écrire. Le mot de passe reste en mémoire dans la page, jamais dans le navigateur.
- **Les erreurs sont expliquées** : une formule LaTeX mal fermée est refusée avec sa raison, et la saisie n'est pas perdue.
- Documentation OpenAPI : `/v3/api-docs`.

```bash
cp .env.exemple .env && docker compose up -d   # choisir les mots de passe dans .env
./mvnw spring-boot:run
cd interface && npm ci && npx ng serve         # http://localhost:4200/enseignant/ (Node 22.22.3 ou 24.15 au minimum)
```

L'interface a été écrite en Angular 21 puis passée en version 22 : ce qui a changé est noté dans
[`docs/ANGULAR_22.md`](docs/ANGULAR_22.md).

## Un agent local qui écrit des tests Java

[`agent-tests/`](agent-tests/README.md) : un petit modèle de langage, sur le PC du développeur, écrit des tests JUnit, les
compile, les lance dans un conteneur isolé et se corrige. Ses tests sont ensuite notés : combien d'erreurs ajoutées exprès
dans le code détectent-ils ? Sur 4 classes : 36 tests justes sur 51, mais 22 % des erreurs détectées seulement. Le contrôle
compte donc plus que le modèle. L'agent ne modifie jamais le dépôt, un développeur relit.

## Livraison

`docker build -t lisio .` construit une seule image (interface comprise), sans compilateur ni droits d'administration.
À chaque envoi, GitHub Actions lance les tests Java, Angular et de l'agent, construit l'image, l'essaie comme un
client ([`scripts/essai_image.sh`](scripts/essai_image.sh)), puis bloque toute faille critique corrigeable (Trivy).

## Avancement

- [x] Squelette Spring Boot, page d'accueil Thymeleaf + Bootstrap, tests (contexte complet et tranche web)
- [x] Données : PostgreSQL, migrations Flyway, cours et leçons, tests avec Testcontainers
- [x] Espace enseignant : API REST, Angular 22
- [ ] Élèves et exercices : Spring Security, exercices corrigés avec htmx, formules affichées avec KaTeX,
  journal des événements (données minimales et pseudonymisées : les élèves sont mineurs)
- [x] Docker, CI GitHub Actions (tests, image testée, scan de sécurité)
- [ ] Publication de l'image
- [ ] Supervision : Actuator, Prometheus, Grafana
- [ ] Service de recommandation de l'exercice suivant (MLOps) : données versionnées, MLflow, porte qualité, surveillance de la dérive
