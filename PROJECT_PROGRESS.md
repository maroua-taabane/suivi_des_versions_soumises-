# PROJECT_PROGRESS.md – Code 212 Product Label

## Statut global : CH01 ✅ CH02 ✅ CH03 ✅ CH04 ⏳ CH05 ⏳ CH06 ✅

---

## Tests exécutés et validés

| Test | Résultat | Date |
|------|----------|------|
| `ServiceReservationsTest` (11 tests) | ✅ VERT | 17/12/2026 |
| `BuildResultConsumerPactTest` (2 tests) | ✅ VERT | 17/12/2026 |
| `BuildResultProviderPactIT` (1 test) | ✅ VERT | 17/12/2026 |
| `BrokenMigrationIT` (1 test) | ✅ VERT (migration V3 échoue comme attendu) | 17/12/2026 |
| `SubmissionRepositoryIT` (10 tests) | ✅ VERT | 17/12/2026 |
| `dora_metrics.py` | ✅ V2=13min | 17/12/2026 |
| **mvn clean verify** | ✅ BUILD SUCCESS (25 tests, 1 skipped) | 17/12/2026 |

---

## Chantiers

### CHANTIER 01 – PostgreSQL + Flyway ✅
- [x] `BuildStatus`, `BuildSubmission`, `SubmissionRepository`
- [x] Migrations V1 + V2 Flyway (appliquées avec succès)
- [x] Migration défectueuse V3 (bloque Flyway comme attendu)
- [x] `SubmissionRepositoryIT` 10/10 ✅
- [x] `BrokenMigrationIT` 1/1 ✅
- [x] `ServiceReservationsTest` 11/11 ✅
- [x] PostgreSQL via docker run port 5433

### CHANTIER 02 – Pact JVM ✅
- [x] `BuildResultConsumerPactTest` 2/2 ✅ (contrat généré)
- [x] `BuildResultProviderPactIT` 1/1 ✅ (contrat vérifié)
- [x] `BuildResultProviderBrokenPactIT` (@Disabled – démo manuelle)
- [x] Contrat `contracts/PromotionService-BuildResultProvider.json` ✅

### CHANTIER 03 – Docker + SBOM + Provenance ✅
- [x] Image `code212/reservations:2` construite ✅
- [x] Digest : `sha256:a70884a35a666e43fd356a1e4bfdc61d1e2205ec463c26196a7eef9d1c7b9634`
- [x] SBOM CycloneDX : `reports/sbom.json` ✅
- [x] Attestation : `reports/provenance-2.json` ✅
- [x] `reports/digest-2.txt` ✅

### CHANTIER 04 – Kubernetes + Argo CD ⏳
- [x] `k8s/deployment.yaml` mis à jour avec digest réel V2 ✅
- [x] `k8s/service.yaml`, `k8s/namespace-secret.yaml`
- [x] `argocd/application.yaml`
- [x] `scripts/gitops-rollback.sh`
- [ ] **COMMIT 1 requis** : état initial du manifeste (avant digest V2)
- [ ] **COMMIT 2 requis** : manifeste avec digest V2
- [ ] **COMMIT 3 requis** : rollback digest V1

### CHANTIER 05 – Métriques dégradation ⏳
- [x] `docker/docker-compose.yml`
- [x] `monitoring/prometheus.yml`
- [x] `scripts/measure-latency.sh`
- [ ] Build image dégradée + mesures

### CHANTIER 06 – Métriques DORA ✅
- [x] V2 = 13 minutes ✅ (conforme à l'énoncé)
- [x] `reports/dora-summary.csv` ✅

---

## Commits à effectuer (en attente de feu vert)

| # | Message | Contenu | Statut |
|---|---------|---------|--------|
| 1 | `init: structure projet + kit de base` | Tous les fichiers | ⏳ **EN ATTENTE FEU VERT** |

---

## Captures manquantes

| # | Capture | Chantier | Priorité |
|---|---------|----------|----------|
| 1 | Rapport test ROUGE (BrokenMigrationIT dans Jenkins) | CH01 | Haute |
| 2 | Rapport test VERT (SubmissionRepositoryIT dans Jenkins) | CH01 | Haute |
| 3 | Pact contrat ROUGE (démo champ commit absent) | CH02 | Haute |
| 4 | Pact contrat VERT (Jenkins) | CH02 | Haute |
| 5 | Image Docker construite + digest | CH03 | Haute |
| 6 | SBOM CycloneDX | CH03 | Moyenne |
| 7 | Deux révisions Git manifeste k8s | CH04 | Moyenne |
| 8 | Mesures stable vs dégradée | CH05 | Haute |
| 9 | Sortie script DORA | CH06 | Moyenne |
| 10 | Pipeline Jenkins complet | Tous | Haute |
