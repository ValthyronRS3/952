# Native skilling pets — 2026-09-19

Implemented acquisition, pending delivery and permanent Inspect ownership in Native950SkillingPets. This is the acquisition/unlock portion of roadmap #38; cosmetic followers and their collection interface are not yet implemented.

## Evidence and rates

- [Jagex Mod Timbo's development blog, archived](https://forums.rs/en/74,75,692,65973140.html): XP pets use base XP divided by the skill modifier, multiplied by virtual level, divided by 50 million. Modifiers: Construction 30, Cooking 25, Crafting 20, Dungeoneering 25, Farming 12, Fletching 20, Herblore 45, Invention 180, Runecrafting 28, Smithing 20. Dungeoneering first divides base floor XP by selected party difficulty. Time pets use action ticks times virtual level divided by 50 million. At 200 million XP the level bonus is 200 for XP pets and 50 for time pets.
- [Ramsay pet](https://runescape.wiki/w/Ramsay_pet): Inspect consumes the unlock item; reward placement tries backpack then bank, with a pending reward if both are full.
- [Dojo Mojo pet](https://runescape.wiki/w/Dojo_Mojo_pet): Anachronia gives a roll per completed section weighted at 100 ticks. Other courses require expected lap times, rather than idle-inflatable player elapsed time.
- [Skill Pets release](https://runescape.wiki/w/Update:Skill_Pets): ordinary training eligibility; other skills inside Dungeoneering do not roll pets.

Read-only paired-cache evidence is in top50-pet-cache-proof.txt. All 29 corrected PetData unlock IDs have the expected item name, non-stackable shape and Inspect option 1. There are 199 NPC name matches across ordinary/cosmetic variants; matching names alone do not identify a safe follower lifecycle, so no NPC is spawned from this evidence.

## Active action hooks

All ten published XP-formula skills have a native source: ordinary production recipes (Crafting, Fletching, Herblore, Smithing, Construction and Cooking), Cooking successful food preparation, Farming seed planting/check-health, Runecrafting altar completion, Invention disassembly/manufacturing/gizmo creation and solo dungeon floor completion.

All eight published time-formula skills have a native source: Mining strikes, Woodcutting attempts, Fishing attempts, Divination harvest/conversion, bonfire logs, ordinary pickpocket/stall actions, butterfly/impling net attempts and complete Anachronia sections. The authored action cadence supplies ticks. Anachronia can award while the final obstacle owns the movement lock; item delivery waits for unlocking.

Generic Skills.addXp does not roll pets. Quest rewards, lamps, boosts, duplicate rewards and donor perks cannot silently alter these rates. Only explicit dungeon completion can award Gordie. Other skill actions in native or legacy dungeon rooms cannot award ordinary pets.

Remaining sources: other Agility courses need verified expected-lap tick weights; specialised Hunter traps/falconry, specialised Thieving activities, ordinary line firelighting and further skill-specific award paths need their own eligibility/cadence audit. The ten combat pets and Archie have verified unlock identities but no acquisition rate inferred from legacy modifiers. The generic legacy donor/SQL implementation is not used.

## Transaction and persistence behavior

FeatureState tag 4 stores a bounded 31-byte versioned state for all 29 pets. Pending delivery and permanent unlocks share the same atomic character checkpoint as inventory/bank. Corrupt or unknown state is preserved and refuses mutation. A session without a bound durable save store cannot award or consume an unlock item.

Pending rewards survive full containers and relog. Ordinary receiveBankItem validates state, refuses metadata/overflow, and can refill a matching zero-amount placeholder in a full bank. Inspect uses the exact selected native inventory instance and honors controller refusal. Already-owned pets do not duplicate or award replacement XP. Destroying an uninspected delivered item allows it to be earned again. No player file, cache, socket listener or external SQL service is used by the acceptance tools.

## Validation

- Native950SkillingPetStateTest: **25 tests pass**. Published probability examples, 200m thresholds, party scaling, input rejection, generic XP exclusion, duplicate prevention, selected metadata/stale slot/controller guards, corrupt/capacity state, full containers/pending restore, bank overflow/placeholders and complete Anachronia section gating.
- Native950SkillingPetAcceptance: **50 checks pass**, with actual paired cache and encrypted Make-X/Inspect. A real sapphire recipe awards Gemi, Inspect consumes/unlocks, stale replay is rejected, full backpack banks Ramsay, full bank holds Flo pending, full NativeSaveStore encode/decode preserves all three states, and a production tick delivers a pending reward once.
- Native950SkillingPetProbe: **29 actual item identities**, **199 matching NPC rows**.
- Latest isolated output: top50-pet-junit.txt and top50-pet-acceptance.txt.
