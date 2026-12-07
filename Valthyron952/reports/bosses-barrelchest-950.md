# Barrelchest final battle (950)

Native acceptance: **29 checks pass**, `combat-resume-barrel/Native950BarrelchestAcceptance.log`, after a successful 318-source Changed compile. Resumed checks now send actual dialogue option component 8 and prove Smith's book refusal and exact 230,000-coin delta (the fixture starts with 1,000 coins).

Current RS3 Wiki authority: [Barrelchest](https://runescape.wiki/w/Barrelchest?oldid=37142804), [The Great Brain Robbery](https://runescape.wiki/w/The_Great_Brain_Robbery?oldid=37180264), [Smith](https://runescape.wiki/w/Smith?oldid=37127391), [Brother Tranquillity](https://runescape.wiki/w/Brother_Tranquillity?oldid=37127412), [Barrelchest anchor](https://runescape.wiki/w/Barrelchest_anchor?oldid=37121300). Barrelchest revision rechecked with public Wiki API on 26 September 2026 and unchanged.

## Landed behavior

The real monastery door22119 (clicked form22114) gates 30 Construction,16 Crafting,50 Prayer and worn fishbowl helmet7534/diving apparatus7535. Implemented prerequisite quests are enforced. The door creates a solo local copy of the actual monastery, and Mi-Gor5613's Confront option summons current quest actor5666 with30,200LP. Anchor melee, out-of-reach earthquake, prayer drain/disruption and Defence drain run in the common native combat loop. Leaving destroys the interrupted battle; returning restores full health.

A real native lethal persists a one-time boss-scene victory and drops broken anchor10888. It does not invent Beasts kill count, quest completion, quest XP or a finished preceding questline. The door refuses replay. Actual Brother Tranquillity transport between Harmony Island and Mos Le'Harmless works. Conversation reclaims a lost broken anchor and refuses an already owned anchor in equipment, backpack or bank. Actual item-on-Smith opens a native repair choice, revalidates living NPC/proximity/timeout/victory, requires book o' piracy7144 unless Rocking Out is genuinely complete, and atomically exchanges broken10888 plus230,000 backpack coins for anchor10887.

## Explicit limits

This is the final boss scene; the preceding gas/surgery/bomb quest steps and full quest rewards remain outside this module. Unimplemented prerequisite quest modules cannot yet enforce their progress. Prayer drain1-65 per applied attack,20% disruption chance and1 Defence per damaging hit are disclosed approximations where current Wiki omits numerical amounts. Earthquake80LP follows current strategy prose; the infobox generic ranged maximum1323 is conflicting. Current BAS4206 uses stand31565/walk31566; legacy5894/5895 attack sequences were not transplanted onto the changed skeleton. Attack/block/death animations remain unbound pending authenticated modern action sequences. Repair currently spends backpack coins, not the coin pouch. The special diving-equipment death retention rule and Dominion replay are not claimed by this scene.

Tests use isolated in-memory worlds, encrypted native packets and temporary save stores. No real server, client, cache or player saves were changed.
