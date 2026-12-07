# Araxxor / Araxxi 950 port — verification checkpoint

2026-09-26. Work is in the survey integration checkout; this report does not mean the whole boss migration has been delivered to the primary server.

## Implemented and exercised

Native surface cave, rope and gap access; webbed entrance varbit; free public/private arenas; two-player join; actual practice dialogue; UTC four-day path rotation; 100,000-LP forms; preferred counter-style in private instances; higher participant base enrage in duo; three phase-two paths; ceiling healing; Araxxi's stationary blocked footprint and final phase. Cocoon escape is driven by validated ground/Attack packets. Minions, mirrorback overkill reflection, acid absorption/ramp, darkness charge response, web shields, cleaves, egg bombs and sludge run on the native boss clock.

The corpse gives each contributor a separate persistent coffer with take, bank, discard and pet gamble actions. Repeated Search cannot duplicate rewards. Unclaimed custody can be recovered at the entrance before a new attempt. Practice awards no KC, loot or enrage. Pet ownership uses current cache pet/log identities. Enrage changes on death and resets at the next UTC-day login; pheromone can reset it outside the arena.

## Evidence

`Native950BAraxxorAcceptance`: 81 checks PASS in `temp/bosses/out/araxxor-final/Native950BAraxxorAcceptance.log`. Real encrypted entry, join, walking, NPC attacks, web/ramp/corpse interactions and dialogue replies are exercised. Combat fixture positioning and some threshold triggers are controlled; this is not a visual client playthrough. Zero isolated script failures. Presentation allow-list checks passed; the deliberately oversized synthetic damage fixtures can exceed native hit-display bounds.

The same checkpoint compiled 315 changed Java sources and passed all 22 `Native950BossDamageTest` / `Native950BossRotationsTest` tests. The older map probe was moved to tools/bosses.

## Reference choices

Current [Araxxor](https://runescape.wiki/w/Araxxor) revision 37182351, [Araxxi](https://runescape.wiki/w/Araxxi) revision 37182352, [strategies](https://runescape.wiki/w/Araxxi/Strategies) revision 37145092, and Module:Rotations/js revision 37168688. Supporting minion/pet revisions are recorded in the profiles and research snapshots.

Where current pages disagree, the newer boss page's explicit rule wins: duo uses the higher base enrage; the 25k threshold subtracts 50 adrenaline points (72 becomes 22); gambling uses a double-rate second pet roll. Effigies can coexist with guaranteed arrows, as explicitly stated by the current guaranteed-drop section. Main loot includes the current seeds, stone spirits and eternal magic wood spirits. The 910 unconditional rarity bug and obsolete damage/stat values were not carried across.

See resources/native950/bosses/araxxor/LIMITATIONS.md for unmeasured timings and unsupported presentation. These remain material fidelity limits, not verified authentic behavior.

Latest lifecycle checkpoint: 85 native checks PASS in out/resume-interim-gate. Replaced the direct duo death callback fixture with an actual lethal hit while cocooned. The established player receives the actual Araxxor grave/escrow, the surviving partner remains in the live encounter and cannot escape their cocoon, and the dead player has no lingering movement restriction.
