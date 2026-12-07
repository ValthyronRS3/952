# TOP50 continuation — quest, melee ability, trading and material storage

Working project only: <project>. 950OpenSource was not touched. Entry49 remains DO NOT ATTEMPT. ROADMAP-TOP50-IMPLEMENTATION.md is the honest per-entry ledger; this batch does not complete the entire roadmap.

## Preserved state

Root backup: implementation-backup/2026-09-20-quest-combat-trade-materials-115010 contains shared originals, deployed jar, lobby classes, roadmap and all modern950 profiles before this turn. Quest registry backup is implementation-backup/restless-ghost-2026-09-20; trade backup+hash manifest is backups/top50-trade-eligibility-2026-09-20. Acceptance source backups include backups/top50-material-transfer-acceptance-2026-09-20.

Current-turn primary x baseline hash is A33649C204349B954C4E2A496F158CA041150966517A692ABFBB2D7DD94F4E28; this matches the before-turn profile backup. The earlier handoff C0EA hash is stale because the user played between turns. Do not restore an old profile over their current progress. All automated acceptance uses temporary/in-memory profiles. Live testing uses z only.

## New implementation

### #13 The Restless Ghost

Current quest key11/definition27/varp2324 stages1..5 and1QP. Natural Father Aereck456 in Lumbridge church and Father Urhney458 in the swamp hut; worn ordinary ghostspeak amulet552; private ghost457; actual coffin base89480 at3250,3192,10/1 (visible89481/89482), current burial mound47713 at3235,3146,10/2 (visible47714/47715). The skull553 triggers a hostile public warlock459; killing it is not required. Saved pending reward survives full backpack/relogin; exact125Prayer lamp41379 plus5ancient bones15410. Lamp is unscaled125; bones use existing200basePrayerXP and server7xPrayer rate. Lost/banked items, stage/callback/reward ownership and authored-capacity refusal tested. Existing quest feature storage suffices; no save version change.

Warlock has exact cache magic accuracy3=150, damage965=200(20displayedLP), rate14=4, armour2865=150 and500LP. Unknown combat skill levels retain authored0 in this quest-only profile under approximate RS2 accuracy. Exact-profile damage adapter preserves sub-ten engine damage; generic catalog unchanged. No guessed attack/projectile/cinematic. Capacity query on Native950World prevents quest inputs throwing at2048 authoredNPCs. NPC visibility guards protect the personal ghost in both publication and input paths.

### #9 Manual Punish

Current active melee enum10147 child9->14700; old Slice is absent (its historic child is now Rend). Native Powers/Melee1450:3 child9 Activate1, item-1, requires actual/baseAttack60. Cooldown40ticks, adrenaline90/1000,110–130% current ability damage,2.5x only strictly below half targetHP. Logarithmic current Strength formula and ordinary critical damage; source-derived weapon animation. Queue consumes only in real post-movement combat phase and advances both hand timers; shared3tick activation gate with Anticipation. Eligibility is pinned ordinary metal weapons/armour, plus neutral cosmetics. No full EOC, actionbar/Revolution, special gear procs, native cooldown/buff overlays or Bloodlust spenders. Bloodlust is bounded session state only. No persistent ability feature tag.

New guarded provoke(Player,NPC) starts NPC retaliation without forcing player attacks. Existing Anticipation and life-sign acceptance needed true tick advancement after the shared activation gate rather than assuming immediate first swing; assertions retain real incoming damage and rescue behavior.

### #31 Ordinary trade eligibility

Replaced29-ID allow-list with independently audited positive current-cache policy:6,248 ordinary bases+5,425 exact reciprocal notes=11,673 identities,11,686 raw pins. Positive opcode65 plus Drop; exclude bound/lent/shard/template, special/quest/nonbankable/transfer markers and all modified item state. Coins995 remains pinned currency exception. Old ID1127 is Convert-only; canonical modernRuneplatebody45543 is eligible. Two-stage ownership, controller guards and durable paired-save transaction implementation are unchanged. Lending, pouch offers and special transfer transformations remain unsupported.

### #26 Interactive material660

Store on material containers now opens native660; workbench has Open material storage after existing choices. Read-only477 remains. Inventory93->660:19 and885->660:26 use actual direct slot children,1/5/10/All/X and Examine; Close14, WithdrawAll28, DepositAll30. Map45 ordinary material IDs from enum14058 (skip tutorial first2) to historical64saved slots by identity. All operations share staged inventory+material publication, exact saved/inventory/controller/channel/origin/action claims and reentry guards. Legacy workbench transfer and restoration now use the guarded boundary too. Cancelled/replaced restoration cannot consume or reward. X has exact pending ownership, expiry and Escape cancellation. Old views do not close replacement windows; temporary capacity varbit is restored even when parent is replaced.

Existing local full45-type storage policy is preserved using visual47022=3 only while open; no qualification or purchased upgrade is saved. Current cache capacity is30/35/40/45, whereas older wiki cache says25..40. Research is hidden. Tutorial49444/49445 are refused by660 with a useful message and remain supported by existing workbench menus. Notes and modified materials are not stripped/converted. No save format change.

## Verification

Full integrated Gradle test/jar/runtimeclasspath build:2011tests,0failures/errors,2existing skips. Logs/build-valthyron952.log. Actual-cache final acceptance logs use prefix logs/top50-quest-materials-final-:
- MaterialTransfer2770checks/605encryptedinputs/4476frames; all45 identities, quantities, callback/owner/expiry/full/overflow/stale guards, actual temporary save reload and cancelled restoration.
- ArchaeologyStorage161checks/9inputs; InventionArchaeology83manufacture+242restoration recipes,5472ticks/7184frames; ProductionUi102ticks/610frames.
- RestlessGhost201checks/99inputs/3097frames/13save-relogin rounds.
- Punish1232checks/21inputs/266frames; Anticipation368checks/35inputs/71frames; focused/offensive+existingcombat46unitchecks.
- Trade6132checks/106inputs/1866frames with18newfamilies and paired saves; Bank104inputs/4904frames; ShopSafety156checks/92inputs/1573frames; DeathLedger28checks.
- LifeSigns4035checks/4inputs/1320frames. The initial failure was an acceptance fixture expecting an immediate incoming swing during the shared3tick activation gate. The corrected fixture advances bounded real combat ticks and still proves a positive lethal hit, rescue, cooldown, persistence and death behavior. The initial log is preserved with the -before-gcd-fixture suffix.

Per-feature reports: top50-restless-ghost-2026-09-20.md, top50-offensive-abilities-2026-09-20.md, top50-trade-eligibility-2026-09-20.md, top50-material-transfer-2026-09-20.md under Valthyron952/reports. Generators, cache pins and evidence are retained. Material regression first failed before Store was implemented; trade regression first failed on Ironhatchet1349 under the old allow-list.

## Deployment and live verification

Deployed jar SHA-256: `458230C69429E53A9116E86B264958780C8D71760CD4C4DD276AC0FB0FCFF168`. Built and installed jars match. Lobby rebuild and paired-cache preflight passed. Server PID17660 remains running with all content enabled; test client PID23064 was closed cleanly after the world removed z. Client was reopened at login as PID9160 for the user. Check current process identity rather than assuming these PIDs remain valid.

The final shared suite contains2011 tests, zero failures/errors and two existing skips (205 XML suites). The final jar-only compile reused the passing suite and changed only acceptance fixtures. Build log was overwritten by that final jar-only build; retained test XML is the full-suite evidence.

Live signed-in z/z World1 check: actual workbench115421 opens native660 from Open material storage. Empty layout and border rendered correctly. Five test Third Age iron49460 were added through the local item command. Deposit-5 moved all five into storage; Withdraw-X of3 left2 stored and3 carried; Deposit All restored5 stored; Withdraw All returned5 carried; Deposit All and right-click Withdraw-All repeated the last-stack transfer successfully. Coins, logs and shrimp stayed in the backpack. Main Close and subsequent normal walking passed with the game world visible. Header dragging did not reposition the window; relocation is not claimed verified. Quest and Punish rendering were not manually checked in this batch; actual-cache/session acceptance covers their implemented contracts.

Primary x save hash remains A33649C204349B954C4E2A496F158CA041150966517A692ABFBB2D7DD94F4E28, identical to this turn's backup. Only z was used live; it retains the five test materials and is beside the Archaeology campus workbench, last logged position3357,3396,0. No live test NPC/object spawns were introduced. No character-save version changed.

## Continuing work

Continue bounded roadmap entries using current cache contracts and ordinary910 structures. Large remaining systems include achievements, playable minigames, POH/dynamic instances, GE, broader quests and ability families. Current transfer660 is implemented; Archaeology collections/relics/mysteries remain. Keep the documented ordinary subset boundaries explicit and do not substitute speculative packet/interface/item IDs.
