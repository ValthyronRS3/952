"""Hash only the three start-backed-up combat source trees; no cache/build/temp scan.

Run after the parent announces final source freeze (not before 2026-10-01T09:14Z).
This is a review inventory, not a Git diff and not a claim about unbacked-up paths.
"""
import argparse
from collections import Counter
from datetime import datetime, timezone
import hashlib
import json
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
SCOPES = (
    ("client", "Valthyron952/game/com/rs/game/player/client"),
    ("native950", "Valthyron952/resources/native950"),
    ("tests", "Valthyron952/tests"),
)


def files_in(root):
    if not root.is_dir() or root.is_symlink():
        raise ValueError(f"Expected ordinary directory: {root}")
    result = {}
    for entry in sorted(root.rglob("*")):
        if entry.is_symlink():
            raise ValueError(f"Refusing linked entry in bounded scan: {entry}")
        if entry.is_file():
            result[entry.relative_to(root).as_posix()] = entry
    return result


def digest(path):
    if path is None:
        return None, None
    before = path.stat()
    sha = hashlib.sha256()
    with path.open("rb") as source:
        for block in iter(lambda: source.read(1024 * 1024), b""):
            sha.update(block)
    after = path.stat()
    if (before.st_size, before.st_mtime_ns) != (after.st_size, after.st_mtime_ns):
        raise RuntimeError(f"File changed during frozen inventory: {path}")
    return sha.hexdigest(), after.st_size


def category(scope, relative):
    if scope == "tests":
        return "testing"
    if scope == "native950":
        return "resources"
    # Headless native acceptance/probe mains live beside production Java in this project.
    stem = Path(relative).stem
    if any(token in stem for token in ("Acceptance", "Probe", "Smoke", "Test")):
        return "acceptance_or_testing"
    return "production"


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--backup", default="backups/combat-authenticity-20260930-203430")
    parser.add_argument("--output", default="protocol-analysis/combat-authenticity-2026-09-30-validation/final-change-inventory.json")
    args = parser.parse_args()
    now = datetime.now(timezone.utc)
    if now < datetime(2026, 10, 1, 9, 14, tzinfo=timezone.utc):
        raise SystemExit("Inventory intentionally waits until the requested 09:14Z source-freeze boundary.")
    backup = (ROOT / args.backup).resolve()
    output = (ROOT / args.output).resolve()
    if not backup.is_relative_to(ROOT) or not output.is_relative_to(ROOT):
        raise ValueError("Backup and output must remain inside the named workspace")
    rows, scopes = [], []
    states, categories = Counter(), Counter()
    for name, current_relative in SCOPES:
        old_root, new_root = backup / name, ROOT / current_relative
        old, new = files_in(old_root), files_in(new_root)
        local = Counter()
        for relative in sorted(old.keys() | new.keys()):
            old_sha, old_size = digest(old.get(relative))
            new_sha, new_size = digest(new.get(relative))
            state = "added" if old_sha is None else "deleted" if new_sha is None else "unchanged" if old_sha == new_sha else "changed"
            local[state] += 1
            if state == "unchanged":
                continue
            kind = category(name, relative)
            states[state] += 1
            categories[kind] += 1
            rows.append({"status": state, "category": kind, "scope": name,
                         "path": f"{current_relative}/{relative}",
                         "backup_path": (old_root / relative).relative_to(ROOT).as_posix() if old_sha else None,
                         "old_sha256": old_sha, "new_sha256": new_sha,
                         "old_bytes": old_size, "new_bytes": new_size})
        scopes.append({"name": name, "backup_root": old_root.relative_to(ROOT).as_posix(),
                       "current_root": current_relative, "old_files": len(old), "new_files": len(new),
                       "counts": {key: local[key] for key in ("added", "changed", "deleted", "unchanged")}})
    result = {"generated_utc": datetime.now(timezone.utc).isoformat(), "workspace": str(ROOT),
              "baseline": backup.relative_to(ROOT).as_posix(),
              "scope_limitations": [
                  "Only the three listed source/resource/test trees have a start-backup comparison.",
                  "Changes outside these trees, including shared engine/network/entity code, tools, reports, runtime jars, deployment files and player data, are not covered.",
                  "No cache, temporary dependency tree, build output or full workspace scan is performed.",
                  "Acceptance/testing classification inside client uses filename tokens Acceptance, Probe, Smoke or Test; tests-tree files are always testing and native950-tree files always resources.",
                  "Byte-for-byte SHA-256 comparison includes line-ending changes; this is not a semantic diff.",
              ], "changed_file_count": len(rows), "counts_by_status": {key: states[key] for key in ("added", "changed", "deleted")},
              "counts_by_category": dict(categories), "scopes": scopes, "files": rows}
    output.parent.mkdir(parents=True, exist_ok=True)
    output.write_text(json.dumps(result, indent=2) + "\n", encoding="utf-8")
    print(json.dumps({key: result[key] for key in ("generated_utc", "changed_file_count", "counts_by_status", "counts_by_category")}, indent=2))
    print(output)


if __name__ == "__main__":
    main()
