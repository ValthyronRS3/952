#!/usr/bin/env python
# -*- coding: utf-8 -*-
"""Flatten the RuneScape wiki `infobox_seed` bucket JSON into one TSV row per seed.

The bucket is the same data the wiki's own Farming yield calculator reads
(Module:Farming yield calculator -> bucket('infobox_seed')), so its numbers are
the retail values for level, XP at each stage, growth cycles, harvest lives,
seed amount and protection.

Usage: python farming_bucket_to_tsv.py <infobox_seed_bucket.json> [seeddata.wikitext]
"""
import io
import json
import re
import sys

COLUMNS = ["page_name", "level", "patch", "seed_amount", "cycle", "cycle_length",
           "plant_experience", "harvest_experience", "check_experience", "patch_experience",
           "harvest_life", "max_harvest_action", "yield_per_harvest", "regrow",
           "low", "high", "crop", "tree_root", "protection_choice", "protections"]


def joined(value):
    if value is None:
        return ""
    if isinstance(value, list):
        return ",".join(str(v) for v in value)
    return str(value)


def crops(raw):
    try:
        rows = json.loads(raw or "[]")
    except ValueError:
        return ""
    names = [r.get("name", "") for r in rows if r.get("name") and r.get("name") != "None"]
    return "/".join(names)


def protections(raw):
    try:
        rows = json.loads(raw or "[]")
    except ValueError:
        return ""
    out = []
    for r in rows:
        kind = r.get("type", "flower")
        name = r.get("name", "")
        amount = r.get("amount", "")
        out.append("%s:%s%s" % (kind, name, (" x%s" % amount) if amount else ""))
    return "; ".join(out)


def tree_root(raw):
    try:
        row = json.loads(raw or "{}")
    except ValueError:
        return ""
    return row.get("name", "") if isinstance(row, dict) else ""


def seed_low_high(path):
    table = {}
    if not path:
        return table
    text = io.open(path, encoding="utf-8").read()
    for m in re.finditer(r"\['seed'\]='([a-z_0-9]+)',\s*\['low'\]=(\d+),\s*\['high'\]=(\d+)", text):
        table[m.group(1)] = (m.group(2), m.group(3))
    return table


def main():
    data = json.load(io.open(sys.argv[1], encoding="utf-8"))
    lowhigh = seed_low_high(sys.argv[2] if len(sys.argv) > 2 else None)
    print("\t".join(COLUMNS))
    rows = data["bucket"]
    rows.sort(key=lambda r: (joined(r.get("patch")), r.get("level") or 0))
    for r in rows:
        key = (r.get("page_name") or "").lower().replace(" ", "_").replace("'", "")
        low, high = lowhigh.get(key, ("", ""))
        out = [
            joined(r.get("page_name")), joined(r.get("level")), joined(r.get("patch")),
            joined(r.get("seed_amount")), joined(r.get("cycle")), joined(r.get("cycle_length")),
            joined(r.get("plant_experience")), joined(r.get("harvest_experience")),
            joined(r.get("check_experience")), joined(r.get("patch_experience")),
            joined(r.get("harvest_life")), joined(r.get("max_harvest_action")),
            joined(r.get("yield_per_harvest")), joined(r.get("regrow")),
            low, high,
            crops(r.get("crop_json")), tree_root(r.get("tree_root_json")),
            joined(r.get("protection_choice")), protections(r.get("protections_json")),
        ]
        print("\t".join(c.replace("\t", " ").replace("\n", " ") for c in out))


if __name__ == "__main__":
    main()
