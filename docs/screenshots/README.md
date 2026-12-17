# Captures d'écran – Code 212 Product Label

Place ici toutes les captures d'écran du projet.

## Liste des captures requises

### Jenkins – Pipeline vert (Build #8)
- `jenkins-stage-view-vert.png` — Page principale du job, tous les stages verts
- `jenkins-console-success.png` — Console Output avec "Finished: SUCCESS"
- `jenkins-junit-report.png` — Rapport JUnit (26 tests)
- `jenkins-dora-output.png` — Section DORA dans la console (V2 = 13 min)

### Chantier 01 – PostgreSQL + Flyway
- `ch01-tests-verts.png` — 10 tests SubmissionRepositoryIT verts
- `ch01-migration-broken.png` — BrokenMigrationIT (migration V3 bloquée)

### Chantier 02 – Pact
- `ch02-pact-vert.png` — Contrat vérifié (has status code 200 OK)
- `ch02-pact-rouge.png` — Contrat échoué (champ commit absent)

### Chantier 03 – Docker
- `ch03-image-docker.png` — Image code212/reservations:2 construite
- `ch03-digest.png` — Digest sha256:a70884...
- `ch03-sbom.png` — Fichier sbom.json

### Chantier 05 – Métriques dégradation
- `ch05-mesures-stable.png` — Latence stable (p95 = 13ms)
- `ch05-mesures-degradee.png` — Latence dégradée (p95 = 3043ms)
- `ch05-decision.png` — Décision BLOQUEE

### Chantier 06 – DORA
- `ch06-dora-output.png` — V2 = 13 minutes

## Comment faire une capture sur Windows

1. Appuie sur `Win + Shift + S`
2. Sélectionne la zone à capturer
3. Ouvre Paint (`Win` → tape "Paint")
4. Colle avec `Ctrl+V`
5. Sauvegarde avec `Ctrl+S` dans ce dossier
