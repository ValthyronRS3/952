package com.rs.game.player.client;

import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.client.Native950PortData.Voyage;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * The port's visiting adventurers in the bar, their clue destinations, the map table and the Gift of Gu (BIG8 pass 2;
 * RS3 wiki "Player-owned port" Special voyages / Clue voyages, "Player-owned port/Special voyages", "Totem (player-owned
 * port)", "Gift of Gu", "Player-owned port/Rewards#Gift of Gu", the region pages for the islands, fetched 28 Sep 2026).
 *
 * <ul>
 *   <li>The day's visitors stand in the bar as their own NPCs (the bar versions with Talk to, and Clue focus for the six
 *       clue adventurers: Whaler 16514, Biologist 16502, Occultist 16499, Assassin 16498, Convict 16503, Missionary
 *       16501, Trapper 18885, Chef 18886, Architect 18884, Exile 20589, Memory 20590, Tengu 20591). The port square is
 *       shared, so every adventurer stands there once and the boss framework's per-viewer visibility shows each player
 *       only their own visitors while they are in port (not while under way on a voyage).</li>
 *   <li>Talk to: the adventurer's completed story voyages can be "replayed" - their recap text (voyage struct param
 *       2370) - since the story cutscenes cannot be rendered here; clue adventurers can be directed to an island
 *       ("When spoken to in the bar, adventurers can be directed to different islands. If not directed before the
 *       voyage is sent, adventurers will go to a random island"); the Tengu takes a chimes donation to the Gu for
 *       "Charity Begins at Home".</li>
 *   <li>Clue destinations are the islands of the clue voyage's region (the region pages' island lists, without the
 *       islands that voyages themselves unlock); the correct island is random per player; an island tried and found
 *       wrong is remembered.</li>
 *   <li>Map table (totem 95259, "Investigate"): with n map tables built a hint appears every 4/3/2/1 days (wiki: "every 4
 *       days with 1 table, to every day with 4 tables") naming the right island for each adventurer in port who has an
 *       uncompleted clue voyage - "though it does not specify which hint corresponds to which adventurer".</li>
 *   <li>Gift of Gu (33916, Open): the Gu outfit in order (hakama, uwagi, the Way of Gu, mask) with a donation of 25,000
 *       chimes or more while any piece is missing, otherwise one of: a superior scrimshaw, 15 (off-hand) Death Lotus
 *       darts, a tetsu helm / Death Lotus hood / seasinger's hood, 50 noted rocktail soup; the Gu's message follows
 *       the wiki's donation table.</li>
 * </ul>
 * APPROXIMATIONS: the bar tiles (the port square's bar interior is not in the 950 map; the adventurers stand in the open
 * floor beside the barmaid); the map table is one shared object near the office (hotspot 3 "north-east of the portal")
 * that answers only players who built one; the Gift of Gu's reward categories are equally likely ("Common") and the
 * superior scrimshaw is given whole (the wiki: "with only 50% of its charges").
 */
public final class Native950PortVisitors {
    private Native950PortVisitors() { }

    /** Bar NPC per adventurer 1..12 (enum 1626 order). */
    public static final int[] BAR_NPC = {0, 16514, 16502, 16499, 16498, 16503, 16501, 18885, 18886, 18884, 20589, 20590, 20591};
    static final int[][] BAR_TILES = {null, {4040, 7284}, {4042, 7284}, {4044, 7284}, {4046, 7284}, {4048, 7284}, {4050, 7284},
            {4040, 7282}, {4042, 7282}, {4044, 7282}, {4046, 7282}, {4048, 7282}, {4050, 7282}};
    public static final int MAP_TABLE = 95259;
    static final WorldTile MAP_TABLE_TILE = new WorldTile(4066, 7276, 0);
    public static final int GIFT_OF_GU = 33916;
    static final int[] GU_OUTFIT = {33919, 33918, 33920, 33917};

    /** Islands of each region 1..8 (RS3 wiki region pages; islands that voyages unlock are left out). */
    static final String[][] ISLANDS = {{},
        {"Waiko", "Whale's Maw", "Aminishi", "Goshima", "The Islands That Once Were Turtles", "Tuai Leit"},
        {"Ai Jei", "Bay of Echoes", "Hanto", "The Sunlit Veil", "Thalassia"},
        {"Bay of Playful Sirens", "The Forgotten Chimera Straits", "The Earthquake Straits", "The Fistmarks of Genma", "Rapa Causeway", "Rei Ti", "Teardrop Islands"},
        {"Ren Bo", "Haranu", "The Islands that Reflect the Moon", "Aloft Dagger", "Jade Straits", "Winds' Home", "The Island of Clear Eyes"},
        {"Crescent Island", "Falling Blossom", "Isle of Juniper", "Kei Pi", "Tattanogi", "Tokoko", "The Island of Regret"},
        {"Ashihama", "Flou Tar-Shei", "The Hole in the World", "Paradise", "The Shambling Lair", "Yamada Island"},
        {"Dhar Pei's Vantage", "Straits of the Oyster Pearl", "The Reef that Lies to Mapmakers", "Light Under Sea"},
        {"Bladewing Crag", "Exile's Point", "Isle of Adamant", "Kami-shima", "Tengu Archipelago", "The Faraway Place where Things are Kept", "The Island that is Blamed for Nothing"}};
    public static String[] islands(int region) { return region >= 1 && region < ISLANDS.length ? ISLANDS[region] : new String[0]; }

    public static int adventurerOf(int npcId) { for (int a = 1; a < BAR_NPC.length; a++) if (BAR_NPC[a] == npcId) return a; return 0; }

    // ------------------------------------------------------------------ world

    private static boolean populated;
    /** Places the twelve bar adventurers and the map table once when the port square loads (shared NPCs; visibility is per viewer). */
    static synchronized void populate(int region) {
        if (region != Native950PortArea.REGION || populated) return;
        populated = true;
        for (int a = 1; a < BAR_NPC.length; a++) {
            WorldTile t = new WorldTile(BAR_TILES[a][0], BAR_TILES[a][1], 0);
            Native950PortArea.spawnStaff(BAR_NPC[a], t); // authored 950-cache NPC (published to the client whatever the 947 table says)
        }
        World.spawnObject(new WorldObject(MAP_TABLE, 10, 0, MAP_TABLE_TILE.getX(), MAP_TABLE_TILE.getY(), 0));
    }

    /** Hot path (per viewer, per NPC): a bar adventurer is shown only to players visiting their own port with that adventurer in it. */
    static boolean visible(Player viewer, NPC n) {
        int a = adventurerOf(n.getId());
        if (a == 0 || n.getRegionId() != Native950PortArea.REGION) return true;
        Native950PortState s = Native950Port.cached(viewer);
        if (s == null) return false;
        return (s.visitors[0] == a || s.visitors[1] == a) && !atSea(s, a);
    }
    static boolean atSea(Native950PortState s, int a) {
        for (Native950PortState.Ship sh : s.ships) { Voyage v = sh.atSea() ? Native950PortData.voyage(sh.voyage) : null; if (v != null && v.involves(a)) return true; }
        return false;
    }

    // ------------------------------------------------------------------ talking

    static boolean handles(NPC n, int option) {
        int a = n == null ? 0 : adventurerOf(n.getId());
        if (a == 0) return false;
        String op = n.getNative950MenuOption(option);
        return op != null && (op.equalsIgnoreCase("Talk to") || op.equalsIgnoreCase("Clue focus"));
    }
    static void talk(Player p, NPC n, int option) {
        int a = adventurerOf(n.getId());
        Native950PortState s = Native950Port.port(p);
        if (!visible(p, n)) return;
        if (Native950PortTutorial.adventurer(p, n)) return; // pass 2: the tutorial's featured adventurer
        String op = n.getNative950MenuOption(option);
        if ("Clue focus".equalsIgnoreCase(op)) { clueFocus(p, n, a); return; }
        List<String> labels = new ArrayList<>(); List<Runnable> actions = new ArrayList<>();
        if (s.story[a] > 0) { labels.add("Tell me about our adventures."); actions.add(() -> stories(p, n, a)); }
        if (currentClue(s, a) != null) { labels.add("About your clue voyage..."); actions.add(() -> clueFocus(p, n, a)); }
        if (a == 12) { labels.add("I'd like to donate to the Gu."); actions.add(() -> donate(p, n)); }
        labels.add("Goodbye."); actions.add(() -> { });
        Native950PortArea.Native950PortDialogue d = new Native950PortArea.Native950PortDialogue(p);
        d.say(n.getId(), greeting(a)).menu(n.getName(), labels, actions);
        p.getDialogueManager().startDialogue(d);
    }
    static String greeting(int a) {
        switch (a) {
            case 1: return "Ahoy! The sea's calling, and I'm answering. What can I do for you?";
            case 12: return "The winds are kind today. The Gu send their regards.";
            default: return "Good to see you, Portmaster. Have you a voyage for me?";
        }
    }

    /** Story "replays": the recap of every completed story voyage of this adventurer (the cutscenes are not rendered). */
    static void stories(Player p, NPC n, int a) {
        Native950PortState s = Native950Port.port(p);
        List<Voyage> story = Native950PortStories.story(a);
        List<String> labels = new ArrayList<>(); List<Runnable> actions = new ArrayList<>();
        for (int i = 0; i < Math.min(s.story[a], story.size()); i++) {
            Voyage v = story.get(i);
            labels.add(v.name); actions.add(() -> recap(p, n, v));
        }
        if (labels.isEmpty()) { p.sendMessage("You have no completed story voyages with this adventurer."); return; }
        labels.add("Never mind."); actions.add(() -> { });
        p.getDialogueManager().startDialogue(new Native950PortArea.Native950PortDialogue(p).menu("Replay which story?", labels, actions));
    }
    static void recap(Player p, NPC n, Voyage v) {
        String text = v.recap == null || v.recap.isEmpty() ? v.description : v.recap;
        p.getDialogueManager().startDialogue(new Native950PortArea.Native950PortDialogue(p).say(n.getId(), lines(text)));
    }
    /** Splits text into the chatbox's four lines of about 64 characters. */
    static String[] lines(String text) {
        List<String> out = new ArrayList<>(); StringBuilder line = new StringBuilder();
        for (String word : (text == null ? "" : text.replace("<br>", " ")).split(" ")) {
            if (line.length() + word.length() + 1 > 64 && line.length() > 0) { out.add(line.toString()); line.setLength(0); }
            if (line.length() > 0) line.append(' ');
            line.append(word);
        }
        if (line.length() > 0) out.add(line.toString());
        if (out.size() > 4) { List<String> head = new ArrayList<>(out.subList(0, 3)); head.add(String.join(" ", out.subList(3, out.size()))); out = head; }
        return out.toArray(new String[0]);
    }

    // ------------------------------------------------------------------ clues

    /** The adventurer's next clue voyage, or null when all three are done. */
    static Voyage currentClue(Native950PortState s, int a) {
        List<Voyage> clues = Native950PortStories.ofType(Native950PortData.T_CLUE, a);
        return s.clues[a] < clues.size() ? clues.get(s.clues[a]) : null;
    }
    /** Islands the current clue can be sent to (its region's). */
    static String[] clueIslands(Native950PortState s, int a) { Voyage v = currentClue(s, a); return v == null ? new String[0] : islands(v.region()); }
    /** The right island of the current clue (1..n), fixed the first time it is needed. */
    static int clueAnswer(Native950PortState s, int a) {
        int n = clueIslands(s, a).length;
        if (n == 0) return 0;
        if (s.clueAnswer[a] < 1 || s.clueAnswer[a] > n) { s.clueAnswer[a] = 1 + Native950Port.random.nextInt(n); s.clueTried[a] = 0; }
        return s.clueAnswer[a];
    }
    static void clueFocus(Player p, NPC n, int a) {
        Native950PortState s = Native950Port.port(p);
        Voyage clue = currentClue(s, a);
        if (clue == null) { p.getDialogueManager().startDialogue(new Native950PortArea.Native950PortDialogue(p).say(n.getId(), "I've found everything my clues pointed to. Thank you, Portmaster.")); return; }
        String[] names = islands(clue.region());
        List<String> labels = new ArrayList<>(); List<Runnable> actions = new ArrayList<>();
        for (int i = 0; i < names.length; i++) {
            final int island = i + 1;
            boolean tried = (s.clueTried[a] & 1 << island) != 0;
            labels.add(names[i] + (tried ? " (searched)" : s.clueChosen[a] == island ? " (chosen)" : ""));
            actions.add(() -> p.sendMessage(chooseIsland(p, a, island)));
        }
        labels.add("Never mind."); actions.add(() -> { });
        p.getDialogueManager().startDialogue(new Native950PortArea.Native950PortDialogue(p)
                .say(n.getId(), "For \"" + clue.name + "\" I'll need to search one of the islands of " + Native950PortData.REGION_NAMES[clue.region()] + ". Where should I look?")
                .menu("Clue focus", labels, actions));
    }
    /** Directs adventurer {@code a}'s next clue voyage to island {@code island} (1..n); returns the message. */
    public static String chooseIsland(Player p, int a, int island) {
        Native950PortState s = Native950Port.port(p);
        String[] names = clueIslands(s, a);
        if (island < 1 || island > names.length) return "There is no such island.";
        if ((s.clueTried[a] & 1 << island) != 0) return "The " + Native950PortData.ADVENTURERS[a] + " has already searched " + names[island - 1] + " and found nothing.";
        s.clueChosen[a] = island; Native950Port.save(p);
        return "The " + Native950PortData.ADVENTURERS[a] + " will search " + names[island - 1] + " on the next clue voyage.";
    }
    /** The island a clue voyage goes to when it sails: the chosen one, else a random island not yet searched. */
    static int destination(Native950PortState s, int a) {
        String[] names = clueIslands(s, a);
        if (names.length == 0) return 0;
        int chosen = s.clueChosen[a];
        if (chosen >= 1 && chosen <= names.length && (s.clueTried[a] & 1 << chosen) == 0) return chosen;
        List<Integer> untried = new ArrayList<>();
        for (int i = 1; i <= names.length; i++) if ((s.clueTried[a] & 1 << i) == 0) untried.add(i);
        return untried.isEmpty() ? clueAnswer(s, a) : untried.get(Native950Port.random.nextInt(untried.size()));
    }

    // ------------------------------------------------------------------ map table

    static int mapTables(Native950PortState s) {
        int n = 0; for (int i = Native950PortState.B_TOTEM1; i <= Native950PortState.B_TOTEM4; i++) if (s.buildings[i] == Native950Port.TOTEM_MAP) n++;
        return n;
    }
    /** "Investigate": today's hints, or why there are none. */
    public static String investigate(Player p) {
        Native950PortState s = Native950Port.port(p);
        int tables = mapTables(s);
        if (tables == 0) return "You have not built a map table in your port. Build one at a totem hotspot to receive clue hints.";
        int period = 5 - Math.min(4, tables); // 1 table: every 4 days ... 4 tables: every day
        long day = Native950Port.day(Native950Port.now());
        if (Math.floorMod(day, period) != 0) return "The map table has no new hints today. Check again in " + (period - Math.floorMod(day, period)) + " day(s).";
        List<String> hints = new ArrayList<>();
        for (int a : s.visitors) {
            if (a <= 0 || atSea(s, a)) continue;
            Voyage clue = currentClue(s, a);
            if (clue == null) continue;
            int answer = clueAnswer(s, a);
            hints.add(islands(clue.region())[answer - 1] + " in " + Native950PortData.REGION_NAMES[clue.region()]);
        }
        Native950Port.save(p);
        if (hints.isEmpty()) return "The map table shows nothing of interest: no adventurer in port is following a clue.";
        return "The map table marks " + String.join(" and ", hints) + ".";
    }

    // ------------------------------------------------------------------ Gift of Gu

    static final int[] DONATIONS = {1_000, 5_000, 10_000, 25_000, 50_000, 100_000};
    static void donate(Player p, NPC n) {
        List<String> labels = new ArrayList<>(); List<Runnable> actions = new ArrayList<>();
        for (int d : DONATIONS) { labels.add(String.format("%,d chimes", d)); actions.add(() -> p.sendMessage(pledge(p, d))); }
        labels.add("Never mind."); actions.add(() -> { });
        p.getDialogueManager().startDialogue(new Native950PortArea.Native950PortDialogue(p)
                .say(n.getId(), "When I sail home for \"Charity Begins at Home\" I will carry your donation to the Gu sages. How generous will you be?")
                .menu("Donate to the Gu", labels, actions));
    }
    /** Pays {@code chimes} port chimes into the Gu donation for the Tengu's next Charity Begins at Home. */
    public static String pledge(Player p, int chimes) {
        Native950PortState s = Native950Port.port(p);
        if (chimes < 1000) return "The Gu will not accept less than 1,000 chimes.";
        if (s.resources[1] < chimes) return "You do not have " + String.format("%,d", chimes) + " chimes.";
        s.resources[1] -= chimes; s.guPledge += chimes; Native950Port.save(p); Native950PortUi.refreshVars(p);
        return "You set aside " + String.format("%,d", chimes) + " chimes for the Gu (" + String.format("%,d", s.guPledge) + " in all).";
    }
    /** A successful Charity Begins at Home: the pledge travels with the gift. */
    static void giftReceived(Native950PortState s) { s.giftDonation = s.guPledge; s.guPledge = 0; }

    static final int[] SCRIMSHAWS = {26285, 26288, 33899, 26291, 26294, 33904, 26297, 26303, 26309, 26300, 26306, 26312};
    /** Opens a Gift of Gu from backpack slot {@code slot}. */
    public static String openGift(Player p, int slot) {
        Item gift = p.getInventory().getItem(slot);
        if (gift == null || gift.getId() != GIFT_OF_GU) return "Nothing interesting happens.";
        Native950PortState s = Native950Port.port(p);
        int donation = s.giftDonation;
        List<Item> rewards = new ArrayList<>();
        int next = -1; for (int i = 0; i < GU_OUTFIT.length; i++) if ((s.guOutfit & 1 << i) == 0) { next = i; break; }
        if (donation >= 25_000 && next >= 0) { rewards.add(new Item(GU_OUTFIT[next], 1)); s.guOutfit |= 1 << next; }
        switch (Native950Port.random.nextInt(4)) {
            case 0: rewards.add(new Item(SCRIMSHAWS[Native950Port.random.nextInt(SCRIMSHAWS.length)], 1)); break;
            case 1: rewards.add(new Item(Native950Port.random.nextBoolean() ? 30574 : 30575, 15)); break;
            case 2: rewards.add(new Item(new int[]{26325, 26346, 26337}[Native950Port.random.nextInt(3)], 1)); break;
            default: rewards.add(new Item(26314, 50));
        }
        int space = 0; for (Item r : rewards) if (!r.getDefinitions().isStackable() || !p.getInventory().containsItem(r.getId(), 1)) space++;
        if (p.getInventory().getFreeSlots() + 1 < space) return "You need " + (space - 1) + " more free backpack slot(s) to open the gift.";
        p.getInventory().deleteItem(slot, gift);
        for (Item r : rewards) p.getInventory().addItem(r);
        s.giftDonation = 0; Native950Port.save(p);
        return guMessage(donation);
    }
    static String guMessage(int donation) {
        if (donation <= 1_000) return "The Gu appreciate your token donation - every little helps.";
        if (donation <= 15_000) return "The Gu kindly accept your small donation.";
        if (donation <= 30_000) return "The Gu thank you for your generous donation.";
        if (donation <= 50_000) return "The Gu were humbled by your very generous donation.";
        if (donation <= 100_000) return "The Gu were ecstatic with your overly generous donation.";
        return "The Gu, though extremely thankful for your donation, hope they haven't left you destitute.";
    }

    static List<Integer> npcIds() { List<Integer> out = new ArrayList<>(); for (int a = 1; a < BAR_NPC.length; a++) out.add(BAR_NPC[a]); return out; }
    static String describe(Native950PortState s) { return "visitors " + Arrays.toString(s.visitors); }
}
