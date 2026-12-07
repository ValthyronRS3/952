# BOSSAUTH `zamorak` - final report: Zamorak, Lord of Chaos / Amascut, the Devourer / Queen Black Dragon

Branch `b/zamorak` (worktree temp/bossauth/wt/zamorak), base master `cc911e5`. Commits: `dfd4d90` (Zamorak + QBD + KC hook),
`a513fe7` (Amascut entry flow, voice, colours, defeat), `c09b0a4` (authenticity acceptances, negative control),
`514990a` (buff bars, Amascut Divine Protection revive, Shadow Tear, extra checks), `2a2782a` (stagger voice check),
`524aafc` (region-music census test).
Audit work list: status/zamorak-audit.md. Grades: AUTHENTIC / WRONG / MISSING / APPROXIMATED / LIMIT (definitions in the audit).

Wiki revisions (fetched 4 Oct 2026): Zamorak, Lord of Chaos 37188711; The Zamorakian Undercity/Strategies 37163315;
Transcript:Zamorak, Lord of Chaos 37087418; Transcript:The Zamorakian Undercity; Module:Rune pads calculator 36010899;
Amascut, the Devourer 37182388; /Strategies 37168867; /Strategies (Enrage Mode) 37193933; Transcript:Amascut, the Devourer
37180346; Transcript:Golden Palace (scenery); Transcript:Divine Protection 36795597; Transcript:Lone Soul 36811757; Infobox Buff
pages (ids and revids in the tables); Queen Black Dragon 37182339; /Strategies 37107887; Transcript:Summoning portal;
Transcript:Tortured soul (Queen Black Dragon); Transcript:Royal crossbow (unforged); music pages Holy Zamorak, Amascut's
Vision, Awoken. Voice ids: wiki File pages `{{Voice license|Speaker|id=N}}`, each checked present in cache index 14.

## 0. Gates

- `q_compile_full zamorak`: OK (out/zamorak-full, built at `2a2782a`; `524aafc` changes a test file only - tests are not in the
  compiled roots).
- JUnit (`junit-gate.sh`, label `zamorak-junit2`): **3,726 run, 6 failures = the baseline set** (Native950CityPopulationsTest x2,
  Native950BindingsTest x4). The first run (label `zamorak-junit`) had a 7th: `Native950RegionMusicCatalogTest` pins the
  region-music census (315 declared) and the 16 new music regions make it 331; the census was recomputed on the branch with
  the test's own fixture (probe: 331 declared / 323 resolved / 244 archives; without my regions 241 = master) and updated in
  `524aafc` (marked comment).
- Acceptances on out/zamorak-full (`gate.sh accept`, labels `zamorak-accept`, `zamorak-accept2`) - PASS:
  Native950BZamorakAcceptance, Native950BZamorakVisualsAcceptance, Native950BZamorakAuthenticityAcceptance,
  Native950BAmascutAcceptance, Native950BAmascutVisualsAcceptance, Native950BAmascutAuthenticityAcceptance,
  Native950BQueenBlackDragonAcceptance, Native950BQueenBlackDragonAuthenticityAcceptance, Native950KingQueenLifecycleAcceptance,
  Native950ClassicBossPresentationAcceptance, Native950AchievementQbdAcceptance, Native950BossDataAcceptance,
  Native950BossRosterAcceptance, Native950BossRewardsAcceptance, Native950BossWorldAcceptance,
  Native950BossInstanceWindowAcceptance, Native950AvFoundationAcceptance, Native950AchievementKillCountersAcceptance,
  Native950AchievementProgressionAcceptance, Native950AchievementsAcceptance.
  Native950BossSeamAcceptance: FAIL with its known first error ("boss Thrower#test:boss-thrower.standing failed and was
  isolated: java.lang.IllegalStateException: seam thrower: standing"). Native950AchievementQbdMasteryAcceptance (known
  failing): "FAIL after 0" (ArrayIndexOutOfBoundsException: 1 at line 95) - the identical first error on master (label
  `zamorak-master-qbdm`).
- `q_check_eol zamorak`: 0 rewritten files (every touched file keeps its master line endings).
- Everything committed on `b/zamorak` (`dfd4d90`, `a513fe7`, `c09b0a4`, `514990a`, `2a2782a`, `524aafc`).

## 1. Zamorak, Lord of Chaos (`zamorak`)

| # | item | before (master) | after (b/zamorak) | evidence | test |
|---|---|---|---|---|---|
| Z1 | entry menu | chat menu "Zamorak, Lord of Chaos": Normal / Hard (enrage) / Story / Join / Rejoin; chat "Last used / Choose / Cancel"; prompt "Enter Zamorak enrage (0 to N):"; extra line "Zamorak enrage: N%." | "WOULD YOU LIKE TO ENTER THE ZAMORAKIAN UNDERCITY?" Normal mode / Story mode / Enrage mode / Join an encounter / Not now; Enrage mode opens interface 720 "Choose initial enrage.": 0% enrage / Last used enrage (N%) / Select custom enrage / Cancel; custom prompt "Enter the enrage you would like to start at:"; the invented line is gone | Transcript:The Zamorakian Undercity "Enter after the first time" (title, options, 720 "SELECT AN OPTION" with "Choose initial enrage.", the custom prompt); patch 13 Nov 2023 "Last Used Enrage option has been added to the Zamorak encounter list"; 720 = Native950OptionSelector (cache-derived, DIALOGUE-UI) | ZamorakAuthenticity "entry menu and the 720 enrage window" |
| Z2 | Escape | leaves at once | "LEAVE COMPLETELY?" - "Yes, I want to leave the Zamorakian Undercity" / "Not yet." | Transcript:The Zamorakian Undercity | "escape asks LEAVE COMPLETELY?" |
| Z3 | secondary (grey/red) health bar | not drawn | HUD bar 3 (varbits 53297/53298): red = struct 46256 p8861 0xFF3737, grey = varp 10945 override 0x383030 | Strategies "Secondary Health Bar": "Zamorak possesses two health bars; his actual health and a secondary red or grey bar"; patch 23 Sep 2024 "Fixed an issue that was preventing Zamorak's health UI from appearing red."; cache CS2 17545 (bar 3 over the life bar, colour p8861 or varp 10945) - grade a; grey value INFERRED (p8861's cache default) | "boss bar: the grey / red secondary bar is HUD bar 3" |
| Z4 | phase-7 charge bar | none | bar 3 = charge / 100,000 cap while charging (colour override cleared), 0 when severed | Transcript: "A red bar showing how much damage Zamorak's charged attack will do also replaces his current life points bar." / "Zamorak's life points bar returns." | "phase 7: the fixated demon's warning pop-up, the charge bar over the life bar" |
| Z5 | warning lines | connection line uncoloured; fixated-demon line #EB2F2F; no pop-ups | both in #EB2F2F + the client's warning pop-up | Transcript `{{RSFont|...|colour=#EB2F2F}}` + `{{Pop-up|...|warning=yes}}` for "Zamorak's connection is currently too strong to the runes..." and "A Chaos Demon is fixated on you. Watch out!" | "pad refusal: #EB2F2F and the warning pop-up"; phase-7 pop-up scenario |
| Z6 | voice-over | overhead text only | every transcript line voiced (19 SOUND rows, `Native950BZamorakVoice`); in Infernus only in groups, the Decimate line also solo | File pages (e.g. "You made it. But this is as far as you go." id 54903, "HEED MY CALL!" 54896, "CHAOS, UNFETTERED!" 54604); patch 18 Jul 2022 "If you are in a solo encounter, you will hear the voice over from the Decimate attack. If you are in a group encounter, you'll hear all of the voice over whilst inside Infernus." | "voice-over: the engage line and a special in a group (in Infernus too)" |
| Z7 | music | no Region row: silence | Holy Zamorak (track 1564) in the crater and Infernus regions | Holy Zamorak: "unlocks in the boss encounter against Zamorak, Lord of Chaos ... simply entering the area is enough" | "music: Holy Zamorak in the crater" |
| Z8 | buff bar | none | Choking 41787 (+stack varbit 51494), Flames of Zamorak 41806 (+51509), Inner Chaos 41788, Sword of Edicts 41789 (while siphoning near the sword), "Protection prayers and deflection curses disabled" 37423 (5-tick countdown at the Adrenaline Cage) | Infobox Buff ids (Choking, Flames of Zamorak (status), Inner Chaos, Sword of Edicts (status) rev 36202230 "Removed upon moving away from the Sword of Edicts", Protection prayers... rev 36991144); stack vars = CS2 11077 cases (grade a); Strategies "drop the overhead prayers of all players for 3 seconds" | "buff bar: Choking with its stack count"; "buff bar: Sword of Edicts near the sword, the Cage's prayer lock-out with its countdown" (Flames/Inner Chaos share Choking's driver) |
| Z9 | phase-7 hex/edict stacks | computed with phase 6: the first rune keeps 6 stacks | reversed: stacks = activation index | Strategies "Phase 7": "Channeling the power of the corrupted runes, the order in which they were activated becomes reversed."; Module:Rune pads calculator rev 36010899 `pad[7] = i` | "phase 7: hex/edict stacks reversed" |
| Z10 | Adrenaline Cage barrage | split over everyone in the circle; nobody inside -> every crater player hit | the target only: magic inside the circle, soft typeless + 10 % drain outside | Strategies "Adrenaline Cage": "the targeted player will be subjected to additional attacks as indicated with a yellow circle around them. If the target runs away from this circle, they'll take soft typeless damage, have their adrenaline drained by 10% ... If standing in the circle, the hits only deal magic damage." (status-page source tables say otherwise - see 1.1) | "Adrenaline Cage hits only its target" |
| Z11 | Decimate stuns | every live member (Infernus included) | players in the arena (crater) at the start | Strategies "Decimate & Chaos Blast": "The player must stun Zamorak equal to the number of players in the arena ... If one or more players die before the mechanic, the amount of stuns required decreases as they are no longer in the arena." | "Decimate needs one stun per player in the arena" |
| Z12 | kill-count line | transcript line + the framework's generic "Your ... kill count is" | the transcript line only (module KC hook) | Transcript: "You have killed [number] Zamorak, Lord of Chaos in solo mode." | "kill: one KC line, the transcript's" |
| Z13 | line texts | "This world will burn." / "Step into the dark... meet your death." | "This world will burn" / "Step into the dark... Meet your death." (as transcribed, voiced 54729 / 54912) | Transcript:Zamorak, Lord of Chaos | voice scenario (routing) |

### 1.1 Zamorak - APPROXIMATED / LIMIT / contradictions
| item | grade | why |
|---|---|---|
| unpublished numbers (grey regeneration, pad charge, special timings and damages, trap counts, Choking ranges...) | APPROXIMATED | APX-zamorak-1..18 rows in attacks.tsv (kept from BOSSES10; wiki publishes no number) |
| Adrenaline Cage wording | contradiction, KEPT Strategies | Enervated / "Protection prayers ... disabled" source tables: "magic damage split between targets who remain at the chosen position, or typeless damage to all targets if no one stands in the targeted area", "2.4 seconds"; Strategies (the mechanics page; the main page no longer carries that text): target only, "3 seconds" |
| edict bar entries Anima Flow 46197, Haste 46193, Guardian's Triumph 46195 (+ cooldown 46196), Balance of Power 46194 | LIMIT | the structs carry no name param 2794 (8116 = 1: a client-built tooltip); `Native950BuffBar.driveBoss` refuses unnamed structs (framework rule left as is) |
| Anima Flow / Haste / Guardian's Triumph / Disintegrate / Affliction effects, Devotion off at 1,500 % | LIMIT | no ability-layer hooks (adrenaline per basic, cooldown scaling, shield piercing, heal reduction) |
| Enervated 28501 ("a halved adrenaline gain debuff for each hit taken") | LIMIT | needs the shared `Native950Abilities.modifiedGain` expression, which other bosses' hooks share on one line - not an additive insertion |
| hex statuses (Twinshot 46204/46198 ... Affliction 46209/46203), Fixate 41808, Lifeweaver 41810, Protector 41811, Shrouded in flames 41807 | LIMIT | displayed on Boss/Target: the combat-target panel route is not derived (coordinator decision 5) |
| Flames of Zamorak fill bar under the adrenaline bar; signature green spores | LIMIT | no derived component / spot id |
| Chaos witch abilities | LIMIT | no NPC ability layer (autos only) |
| instance window 1591 (structs 46270/46271) | KEPT unused | the transcript's mode choice enters directly; no 1591 step is transcribed |
| "Join an encounter" | LIMIT (native stand-in) | the retail group system is not native: rejoin the last encounter, else join by name |

## 2. Amascut, the Devourer (`amascut`)

| # | item | before (master) | after (b/zamorak) | evidence | test |
|---|---|---|---|---|---|
| A1 | Private encounter | chat: Normal mode / Enrage mode (N%) / Choose enrage (100-750) / (1,000-4,000) / Cancel; instance created without the 1591 window | "Select an Option": "Start new encounter." / "Join existing encounter."; "Choose difficulty.": "Normal mode." / "Enrage mode."; 720 "Choose enrage mode.": 100% ... 4,000% enrage + "Last used enrage (N%)"; "Your selected enrage is: N%." (#FFFF00); the 1591 instance window (struct 51838) | Transcript:Golden Palace (scenery) "Private encounter" | AmascutAuthenticity "Private encounter ..." |
| A2 | Join / Rejoin | shared generic join question | "Enter the name of a player in a battle you wish to join."; "You do not have a battle to rejoin." | same transcript | "Join and Rejoin texts" |
| A3 | music | silent | Amascut's Vision (1605) | music page: "unlocked ... while fighting against Amascut, the Devourer" | "music, intro voice-over, stun-drag colour and pop-up" |
| A4 | voice-over | text only | 48 SOUND rows (Amascut, Tumeken; File page ids) through `Native950BAmascutVoice` | File pages `{{Voice license|Amascut, the Devourer|id=...}}` | audio, defeat, pop-ups and Light Within scenarios (58296, 58356, 58202, 58321, 58153, 58379, 58205, stagger 58337/58237/58334) |
| A5 | colours and pop-ups | most lines plain, no pop-ups; the scarab-throw line printed twice | stun drag #EB2F2F + warning pop-up; Burden, chains, fragment, gateway scarab, carapace (red) and scarab throw (green) pop-ups; crocodile drain #FF0000 | Transcript:Amascut, the Devourer `{{RSFont|...|colour=...}}` / `{{Pop-up|...}}` | audio + "transcript pop-ups and lines ..." |
| A6 | phase-6/7 lines | "FALL TO THE SHADOW" only; no shadow-stun lines; no stagger line | "I WILL NOT BE SUBJUGATED BY A MORTAL!" then "FALL TO THE SHADOW"; "Your stun locks the Shadow of Amascut in place." + "Your companions will betray you... they always do."; one of "I..." / "Impossible." / "This cannot be the end..." on the stagger | Transcript sections "Calling shadow clones", "Stunning a shadow clone", "Getting stunned in phase 7" | pop-ups scenario; Light Within scenario |
| A7 | defeat | generic KC line; no completion time; no defeat lines | "Completion Time: t" (#2DBA14) or "... - New Personal Record! An improvement of s seconds!" (#F8D918); "I WILL NOT BE DENIED." then "NO!" (kneeling); "You have killed [number] Amascut, the Devourer in normal mode." / "... enrage mode." only | Transcript "Players defeating Amascut, the Devourer" | "defeat: completion time, overheads, one transcript KC line" |
| A8 | Divine Protection | framework safe death: the player dies and respawns at the arena entrance with the invented "Divine Protection resurrects you."; no immunity, no sickness | arrival "The gods will protect you from death once." (#00FF00); a lethal hit heals to full on the spot, "The gods protect you from death and your divine protection fades." (#00FF00 + pop-up); Recently Resurrected 5 ticks of immunity to every Amascut attack; Resurrection Sickness 20 ticks of -75 % damage on Amascut and her adds; "The resurrection sickness passes." | Transcript:Divine Protection rev 36795597 ("resurrecting you on the spot", "The player is healed to full health, loses the Divine Protection buff, gains the Recently Resurrected buff, and gains the Resurrection Sickness debuff."); Recently Resurrected rev 36795594 ({{Ticks|5}}, "Immunity to damage"); Resurrection Sickness rev 36795585 ({{Ticks|20}}, "Reduces the player's damage output by 75%") + its transcript | "Divine Protection: arrival line and buff, revive on the spot, Recently Resurrected, Resurrection Sickness" |
| A9 | buff bar | none | Divine Protection 50063 (stack varp 11774), Recently Resurrected 50064 / Resurrection Sickness 50065 (countdowns), Corruption 51841 (varp 12264), Blessing of Apmeken/Crondis/Het/Scabaras 51842-51845 (30 s), Enlightened 51846, Apmeken's Burden 51848 (countdown + varp 12268, moves with the burden, counter reset), Shadow Tear 51850 (varp 12277), Light Within 51856 (30 s) | Infobox Buff pages (ids, revids in presentation.tsv); stack varps = CS2 11077 cases (grade a) | corruption, burden, blessing, enlightened, Light Within, Shadow Tear, divine scenarios |
| A10 | Shadow Tear | every absorbed tear: its own hit 3 s later, scaled by all tears absorbed so far in the phase (never reset) | one 9-second timer from the first tear, no refresh, one magic hit of per-stack damage x stacks, stacks reset | Shadow Tear (status) rev 36936575: "9 seconds", "Gaining further stacks does not refresh the duration", "Deals magic damage per stack at the end of the duration" | "Shadow Tear: one explosion at the end of 9 seconds, damage per stack" |
| A11 | Lone Soul | silent | "Amascut is judging your soul. You can't directly benefit from Heal Other, Heal Group, or Intercept." (#50C332) at 2,000 %+ | Transcript:Lone Soul rev 36811757 | "Lone Soul line at 2,000%" |

### 2.1 Amascut - APPROXIMATED / LIMIT
| item | grade | why |
|---|---|---|
| unpublished damages/timings (orb flight, swipes, burden growth, tear damage, obelisks, Salawa, God of Destruction ...) | APPROXIMATED | APX-amascut-* rows (kept from BOSSES10) |
| a full instant kill while Divine Protection is held | APPROXIMATED | wiki Hitsplat: "Full instant kill. Death cannot be prevented." - not revived; the module keeps master's safe-death fallback (respawn in the arena, stack consumed) because the wiki does not say whether that death is the "one safe death" |
| Interceptor 51847 / Lone Soul 51858 bar entries | LIMIT | struct 51847 is empty in the 950 cache; 51858 has no sort keys (8114/8115) |
| target statuses (Cowardice, Carapace, Modesty, Healing in Strength, God of Destruction, Inner Darkness, Shadow Link) | LIMIT | combat-target panel route not derived (decision 5) |
| Lone Soul effect, crocodile "reduces adrenaline gain by 50%" | LIMIT | Heal Other/Heal Group/Intercept and adrenaline-gain scaling are not native |
| adrenaline bar over Amascut | LIMIT | no head-bar id evidence |
| Recently Resurrected vs full instant kills | KEPT | immunity covers every Amascut attack and hazard; full instant kills ("Death cannot be prevented") still land |

## 3. Queen Black Dragon (`queen-black-dragon`)

| # | item | before (master) | after (b/zamorak) | evidence | test |
|---|---|---|---|---|---|
| Q1 | Summoning refusal | "You need level 60 Summoning to enter the Queen Black Dragon's lair." | "Activating this portal requires a Summoning level of 60 or higher." (#87100C) | Transcript:Summoning portal "Without 60 Summoning" | QBDAuthenticity "Summoning refusal" |
| Q2 | Investigate | chat warning "The Queen Black Dragon is dangerous. Combat level 100 or greater is recommended." then 1591 at once | the description box ("You will be sent to the heart of this cave complex - alone. ..."), then "Select an Option": "Proceed." (1591) / "Step away from the portal." | Transcript:Summoning portal "Investigate (Grotworm Lair)" | "Investigate dialogue" |
| Q3 | rewards-chamber portal | "Leave the reward chamber": "Return to the Grotworm Lair." / "Return to the surface." / "Stay here." | "Teleport to:": "Underground portal." / "Surface." | Transcript:Summoning portal "Pass through (rewards chamber)" | "the end: ..." |
| Q4 | music | silent | Awoken (1082) | Awoken: "unlocks during the fight" | "music: Awoken in the arena" |
| Q5 | chat colours | plain | fire wall #f30, souls #90c, crystal #75A3BA, carapace #69A345, extreme breath #b56d00 | Queen Black Dragon/Strategies rev 37107887 (RSFont colours) | "chat lines ...", "tortured souls ...", "form and extreme-breath colours ..." |
| Q6 | tortured soul line | always "NO MORE! RELEASE ME, MY QUEEN! I BEG YOU!" | one of the transcript's six lines | Transcript:Tortured soul (Queen Black Dragon) "Before releasing chaotic cloud" | "tortured souls ..." (pinned unit .9 -> the sixth line) |
| Q7 | extreme breath centre | x 1437..1445 (nine columns) | x 1439..1443 (the artefact column and two either side) | Strategies: "Standing in the middle (the first artefact) and the two columns of tiles on either side of the actual platform will deal increased damage" | "extreme dragon breath: the centre ..." |
| Q8 | invented texts | "The artefact restores part of the enchantment. A magical platform appears.", "Time stops around you." and other wording with no source | removed / the 910 encounter's own texts: unguarded ("...the first artefact is now unguarded."), slumber (#33FFFF), stairs, time stop, platform lines | no transcript exists for these; the legacy 910 encounter (QueenBlackDragon) texts - grade INFERRED | chat lines, the end, "form ... time stop and platform lines ..." |
| Q9 | Brandish (royal crossbow) | invented "You need level 70 Smithing ..." / "The Queen's flames fuse the parts into a royal crossbow." | outside an instance "You must be near a source of flames hot enough to forge the crossbow to perform this action."; inside "You brandish the royal crossbow in front of you."; in the extreme-breath window with 70 Smithing "Exposed to the Queen Black Dragon's strong flames, the royal crossbow is now complete!" (#00FF00) | Transcript:Royal crossbow (unforged) "Brandish" | "Brandish outside an instance"; "... Brandish in the forge window" |
| Q10 | attacks.tsv citations | "Current encounter mechanics; unpublished timing is separately identified" on every row | verbatim quotes per number (Bite/Swipe max 2,480, Extreme centre "max_spec = 6,500", Extreme edge "2500 (7500)", ...) + const rows extremeCentreWest 1439 / extremeCentreEast 1443 / platformSouth 6364 | infobox + Strategies | Native950BossDataAcceptance (loads/validates the table); the centre scenario reads the consts |

### 3.1 QBD - APPROXIMATED / LIMIT
| item | grade | why |
|---|---|---|
| platform/convulsion cadence, breath protection | APPROXIMATED | APX-qbd-* rows |
| time stop length (17 ticks) | APPROXIMATED | not published |
| "Queen Black Dragon" track after Awoken | LIMIT | the region catalog plays the first name only |
| Song from the Depths reduction, time-stop haze, reward interface | LIMIT | no number / 1285 invalid in 2721 / not derived |

## 4. Shared / framework insertions (all marked `BOSSAUTH zamorak`, additive, no behaviour change for other bosses)
1. `game/com/rs/game/Region.java` `getMusicNames`: switch cases 5731 -> "Awoken"; 5912-5915, 6168-6171 -> "Holy Zamorak"; 8989,
   8990, 9248, 9501-9504 -> "Amascut's Vision" (regions that had no music row; tested by the three music scenarios).
2. `Native950BossHud`: `Config.thirdColour` (default `Integer.MIN_VALUE` = never written), `thirdColour(battle, rgb)`,
   `VARP_THIRD_COLOUR = 10945` written in `refresh` only when set; `closeBar` resets 10945 to -1 if an override was sent.
3. `Native950BossModule.killCountMessage(p, count, hard)` default `null` (= the generic line, unchanged) and
   `Native950BossKillCount` asking the owning module ("" = no line, text = that line). Zamorak returns "", Amascut its line.
4. `Native950BossInstanceUi.joinPrompt(p, key, question)` overload; the old `joinPrompt(p, key)` delegates with its old text.
5. `Native950MeleeCombat.playerDied`: one line after the Nakatra revive -
   `if(Native950BAmascut.revive(player,bypassImmortality&&bypassLifeSigns)){Native950BossCombat.playerRevived(player);return;}`
   (false for anyone not in an Amascut normal-mode instance holding the stack; after sign of life, as the Strategies says).
6. Test `Native950KingQueenLifecycleAcceptance`: after the portal Investigate click, `Native950BQueenBlackDragonAcceptance.proceed(a)`
   (Continue + "Proceed.") - the transcript dialogue now precedes the 1591 window.
7. Test `tests/modern947/Native950RegionMusicCatalogTest`: the census pins 331 / 323 / 244 (was 315 / 307 / 241) for the 16
   regions of item 1 (marked comment). Merge note: any other branch adding music regions changes these numbers too.

## 5. Tests
Added (branch-only, real sessions, encrypted inputs, production ticks; only master APIs so the negative control runs by name):
- `Native950BZamorakAuthenticityAcceptance` - 13 scenarios + hygiene, 82 checks PASS.
- `Native950BAmascutAuthenticityAcceptance` - 13 scenarios + hygiene, 93 checks PASS.
- `Native950BQueenBlackDragonAuthenticityAcceptance` - 9 scenarios + hygiene, 32 checks PASS.
Changed for the authentic menus/dialogues (all PASS): `Native950BZamorakAcceptance` (219), `Native950BZamorakVisualsAcceptance`
(117), `Native950BAmascutAcceptance` (152, `privateEncounter` helper), `Native950BAmascutVisualsAcceptance` (189),
`Native950BQueenBlackDragonAcceptance` (50, `proceed`/`cont` helpers), `Native950KingQueenLifecycleAcceptance` (62).

Negative control (branch acceptance sources compiled against master's classes and resources, run on master):
Every scenario fails on master at its own first new check; hygiene passes on master in all three (logs
temp/bossauth/out/zamorak-logs/neg-z3.log, neg-am3.log, neg-q3.log):
- Zamorak 13/13: entry ("Enter shows the transcript's title ..."), escape ("Escape does not leave at once"), HUD (bar 3 = 0/0),
  pad refusal (uncoloured), music (none), voice (no 54903), Choking (no entry), Cage (the other player is hit), Sword of
  Edicts (no 10624(41789,1)), Decimate (2 stuns needed), phase 7 (rune B has 6 stacks), last-stand pop-up (none), KC (a
  second generic line).
- Amascut 13/13: entry (chat menu), join (generic question), audio (no track), defeat (no Completion Time), Divine
  Protection (no arrival line), Corruption / Burden / Blessing / Enlightened / Light Within (no bar entry), Shadow Tear (a hit
  before 9 s: 297 HP), Lone Soul (no line), pop-ups (no Burden pop-up). (Run before the stagger-voice check was appended to
  the Light Within scenario, whose first check already fails on master.)
- QBD 9/9: Summoning refusal (master text), Investigate (no description box), music (none), fire wall (uncoloured), souls
  (always the first line), extreme centre (1438 counted), form colours (uncoloured), the end (master's slumber text),
  Brandish outside (master text).

## 6. What still differs and why
- Framework-level (REQUESTS to the coordinator, not changed here): every boss kill prints the engine's "You defeat the <name>."
  (Native950BossCombat), not in these transcripts; the generic instance lines "Welcome to your session against: <boss>." /
  "This arena will expire in [number] minutes, or instantly if no one is present." (Transcript:Amascut) are not sent by
  Native950BossInstances; attack refusals go through `Native950Interactions.reject` (sentence-cased, no colour), so a coloured
  refusal line is impossible without a framework change (the pop-ups carry the colours instead).
- The LIMIT rows above (target panel, edict entries, ability-layer effects, adrenaline-gain scaling, cache-absent ids).
- Unpublished numbers stay APX-tagged in the data tables.

## 7. Live checks (`;;nxt` with the coordinator's deploy)
- `;;nxt boss zamorak tp` - talk/enter: the "WOULD YOU LIKE TO ENTER ..." menu; Enrage mode -> the 720 window; Escape -> "LEAVE
  COMPLETELY?"; in the fight: grey/red second bar on the boss bar, Holy Zamorak, voice lines, Choking/Inner Chaos/Flames/Sword
  of Edicts entries, the 3 s prayer lock-out debuff at "CHAOS, UNFETTERED!"; phase 7: the red charge bar. `;;nxt boss zamorak
  status|kc|reset`; visuals preview `;;nxt boss zamorakfx <role>`.
- `;;nxt boss amascut tp` - Golden Palace doors: Private encounter menus, 720 enrage list, "Your selected enrage is", 1591;
  normal mode: "The gods will protect you from death once." + the Divine Protection entry; die once: revived on the spot with
  Recently Resurrected / Resurrection Sickness; Amascut's Vision, voice-over, Corruption stacks (enrage), Apmeken's Burden,
  Blessing, Shadow Tear, Light Within entries; defeat: Completion Time + KC line. `;;nxt boss amascut status|kc|reset`;
  `;;nxt boss amascutfx <role>`.
- `;;nxt boss queen-black-dragon tp` - portal Investigate: the description box -> "Proceed." / "Step away from the portal.";
  below 60 Summoning the red refusal; in the lair: Awoken, coloured attack lines, soul lines; rewards-chamber portal
  "Teleport to:". `;;nxt boss queen-black-dragon status|kc|reset`.
