# TOP50 #7 Death mechanics - audit (stream death, 2026-09-20)

Baseline e92f813. Audit row #7: "Partial - user-approved durable ordinary-item escrow, keep rules/grace,
first-death warning, explained/confirmed reclaim and native lethal-combat integration. Remaining:
local cache-value fees are not retail economy fees. Gravestones, Death Office, special/typed-item loss
policy and all safe-death sources remain. Modified-item loadouts are conservatively retained."

## Current path (read end to end)

`Native950MeleeCombat.playerDied` -> `Native950LifeSigns.revive` (rescue) -> `Native950DeathLedger.onDeath`
(before prayers close, so Protect Item is sampled at the lethal hit) -> Dungeoneering hook -> lock 6 ticks ->
respawn at 3217,3258. `onDeath` gates: native, Daemonheim room, durable store bound, ledger readable,
first-death warning heard, 72-hour window, containers own the inventory, `saveSnapshot` encodable, then
"any carried item with Native950ItemState -> retain the whole loadout", ranks ordinary candidates by fee
then value, keeps 3 (+1 Protect Item, 0 when skulled), writes feature tag 2 (v1: id/amount/unitValue rows,
188 max) BEFORE removing items, removes them, refreshes. Reclaim: `Native950DeathDialogue` on Death
30288 in Um (Talk to, encrypted 1186/1188 pages), `Native950DeathLedger.reclaim` = coins fee exchange +
row removal, stale-row and distance gated. Legacy `Player.sendDeath` still calls the 910
`DeathItemsManager.handleDeath` for every player (native ones included) - a second, unreconciled policy.

Wiki read (raw wikitext cached under temp/top50/wiki/death): "Death (mechanic)", "Gravestone",
"Death's office", "Death", "Protect Item", "Hoarding", "Free death events", "Dungeoneering".

## (a) Defects found

1. **Options dialogue arithmetic.** `Native950DeathDialogue.run` computed `choice = componentId - OPTION_1`,
   but `Native950Dialogues.acceptsResponse` answers option k with component `8 + 5k`. Only the first listed
   stack was ever reclaimable; the second and third stacks, "Next items" and "Leave" all ended the dialogue.
   The existing acceptance only ever pressed component 8, which is why it passed. Regression: choose stack
   2 (component 13) and "Next items" (component 23) and assert the reclaim/paging.
2. **Legacy death route bypasses the native policy.** `Player.sendDeath` (reached by `Entity.processHit`
   when a legacy hit source empties a native character's life points, and by the login-while-dead path)
   ran `DeathItemsManager.handleDeath` for native characters, seizing items into the 910 manager's list
   that no native route can reclaim (Death's Office is instanced). One policy point must serve both.
3. **Degradation model is the wrong one** (HANDOFF-950 item 7, stated as KNOWN WRONG): death-time,
   death-count percentage. Wiki: per item, per retrieval, gravestone only (10% level-90 / 20% lesser;
   augmented items drain two hours of divine charge), none from Death.
4. **Typed items retain the whole loadout.** Any charged/degradable/augmented item anywhere in the
   loadout made the death free. Wiki: those items are lost and valued as their ordinary counterpart.
5. **No gravestone at all.** Wiki: a gravestone at the death tile is the free retrieval route; without it
   every death costs the fee.
6. **No single safe-death point.** Dungeoneering was checked inside the ledger; the tutorial, any
   controller, and the legacy "safedeath" attribute had no native effect.

## (b) Missing content the framework supports

- Gravestone marker at the death tile: the cache has an interactive gravestone NPC family
  (6565 "Grave marker" Inspect/Bless; 6566 "Broken grave marker" and 6567 "Collapsing grave marker"
  Inspect/Repair/Bless; size 1, no transforms) - see `reports/death-gravestone-cache-probe-950.txt`. The
  wiki default "Memorial plaque" is NPC 29457 but publishes NO menu options in this cache (all five null),
  so it cannot be clicked; the objects named "Gravestone" (12716-12720 etc.) are graveyard scenery with
  "Read" only. Placement through the proven authored-NPC route (`Native950World.addAuthoredNpc`, the route
  the Restless Ghost's personal ghost and the tutorial guide use). Stage changes as remove+add because a
  native NPC cannot transform (`NPC.setNPC` requires a legacy NPC).
- Timer 1:45 (175 ticks), broken at 100 ticks left, collapsing at 50, repair once +2 minutes after
  deterioration, bless at 70 Prayer to 5 minutes, all wiki values; other players only.
- Per-item degradation on retrieval, applied to `ChargesData` (percent of maximum, never more than
  remain) and to the charge pack (feature 8) for augmented items via the existing rate model; metadata kept
  through `Native950ItemState`; escrow rows carry the state (tag 2 codec v2, v1 still decodes, bounded to the
  16,384-byte field).
- Typed-item loss policy: rank by base-item cache value, all-or-nothing staging through the typed-aware
  `Native950Containers.prepareItemExchange`.
- One `Native950DeathPolicy.isSafeDeath` consulted by `Player.sendDeath`, the ledger and gravestone
  placement: Daemonheim, guided tutorial (tag 12 ACTIVE), a controller implementing `SafeDeath` or the
  legacy "safedeath" attribute, no durable store, unheard warning, 72-hour window.

## (c) Out of reach, and why

- **Death's Office** (instance): `REBUILD_REGION` is refused as unverified. The Um Death dialogue stands in.
- **Retail economy fees**: no verified market-price source; fees stay on local cache values, disclosed.
- **Gravestone loot-box interface, timer HUD (script 2434), hint icon/world-map marker**: unverified
  client interfaces; the owner's retrieval uses the verified chatbox; timer messages go to the chat.
- **Memorial plaque appearance**: NPC 29457 has no options in this cache; the interactive grave-marker
  family is placed instead (pinned, verified at startup; the verifier fails if 29457 ever gains options).
- **Overflow storage at 1%, gravestone tiers/discounts, signs of respite, Death's deal, god-book charge
  loss, sign/portent/powder of item protection, fury shark**: no native items/UI; not modelled.
- **72-hour window**: no wiki citation exists (searched); kept as the user-approved engine rule, labelled.
- **Wilderness/PvP**: roadmap #30; today's behaviour (escrow, skulled keep 0, no gravestone) unchanged.
- **Blessing/repair animations**: unverified sequences are not sent.
