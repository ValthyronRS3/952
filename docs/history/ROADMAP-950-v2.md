# ROADMAP 950 v2 — comprehensive audit and forward plan

Written 2026-09-17. Supersedes `ROADMAP-TOP50.txt` (2026-09-14), which predates the
fairy-ring/spirit-tree, music-unlock, placeholder, portent, poison-dip, defender,
skilling-pet and recolour work and several of whose items are now done.

**Method.** This roadmap is evidence-based, not aspirational. It audits:
* the 363 `Native950*.java` classes and 76 `*Acceptance` programs in `Valthyron952`;
* all ~60 skill/system reports under `Valthyron952/reports/` (every explicit
  "out of reach / not ported / deferred" line was extracted: 589 of them);
* the native refusal surface (130 hard refusals in `Native950*`);
* the protocol layer (`Native950PacketDispatcher`, `Native950Actions`,
  `Native950Protocol`) and the UI binding table;
* the legacy 910 tree `C:\Users\developer\Desktop\Valthyron-PS`, to separate
  "legacy-only, needs a native route" from "does not exist";
* the live game via https://runescape.wiki (counts and destination tables).

Effort: **S** <1 session · **M** 1–3 · **L** 3–10 · **XL** multi-week.
Tags: **[RE]** needs binary reverse-engineering · **[IMPL]** needs code on derived
ground · **[DATA]** needs wiki/cache harvesting.

---

## 1. Where the project stands

A very complete **single-player skilling sandbox**: all 29 skills train with cache-verified
data and 76 acceptance programs; lodestone/fairy-ring/spirit-tree/standard-spell travel,
Dungeoneering chambers, banks, shops, ground items, drops, a quest journal, hundreds of
authored NPCs, and a working native client over the 950 protocol.

What it is **not** yet: an MMO or an adventure. Everything social or economic is dead,
one quest of ~276 is playable, no boss encounter or minigame exists, prayers do nothing
in combat, and there are no abilities, no item loss on death, and no ranged/magic enemies.

### At a glance

| Area | State | Headline evidence |
|---|---|---|
| 25 of 29 skills | **MOSTLY** (training + most mechanics) | per-skill reports; `reports/*-audit.md` |
| Construction / Dungeoneering / Invention | **PARTIAL** | POH absent; procedural floors infeasible; augmentation absent |
| Prayer | **TRAINING-ONLY** in effect | `Native950PrayerBook` wired, but native damage never checks protection and boosts are unused |
| Melee/Ranged/Magic/Necromancy auto-attack | **Working, retail-accurate** | 2,608 weapons; arrows/bolts fire; 20 spells; conjures |
| Abilities / adrenaline | **Absent** | no native consumer; `adrenaline` exists only in unrouted legacy classes |
| NPC combat styles | **Melee only** | 2,115 melee rows admitted, **792 ids refused by style** (276 MAGE, 193 RANGE, 322 SPECIAL) |
| Special attacks / NPC specials / aggression | **Absent** | params 4332–4334 decoded, unread; `aggressivenessType` unused |
| Projectiles / object anims / ground spotanims | **Refused** | 5 strict opcodes; actor spotanims *do* render |
| Death | **Items always kept** | `Native950MeleeCombat` recovery says "Your items have been kept" |
| Bosses / minigames | **Browser only** | 58 + 176 rows; 0 combat rows, 0 playable, 186 legacy scripts unreachable |
| Quests | **1 of ~276** | Cook's Assistant; journal is an honest browser |
| Social (chat/friends/clans) | **Dead** | 18 strict egress refusals; inbound chat decoded then dropped |
| Trade / GE | **Dead** | player options decoded but never dispatched; GE offer + input varcs unrefused |
| Clues / POH / D&D / achievements | **Legacy-only or absent** | zero native references |
| Shops | Screen works; **0/131 know their NPC** | 81 ids hand-wired, 50 unreachable |
| Drops | **860 of 2,397 spawned ids (36%)** | `data/npcs/drops.json` 1,089 rows; intersection measured, not assumed |
| World population | 629 regions with rows of 10,332 scanned | cities + 8 modern areas solid; rest mostly empty |
| Interfaces | 1,947 readable; **10,800 components (10.4%) decode partially** | ops/script hooks in the unread tail |
| CS2 | **950 opcode table underived** | 947-era disassembler desyncs (script 6793: 315 vs 159) |

---

## 2. The keystone: protocol reverse-engineering

Five unverified protocol families gate most of the remaining work. **Do these first**;
almost every later tier is cheaper after them.

### P1. 950 CS2 opcode table — [RE] L/XL
The 947-era disassembler desyncs on 950 scripts (`tools/cs2_950_dis.py`: script 6793
decodes 315 instructions against a 159 footer; script 336 unreadable). Until the opcode
widths are derived, the server cannot drive any script that sets option text, menu ranges,
scroll extents or layout — which is why the ability book, shop header, level-up opener and
destroy/pouch introspection are all stuck.
*Unblocks:* ability book, shop layout scripts 150/1364/8862, level-up interface 1216,
archaeology collection log, quest completion scroll.

### P2. IF1 tail + format-11 type-10 — [RE] M
`IComponentDefinitions` no longer throws `if1` (all 1,947 interfaces readable), but
**10,800 components stop part-way**: the option block and late CS2 hooks are in the
unread tail (`IComponentDefinitions.java:497-508`, `tools/If1Tail950.java`). There is also
no body decoder for format-11 type-10.
*Unblocks:* every surface whose buttons live in a tail (destroy, pouches, collection log,
quest scroll, material storage).

### P3. Combat effect frames — [RE] M
`sendGraphics` (tile spotanims), `sendProjectile` family (`MAP_PROJANIM`),
`sendObjectAnimation` (`LOC_ANIM`) are strict refusals.
*Unblocks:* visible arrows/bolts/spell bolts/chinchompa arcs, dragonfire and NPC specials,
ground effects, door/lever/prop animations. Actor spotanims already work via masks — only
the tile and projectile encodings are missing.

### P4. Player head icons — [RE] S/M
Mask `0x1000` is not in `DERIVED_BLOCKS` (`Native950PlayerMasks.java:137,144`).
*Unblocks:* prayer/skull overhead icons — required before protection prayers can be read
by other players, and for any PvP.

### P5. Dynamic regions / instancing — [RE] XL
`sendDynamicMapRegion` ("REBUILD_REGION unverified"), `createWorldTileStream`,
`addSpawnedObject`, `IF_OPENSUB_ACTIVE_*` all refuse.
*Unblocks:* boss instances, Death's Office, minigame arenas, player-owned houses.
This is the single hardest item on the roadmap; treat it as a research project with its
own go/no-go, and do not let it block P1–P4.

### P6. Social + economy packets — [RE] L
18 strict egress refusals: `MESSAGE_PUBLIC`, `MESSAGE_PRIVATE(_ECHO)`, quick-chat,
`UPDATE_FRIENDLIST`/`UPDATE_IGNORELIST`, `MESSAGE_FRIENDCHANNEL`,
`CLANCHANNEL_FULL`/`CLANSETTINGS_FULL`, `CHAT_FILTER_SETTINGS`; plus
`UPDATE_GE_OFFER`, GE search and input-box varcs 2235–2237.
*Unblocks:* public/private chat, friends, clan chat, GE, price checker, any text input.

### P7. Inbound opcodes — [RE] M
7 named-but-underived opcodes (112 ground-item variant; 10/32/114 count-ints; 97/128/75
camera reports) and **65 untraced opcodes** whose framing is known from the client
descriptor table but whose sender/field list is not. Untraced frames are counted, never
decoded, so nothing breaks — but every one is a feature that cannot be built.

---

## 3. Tier 1 — combat fidelity

1. **Prayer effects** — [IMPL] M. Native damage in `Native950MeleeCombat` never consults
   the active prayer: protection/deflect do not mitigate, and stat-boost prayers are not
   applied because the loop reads raw `Skills.getLevel`. Also param 2946 (prayer bonus) is
   read into the gear summary and then unused. Wire: protection mitigation on the NPC
   attack path, `Prayer.getStatBonuses` into the native formulas, prayer bonus into the
   drain, and active-prayer highlighting (needs varps 3272/3273/3275/5859 or P1).
   *Player impact: highest single combat item after abilities.*

2. **Non-melee NPC attackers and special attacks** — [IMPL] L (+P3 for visuals, +DATA).
   792 authored ids are refused by `attackStyle != MELEE` (276 MAGE, 193 RANGE, 322 SPECIAL).
   Add ranged/magic NPC profiles (reach, projectile, `attackGfx`/`attackProjectile` from the
   legacy rows that already carry them), aggression (`aggressivenessType` is currently
   unused — monsters never aggro), and invoke the 186 legacy `npc/combat/impl` scripts that
   are initialised but never called (native NPCs throw on the legacy entry points).
   *Unblocks:* Slayer's high-level band, revenants, dragonfire, bosses-as-creatures.

3. **Abilities, adrenaline and the action bar** — [IMPL] XL (+P1 for the book).
   No native ability system exists; varp 679 is the legacy *special-attack* bar, not
   adrenaline. A working slice: adrenaline economy (gain on basic hits, spend on
   thresholds/ultimates), a small ability registry with cooldowns, Revolution auto-fire,
   and the four Powers pages (1450/1456/1459/1207/1880). Start with one style (melee) and
   6–10 abilities rather than all four styles.

4. **Weapon special attacks** — [IMPL] M. Item params 4332–4334 are decoded and unread.
   Cost from the special bar, animation from the params, effects per weapon (claws, whip,
   godswords, SGS). Cheapest large improvement to combat feel.

5. **Death: item loss, gravestone, reclaim** — [IMPL] M (+P5 for Death's Office).
   `DeathItemsManager` exists and is hydrated, and `Native950DeathAcceptance` proves the
   keep-3/keep-4/skulled-0 rules in isolation — but the live loop never calls it and prints
   "Your items have been kept." Wire the loop to the manager, then add the gravestone and
   reclaim flow. Death's Office needs P5.

6. **Projectiles and combat visuals** — [RE→IMPL] M after P3. Arrows, bolts, spell bolts,
   chinchompa arcs, dragonfire, NPC spit.

7. **Poison / venom** — [IMPL] S/M. The dip now works; nothing inflicts. Add infliction
   from poison-dipped weapons and ammo (rolls are already documented), a venom escalation,
   and a `POISON_DAMAGE` splat in `Native950Hits` (currently a counted refusal).

8. **Familiar combat** — [IMPL] M. Blocked on a real per-familiar damage table (param 641
   is *not* max hit — cow 200 vs authored 15), so harvest the wiki familiar combat stats
   first; the neutral strike seam and attack speed (param 14) are ready. Specials: 9 of 75
   ported; the remainder refuse cleanly.

9. **Magic depth** — [IMPL] M. Curse debuffs are cast but never applied; equipment magic
   damage bonus is 0; no off-hand spells; Ancient/Lunar books absent (P1 helps).

10. **Ranged depth** — [IMPL] M. Enchanted-bolt procs, bane/blackstone/splintering/Elder
    God arrows, Ava's level-50 passive, hand-cannon explosion.

---

## 4. Tier 2 — world, content and progression

11. **Quests** — [IMPL] XL (+DATA). 297 of 362 catalogue rows are varbit-driven; the
    save field and status reader already handle the range (`Native950QuestProgress`).
    Build the multi-stage varbit runner, then port quests in batches by region, using
    wiki transcripts. Enforce the requirement checks that `Native950Quests.requirements()`
    already renders but never validates.

12. **Data-driven NPC dialogue** — [DATA] L. Most placed NPCs answer nothing; every
    conversation is hand-built. Feed a dialogue table from wiki transcripts and route it
    through the existing `Native950Dialogues`/`DialogueManager` bridge. This is the
    cheapest way to make the world feel populated.

13. **Treasure trails** — [IMPL] L. A large legacy engine exists with one null-guard
    reference. Route clue item options (read/dig/emote), clue drop sources, and the
    Uri/emote steps. The completion surfaces need P1/P2.

14. **Minigames** — [IMPL] varies. Start with ones that need no instancing (Duel Arena,
    Fight Pits, Pest Control's static island, Barrows), then instanced ones after P5.
    176 browser rows exist; participation refuses today.

15. **D&D schedulers** — [IMPL] M/L. Evil Tree, Shooting Star and Demon Flash Mobs exist
    legacy-only and are excluded from bootstrap; Guthixian Cache, Sinkholes, Big
    Chinchompa, Warbands, Penguins, Troll Invasion and God Statues do not exist at all.

16. **Bosses** — [IMPL] XL (+P5). 0 of 58 browser bosses have combat rows or spawns, and
    the 186 legacy boss scripts are unreachable. Needs: combat rows (DATA), spawns or
    instances (P5), and script invocation (Tier 1.2).

17. **Achievements and Area Tasks** — [IMPL] M (+P1/P2 for interfaces). The legacy tracker
    has 66 tasks but is never constructed for native players and no native skill path calls
    `updateProgress`. RS3 Area Tasks have no data at all.

---

## 5. Tier 3 — economy and social

18. **Player trade** — [IMPL] M. Inbound player options are already decoded and simply not
    dispatched; add the `PlayerAction` branch, the request/accept flow and the 335/336
    surfaces. Cheapest MMO unlock on the list.

19. **Social stack** — [RE→IMPL] L. Needs P6. Public/private chat, friends, ignore, friends
    chat and clan chat. Until then the world is single-player.

20. **Grand Exchange** — [RE→IMPL] XL. Needs P6 (offer + input varcs). Also needs an
    economy to be meaningful; do it after trade and shops.

21. **Price checker / item value surfaces** — [IMPL] S once input/GE work; currently an
    explicit refusal.

---

## 6. Tier 4 — systems, depth and fidelity

22. **Player-owned house** — [IMPL] XL (+P5). The whole point of Construction is missing:
    no instance, no build mode, no room placement. Furniture items are craftable today.

23. **Bank depth** — [IMPL] M. Metal bank (unblocks 24 Smithing rows and 8 primal burial
    pieces), presets, transfer/destination modes. Placeholders now work.

24. **Shop ownership and coverage** — [DATA] S/M. All 131 rows have empty `npcIds`, so no
    shop can be opened from trade data; 50 ids have no call site. Bind shops to their NPCs.

25. **Drop-table coverage** — [DATA] M. 1,089 table rows cover only **860 of the 2,397
    spawnable ids (36%)**; 1,537 spawned creatures drop nothing. Harvest the rest.

26. **Transport breadth** — [IMPL] M. Gnome gliders, canoes, balloons, carpets, eagles,
    ships/charters and jewellery rubs do not exist on the native path.

27. **Music player UI, emotes, cosmetics (Wardrobe/Animations/Titles/Pets)** — [IMPL] S/M each.
    Music *unlocks* now persist; the panel is unbound. The Wardrobe is pinned and blank.
    Emotes need the 950 face id derived first (P1/P2 help).

28. **World-map travel, audio frames, RuneMetrics/Calendar/Challenges pages** — [IMPL] S/M
    each; several need P1/P6.

29. **Random events, seasonal events, world events** — [IMPL] M. 16 random-event impls exist
    and are never triggered; the seasonal manager is excluded from bootstrap.

30. **Interface completeness** — [RE] led by P1/P2; then mount the remaining pinned pages
    (abilities, achievements, collections, grouping, social, RuneMetrics).

---

## 7. Quick wins (S, high visibility)

| Item | Effort | Note |
|---|---|---|
| Wire native death to `DeathItemsManager` | S/M | delivers the risk the game lacks today |
| Weapon special attacks (melee) | M | params already decoded |
| Poison infliction + splat | S/M | dip already works |
| Shop `npcIds` binding | S | makes ~78 live shops discoverable by trade |
| Player trade dispatch | M | inbound options already decoded |
| Random-event triggers | S | 16 impls waiting |
| Music panel + emote face | S/M each | unlocks already persist |
| Curse debuff effects | S | cast path exists |
| Prayer bonus into drain + stat boosts | M | data already read |

---

## 8. Proven infeasible or explicitly out of reach — do not attempt

* **Sophanem Slayer Dungeon** — five of seven map squares are empty in the 950 cache.
* **Dungeoneering procedural floors** — `REBUILD_REGION` unverified; 0 of 13 interfaces
  decode; 60-floor ladder replaced by bounded chambers.
* **Dynamic-region instancing in general** — treat P5 as a research project with a go/no-go.
* **Client-owned scripts** — the server cannot author CS2, only invoke pinned cache scripts.
* **Cache editing** — terrain, heightmaps, water and new interfaces are out of scope.

---

## 9. Cross-cutting rules (carried forward, still true)

* **The cache is the authority for identity, the wiki for mechanics.** Verify every id.
* **Never trust a raw wikitext fetch for "not published"** — tables often render from
  structured data invisible in markup.
* **Tests must use the real transport**, and a new assertion must fail against the broken
  code before the fix.
* **Mind the action cadence** — the scheduler burns one extra tick (return T−1).
* **A bad save field must never fail a whole profile** — per-field defaults, never throw.
* **Append save blocks, never insert** — offsets are pinned by tests; the music block is
  the current pattern.
* **Line endings** — most files are CRLF; use `temp/skills4/check-eol.sh`.

---

## 10. Where the evidence lives

* Per-skill facts: `Valthyron952/reports/<skill>.md` and `<skill>-audit.md`.
* Extracted gap lines: `temp/audit/report-gaps.tsv` (589 rows).
* Native refusal inventory: `temp/audit/native-refusals.txt`.
* Protocol refusals: `Native950PacketDispatcher.java` lines 802–970.
* UI bindings and pins: `resources/native950/ui-bindings-950.json`, `navigation-950.properties`.
* Historic plan and its completion state: `ROADMAP-TOP50.txt`, `PORTING-ROADMAP-950.md`.

## 11. Recommended first three moves

1. **P1 (CS2 opcode table)** and **P2 (IF1 tail)** — they gate the most surfaces and are
   self-contained research with clear success tests (a script that decodes to its footer
   instruction count; a component whose options are read).
2. **Tier 1.1 prayer effects + Tier 1.4 special attacks** — highest combat value per unit
   of work on already-derived ground.
3. **Tier 3.18 player trade + Tier 4.24 shop ownership** — converts the sandbox into
   something that behaves like a world, without any protocol RE.
