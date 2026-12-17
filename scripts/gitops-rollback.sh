#!/usr/bin/env bash
# scripts/gitops-rollback.sh
# Restaure le digest de l'image précédente dans le manifeste Kubernetes.
# Usage: ./scripts/gitops-rollback.sh <previous-digest>

set -euo pipefail

PREVIOUS_DIGEST="${1:?Digest précédent requis}"
DEPLOYMENT_FILE="k8s/deployment.yaml"

echo "=== Rollback GitOps ==="
echo "Restauration du digest : ${PREVIOUS_DIGEST}"

# Remplace le digest dans le manifeste
sed -i "s|@sha256:[a-f0-9]*|@${PREVIOUS_DIGEST}|g" "${DEPLOYMENT_FILE}"

echo "Manifeste mis à jour :"
grep "image:" "${DEPLOYMENT_FILE}"

echo ""
echo "Prochaines étapes manuelles :"
echo "  git add k8s/deployment.yaml"
echo "  git commit -m 'rollback: restauration digest ${PREVIOUS_DIGEST}'"
echo "  git push"
echo "  # Argo CD synchronise automatiquement"
