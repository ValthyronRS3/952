from pathlib import Path
p=Path('protocol-analysis/authenticity-2026-10-01.md');s=p.read_text(encoding='utf-8-sig');heading=s.index('\n')+1
summary='''
## Current delivery

Final deployed build: **DF500D01D2B38FBB01FE378807458BCB9E40E1F1729046C24CE9C81A04E74F6F**, PID34784, started2026-10-02T07:20:34.5253440Z. All three listeners are healthy. The built and deployed JAR hashes match. Original files and eight prior runtime snapshots are retained under `backups/authenticity-20261001`; player profiles and the source cache were preserved.

Delivered improvements cover rune pouches and nexuses;104weekly shop stock rules; Grace of the Elves, dark facet, Seren spirits and skill portals; luck potions; crystal trees and mining/crystal geodes; Brooch of the Gods storage and divine blessings; ancient effigies, Minas donation and lamps; and triskelion assembly, treasure rewards and the native Reward Chest. Details and source revisions follow chronologically.

Final validation: **3,663 tests, zero failures/errors, two skips**, complete cache preflight, targeted cache-backed regression batches, and separate smoke tests against the exact deployed runtime classpath. Deployed smoke results: AncientEffigy155 and Triskelion95. The below-level30 lamp correction is included in this final build.

Review artifacts: `tools/authenticity-20261001/change-manifest.json`, `final-runtime-health.json`, `deployment-eighth-hashes.json`, and the `validation` directory. Every new gameplay family uses pinned selected-cache definitions; public Wiki responses and their revision IDs are retained beside the tools.

### Known remaining authenticity gaps

- This is an improvement pass, not a claim of complete retail parity. Unimplemented quest/reputation systems still limit some portal/nexus gates and two skill-portal destinations remain withheld.
- Triskelion money-tree-seed probability and luck adjustment are unpublished and remain omitted. Elite/master clue rewards inherit the host's incomplete clue content. Mining geodes do not yet grant statue rocks because the statue/collection-bag system is absent.
- Crystal-tree shard layout/base geode chance and some spirit timing use documented approximations. Spirit countdown/jingle presentation and the Brooch's specific combat-XP exception remain missing.
- Effigy Assist System and a dedicated audit of legacy incubator-star Effy behavior remain. Ordinary dragonkin lamps enforce the miniquest gate. Below30 XP follows the detailed Wiki XP page; the main page contains contradictory old trivia.
- Native packet/UI bindings are tested, but this session did not manually inspect the live desktop client rendering. Brooch inspection currently uses the host's paged menu/chat. Triskelion uses real interface168; its generic item-grid publication is server-authored, not recovered from a retail packet trace.

The entries below are a chronological work log; later corrections supersede earlier checkpoints.

'''
s=s[:heading]+summary+s[heading:];p.write_text(s)
