package com.rs.game.player.client;

import com.rs.cache.loaders.ItemDefinitions;
import com.rs.cache.loaders.NPCDefinitions;
import com.rs.cache.loaders.ObjectDefinitions;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import static com.rs.game.player.client.Native950QuestScript.*;

/**
 * SKILLS15 fishing: the Deep Sea Fishing hub's people, objects and items (the spots are {@link Native950FishingDeepSea}).
 * Conversations follow the wiki transcripts (Transcript:Goomah, Transcript:Misty, Transcript:Jellyfish Mender Judd,
 * Transcript:Gregg 'Groggy' Herring); objects are the mapped cache locs (DsfMapProbe); items carry their cache options.
 */
public final class Native950FishingDeepSeaPeople {
    private Native950FishingDeepSeaPeople() { }

    static final int ROWBOAT = 110591, BANK_BOAT = 110860, MAGICAL_NET = 110857, LADDER = 110808;
    /** Goomah's NPC map pin (2593,3410, mapID 28 = the main map) "south of the Fishing Guild bank". */
    static final WorldTile GOOMAH_TILE = new WorldTile(2593, 3410, 0);
    /** APPROX (wiki: "Scene fades to black, and the player is transported to the Deep Sea Fishing Hub"; no tile): beside the rowboat, the skill portal's arrival tile. */
    static final WorldTile HUB_ARRIVAL = new WorldTile(2135, 7106, 0);
    /** APPROX (wiki: the rowboat's Leave goes "back to Fishing Guild"; no tile): beside Goomah. */
    static final WorldTile GUILD_RETURN = new WorldTile(2594, 3410, 0);
    static final int HUB_LEVEL = 68;
    /** Feature tag 331 (reserved 330-334): bit 0 = Gregg's ring returned. */
    static final int TAG = 331;

    // ------------------------------------------------------------------ population (non-spot NPCs)

    static final int[][] PEOPLE = { // npc, x, y, plane (wiki NPC map pins; the hub's are mapID 704 + (1984, 6976))
            {Native950FishingDeepSea.GOOMAH, 2593, 3410, 0},
            {Native950FishingDeepSea.MISTY, 1984 + 125, 6976 + 119, 0},
            {Native950FishingDeepSea.JUDD, 1984 + 98, 6976 + 148, 0},
            {Native950FishingDeepSea.GREGG, 1984 + 138, 6976 + 130, 0}};
    private static final List<NPC> PLACED = new ArrayList<>();

    static synchronized int populateRegion(int region) {
        int placed = 0;
        for (int[] row : PEOPLE) {
            if ((((row[1] >> 6) << 8) | (row[2] >> 6)) != region || find(row[0]) != null) continue;
            try {
                NPC npc = NPC.createNative950Diagnostic(row[0], new WorldTile(row[1], row[2], row[3]));
                Native950World.getInstance().addAuthoredNpc(npc, null, 0);
                PLACED.add(npc); placed++;
            } catch (RuntimeException refused) {
                System.out.println("[Valthyron952] Deep Sea Fishing NPC " + row[0] + " refused: " + refused.getMessage());
            }
        }
        return placed;
    }

    static synchronized NPC find(int id) { for (NPC n : PLACED) if (n.getId() == id && !n.hasFinished()) return n; return null; }
    static synchronized void worldCleared() { PLACED.clear(); }
    static boolean isAuthoredRow(int npcId, int x, int y, int plane) {
        for (int[] row : PEOPLE) if (row[0] == npcId && row[1] == x && row[2] == y && row[3] == plane) return true;
        return false;
    }

    // ------------------------------------------------------------------ NPC options

    static boolean handlesNpc(Player p, NPC n, int option) {
        if (n == null || !n.isNative950() || n.hasFinished()) return false;
        String label = n.getNative950MenuOption(option);
        if (label == null) return false;
        switch (n.getId()) {
            case Native950FishingDeepSea.GOOMAH: return "Talk to".equalsIgnoreCase(label) || "Travel".equalsIgnoreCase(label);
            case Native950FishingDeepSea.MISTY: return "Talk to".equalsIgnoreCase(label) || "Encounter Info".equalsIgnoreCase(label);
            case Native950FishingDeepSea.JUDD: return "Talk to".equalsIgnoreCase(label) || "Combine Jellyfish".equalsIgnoreCase(label);
            case Native950FishingDeepSea.GREGG: return "Shout-to".equalsIgnoreCase(label);
            default: return false;
        }
    }

    static void interactNpc(Player p, NPC n, int option) {
        if (!handlesNpc(p, n, option)) return;
        String label = n.getNative950MenuOption(option);
        switch (n.getId()) {
            case Native950FishingDeepSea.GOOMAH:
                if ("Travel".equalsIgnoreCase(label)) travel(p); else goomah(p, n);
                return;
            case Native950FishingDeepSea.MISTY:
                if ("Encounter Info".equalsIgnoreCase(label)) talk(p, n, steps(me("Has anything interesting happened here recently?"), say(n.getId(), Native950FishingDeepSeaEvents.mistyLine())));
                else misty(p, n);
                return;
            case Native950FishingDeepSea.JUDD:
                if ("Combine Jellyfish".equalsIgnoreCase(label)) talk(p, n, steps(say(n.getId(), combineJellyfish(p))));
                else judd(p, n);
                return;
            case Native950FishingDeepSea.GREGG:
                gregg(p, n);
                return;
            default:
        }
    }

    static void talk(Player p, NPC n, List<Step> steps) {
        p.getDialogueManager().startDialogue(new Native950QuestScript(() -> steps, () -> !p.hasFinished() && (n == null || p.withinDistance(n, 12))));
    }

    /** Transcript:Goomah. */
    static void goomah(Player p, NPC n) {
        int id = n.getId();
        talk(p, n, steps(say(id, "Hey there, fancy taking a trip out to the deep sea fishing hub?"), goomahMenu(p, id)));
    }
    static Step goomahMenu(Player p, int id) {
        return menu("Select an option", labels("What's there to do at the fishing hub?", "What are you doing here?", "Sure, let's go!"),
                steps(say(id, "Lots of fishing of course! Captain Groggy found such a great location in the deep sea, that he setup shop there. Lots of interesting sea creatures turn up now and then. The hub is also full of fish I've never seen before. You can check out the board here to see a brief list of what's available."),
                        act(() -> steps(goomahMenu(p, id)))),
                steps(say(id, "I used to live in Catherby but I have since moved my life here to encourage aspiring fisherman to visit the deep sea."),
                        act(() -> steps(goomahMenu(p, id)))),
                steps(perform(() -> travel(p)), END));
    }

    /** Deep Sea Fishing: "available to players from level 68 Fishing (the same requirement to enter the Fishing Guild)"; boostable. */
    static boolean travel(Player p) {
        if (p.getSkills().getLevel(Skills.FISHING) < HUB_LEVEL) {
            p.sendMessage("You need a Fishing level of " + HUB_LEVEL + " to visit the Deep Sea Fishing hub."); // APPROX line
            return false;
        }
        p.resetWalkSteps(); p.setRouteEvent(null);
        p.setNextWorldTile(new WorldTile(HUB_ARRIVAL));
        return true;
    }

    /** Transcript:Misty (Talk-to). The travelling merchant topic is gone with the merchant (Patch Notes: Dailyscape Overhaul). */
    static void misty(Player p, NPC n) {
        int id = n.getId();
        talk(p, n, steps(me("Hey there!"), say(id, "Hey there traveller."),
                menu("SELECT AN OPTION", labels("What are you doing?", "Has anything interesting happened here recently?"),
                        steps(me("What are you doing?"), say(id, "What does it look like I'm doing? I love sitting here waiting for some of the greatest fish throughout the sea to come and visit us.")),
                        steps(me("Has anything interesting happened here recently?"), act(() -> steps(say(id, Native950FishingDeepSeaEvents.mistyLine())))))));
    }

    /** Transcript:Jellyfish Mender Judd. */
    static void judd(Player p, NPC n) {
        int id = n.getId();
        talk(p, n, steps(say(id, "Hey there!"), juddMenu(p, id)));
    }
    static Step juddMenu(Player p, int id) {
        return menu("Select an Option", labels("What's your story?", "Can you combine some jellyfish for me?"),
                steps(me("So, what's your story? What do you do here?"),
                        say(id, "I love it out here! I came here to make money and catch big fish, but I stayed for the peace and the calm the ocean brings to my mind and the camaraderie amongst the people here."),
                        say(id, "This collaborative spirit inspired me to start combining parts of jellyfish for the other fisherfolk. I want to do my part to turn this place into a fishing utopia!"),
                        me("Don't you ever get seasick on these platforms?"),
                        say(id, "Never! To me, it feels as if I'm cradled soothingly by the ocean, night and day."),
                        me("Not sure my stomach agrees..."), act(() -> steps(juddMenu(p, id)))),
                steps(act(() -> steps(say(id, combineJellyfish(p))))));
    }

    /** Thirds per colour: [full, 2/3, 1/3]. */
    static final int[][] JELLIES = {{42258, 42260, 42262}, {42267, 42269, 42271}};

    /**
     * "Partially eaten Jellyfish can now be combined together ... with the help of a friendly fisherman near the jellyfish
     * spots" (Deep Sea Fishing update history): each colour's partial thirds become whole jellyfish plus at most one part.
     */
    static String combineJellyfish(Player p) {
        boolean anyJelly = false, combined = false;
        for (int[] colour : JELLIES) {
            int twos = p.getInventory().getAmountOf(colour[1]), ones = p.getInventory().getAmountOf(colour[2]);
            anyJelly |= twos + ones + p.getInventory().getAmountOf(colour[0]) > 0;
            int thirds = twos * 2 + ones, full = thirds / 3, rest = thirds % 3;
            if (twos + ones < 2 || full == 0 && 1 >= twos + ones) continue; // a whole one, or fewer parts, or nothing changes
            List<Item> out = new ArrayList<>();
            if (full > 0) out.add(new Item(colour[0], full));
            if (rest == 2) out.add(new Item(colour[1], 1)); else if (rest == 1) out.add(new Item(colour[2], 1));
            List<Item> in = new ArrayList<>();
            if (twos > 0) in.add(new Item(colour[1], twos));
            if (ones > 0) in.add(new Item(colour[2], ones));
            combined |= Native950Skilling.exchange(p, in.toArray(new Item[0]), out.toArray(new Item[0]));
        }
        if (combined) return "There you go.";
        return anyJelly ? "Sorry, I don't know how to combine anything that you're carrying." : "You don't have any jellyfish to combine!";
    }

    // ------------------------------------------------------------------ Gregg 'Groggy' Herring

    static boolean ringReturned(Player p) {
        byte[] b = p == null ? null : Native950FeatureState.stored(p).get(TAG);
        return b != null && b.length == 1 && (b[0] & 1) != 0;
    }

    /** Transcript:Gregg 'Groggy' Herring ("Shouting up to him, or banging on the ladder next to him"). */
    static void gregg(Player p, NPC n) {
        int id = Native950FishingDeepSea.GREGG;
        talk(p, n, steps(me("Hello up there!"), say(id, "YE GOTTA SH...SHHH..SPEAK UP! IT'SHH HARD TO *hic* HEAR UP 'ERE!"), me("HELLO UP THERE!"),
                say(id, "Shhh... Not shoo LOUD.. My poor *hic* head!"), greggMenu(p, id)));
    }
    static Step greggMenu(Player p, int id) {
        boolean ring = p.getInventory().containsItem(Native950FishingDeepSea.RING, 1) && !ringReturned(p);
        List<Step> who = steps(me("Ahoy there, sailor. What's your name?"),
                say(id, "Aahh, onshh upon a time they called me maaany namesshh... Tamer o' shoooores...  Gregg the Bold... Portshh-maaah-stah... Herring the Herrroic... Oh Captain! My *hic* Captain! Now they call me other thingssh. Moshht of 'em are not shooo *burp* sho nice..."),
                me("Such as tamer of the snores, Gregg the Bald, 'Port'-master and Herring the Hungover?"),
                say(id, "How didshh *hic* didsshh ye know?"), me("Just a hunch."),
                say(id, "Aaanywaysh... Sheesh daysh *hic* they moshtly jussh call me Ol' Groggy Gregg."));
        List<Step> doing = steps(me("What are you doing up there?"), say(id, "I obshe..opshheer..I watssh whatssh going on!"), me("And what do you observe?"),
                say(id, "Nothing mushh... Everyone'sh jusht busy catshing the fishies. And I'm just busy emptying these bottles, shomeone hash to!"));
        List<Step> drunk = ringReturned(p)
                ? steps(me("Hey, Groggy Gregg, why are you still on the drink, now that you have your ring back?"),
                        say(id, "Becaush it's shushh a beautiful day on the sea and someone needsh to shelebraate! Sheers, me hearties! *burp*"))
                : steps(me("So why are you always so drunk?"),
                        say(id, "Long sthory short: I fell in love with a seasinger, *hic* she jush wan'ed to be friendsh. I threw her ring of friendsship away and now I'm upshet at myshelf for it... It meant a lot to me in petrosrec...retroshpe...looking back."),
                        me("I'll keep an eye out, maybe I'll find your ring."));
        if (!ring) return menu("Choose an option", labels("Who are you?", "What are you doing up there?", "Why are you always so drunk?"), who, doing, drunk);
        List<Step> give = steps(me("So, I heard you threw a ring in the ocean and regretted it.  Is it this one, perchance?"),
                act(() -> returnRing(p) ? steps(say(id, "Tiver me shimbersh! 'Ye found it, 'ye wily sea dog! I cannot thank you enough!"),
                        me("That's alright, I just hope you can sober up now and have a good life!"),
                        say(id, "Shhober up?! Ha ha ha. No my friend, I'm already in too deep, but at least I'll drink to happy timesh now, not the sad onesh. *burp* And I feel like my hangoversh will feel way lesh painful now!"),
                        me("I'm not sure what I expected but this feels a bit sad.")) : steps(END)));
        return menu("Choose an option", labels("Who are you?", "What are you doing up there?", "Why are you always so drunk?", "Interested in this ring?"), who, doing, drunk, give);
    }

    static boolean returnRing(Player p) {
        if (ringReturned(p) || !Native950Skilling.exchange(p, new Item[]{new Item(Native950FishingDeepSea.RING, 1)}, new Item[0])) return false;
        Native950FeatureState.put(p, TAG, new byte[]{1});
        return true;
    }

    // ------------------------------------------------------------------ objects

    static boolean acceptsObject(Player p, WorldObject o, int option) {
        if (o == null || !Native950FishingDeepSea.inHub(o)) return false;
        String label = label(o, option);
        if (label == null) return false;
        switch (o.getId()) {
            case ROWBOAT: return "Deposit all fish".equalsIgnoreCase(label) || "Leave".equalsIgnoreCase(label);
            case BANK_BOAT: return "Deposit all fish".equalsIgnoreCase(label);
            case MAGICAL_NET: return "Deposit".equalsIgnoreCase(label) || "Deposit all".equalsIgnoreCase(label) || "Deposit all fish".equalsIgnoreCase(label);
            case LADDER: return "Bang".equalsIgnoreCase(label);
            default: return false;
        }
    }

    static void useObject(Player p, WorldObject o, int option) {
        if (!acceptsObject(p, o, option)) return;
        String label = label(o, option);
        if ("Leave".equalsIgnoreCase(label)) { p.resetWalkSteps(); p.setNextWorldTile(new WorldTile(GUILD_RETURN)); return; }
        if ("Deposit all fish".equalsIgnoreCase(label)) { depositFish(p); return; }
        if ("Deposit".equalsIgnoreCase(label)) { Native950BankDepositBox.open(p, o); return; }
        if ("Deposit all".equalsIgnoreCase(label)) { String refusal = Native950BankDepositBox.depositCarried(p); if (refusal != null) p.sendMessage(refusal); return; }
        if ("Bang".equalsIgnoreCase(label)) gregg(p, find(Native950FishingDeepSea.GREGG));
    }

    static String label(WorldObject o, int option) {
        try {
            ObjectDefinitions d = o.getDefinitions();
            return d == null || d.options == null || option < 1 || option > d.options.length ? null : d.options[option - 1];
        } catch (RuntimeException unavailable) { return null; }
    }

    /**
     * "Deposit all fish" (Patch Notes 9 March 2020): "will deposit any raw fish in your inventory but won't deposit anything
     * else, such as urns or Deep Sea Fishing hub boosts. This doesn't include magnetic minnows"; Bait and Switch's cooked
     * catches too (2 November 2020). APPROX predicate: a "Raw ..." item, any catch of this skill's table, a big fish.
     */
    static int depositFish(Player p) {
        int moved = 0;
        for (int slot = 0; slot < 28; slot++) {
            Item item = p.getInventory().getItem(slot);
            if (item == null || !fish(item.getId())) continue;
            if (Native950Banking.deposit(p, p.getBank(), slot, Integer.MAX_VALUE, false, 14)) moved++;
            else break;
        }
        Native950BankHooks.observeInventory(p);
        if (moved > 0) p.sendMessage("You deposit your fish into your bank."); // APPROX line
        else p.sendMessage("You have no fish to deposit."); // APPROX line
        return moved;
    }

    static boolean fish(int id) {
        if (id == Native950FishingDeepSea.MINNOWS) return false;
        if (Native950FishingSkills15.big(id)) return true;
        for (Native950FishingTables.Spot s : Native950FishingTables.rows())
            for (Native950FishingTables.Mode m : s.modes) for (Native950FishingTables.Catch c : m.fish) if (c.itemId == id) return true;
        try {
            ItemDefinitions d = ItemDefinitions.getItemDefinitions(id);
            String name = d == null ? null : d.getName();
            return name != null && name.toLowerCase(Locale.ROOT).startsWith("raw ");
        } catch (RuntimeException unavailable) { return false; }
    }

    // ------------------------------------------------------------------ items

    static boolean handlesItem(Player p, int id, String option) {
        if (option == null) return false;
        if (id == Native950FishingDeepSea.MINNOWS) return "Gut".equalsIgnoreCase(option);
        if (id == Native950FishingDeepSea.BARREL || id == Native950FishingDeepSea.BROKEN_ROD || id == Native950FishingDeepSea.FISHBOWL
                || id == Native950FishingDeepSea.BOTTLE || id == Native950FishingDeepSea.NOTES) return "Interact".equalsIgnoreCase(option);
        return false;
    }

    static void useInventory(Player p, int slot, int id, String option) {
        if (!handlesItem(p, id, option)) return;
        Item held = p.getInventory().getItem(slot);
        if (held == null || held.getId() != id) return;
        switch (id) {
            case Native950FishingDeepSea.MINNOWS: gut(p); return;
            // "apply a 10% additional catch chance buff for 3 minutes, destroying the item"; "The duration stacks for multiple uses."
            case Native950FishingDeepSea.BARREL: boost(p, slot, id, Native950FishingSkills15.BOOST_EXTRA_CATCH, 300, true); return;
            case Native950FishingDeepSea.BROKEN_ROD: boost(p, slot, id, Native950FishingSkills15.BOOST_CATCH_RATE, 300, true); return;
            case Native950FishingDeepSea.FISHBOWL: boost(p, slot, id, Native950FishingSkills15.BOOST_XP, 300, true); return;
            case Native950FishingDeepSea.BOTTLE: bottle(p, slot); return;
            case Native950FishingDeepSea.NOTES: notes(p, slot); return;
            default:
        }
    }

    static boolean boost(Player p, int slot, int id, int buff, int ticks, boolean stack) {
        if (!Native950Skilling.exchangeSlot(p, slot, id, 1, new Item[0])) return false;
        Native950FishingSkills15.grant(p, buff, ticks, stack);
        return true;
    }

    /**
     * Message in a bottle (Deep Sea Fishing): "choose one of the three Deep Sea Fishing boosts ... to be applied for 6
     * minutes". LIMIT: the bottle's own interface could not be identified in the cache (no text components), so the choice
     * is the native 720 option window.
     */
    static void bottle(Player p, int slot) {
        List<Native950OptionSelector.Row> rows = new ArrayList<>();
        rows.add(Native950OptionSelector.Row.of("Additional catch chance", () -> boost(p, slot, Native950FishingDeepSea.BOTTLE, Native950FishingSkills15.BOOST_EXTRA_CATCH, 600, false)));
        rows.add(Native950OptionSelector.Row.of("Fishing catch rate", () -> boost(p, slot, Native950FishingDeepSea.BOTTLE, Native950FishingSkills15.BOOST_CATCH_RATE, 600, false)));
        rows.add(Native950OptionSelector.Row.of("Fishing experience", () -> boost(p, slot, Native950FishingDeepSea.BOTTLE, Native950FishingSkills15.BOOST_XP, 600, false)));
        Native950OptionSelector.open(p, "Choose a Deep Sea Fishing boost.", rows, Native950OptionSelector.stationary(p));
    }

    /**
     * Fishing notes: "give Fishing experience based on the player's level. At level 99 Fishing, they will give 9,703".
     * APPROX (wiki silent on the curve): 9,703 scaled by the native XP-lamp base curve (xp-lamp-base-950.tsv) at the
     * player's Fishing level. LIMIT: the redeem sound (Patch Notes 18 November 2019) has no identified id.
     */
    static double notesXp(int level) {
        level = Math.max(1, Math.min(120, level));
        return Math.floor(9703 * Native950XpLamps.reward(Skills.FISHING, level, 0) / Native950XpLamps.reward(Skills.FISHING, 99, 0) * 10) / 10.0;
    }
    static void notes(Player p, int slot) {
        if (!Native950Skilling.exchangeSlot(p, slot, Native950FishingDeepSea.NOTES, 1, new Item[0])) return;
        p.getSkills().addXp(Skills.FISHING, notesXp(p.getSkills().getLevelForXp(Skills.FISHING)));
    }

    /**
     * Magnetic minnow "Gut": "A total of 300 minnows are required to make one of the respective baits, granting 100 Cooking
     * experience". The cache's own production records (sea turtle bait 42238: param 2655=42241 x 2665=300, 2697=1000 -> 100 XP,
     * 2645=1 level; manta ray 42239, great white shark 42240 the same) feed the native Make-X (catalogue category 13566).
     * LIMIT: no gutting sequence is identified, so the recipe plays none.
     */
    static void gut(Player p) {
        List<Native950Production.Recipe> recipes = new ArrayList<>();
        for (int bait : new int[]{Native950FishingDeepSea.TURTLE_BAIT, Native950FishingDeepSea.MANTA_BAIT, Native950FishingDeepSea.SHARK_BAIT}) {
            ItemDefinitions d = ItemDefinitions.getItemDefinitions(bait);
            int input = d.getCSOpcode(2655, -1), amount = d.getCSOpcode(2665, -1), level = d.getCSOpcode(2645, -1), xp10 = d.getCSOpcode(2697, -1), ticks = d.getCSOpcode(5446, -1);
            if (input != Native950FishingDeepSea.MINNOWS || amount < 1 || level < 1 || xp10 < 0) continue;
            recipes.add(new Native950Production.Recipe(d.getName(), Skills.COOKING, level, xp10 / 10.0, -1, Math.max(1, ticks),
                    new Item[]{new Item(input, amount)}, new Item[]{new Item(bait, 1)}));
        }
        p.getInterfaceManager().getNative950ProductionMenu().open("Gut", recipes);
    }
}
