# Modern boss fight pass — 29 September 2026

Scope: Hermod, Rasial, Kerapac, Raksha, Kezalam, Nakatra, Flesh-hatcher Mhekarnahz, Zemouregal & Vorkath, Zamorak and Amascut. This is a source, current-cache and headless protocol pass. It does not establish complete retail parity or certify rendered animation appearance and audible playback in a live game client.

## Changes

- Enabled the actual cache-defined boss health HUD for all ten encounters. Each new HUD row carries the SHA-256 of its current cache bytes, and its struct names the boss and links the appropriate Beasts entry. Life points come from the live encounter, including group/hard-mode scaling. Phase transitions update the zero-based phase value, and death/reset closes the HUD.
- Decoded script 17553 rather than assuming a shared mode convention: Raksha uses 1 Solo / 2 Duo; Kezalam and Nakatra use 0 Normal / 1 Hard; Kerapac uses 1 Normal / 2 Hard; Hermod uses 1 Normal or group size; Zamorak and Amascut use their enrage values.
- Raksha's HUD temporarily displays dome shield current/maximum life points while charging, then returns to the boss's life points when the shield breaks or the attack resolves. This behavior is explicitly documented by the Wiki.
- Raksha's Inner Power count now sends its pinned varp 9668, read by current-cache script 11077 case 45036. The buff uses the scoped boss buff lifecycle and clears when consumed/expired/removed. The existing immediate-activation approximation is unchanged.
- Fixed Zemouregal's phase-four rotation: the self-scheduled Bone Spikes special never advanced the rotation counter, so it repeated indefinitely and prevented later Blood Siphon and Death Skulls slots. Consuming the special now advances the counter. Extended the actual encounter acceptance through that sequence after Vorkath leaves.
- Kerapac's next attack no longer cuts short the transition animation. The previous five-tick approximation ended phase transitions while the pinned clips still had 3–11 ticks to play. Completion now follows their verified durations (12 ticks into phases 2/3, 8 into normal phase 4, 16 into hard phase 4); invulnerability, healing and the enrage message share that boundary. Normal attacks resume on the next tick. Hard phase 4 waits one additional publication tick so the first cast reaches the client when the teleported boss is re-added, instead of being dropped by the verified NPC teleport quarantine (`Native950NpcInfo` retained/addition handling). The Wiki specifies only "a few seconds" and attacks immediately after hard phase-four entry, so this remains a documented timing approximation rather than a claim of retail tick parity. Scheduled visual checks cover all six normal/hard transitions.
- Added HUD assertions to the existing current-cache fight/visual acceptance scenarios. Existing animation, graphics, damage timing, reward and ownership tests are retained.

## Evidence and status by encounter

“Audio present” below means the configured body/effect sequences contain sound references and those referenced base audio archives exist in the paired cache. The census also includes preview-only assets; its counts are an asset audit, not proof that every listed effect plays during combat. No guessed sound or animation IDs were added.

| Encounter | Boss fight UI | Animations and sound evidence | Mechanics audited | Remaining gaps |
|---|---|---|---|---|
| Hermod | Added HUD 47804, scaled live LP and group-size label; closed on death | Existing basic 20943, smash 21654, summon 21652, death 21650, phantom 37372; Obliterate floor smoke/impact. 5 of 12 listed body/effect sequences have sound tables, no missing base sound archive | Four opening basics and nine-action cycle; aimed 3x3 smash disables protections; two phantoms grant immunity; Necromancy-only direct damage; LP scaling | Phantom death animation unidentified; spawn animation and several effects remain inferred/unbound. No dedicated immunity icon |
| Rasial | Added HUD 47805 and phases 1–4, close on death | Existing spell caster/impact/projectile effects and conjured-add animations; 10 of 24 sequences have sound tables, no missing base sound archive | Threshold phases, Death Spark, Touch/Finger, Soul Sap/Volley, timed conjures, Shadow Step, ghost wall, final-phase explosions | Rasial body sequences 35632–35644 still fail the legacy/animaya compatibility gate; they were not enabled without model evidence. Final-phase floor shadows and boss resource icons/obelisk bars remain unbound. Full boss animation parity is not achieved |
| Kerapac | Added combat HUD 45409 (avoided quest variant 44590); normal/hard labels and four phases | Existing entrance, autos, Shatter, slams/root, lightning, echoes, transitions and death; transition clips now finish before the next auto; 11 of 13 sequences have sound tables | Drain entry/tank, repeating auto/special cycle, dodgeable Shatter, three slams, lightning walls, recorded echoes, normal Fury and hard time threads | Warp Time has a server-side method but no in-game activation route; specialist clone/tear/Fury UI and unproven projectile/effect roles remain incomplete. Transition timing is cache-aligned, not verified against retail |
| Raksha | Added HUD 45037 with Solo/Duo; dome replaces health; Inner Power varp 9668 now wired | Existing three-style autos, sweeps, bombs, stomp, siphon, mind flay, dome, gate and adds; 27 of 57 sequences have sound tables | Four phase rotations, pool siphoning/anima, movement avoidance, manifestations, dome/fragments and Inner Power | Native extra-action activation remains missing; Inner Power still activates on collection. Charge movement remains a reposition approximation; boss-owned buff panel/charge bar and Keeper voice lines are unbound |
| Kezalam | Added HUD 49996, correct Sanctum mode mapping and three phases | Existing melee/magic, blast telegraphs, prison/bombs, line timing, siphon and obelisk sweeps; 14 of 19 sequences have sound tables | Phase-specific rotations, distance-dependent blasts, prison/bomb interaction, scarab stun vulnerability, obelisk healing/timeout, normal resurrection | Dedicated obelisk timer/adrenaline meters remain unbound; geometry/timing approximations in the existing limitations remain |
| Nakatra | Added HUD 49997, correct Sanctum mode mapping and four phases | Existing autos, Soulfire/hieroglyphs, charge/release, shockwave, devour, Nefthys and Shadowsands adds; 18 of 31 sequences have sound tables | Thresholds, phase rotations, corruption scaling, Nefthys interruption, Shadowsands/glyph choice, Barrage/disorientation, normal revives and hard differences | Boss corruption icon, Nefthys/howl and other charge meters remain unbound; some death/phase effects and original geometry approximations remain |
| Flesh-hatcher Mhekarnahz | Added HUD 956 scoped to each owner's battle; death closes before corpse transfer | Existing cast/projectile/impact, square/zone telegraphs, slam, sacs/seekers and corpse; 6 of 14 sequences have sound tables | Four autos before specials, shuffled non-repeating zone order, square avoidance, immunity during minions, solo-together ownership and completion flow | No complete client-visible owner isolation certification; unbound presentation candidates and original positioning approximations remain |
| Zemouregal & Vorkath | Added primary HUD 49042 for Zemouregal; phases and completion/reset lifecycle | Existing Vorkath flight/turn/breath/pools/auto and Zemouregal spells; 25 of 52 sequences have sound tables | Siege/modes, power/empowerment, Vorkath phase transitions and ballista, minions, barriers, post-flee rotation. Fixed phase-four repeating-special lock | Linked Vorkath HUD struct 49043, power meter, Empowerment icon and native ballista button need client mapping. Some Vorkath projectile/impact and minion animation roles remain unbound. Primary HUD is not a complete dual-boss display |
| Zamorak | Added HUD 46256, enrage and phase seven for last stand; close on banishment | Existing cadence variants and typed Beasts guide specials, demon/channeller effects; 22 of 49 sequences have sound tables | Grey/red/green stages, edict charging, attack cycle, Infernus, Decimate, Cage, destruction, last stand | Primary HUD does not yet expose the full grey/red shield and charge meter behavior. Native boss buff icons and remaining ability-layer limitations require further work |
| Amascut | Added Beasts-linked HUD 51839, enrage and all seven phase updates; close on defeat (avoided tiny-LP struct 50216) | Existing autos/rapid swipes/tri-colour/crush/triple, prison channel/recovery, finale and add sequences; 22 of 30 sequences have sound tables | Phase caps, style/special cycle, prisons, scarabs, final phases, enrage conditions and fight completion | Black-health display, blue/green timers, adrenaline/charge meters and several buff icons/effect roles remain unbound; existing phase-six vision/timer and resurrection approximations remain |

## Sources read during this pass

Fresh public MediaWiki API snapshots are under `temp/boss-pass-modern/wiki*.json` and the corresponding extracted `.txt` files. Their revisions match the mechanics evidence used by the existing encounter tables, so this pass preserved those documented rules except for the demonstrated implementation bug.

- [Hermod strategies](https://runescape.wiki/w/Hermod,_the_Spirit_of_War/Strategies), revision 37163991.
- [Rasial strategies](https://runescape.wiki/w/Rasial,_the_First_Necromancer/Strategies), revision 37145543.
- [Kerapac strategies](https://runescape.wiki/w/Kerapac,_the_bound/Strategies), revision 37174287.
- [Raksha strategies](https://runescape.wiki/w/Raksha,_the_Shadow_Colossus/Strategies), revision 37179725. Shadow Detonation explicitly replaces the LP HUD with shield LP.
- [Sanctum of Rebirth strategies](https://runescape.wiki/w/Sanctum_of_Rebirth/Strategies), revision 37180951, including Kezalam/Nakatra and the hard-mode section on the same page.
- [Flesh-hatcher Mhekarnahz strategies](https://runescape.wiki/w/Flesh-hatcher_Mhekarnahz/Strategies), revision 37088392.
- [Zemouregal & Vorkath strategies](https://runescape.wiki/w/Zemouregal_%26_Vorkath/Strategies), revision 37180371. Phase four retains Zemouregal's earlier attack pattern.
- [The Zamorakian Undercity strategies](https://runescape.wiki/w/The_Zamorakian_Undercity/Strategies), revision 37163315, containing Zamorak's mechanics.
- [Amascut strategies](https://runescape.wiki/w/Amascut,_the_Devourer/Strategies), revision 37168867.

Local evidence: `tools/boss-pass/hud-structs-2721.txt` (full current-cache HUD/Beasts scan); `temp/boss-pass-modern/cache-census.txt` (HUD hashes, sequence/audio census); `temp/boss-pass-modern/hud-scripts.txt` (decoded retail mode/counter scripts); `temp/boss-pass-modern/raksha-buff.txt` (Inner Power stack binding). Cache accessed through read-only readers. Reviewed existing `protocol-analysis/bosses10-*` visual/mechanics reports, the AV foundation report and boss limitations; their obsolete “framework refuses HUD/sound” claims are superseded by this pass.

## Validation

All 20 current-cache acceptance programs pass with exit code 0. The initial coordinated build was followed by narrow compilation of the final Kerapac/Raksha changes and affected tests; the root pass coordinates the final complete rebuild and shared foundation/roster/presentation checks. Logs are under `protocol-analysis/boss-pass-validation-2026-09-29/` and final results are matched against each program's final `PASS Native950B...` line, not intermediate scenario output.

| Main suffix (`Native950B…`) | Mechanics checks | Visual/presentation checks |
|---|---:|---:|
| Hermod | 73 | 53 |
| Rasial | 67 | 121 |
| Kerapac | 110 | 215 |
| Raksha | 64 | 74 |
| Kezalam | 278 | 210 |
| Nakatra | 124 | 151 |
| FleshHatcherMhekarnahz | 116 | 69 |
| ZemouregalVorkath | 80 | 130 |
| Zamorak | 219 | 107 |
| Amascut | 155 | 189 |

Mains are the listed suffixes plus `Acceptance` and `VisualsAcceptance` (20 programs; 2,605 assertions). The expanded Kerapac test checks all six transition windows tick by tick, rejects early auto casts, and proves the first hard-phase-four cast survives NPC teleport publication. Raksha reads the actual decoded varp 9668 frame, checks the stack count, then requires zero and an absent icon after the kill. Zemouregal's regression positions the player on a real projectile-LOS tile and advances the real encounter scheduler from the Bone Spikes slot through the later specials.

No server deployment/restart or cache modification was performed. Backups of edited existing boss source/resources are in `backups/boss-pass-modern-20260929`. Reward generation, save formats and NPC ownership were preserved.
