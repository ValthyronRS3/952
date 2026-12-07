# Current RS3 Tutorial Island — lesson evidence

Fresh RS3 Wiki retrieval on 2026-09-30 used `tools/skills-authenticity/fetch-wiki.cjs`. Saved primary wikitext and revision metadata are in `protocol-analysis/skills-authenticity-validation-20260929/wiki/`.

## Sequence and current-versus-retained content

- [Tutorial Island](https://runescape.wiki/w/Tutorial_Island), revision 37130803, and [its transcript](https://runescape.wiki/w/Transcript:Tutorial_Island), revision 36711384, describe Reginald → Brynna (woodcutting, firemaking, net fishing, cooking) → Lev (water/flour/bread) → quest guide → Dezzick (two tin, two copper, two bronze bars, one bronze dagger) → Vannaka (equip dagger, giant rat) → finance/bank → Brother Brace/prayer → magic/Home Teleport. Iroh offers account-mode information; no obsolete shortbow/arrows or chicken spell exercise is needed for the modern lesson chain.
- The dated [17 November 2025 Lumbridge update](https://runescape.wiki/w/Update:Going_Home_to_Lumbridge_%26_Amascut_4k_Enrage_-_This_Week_In_RuneScape), revision 36930104, supersedes older Burthorpe departure text and the overview's obsolete experienced-player automatic skip sentence. It explicitly sends new players to Lumbridge and updates the Home Teleport lesson accordingly.
- Modern tutorial items and bank holdings are retained on departure; tutorial item variants become ordinary equivalents. The current guide explicitly caps Woodcutting, Firemaking, Fishing, Cooking, Mining and Smithing at level 3. Combat skills are not covered by that six-skill cap.
- The first shrimp burns. The activity list then permits catching another shrimp; Brynna's explanation is available dialogue, not an additional compulsory receipt gate.

## Actual paired-cache map and definitions

`interactive-map.tsv`, `cache-definitions.txt`, `recipe-probe.txt` and `tutorial-tracker-structs.json` preserve decoded evidence. Modern surface map regions are 59/66–60/67; the mine is 57/67, all plane 0. Authoritative tracker param1282 anchors:

| Actor | Native ID | Tile |
|---|---:|---|
| Reginald |25273|3798,4259|
| Brynna |25274|3807,4250|
| Master chef |25275|3779,4236|
| Quest guide |25276|3791,4275|
| Mining instructor |25277|3665,4311|
| Combat instructor |25278|3690,4316|
| Financial advisor |25279|3826,4273|
| Prayer instructor |25280|3827,4259|
| Magic instructor |25281|3845,4241|
| Fishing spot |25285|3808,4242|

Rat25282 has authored target3687,4325. Banker25284 has Bank option1; its chosen behind-counter tile3825,4277 is a placement inference. The current Wiki fishing-spot homonym describes the sunken Giant Oyster island and is not evidence for this pond.

Important actual objects: tutorial trees110926–110933 (stump+8), fire110942, sink110943 at3781,4238, range110944 at3779,4233, quest ladder110945 at3792,4271, furnace110954 at3662,4302, anvil113258 at3659,4304/4306 and3667,4304/4306, forge113259 at3661,4303. Tin113029 at3670,4307; copper113026 at3659,4310. Full gates/rotations/types are retained in the map TSV.

Tutorial logs42297 have Craft/Light; raw shrimp42298 and burnt shrimp42299 are distinct tutorial items. Chef ingredients are flour42300, empty pot42301, water bucket42302, empty bucket42303. Actual bread dough2307, bread2309 and cooked shrimp315 are ordinary products.

## Implemented lesson integration

`Native950TutorialIslandLessons` exposes narrow object/NPC/item/pair/use handlers and successful mining/production/smithing receipt hooks. Root's saved flow remains the stage authority. Sources and item instances are rechecked at delivery; source mutation, movement, cancellation, replaced actions/dialogues and controller rejection cannot issue a successful lesson receipt.

- Chopping, lighting, pond netting and the first-burn/retry cooking sequence use current tutorial assets and actual inventory transactions.
- Water/flour uses both exact selected slots and returns the correct empty containers.
- Ordinary native cooking315 and dough2307 catalogue rows require ordinary raw317/flour1933, not the tutorial variants. No proven alias was found. The transcript's direct one-item tutorial actions therefore remain direct; no incorrect red-material Make-X card is presented.
- Bread2309 has an exact dough2307 native catalogue row, so its actual interface1370 Make-X is used. Smelting and dagger work use the ordinary interface37 furnace/forge/anvil system, with post-commit tutorial receipts.
- Six-skill positive-XP cap is applied centrally at the native XP commit seam; it does not erase XP or reduce combat skills.
- Forty-eight exact definition/animation pins are in `tutorial-island-lessons-950.properties`, verified against the paired read-only cache. Native Newbie Melody is music89, audio archive33928; old RuneScape Classic/legacy-region music bindings are not substituted.

## Explicit limits

Published tutorial sources describe accelerated lessons but do not specify numerical accelerated Woodcutting/Fishing XP or exact action durations. Ordinary base XP, conservative four-tick gathering/cooking and two-tick mixing are implementation policies, not claimed exact retail timing. The retry currently guarantees cooked shrimp; retail can burn another retry. Numeric tutorial-specific sound IDs have not been independently established; no guessed sounds were added. Root owns final departure conversion, retained bank state, actor admission, character design, tracker, combat and remaining tutors.

Native acceptance is `Native950TutorialIslandLessonsAcceptance`: one starting fixture at Brynna, then encrypted real tutor dialogues, physical lesson outputs, genuine native Bread/Forge buttons and exact two-ore/two-bar/dagger chain. Its completed runtime result is recorded in the adjacent acceptance log; compilation alone is not a gameplay pass.

Validated actual result: PASS90 checks, 61 encrypted inputs, 1737 decoded frames; tools/tutorial-island/lessons-acceptance.log. The journey uses root's corrected actual-map ladder landing and reaches the combat instructor handoff with the physically smithed dagger. An extra five fixture ticks drain XP-level messages before closing its embedded channel.

Final lesson review: the ordinary current hatchet path uses item param8827 (bronze sequence12322), verified by the existing WoodcuttingAssets manifest. The old cosmetic Lumberjack overload was corrected before final release. Mining keeps current pickaxe animation; smelting uses32626 and smithing22143 with existing native gauges. Fire733, net621 and cooking897 are separately pinned. No tutorial-specific SFX calls were invented; sequence-embedded audio has not been independently audited. Expanded acceptance passes94 checks, adding real first-burn save/relogin and selected-flour replacement during delayed mixing.

Final corrected-source run: **PASS94**, 62 total encrypted inputs and 2392 decoded frames across the pre- and post-relogin fixtures. Log: tools/tutorial-island/lessons-final-acceptance.log. This run uses the final ordinary-hatchet animation and current actual flow; no stub or older-flow overlay. Source manifest: tools/tutorial-island/lessons-published-manifest.json.

Required departure lifecycle correction: current Wiki explicitly retains inventory/equipment/bank/metal bank while converting tutorial supplies to ordinary variants. Lessons.finish uses one mapped-value native container plan for42297..42303 ->1511/317/323/1933/1931/1929/1925, merges ordinary bank stacks, preserves unrelated identities/per-instance metadata and refuses integer overflow without partial changes. Equipment and ordinary metal-bank ores remain untouched. Root calls the boolean conversion immediately before committed Home Teleport arrival and marks DONE only after actual teleport. **Native950TutorialIslandDepartureAcceptance PASS35** covers all seven carried/banked mappings, bank merging, unchanged charges/UUID/equipment/metal bank, idempotence, actual save/relogin, overflow preservation and recovery message. Assets now55 exact pins (seven ordinary targets added). Log tools/tutorial-island/departure-acceptance.log.
