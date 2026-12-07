# Familiar combat checkpoint — 2026-09-19

Implemented native combat assistance for 25 of the 91 pinned familiar profiles. Ordinary following, recall, lifetime, resource costs, logout restoration, restricted-area suspension, storage and utility moves remain on the existing owner lifecycle. These additions use real native NPC movement, animation masks and hit updates.

The supported set is spirit terrorbird, granite crab, bunyip, unicorn stallion, dreadfowl, spirit wolf, desert wyrm, spirit scorpion, spirit spider, albino rat, all six ordinary minotaurs, spirit mosquito, steel titan, abyssal titan, moss titan, iron titan, nightmare muspah and the three ordinary demon familiars. Seven familiar profiles have no combat parameters. Another 59 with combat parameters remain excluded until their authored attack animation roles are verified.

Runtime verification pins the current NPC identities, positive combat parameters, cache attack speed, and 23 current animation definitions. The animation evidence compares their existing authored 910 attack roles against the current 950 definition/frame or skeleton compatibility; it does not assign a sequence from numeric proximity. The factual row catalogue and exclusions are in `top50-familiar-combat-bindings.json`. Cache parameter 26 is a combat class, not an attack style.

Damage and accuracy use current cache fields. Accuracy adds half the familiar skill term to equipment accuracy and retains an accuracy roll; a miss deals zero instead of applying player damage-potential scaling. Raw familiar damage divides by 100 for engine HP. Ranged and magic attacks retain the existing native seven-tile footprint/projectile clipping bound. Ordinary attack timing comes from cache parameter14. Published familiar skill levels and health are recorded in the TSV with source pages; supported entities now have real maximum HP.

An owner must have a live, admitted encounter. A familiar can assist that target or defend against its retaliation, follows it using the original collision route, and cannot steal another owner's encounter. Owner/NPC/familiar identity, world membership, channel, life, plane, leash, teleport and restrictions are rechecked after controller callbacks. A selected scroll is captured before callbacks and rechecked by exact object identity. Paid multi-hit commits invoke no further controller callbacks. Guild damage restrictions still apply. Familiar hits credit the owner for loot and the actual familiar attack style for the existing on-kill XP selection; they do not award augmented equipment XP or trigger player weapon poison/charge use.

Steel of Legends (12825) costs18 points and delivers four melee or ranged hits according to proximity, with a10-tick special cooldown. Iron Within (12828) costs18 and delivers three melee hits, with the familiar's8-tick cadence. Each consumes one exact selected scroll and its current-cache production XP. Ordinary steel range and iron magic attacks use separately verified authored animations. Unsupported offensive moves refuse without payment. No projectile, GFX or modified client packet was invented.

Validation:
- `top50-familiar-combat-acceptance.txt`: PASS2,474 checks,61 encrypted inputs,647 decoded frames,99 world ticks,19 animation masks. Real goblin/moss-giant encounters cover path following, retaliation, attack cadence, real kills and XP, ranged/magic attacks, both offensive specials, exact selected-stack use, cooldown boundaries/replay, foreign owner, wrong scroll, insufficient points, range, controller rejection and slot/teleport mutation.
- `top50-familiar-combat-junit.txt`: PASS51 focused familiar/combat/prayer/Summoning tests.
- `top50-familiar-lifecycle-regression.txt`: PASS391 actual-cache checks across all91 summons.
- `top50-familiar-summoning-regression.txt`: PASS7,579 checks,160 original ticks,1,273 decoded frames for the existing production/storage/utility systems.
- These are actual server transport/entity checks; a rendered client session was not tested.

Remaining scope: the other59 combat profiles, unverified offensive scrolls, steel titan's periodic magic attack, scroll storage/autofire and the complete Follower Details UI; familiar-targeted PvP and hostile-NPC retargeting onto familiars; passive boosts beyond existing bunyip/utility moves. Attack/special cooldowns are transient and reset when a familiar entity is removed; saved familiar identity, remaining life, storage and special points retain the existing save contract. No new familiar save schema was introduced.

Primary sources used:
- https://runescape.wiki/w/Summoning_familiars (current raw page: actual attack style follows owner's XP settings, XP on kill; current raw saved in research temp)
- https://runescape.wiki/w/Steel_titan and https://runescape.wiki/w/Steel_titan_scroll_(Steel_of_Legends)
- https://runescape.wiki/w/Iron_titan and https://runescape.wiki/w/Iron_titan_scroll_(Iron_Within)
- Each row's named Wiki familiar page, saved as raw text under temp/top50-item-state.
- https://github.com/pvme/hit-chance-calculator (independent published familiar accuracy formula corroboration).
