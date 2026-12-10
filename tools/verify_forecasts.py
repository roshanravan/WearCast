"""Score issuance-stamped forecasts against independent observations by station and valid hour."""

import argparse
import csv
import json
import math
from collections import defaultdict
from datetime import datetime, timezone
from statistics import fmean


def time(value):
    result = datetime.fromisoformat(value.replace("Z", "+00:00"))
    if result.tzinfo is None:
        raise ValueError("Timestamps must include an offset")
    return result.astimezone(timezone.utc)


def number(value):
    if not value or not value.strip():
        return None
    result = float(value)
    return result if math.isfinite(result) else None


def observation_risk(row):
    readings = [(number(row.get("temperature_c")), lambda v: v >= 35 or v <= -20),
                (number(row.get("wind_kmh")), lambda v: v >= 40),
                (number(row.get("gust_kmh")), lambda v: v >= 40),
                (number(row.get("precip_mm")), lambda v: v >= 2),
                (number(row.get("visibility_m")), lambda v: v < 1000)]
    if any(check(value) for value, check in readings if value is not None):
        return True
    return False if all(value is not None for value, _ in readings) else None


def summarize(rows):
    result = {"matched_hours": len(rows)}
    for column, label in (("temperature_c", "temperature_c"), ("wind_kmh", "wind_kmh")):
        errors = []
        for forecast, observation in rows:
            a, b = number(forecast.get(column)), number(observation.get(column))
            if a is not None and b is not None:
                errors.append(a - b)
        result[label] = {"n": len(errors), "bias": fmean(errors) if errors else None,
                         "mae": fmean(abs(x) for x in errors) if errors else None}
    reliability = defaultdict(list)
    favorable = verified = false_favorable = unknown = 0
    for forecast, observation in rows:
        probability = number(forecast.get("pop_pct"))
        amount = number(observation.get("precip_mm"))
        if probability is not None and 0 <= probability <= 100 and amount is not None and amount >= 0:
            event = int(amount >= .1)
            reliability[min(9, int(probability // 10))].append((probability / 100, event))
        if forecast.get("favorable", "").lower() == "true":
            favorable += 1
            risk = observation_risk(observation)
            if risk is None:
                unknown += 1
            else:
                verified += 1
                false_favorable += int(risk)
    all_pop = [x for values in reliability.values() for x in values]
    result["precipitation"] = {
        "n": len(all_pop), "brier": fmean((p - e) ** 2 for p, e in all_pop) if all_pop else None,
        "bins": [{"range_percent": [k * 10, (k + 1) * 10], "n": len(v), "mean_forecast": fmean(p for p, _ in v),
                  "observed_frequency": fmean(e for _, e in v)} for k, v in sorted(reliability.items())]}
    result["planning"] = {"favorable_hours": favorable, "verified_favorable_hours": verified,
                          "false_favorable_hours": false_favorable, "unknown_observation_hours": unknown}
    return result


def evaluate(forecasts, observations, baseline="open-meteo-best", lead_hours=24):
    if lead_hours < 0:
        raise ValueError("Lead time must be nonnegative")
    obs = {}
    for row in observations:
        if row.get("quality", "").lower() != "valid":
            continue
        key = (row["station"], time(row["valid"]))
        if key in obs:
            raise ValueError(f"Duplicate independent observation: {key}")
        obs[key] = row
    candidates = {}
    for row in forecasts:
        valid, issued = time(row["valid"]), time(row["issued"])
        lead = (valid - issued).total_seconds() / 3600
        # Use the latest run available at the decision cut-off, separately per provider.
        if lead < lead_hours:
            continue
        key = row["provider"], (row["station"], valid)
        previous = candidates.get(key)
        if previous is None or issued > previous[0]:
            candidates[key] = issued, row
        elif issued == previous[0] and row != previous[1]:
            raise ValueError(f"Conflicting forecast records: {key}")
    by_provider = defaultdict(dict)
    for (provider, key), (_, row) in candidates.items():
        by_provider[provider][key] = row
    result = {"baseline": baseline, "observed_hours": len(obs), "decision_lead_hours": lead_hours,
              "minimum_lead_hours": lead_hours, "providers": {}}
    for name, forecast in sorted(by_provider.items()):
        intersection = sorted(obs.keys() & forecast.keys())
        common = sorted(set(intersection) & by_provider.get(baseline, {}).keys())
        sources = {name: summarize([(forecast[k], obs[k]) for k in common])}
        if name != baseline:
            sources[baseline] = summarize([(by_provider[baseline][k], obs[k]) for k in common])
        result["providers"][name] = {
            "forecast_hours": len(forecast), "observed_coverage": len(intersection) / len(obs) if obs else None,
            "all_matches": summarize([(forecast[k], obs[k]) for k in intersection]), "common_with_baseline": sources}
    return result


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("forecasts")
    parser.add_argument("observations")
    parser.add_argument("--baseline", default="open-meteo-best")
    parser.add_argument("--lead-hours", type=int, default=24)
    opts = parser.parse_args()
    with open(opts.forecasts, newline="", encoding="utf-8-sig") as forecasts, open(opts.observations, newline="", encoding="utf-8-sig") as observations:
        print(json.dumps(evaluate(csv.DictReader(forecasts), csv.DictReader(observations), opts.baseline, opts.lead_hours), indent=2))


if __name__ == "__main__":
    main()

