# World-object authenticity pass — 29 September 2026

The implementation uses the installed read-only OpenRS2 **#2721 / build 950.1** snapshot. It preserves the existing cache and its target manifest. The audit followed both the legacy `ObjectHandler` and the actual native entry point, `Native950Interactions`, so changes reach the current client.

## Implemented behavior

- **Examine works for ordinary world scenery.** Previously only quest/boss overrides answered native object Examine. Resolved, loaded-world objects now answer through the same controller gate, with quest then boss descriptions taking priority. A catalogue supplies **34 ID- and hash-verified RS3 Wiki descriptions**, including spinning-wheel variants, looms, bank booths, anvils and decorative scenery. Other objects receive a simple cache-name description; that fallback is not claimed as retail examine text. Transform children use the ID already validated by the native map resolver. Examine preserves active walking, skilling, dialogue and bank/trade UI. The shared `ObjectHandler` also uses the catalogue for native players.
- **Water-source Fill and item use support six container families / 16 incomplete item variants:** vials, buckets, jugs, bowls, watering cans and waterskins at **23 existing pinned water-source identities**. Filling consumes the correct empty/partial vessel, produces the full vessel, awards no experience and checks reach/source lifetime throughout the batch. Existing quest bowl handling retains priority.
- **19 pinned ordinary bank-chest definitions** can open banking through their real Use slot, including slot 1. Collect and last-preset services retain their existing behavior. Unlock-specific, event and treasure chests are not admitted by this addition.
- **44 verified anvil, forge and furnace definitions** now honor Deposit-all and Withdraw-all. The existing metal-bank transactions handle notes, ore-box contents, capacity, inventory conservation and PIN protection.
- **Eternal magic tree Identify** reports its existing shared felling timer without harvesting or restarting that timer. Mining dispatch now checks the selected Mine/Prospect label instead of assuming a slot number.
- **Navigation corrections:** left-click Climb choices use the same verified destinations as explicit up/down options; the Armadyl chasm return uses the walkable bank; all four Mining Guild entrance ladders allow visible Mining boosts while the God Wars Ranged requirement remains unboostable.

## Evidence and detailed reports

- [Navigation changes, Wiki sources and 327-row map audit](worldobjects-navigation-2026-09-29.md)
- [Skill-object changes, Wiki sources and cache census](worldobjects-skilling-2026-09-29.md)
- [Water and bank-chest changes, sources and tests](worldobjects-utilities-2026-09-29.md)
- Examine catalogue: `Valthyron952/resources/native950/object-examines-2721.tsv`; each row includes its exact RS3 Wiki URL. Definition hashes are in the adjacent `.properties` file. The reproducible read-only generator is `tools/worldobjects/ObjectExaminePins.java`; cache evidence is `temp/worldobjects/examine-cache-2721.log`.

The examine catalogue draws short descriptions from [Spinning wheel](https://runescape.wiki/w/Spinning_wheel), [Loom](https://runescape.wiki/w/Loom), [Bank booth](https://runescape.wiki/w/Bank_booth), and the specific anvil/scenery pages linked in its rows. Variant-specific text is bound by ID rather than assigned to every similarly named object.

## Validation

The complete combined validation is run with:

```powershell
.\tools\worldobjects\Test-WorldObjects.ps1
```

This builds with the project's existing Java 8 wrapper, runs focused object/mining/woodcutting/smithing/bank/router/herblore regressions, packages the engine JAR and runs six isolated current-cache acceptances. It neither starts the server nor writes account saves. Use `-SkipBuild` to rerun the acceptances against an already built engine. Logs are written under `protocol-analysis/worldobjects-validation-2026-09-29`.

The final combined run passed **236 focused regression tests with zero failures, errors or skips**, followed by all six current-cache acceptance programs: object examines, water filling, bank chests, skill objects, navigation choices and object destinations. The full cache preflight also passed. Coverage includes 327 navigation rows with no missing placements or blocked approaches/landings, 104 encrypted-click passages, 465 skill-object assertions, all 16 water conversions and all 19 admitted bank-chest identities.

The build produced `Valthyron952/build/libs/valthyron-952-1.0-UNTRACKED.jar`. The new classes and pinned resources were verified inside the package; its SHA-256 is `cc195feafb4ab7f39050bf546ef927f488f65c4383d3015b105a82bd9d3291a7`. See [build log](worldobjects-validation-2026-09-29/build.log), [cache preflight](worldobjects-validation-2026-09-29/cache-preflight.log) and [package metadata](worldobjects-validation-2026-09-29/package.json). The same directory contains the six acceptance logs.

## Live playtest checklist

1. Examine ordinary scenery while walking, chopping, talking or viewing a bank. Check that the description appears without cancelling the current activity. Spinning wheels have verified location-specific text.
2. At an admitted sink/fountain/well, carry mixed empty/partial vessels. Use Fill and item-on-source; try Make-all, a full inventory and walking away mid-batch. No XP should be awarded.
3. Use an ordinary bank chest (for example Neitiznot or Gamers' Grotto); check Bank, Collect and last-preset independently, including a locked PIN.
4. At the Burthorpe anvils around 2886,3505, deposit mixed ordinary/noted ore plus a loaded ore box. Withdraw-all returns notes and obeys the existing PIN. Unrelated inventory items remain.
5. Identify an eternal magic tree near 2323,3589 before and during its felling timer. Only Chop down should start gathering.
6. Climb both directions on Lumbridge Castle's middle stairs from alternate sides. Test the Mining Guild at base Mining 59 with a visible boost to 60. Cross the Armadyl chasm with base Ranged 70, then return after lowering the level.

## Scope and remaining limits

This is a tested improvement pass, not a claim that every object or quest in the game now matches retail. Unmapped passages and special-content ownership remain explicit. No speculative new-cache tree IDs or inferred teleports were enabled. Eternal-tree Identify uses chat and the existing timer implementation; its retail popup and the remaining timer mechanics are documented in the skill report. Real-client rendering and animation still need the live checks above.

The runtime server has not been deployed or restarted. The packaged engine is available in `Valthyron952/build/libs`; normal project deployment is still required to use it in a live session.
