# TOP50 round 3 - the login defect, projectiles, and dynamic regions

21 September 2026. Working project only: `<project>`. `950OpenSource` was not
touched and still needs its own refresh. Entry #49 remains DO NOT ATTEMPT. Quest content was out of
scope at the user's instruction.

Ten streams, each audited, implemented and then adversarially verified. **552 claims checked, 63
refuted**; every refutation fixed or recorded. All ten verdicts were ACCEPT_WITH_FIXES with no
blocking item. Baseline `6761b31`.

## The three that mattered most

### 1. The live login defect was bigger than reported, and it was losing quest progress

Round 2 found that "something" wrote a varbit to the channel before the transport was installed.
Measured properly with a head-of-pipeline recorder: on a **restored** profile, **eleven packets** left
unframed and unciphered - four `VARBIT_SMALL` and seven `VARP_LARGE` - and they all came from one
stack:

```
Native950World.attachOnWorld -> new Native950Session(...)
  Native950Session.<init> -> Native950PlayerBinder.restore
    Native950SkillProgress$V5.restore -> Native950QuestRegistry.publish
```

Those eleven packets are the quest publishers: Druidic Ritual, Sheep Shearer, Witch's Potion, The
Restless Ghost, Goblin Diplomacy, Vampyre Slayer, and the quest-points varp. **A returning player's
journal read "not started" with 0 quest points while the server held the real stage.** That is a
visible, live bug, not a theoretical one.

Fixed with a bounded admission buffer installed ahead of the transport: writes made during session
construction are held, the login frames are admitted, then the buffer flushes in order. Independently
re-measured by the verifier: 11 unframed packets at the baseline, **0** on the fix, and the
fresh-profile admission burst is **byte-identical** to the pre-fix dump (5,212 bytes, same SHA-256,
empty diff on both the hex and the decoded frames). That last check is what proves the fix did not
disturb normal logins.

### 2. Projectiles: the id was in the cache all along, in a different table

Round 2 proved no NPC definition carries a projectile graphic id, across all 7,822 attackable
definitions and all 119 parameters on them, and correctly refused to guess. That was **the right
measurement of the wrong table**. This round found parameter **2940**, carried by **752 named item
definitions and 26 named spell structs** - and by zero NPC definitions, which is why the previous
sweep found nothing.

`MAP_PROJANIM` (opcode 114, the 20-byte body derived last round) now has a writer, emitted as the
zone-selection pair with a graphic sentinel and every out-of-range field refused. **Six creature ids
ship with three projectiles**, and each number has **three independent sources agreeing**: the cache
publishes it on a named item, the wiki says in prose that the creature attacks with that thing, and
the legacy row corroborates. The projectile is an optional per-row field on the combat profile backed
by a pinned resource table, so adding creatures later is data, not code.

### 3. Dynamic regions: the blocker is gone, and Death's Office is real

`REBUILD_REGION` has been refused as unverified for the life of this project, and it is what blocked
#7's Death's Office, #19 houses and #47 procedural floors. It is now **derived from the client binary**
(opcode 5, size -2, with a full field walk), emitted, and consumed by a real instanced room:
`Native950InstanceRegion` copies collision from the source squares, and ownership covers entry, exit,
logout, death, teleport and shutdown with no leaked region, NPC or roster entry.

**Death's Office is built on it** - a private copy of the real office with Death in it - replacing the
chatbox that stood in for it. The escrow's ownership rules are untouched; only the presentation
changed.

## The rest

- **#9 Abilities.** The buff bar (284) and debuff bar (291) are bound in the slots the cache's own
  enum names, so cooldowns, buffs and stacks finally display. Channelled abilities work on the cache's
  own hit table (Flurry, Assault, interruptible). Berserk works. The stream also **corrected a
  previous round's refusal**: the force-movement frame is verified after all, and the report names
  what is actually missing instead.
- **#5 Prayers.** Two real defects in last round's overhead-icon work, both from the 910-to-950 port
  of the per-viewer suppression and both invisible on a quiet fixture - they only appear in a crowded
  region, which is what the world now is. Eclipsed Soul and Fortitude implemented; four other prayers
  refused **because the wiki itself gives no magnitude**, which is a better reason than the previous
  round's.
- **#6 Dialogue.** Conditions compiled rose from 271 to over 1,050 of 2,563. "Enough money" branches
  now resolve their amount from the page in three evidence tiers, covering 454 of 485 occurrences. A
  defect fix on the way: coin guards counted only the backpack, not the money pouch, which is not what
  the engine means by having money.
- **#1 Navigation.** Two-ended crossings are now expressible - one placement and one option can carry
  two rows, chosen by which bank the player stands on - and **seven one-way passages that stranded
  players** were closed.
- **#14 Spawns.** Per-item respawn timers from wiki-published values replace the single shared timer.
- **#3 Shops** and **#2 decoder tooling** continued their remaining lists.

## Verification

**Gradle gate: 229 suites, 2,283 tests, 0 failures, 0 errors, 2 pre-existing skips** - green on the
first attempt, which had not happened in the previous two rounds. Acceptance batch results are in
`logs/r3-batch.log`.

One merge conflict, in `Native950OffensiveAbilities`: the abilities stream made the cooldown and
Bloodlust writes Berserk-aware while the prayers stream added the Eclipsed Soul critical hook to the
same lines. Both were kept. No save feature tag collision this round; tags remain 17 quick prayers,
18 action bar, 19 potion timers, 20 death extras, 21 shop shelves.

## Deployment

Deployed jar SHA-256 `83e7c77944159674be7450beedaa6f79d1698a586432ca8659ea7755191d3a8d`; built and
installed match. Lobby rebuilt. Server PID 6112 listening on 127.0.0.2 ports 80, 8950 and 43650;
client PID 10248. Query fresh process identity rather than trusting these.

Acceptance batch: **142 passed, 5 failed of 147**. The five are the long-standing pre-existing
failures (Destroy, Rewards, InventionFourthPass, MagicFourthPass, WitchsPotion) and each was
re-checked against the untouched pre-pass build this round: byte-identical assertions, so none of
them comes from this work. They remain flagged for a turn of their own.

The cache preflight reported two things worth noting as it passed: the shop grid now audits 324
stores, and **the 87 world item spawn rows that were excluded as void map squares are seeded** -
the spawns stream found they were authored in the wiki's Havenhythe frame and offset by
(-704,-1792), verified against 22 map squares.

## What remains

- **Still no live signed-in verification of anything.** Every round has said this and it is now the
  dominant risk: three rounds of work are proven at frame and engine level and have never been seen
  rendered.
- **Instancing:** everything ships at rotation 0. Rotations 1-3 are encoded and built but a
  multi-tile loc's anchor under rotation follows an inherited 910 convention this project cannot check
  against the 950 client. An unclean shutdown can also strand a character in an instance - worth
  fixing before #19 or #47 build on this.
- **Projectiles:** six creatures have verified ids. Everything else still lands hits without one.
- **Quest publishers still write to the raw channel.** They are safe now because the buffer holds
  them, but routing them through the facade is a separate, larger change.
- Auto-attack adrenaline refused a third time, with a third independent reason. No number was guessed.
