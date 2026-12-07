# TOP50 stream `combatdata` audit - 20 September 2026

Goals: **#11 Combat data for modern monsters (the max-hit unit defect)** and **#10 Ranged and
magic NPC attackers**. Baseline commit e92f813. All paths project-relative to the worktree.

## Method

Read the audit row, `HANDOFF-950.md` ("Items 11, 12 and 7"), `HANDOFF-NEXT-AGENT-2026-09-20.md`,
`reports/top50-combat-2026-09-19.md`, `reports/top50-npc-combat-coverage.json`, and the source in
`game/com/rs/game/player/client/Native950{NpcCombatCatalog,MeleeCombat,Hits,NpcCombatProfile,
ModernAreaAcceptance,RestlessGhost,Hitbars}.java`, `content/com/rs/game/player/combat/rs2/
Rs2CombatFormula.java`, `network/com/rs/network/protocol/modern950/Native950{Player,Npc}Masks.java`,
`npc/com/rs/game/npc/NPC.java`. Ran two cache probes (`MaxHitParamProbe`, `CombatDataAuditProbe`)
against the read-only 950 cache and the target acceptance/JUnit baselines. Wiki values from the RS3
wiki infobox and the `Infobox monster` Bucket schema; cache values from NPC params 641/965/14/26/2865.

## (a) Defects

### D1 - #11 max-hit unit defect (CONFIRMED, arithmetic + baseline)

The modern dinosaur/Anachronia rows in `data/npcs/combatDefs.json` author `maxHit` in **displayed
life-point units** (Feral 1224 = the wiki max hit in LP), whereas the engine's NPC damage path
treats `profile.maxHit` as **engine-HP units** (like every legacy row). The chain
(`Native950MeleeCombat` line 445):

```
damage = scaleDamageForValthyron(rolls.damage(profile.maxHit / 10))   // = floor(maxHit/10)*10 at max roll
displayedLP = engineDamage * 10                                       // Native950Hits.LIFE_POINTS_PER_ENGINE_HP
```

For the Feral dinosaur `maxHit=1224`: `scaleDamageForValthyron(1224/10)=scaleDamageForValthyron(122)=
1220` engine HP, shown as **12,200 LP** - about **10x** the wiki max hit of 1,224. For a legacy
goblin `maxHit=16`: `scaleDamageForValthyron(16/10)=10` engine HP = 100 LP, which is the intended
legacy behaviour. So the defect is specific to the rows authored in LP units, exactly as the audit
suspected. It is now reproducible arithmetically and by decoding a real hit (see the report).

The units differ by **source**, not magnitude: legacy `combatDefs.json` rows are already engine
units; the eight modern rows (26559-26562, 26565 melee; 26563, 26566, 26567 ranged/magic) are LP.
Cache cross-check confirms the LP reading: param 641 = LP x 10 for every modern row (Feral
641=12240=1224x10), so the wiki value is not a transcription error.

The Restless Ghost warlock adapter is unaffected: it takes the `questDamage != null` branch, which
bypasses line 445 entirely, and its `maxHit = param965/100` is already sub-ten engine units.

### D2 - `Native950ModernAreaAcceptance` fails at baseline (CONFIRMED)

`t5_run combatdata Native950ModernAreaAcceptance <data>` fails at `combat()` line 250:
`AssertionError: A ranged/magic Slayer creature must stay inert: 26563`. Item 10 lifted the
non-melee admission gate in `Native950NpcCombatCatalog` (RANGE/MAGE are now admitted), so the three
Anachronia creatures (Lampenflora 26563, Luminous snaggler 26566, Liverworts 26567) are now
admitted and armed as ranged/magic attackers - but the acceptance still asserts they are inert. The
acceptance is stale relative to item 10 and must be reconciled: items 10 and 11 are one item.

### D3 - aggression combat-level threshold off by one (CONFIRMED, minor fidelity)

`Native950MeleeCombat.acquireTarget` excludes a candidate when
`combatLevelWithSummoning >= profile.combatLevel*2`. The wiki ("Aggressiveness", "With level")
says a monster is not aggressive to players who are "double that monster's combat level plus one"
(a level-51 moss giant stops being aggressive at combat level 103 = 2x51+1, so it is still
aggressive at 102). The engine excludes at 2x (should exclude at 2x+1). Off by one.

### D4 - no time-based tolerance in the native combat loop (CONFIRMED, gap)

`acquireTarget`/`available` have no "docile after ~5-10 minutes in the area" tolerance
("Aggressiveness", "Over time"). Newly-acquired encounters run until the player leaves; there is no
residence timer, so a player standing among aggressive NPCs is attacked forever.

## (b) Missing content the framework can support

- Reconcile the three placed Anachronia ranged/magic attackers as admitted (D2).
- Aggression fidelity: the combat-level rule (D3), a bounded residence tolerance (D4), and
  end-to-end proof (unprovoked attack, non-aggressive silence, disengage on leaving range/plane).
- Per-creature audit of the 146 ranged / 226 magic accepted profiles against the wiki. Probe
  `CombatDataAuditProbe` recorded 372 accepted ranged/magic rows and 22 placed ranged/magic-class
  NPCs with an Attack option but **no** `combatDefs.json` row (Gnome 67/68, Gnome troop 479/480,
  Dagannoth 1338-1340/2456, Scabaras 6773/6776/6778, grotworms 15461/15462, Cadarn 19814-19820,
  Sunfreet 15222, TokHaar-Mej 1263, others). These are candidates for bounded row additions where
  the creature is actually placed and the wiki publishes its stats.

## (c) Out of reach and why

- **Projectiles / graphics (MAP_PROJANIM).** `Native950PacketDispatcher` refuses `sendProjectile`,
  `sendStillProjectile`, `sendTestProjectile` with `"MAP_PROJANIM unverified"`.
  `protocol-analysis/systems-gap-research-2-950.md` states plainly the projectile packet wire layout
  is not established, and lists "verify MAP_PROJANIM first" as the blocker for item 10. The verified
  `ServerPacket` table in `Native950Protocol` contains no projectile/spot-anim-at-tile opcode, and
  the read-only OpenNXT sources expose no `MapProjAnim` encoder. **No verified opcode + field order
  exists**, so projectile emission cannot be implemented without guessing. Ranged/magic NPC hits
  therefore land without a drawn projectile, exactly as the melee port lands hits without invented
  attack animations. Documented, not built.
- **Exact 1,224-LP display.** Hit-marks carry engine damage x 10, so displayed LP is always a
  multiple of 10; the classic pre-EOC damage roll is coarse. The fix lands modern rows within the
  engine's existing approximation of the wiki value (Feral 1,220), not on an exact 1,224 the wire
  cannot represent.
- **Special/encounter-script attackers** (dragons' dragonfire, KQ, bosses) stay refused with
  "special attack style requires an encounter script" - unchanged, out of scope.

## Plan (priority order)

1. **Part A - units (surgical).** Declare the eight LP-unit rows in a new stream-owned
   `Native950ModernCombatData` (wiki citations + SHA-256 pins + a param-641 cross-check). Normalise
   `maxHit` LP->engine at the single resolution point in `Native950NpcCombatCatalog`; roll it as
   engine HP directly in `Native950MeleeCombat` for those declared rows. Legacy rows and the warlock
   are byte-for-byte unchanged. Prove with a deterministic acceptance that decodes the hit frame
   independently of `Native950Hits` and compares displayed LP + the NPC hitbar to the wiki.
2. **Part B - aggression.** Fix D3, add a bounded residence tolerance (D4), reconcile D2, and prove
   with an encrypted-input acceptance.
3. **Part B - per-creature roles.** Audit a 30+ wiki sample, fix systematic defects that are safe
   and bounded, regenerate `reports/top50-npc-combat-coverage.json`.
4. **Part B - projectiles.** Document as out of reach with the evidence above.

## Regression set

`Native950ModernAreaAcceptance` (currently failing - D2), `Native950RestlessGhostAcceptance`,
`Native950MeleeAcceptance`, `Native950MeleeFourthPassAcceptance`, `Native950LifeSignsAcceptance`,
JUnit `Native950MeleeCombatTest`, `Native950NpcCombatProfileTest`, `Native950HitbarsTest`
(baseline: 63 JUnit tests OK).
