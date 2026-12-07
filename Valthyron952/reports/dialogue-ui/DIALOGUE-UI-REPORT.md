# DIALOGUE-UI: chatbox option menus replaced by the retail cache UIs (4 Oct 2026)

User request: "Look for places in the game that currently use dialogue for options instead of proper cache based UI and
wire in the proper UI".

## Method

Every native option menu (`Dialogue.sendOptionsDialogue`, `Native950QuestScript.menu`, `ProductionMenu.openChoices`,
125 native classes plus the reachable legacy dialogues) and every self-documented "APPROXIMATION ... chatbox" note was
checked against:
- the RS3 wiki (patch notes, transcripts' `{{Tact}}` markers, the "... options.png" / "... interface.png" screenshots);
- the 950 cache: the retail window found by its own strings (`temp/dialogue-ui/tools/ifacetext.py`), then its client
  scripts and components (`cs2scan.py`, `comp.py`), pinned by sha256 in `resources/native950/*-ui-950.properties`.

Ordinary NPC conversation choices stay in the chatbox; retail uses the chatbox for those too. The full candidate list,
with evidence and decisions, is `temp/dialogue-ui/SURVEY.md`.

## Converted

| Feature | Before | Now (cache UI) | Owner |
|---|---|---|---|
| Ring of duelling Rub | 5-row chat menu | 720 "Select an option" | `Native950OptionSelector` (new), `Native950RingDuelling` |
| Ring of slaying, ferocious ring, fused slayer helmet Rub; Slayer cape Teleport | paged chat menu | 720 (cape: 9 masters per page + "Next page") | `Native950SlayerTeleports` |
| Amulet of glory (+t), games necklace, skills necklace, combat bracelet, ring of wealth (Rub and worn options) | refused ("not ported yet") | 720, wiki tiles | `Native950JewelleryTeleports` (new) |
| House mounted glory | chat menu | 720 | `Native950HousingTeleports` |
| Magic carpets | chat list + "Pay" confirmation | 1928 Magic Carpet Network (fare box) | `Native950MagicCarpets`, `Native950TravelMapUi` (new) |
| Gnome gliders | paged chat list | 138 Gnome Glider Map | `Native950Gliders` |
| Charter ships | chat port list | 95 charter map (fare confirmation stays a dialogue, as retail) | `Native950CharterShips` |
| Canoes | chat shape list + destination list | 52 "Pick a canoe" + 53 "Select a Destination" | `Native950Canoes` |
| Spirit trees (fixed, grown in a Farming patch, the house's) | paged chat list | 1145 Spirit Trees map | `Native950SpiritTreeMapUi` (new) |
| Quest start "Accept Quest / Not Right Now" (every native quest) | chat menu | 1500 Quest Overview of that quest with its accept bar | `Native950QuestOffer` (new), `Native950Quests.offer` |
| Quest reward lamps (generic, Death Plateau, Gunnar's Ground, Troll Stronghold, Vampyre Slayer), Arc lamps | paged chat skill lists | 1263 lamp skill screen | `Native950DndSkillChoice` |
| Boss private encounters: KBD, Kalphite Queen / Exiled KQ, Corporeal Beast, Dagannoth Kings, Kalphite King, Flesh-hatcher Mhekarnahz, Hermod, Araxxor (incl. Practice encounter), Kerapac, Giant Mole, GWD1 generals, Heart of Gielinor generals, Raksha, Vorago, Queen Black Dragon, Nex, Nex: Angel of Death, Solak | Solo/Group chat menu, each boss's own mode menus, or a silent default instance | 1591 "Instance system": Max players / Min combat / Spawn speed / Protection rows, hard-mode and practice boxes, Start / Join / Rejoin | `Native950BossInstanceWindow` (new), via `Native950BossInstanceUi` and the bosses' own entry code |

## Behaviour to know

- **Teleport jewellery now works.** Glory, games necklace, skills necklace, combat bracelet and ring of wealth were
  refused before this pass; they teleport to the wiki's tiles, spend a charge in the same container transaction, and
  keep the wiki's Wilderness limits (level 30 for dragonstone jewellery, 20 for the games necklace).
- **Quest offers:** the Quest Overview opens on the offered quest; Accept/Not Right Now answer the conversation exactly as
  its two menu rows would. Closing the window, or browsing to another quest, ends that conversation.
- **Boss instance window (1591):**
  - Every button is a server click; the window draws itself from varps 5142/5143 (settings), 5144 (the boss's instance
    struct) and 5140/5141 (remembered preferences).
  - The client's own setup script (11053) restores the last Max players, Min combat, Spawn speed and Protection a player
    chose, and with nothing remembered defaults Min combat to the **owner's own combat level** (the retail
    screenshot shows the same). The server mirrors that script, and saves the preferences with the boss state
    (`sys:boss-instances`, slot 0) when Start is pressed.
  - "Select" on a row asks for the number in the chatbox; Protection cycles FFA -> PIN -> Friends only -> Friends Chat only.
  - **Protection is now enforced:** a PIN (1-9999; joiners are asked for it after naming the owner), the owner's Friends
    List, or the owner's Friends Chat channel. Before, any setting other than FFA refused every non-owner.
  - **Hard mode greys out practice** (cache sprite 18545 over the practice box when hard mode is ticked), so the old chat
    options "hard mode practice" (GWD1, Heart generals, Vorago) are gone - retail never offered them.
  - Kerapac's spec keeps the Standard spawn speed (its struct allows others; the encounter does not implement them), and
    KBD/Corp/KQ and others have no practice support yet: those clicks say so instead of silently doing nothing.
  - "Info" (the boss picture) is not bound: retail opens the Adventures Beasts entry, which has no per-boss opener yet.
  - The Corp/KBD/KQ solo/group chat menu and the default instance remain only as fallbacks for a spec without a cache
    instance struct (Arch-Glacor's spec names 45594, which is not one) or when the window cannot be shown.
- Min combat checks now use the displayed combat level (`getCombatLevelWithSummoning`, varp 1000) - the level the client
  shows and caps the window at.

## Not converted (evidence found; see SURVEY.md)

- **NPC Contact (88):** the client hides contacts behind quest and stat variables (e.g. Advisor Ghrim behind varp 2236),
  so the window would lock contacts the server currently offers.
- **Not attempted in this pass:** Slayer rewards (1308), Death's reclaim (1626), gravestone shop/loot (652/636),
  bonecrusher/seedicide settings (1641/650), familiar menus (662/671), reward shops, D&D minigame panels.
- **No retail screen found in the cache:** Aster's rested-experience trade-in, Papa Mambo's skill choice.
- **Boss enrage/story choosers** (Telos, Zamorak, Amascut, Arch-Glacor hard mode, Zemouregal & Vorkath): their 1591
  part is understood, but each boss's enrage/story flow needs mapping first.

## Tests

- New acceptances: `Native950JewelleryTeleportsAcceptance` (256 checks) and `Native950BossInstanceWindowAcceptance`
  (cache contract, every row and box, typed numbers, PIN join by a second player, remembered preferences, Rejoin, Close,
  walk-away, Kerapac's hard-mode struct switch).
- Window coverage added to the existing feature acceptances: `Native950RingDuellingAcceptance` (720),
  `Native950MagicCarpetsAcceptance` / `Native950AchievementCarpetAcceptance` (1928), `Native950GlidersAcceptance` (138),
  `Native950CharterShipsAcceptance` (95), `Native950CanoesAcceptance` / `Native950AchievementCanoesAcceptance` (52/53),
  `Native950SpiritTreeRooterUiAcceptance` and `Native950HousingPohAcceptance` (1145, house glory).
- Adapted: the quest kit and fixture answer the Quest Overview offer and the lamp screen; boss tests press Start on the
  window (`Native950BossInstanceWindowAcceptance.start / startSolo / startOpen` keep each test's old solo / no-floor
  meaning); `Native950QuestTestFixture.count(long)` sends a typed chatbox number.

## Gate (4 Oct 2026, production classes frozen at ba88eac)

- **Acceptance:** 903 programs; 794 pass. 98 fail with exactly the same first error as the baseline gate
  (`temp/quests10/out/gate-merged-all`). 11 were new and are all resolved:
  - 9 were acceptances still answering the old chat menus (Kalphite walls, Defensive/Utility, MoleShield and
    Dragonfire shield, ArcPass2's lamp, SlayerTarn's ring and fused helmet, Tutorial and WorldSpawns' quest offer);
    patched in 8be8a6b, 590e277 and 0faf0d4 (test files only) and rerun green.
  - 2 are load-flaky: Ice Icy also fails on the baseline classes and passes on rerun; CookingFourthPass passes on rerun
    and on the baseline classes.
- **JUnit:** 3,726 run, the same 6 failures as the baseline (City populations x2, Bindings x4).
- **Boss set** (96 boss and boss-achievement programs, before the full gate): 85 pass; the other 11 fail with the
  baseline's first error. `Native950BossInstanceWindowAcceptance`: 67 checks.
