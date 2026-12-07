#!/usr/bin/env python3
"""Static census of every literal id the engine hands to a binding-table-resolved writer.

The live session only exercises the routes the player walked. This sweep reads the engine
sources instead and lists every literal varp / varbit / varc / script / interface id passed to
sendConfig*, sendVar*, sendGlobalConfig, sendGlobalString, sendExecuteScript, sendRunScript,
sendHideIComponent and sendIComponentSettings, marking each one bound or refused against
resources/native950/ui-bindings-950.json. Read-only; writes only the TSV it is given.

  python drop_census.py <worktree> <out.tsv>
"""
import json
import re
import sys
from pathlib import Path

sys.dont_write_bytecode = True

FAMILIES = [
    ("varp",   re.compile(r"\.(sendConfig|sendConfig1|sendConfig2|sendVar)\(\s*(\d+)\s*,")),
    ("varbit", re.compile(r"\.(sendConfigByFile|sendConfigByFile1|sendConfigByFile2|sendVarBit)\(\s*(\d+)\s*,")),
    ("varc",   re.compile(r"\.(sendGlobalConfig|sendGlobalConfigLarge|sendGlobalConfigSmall)\(\s*(\d+)\s*,")),
    ("varcstr", re.compile(r"\.(sendGlobalString)\(\s*(\d+)\s*,")),
    ("script", re.compile(r"\.(sendExecuteScript|sendRunScript|sendExecuteScriptReverse|sendRunScriptBlank)\(\s*(\d+)\s*[,)]")),
    ("interface", re.compile(r"\.(sendHideIComponent|sendIComponentSettings|sendInterface|closeInterface)\(\s*(\d+)\s*[,)]")),
]


def main():
    worktree = Path(sys.argv[1])
    table = json.loads((worktree / "resources/native950/ui-bindings-950.json").read_text(encoding="utf-8"))
    bound = {"varp": set(), "varbit": set(), "varc": set(), "varcstr": set(), "script": set(), "interface": set()}
    for var in table["vars"].values():
        if isinstance(var, dict):
            kind = var["kind"]
            if kind in ("varc", "varcstr"):
                bound["varc"].add(var["id"]); bound["varcstr"].add(var["id"])
            else:
                bound[kind].add(var["id"])
    for s in table["scripts"].values():
        if isinstance(s, dict):
            bound["script"].add(s["id"])
    for i in table["interfaces"].values():
        if isinstance(i, dict):
            bound["interface"].add(i["id"])

    rows = {}
    for root in ("game", "content", "npc", "core", "network", "api"):
        for path in (worktree / root).rglob("*.java"):
            if "Acceptance" in path.name or "Smoke" in path.name or path.name.endswith("Test.java"):
                continue
            text = path.read_text(encoding="latin-1")
            for line in text.splitlines():
                for kind, pattern in FAMILIES:
                    for m in pattern.finditer(line):
                        ident = int(m.group(2))
                        key = (kind, ident)
                        row = rows.setdefault(key, {"sites": 0, "files": set(), "methods": set()})
                        row["sites"] += 1
                        row["files"].add(str(path.relative_to(worktree)).replace("\\", "/"))
                        row["methods"].add(m.group(1))
    out = Path(sys.argv[2])
    with out.open("w", encoding="utf-8", newline="\n") as fh:
        fh.write("kind\tid\tbound\tcallSites\tmethods\texampleFiles\n")
        for (kind, ident) in sorted(rows, key=lambda k: (k[0], k[1])):
            row = rows[(kind, ident)]
            fh.write("%s\t%d\t%s\t%d\t%s\t%s\n" % (
                kind, ident, "yes" if ident in bound[kind] else "REFUSED", row["sites"],
                ",".join(sorted(row["methods"])), ";".join(sorted(row["files"])[:3])))
    refused = sum(1 for k in rows if k[1] not in bound[k[0]])
    print("literal ids: %d, refused by the current table: %d -> %s" % (len(rows), refused, out))


if __name__ == "__main__":
    main()
