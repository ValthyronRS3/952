# HANDOFF - Player bots port (910 bot system -> native 950), 3 Oct 2026

## World-event crowds - 3 Oct 2026 (evening), deployed

The user asked for item 1 of the follow-up list: crowds at world events.
- **What was built:** new `Native950LiveEvents`, owned by `Native950LiveBots` and ticked with the population. It
  watches the D&D modules and directs a crowd for each event: the call in chat, recruitment waves, travel and the work.
- **Brain:** `Native950LiveBrain.AtEvent` does the travelling and working.
  - Travel is walking on the town's network, or `Native950DndTeleport` to a tile checked with `Nav.pathLength`.
  - Work goes through the module's own package-private entry points: `mine`, `claimReward`, `Work`, `light` and
    `claim`. Combat goes through `api().attack`.
  - New helpers: `joinEvent`, `free`, `attending`, `homeBound` (the trip home), `bestPickaxe`/`bestHatchet`
    (shared with Gather), `prepareFight` and `fightAmong`.
  - Followers copy their leader's event.
- **Chat:** new topics STAR, EVIL_TREE, RAID, DEMON, EVENT_REPLY and EVENT_DONE.
- **Coverage (computed):** of 63 star sites, 12 are inside towns and 44 far away. That is why travel teleports rather
  than walks. Wilderness events are skipped.
- **Goblin Raids:** the raiders (15956) have no native combat profile ("Combat is not available for that creature
  yet"), so neither players nor bots can fight a raid. Raid crowds are gated on `nativeCombat().supports(npc)` and
  will start working once the raiders are fixed.
- **Bugs found:**
  - The footprint ring picked tiles 2 away on the south and west sides, so bots stood out of reach of a 2x2 star.
    Fixed in `ring(corner, size, min, max)`, with an approach fallback.
  - Star recruitment now takes miners within two layers of the current size.
- **Probes:** `temp/livebots/tools/EventProbe.java` (every event in turn), `StarCrowdProbe.java` and `RaidProbe.java`.
- **Gate:** `Native950LiveBotsAcceptance` gains event scenarios.
  - A remote star at Menaphos: crowd 15-16, 772-1,005 stardust, 0 left once it is gone.
  - An evil willow by Draynor: 11-14 shares, 300 points, felled.
  - A demon flash mob SW of Edgeville: 6-11 engaged, defeated.
  - Each event called in chat.
  - Average tick 37 ms.
  - Suites: Bots 94, Lumbridge 158, City 939, Live 1,873.
- **Deployed 15:17 CDT:** jar `7ABE6C1A565AAAAC06BCF2BA3EF9B8BDF85373ABF5D958DB81DD6B5C205D056B`, server PID 1832,
  client PID 34452. Saves are backed up in `backups/events-predeploy-20261003-152009`. Sources are in
  `implementation-backup/livebots-2026-10-03/events-{before,after}`.

## Living-world wave 2 - ten more towns, 3 Oct 2026 (late afternoon)

The user asked to extend the living world to Yanille, East Ardougne, Seers' Village and Catherby, Prifddinas,
Taverley, Burthorpe, Canifis, Port Sarim with Rimmington, and to put skillers in Fort Forinthry, "a big skilling
hub in the main game". The same framework now runs **sixteen towns and about 450 players** at scale 1.0.

- **Towns:** `Native950LiveCity` ids 6-15 with per-town sites. Prifddinas is the first multi-plane town: plane 1,
  with plane-aware sites, navigation and spawning. The table is in `Valthyron952/notes/bots950.md`.
- **Who:** the pool grows from 1,100 to 2,000 personas. `POOL_SEED` is unchanged, so the first 1,100 keep their
  usernames and display names (checked: 1,100/1,100), and friends-list entries keep resolving. Their home towns,
  archetypes and levels were re-rolled with the new weights. `HOME_WEIGHTS` follow the town targets. Only accounts with 75 in the ten
  Plague's End skills log in or travel to Prifddinas (`Native950LivePersona.mayVisit`); Prifddinas regulars are
  generated that way.
- **New behaviour:**
  - Flax picking through `Native950Pickables` (Seers', Taverley).
  - Fishing picks spot and method by level (net, bait, lure, harpoon, cage) and carries the right tools.
  - `BANKER` sites are banks run by an NPC with no booth (Copperpot).
  - **Portables** (Fort Forinthry): players deploy a real portable range, crafter or fletcher through
    `Native950CookingBoosts.deploy`, `Native950PortableCrafter.deploy` and `Native950PortableFletcher.deploy`,
    and work beside whichever station is up: cook, cut gems, or fletch. They bank at Copperpot, and anyone,
    a human included, can use the stations for their native five minutes.
- **Fort hub moved to the Workshop bank chest (follow-up, 14:26 CDT):** the user's screenshot showed the crowd in the
  courtyard, but retail's skillers gather at the Workshop bank chest on the west side (3283,3555; wiki Cooking training:
  hosted portables "usually found at the Fort Forinthry workshop on world 84").
  - New sites: a BANK site "workshop chest", PORTABLES "workshop portables" (3287,3555, r4) and a "workshop" hangout.
    Copperpot remains a second bank, and the courtyard hangout weight drops from 10 to 4.
  - `Native950LiveCity.bankForm` resolves a multiloc bank through its forms; the fort chests are drawn per viewer.
  - Portables deploy at least two tiles from any bank object, so they never wall off the chest.
  - `FortCrowdProbe` (1,200 ticks): 247 of 322 fort samples were within 8 tiles of the chest; the rest were woodcutting, zombies and the lodestone.
  - Bots 94, Lumbridge 158, City 939 and Live 1,868 checks on jar `2B5B331CB253F80792A5CE7EC1D1286255EB31FD8BA9CF13DED247F817387191`.
- **Friends:** a follower now walks across town to its leader and follows a lodestone trip when its account may
  go there. It plays solo after three tag-alongs that never reached the leader. It also copies
  smelting/smithing/cooking and bank skilling.
  - Before this, one follower whose leader was 64 tiles away restarted "with a friend" every tick: 1,458 starts
    in 3,000 ticks. Now about 120.
- **Bugs found on the way:**
  - Portables were never deployed: restock filled all 28 slots, so the portable item had no room. Restock now
    takes 27.
  - The key "al" for Al Kharid; keys are now letters only.
  - Generated names containing "bot" (rejected now).
  - A non-ASCII NPC name.
- **Engine change outside the Live classes:** `Native950Bots.MAX_BOTS` 400 -> 800. Nothing else outside
  `Native950Live*` changed in this wave.
- **Unreachable sites (excluded by the acceptance):**
  - The Ardougne south-road exit and the Catherby east-path exit.
  - Prifddinas: Elen Anterth, Challenge Mistress Heriau and the market-street fire lane.
  - The Fort Forinthry limestone.
- **Gate:**
  - Jar SHA256 `9251AF73EA2FA5D1EE556B54C9DAE3BCF0453BE3A2F749D4F45F82346F7DBDB2`.
  - Bots 94, Lumbridge 158, City 939 and Live 1,862 checks. The Live run is 3,000 ticks with a 36 ms average
    tick; the worst tick is tick 2, during warm-up.
  - `Native950LiveBotsAcceptance` now also checks portables deployed (20) and flax picked.
  - Evidence: `temp/bots-acceptance-a8465d86507b4d10b50f57c6429d680e/`.
- **Deployed 13:34 CDT:** server PID 10388 (450 players in 11.4 s), client PID 30936. Saves are backed up in
  `backups/livebots-wave2-predeploy-20261003-133314`. Sources are in
  `implementation-backup/livebots-2026-10-03/wave2-{before,after}`.
- **Tools added:** `temp/livebots/tools/PortableProbe.java` drives one Fort Forinthry brain through portables
  (`-Dprobe.mode=0|1|2`). `ChurnProbe.java` classifies follower activity starts. `probe.sh` now passes `$JFLAGS`.

## Living-world overhaul - 3 Oct 2026 (afternoon), deployed and running

The user asked to overhaul the fixed-job city workers so that walking through the six cities feels like
the real game with live players. The 120 job-loop workers are replaced, by default, by a **living-world
population** of about 220 simulated players: `Native950LiveBots` (population), `Native950LivePersona`,
`Native950LiveGear`, `Native950LiveCity`, `Native950LiveBrain`, `Native950LiveChat`, plus
`Native950LiveBotsAcceptance`. Guide: `Valthyron952/notes/bots950.md` (top section). Plan and scan tools:
`temp/livebots/` (`PLAN.md`, `tools/*.java`, survey data in `out/`).

- **Who:** a deterministic pool of 1,100 personas (RS3-style names, newcomer to completionist, melee, ranged,
  magic and necromancy, all 29 levels, verified hair kits and palette, personality and typing style). City
  targets: Lumbridge 34, Varrock + Grand Exchange 62, Falador 38, Edgeville 34, Draynor 26, Al Kharid 26. They
  breathe +-15% over about 40 minutes. Session median is about 45 minutes. Logins appear in place or arrive by
  lodestone, about 12% bring 1-2 friends who play as a group, and about a fifth have a real familiar out.
- **What they do:** these run through native entry points: bank and GE standing, hangouts, AFK, errands to
  shops and NPCs, woodcutting, mining and fishing with real banking, smelting, smithing and cooking runs,
  fletching and crafting at the bank, combat with food and Revolution (quivers and runes provided),
  pickpocketing, stalls, firemaking lines, lodestone trips and three kinds of logout.
- **Walking:** a per-city network is built from live collision. Closed doors and gates are crossed by opening
  them. A player shut inside a building opens the nearest door, and a home teleport is the last resort.
- **Talking:** sparse RS3-style chat with per-persona habits, bot-to-bot exchanges, and gz for real players and
  for milestone levels.
  - A nearby human gets answers to greetings, "where is X" (a real compass direction), "are you bots?" and
    general questions.
  - Private messages get replies, and so do trade requests. Wave or dance and someone may answer.
  - Persona names show everywhere, including the friends list and PMs, never the reserved `bot-` username.
- **Engine changes outside the new classes:**
  - `MAX_BOTS` 128 -> 400.
  - Bot PM delivery plus `privateMessage`.
  - The trade option answers like a human target.
  - `Native950Social` persona display/resolve, plus the human public-chat hook.
  - `Native950LevelUp` and `Native950Emotes` hooks.
  - `Native950ActionBar.botRevolution`.
  - `Native950World` gains `liveBots()`, a tick hook and `spawnLoadedRegionsNow`.
  - Memoized strict item decodes in `Native950Mining`, `Native950Woodcutting` and `Native950Firemaking`. The
    uncached reads decompressed whole item groups every chop or swing, which was 70% of tick time with bots.
  - Bot-only melee log lines are suppressed.
  - `tools/Test-Native950Bots.ps1` gains the live suite and `-Ticks`, plus a native-stderr guard (PS 5.1
    aborted on the JDK Unsafe notice).
  - `Start-950Server.ps1` gains `-LiveBots` (default on) and `-LiveBotsScale`. The old Lumbridge and city
    worker populations now default off.
- **Validation:**
  - Final frozen jar `182F9060...A685`.
  - `Native950LiveBotsAcceptance` passed 937 checks over 3,000 native ticks:
    - 227 players, 224 distinct outfits and 104 combat levels.
    - Average 17.9 ms per tick.
    - 0 callback failures and 3 failed routes.
    - 7,164 native actions, 1,407 bank trips and 1,558 fires.
    - 389 logins, plus human replies, gz, the persona PM and friends-list presence.
    - Evidence: `temp/bots-acceptance-2d674bef...`.
  - Bots 94, Lumbridge 158 and City 939 checks also pass on the same jar.
  - Targeted gate (`temp/livebots/acceptance.py`, frozen classes, 198 programs): 181 passed.
    - The 17 failures are 14 known-list entries, DesertCombat (harness argument) and CombatRuneCost; both fail
      identically on the pre-change jar (`temp/livebots/pre-change.jar`).
    - WorldSpawns timed out under load, then passed alone.
  - The full 890-program batch was not run in this pass.
- **Deployed 12:35 CDT:** jar plus lobby. Saves are in `backups/livebots-predeploy-20261003-124037`. Server PID
  12384 (live population started: 227 players in 7 s, 242/242 sites usable), Vulkan client PID 23220.
  950OpenSource was not refreshed.
- **Live checks to do:**
  - Walk through each city and look for crowds at banks and the GE, skilling, fires, doors and familiars.
  - Say "hi" or "where is the bank?" near players.
  - Add a player as a friend and PM them. Wave near a group.
  - `;;bots live status` and `;;bots live who`.


## Refinement update - 3 Oct 2026

The 20-worker Lumbridge profile now has individual combat/work levels (at least12 distinct starting combat levels) and current-cache outfits validated against skill requirements. Chefs have hats/aprons, gatherers wield suitable tools, artisans wear varied clothing, and trainees use leather/bronze/iron loadouts. Crafting/fletching moved to the real bank chest79036 at3215,3257. Every worker now uses physical bank access and `Native950Containers.depositAll/withdraw`; outputs are retained, and a finite starting endowment replaces periodic inventory deletion/replenishment. Gatherers bank full inventories, producers finish batches, and fighters finish fights before supply trips. Explicit commutes, native doors/gates with retry cooldowns, and original resource placements allow travel and restart even when trees are depleted.

Shared Examine now opens the native Player Inspect UI (1560 with1558/1831/1557/1559/1892). New `Native950PlayerExamine` publishes the selected actor's model, equipment, all29 skills, native combat values, public profile and achievement totals; handles tabs/close; honors private/friends-only profiles; and closes on visibility loss/despawn instead of inspecting a reused slot. Private profiles receive no equipment IDs or skill/combat statistics. Native server opcode37's ten-byte other-player-model writer was verified against950 reader0x1401071a0. Profile varcstrings use native writers directly; legacy varc binding deliberately rejects these IDs. Animation BAS comes from native equipment metadata rather than the unhydrated legacy CosmeticsManager. Evidence: `protocol-analysis/player-inspect-950.md` and `temp/examine-evidence/`.

**Validation:** final frozen jar passed **158 population checks** after3,000 native ticks and **92 framework/Examine checks**. All20 workers earned XP and completed actual bank cycles; outfit/level diversity, retained outputs, finite input drawdown, valid appearance, ownership/restart, Examine mounts/model/target skills/privacy and slot reuse passed. **63 selected JUnit regressions** also passed, including the opcode37 golden payload. Population: `temp/bots-acceptance-a90534f3cad348ac9a5f4d0a3a1bb2ea/acceptance.log`. Framework: `temp/bots-acceptance-9ee29efe69cb43cbbe562ee0e26ca964/acceptance.log`. Engine SHA256 **C2724639BD830252E8D261F7063B9AB089307414CA1E3AE57E281A99AADD3F8B**.

Matching engine deployed, Kotlin overrides rebuilt, preflight passed, and server restarted as **PID33292**. The client was left open. Native client pixels still need the user's in-game check. Bots and their starting bank stock remain transient; a population/server restart resets them. Full achievement comparison/social/layout-copy actions in the retained inspect surface are not ported by this change; the profile tabs and target summary data are wired.

## Implementation update - 3 Oct 2026

### Living Lumbridge population - deployed

The user requested 20 scattered bots doing varied activities, with creative freedom over routines. Implemented `Native950LumbridgeBots` as an optional application of the framework: 3 coastal anglers, 2 cooks (castle/southern range), 2 swamp miners, bronze smelter and dagger smith, 3 woodcutters, 2 fletchers, 3 crafters (leather/sapphire/glass), and 3 melee trainees (chickens/giant rats/goblins). They use real native skill/combat actions, consume/produce items and earn XP, walk through collision, take staggered supply trips/breaks, have varied clothing/gender, and occasionally speak overhead. The castle cook's initialized quest history includes Cook's Assistant; native range gates stay intact. Cows were rejected as a target because native NPC 81 lacks an authored combat row.

The profile replenishes small private transient material batches at nearby rest points; these are not bank transactions. Finished inventory is retired, and scripts do not trade goods or place GE offers. Native combat drops retain ordinary behavior. Source and roster/coordinates: `Valthyron952/notes/bots950.md`. Controls: `;;bots lumbridge start|stop|status`. Start is idempotent; stop preserves unrelated bots. The generic API gained validated `approach(WorldObject)` and `approach(NPC)` pathfinding helpers.

`Start-950Server.ps1` now enables the requested profile by default (`-LumbridgeBots:$false` disables it). The new `Native950LocalServer` launcher initializes the read-only native cache/world and 20 bots before forwarding to the existing OpenNXT main class. It does not need a player login. `Native950World` also honors the opt-in `valthyron952.bots.lumbridge` property once, without respawning bots after a manual stop.

**Validation:** 107 population checks after 1,400 native ticks, 87 framework checks, and 64 selected JUnit regressions passed. Every worker gained activity XP, moved, repeated at least seven supply cycles, and retained a valid native appearance; no bot callback failures. Population evidence: `temp/bots-acceptance-6217170027ee4de0a409b94f491a81d4/acceptance.log`; framework evidence: `temp/bots-acceptance-fa617406c7554ce480d22c4c767b9033/acceptance.log`. Frozen/deployed engine SHA-256: `4F122857157507AB9A8CB65937CC2DFFD88E5449E5D2E5223556848E958CB6C2`. Runner: `tools/Test-Native950Bots.ps1 -Suite Native950LumbridgeBotsAcceptance`.

The matching engine was deployed, Kotlin overrides rebuilt, cache preflight passed, and the isolated server restarted as **PID 19804**, verified listening on `127.0.0.2:80`, `:8950`, `:43650`. Its live log confirms **20/20 workers spawned**. Visual model/animation quality remains for the user's client check.

### Live-test follow-up: player menu

The user confirmed that bot appearance renders, but the right-click menu only offered Walk here and Trade. This was a shared native player-option gap. `Native950PlayerOptions` now advertises Follow (slot 2) and Examine (slot 5), and `Native950Interactions` handles them before bot-specific callbacks. Follow collision-routes toward the exact published player identity, respects native movement restrictions, and cancels on ordinary actions or target despawn/slot reuse. Examine preserves ongoing actions and reports public name/combat level in chat; the full profile UI still requires native porting. Default bots intentionally use the idle script.

Validation: 58 selected regression tests and 87 frozen-jar real-cache acceptance checks passed. Evidence: `temp/bots-acceptance-2c796d59bc87471ba8d725eb10cc3378/acceptance.log`; engine SHA-256 `0A80D654D77969A02DE113EC2242EB3C9DA74D73451D8707D6450774D5755922`. The matching jar was deployed, Kotlin overrides rebuilt, and cache preflight passed. The isolated server was restarted as PID 28304. Follow/Examine client rendering still needs the user's live check.

### Initial framework implementation

The reusable framework is now implemented and built in `Valthyron952`. The original read-only investigation below is retained as historical context. The user requested the framework rather than the old crowd, trading, skilling or minigame routines, so no task-specific bot population was ported or automatically spawned.

- New native owners: `Native950Bots`, `Native950BotScript`, `Native950BotApi`, `Native950BotChannel`, `Native950BotCommands` in `game/com/rs/game/player/client/`.
- `Player.createNative950Bot` uses native hydration. `Native950World` owns bot reservations alongside sessions, includes bots in player snapshots, ticks them without a client viewport, and keeps NPCs alive while bots remain.
- Per-spawn script factories, tick delays/busy gating, start/stop/death/after-movement hooks, pause/resume, replacement, immutable diagnostic snapshots and stable bot ids are available. Native movement, combat, containers, appearance, speech and native module access are exposed through the API. Cleanup and callback failures are isolated per bot.
- `bot-<key>` is a reserved namespace; ordinary admission cannot claim it. Maximum 128 bots, sharing protocol slots with humans. Bot state is transient; there is no legacy save import or bot save store.
- `;;bots help` / `;;nxt bots help` use the existing loopback development gate. Legacy bot commands are blocked before the native fallback, and `BotPlayer.create` independently refuses to run with the native scheduler installed.
- **Validation:** JDK 8 jar build passed; all **96 tests** across dispatcher, player/world lifecycle, combat input, player-info, social, trade persistence and development-command suites passed. The frozen-jar, real-cache `Native950BotsAcceptance` passed **70 checks**, including 128-bot lifecycle/capacity teardown, shared-slot admission, movement, chat, visibility/removal, slot reuse, rollback and output disposal.
- Final acceptance evidence: `temp/bots-acceptance-369ed5d1cb4d4dabaf61f66477c4dd92/acceptance.log`. Frozen engine SHA-256: `4A505DEF0A3000660A50DFDD617873D84A3EE5255C0E6CFA7920AF71505B0369`.
- Repeatable runner: `tools/Test-Native950Bots.ps1`. Usage and extension guide: `Valthyron952/notes/bots950.md`.
- **Deployed and started at the user's request on 3 Oct 2026.** The tested engine jar was deployed, Kotlin overrides rebuilt, and cache preflight passed. The isolated server started as PID 23112 and was verified listening on `127.0.0.2:80`, `:8950`, and `:43650`. Actual client rendering remains unverified; the user is testing it.

## Original investigation

The user asked for a **read-only investigation** into porting the old 910 player-bot system, which spawned
player bots into the world. The investigation is done. **No source was modified, nothing was built, nothing
was run.** This file records everything found, so the next agent can start the port without repeating the
research. All paths are relative to `<project>` unless they say otherwise.

## TL;DR

- The bot code is **already in the dev tree** at `Valthyron952/game/com/rs/game/player/bots/` (32 files, about 19.9k lines). It is
  **byte-identical** to the 910 original in `C:\Users\developer\Desktop\Valthyron-PS\game\com\rs\game\player\bots\`; `diff -rq` showed no
  differences apart from a stray `.claude/settings.local.json` that belongs to the user. Do not search elsewhere for a newer copy.
- **The bot code is dead in the live server.** It is legacy 910 code. `BotPlayer` is a legacy `Player`, and it is ticked by the legacy
  `WorldThread`, which the native JVM refuses to start. Even if a bot were ticked, the native world only draws players that have a
  `Native950Session`.
- **Live hazard (found by reading the code, not tested):** admin `;;spawnbot` and its sibling commands still reach legacy
  `Commands.java` through the native command fallback. They put a legacy player into `World.players`, and the **next real login then
  throws** ("The modern world must not share a legacy player loop"). Those commands should be denied on the native route.
- **Recommended port:** bots become **native characters with no client**. They are owned by `Native950World`, take a real slot, are
  included in the per-tick player snapshot so viewers see them, receive no frames themselves, and run a rewritten `BotApi` that calls
  native modules. Phase 1 covers the GE crowd, wanderers and idle bots, which is mostly reuse.

## 1. Inventory of the legacy bot package

`Valthyron952/game/com/rs/game/player/bots/` (line counts):

| Area | Files (lines) | Depends on |
|---|---|---|
| Core | `BotPlayer` 154, `BotManager` 978, `BotScript` 85, `BotApi` 516, `BotLocations` 125 | legacy `Player`, `LoginManager.initBot`, `WorldTasksManager`, `RouteEvent`, `ControlerManager`, `PlayerCombat` |
| Identity/chat (pure logic) | `BotName` 515, `BotProfileGenerator` 852, `BotPersonality` 317, `BotChat` 106, `BotConversation` 655 | `WorldTasksManager` only |
| Crowd/ambient | `IdleCrowdBotScript` 812 (GE crowd), `WandererBotScript` 205, `IdleBotScript` 19 | `Animation`, `Graphics`, `PublicChatMessage`, walking |
| Lumbridge ironman (skilling) | `lumbridge/*` about 2,700 (`Activities` 775, `BotScript` 489, `Data` 491, `Profile` 374, `Memory` 232, `Persistence*` 428, `Integration` 115) | legacy `Woodcutting`, `Fishing`, `Mining`, `Cooking`, `Smelting`, `Smithing` actions, `Bank`; persistence is **commented out** |
| Market/trading | `trading/*` about 8,900 (`MarketBotProfile` 3,119, `MarketItemCategory` 2,629, `MarketBotSession` 1,341, `BotTrading` 1,106, ...) | legacy `ItemTransaction` trade, legacy `GrandExchange`, `InputStringEvent` |
| Minigames | `SoulWarsBotScript` 560, `StealingCreationBotScript` 2,088 + `*Memory` about 480 | legacy Soul Wars and Stealing Creation controllers; **neither minigame exists natively** (no `Native950SoulWars*` / `*StealingCreation*`) |

How the legacy design works:
- `BotPlayer extends Player` (`bots/BotPlayer.java`). Its constructor is `super("", "bot")`, and `create()` calls
  `LoginManager.initBot` (`game/com/rs/game/player/LoginManager.java:540`). That runs the full legacy `init(...)` and ends in
  `World.addPlayer(player)` (`LoginManager.java:533`). `start()` loads map regions, randomizes the look
  (`PlayerLook.randomizeLook` + CS map colours 7724/748/2345/3282/3297), and logs in the controllers.
- `BotManager.spawnBot` (`BotManager.java:587`) names the bot, creates it, binds a `BotScript`, and stores it in a `ConcurrentHashMap`.
  `ensurePulseTask` (`:729`) schedules one repeating `WorldTask` that calls `script.pulse()` on every bot.
- `BotScript.pulse()` skips while the bot is busy (dead, locked, routing, walking or has an action), then calls `onTick()`.
- `BotApi.walkTo` (`BotApi.java:47`) = `resetWalkSteps` + `addWalkSteps`. `routeTo` uses `RouteFinder` + `FixedTileStrategy`.
  Object clicks go through `RouteEvent` -> `ControlerManager.processObjectClickN`. Attack = `new PlayerCombat(target)`.
  Chat = `bot.sendPublicChatMessage(...)`. Overhead text = `setNextForceTalk`.
- Startup spawn: `ServerLauncher.populateStartupBots()` (`game/com/rs/ServerLauncher.java:370-379`) spawns `spawnGECrowd(500)` +
  `spawnWandererBots(100)`. It is gated by `Settings.BOT_ENABLED` (`game/com/rs/Settings.java:94`, default false, set from `args[5]` at
  `ServerLauncher.java:133`). The comment at `:342` says the gate exists because "600 bot Players violate the native 947 single-slot gates
  and flood PLAYER_INFO".
- Legacy `isBot()` hooks: `Player.java:5211, 5235, 6274, 6799, 9492, 9507`; `World.java:2494`; `core/com/rs/cores/WorldThread.java:44, 114, 179`;
  `core/com/rs/network/packet/PacketDispatcher.java:350, 2323`; `network/com/rs/network/io/OutputStream.java:232`;
  `content/.../trade/ItemTransaction.java:230`; `content/.../creations/StealingCreationGame.java:165` (`BotManager.notifyDeath`).
- Admin commands (`content/com/rs/game/player/content/Commands.java`, in `processAdminCommand` at `:1008`) at lines `1180-1344`:
  `spawnbot`, `spawnidlebot`, `spawnlumbot`/`spawnlumbridgebot`/`spawnironbot`, `clearlumbots`, `spawnwanderbot`, `clearwanderbots`,
  `gebots`, `cleargebots`, `botprofile`, `despawnbot`, `clearbots`, `botcount`, `botdebug`, `spawnscbot`/`scfillbots`,
  `spawnswbot`/`swfillbots`/`swbotdebug`. Separate Stealing Creation and Soul Wars test-command routes are at `:263` and `:270`
  (`:6370`, `:6469`). There is also `case "botcheck"` at `:370`.
- Saves: `game/com/rs/utils/SerializableFilesManager.java:31-34` routes `BotPlayer` saves to `data/playersaves/bots/`.
  `Valthyron-PS/data/playersaves/bots/` holds **11,302 legacy `.p` files** dated 11 May. They come from an older persistence version, the
  current code has persistence commented out, and Java-serialized legacy saves are not loadable by the native save store. Ignore them.
- Misc data: `Valthyron-PS/bot_trading_sell_items.txt` (34 KB) exists in the 910 root. Nothing under the 950 `game` or `content` sources
  references it.

## 2. Why it cannot run on the live server

1. **The launcher never runs.** The live server is `com.opennxt.MainKt run-server` (`Start-950Server.ps1:51`) plus
   `Native950Bootstrap`. Nothing calls `ServerLauncher`. `CoresManager.java:132` throws if the legacy `WorldThread` is started in the native JVM.
   `Native950World.pumpSchedulers()` (`Native950World.java:1494`) **does** drain `WorldTasksManager`, so a `BotManager` pulse task would
   fire. Bot `processEntity()` would not, because only `WorldThread` called it for bots.
2. **The native world only knows sessions.** `Native950World.worldTick()` (`game/com/rs/game/player/client/Native950World.java:1409`) runs its
   phases per `Native950Session`. `players()` (`:1482`) returns session players only, and that list is the snapshot every viewer's
   PLAYER_INFO is encoded from (`Native950EntityFrames.beginFrames`, `Native950EntityFrames.java:117`).
3. **Legacy and native players cannot share the world.** `World.addNative950Player` (`game/com/rs/game/World.java:2513`) throws at
   `:2521` if any non-native player is in `World.players`. A legacy `World.addPlayer` (`:2417`) also takes the lowest free
   `EntityList` index, which can collide with a slot the native admission table (`Native950World.reserve`, `:252`) has already handed
   to a login. That gives "slot already occupied" at `:2524`.
4. **Hazard: the commands are reachable.** Native typed commands fall through to legacy `Commands.processCommand`
   (`Native950Interactions.java:609-628`). So an admin typing `;;spawnbot` on the live server triggers point 3. This has **not been
   reproduced**; it was found by reading the code.
5. **Bot chat hits a stub.** `Player.sendPublicChatMessage` for bots (`Player.java:6273`) calls `getPackets().sendPublicMessage`, and the
   native dispatcher stubs it as `strict("MESSAGE_PUBLIC unverified")` (`Native950PacketDispatcher.java:1043`). Native public chat is
   handled by `Native950Social.sendPublic` (`Native950Social.java:178`) and `flushPublic` (`:194`). Those need a social `Endpoint`
   (`:12`) and use `Native950PublicChatPackets.message(index, ...)`.

## 3. Native infrastructure that already supports a port

- **Multi-player PLAYER_INFO** (`network/com/rs/network/protocol/modern950/Native950PlayerInfo.java`; design notes in
  `Valthyron952/notes/P6-playerinfo.md`):
  - Slots 1..2047 (`SLOTS` 2048, `MAX_INDEX` 2047), `VIEW_DISTANCE` 24 (Chebyshev, same plane).
  - `MAX_PLAYER_ADD` = 50 adds per viewer per frame (`:89`, enforced at `:1038`).
  - `APPEARANCE_BUDGET` = 7,250 bytes per frame (`:186`, enforced at `:1055`).
  - No hard cap on local players was found in the encoder.
- **Snapshot builder:** `Native950EntityFrames.actor(...)` (`Native950EntityFrames.java:227`). It reads position, last tile, movement
  type, `isRunning() && !hasFinished()`, the appearance body + MD5, head icons and masks from any `Player`.
  - `release(Player)` (`:100`) defers the slot forget correctly.
  - `canInteract` (`:156`) and `canReceivePublicChat` (`:164`) gate right-click and chat on identities from that snapshot.
- **Masks a bot can use** (`Native950EntityMasks.playerSource`, `Native950EntityMasks.java:68`): animation, face entity, face tile/angle,
  force talk (overhead text) and hits. **Player spot graphics are not emitted**; the graphics masks exist for NPCs only (`:232`). So
  `IdleCrowdBotScript`'s `setNextGraphics(113)` would be silently dropped.
- **Appearance:** `GlobalPlayerUpdater` builds the 950 body when `player.isNative950()` (`GlobalPlayerUpdater.java:105`,
  `buildNative950AppearanceData`). The name must be 1..12 printable ASCII characters. Anything unresolvable is withheld, not thrown.
- **Native character without a real client:** `Player.createNative950(username, tile, channel)` (`Player.java:1843`) uses the private
  native constructor (`:1851`), which calls `hydrateForNative950()`; legacy `LoginManager.init` is never run. About 200 acceptance
  programs already build headless native players this way:
  ```java
  EmbeddedChannel ch = new EmbeddedChannel();               // or new EmbeddedChannel(new Native950GameTransport(...))
  Player p = Player.createNative950("name", tile, ch);
  p.setActive(true); Native950World.installVarpSink(p);
  World.addNative950Player(p, index); World.updateEntityRegion(p);
  p.loadMapRegions(); p.setClientHasLoadedMapRegion();
  ```
  Examples: `Native950AbilitiesAcceptance.java:165-178` and `Native950FarmingConstructionAcceptance.java:34`.
- **Native tick phases to mirror** (`Native950Session.java`):
  - `tickInput` (`:300`)
  - `tickMove` (`:351`): `processEntity()` + `processEntityUpdate()` + music/UI
  - `tickFrame` (`:383`): checkpoint, scene rebuild, ground items/objects, `encoder.encode`
  - `tickEnd` (`:438`): `resetMasks`, keepalive, tickEnd flush
- **Walking:** `Native950Session.route` (`:463`) uses the same `RouteFinder.findRoute(WALK_ROUTEFINDER, ..., new FixedTileStrategy(x, y), true)`
  as `BotApi.routeTo`, so bot walking is portable almost unchanged. Note the native guards there: boss walk refusal, quest scene,
  forced movement, a 48-tile limit.
- **Skilling entry points:** for example `Native950Woodcutting.start(player, tree)` (`Native950Woodcutting.java:31`), which wraps
  legacy `Woodcutting` with native tables. `Native950Mining`, `Native950Fishing` and `Native950Cooking` follow the same pattern. General
  object dispatch lives in `Native950Interactions`.
- **Native trade and GE exist:** `Native950Trade(+Eligibility/Persistence)` and `Native950GrandExchange`. These are the targets for the market bots.
- **Native world API:**
  - `Native950World.getInstance().execute(Callable)` (`:416`) runs code on the world thread. Every viewport mutation checks the thread.
  - `reserve(username)` (`:252`), `claim` (`:338`) and `release(index[, username])` (`:314/:328`) manage slots.
  - `clearNativeNpcs()` (`:960`) runs when the last **session** leaves (`:1261`).

## 4. Recommended design (not started)

1. **`Native950Bots`, a new class owned by the world thread (replaces the spawn and tick half of `BotManager`):**
   - Spawn, inside `execute(...)`:
     1. `reserve(botUsername)`.
     2. Create the native player over a **discarding** channel. Do not use a plain `EmbeddedChannel`: it keeps every outbound write
        and leaks memory. Use a handler that releases writes, or drain it each tick.
     3. `World.addNative950Player(bot, index)`, then mark the slot as a bot slot (`Slot` currently holds a session; extend it or keep a
        parallel table).
     4. Randomize the look (reuse `BotPlayer.randomizeAppearance` and `applyDistinctBotColours`), then `generateAppearenceData()`.
     5. Pass a null save store, so the bot is transient.
   - Tick, in `worldTick()`:
     1. After the input phase, run a "bots-input" step: `script.pulse()` and its `BotApi` calls.
     2. In the move phase: `bot.processEntity()` and `bot.processEntityUpdate()`.
     3. `players()` must **include bots**, so they are in the snapshot. The frame phase must skip them; they get no viewport.
     4. At end: `bot.resetMasks()`.
   - Despawn: `World.removeNative950Player(bot)` (`World.java:2530`) + `frames.release(bot)` + free the slot.
   - Decide whether bots alone keep the world "occupied". The `sessions().isEmpty() && npcs.isEmpty()` early return in `worldTick`
     and `clearNativeNpcs()` both look at sessions only.
2. **Keep the pure logic unchanged:** `BotName`, `BotProfileGenerator`, `BotPersonality`, `BotChat`, `BotConversation`, the
   `BotLocations` data, and the GE crowd placement math in `BotManager` (`GeCrowdZone` heat-map, lines about 175-585).
3. **Rewrite `BotApi` for native:**
   - Walking: keep as is.
   - Object, NPC and skill actions: native module entry points or `Native950Interactions`. Not `ControlerManager`, which native players do not use.
   - Overhead text and animations: keep as is.
   - Public chat: add a bot `Endpoint` to `Native950Social`, or a bot-specific way to put messages on its public queue, so
     `flushPublic` delivers them to viewers in range.
   - Spot graphics: drop them, or verify a player graphics mask first.
   - Combat: native combat (`Native950MeleeCombat` and friends), not `PlayerCombat`. Only needed later.
4. **Commands:**
   - Add a native developer command (for example `;;bots spawn|ge|wander|clear|count`) in `Native950DevelopmentCommands`, which has
     `isCommand` and `handle` at `:22` and `:49`.
   - **Deny the legacy bot commands on the native route.** This fixes the section 2 point 4 hazard even before any port work.
5. **Names:** bot usernames must never collide with real accounts. `isOnline` and `holdsUsername` refuse a second holder, so a human
   would get LOGGED_IN. Use a reserved prefix, or check the save store.

### Suggested phases

| Phase | Scope | Size / risk |
|---|---|---|
| 0 | Deny the legacy bot commands on the native route (hazard fix) | tiny |
| 1 | Native bot shell + `Native950Bots` + idle/wanderer/GE crowd + overhead text and public chat | moderate, mostly reuse |
| 2 | Lumbridge ironman skilling bots, using native skill modules | medium |
| 3 | Market/trading bots on `Native950Trade` and `Native950GrandExchange` | large (about 9k lines to adapt) |
| blocked | Soul Wars and Stealing Creation bots | need the minigames ported natively first |

### Risks to measure

- **Crowd scale.** Legacy ran 600 bots, 500 of them at the GE. Natively, a 500-bot crowd needs about 10 ticks to fill a viewer's view
  (50 adds per frame) and is limited by the 7,250-byte appearance budget. The 950 client's rendering limit for that many local players
  has **never been tested**. Start with about 100-150 bots and measure encode time per tick, because every human viewer's PLAYER_INFO
  cost grows with the number of bots nearby.
- **Slots are shared with humans** (2,047 total).
- **The lazy feature-state trap** (memory `lazy-state-trap`): bot code must not read other owners' cached native feature state from
  background work.
- **Player interactions with bots.** Right-clicking a bot (trade, follow, report) will go through `Native950Interactions` and
  `Native950Trade`, which assume a session on the other side. Guard or fake those paths.
- **Authenticity.** The 22 Sep survey (`SURVEY-AUTHENTICITY-2026-09-22.md:164`) listed "bots" under **Do not port**. The user has now
  explicitly asked for this, so their request wins, but bots are a custom feature: there is no RS3 wiki reference for them.

## 5. Verification hooks for the implementer

- Build and deploy rules: memory `950revtest-project-shape` (JDK 8 build `Build-Valthyron952.ps1`, JDK 25 runtime, deploy order) and
  `deploy-authorized`.
- Write a `Native950BotsAcceptance` in the existing acceptance style. It should cover:
  - spawn N bots, then one fixture viewer
  - the viewer's PLAYER_INFO adds the bots within 24 tiles
  - despawn emits removals
  - no legacy player ever enters `World.players` (the guard at `World.java:2521` stays green)
  - the bot channel retains no outbound messages
- Freeze classes before the acceptance batch (memory `acceptance-gate-frozen-classes`).
- The live check needs the user's client: they should see bots walk at the GE and see overhead text.

## 6. What was NOT done

- No code was changed. The hazard in section 2 point 4 was found by reading the code and was not reproduced.
- Nobody measured client-side rendering of crowds.
- The market/trading package was only sized. Its dependencies were not traced method by method.
- Nobody checked whether `Player.processEntity()` on a native player writes anything through `realChannel` that would matter with a
  discarding channel. Spot-check this during Phase 1.

## Implementation update — 3 October 2026

The earlier planning-only status above is historical. Native950Bots is implemented and used by the local server. The authored population now consists of 20 Lumbridge workers plus 100 city workers: 20 each in Varrock, Falador, Edgeville, Draynor Village and Al Kharid. Start-950Server.ps1 enables both populations by default. Commands: `;;bots cities start|stop|status` and `;;bots lumbridge start|stop|status`.

Visible names are plain character names; the reserved internal bot- identity remains to prevent collision with player accounts. City wardrobes independently combine cache-supported, qualified tops, legs, boots, hats, capes and gloves. Each worker uses a name-specific timing seed, starts after 5–184 ticks, pauses between batches and attempts, and has a stable run/walk preference. Portable crafting workstations are dispersed outside the bank cluster. All production uses genuine native actions, XP and finite bank supplies.

Examine failure was reproduced in server.out.log: the live ALLOW_LIST resolver rejected root 1477:699, inspect interfaces, containers 742/743, scripts and stat varps. ui-bindings-950.json now declares and validates those assets against the paired cache; InterfaceManager explicitly unhides/hides the inspect wrapper. Native950BotsAcceptance now exercises Examine and privacy refresh through the same allow-list adapter and asserts zero rejected bindings. Cache derivation tool: temp/city-bots/InspectBindings.java.

Native950CityBotsAcceptance verifies 100 workers, exact 20-per-city counts, clean display names, wardrobe diversity, staggered timing, run/walk mix, 3,000 ticks of real activity and bank loops, lifecycle and appearance. Native950LumbridgeBotsAcceptance covers the existing 20. A route fallback approaches a blocked destination before searching for nearby doors, fixing the chicken-yard recruit's return route. Fast iteration evidence is under temp/city-bots; final frozen-jar runs use tools/Test-Native950Bots.ps1.
