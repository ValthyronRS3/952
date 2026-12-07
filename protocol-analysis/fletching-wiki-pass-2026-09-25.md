# Fletching - RS3 wiki authenticity pass (25 Sep 2026)

Method: every admitted native Fletching recipe (cache production records, category 19) was matched against the wiki's
structured recipe data (Bucket `recipe`, 705 rows with `uses_skill = Fletching`, fetched 25 Sep 2026 into
`temp/fletching/wiki/wiki-recipes.json`) on output name and materials, comparing level, XP, batch size, material
amounts and ticks. The whole 950 item index was also scanned for Fletching records the table did not admit. Backup of
every pre-existing file changed: `backups/fletching-20260925/`.

## Findings

- **242 of 242 admitted recipes matched a wiki recipe**; levels, batch sizes and ticks agreed everywhere the wiki
  publishes them. The cache already includes the 20 July 2026 Mid-Game Rebalance (e.g. yew bows at 70).
- **XP differences (wiki applied via the table's new optional XP column):** ogre arrow shaft 1.6 -> 6.4 per action (the
  record stores the per-shaft value); mithril brutal 45 -> 45.6; elder shaft 22.5 -> 20; orikalkum crossbow, 2h and
  off-hand 43.5 -> 43. Black brutal's wiki 6.4 is per arrow (6.4 x 6 = 38.4, our value) and was not changed. The wiki's
  1:1 feathers for flighted ogre arrows comes from a generic template; the record's 4 per arrow was kept.
- **Missing ungated records added (6):** enhanced grappling hook, Sana's fyrtorch, Pernix's quiver, fungal bowstring,
  Bow of the Last Guardian, Enchantment of dispelling (ticks from the wiki; the last two are unpublished and set to 2).
- **Quest gate now enforced:** param 2641 = 61 means "quest completed"; 61/8 is The Knight's Sword, which the wiki
  requires for blurite crossbows and bolts and which is now implemented natively. Gates for unimplemented quests
  (Big Chompy Bird Hunting, Zogre Flesh Eaters) stay open and listed, as before.
- **Crystal knife (new):** counts as a knife (backpack); 5% double shafts from logs; 5% strung bow instead of unstrung,
  with stringing XP; 56 charges, 2 per activation, then it reverts to a crystal tool seed. Charges used are stored in
  spare bits of the existing saved Fletching byte (no save-format change). Not modelled: 1 charge in Prifddinas,
  tool-belt crystal knife, per-knife charge counters.
- **Fletching cape perk (new):** 0.75% chance of an extra bundle of bolts, arrows or darts with XP and the wiki message;
  the 8 Fletching cape variants were added to the skillcape catalogue (cache-pinned).

## Verification

- `Native950FletchingFourthPassAcceptance`: PASS - 248 rows; all 242 ungated rows complete a real batch; 6 blurite
  rows refuse without The Knight's Sword; new `wikiPass` stage (new records, XP corrections, gate, crystal knife double
  shafts / strung bow / charge expiry, cape extra bundle) through real production actions.
- JUnit: full suite green (FletchingTest updated: 248 rows, 61/8 enforced, 3 unenforced gates).
- Full acceptance batch: see the HANDOFF-950.md entry.

## Not done (with reason)

- Daemonheim Fletching (gate 62/5, >100 records) belongs to Dungeoneering; player-owned-port scrimshaws; Blisterwood
  items (Darkmeyer quests); Death Lotus darts, Black stone arrows, Havensilver bolts, Draconic shards, masterwork bow
  (unlock gates); eternal magic shortbow / primal crossbow Mk. 1-5 upgrades (need the unfinished-item progress system
  and fletching workbench); protean logs; Stealing Creation clay items.
- Birdhouses and the upgraded bone blowpipe are Crafting records that require a Fletching level: Crafting pass.
- Wergali incense (incense system absent).
