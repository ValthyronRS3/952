# TOP50 round 2 - world NPC restoration, the shop facing bug, and the rest of tiers 1-2

21 September 2026. Working project only: `<project>`. `950OpenSource` was not
touched and still needs its own refresh. Entry #49 remains DO NOT ATTEMPT. Quest content was
explicitly out of scope this round at the user's instruction.

This round answers two things the user reported from live play, and finishes the remaining tier 1-2
work from `HANDOFF-TOP50-TIER12-2026-09-21.md`. Ten streams, each audited, implemented and then
adversarially verified; 527 claims checked, 56 refuted and fixed.

## 1. The NPC regression: found, and it was not a regression from the last pass

**The report:** "what happened to all of the npcs in the game world? there was a major regression.
the whole game world used to be covered with npcs that were referenced from the rs3 wiki."

**The cause.** The tree holds eleven wiki-derived NPC overlay populations - a bulk loader covering 34
areas, plus dedicated ones for Lumbridge, Varrock, Falador, Ardougne, Al Kharid, Edgeville, Rellekka,
Taverley, Yanille and Havenhythe. Every one has a working `populateRegion`. **Not one had a single
production caller**; only tool probes called them. `Native950World.drainSpawnRegions` called
`Native950ModernAreas` and nothing else, which is why Anachronia, Menaphos, the digsites and Um had
NPCs and the cities did not.

Worse, each class also declares a **full-takeover** rule: "in my regions, refuse the legacy
`spawns.json` rows, because my wiki rows own this area". So the towns were emptied from both sides.

This is the same shape as the audit's four known gaps (world item spawns, transcripts, Spirit Trees,
restoration portents) - a helper that exists and is never called. The audit checked the modern areas,
found them wired, and never checked the overlays.

**It predates the previous pass.** The spawn yield is byte-identical region for region on the
pre-pass build (`temp/top50/out/baseline-logs/Native950WorldAcceptance.log`).

**What was done.**
- New `Native950CityPopulations` is the single production caller for all eleven tables, owning
  placement order, cross-table dedupe, per-area failure isolation, counters and pin verification. It
  runs from the region-load hook after the modern areas and before the legacy spawn pass.
- **Hybrid takeover instead of whole-region takeover.** A strict takeover deleted 2,506 legacy
  placements in the covered regions and only re-placed some of them, which for 96 regions was the
  wrong direction. The rule now suppresses a legacy row **only when an enabled wiki table re-places
  that same identity in that same region**, which restores 595 placements a whole-region rule would
  delete (fishing spots, wisps, the Warriors' Guild cyclopes, giants, Hunter creatures). The old
  behaviour is still available behind a property.
- **The authored ceiling.** It was 2,048 and `addAuthoredNpc` **throws** at it. Nothing ever frees an
  authored NPC, so the roster is cumulative over uptime and a world tour eventually asks for the whole
  corpus. Raised to **16,383** against a measured corpus of 13,550 placeable rows.
- **A serious latent bug fixed on the way:** thirteen owners called `addAuthoredNpc` with no catch,
  all from the region drain, and the world thread's own `catch (Throwable)` **closes every live
  session**. One region entered past the ceiling would have disconnected the entire server rather than
  skipping one NPC. The refusal is now absorbed and counted per owner.
- **Cold table load 32.7 s -> 667 ms**: the bulk loader was re-reading its pin file once per row.

**Coverage now.** 13,565 authored overlay rows, 13,550 placeable after cross-table dedupe, across 684
regions. A scripted tour of 286 regions places 7,079 authored NPCs with 9,304 of headroom. Lumbridge
region 12850 places all 79 of its table rows and Varrock 12853 all 60, each **decoded out of the
encrypted NPC_INFO frame** at their exact tiles, not counted at the loader.

**A premise of mine was wrong, and the stream refuted it.** I told the coverage stream that only 37%
of legacy `spawns.json` rows survive the identity gate. That figure came from the regions one
acceptance happens to load. Measured across the whole file it is **7,711 of 9,096, 84.8%**. The
report carries the per-id table.

**New coverage beyond the towns:** 43 new area tables, **8,373 countryside rows over 2,386 pinned
identities** - Gnome Stronghold, Feldip, Karamja, Trollweiss, the Kharidian Desert, Mort Myre,
Meiyerditch and Darkmeyer, the Wilderness, Mos Le'Harmless, the Arc, the Isle of Dinosaurs, Entrana
and more. Tiles come from wiki map pins, identity from the infobox, every id name-checked against the
cache and SHA-256 pinned.

## 2. The shop facing bug

**The report:** "when I trade a shop keeper and then click away my character faces the shop keeper the
whole time they are walking away."

The root cause is deeper than a missing close hook: `setNextFaceEntity` also writes `lastFaceEntity`,
which `Entity.processMovement` **re-aims at every tick for ever**. Clearing it when the shop window
closed would not have fixed it, because walking does not close the shop in this engine.

New `Native950FaceLock` records the lock and ends it on the first tick the player leaves the tile they
took it on, on a queued teleport, when the target leaves the world, and at session close. The shop
also only takes the lock once the screen is really up, and `Native950ShopTransactions` gained the
unbind counterpart `bindMerchant` never had. **Thirteen other native features held the same
never-released lock** and were fixed with it. Proven on the wire: `Native950ShopFacingAcceptance`
drives a real Trade, sees the face-entity locked in the frame, clicks the ground, and asserts the
clear mask on the first moving tick.

## 3. The rest of tiers 1 and 2

- **#1 Navigation.** Destination table 154 -> **328 rows**, placements answered 145 -> 317, pinned
  object ids 124 -> 245. A map-evidence pair discovery probe found 105 mutual underground pairs. It
  also found a real defect: the scan filter excluded every **trapdoor**, because "Trapdoor" contains
  "door". Gated passages now carry a requirement column instead of being skipped.
- **#4 Potions.** Stamina, Extreme cooking, Summoning renewal, Harvest, Charming and Spirit attraction
  are implemented, each on a real host system; a reusable timed non-combat boost replaced the
  approximation that decayed extreme skilling potions a level a minute instead of holding for six.
- **#5 Prayers.** **Overhead prayer icons are bound**: the head-icon player-update block was derived
  from the client binary as mask 0x800, and the 947 candidate 0x1000 was refuted as a client-side
  no-op. Proven from independently decoded PLAYER_INFO frames. All thirteen Necromancy prayer rows got
  engine numbers and wiki effects; Superheat Form and the adrenaline leeches are live.
- **#6 Dialogue.** 353 of the 463 mute placements resolved to their own wiki page, 106 shipping as new
  identity-keyed conversations (the cache calls seven different NPCs "Bartender", so conversations are
  now keyed by id, not name). Mute placements 463 -> 357.
- **#7 Death.** Overflow storage on a second death at ten times the fee with the wiki's 50-stack cap;
  gravestone tiers read from the cache's own enums and NPC params; item-protection signs, portents,
  powder and fury shark; and the **gravestone timer HUD is bound** - interface 1483 into the cache's
  Death Status slot, driven by one ordinary varbit write.
- **#9 Abilities.** The contract gained a style dimension, so ranged and magic basics are registered
  (Piercing Shot, Binding Shot, Ricochet, Impact, Combust and the rest) with per-style ability damage,
  loadout, animation key and hit look, instead of the melee-only special-casing that blocked them.
- **#10 / #11 Combat data.** **MAP_PROJANIM was derived from the client binary** - opcode 114, a
  20-byte layout matching the legacy field order - and declared in the protocol. There is still **no
  writer**, because no creature's projectile graphic id is verifiable on this revision, and nothing
  was guessed. 1,543 legacy rows corrected against the wiki with per-row citations. 225 creatures
  retyped so damage type and reach are separate concerns.

## Verification

**Gradle gate: 221 suites, 2,203 tests, 0 failures, 0 errors, 2 pre-existing skips.** The two skips
are the long-standing `Native950QuantityInputTest` and `Native950VarWireTest` ones.

Acceptance batch results are in `logs/r2-batch.log` with per-program logs
`logs/top50-tier12-Native950*.log`. The six pre-existing failures recorded in the previous handoff
were each proven identical on the untouched pre-pass build and are tracked there, not here.

**Merge decisions made by hand**, each committed separately from the streams:
- Two streams claimed save feature tag 20. Death keeps 20, shop shelves took 21. Tags now: 17 quick
  prayers, 18 action bar, 19 potion timers, 20 death extras, 21 shop shelves.
- Two streams raised the authored ceiling from their own measurements (8,191 and 16,383). The larger
  wins, because it is the one measured against the merged corpus.
- Three shared tests measured or pinned things the merge moved: the bindings fixture did not know the
  grave-timer HUD (added from the real cache, including a new slot mode on the fixture probe); the
  city-population test measured only the original 34 areas and silently stopped covering most of the
  corpus; and several counts were re-measured on the merged tree rather than adjusted to fit.

## What remains, and one thing to watch

**A likely live bug, found but not fixed.** On a **restored profile** something on the restore path
writes a varbit straight to the channel while the session is still being constructed, before the
transport is installed in the pipeline, so the packet leaves unframed and unciphered. A new profile
never hits it; a returning player's restored varbits go into the same hole. The safe fix has to buffer
those writes rather than reorder the transport, which is an admission-sequence change in the session
area and was correctly left rather than rushed. `Native950NpcSmoke` reproduces it.

Still open on tiers 1-2: projectile emission needs a verifiable per-creature graphic id; Revolution and
the cooldown overlays need varbit semantics that are still unverified; 110 NPC names remain mute;
Death's Office still needs instancing; and 13 placed merchants have no wiki store.

## Deployment

Deployed jar SHA-256 `71d18541a57bcecfa536ecc414b41cd70400fc5314ce59923c24b3fb476dd119`; built and
installed match. Lobby rebuilt. Server PID 23368 listening on 127.0.0.2 ports 80, 8950 and 43650;
client PID 16156. Query fresh process identity rather than trusting these.

**One launcher change was needed.** `Native950ShopStockLimits.verify()`, new this round, reads
`data/items/shops.json` as well as the cache, so `Native950Shops.verifyCacheBindings()` threw
"No data root" inside the cache-preflight JVM, which `Start-950Server.ps1` launched without
`-Dvalthyron952.data`. The preflight correctly refused to start the server. The launcher now passes
the preflight the same data root it already computes and validates for the server, which
strengthens the gate rather than weakening it: the preflight exists to validate content before
login can reach it, and the shop stock grid is content. A copy of the edited launcher is kept at
`temp/top50/Start-950Server.ps1`, since the project root is outside the scratch repo.

The primary character file changed between turns (the user played), so the pre-pass profile backup
is stale by design and must not be restored over it.

**No live signed-in verification was done this round.** Everything above is proven at compile, unit,
encrypted-frame and session level.
