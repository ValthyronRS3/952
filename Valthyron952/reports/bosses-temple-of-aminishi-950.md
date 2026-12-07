# Temple of Aminishi — native950 checkpoint, 26 September2026

Status: playable native ED1 promoted into the shared survey checkout; fidelity work remains. No primary-server integration, commits, deployment, live server, or real player changes.

## What changed

Eight native classes own the five-section dungeon and Seiryu collar, current-Wiki profiles for54 forms,277 authored room actors,13 possible minibosses,31 linked gates, all three boss encounters, normal and unsafe Story mode, private1–3-player persistent runs, checkpoint travel, manual per-player loot/KC, and saved run reconstruction. The fourth group member is refused. Boss team size is captured at encounter start so a trio member leaving cannot improve loot to duo rates. Departed/non-damaging players receive no boss rewards.

The shared Elite Dungeon services now use the authoritative Native950Dungeoneering token balance and the existing native skill save, with an atomic migration marker for the earlier ED-local counter. A cache-pinned Marmaros Talk-to dialogue sells the chest upgrade for750000tokens once; chest Bank and last-preset routes use native bank services. Actual saved Curse completion grants10% damage reduction; AUTO access does not fake completion.

The spotlight uses the current Wiki UTC daily rotation anchored2025-08-24, and persists a fifth selected miniboss for spotlight runs. Native placement fixed the aquatic Arhat paragon and moved Menaphite guard captain one tile west onto valid950 floor. Seiryu's actual collar is bridge-lowered onto source plane1; encrypted shackle actions now travel in both directions in8ticks, suppress outgoing attacks while climbing, and cancel cleanly when he wakes.

## Evidence

- `temp/bosses/out/ed1-promoted/Native950BossAminishiAcceptance.log`: PASS159 native checks. Encrypted entrance, attacks, group join, both shackle directions, fishy treat and upgrade/bank actions and decoded varbit44067 chest-state publication; all13 miniboss placements; Guardian flames/spout/locks; Masuta phases/waters/Calm Waters; Seiryu threshold/collar/crystals; all three separate solo records; group eligibility and rewards; replay prevention; persistent reconstruction; pet custody;48stack chest limit/overflow/bank claim; currency migration and actual quest-completion distinction. Uses isolated temporary saves and manual ticks.
- JUnit PASS11: Native950EliteDungeonProgressTest4, Native950BossPersistentGroupTest4, Native950EliteDungeonSpotlightTest3.
- Source evidence: current Wiki API snapshots `temp/bosses/out/roster-audit/ed1-*-live.json`, `ed-trilogy-current.json`, `ed-resume-current.json`; dossiers in `temp/bosses/dossiers/temple-of-aminishi.md` and paired950 cache pins in the module resources.

- Fresh Changed compile: 350 Java sources. After the spotlight hook, focused Java compilation and 68 death regression JUnit tests passed. The saved death ledger now emits codec version5 with spotlight flag4, preserving versions1–4. Native real-hit Story death recovered, escrowed an unprotected item, kept run progress, and retained the20% reclaim discount after the UTC rotation. The discount follows the existing multiplicative fee-reduction order.

## Remaining work

See `resources/native950/bosses/temple-of-aminishi/LIMITATIONS.md`. Main gaps are room/miniboss ability rotations, unpublished provisional timings, missing presentation, Seiryu jump damage batching and extra-player enigma counts, offline owner save custody, dedicated logout/revive and grave/rejoin checks, Dungeoneering XP, chest teleport network/trilogy payout and conditional loot. ED2/ED3 are not completed by this checkpoint.

Story remains follow the specific current boss/miniboss drop tables: Guardian and Masuta, plus Oyu25631/Menaphite guard captain25626/Yukimura25629, still drop bones. This is a deliberate resolution of the generic Elite Dungeons overview wording that says only lore books. Normal room mobs still drop nothing in Story. Guardian remains/overflow are placed on verified clear4743,9148,1 instead of its blocked pool centre4743,9139,1.
