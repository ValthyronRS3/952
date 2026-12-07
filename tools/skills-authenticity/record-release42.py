from pathlib import Path
root=Path(__file__).resolve().parents[2]
report=root/'protocol-analysis/skills-authenticity-20260929.md'
heading='### Integration42 deployed — 2026-09-30 22:58 UTC'
assert heading not in report.read_text(encoding='utf-8')
with report.open('a',encoding='utf-8') as out:
 out.write('''

### Integration42 deployed — 2026-09-30 22:58 UTC

Original995 Daemonheim start-room Construction across all five themes, actual built Farming growth/harvest and original1370/1371 built-range Cooking now form one connected activity chain. Includes production81 native juju Cooking dose aliases, support73 Cache device footprint/atomic weaving and74 per-viewer Cache actor options. Full3388JUnit passed with0failures/0errors/2skips.

Frozen42-only native gates: Construction665, Farming692, Cooking311, jujuCooking290, DgSmithing3887, Crafting2096, Fletching1455, Runecrafting499 including Arcane116, Tasks146, RingCombat251, DgPass2 611, Skiller112, Hunter388, Resources147pins/full gameplay, Make-X102ticks/1091frames and broad CookingFourthPass. Cache devices256/43inputs, actors170/18, Cres109/18, timers255/97, divine locations290/49 and earned boost199/6 all pass. No overlay classpaths used for release gates.

All12182 frozen class/native-resource entries exactly match deployed jar SHA256 `5bcb033cb0d3aad10f21800506f39f5d0d0c5b8525f381d7cf053d8e76e2ed0a`. Kotlin overrides rebuilt, strict cache preflight passed. ServerPID13424 started2026-09-30T22:58:11UTC and listener127.0.0.2:43650 verified. Rendered client/audio fidelity remains unverified; per-pass timing and probability limitations remain in reports.

Balance17,633.21535 observed during release. User has now explicitly prioritised substantial missing activities and progression over standalone edge-case passes. Next work: full Daemonheim Herblore chain, Habitat species/terrain, Empty Throne Room activity and actual Invention tutorial. Finishing private hammer/textile/divine-mining work will be integrated with those features. Calorie-bomb selector audit found no matching native product records or direct script/widget evidence; no invented Make-X UI was shipped. Technology noticeboard's initial Dwarven/Goblin dialogue is confirmed genuine by its current Wiki transcript; its specialisation-at-noticeboard shortcut remains a separate progression gap.
''')
print(heading)
