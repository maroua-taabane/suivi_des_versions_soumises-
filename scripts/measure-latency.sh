#!/usr/bin/env bash
# scripts/measure-latency.sh
# Compare la latence de /health entre version stable et version dégradée.
# Usage: ./scripts/measure-latency.sh [nb_requetes]

set -euo pipefail

NB="${1:-50}"
STABLE_URL="http://127.0.0.1:8081/health"
DEGRADED_URL="http://127.0.0.1:8082/health"
SEUIL_MS=1000   # Seuil : p95 > 1000ms = version dégradée bloquée
REPORT="reports/latency-report.csv"

mkdir -p reports
echo "version,request_num,latency_ms,status" > "${REPORT}"

measure() {
  local url="$1" version="$2"
  local total=0 failures=0
  local latencies=()

  for i in $(seq 1 "${NB}"); do
    local start end latency status
    start=$(date +%s%3N)
    status=$(curl -s -o /dev/null -w "%{http_code}" --max-time 10 "${url}" 2>/dev/null || echo "000")
    end=$(date +%s%3N)
    latency=$((end - start))
    latencies+=("${latency}")
    echo "${version},${i},${latency},${status}" >> "${REPORT}"
    total=$((total + latency))
    [ "${status}" != "200" ] && failures=$((failures + 1))
  done

  # Calcul p95
  IFS=$'\n' sorted=($(sort -n <<<"${latencies[*]}")); unset IFS
  local p95_idx=$(( (NB * 95) / 100 ))
  local p95="${sorted[$p95_idx]}"
  local avg=$((total / NB))

  echo "--- ${version} ---"
  echo "  Requêtes : ${NB}, Échecs : ${failures}"
  echo "  Latence moyenne : ${avg}ms"
  echo "  Latence p95     : ${p95}ms"
  echo "  Seuil           : ${SEUIL_MS}ms"

  if [ "${p95}" -gt "${SEUIL_MS}" ]; then
    echo "  ❌ SEUIL DÉPASSÉ – version ${version} BLOQUÉE"
    return 1
  else
    echo "  ✅ Seuil respecté – version ${version} OK"
    return 0
  fi
}

echo "=== Mesure de latence (${NB} requêtes par version) ==="
echo ""

stable_ok=0
degraded_ok=0

measure "${STABLE_URL}" "stable"   && stable_ok=1   || true
echo ""
measure "${DEGRADED_URL}" "degraded" && degraded_ok=1 || true

echo ""
echo "=== Décision ==="
if [ "${stable_ok}" -eq 1 ] && [ "${degraded_ok}" -eq 0 ]; then
  echo "✅ Version stable promue. Version dégradée BLOQUÉE (p95 > ${SEUIL_MS}ms)."
elif [ "${stable_ok}" -eq 1 ] && [ "${degraded_ok}" -eq 1 ]; then
  echo "✅ Les deux versions respectent le seuil."
else
  echo "⚠️  Vérifier les résultats manuellement."
fi

echo ""
echo "Rapport CSV : ${REPORT}"
