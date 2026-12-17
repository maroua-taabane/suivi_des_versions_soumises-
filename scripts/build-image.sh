#!/usr/bin/env bash
# scripts/build-image.sh
# Construit l'image Docker, récupère le digest, génère l'attestation de provenance.
# Usage: ./scripts/build-image.sh <git-sha> <build-number> [registry/image:tag]

set -euo pipefail

GIT_SHA="${1:?GIT_SHA requis}"
BUILD_NUMBER="${2:?BUILD_NUMBER requis}"
IMAGE_REF="${3:-localhost:5000/code212/reservations:${BUILD_NUMBER}}"
PROVENANCE_FILE="reports/provenance-${BUILD_NUMBER}.json"

echo "=== Build image ==="
docker build \
  --build-arg GIT_SHA="${GIT_SHA}" \
  --build-arg BUILD_NUMBER="${BUILD_NUMBER}" \
  -t "${IMAGE_REF}" \
  -f Dockerfile .

echo "=== Push image ==="
docker push "${IMAGE_REF}"

echo "=== Récupération du digest ==="
DIGEST=$(docker inspect --format='{{index .RepoDigests 0}}' "${IMAGE_REF}" 2>/dev/null \
  || docker inspect --format='{{.Id}}' "${IMAGE_REF}")
echo "Digest: ${DIGEST}"

echo "=== Génération attestation de provenance ==="
mkdir -p reports
cat > "${PROVENANCE_FILE}" <<EOF
{
  "schemaVersion": "1.0",
  "project": "code212-reservations",
  "gitSha": "${GIT_SHA}",
  "buildNumber": "${BUILD_NUMBER}",
  "imageRef": "${IMAGE_REF}",
  "dockerDigest": "${DIGEST}",
  "builtAt": "$(date -u +%Y-%m-%dT%H:%M:%SZ)",
  "builder": "Jenkins"
}
EOF

echo "Provenance écrite dans ${PROVENANCE_FILE}"
echo "${DIGEST}" > reports/digest-${BUILD_NUMBER}.txt
