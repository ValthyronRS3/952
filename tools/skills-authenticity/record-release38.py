from pathlib import Path
import json,hashlib
root=Path(__file__).resolve().parents[2]
manifest=root/'tools/skills-authenticity/dg-fletching-stage/published-manifest.json'
rows=json.loads(manifest.read_text())
for row in rows:row['sha256']=hashlib.sha256((root/row['file']).read_bytes()).hexdigest()
manifest.write_text(json.dumps(rows,indent=2))
(root/'protocol-analysis/skills-authenticity-20260929.md').open('a',encoding='utf-8').write('''

### Integration38 deployed — 2026-09-30 21:08 UTC

Root32 native91-recipe Daemonheim Fletching; production75 final saved Magic armour material stages and76 actual direct fungal flake-on-web crafting; support66 exact-source engram charging; gathering70 earned Arcane Elements dungeon rune bonus and real skill-feature save-codec assertions.

Full build3387JUnit/0failures/0errors/2skips. First full attempt caught a real root32 classification error: ingredient sentinel0 accidentally matched dungeon ownership; positive-ID guard fixed it and the unchanged existing bank regression passed. Final frozen38 native checks: Fletching1448; RC492 including Arcane116; DgPass2611; DgTasks145; original productionUI1091frames; MagicArmour117; masterwork projects203; fungal184; thread27; portable selection54; EngramCharge270; MemorialP2122; nativeMemorial88; Archivist97; PofRetail4035; PofBreedingRewards283. All snapshot-only release probes passed.

All12013 frozen class/native-resource entries exactly match deployed jar SHA256 `100aa896fecfc70ac5dea7755e648847ea9cb9da5b2a278239dc6a7c80996304`. Kotlin lobby rebuilt, strict cache preflight passed. Server PID26676 started21:08:51UTC and listener127.0.0.2:43650 verified. Root33 Crafting and production77 Smithing remain private next-release work. Real-client rendered graphics/audio parity is still unverified.

Credit balance34,442.30345 observed at21:05UTC; continue under the user's4,000 remaining-credit floor.
''')
