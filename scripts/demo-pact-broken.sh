#!/usr/bin/env bash
# scripts/demo-pact-broken.sh
# Démontre le blocage Pact quand le champ "commit" est absent du fournisseur.
# Étape 1 : contrat vert (fournisseur complet)
# Étape 2 : contrat rouge (champ commit supprimé du fournisseur)
# Étape 3 : restauration

set -euo pipefail

MVN="${MVN:-mvn}"
PACT_FILE="target/pacts/PromotionService-BuildResultProvider.json"
PACT_BACKUP="target/pacts/PromotionService-BuildResultProvider.json.bak"

echo "=== ÉTAPE 1 : Vérification VERTE (fournisseur complet) ==="
${MVN} -B failsafe:integration-test failsafe:verify -Dit.test=BuildResultProviderPactIT -q
echo "✅ Contrat VERT – les 3 champs (commit, buildNumber, passed) sont présents"
echo ""

echo "=== ÉTAPE 2 : Simulation fournisseur CASSÉ (commit absent) ==="
# Sauvegarde du contrat original
cp "${PACT_FILE}" "${PACT_BACKUP}"

# Suppression du champ "commit" dans le contrat pour simuler un fournisseur cassé
python3 -c "
import json, sys
with open('${PACT_FILE}') as f:
    pact = json.load(f)
# Supprimer 'commit' du body de la réponse
for interaction in pact['interactions']:
    body = interaction.get('response', {}).get('body', {}).get('content', {})
    body.pop('commit', None)
with open('${PACT_FILE}', 'w') as f:
    json.dump(pact, f, indent=2)
print('Champ commit supprime du contrat')
"

echo "Contrat modifié – lancement de la vérification fournisseur (doit ÉCHOUER)..."
set +e
${MVN} -B failsafe:integration-test failsafe:verify -Dit.test=BuildResultProviderPactIT -q 2>&1
EXIT_CODE=$?
set -e

if [ ${EXIT_CODE} -ne 0 ]; then
    echo "❌ Vérification ROUGE – champ 'commit' manquant détecté par Pact (attendu)"
else
    echo "⚠️  La vérification aurait dû échouer !"
fi
echo ""

echo "=== ÉTAPE 3 : Restauration du contrat correct ==="
cp "${PACT_BACKUP}" "${PACT_FILE}"
echo "Contrat restauré."

echo ""
echo "=== ÉTAPE 4 : Vérification VERTE finale ==="
${MVN} -B failsafe:integration-test failsafe:verify -Dit.test=BuildResultProviderPactIT -q
echo "✅ Contrat VERT restauré – promotion débloquée"
