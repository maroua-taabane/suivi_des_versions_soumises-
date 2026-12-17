# Code 212 – Du dépôt Git au Product Label

Projet universitaire – ENSA Marrakech · Génie Informatique · Qualité Logicielle

## Prérequis

| Outil | Version minimale |
|-------|-----------------|
| JDK | 17 |
| Maven | 3.9 |
| Docker | 24 |
| Python | 3.10 |
| Jenkins | 2.440 |
| kubectl | 1.28 (optionnel) |

## Démarrage rapide

```sh
# 1. Build + tests unitaires + tests d'intégration (Testcontainers)
mvn -B clean verify

# 2. Lancer l'application
java -jar target/reservations-1.0.0.jar 8080

# 3. Vérifier les routes
curl http://127.0.0.1:8080/health
curl http://127.0.0.1:8080/materiels
curl http://127.0.0.1:8080/reservations

# 4. Métriques DORA
python scripts/dora_metrics.py reports/pipeline-events.csv
```

## Structure du projet

```
├── src/main/java/ma/uca/code212/
│   ├── Application.java          # Serveur HTTP (routes /health, /materiels, /reservations)
│   ├── Reservation.java          # Modèle de réservation
│   ├── ServiceReservations.java  # Service métier
│   ├── model/
│   │   ├── BuildStatus.java      # Enum des statuts (VERIFYING → READY)
│   │   └── BuildSubmission.java  # Modèle de soumission de build
│   ├── repository/
│   │   └── SubmissionRepository.java  # JDBC + PostgreSQL
│   └── http/
│       └── BuildResultProvider.java   # Fournisseur HTTP pour tests Pact
├── src/main/resources/db/migration/
│   ├── V1__create_build_submissions.sql
│   └── V2__create_product_labels.sql
├── src/test/java/ma/uca/code212/
│   ├── ServiceReservationsTest.java   # Tests unitaires (kit original + listerParMateriel)
│   ├── ch01/
│   │   ├── SubmissionRepositoryIT.java  # Tests Testcontainers (scénario V1/V2/V3)
│   │   ├── BrokenMigrationIT.java       # Démo migration défectueuse
│   │   └── TestDatabase.java
│   └── ch02/
│       ├── BuildResultConsumerPactTest.java  # Pact consommateur
│       └── BuildResultProviderPactIT.java    # Pact fournisseur
├── contracts/                    # Contrats Pact générés
├── docker/docker-compose.yml     # Stable vs dégradée + Prometheus
├── k8s/                          # Manifestes Kubernetes
├── argocd/application.yaml       # Application Argo CD
├── monitoring/prometheus.yml     # Configuration Prometheus
├── scripts/
│   ├── build-image.sh            # Build Docker + provenance
│   ├── verify-digest.sh          # Vérification digest avant promotion
│   ├── gitops-rollback.sh        # Rollback GitOps
│   ├── measure-latency.sh        # Comparaison stable vs dégradée
│   └── dora_metrics.py           # Calcul métriques DORA
├── reports/pipeline-events.csv   # Événements de pipeline (V1/V2/V3)
├── Dockerfile                    # Multi-stage build
├── Jenkinsfile                   # Pipeline CI/CD complet
└── pom.xml                       # Maven avec Flyway, Testcontainers, Pact, JaCoCo, CycloneDX
```

## Scénario V1 / V2 / V3

| Version | SHA | Build | Statut final | Product Label |
|---------|-----|-------|-------------|---------------|
| V1 | abc123 | #1 | TO_FIX | Non |
| V2 | def456 | #2 | READY | **Oui** |
| V3 | ghi789 | #3 | DEPLOY_FAILED | Non |

## Chantiers

- **CH01** – PostgreSQL + Flyway + Testcontainers : `SubmissionRepositoryIT`
- **CH02** – Pact JVM : `BuildResultConsumerPactTest` + `BuildResultProviderPactIT`
- **CH03** – Docker multi-stage + CycloneDX SBOM + attestation de provenance
- **CH04** – Manifestes Kubernetes + Argo CD GitOps
- **CH05** – Comparaison stable/dégradée avec seuil p95 > 1000ms
- **CH06** – Métriques DORA : V2 = 13 min commit→recette (conforme à l'énoncé)
