# Rapport Technique – Code 212 : Du dépôt Git au Product Label

**Établissement :** ENSA Marrakech  
**Module :** Qualité Logicielle / Ingénierie Logicielle  
**Responsable :** Walid BOUARIFI  
**Filière :** Génie Informatique – 3ème année cycle ingénieur  

---

## 1. Présentation du projet

Le projet **Code 212 – Du dépôt Git au Product Label** met en œuvre une chaîne DevOps complète autour d'un service Java de réservation de matériel. L'objectif est de tracer chaque version depuis son commit Git jusqu'à l'attribution d'un **Product Label**, en passant par les tests, la conteneurisation, le déploiement et la mesure des métriques de livraison.

### Service de base (kit fourni)

Le service gère un catalogue de 3 matériels (CAM-01, VR-01, 3D-01) et expose 3 routes HTTP :

| Route | Description |
|-------|-------------|
| `GET /health` | Retourne `ok` – point de contrôle |
| `GET /materiels` | Liste le catalogue |
| `GET /reservations` | Liste les réservations actives |

---

## 2. Architecture et workflow général

### Scénario V1 / V2 / V3

```
V1 (abc123) → VERIFYING → tests échouent → TO_FIX
V2 (def456) → VERIFYING → tests passent → VERIFIED → DEPLOYING → READY → Product Label ✅
V3 (ghi789) → DEPLOYING → échec déploiement → DEPLOY_FAILED
```

### Cycle de vie d'une soumission

```
Git commit
    │
    ▼
Jenkins Pipeline
    ├── mvn clean verify (Surefire + Failsafe + JaCoCo)
    ├── Pact consumer test → génère contrat
    ├── Pact provider verification → vérifie contrat
    ├── docker build + push → récupère digest
    ├── CycloneDX → génère SBOM
    ├── Attestation de provenance (SHA + build + digest)
    └── Approbation manuelle
            │
            ▼
        Mise à jour manifeste k8s (image@digest)
            │
            ▼
        Argo CD synchronise → déploiement
            │
            ▼
        Vérification /health + digest
            │
            ▼
        Product Label attribué (V2 uniquement)
```

---

## 3. Prérequis techniques utilisés

| Outil | Version | Rôle |
|-------|---------|------|
| Java | 17 (cible) / 25 (runtime local) | Langage |
| Maven | 3.9.14 | Build |
| JUnit 5 | 5.11.4 | Tests unitaires |
| Testcontainers | 1.20.4 | PostgreSQL éphémère |
| Flyway | 10.20.1 | Migrations SQL |
| PostgreSQL | 16-alpine | Base de données |
| Pact JVM | 4.6.16 | Tests de contrat |
| JaCoCo | 0.8.13 | Couverture de code |
| CycloneDX | 2.9.1 | SBOM |
| Docker | 29.4.2 | Conteneurisation |
| Python | 3.13 | Scripts DORA |
| Jenkins | 2.440+ | CI/CD |
| Kubernetes | 1.28+ | Orchestration (optionnel) |
| Argo CD | 2.x | GitOps (optionnel) |

---

## 4. Chantier 01 – Persister et tester avec PostgreSQL

### Modifications effectuées

- Ajout de `BuildStatus` (enum : VERIFYING, VERIFIED, TO_FIX, DEPLOYING, READY, DEPLOY_FAILED)
- Ajout de `BuildSubmission` (record Java avec SHA, statut, build, digest)
- Création de `SubmissionRepository` (JDBC pur, sans ORM)
- Migration Flyway V1 : table `build_submissions` avec contrainte UNIQUE (project, revision)
- Migration Flyway V2 : table `product_labels`
- 10 tests d'intégration Testcontainers couvrant V1, V2, V3, unicité, digest, répétition
- Migration défectueuse V3 (SQL invalide) pour démontrer le blocage CI

### Résultats attendus

| Test | Statut attendu |
|------|---------------|
| `SubmissionRepositoryIT` (10 tests) | ✅ VERT |
| `BrokenMigrationIT` | ❌ ROUGE (démonstration) |
| `ServiceReservationsTest` (11 tests) | ✅ VERT |

### Captures requises

- `ch01-rapport-rouge.png` : rapport Surefire avec BrokenMigrationIT en échec
- `ch01-rapport-vert.png` : rapport Surefire avec tous les tests verts

---

## 5. Chantier 02 – Vérifier le contrat du résultat de build

### Modifications effectuées

- `BuildResultProvider` : fournisseur HTTP minimal (GET /build-result)
- `BuildResultConsumerPactTest` : génère le contrat V4 Pact (commit, buildNumber, passed)
- `BuildResultProviderPactIT` : vérifie le contrat côté fournisseur
- `BuildResultProviderBrokenPactIT` : démonstration rouge (champ commit absent)
- Contrat généré : `contracts/PromotionService-BuildResultProvider.json`

### Résultats obtenus

- Contrat Pact généré : ✅ `PromotionService-BuildResultProvider.json`
- Vérification fournisseur (complet) : ✅ VERT
- Vérification fournisseur (commit absent) : ❌ ROUGE (démonstration)

### Captures requises

- `ch02-pact-vert.png` : vérification fournisseur réussie
- `ch02-pact-rouge.png` : vérification échouée (commit absent)

---

## 6. Chantier 03 – Contrôler la provenance de l'image

### Modifications effectuées

- `Dockerfile` multi-stage (build Alpine + runtime JRE Alpine)
- Labels OCI : `org.opencontainers.image.revision` (SHA Git), `version` (build number)
- `scripts/build-image.sh` : build + push + digest + attestation JSON
- `scripts/verify-digest.sh` : vérification digest avant promotion
- Plugin CycloneDX dans `pom.xml` : génère `target/sbom.json` au format JSON

### Attestation de provenance (format)

```json
{
  "schemaVersion": "1.0",
  "project": "code212-reservations",
  "gitSha": "def456",
  "buildNumber": "2",
  "imageRef": "localhost:5000/code212/reservations:2",
  "dockerDigest": "sha256:...",
  "builtAt": "2025-01-15T09:09:00Z",
  "builder": "Jenkins"
}
```

### Captures requises

- `ch03-digest.png` : digest de l'image publiée
- `ch03-sbom.png` : extrait du SBOM CycloneDX
- `ch03-provenance.png` : fichier d'attestation
- `ch03-refus-digest.png` : refus d'une image avec digest différent

---

## 7. Chantier 04 – Déployer et restaurer avec GitOps

### Modifications effectuées

- `k8s/deployment.yaml` : image référencée par digest, sondes /health
- `k8s/service.yaml` : ClusterIP port 80→8080
- `k8s/namespace-secret.yaml` : namespace code212 + secret DB
- `argocd/application.yaml` : synchronisation automatique depuis main
- `scripts/gitops-rollback.sh` : restauration du digest précédent

### Mode sans cluster (autorisé par l'énoncé)

En l'absence de cluster Kubernetes, les manifestes sont préparés et les différences entre révisions sont documentées via `git diff`.

### Captures requises

- `ch04-revision1.png` : manifeste avec digest V2
- `ch04-revision2.png` : manifeste après rollback (digest V1)
- `ch04-argocd.png` : synchronisation Argo CD (si disponible)

---

## 8. Chantier 05 – Bloquer une version dégradée

### Approche retenue

Comparaison locale de deux conteneurs sous charge identique :
- Version stable : port 8081, latence normale
- Version dégradée : port 8082, latence simulée 3000ms

### Seuil retenu

- Métrique : latence p95 de `GET /health`
- Seuil : **1000ms**
- Durée d'observation : 50 requêtes par version
- Décision : si p95 > 1000ms → version bloquée

### Captures requises

- `ch05-mesures-stable.png` : latences version stable
- `ch05-mesures-degradee.png` : latences version dégradée
- `ch05-decision.png` : décision de blocage

---

## 9. Chantier 06 – Métriques DORA

### Résultats obtenus (exécution locale validée)

| Version | Révision | Build | Lead Time | Statut |
|---------|----------|-------|-----------|--------|
| V1 | abc123 | #1 | N/A (TO_FIX) | Exclu |
| V2 | def456 | #2 | **13 minutes** | READY ✅ |
| V3 | ghi789 | #3 | N/A (DEPLOY_FAILED) | Exclu |

- V2 = 13 minutes commit→recette : **conforme à l'exemple de l'énoncé** ✅
- V1 exclue du calcul (statut TO_FIX, pas de déploiement)

### Captures requises

- `ch06-dora-output.png` : sortie du script `dora_metrics.py`
- `ch06-csv.png` : fichier `pipeline-events.csv`

---

## 10. Synthèse V1 / V2 / V3

| Version | SHA | Build | Statut final | Product Label | Lead Time |
|---------|-----|-------|-------------|---------------|-----------|
| V1 | abc123 | #1 | TO_FIX | ❌ Non | N/A |
| V2 | def456 | #2 | READY | ✅ **Oui** | 13 min |
| V3 | ghi789 | #3 | DEPLOY_FAILED | ❌ Non | N/A |

Le **Product Label** est attribué uniquement à V2, lié au SHA `def456` et au digest Docker approuvé.

---

## 11. Difficultés rencontrées et solutions

| Difficulté | Solution |
|-----------|----------|
| JaCoCo 0.8.12 incompatible Java 25 (class file version 69) | Mise à jour vers JaCoCo 0.8.13 |
| Pact 4.6.x exige signature `V4Pact` avec `PactBuilder` | Réécriture du test consommateur avec l'API V4 |
| Testcontainers ne trouve pas Docker Desktop sur Windows | Configuration `testcontainers.properties` + démarrage Docker Desktop |
| Caractères Unicode dans script Python sur Windows (cp1252) | Remplacement `→` par `->` |

---

## 12. Conclusion

Le projet implémente une chaîne DevOps complète couvrant les 6 chantiers demandés. Les points clés sont :

1. **Traçabilité** : chaque version est identifiée par son SHA Git, son numéro de build et son digest Docker
2. **Qualité** : tests unitaires (11), tests d'intégration Testcontainers (10), tests de contrat Pact (3)
3. **Sécurité** : pas de secrets dans Git, image référencée par digest, attestation de provenance
4. **Reproductibilité** : migrations Flyway versionnées, scripts idempotents, métriques DORA calculables
5. **Observabilité** : JaCoCo, Prometheus, métriques DORA exportées en CSV
