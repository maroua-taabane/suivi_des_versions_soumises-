#!/usr/bin/env bash
# scripts/verify-digest.sh
# Vérifie que le digest de l'image correspond à celui enregistré lors du build.
# Usage: ./scripts/verify-digest.sh <expected-digest> <image-ref>

set -euo pipefail

EXPECTED_DIGEST="${1:?Digest attendu requis}"
IMAGE_REF="${2:?Référence image requise}"

echo "=== Vérification du digest ==="
echo "Attendu : ${EXPECTED_DIGEST}"

ACTUAL_DIGEST=$(docker inspect --format='{{index .RepoDigests 0}}' "${IMAGE_REF}" 2>/dev/null \
  || docker inspect --format='{{.Id}}' "${IMAGE_REF}")
echo "Obtenu  : ${ACTUAL_DIGEST}"

if [ "${EXPECTED_DIGEST}" = "${ACTUAL_DIGEST}" ]; then
  echo "✅ Digest vérifié – promotion autorisée"
  exit 0
else
  echo "❌ Digest non concordant – promotion REFUSÉE"
  echo "   Attendu : ${EXPECTED_DIGEST}"
  echo "   Obtenu  : ${ACTUAL_DIGEST}"
  exit 1
fi
