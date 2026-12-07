# QUESTS10 pass - ten quests (3 Oct 2026)

Ten RS3 quests implemented natively on the QUESTS100 quest foundation. Ten parallel agents started them; they ran out
of usage partway, and the work was finished inline in a resume session the same evening.

| quest | key | module | acceptance (own branch) |
|---|---|---|---|
| Necromancy! | 332 | Native950QNecromancy | PASS, 1,210 checks |
| Witch's House | 109 | Native950QWitchsHouse | PASS, 1,081 checks |
| The Blood Pact | 170 | Native950QTheBloodPact | PASS, 964 checks |
| Gunnar's Ground | 17 | Native950QGunnarsGround | PASS, 1,589 checks |
| Bar Crawl (miniquest) | 279 | Native950QBarCrawl | PASS, 1,071 checks |
| Waterfall Quest | 50 | Native950QWaterfallQuest | PASS, 1,630 checks |
| Murder Mystery | 78 | Native950QMurderMystery | PASS, 1,430 checks |
| Elemental Workshop I | 37 | Native950QElementalWorkshopI | PASS, 1,088 checks |
| Sea Slug | 94 | Native950QSeaSlug | PASS, 1,219 checks |
| Biohazard | 21 | Native950QBiohazard | PASS, 2,084 checks |

Per-quest reports: `reports/quests10/<name>.md` (stages, placement, rewards, limitations, shared edits, PASS line, live checks).

## What the resume session found and fixed

- **Where the agents stopped:** Gunnar's Ground and Murder Mystery passed. Bar Crawl passed, with its JUnit test
  uncommitted. Waterfall, Elemental Workshop I, Sea Slug, Witch's House and Biohazard had draft acceptances.
  Necromancy! had no acceptance. The Blood Pact had only an uncommitted module and world draft.
- **Waterfall Quest:**
  - The 950 map splits the land mound with a river tile, so the rope reaches the rock from where the raft lands.
  - The agent's edit had flipped 34 line endings in `Native950Interactions`. They were restored, so only the real
    changes remain.
- **Biohazard:**
  - The watchtower fence has no walkable face, so it gets a stand tile. This uses Waterfall's `approachItem` hook;
    the branch merged `q/waterfall-quest`.
  - King Lathas pays an owed reward and then continues with his own lines.
  - The out-of-space message is now sent for multi-item hand-overs.
- **Necromancy! and The Blood Pact:** a follow-up conversation started from a clicked NPC that the step itself
  replaces was closed by the router after one page. The router ties the conversation to the clicked NPC. These
  conversations now open on the next tick, and the cultists are removed only after the conversation ends.
- **The Blood Pact:** the conversations (`Native950QTheBloodPactTalk`), the cache pins and the acceptance were all
  written in this session.
- **Combat engine (follow-up in the same session):** an Attack on an NPC whose contact sides cannot be walked to was
  dropped. Caitlin across the chasm was the case. Now a ranged or magic attacker walks to the nearest reachable tile
  in weapon range with a clear shot (`Native950MeleeCombat.Access.approachRange`). Melee and reachable targets keep
  the old path.
- **Acceptance fixes (no behaviour change):**
  - Checks that ran before a multi-page box was continued.
  - The area-loot window that opens when other items lie within seven tiles.
  - The combat owner, which the kit only attaches inside `kill()`.
  - Weapons whose 950 backpack option is "Convert" rather than "Wield".
  - The XP lock, which is session state.
  - Quest points counted before the prerequisite was completed.

## Shared edits (all marked `QUESTS10 <quest>`)
- **Native950QuestModule / QuestHooks:**
  - `reachesNpc`, `approachItem` (waterfall).
  - `afterTeleport`, via `ControlerManager.magicTeleported` and `Native950QuestRegistry.afterTeleport` (biohazard).
- **Native950Interactions (waterfall):**
  - A conversation stays open within a module's approach range.
  - The NPC route uses a fixed tile when the module reaches the NPC from range.
  - Item-on-object walks to the module's stand tile.
- **Native950LightSources:** the Fishing Platform's damp tinderbox (sea-slug).
- **Native950MeleeCombat (the-blood-pact):** `approachRange` and `attackRange`, used where the contact-side approach fails.
- **Native950Rituals.starterKit:** Sostratus's free kit follows Necromancy!, with veterans exempt, and is robes-only
  after the quest (necromancy).

## Gates
See the bottom of this file (filled in after the merged batch).

## Gate results (merged tree 03eed1c + fixes, 3 Oct 2026 evening)
- Full batch: 901 `Native950*Acceptance` programs (gate.sh, 4 parallel) on the frozen merged classes.
  - Every failure was rerun on the baseline (eda5193, out/base).
  - The first error of each was compared, with log noise lines filtered out.
- Regressions found and fixed:
  - Witch's House's Nora scan dereferenced a null NPC-index list when Taverley was not loaded. The quest module was
    isolated, and the hook ledger failed in The Dig Site and both Desert Treasure branch fixtures.
  - `Native950AchievementQuestsAcceptance` counts 36 audited quests now (26 + 10).
- After the fixes: 94 programs fail, each with the same first error on the baseline. The known 56-entry list predates
  about 108 programs; many of those need a save-dir argument that the gate does not pass.
- Two known failures now pass: `Native950NecromancyAcceptance` and `Native950SessionAdmissionAcceptance`.
- Several programs (Grand Exchange, Grouping) print "PASS" mid-line and exit 0. They pass, although gate.sh's summary
  counts them as failed.
- JUnit: 3,726 tests with 6 failures, the same six as the baseline's 3,712/6 (`Native950CityPopulationsTest`
  x2, `Native950BindingsTest` x4).
