# Item Drops, Chat & Social, and inventory consumers — 29 September 2026

## Scope and result

Audited the actual DB31 settings rows in cache OpenRS2 2721 / client 950.1, their CS2 getters, the current Wiki, and the gameplay consumers. Implemented the missing consumers listed below. This report distinguishes saved/native control behavior from client rendering; no live client rendering or deployment was performed.

The common settings router, catalog, versioned feature tag 240, native value publication, numeric prompts, and palette handling belong to the coordinating agent. This pass supplies `Native950DropSocialSettings`, the gameplay consumers, the beam-off button, and behavioral acceptance. Backups are in `backups/settings-drops-social-20260929`.

## Category audit

| Native category | Cache evidence | Result |
|---|---|---|
| Loot System | DB row1317, category44; structs41545/44944/41546/41548..41559; monetary enum374 | Multiple/single-item and radius preferences now change actual loot-window admission. Area disabled limits the list to the clicked tile. `Loot custom` filters rows instead of taking every item. Changing the radius/admission controls closes an already-open window. Disabled multiple-item looting prevents editing its dependent controls. |
| Loot Beams | DB row1318, category45; threshold41696; 15 cosmetic choices; button41697 | Threshold and style selection domains proved. Cosmetic ownership is checked independently. Turn Off atomically clears all 15 selections and preserves unlock ownership. Actual beam rendering remains unverified, as explained below. Golden Touch reads the same persisted GP threshold, including the default10,000. |
| Clue Scrolls | DB row1319, category46; receive41756..41760, beam41761..41765 | Inverted receive preferences suppress newly rolled sealed clues of the selected tier in ordinary NPC drops, native random clues, and boss reward allocation. Existing scrolls and opened clue items are unaffected. Beam preferences are published by the shared router; visual effect unverified. |
| Item Stack Information | DB row4355, category62;4947/627/45336 | Native preferences identified and shared catalog bindings supplied. No new server-generated stack-value popup was fabricated. Current ground-pile projection alone does not prove that the client renders the complete retail popup. |
| Chat Customisation | DB row1313, category37 | Getters and palette/index semantics verified and sent to the shared owner. Existing chat delivery remains unchanged. Native display preferences and palette callbacks are handled by the shared settings implementation. |
| Accept Aid | DB row1315, category41;41706..41712; enum14570 | Recipient-owned Everybody / Friends and Clan / Nobody permissions now govern implemented tele-other, group teleports, Lunar effects including Group Vengeance, and clan invitations. A sender adding the recipient as a friend does not grant permission. Existing single Accept Aid state remains the fallback until a category is explicitly edited. Other missing assist systems are listed below. |
| RuneMetrics Event Log | DB row1316, category42;41523..41541 | This category configures the website event log, not local XP/drop/kill counters. CS2590 reads a bit from varp1274. There is no corresponding website backend in this server; local RuneMetrics collection was not disabled or repurposed to simulate one. |
| Friends | DB row1515, category43;4290 | Friend Trail control identified. No server friend-location tracing service exists to attach a fabricated gameplay effect. Existing friends/ignore/presence/private-chat functionality passes its regression suite. |

The raw extraction, including headings and duplicate controls, is `tools/settings-pass/drops-social-structs.json`: 20 Chat,9 Aid,24 Event Log,2 Friends,18 Loot System,26 Loot Beam,11 Clue and3 Stack rows. These counts are inventory evidence, not claims that every row is an implemented gameplay system.

## Additional inventory and warning consumers

The Interfaces agent delegated the gameplay side of these native controls to this pass.

| Controls | Implemented behavior |
|---|---|
|41748|The current filled native urn immediately uses its existing teleport transaction, including XP/enhancer processing. Invention accumulators auto-study on completion through their existing study transaction. Disabled leaves the completed item intact.|
|41560..41568 and39206|Empty cooking byproducts, eating bowls/pie dishes, final-dose vials, potion-mixing/decanting vials, Farming plant pots/buckets and crafting sand buckets are discarded at the existing authoritative inventory exchange. Remaining food portions, potion doses and primary outputs remain intact. Beer glass and vial choices are independent.|
|41570|If the character has a locked active PIN, dropping a stack whose guide value exceeds500,000 opens the existing native PIN entry before any item mutation. After entering the session PIN, retrying the original action uses all existing drop/controller/identity checks.|
|41749/41750|Coin-shop purchases above the buy threshold and sales above the sell threshold open native Yes/No. Confirming revalidates the exact quote, channel/context, location, merchant, stock, inventory references/quantities and money pouch, then reruns the original transaction. Cancel, an expired response, or changed inventory commits nothing. No alternate item or currency ledger was introduced.|

Defaults preserve existing native multiple-item/7-tile looting. Buy/sell warnings default to100,000/30,000. Empty-container and automatic-urn choices remain off unless selected. The common bootstrap publishes the chosen native defaults.

## Native value evidence and corrections

* Boolean values are native raw values before struct param7524 inversion. Receive-clue/beam controls use inverted semantics.
* Monetary loot preference41549 stores the index into enum374: GP values0,1000,5000,10000,25000,50000,75000,100000.
* Beam threshold41696 is varbit21238, not a boolean: raw definition `01000fad02001300` means domain0, varp4013, bits0..19. It stores GP directly. The verified authored range is1,000..1,000,000.
* CS2407 reads beam selection; CS2408 reads cosmetic ownership. These are distinct bitfields. Default is always owned. For example Christmas selected38957 / owned26407. Full mappings are in the saved disassemblies and shared catalog pins.
* UI365:19 dynamic row15378 is the Turn Off button. The helper calls the shared `setAll` implementation: all controls validate, one preference block is committed, then values publish. A malformed saved block leaves every selection unchanged.
* Numeric fields use static365:29,365:35,365:41 for buy/sell/beam respectively. Interfaces agent confirmed their native amount-prompt transport; the shared router owns it.
* Colour callback365:0 carries the palette child index. It must store the **index**, not the displayed RGB value. CS18948 calls10403 to read the selection,10402 to choose the palette, then looks up RGB. Public-chat varbit30165 spans only5bits. CS3082's normalized008f is a local component colour setter, not a packet emitter. The shared owner corrected the palette/index handling after independent review.

Relevant current CS2 disassemblies are `tools/settings-pass/social-cs2407.txt`, `social-cs2408.txt`, `social-cs2524.txt`, `social-cs2590.txt`, `social-cs2790.txt`, `social-cs2831.txt`, `social-cs3069.txt`, `social-cs3082.txt`, `social-cs10402.txt`, `social-cs10403.txt`, and `social-cs18948.txt`. They use the current950 opcode remapping, not the older947 decoder assumptions.

## Tests

Java8 narrow compilation passed. Runtime tests use Java25, current read-only cache, project resources first, then isolated classes and the coordinated runtime classpath. Logs are copied to `protocol-analysis/settings-pass-validation-2026-09-29`.

| Probe | Result |
|---|---|
|Native950DropSocialSettingsAcceptance|PASS96 checks,17 encrypted settings/dialogue inputs. Covers parent gates, single/radius/custom loot, clue inversion, independent aid categories, recipient friendship, saved block restoration, locked cosmetics, atomic all-style off and corrupt-state preservation, actual eating/drinking/decant transactions, automatic urn, real PIN UI gating, shop No/Yes and stale quotes.|
|Native950AreaLootAcceptance|PASS, exit0; existing inventory773/window1622/1477:9 behavior, ordering, radius, slot take, Loot All and full-backpack refusal.|
|Native950PotionsAcceptance|PASS78 checks,16 encrypted inputs,17,312 decoded frames; dose chains, effects, timers and save behavior unchanged.|
|Native950SocialAcceptance|PASS20,951 checks,35 encrypted inputs,6,950 decoded frames; real sessions, three players and disposable profiles.|

The new acceptance initially exposed only fixture mistakes: its original production fixture bypassed Session-level component-value dispatch, a noted potion ID was used, extra general-store stock was subject to existing account trading restrictions, and sale proceeds correctly entered the money pouch. Fixtures were corrected without weakening the corresponding production checks. The final beam-off run includes the latest shared palette and native varp publication changes. A final coordinated build and fresh-classpath rerun are owned by the root agent.

## Explicit remaining limits

* **Loot-beam and stack-popup visuals are not certified.** `Native950GroundItemsView` currently emits verified OBJ_ADD/DEL/COUNT and does not use `FloorItem.lootbeam`. Verified OBJ_ADD51/6 contains only itemLE24, quantity16 and tile offset. A current CS2 scan found threshold/selection reads in the settings UI, not a proved rendering consumer (`beam-script-references.json`). The native C++ renderer could derive a beam through another path; this pass did not establish that path, so no guessed GFX/audio IDs or invented packet flags were added.
* Custom skilling filters use current item metadata plus the consumed materials of implemented production/crafting recipes. The exact retail master classification table is not available in these server sources. Materials belonging only to unimplemented recipes may therefore remain outside a selected custom category. This is a bounded functional filter, not a claim of exhaustive retail item classification.
* Assistance requests, nonimplemented Seren group/prism spells, social Slayer boosts, several miscellaneous item assists and friend-location trails have no native gameplay systems here. Their preferences cannot establish those missing features by themselves.
* Website RuneMetrics event publication remains unavailable. Local RuneMetrics statistics are intentionally unaffected.
* This pass's PIN consumer protects ordinary dropping. The historical high-value alchemy PIN extension and other Warning Screens/Doomsayer controls are outside this implemented consumer and must not be described as covered by it.
* Shop confirmations here cover the existing coin-shop transaction path. Non-coin retail warning semantics were not inferred.
* This is cache/protocol/behavioral validation, not a screenshot/audio or live-client rendering claim.

## Sources

Public Wiki revisions were fetched read-only on29September2026; exact JSON and wikitext are in `tools/settings-pass/wiki-*.json` and `.txt`.

* [Loot System](https://runescape.wiki/w/Settings/Item_Drops/Loot_System), revision36998235,4April2026.
* [Loot Beams](https://runescape.wiki/w/Settings/Item_Drops/Loot_Beams), revision37041856,13May2026; [Drops](https://runescape.wiki/w/Drops), revision37036165,8May2026.
* [Inventory](https://runescape.wiki/w/Settings/Interfaces/Inventory), revision36998204,4April2026.
* [Warning Screens](https://runescape.wiki/w/Settings/Interfaces/Warning_Screens), revision37187246,25September2026.
* [Accept Aid](https://runescape.wiki/w/Settings/Chat_%26_Social/Accept_Aid), revision36998242,4April2026.
* [Drop](https://runescape.wiki/w/Drop), revision37184072,22September2026; [Bank PIN](https://runescape.wiki/w/Bank_PIN), revision37187251,25September2026.
