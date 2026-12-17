#!/usr/bin/env python3
"""
scripts/dora_metrics.py
Calcule les métriques DORA à partir du CSV des événements de pipeline.
- Lead Time for Changes (délai commit → recette)
- Deployment Frequency (fréquence de livraison)
V1 est exclu du calcul du délai (tests échoués, pas de déploiement).
"""

import csv
import sys
from datetime import datetime, timezone
from pathlib import Path

CSV_FILE = Path(__file__).parent.parent / "reports" / "pipeline-events.csv"


def parse_dt(s: str) -> datetime | None:
    if not s:
        return None
    return datetime.fromisoformat(s.replace("Z", "+00:00"))


def load_events(path: Path) -> list[dict]:
    with open(path, newline="", encoding="utf-8") as f:
        return list(csv.DictReader(f))


def compute_lead_time(events: list[dict]) -> list[dict]:
    """Délai commit → recette, uniquement pour les versions READY (V2+)."""
    results = []
    for e in events:
        if e["status"] != "READY":
            continue  # Exclut V1 (TO_FIX) et V3 (DEPLOY_FAILED)
        commit_t = parse_dt(e["commit_time"])
        deploy_t = parse_dt(e["deploy_time"])
        if commit_t and deploy_t:
            delta_min = (deploy_t - commit_t).total_seconds() / 60
            results.append({
                "revision": e["revision"],
                "version": e["version"],
                "build_number": e["build_number"],
                "commit_time": e["commit_time"],
                "deploy_time": e["deploy_time"],
                "lead_time_minutes": round(delta_min, 1),
            })
    return results


def compute_deployment_frequency(events: list[dict]) -> dict:
    """Fréquence de livraison sur la période des événements."""
    deployed = [e for e in events if e["status"] == "READY"]
    if not deployed:
        return {"deployments": 0, "period_hours": 0, "frequency_per_hour": 0}

    times = [parse_dt(e["deploy_time"]) for e in deployed if e["deploy_time"]]
    if len(times) < 2:
        return {"deployments": len(times), "period_hours": 0, "frequency_per_hour": "N/A (1 seul déploiement)"}

    period_h = (max(times) - min(times)).total_seconds() / 3600
    freq = len(times) / period_h if period_h > 0 else float("inf")
    return {
        "deployments": len(times),
        "period_start": min(times).isoformat(),
        "period_end": max(times).isoformat(),
        "period_hours": round(period_h, 2),
        "frequency_per_hour": round(freq, 4),
    }


def main():
    path = Path(sys.argv[1]) if len(sys.argv) > 1 else CSV_FILE
    if not path.exists():
        print(f"Fichier introuvable : {path}", file=sys.stderr)
        sys.exit(1)

    events = load_events(path)
    print(f"Événements chargés : {len(events)}")
    print()

    # ── Lead Time ──────────────────────────────────────────────────────────
    print("=== Lead Time for Changes (commit -> recette) ===")
    print("(V1 exclue – statut TO_FIX, pas de déploiement)")
    lead_times = compute_lead_time(events)
    if not lead_times:
        print("  Aucun déploiement READY trouvé.")
    for lt in lead_times:
        print(f"  {lt['version']} ({lt['revision']}) build#{lt['build_number']}: "
              f"{lt['lead_time_minutes']} minutes")
        if lt["version"] == "V2":
            assert lt["lead_time_minutes"] == 13.0, \
                f"V2 doit être 13 min selon l'énoncé, obtenu : {lt['lead_time_minutes']}"
            print("  ✅ V2 = 13 minutes (conforme à l'exemple de l'énoncé)")
    print()

    # ── Deployment Frequency ───────────────────────────────────────────────
    print("=== Deployment Frequency ===")
    freq = compute_deployment_frequency(events)
    for k, v in freq.items():
        print(f"  {k}: {v}")
    print()

    # ── Export résumé ──────────────────────────────────────────────────────
    out_path = path.parent / "dora-summary.csv"
    with open(out_path, "w", newline="", encoding="utf-8") as f:
        writer = csv.DictWriter(f, fieldnames=["version", "revision", "build_number",
                                                "lead_time_minutes", "status"])
        writer.writeheader()
        for e in events:
            lt_row = next((lt for lt in lead_times if lt["revision"] == e["revision"]), None)
            writer.writerow({
                "version": e["version"],
                "revision": e["revision"],
                "build_number": e["build_number"],
                "lead_time_minutes": lt_row["lead_time_minutes"] if lt_row else "N/A",
                "status": e["status"],
            })
    print(f"Résumé exporté : {out_path}")


if __name__ == "__main__":
    main()
