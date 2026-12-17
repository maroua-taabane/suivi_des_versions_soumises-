#!/usr/bin/env python3
"""
scripts/measure_latency.py
Compare la latence de /health entre version stable (port 8081) et dégradée (port 8082).
Chantier 05 – Bloquer une version dégradée.
"""
import csv
import statistics
import time
import urllib.request
import urllib.error
from pathlib import Path

STABLE_URL   = "http://127.0.0.1:8081/health"
DEGRADED_URL = "http://127.0.0.1:8082/health"
NB_REQUESTS  = 10          # réduit pour la démo (la version dégradée prend 3s/req)
SEUIL_MS     = 1000        # p95 > 1000ms → version bloquée
REPORT       = Path("reports/latency-report.csv")

def measure(url: str, version: str, n: int) -> dict:
    latencies = []
    failures  = 0
    for i in range(1, n + 1):
        start = time.monotonic()
        try:
            with urllib.request.urlopen(url, timeout=15) as r:
                _ = r.read()
                status = r.status
        except urllib.error.HTTPError as e:
            status = e.code
            failures += 1
        except Exception:
            status = 0
            failures += 1
        latency_ms = (time.monotonic() - start) * 1000
        latencies.append({"version": version, "req": i,
                          "latency_ms": round(latency_ms, 1), "status": status})
        print(f"  [{version}] req {i:2d}: {latency_ms:7.1f}ms  HTTP {status}")

    raw = [r["latency_ms"] for r in latencies]
    avg = statistics.mean(raw)
    p95 = sorted(raw)[int(len(raw) * 0.95) - 1]
    return {"version": version, "rows": latencies,
            "avg_ms": round(avg, 1), "p95_ms": round(p95, 1),
            "failures": failures, "blocked": p95 > SEUIL_MS}

def main():
    REPORT.parent.mkdir(exist_ok=True)

    print(f"=== Chantier 05 – Mesure latence ({NB_REQUESTS} requetes/version) ===")
    print(f"Seuil p95 : {SEUIL_MS}ms\n")

    print("-- Version STABLE (port 8081) --")
    stable = measure(STABLE_URL, "stable", NB_REQUESTS)

    print("\n-- Version DEGRADEE (port 8082, latence 3000ms) --")
    degraded = measure(DEGRADED_URL, "degraded", NB_REQUESTS)

    # Rapport CSV
    with open(REPORT, "w", newline="", encoding="utf-8") as f:
        w = csv.DictWriter(f, fieldnames=["version","req","latency_ms","status"])
        w.writeheader()
        w.writerows(stable["rows"] + degraded["rows"])

    # Affichage résultats
    print("\n=== Resultats ===")
    for r in [stable, degraded]:
        verdict = "BLOQUEE" if r["blocked"] else "OK"
        print(f"  {r['version']:10s}  avg={r['avg_ms']:7.1f}ms  "
              f"p95={r['p95_ms']:7.1f}ms  echecs={r['failures']}  -> {verdict}")

    print(f"\nSeuil retenu : p95 > {SEUIL_MS}ms")
    print("\n=== Decision ===")
    if not stable["blocked"] and degraded["blocked"]:
        print("  Version STABLE  : promue")
        print("  Version DEGRADEE: BLOQUEE (p95 depasse le seuil)")
        decision = "DEGRADED_BLOCKED"
    elif not stable["blocked"] and not degraded["blocked"]:
        print("  Les deux versions respectent le seuil.")
        decision = "BOTH_OK"
    else:
        print("  Verifier manuellement.")
        decision = "MANUAL_CHECK"

    # Résumé JSON
    import json
    summary = {
        "seuil_ms": SEUIL_MS,
        "nb_requests": NB_REQUESTS,
        "stable":   {"avg_ms": stable["avg_ms"],   "p95_ms": stable["p95_ms"],   "blocked": stable["blocked"]},
        "degraded": {"avg_ms": degraded["avg_ms"], "p95_ms": degraded["p95_ms"], "blocked": degraded["blocked"]},
        "decision": decision,
        "mode": "local_containers"
    }
    out = Path("reports/ch05-latency-summary.json")
    out.write_text(json.dumps(summary, indent=2), encoding="utf-8")
    print(f"\nRapport CSV    : {REPORT}")
    print(f"Resume JSON    : {out}")

if __name__ == "__main__":
    main()
