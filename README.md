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
- **Le machine learning dans un service séparé**, ajouté quand des données existent ; le site doit toujours
  fonctionner sans lui.

## Lancer en local

Prérequis : un JDK 25. Maven n'est pas nécessaire : le Maven Wrapper (`./mvnw`) télécharge la version fixée.

```bash
./mvnw test              # compiler et lancer les tests
./mvnw spring-boot:run   # puis http://localhost:8080 et http://localhost:8080/actuator/health
```

## Avancement

- [x] Squelette Spring Boot, page d'accueil Thymeleaf + Bootstrap, tests (contexte complet et tranche web)
- [ ] Données : PostgreSQL, migrations Flyway, cours et leçons, tests avec Testcontainers
- [ ] Élèves et exercices : Spring Security, exercices corrigés avec htmx, formules affichées avec KaTeX,
  journal des événements (données minimales et pseudonymisées : les élèves sont mineurs)
- [ ] Docker, CI/CD GitHub Actions (tests, image testée, scan de sécurité, publication)
- [ ] Supervision : Actuator, Prometheus, Grafana
- [ ] Service de recommandation de l'exercice suivant (MLOps) : données versionnées, MLflow, porte qualité, surveillance de la dérive
