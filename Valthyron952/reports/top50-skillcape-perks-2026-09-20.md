# Native950 skillcape perks and customizer audit - 2026-09-20

The Cooking and Agility passive perks now cover all 16 verified cape variants and require the cape to be equipped in the cape slot. Hooding or using an inverted/master variant retains the perk. A cape in the backpack no longer prevents Agility failure. Two old lookalike IDs no longer receive mastery perks.

## Cache and mechanics

`Native950SkillcapePerks` owns eight Cooking and eight Agility definitions. The generator pins 19 raw cache files: 18 candidate item definitions and skill parameter277. Runtime verification checks each accepted item's exact name, cape slot, skill parameter, native earned-level requirements, Wear and Boost/Emote menu identities, and nonstackable/unnoted shape. IDs10648 and10658 lack the current mastery/skill/menu identity and are explicitly excluded.

- Cooking:9801,9802,31288,34284,34285,53788,53815,53844.
- Agility:9771,9772,31277,34264,34265,53777,53805,53834.

Only a single plain supported item in `Equipment.SLOT_CAPE` grants a perk. Earned XP is checked using the same raw requirements and per-skill curve as native equipment:99 for ordinary variants, virtual120 for master capes. Temporary boosts cannot substitute for mastery; temporary drains do not remove earned mastery. The legacy ItemDefinitions requirement getter reports99 for master capes, so it is deliberately not used. Backpack, wrong-slot, wrong-family, excluded lookalike, stacked item, charged metadata and insufficient earned-XP cases refuse.

The [RuneScape Wiki cape overview](https://runescape.wiki/w/Capes_of_Accomplishment) documents worn passive perks and master inheritance. The [inverted hooded Cooking cape](https://runescape.wiki/w/Inverted_hooded_Cooking_cape) retains the no-burn perk; the [inverted hooded Agility cape](https://runescape.wiki/w/Inverted_hooded_Agility_cape) retains obstacle failure protection, with separate timed-hazard exceptions. The [Cooking master cape](https://runescape.wiki/w/Cooking_master_cape) requires virtual120. This change affects existing cooking and random Agility-failure consumers; it does not add new timed-hazard obstacles.

## Verification

**PASS195 checks /85 encrypted inputs**, actual selected950 cache. `Native950SkillcapePerksAcceptance` uses the real ISAAC production fixture and encrypted Wear/Remove, item-on-object, Make-X and object-action paths. All16 variants are equipped through the native transaction. Every Cooking variant produces three successful cooked sharks through the live production action, then loses no-burn protection after Remove. Every Agility variant crosses the actual current Wilderness ropeswing64696 successfully while worn and fails with damage/no XP after removal under a deterministic failure roll. Output packets are decoded and framing validated by the fixture.

Two saved regressions fail on the original consumers before either shared hook was changed: hooded Cooking cape34284 loses no-burn after successful encrypted Wear; backpack Agility cape9771 incorrectly prevents the real ropeswing failure. The final helper and current consumer sources were compiled explicitly with JDK8 into `temp/top50-skillcape-perks`, real runtime dependencies, no implicit project sourcepath and no stubs. Shared build/deployment and signed-in rendering are not claimed by this isolated acceptance.

Evidence paths relative to the repository root:

- `logs/top50-skillcape-perks-cooking-before-2026-09-20.log`: original Cooking red.
- `logs/top50-skillcape-perks-agility-before-2026-09-20.log`: original Agility red.
- `logs/top50-skillcape-perks-after-2026-09-20.log`: final195/85 green.
- `logs/top50-skillcape-perks-cache-2026-09-20.log`: reproducible16 variants/2 exclusions/19 pins.
- `logs/top50-skillcape-perks-cache-probe-2026-09-20.log`: initial decoded identity/legacy-getter audit; native raw master requirements supersede that getter's99 result.
- `protocol-analysis/skillcape-perks-950-evidence.json`: accepted identities, earned requirements, excluded candidates, source URLs and raw hashes.
- `tools/generate_950_skillcape_perks.py`; runtime `Valthyron952/resources/native950/skillcape-perks-950.tsv` and `.properties`.

Shared integration is two consumer calls: `Native950CookingTable.cape` delegates to `Native950SkillcapePerks.cooking`, and `Native950AgilityCourses.fails` consults `Native950SkillcapePerks.agility`. Preflight calls `verifyCacheBindings()`.

## Customizer and remaining perk audit

The legacy `SkillCapeCustomizer` cannot be mounted unchanged. Current interface20 is still Colour Customiser, but its colour parts are160/184/208/232, Reset271, Done279 and Close309; the legacy source uses colour parts10/7/4/1, Reset103 and Done109/99. Interface1106 is the colour picker. The current onLoad/component evidence is saved in `logs/top50-skillcape-customizer-audit-2026-09-20.log`.

Native950Appearance currently writes zero item model/recolour customization blocks, and Native950Save has no cape colour/preset fields. Native colour editing therefore still needs verified current bindings, appearance payload support and persistence together. This batch does not claim a working native customizer.

Existing Invention charge-drain code already recognizes the worn cape skill parameter and applies its2% reduction. Divination explicitly leaves its cape/Ethereal Connection duration extension unmodeled. Active Boost, other skill perk families, cape purchasing, max/completionist/expert stored-perk inheritance and the Anachronia cape rack remain separate work. No new acquisition policy or stored-perk persistence was introduced.

## Shared deployment checkpoint

Deployed20September2026; full shared suite1,998tests,0failures/errors,2existing skips. Cache preflight and lobby build pass. Current jar SHA256:80AF46A4C663205DFC7178E37C8F88C899D3DF56E6D25D5C5514D765129285DF. This feature passed actual-cache shared acceptance under logs/top50-shops-life-shared-; final navigation-only rebuild leaves its feature class/resource bytes unchanged. Full release evidence and limitations: HANDOFF-TOP50-SHOPS-LIFE-2026-09-20.md.
