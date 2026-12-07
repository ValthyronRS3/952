# Native 950 bot framework

The 910 lifecycle has been ported as clientless **native players**. The old `BotPlayer`, `BotManager` and game-specific scripts remain legacy reference code. Native bots never call `LoginManager`, enter the legacy player loop, or create a client viewport. The framework has no mandatory population; since 3 October 2026 the local server starts the **living-world population** described next. The two older fixed-job populations (Lumbridge workers, city workers) remain available but are off by default.

## Living-world population (default since 3 October 2026)

The user's goal: walking through the main towns should feel like the real game with live players. The first wave (3 October 2026) covered Lumbridge, Varrock (with the Grand Exchange), Falador, Edgeville, Draynor Village and Al Kharid. The second wave the same day added Yanille, East Ardougne, Seers' Village, Catherby, Prifddinas, Taverley, Burthorpe, Canifis, Port Sarim with Rimmington, and Fort Forinthry as a skilling hub. About 450 simulated players (scale 1.0) across the sixteen towns are online at once and behave like ordinary accounts.

| Town | Target | What happens there |
|---|---|---|
| Lumbridge, Draynor, Al Kharid | 34 / 26 / 26 | newcomers, chickens/goblins/spiders, swamp fishing and mining, willows, furnace and anvil, market and seed stalls |
| Varrock + Grand Exchange | 62 | GE crowd, trade talk, smithing, mining, guards |
| Falador, Edgeville | 38 / 34 | park and bank hangouts, smithing, mining, Edgeville yews and furnace |
| Yanille | 14 | bank, anvils, watchmen |
| East Ardougne | 32 | market stalls with real thieving levels, knights, paladins and heroes to pickpocket, both banks |
| Seers' Village | 22 | flax field (Native950Pickables), yews, maples, magic trees, bank skilling |
| Catherby | 20 | beach fishing by level (net, bait, lure, harpoon, cage), range cooking, stalls |
| Prifddinas (plane 1) | 34 | Grand Exchange and Hefin bank chest, Seren stones, Trahaearn mine, magic trees, clan-district pickpocketing; only accounts with Plague's End levels (75 in its ten skills) log in or travel there |
| Taverley | 14 | obelisk hangout, cage fishing, flax |
| Burthorpe | 18 | smithy, bank chest, newcomers |
| Canifis | 12 | bank, pub and square, slayer masters Mazchna and Achtryn, shops |
| Port Sarim + Rimmington | 32 | Rimmington bank chest, mine, Crafting Guild furnace, yews, goblins, cows, house portal, docks |
| Fort Forinthry | 30 | portables hub at the Workshop bank chest on the west side, where retail's hosted portables gather (wiki: Cooking training, Double XP guide): players deploy a real portable range, crafter or fletcher (native deploy routes, five-minute lifetime, usable by anyone) at least two tiles from the chest, cook/cut gems/fletch side by side, bank at the chest, bank-skill and idle there; Copperpot is a second bank; town hall and NPC visits |

| Class | Owns |
|---|---|
| `Native950LiveBots` | Who is online: a deterministic pool of 2,000 regulars (`POOL_SEED`; the first 1,100 keep their wave-1 names, with re-rolled homes and levels), logins/logouts over time, city targets that breathe +-15% over ~40 minutes, lodestone arrivals, conversations, reactions to real players, status. Owned by `Native950World.liveBots()`. |
| `Native950LivePersona` | One account: RS3-style display name, archetype (newcomer, adventurer, veteran, maxed, completionist, skiller), combat style (melee/ranged/magic/necromancy), all 29 levels, ironman flag, look (verified Hairdresser kits and palette), personality dials and typing style. |
| `Native950LiveGear` | What they wear: tiered armour/weapon sets per style (bronze through Torva, Malevolent, trimmed masterwork, Elite sirenic/tectonic, Vestments of havoc, Deathwarden, First Necromancer's), quivers, skillcapes (trimmed with several 99s), max/comp capes, amulets, skilling outfits, and fashion hats/partyhats. Every piece is re-resolved through `Native950EquipmentTypes` against the persona's levels; conflicting pieces are dropped. |
| `Native950LiveCity` | The sixteen towns (with planes; Prifddinas is plane 1): banks, Grand Exchange, hangouts, trees, rocks, fishing, furnace/anvil/range, combat, pickpocket and stall sites, shops, NPCs to visit, landmarks, exits and fire lanes, all resolved against live objects/NPCs. Builds a walking network per city from live collision (grid nodes plus both sides of every closed door, joined only where the shared route finder walks without detours). |
| `Native950LiveBrain` | One player's mind: a weighted schedule of activities chosen from archetype, levels, personality and the city; whole-city walking with string-pulled legs, door opening, an escape when shut in, and a home teleport as last resort; idle turning, emotes and bank gear swaps; typed chat with per-persona habits. |
| `Native950LiveChat` | The words: topic pools, a typing stylizer (case, abbreviations, occasional typo with a `*correction`), short bot-to-bot exchanges, and rule-based answers to a nearby human (greetings, "where is the bank?" with a real compass direction, "are you bots?", money/levels questions). |

Activities (all through the same native entry points a client click reaches, so XP, level-up fireworks, depletion, fires, doors and combat look exactly like another player's): bank standing, Grand Exchange crowd (trade talk, facing clerks), hangouts, AFK, errands to shops/NPCs/landmarks, woodcutting/mining/fishing with real banking, smelting/smithing/cooking runs, fletching/crafting at the bank, combat with food and Revolution abilities (ranged bots get a quiver, magic bots runes), pickpocketing and stall thieving, firemaking lines, lodestone trips between the cities, and three ways to leave (log out on the spot, teleport away, walk out of town). About a fifth of experienced players summon a real familiar (pack yak, titans, beaver, phoenix, ...).

Reactions: level-ups near real players draw a "gz" (between bots only milestones and 99s do); a human's public chat within 13 tiles may be answered (named players answer first); trade requests get a reply or a shrug; private messages are answered under the persona's name (the social service shows persona names everywhere, never the reserved `bot-` username); friends-list entries keep working across restarts because the pool is deterministic.

```
;;bots live status        # per-city counts vs targets, what they are doing, reaction counters
;;bots live who           # roster of the first 40 players, written to the server log
;;bots live stop | start
```

`Start-950Server.ps1 -LiveBots:$false` disables it; `-LiveBotsScale 0.5` halves the population (JVM properties `valthyron952.bots.live`, `valthyron952.bots.live.scale`). `MAX_BOTS` is now 800 (450 at scale 1.0 plus headroom).

World events draw crowds (`Native950LiveEvents`, since 3 October 2026 evening):
- **Which events:**
  - A crashed star (`Native950DndShootingStar`).
  - An evil tree (`Native950DndEvilTree`).
  - A demon flash mob (`Native950BDemonFlashMob`).
  - Goblin raids would also qualify, but their raiders have no native combat profile yet, so nobody can fight them and
    no crowd forms.
- **The call:** a simulated player calls the event in public chat, preferably within 16 tiles of a real player, in
  their own typing style ("s7 star varrock se", "evil tree draynor (willow)", "dfm sw of edgeville"). A neighbour or
  two answers ("omw", "ty for call").
- **The crowd:** suitable players arrive in waves until the event's draw is met.
  - Stars draw 6-28 by size, for miners within two layers of the current size.
  - Evil trees draw 6-24 by tree type, for those with the Woodcutting level.
  - Flash mobs draw 10-20, for combat 115+.
  - A town gives at most a quarter of its players, and followers come with their leader.
- **Getting there:** players already in the town walk over on its paths. Everyone else uses the standard D&D teleport
  to a tile 3-10 tiles from the event, checked to be within a 24-tile walk of it.
- **At the event:** they use the module's own routes.
  - Stars: mining waits for the 2-minute cooling and for a layer their level allows, then the sprite's reward.
  - Evil trees: nurture, roots, the tree, kindling fires, then Take-rewards.
  - Flash mobs: imps, lesser and black demons, then the demon.
  - They chat about it, leave on their own attention span (9-45 minutes) or when it ends, and teleport home.
- **Exclusions:** events in the Wilderness are left to real players.
- **Status:** `;;bots live status` lists the current events with the crowd present, and the seen/calls/joins/arrivals
  counters.

Friends who log in together stay together: the follower copies its leader's activity (gathering, combat, thieving, portables, smelting/smithing/cooking, bank skilling, idling, lodestone trips) or tags along, walks across town to rejoin, follows a teleport when its account may go there, and plays solo after losing the leader three times or when the destination is out of reach (for example Prifddinas without Plague's End).

Verification: `tools/Test-Native950Bots.ps1 -Suite Native950LiveBotsAcceptance [-Ticks 3000]` runs the population in an isolated real-cache world with a human stand-in at the Grand Exchange. It checks clean unique names, wardrobe and level diversity, all sixteen towns populated, site reachability (six known-unreachable sites are listed and excluded, e.g. the Fort Forinthry limestone and three Prifddinas NPCs), zero callback failures, per-tick cost, movement, native actions, banking, chat, conversations, logins/logouts, answers to the human, gz, a PM answered under the persona name, persona names in the friends list, familiars, portables deployed at Fort Forinthry, flax picking, world-event crowds (a remote star mined by a teleported crowd that then goes home, an evil tree worked to its rewards, a demon flash mob fought, each event called in chat), and clean stop/restart.

## Living Lumbridge population (optional, off by default)

`Native950LumbridgeBots` is an authored application of the framework. `Start-950Server.ps1` enables it by default at the user's request; `-LumbridgeBots:$false` disables automatic startup. `Native950LocalServer` initializes the read-only native cache and population before forwarding to the existing OpenNXT entry point, so bots do not need a player login to begin. The corresponding JVM property is `valthyron952.bots.lumbridge=true`.

```
;;bots lumbridge status
;;bots lumbridge stop
;;bots lumbridge start
```

Start is idempotent; stop removes only this population's identities and does not restart it automatically during the same process. Individual pause/resume/remove controls still work. Status reports each worker's phase and successful native action starts. Stop/start recreates the full roster with fresh transient state.

| Bots | Routine | Work area (x, y) |
|---|---|---|
| Reed, Mara, Piper | Net fishing and bait fishing | Swamp coast, 3244, 3150 |
| Basil | Cook shrimp; established Cook's Assistant graduate | Castle kitchen, 3212, 3215 |
| Clove | Cook trout | Southern range, 3230, 3196 |
| Flint, Mica | Mine copper and tin | Swamp mine, 3229, 3148 |
| Ember, Rivet | Smelt bronze and smith bronze daggers | Furnace/anvil, 3226–3229, 3254–3256 |
| Alder | Cut ordinary trees | West grove, 3191, 3226 |
| Hazel | Cut oak | Northwest grove, 3166, 3260 |
| Willow | Cut willow | Riverbank, 3235, 3233 |
| Quill, Nock | Make arrow shafts and unstrung shortbows | Lumbridge bank chest, 3215, 3257 |
| Tansy, Opal, Silica | Sew gloves, cut sapphires, blow glass | Lumbridge bank chest, 3215, 3257 |
| Rook | Melee chicken training | Chicken yard, 3229, 3298 |
| Bram | Hunt giant rats | Swamp edge, 3185, 3208 |
| Vale | Fight goblins | East road, 3250, 3238 |

Visible names retain the `bot-` prefix. Each role has individual combat and work skills, with at least twelve distinct starting combat levels. Outfits are validated against current-cache equipment requirements: chefs wear hats/aprons, miners and woodcutters use iron/mithril tools, artisans wear varied work clothes, and melee trainees progress from leather/bronze to iron equipment. They finish batches and fights before banking, use real native food, take short breaks, and occasionally speak overhead.

All supply trips now use the actual ground-floor bank chest (object79036 at3215,3257). Crafting and fletching happen beside it. Workers deposit completed products and withdraw their next batch using `Native950Containers`, only after current-object and physical-reach checks. Gatherers bank full inventories; cooks and smiths return after processing their materials. Swamp workers follow a staged commute, and blocked routes use native door/gate interactions with a retry cooldown. There is no periodic inventory deletion or material replenishment.

Each new bot receives a finite starting bank endowment (200 additional work batches). If that stock runs out it stops to await supplies; profile restart resets its transient state. No script trades manufactured goods or places GE offers. Native combat drops retain normal gameplay behavior. Castle cooking retains Cook's Assistant's native range gate through Basil's initialized quest history.

`tools/Test-Native950Bots.ps1 -Suite Native950LumbridgeBotsAcceptance` runs 3,000 native ticks against the real cache. It checks all twenty outfits, level diversity, activity XP, actual deposits/withdrawals, retained crafting products, finite input drawdown, valid appearance, lifecycle ownership and restart. The generic framework acceptance separately exercises the native Examine window, privacy clearing and target despawn/slot reuse.

Initial population validation (superseded by the refinement below), 3 October 2026: **107 population checks**, **87 framework checks**, and **64 selected regression tests** passed. Population evidence: `temp/bots-acceptance-6217170027ee4de0a409b94f491a81d4/acceptance.log`; framework evidence: `temp/bots-acceptance-fa617406c7554ce480d22c4c767b9033/acceptance.log`. Both froze engine SHA-256 `4F122857157507AB9A8CB65937CC2DFFD88E5449E5D2E5223556848E958CB6C2`, matching the deployed jar. All 20 workers earned XP and completed at least seven supply cycles during the population run, with no bot callback failures or withheld appearances. Visual appearance/animation quality still needs the real client.

Refinement validation, 3 October 2026: **158 population checks**, **92 framework/Examine checks**, and **63 selected JUnit regressions** passed. Final frozen/deployed SHA256: `C2724639BD830252E8D261F7063B9AB089307414CA1E3AE57E281A99AADD3F8B`. Evidence: `temp/bots-acceptance-a90534f3cad348ac9a5f4d0a3a1bb2ea/` and `temp/bots-acceptance-9ee29efe69cb43cbbe562ee0e26ca964/`. Server restarted as PID33292. Inspect packet/cache evidence is in `protocol-analysis/player-inspect-950.md`; actual client rendering remains an in-game check. Full achievement comparison and layout-copy/social buttons on the retained inspect surface are outside this port.

## Local controls

The existing local development gate applies: `valthyron952.devTools=true`, a loopback connection, and an active native character. Both `;;bots` and `;;nxt bots` work.

```
;;bots spawn test                 # bot-test, idle, at your current tile
;;bots count
;;bots list
;;bots info 1
;;bots walk 1 3222 3226
;;bots pause 1
;;bots resume 1
;;bots scripts
;;bots script 1 idle
;;bots remove 1
;;bots clear
```

Commands use the stable bot **id** returned by spawn/list, not its reusable player slot. `list` prints the first eight entries; `info` inspects any id. Spawn also accepts a registered script name: `;;bots spawn test myscript`.

Keys contain 1-8 letters/digits. Bot usernames are `bot-<key>`, fit the 950 appearance limit, and cannot be reserved by human login. There is a separate 128-bot ceiling inside the world's shared player capacity. This is a conservative server limit, not a claim that 128 nearby bots have been visually tested in the client.

## Writing behavior

Register a factory on the world thread. Each actor and each script replacement needs a **fresh script instance**. The factory registry lets content add behaviors without editing development commands.

```java
Native950World world = Native950World.getInstance();
world.execute(() -> {
    world.bots().registerScript("example", () -> new Native950BotScript() {
        @Override protected void onStart() {
            api().overhead("Ready");
        }
        @Override protected void onTick() {
            // Inspect native state and choose the next action here.
            // api().walkTo(destination); api().attack(npc); api().say(text);
            delay(4); // skip the next four input ticks
        }
        @Override protected void onStop(Native950Bots.StopReason reason) {
            // Release resources owned by this behavior. Called once.
        }
    });
    return world.bots().spawn("example", spawnTile, world.bots().createScript("example"), player -> {
        // Optional native stats, equipment and appearance configuration.
        // Appearance is generated after initialization, before first publication.
    });
});
```

Do not wait on `world.execute(...).get()` from a world-thread callback. Call the manager directly there. From another thread use `execute`, and retain only the resulting id or immutable `Snapshot`, never a mutable `Player` or container. Callbacks must be short and nonblocking: one script that blocks can still stall the single world thread.

`Native950BotApi` provides collision-checked routing within 48 tiles on the current plane, native NPC combat, action cancellation, public chat, overhead text, animation, facing, appearance refresh and despawn. It also exposes the native `Player` and `Native950Containers` **on the world thread**. These are the extension points for existing native skill/content modules; use their validated entry points and current-cache identities. Ordinary action-manager skills, native combat, abilities, familiars and relevant character timers run in the bot phases. The framework does not translate legacy object-click, trade, GE or minigame scripts automatically.

Scripts normally pause their decisions while walking, fighting, performing an action, locked, dead or in a quest scene. Override `canActWhileBusy()` to supervise those states. `afterMovement()` runs after authoritative movement even when busy. `onDeath()` observes each alive-to-dead transition, including while paused. Native death processing owns revival and consequences. Pause stops current routing, skill actions and combat; it suspends script decisions, while the actor continues receiving world updates and can still be attacked.

Players can use the shared **Follow** and **Examine** options on bots. Follow routes through native collision and stops when the target disappears or changes identity; ordinary movement/actions cancel it. Examine mounts the native Player Inspect window with target model, equipment, all 29 skills, combat statistics, profile information and achievement totals. It honors target privacy, handles tabs/close, refreshes target data and closes on target removal or loss of visibility. The default `idle` script stands still until commanded or replaced.

`onPlayerOption(player, option)` is an optional extension for nearby players who actually have the bot in their viewport. Shared Follow/Examine handling runs first; other unhandled options receive an explicit message. Ordinary session-based trade is not attached to bots; a trading implementation must deliberately provide its own native transaction and persistence policy.

Public speech goes through `api().say(...)` and native social delivery, including visibility, ignore/filter and rate limits. Do not use the legacy `Player.sendPublicChatMessage` bot branch. Spot graphics are not exposed because their native player mask remains unverified. Appearance variation and equipment are initializer/content choices, not baked-in crowd behavior.

## Ownership and failures

Bots share the native admission table and `World.players` with humans, but only human sessions receive frames. Bots use a channel that immediately releases/discards outbound writes, including reference-counted buffers. Native inventory/skilling and combat bindings are installed without a save store. Bot progression is transient and is discarded on removal or server restart; no 910 serialized bot saves are loaded or written.

Bots keep the world occupied after the last human disconnects. NPC cleanup occurs after the last human and last bot leave. Per-bot callback/movement failures remove the failing actor and release its social, combat, skilling, instance, frame and admission ownership. Cleanup steps are independent so a throwing stop hook cannot strand a slot. The failure count is available in `;;bots count`; details go to the server log.

The old typed bot commands are blocked before legacy command dispatch. Legacy `BotPlayer.create` also refuses to run when the native scheduler is installed. A retired bot API and stale bot id cannot operate on a replacement that reuses the same protocol slot.

## Verification

Build with `Build-Valthyron952.ps1 -Tasks @('jar','writeRuntimeClasspath')`. `tools/Test-Native950Bots.ps1` runs `Native950BotsAcceptance` against a frozen copy of the built jar and the supplied read-only cache in an isolated JVM. It opens no listening socket and binds no player save store. The harness exercises lifecycle failure rollback, script isolation/delay/replacement, movement, inventory, player-info publication/removal and slot reuse, public chat, output disposal, thread ownership and population teardown.

Related regression suites: `Native950DevelopmentCommandsTest`, `Native950PlayerInfoTest`, `Native950SocialTest`, `Native950TradePersistenceTest`. Live client rendering is a separate check. To deploy a verified build, use the existing project order: engine jar deployment, `Build-950Lobby.ps1`, then restart the isolated 950 server.

Follow/Examine follow-up, 3 October 2026: **87 real-cache acceptance checks** and **58 selected regression tests** passed (player options, player-info, combat input, trade persistence). The acceptance checks exercise advertised options, movement behind a moving bot, observational Examine, self/unpublished target rejection, cancellation and despawn with immediate slot reuse. Evidence: `temp/bots-acceptance-2c796d59bc87471ba8d725eb10cc3378/`. Frozen engine SHA-256: `0A80D654D77969A02DE113EC2242EB3C9DA74D73451D8707D6450774D5755922`.

Validated 3 October 2026: **70 real-cache acceptance checks** and **96 regression tests** passed, including the additional dispatcher, player/world lifecycle and combat-input suites. Frozen-jar evidence is in `temp/bots-acceptance-369ed5d1cb4d4dabaf61f66477c4dd92/` at the workspace root. The acceptance viewer deliberately has a packet-recording channel, so its startup diagnostics include "transport not attached" messages; the explicit bot-sink assertion verifies that live bot facade writes do not produce that failure. Expected injected script/stop failures are also recorded in that log.
