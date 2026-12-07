from pathlib import Path
root=Path(__file__).resolve().parents[2]
path=root/'protocol-analysis/skills-authenticity-20260929.md'
text=path.read_text(encoding='utf-8')
heading='### Root pass35 — native Daemonheim Hunter and earned Spinal Trap'
assert heading not in text
text+='''

### Root pass35 — native Daemonheim Hunter and earned Spinal Trap

All ten mastyx species now spawn as owned, unattackable native wildlife in generated high-complexity ordinary rooms. Authored backpack Lay/Drop, ground Lay/Take, trap-NPC Take and carcass Skin/knife-on-NPC routes use their actual950 actions. Live11086..11095, traps11076..11085, carcasses11096..11105, ten trap items17756..17774 and ten stackable hides17424..17442 are bound by75raw pins plus the real knife17754 and Big bones17674. Default dungeon toolbelt knife works. Catch gives the published55..745.5HunterXP once; Skin yields3..7hides plus one Big bones, preserves the corpse when two output slots cannot be reserved, and does not duplicate XP. Failure destroys the trap. Higher prey level remains boost-gated even when using a lower-tier trap; any trap tier has a nonzero chance as the current Wiki requires.

Fresh primary sources: Dungeoneering/Hunter37156985, individual mastyx pages37141874..37141912, Tangle gum trap37169381, Big bones(Dungeoneering)37075974 and Spinal Trap36635540, all archived with revision/URL under validation/wiki. The Hunter overview explicitly requires a suitable level to skin. Tyrannomastyx's current body says3..7 while its Loot table still says2..7; the body/common Hunter range is selected and this disagreement remains documented. The separate lower-tier trap success rule corrects the legacy zero-probability behavior.

Fletching's actual successful spinebeam-trap receipt records the exact newly produced item. Native Drop/Take/re-lay preserves that provenance; an equal bought/replaced trap cannot inherit it. Laying the self-made trap earns577 without requiring a catch. Known/future task-state custody, original achievement fields and full-character save serialization are tested. The older generic task codec test was strengthened: it had compared two snapshots with no captured skill-progress section; it now includes and explicitly compares the real saved task payload.

Trap/source/floor/session/controller/origin/action/level and ordinary item state are rechecked through callbacks. Ground Take has a scoped transaction before canTake/canAdd callbacks, preventing teleport/exit, equal-pile replacement, action/modal replacement and reentry from inheriting a pending pickup. In a real two-member dungeon, leaving during Take cannot acquire the trap after inventory exit purging. Original-party trap ownership, lifetime/exit cleanup and pending-catch cancellation are covered. No skill dialogue substitute is used.

The legacy invisible NPC1957 is a variable form in this950 cache and cannot serve as a native trap dummy. Initial acceptance correctly reported isolated boss-hook exceptions. The corrected path removes the actual trap actor and emits its pinned MAP_ANIM at the same tile; native carcass transformation uses the native definition API. Twenty-plus real encrypted MAP_ANIM frames and zero isolated hook failures are asserted. Three retained animations827/13260/13264 and graphics2551..2570 follow old mappings; no standalone sound or rendered visual parity is claimed.

Limits: exact retail capture formula, spawn density, five-party-trap allowance,500tick lifetime, placement/capture timeline and wandering behavior are not established by the current Wiki. The inherited equal/higher-tier curve is retained and bounded5..90% for lower tiers; one mastyx per ordinary room and five party traps are explicit server policies. Live prey currently remain at their authored spawn until trapping; autonomous wandering is unfinished. These are not labelled fully authentic.

Final private native acceptance388 checks on immutable40 plus coherent root35. All ten Lay/Take/catch/Skin paths, encrypted knife and ground inputs, three/seven hide endpoints, correct bones, boosts, actual full inventories, callbacks, native production and save codec, five-trap cap, lifecycle, foreign actor/party and pending-exit cases pass. Adjacent gates: Fletching1455, earnedTasks146, Skiller112, DgPass2611. Earlier fixture failures (unobserved injected items, Drop UI operation8 versus cache option5, groundLay cache option4, route handoff tick, unremoved injected duplicate piles) are retained in root35 logs rather than silently weakening assertions. Independent production review prompted the scoped ground-pickup guard. Ten source/resource files published with once-only backups and manifest dg-hunter-stage/published-manifest.json; awaits integration41.
'''
path.write_text(text,encoding='utf-8')
print(heading)
