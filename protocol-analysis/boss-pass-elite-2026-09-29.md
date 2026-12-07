# Elite Dungeon boss presentation pass — 29 September 2026

This pass covers the nine bosses in the Temple of Aminishi, Dragonkin Laboratory and Shadow Reef. It uses the installed read-only OpenRS2 2721 / build 950.1 cache. Current Wiki snapshots and revision IDs are saved in `tools/boss-pass/elite-wiki-current.json`; the complete HUD/Beasts-guide scan is `tools/boss-pass/hud-structs-2721.txt`.

## Changes

All nine encounters now open the correctly named retail boss health bar when their fight begins, publish the fight's actual maximum (including Story scaling), and close it on reset/completion. Dormant bosses and adds do not steal the dungeon's bar. Normal and Story labels follow the actual `17553` client script: `1` and `-1` respectively.

| Dungeon | Boss | Current-cache HUD struct | Animation/audio change in this pass |
|---|---|---:|---|
| Aminishi | Sanctum Guardian | 40394 | Existing verified sequences/effects retained |
| Aminishi | Masuta | 40395 | Existing bindings retained; ground/clone sequence limitations remain |
| Aminishi | Seiryu | 40396 | Existing verified sequences/effects retained |
| Laboratory | Astellarn | 30478 | Still lacks verified attack/effect bindings |
| Laboratory | Verak Lith | 40151 | Still lacks verified attack/effect bindings |
| Laboratory | Black Stone Dragon | 40152 | Outrage sequence 32171, Beasts guide 28243, skeleton 4952; embedded audio |
| Shadow Reef | Crassian Leviathan | 4411 | Northern-head breath 1254, sweep 626, retreat 6752; guides 28245/28246/28831; skeleton 4999; embedded audio |
| Shadow Reef | Taraket | 4412 | Death's Swiftness 26706 and Spirit Wall 26711; guides 28836/28846; skeleton 3262; embedded audio |
| Shadow Reef | Ambassador | 4413 | Shadow Onslaught 273, guide 28886, skeleton 4997; this sequence has no embedded sound |

`Native950EliteBossVisuals` checks each typed guide relationship, the actor's idle rig, every legacy frame's skeleton, sequence family compatibility and all referenced sound archives. Sequence definitions have SHA-256 presentation pins. The southern Leviathan head uses skeleton **5000**, so northern-head animations are intentionally not sent to it. A family compatibility check alone would incorrectly permit them. No guessed sound IDs or duplicate explicit audio packets were added.

Independent review found that final-phase Taraket rotation 60 can start Death's Swiftness and Spirit Wall together. They are now serialized: Spirit Wall keeps its six-tick pinned animation duration, then Swiftness plays only if the encounter generation and ranged state are still valid. Six new checks drive this overlap through the actual combat tick, decode both animation packets, reject early Swiftness and verify cancellation after leaving ranged mode. The Shadow Reef suite passes 107 checks; the separate Elite visuals suite passes nine.

Laboratory incoming damage now rejects a source outside the individual boss chamber, matching its existing attack admission rule and the Shadow Reef rule. Existing published mechanics, damage values and reward rules remain in place. Conflicts between strategy estimates and main-page numeric profiles were not silently resolved by inventing values.

## Evidence and limits

- [Temple of Aminishi strategies](https://runescape.wiki/w/Temple_of_Aminishi/Strategies), revision 37172844.
- [Dragonkin Laboratory strategies](https://runescape.wiki/w/Dragonkin_Laboratory/Strategies), revision 37150811.
- [Shadow Reef strategies](https://runescape.wiki/w/The_Shadow_Reef/Strategies), revision 37174109.
- The current main boss page revisions are retained in the snapshot, including Seiryu 37156458, Astellarn 37152305, Verak Lith 37160711, Black Stone Dragon 37152310, Leviathan 37158903, Taraket 37160770 and Ambassador 37173523.

This is **partial audiovisual completion**, not a claim that all nine encounters now match retail visually. Astellarn/Verak attacks, southern Leviathan animations, several auto-attacks/projectiles, exact telegraph geometry, travel timing and auxiliary meters remain unverified. The pre-existing module `LIMITATIONS.md` files still describe mechanical approximations (for example Taraket crystal travel, Ambassador fragments/hand-orb travel and dungeon barriers). Their blanket statements that all ED2/ED3 HUDs and animations are absent are superseded only for the exact rows above.

The native encounter acceptance programs now assert all nine HUDs and scaled maxima. A separate `Native950EliteBossVisualsAcceptance` verifies the seven recovered roles and their actual encrypted `NPC_INFO` sequence blocks. These checks cannot certify on-screen animation appearance or audible playback in a running client; client visual/listening QA remains outstanding.
