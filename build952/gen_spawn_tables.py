"""Derive the 952 spawn-table overlay sources from the Valthyron952 ones.

Each table class refuses its WHOLE table when one id's definition bytes differ from the 950 pin or
one row's name drifted. On cache 2779 that left every town empty. The 952 copies keep the
structural checks but make the per-id pin advisory and drop only the rows whose id no longer has
the row's name (Lenient952.dropRow), when -Dvalthyron.native.verifyCache=false.

usage: python build952/gen_spawn_tables.py     (writes build952/src/com/rs/game/player/client/*.java)
"""
import re, sys
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
SRC = ROOT / "Valthyron952/game/com/rs/game/player/client"
OUT = ROOT / "build952/src/com/rs/game/player/client"
TOWNS = ["AlKharid", "Ardougne", "Cities", "Edgeville", "Falador", "Havenhythe", "Lumbridge", "ModernAreas",
         "Rellekka", "Taverley", "Varrock", "Yanille"]
LISTS = ["SlayerSpawns", "LeprechaunSpawns"]

PIN = re.compile(r'if \(!npc\(npcId\)\) (throw new IllegalStateException\("Unpinned [\w -]+ NPC: " \+ line\);)')
DRIFT = re.compile(r'(if \(definition == null \|\| !([\w\[\]]+)\.equals\(definition\.name\)\))\s*'
                   r'(throw new IllegalStateException\("([\w -]+) spawn name drifted: " \+ line\);)')
OK = re.compile(r'ok = pinned\(id\) && definition != null')
NOT_OK = re.compile(r'if \(!ok\) (throw new IllegalStateException\("Unpinned or renamed ([\w -]+) spawn: " \+ line\);)')


def sub(rx, repl, text, name, what, count=1):
    out, n = rx.subn(repl, text)
    if n != count:
        sys.exit("%s: expected %d %s site(s), found %d" % (name, count, what, n))
    return out


def drift(text, name):
    return sub(DRIFT, lambda m: '%s {\n                    if (Lenient952.dropRow("%s", line, definition == null ? null : definition.name)) continue;\n'
                                '                    %s\n                }' % (m[1], m[4], m[3]), text, name, "name-drift")


for cls in TOWNS:
    name = "Native950%s.java" % cls
    text = (SRC / name).read_text(encoding="utf-8")
    text = sub(PIN, lambda m: 'if (!npc(npcId) && !Lenient952.lenient()) ' + m[1], text, name, "pin")
    (OUT / name).write_text(drift(text, name), encoding="utf-8", newline="\n")

name = "Native950Necromancy.java"
text = (SRC / name).read_text(encoding="utf-8")
text = sub(re.compile(r'if \(!Native950NecromancyAssets\.npc\(npcId\) \|\| plane < 0'),
           'if ((!Native950NecromancyAssets.npc(npcId) && !Lenient952.lenient()) || plane < 0', text, name, "pin")
(OUT / name).write_text(drift(text, name), encoding="utf-8", newline="\n")

for cls in LISTS:
    name = "Native950%s.java" % cls
    text = (SRC / name).read_text(encoding="utf-8")
    text = sub(OK, 'ok = (pinned(id) || Lenient952.lenient()) && definition != null', text, name, "pin")
    text = sub(NOT_OK, lambda m: 'if (!ok) {\n                    if (Lenient952.dropRow("%s", line, null)) continue;\n'
                                 '                    %s\n                }' % (m[2], m[1]), text, name, "row")
    (OUT / name).write_text(text, encoding="utf-8", newline="\n")

print("wrote", len(TOWNS) + 1 + len(LISTS), "sources")
