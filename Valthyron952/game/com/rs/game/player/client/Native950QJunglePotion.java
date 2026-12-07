package com.rs.game.player.client;

import com.rs.cache.loaders.ItemDefinitions;
import com.rs.cache.loaders.NPCDefinitions;
import com.rs.cache.loaders.ObjectDefinitions;
import com.rs.cache.loaders.VarBitDefinitions;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.utils.Utils;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import static com.rs.game.player.client.Native950QuestScript.*;

/**
 * Jungle Potion (catalogue key 66, definition 59): RS3 wiki <a href="https://runescape.wiki/w/Jungle_Potion">Jungle Potion</a>,
 * Jungle Potion/Quick guide, Transcript:Jungle Potion and Transcript:Trufitus, read 23 Sep 2026.
 *
 * <p><b>Stages</b> are varp 2484's own values. The client pins the odd ones: its production requirement check (script
 * 7106, requirement type 62, ids 25-29 in script 7163) lets a player clean snake weed at varp 2484 &gt;= 1, ardrigal &gt;= 3,
 * sito foil &gt;= 5, volencia moss &gt;= 7 and rogue's purse &gt;= 9, so those are the stages at which Trufitus has asked for
 * each herb. The even value after each is "the herb was found" (the first successful search), 11 is "all five herbs
 * returned" (the transcript's interrupted-conversation state: the lamp needs a free backpack space) and 12 completes,
 * which also shows Imiago (multi-NPC 871: varp 2484 = 12-13 -> 8041) and brings the ten villagers back to Tai Bwo Wannai
 * (multi-NPCs 2504-2531 on varp 3139, hidden at 0; see {@link #VILLAGER_MULTI}).
 */
final class Native950QJunglePotion extends Native950QuestBase {
    static final int KEY = 66, DEFINITION = 59, QUEST_VARP = 2484;
    static final int SNAKE_WEED = 1, SNAKE_WEED_FOUND = 2, ARDRIGAL = 3, ARDRIGAL_FOUND = 4, SITO_FOIL = 5, SITO_FOIL_FOUND = 6,
            VOLENCIA_MOSS = 7, VOLENCIA_MOSS_FOUND = 8, ROGUES_PURSE = 9, ROGUES_PURSE_FOUND = 10, HERBS_RETURNED = 11, COMPLETE = 12;
    static final int STARTED = SNAKE_WEED;

    static final int TRUFITUS = 740, IMIAGO = 8041, IMIAGO_MULTI = 871, JOGRE = 113, JOGRE_2 = 3449, JOGRE_3 = 3450;
    /**
     * The ten Tai Bwo Wannai villagers the city tables place (form-1 children 2505 + 3i). Villager i is multi-NPC 2504 + 3i,
     * drawn by varbit 16203 + i (varp 3139, bits 3i..3i+2): 0 hides it, 1 draws child 2505 + 3i, 2-7 child 2506 + 3i. Wiki
     * (Tai Bwo Wannai): "Very few villagers appear until after players have completed Jungle Potion"; Gabooty, Murcaily and
     * Rionasta's own pages say so of them, and every one of the ten opens its transcript with "thanks for helping out
     * Trufitus commune with the gods Bwana. We've been able to return to the village thanks to your help."
     */
    static final int VILLAGER_MULTI = 2504, VILLAGERS = 10, VILLAGER_VARBIT = 16203, VILLAGER_VARP = 3139;
    static final String[] VILLAGER_NAMES = {"Sharimika", "Mamma Bufetta", "Layleen", "Karaday", "Safta Doc", "Gabooty", "Fanellaman", "Jagbakoba", "Murcaily", "Rionasta"};
    /** Where the city tables stand them (cities/taibwowannai, npc_where.py): x, y, plane per villager, form-1 child. */
    static final int[][] VILLAGER_TILES = {{2794, 3076, 1}, {2794, 3076, 0}, {2786, 3074, 1}, {2799, 3084, 0}, {2790, 3100, 0},
            {2794, 3065, 0}, {2759, 3096, 0}, {2799, 3047, 0}, {2816, 3083, 0}, {2782, 3094, 0}};
    static int villagerChild(int i, int form) { return VILLAGER_MULTI + 3 * i + form; }
    static final int VINE = 2575, VINE_PICKED = 2576, PALM = 2577, PALM_PICKED = 2578, SCORCHED_EARTH = 2579, SCORCHED_EARTH_PICKED = 2580,
            ROCK = 2581, ROCK_PICKED = 2582, CAVE_ROCKS = 2584, HAND_HOLDS = 2585, FUNGUS_WALL = 32106, FUNGUS_PATTERN = 32107;
    static final int GRIMY_SNAKE_WEED = 1525, CLEAN_SNAKE_WEED = 1526, GRIMY_ARDRIGAL = 1527, CLEAN_ARDRIGAL = 1528, GRIMY_SITO_FOIL = 1529,
            CLEAN_SITO_FOIL = 1530, GRIMY_VOLENCIA_MOSS = 1531, CLEAN_VOLENCIA_MOSS = 1532, GRIMY_ROGUES_PURSE = 1533, CLEAN_ROGUES_PURSE = 1534;
    static final int LAMP = 39920, COINS = 995;
    /** The cleaning record of each clean herb: Herblore (production category 9) level 3, 2.5 XP, plus requirement type 62. */
    static final int CLEAN_LEVEL = 3, CLEAN_XP_TENTHS = 25, HERBLORE_CATEGORY = 9, QUEST_REQUIREMENT_TYPE = 62;
    static final double LAMP_XP = 775;
    /** Wiki (Fungus covered Cavern wall): a picked wall is a fungus pattern for about 100 ticks. */
    static final int FUNGUS_REGROW_TICKS = 100;
    static final String CLEAN_REFUSAL = "You need to make further progress in Jungle Potion before you can clean this herb.";
    static final String NO_SPACE = "To complete Jungle Potion, you need a free space in your backpack.";

    static final WorldTile TRUFITUS_TILE = new WorldTile(2809, 3086, 0), IMIAGO_TILE = new WorldTile(2795, 3104, 0),
            CAVE_ROCKS_TILE = new WorldTile(2824, 3118, 0), HAND_HOLDS_TILE = new WorldTile(2827, 9522, 0),
            // No wiki tile: the free tile beside the hand holds, and the free tile north of the entrance rocks.
            DUNGEON_ARRIVAL = new WorldTile(2826, 9522, 0), SURFACE_EXIT = new WorldTile(2824, 3120, 0);

    /** One of Trufitus's five herbs: the stage that asks for it, where it is searched for, and his lines about it. */
    static final class Herb {
        final int asked, found, next, grimy, clean, object, requirement;
        final String name, searchLine, nothing, greeting;
        final String[] clue, thanks, journal;
        final boolean clueReturnsToMenu, deceiveReturnsToMenu;
        Herb(int asked, int next, int grimy, int clean, int object, int requirement, String name, String searchLine, String nothing, String greeting,
             String[] clue, boolean clueReturnsToMenu, boolean deceiveReturnsToMenu, String[] thanks, String[] journal) {
            this.asked = asked; this.found = asked + 1; this.next = next; this.grimy = grimy; this.clean = clean; this.object = object; this.requirement = requirement;
            this.name = name; this.searchLine = searchLine; this.nothing = nothing; this.greeting = greeting; this.clue = clue;
            this.clueReturnsToMenu = clueReturnsToMenu; this.deceiveReturnsToMenu = deceiveReturnsToMenu; this.thanks = thanks; this.journal = journal;
        }
    }

    private static final String SNAKE_CLUE = "The first herb that you need to gather is called 'snake weed'. <br>It grows near vines in an area to the south-west, where the ground turns soft and the water kisses your feet.";
    private static final String ARDRIGAL_CLUE_1 = "The next herb is called 'ardrigal'.<br> It is related to the palm, and grows in its brother's shady profusion.";
    private static final String SITO_CLUE = "Now I want you to find a herb called 'sito foil', and it grows best where the ground has been blackened by the living flame.";
    private static final String VOLENCIA_CLUE_1 = "The next herb is called 'volencia moss'. It clings to rocks for its existence, and is difficult to see, so you must search well for it.";
    private static final String VOLENCIA_CLUE_2 = "Volencia moss prefers rocks of high metal content and a frequently disturbed environment. There is some, I believe, to the south east of this village.";
    private static final String ROGUE_CLUE_1 = "This herb is the most difficult to find, as it inhabits the darkness of the underground.";
    private static final String ROGUE_CLUE_2 = "It is called 'rogue's purse', and is only to be found in pothole caverns in the northern part of this island.";
    private static final String ROGUE_CLUE_3 = "A secret entrance to the pothole caverns is set into the northern cliffs of this land. Take care, bwana, as it may be dangerous.";
    static final String EXCELLENT = "Most excellent, bwana! You have returned all the herbs to me.";

    static final Herb[] HERBS = {
            new Herb(SNAKE_WEED, ARDRIGAL, GRIMY_SNAKE_WEED, CLEAN_SNAKE_WEED, VINE, 25, "snake weed", "You search the vine...",
                    "Unfortunately, you find nothing of interest.", "Greetings, bwana.<br> Do you have the snake weed?",
                    new String[]{SNAKE_CLUE, "I really need that snake weed if I am to make this potion."}, false, true,
                    new String[]{"Great! You have the snake weed. Many thanks.", ARDRIGAL_CLUE_1,
                            "To the north-east you will find a small peninsula. It is just after the cliffs come down to meet the sands. That is where you should search for it."},
                    new String[]{"Trufitus has asked for some snake weed. It grows", "near the vines in the marsh south-west of the village."}),
            new Herb(ARDRIGAL, SITO_FOIL, GRIMY_ARDRIGAL, CLEAN_ARDRIGAL, PALM, 26, "ardrigal", "You search the palm...",
                    "You find nothing of significance.", "Have you brought the ardrigal herb?",
                    new String[]{ARDRIGAL_CLUE_1, "To the north-east you will find a small peninsula. It is just after the cliffs come down to meet the sands.",
                            "That is where you should search for it."}, true, false,
                    new String[]{"Ardrigal! Wonderful. <br>You are doing well, bwana.", SITO_CLUE},
                    new String[]{"Trufitus has asked for some ardrigal. It grows by the", "palm trees on the small peninsula to the north-east."}),
            new Herb(SITO_FOIL, VOLENCIA_MOSS, GRIMY_SITO_FOIL, CLEAN_SITO_FOIL, SCORCHED_EARTH, 27, "sito foil", "You search the scorched earth...",
                    "You find nothing of significance.", "Hello again, bwana. <br>Have you been successful in getting the sito foil?",
                    new String[]{SITO_CLUE}, true, false,
                    new String[]{"Well done, bwana. <br>Just two more herbs to collect.", VOLENCIA_CLUE_1, VOLENCIA_CLUE_2},
                    new String[]{"Trufitus has asked for some sito foil. It grows where", "the ground has been scorched, south of the village."}),
            new Herb(VOLENCIA_MOSS, ROGUES_PURSE, GRIMY_VOLENCIA_MOSS, CLEAN_VOLENCIA_MOSS, ROCK, 28, "volencia moss", "You search the rock...",
                    "You find nothing of significance.", "Greetings, bwana. <br>Do you have the volencia moss?",
                    new String[]{VOLENCIA_CLUE_1, VOLENCIA_CLUE_2}, true, false,
                    new String[]{"Ah, volencia moss. Beautiful. <br>One final herb and the potion will be complete.", ROGUE_CLUE_1, ROGUE_CLUE_2, ROGUE_CLUE_3},
                    new String[]{"Trufitus has asked for some volencia moss. It clings", "to the rocks of the mine south-east of the village."}),
            new Herb(ROGUES_PURSE, HERBS_RETURNED, GRIMY_ROGUES_PURSE, CLEAN_ROGUES_PURSE, FUNGUS_WALL, 29, "rogue's purse", "You search the wall...",
                    "Unfortunately, you find nothing of interest.", "Welcome back. <br>Have you been successful in getting the rogue's purse, bwana?",
                    new String[]{ROGUE_CLUE_1, ROGUE_CLUE_2, ROGUE_CLUE_3}, true, false,
                    new String[]{EXCELLENT, "I can finish the preparations for the potion, and at last divine with the gods. <br>Many blessings upon you!",
                            "I must now prepare. <br>Please excuse me while I make the arrangements."},
                    new String[]{"Trufitus has asked for some rogue's purse. It grows on", "the walls of the pothole caverns in the northern cliffs."}),
    };
    static final int[] PICKED_FORMS = {VINE_PICKED, PALM_PICKED, SCORCHED_EARTH_PICKED, ROCK_PICKED, FUNGUS_PATTERN};

    static final Native950QuestRewards.Reward REWARD = Native950QuestRewards.Reward.of(new Item(LAMP, 1));

    /**
     * The Pothole Dungeon's level 57 jogres (wiki Jogre, LocLine "Pothole Dungeon", map 13). The pins are converted to
     * world tiles by (+2560, +9407), the offset the same wiki map gives the fungus covered Cavern walls, whose world
     * tiles are in the cache map (e.g. map 13 (271.5, 83) = wall 32106 at 2831,9490). Wander 5 like every attackable
     * Karamja jogre row the city tables place. Not a quest step: the wiki's dungeon population, absent from the world.
     */
    private static final List<Native950QuestSpawns.Spawn> JOGRES = Collections.unmodifiableList(Arrays.asList(
            jogre(JOGRE, 266, 110), jogre(JOGRE, 274, 91), jogre(JOGRE_3, 274, 105), jogre(JOGRE_2, 276, 114), jogre(JOGRE_3, 278, 82),
            jogre(JOGRE_2, 288, 75), jogre(JOGRE, 289, 109), jogre(JOGRE_2, 297, 93), jogre(JOGRE_3, 297, 115), jogre(JOGRE_2, 300, 109),
            jogre(JOGRE_3, 303, 85), jogre(JOGRE, 306, 104)));
    private static Native950QuestSpawns.Spawn jogre(int id, int mapX, int mapY) { return Native950QuestSpawns.at(id, mapX + 2560, mapY + 9407, 0, 5, 2, null); }

    Native950QJunglePotion() { super(KEY, DEFINITION, "Jungle Potion"); }

    // ---- state ------------------------------------------------------------------------------------------------------
    @Override protected boolean legal(int stage, int flags) { return flags == 0 && stage >= 0 && stage <= COMPLETE; }

    static Herb herbAt(int stage) { for (Herb h : HERBS) if (stage == h.asked || stage == h.found) return h; return null; }
    static Herb herbByObject(int id) { for (Herb h : HERBS) if (h.object == id) return h; return null; }
    static Herb herbByGrimy(int id) { for (Herb h : HERBS) if (h.grimy == id) return h; return null; }
    static Herb herbByClean(int id) { for (Herb h : HERBS) if (h.clean == id) return h; return null; }
    /** Legal and complete ({@link #legalRow} at stage 12: no flag but DELIVERED), with no catalogue lookup or warning: a per-viewer hot path. */
    private boolean finished(Player p) { return stage(p) == COMPLETE && (flags(p) & ~Native950QuestRewards.DELIVERED) == 0; }

    @Override protected List<String> journal(Player p, int stage, int flags) {
        List<String> out = new ArrayList<>();
        if (stage == 0) {
            out.add("I can start this quest by speaking to Trufitus in his hut");
            out.add("north-east of Tai Bwo Wannai.");
            out.add("I will need level 3 Herblore.");
            return out;
        }
        boolean done = stage >= COMPLETE;
        out.add(strike("Trufitus Shakaya needs five special jungle herbs", done));
        out.add(strike("for a potion so that he can commune with his gods.", done));
        for (Herb h : HERBS) {
            if (stage < h.asked) break;
            if (stage > h.found) { out.add("<str>I gave Trufitus the " + h.name + ".</str>"); continue; }
            out.add(h.journal[0]); out.add(h.journal[1]);
            if (stage == h.found) { out.add("I have found some " + h.name + ". I should clean it"); out.add("and take it to Trufitus."); }
        }
        if (stage == HERBS_RETURNED) { out.add("I have given Trufitus all five herbs. I should speak to him"); out.add("again, with a free space in my backpack for my reward."); }
        if (done) {
            out.add("<col=ffcc66>QUEST COMPLETE!</col>");
            out.add(Native950QuestRewards.owed(p, this) ? "Trufitus still holds my Herblore XP lamp." : "Trufitus can now commune with his gods.");
        }
        return out;
    }
    private static String strike(String line, boolean done) { return done ? "<str>" + line + "</str>" : line; }
    @Override protected String owedLine(Player p) { return "Make room in your backpack, then collect your lamp from Trufitus."; }

    // ---- ids ----------------------------------------------------------------------------------------------------------
    /** Trufitus, Imiago and both children of each villager multi-NPC (the city tables place the first; the second is hidden at 0 too). */
    private static final int[] NPC_IDS = new int[2 + 2 * VILLAGERS];
    static {
        NPC_IDS[0] = TRUFITUS; NPC_IDS[1] = IMIAGO;
        for (int i = 0; i < VILLAGERS; i++) { NPC_IDS[2 + 2 * i] = villagerChild(i, 1); NPC_IDS[3 + 2 * i] = villagerChild(i, 2); }
    }
    @Override public int[] npcIds() { return NPC_IDS.clone(); }
    @Override public int[] objectIds() { return new int[]{VINE, PALM, SCORCHED_EARTH, ROCK, FUNGUS_WALL, CAVE_ROCKS, HAND_HOLDS}; }
    @Override public int[] itemIds() {
        return new int[]{GRIMY_SNAKE_WEED, GRIMY_ARDRIGAL, GRIMY_SITO_FOIL, GRIMY_VOLENCIA_MOSS, GRIMY_ROGUES_PURSE,
                CLEAN_SNAKE_WEED, CLEAN_ARDRIGAL, CLEAN_SITO_FOIL, CLEAN_VOLENCIA_MOSS, CLEAN_ROGUES_PURSE, LAMP};
    }
    @Override public List<Native950QuestSpawns.Spawn> spawns() { return JOGRES; }
    @Override public WorldTile devTile() { return new WorldTile(2808, 3086, 0); }

    // ---- NPCs -----------------------------------------------------------------------------------------------------------
    static boolean trufitus(NPC n) { return n != null && n.getId() == TRUFITUS && Native950QuestReach.inside(n, 0, 2801, 3078, 2817, 3094); }
    static boolean imiago(NPC n) { return n != null && n.getId() == IMIAGO && Native950QuestReach.inside(n, 0, 2787, 3096, 2803, 3112); }

    /**
     * A child of one of the ten villager multi-NPCs (2505/2506 ... 2532/2533) inside Tai Bwo Wannai: an id offset and a box,
     * O(1). The box keeps the same ids placed elsewhere (a shop test's Gabooty) out of this rule.
     */
    static boolean villager(NPC n) {
        if (n == null) return false;
        int offset = n.getId() - VILLAGER_MULTI;
        return offset > 0 && offset < 3 * VILLAGERS && offset % 3 != 0
                && n.getX() >= 2740 && n.getX() <= 2830 && n.getY() >= 3030 && n.getY() <= 3115;
    }

    /**
     * Imiago is multi-NPC 871's child: drawn only at varp 2484 = 12-13 (wiki: he tends the calquat tree after Jungle Potion).
     * The ten villagers (multi-NPCs 2504-2531, varp 3139 = 0 hides them) return to the village once the quest is complete.
     */
    @Override public boolean visible(Player viewer, NPC n) {
        if (imiago(n) || villager(n)) return viewer == null || finished(viewer);
        return super.visible(viewer, n);
    }

    /**
     * Trufitus's Talk-to: every stage of this quest, and afterwards (Transcript:Trufitus "After Jungle Potion") only while
     * the lamp is still owed or no other module answers him. Transcript:Jungle Potion hands his post-quest dialogue to Tai
     * Bwo Wannai Trio, and Shilo Village also talks through him: once one of them claims him, Jungle Potion steps aside
     * instead of adding a "Jungle Potion" entry to the shared chooser for good.
     */
    @Override public boolean handlesNpc(Player p, NPC n, int option) {
        if (yielding() || !trufitus(n) || option != 1 || !"Talk to".equalsIgnoreCase(n.getNative950MenuOption(1))) return false;
        return !doneAndDelivered(p) || !othersClaim(() -> Native950QuestHooks.handlesNpc(p, n, option));
    }
    /** Stage 12 with the lamp handed over (the only row after which this module has nothing of its own to give). */
    private boolean doneAndDelivered(Player p) { return stage(p) == COMPLETE && flags(p) == Native950QuestRewards.DELIVERED; }

    /** Set while this module asks the hooks whether ANOTHER module claims an input; its own claims then answer false. */
    private static final ThreadLocal<Boolean> YIELDING = new ThreadLocal<>();
    private static boolean yielding() { return YIELDING.get() != null; }
    private static boolean othersClaim(java.util.function.BooleanSupplier claim) {
        YIELDING.set(Boolean.TRUE);
        try { return claim.getAsBoolean(); } finally { YIELDING.remove(); }
    }
    @Override public void interactNpc(Player p, NPC n, int option) {
        if (option != 1 || !trufitus(n)) return;
        converse(p, n, () -> talk(p, n));
    }
    private void converse(Player p, NPC n, java.util.function.Supplier<List<Step>> script) {
        p.getDialogueManager().startDialogue(new Native950QuestScript(script, () -> Native950QuestReach.nearNpc(p, n)));
    }

    /**
     * An item used on Trufitus (Transcript:Trufitus, "Using an item on Trufitus"): a clean quest herb is his collection after
     * the quest (before it, the same conversation as Talk to); any other item gets his "Other items" lines, unless another
     * module (Shilo Village shows him its finds) claims that item on him.
     */
    @Override public boolean acceptsItemOnNpc(Player p, NPC n, int itemId) {
        if (yielding() || !trufitus(n)) return false;
        return herbByClean(itemId) != null || !othersClaim(() -> Native950QuestHooks.acceptsItemOnNpc(p, n, itemId));
    }
    @Override public void useItemOnNpc(Player p, NPC n, int slot, int itemId) {
        Herb h = herbByClean(itemId);
        Item held = slot >= 0 && slot < 28 ? p.getInventory().getItem(slot) : null;
        if (held == null || held.getId() != itemId || !trufitus(n) || !Native950QuestReach.nearNpc(p, n)) return;
        if (h == null) {                                                                   // "Other items": nothing is taken
            p.sendMessage(HAND_OVER);
            converse(p, n, () -> steps(say(TRUFITUS, NO_USE)));
        } else if (finished(p)) converse(p, n, () -> sell(p, n, h));
        else converse(p, n, () -> talk(p, n));
    }
    static final String HAND_OVER = "You hand over the item.", NO_USE = "I'm sorry Bwana but I just don't have a use for that!";

    private List<Step> talk(Player p, NPC n) {
        if (!valid(p)) return steps(say(TRUFITUS, "Greetings, bwana! <br>I am Trufitus Shakaya of the Tai Bwo Wannai village."), say(TRUFITUS, "Welcome to our humble village."));
        int s = stage(p);
        if (s == 0) return opening(p);
        if (s >= COMPLETE) return postQuest(p, n);
        if (s == HERBS_RETURNED) return join(lines(HERBS[4].thanks), finish(p, n)); // "Talking to Trufitus again if the conversation was interrupted"
        Herb h = herbAt(s);
        return h == null ? steps(END) : steps(say(TRUFITUS, h.greeting), herbMenu(p, n, h));
    }
    private static List<Step> lines(String... text) { List<Step> out = new ArrayList<>(); for (String t : text) out.add(say(TRUFITUS, t)); return out; }

    // ---- the start ----------------------------------------------------------------------------------------------------------
    private List<Step> opening(Player p) {
        return steps(say(TRUFITUS, "Greetings, bwana! <br>I am Trufitus Shakaya of the Tai Bwo Wannai village."), say(TRUFITUS, "Welcome to our humble village."),
                menu("Select an Option", labels("What does 'bwana' mean?", "Tai Bwo Wannai? What does that mean?", "It's a nice village, but where is everyone?", "Goodbye."),
                        bwana(p), join(steps(say(TRUFITUS, "It means 'small clearing in the jungle', but it is now the name of our village."),
                                me("It's a nice village, but where is everyone?")), whereIsEveryone(p)),
                        whereIsEveryone(p), steps(END)));
    }
    private List<Step> bwana(Player p) {
        boolean male = p.getAppearence() == null || p.getAppearence().isMale();
        return steps(say(TRUFITUS, male ? "It means 'friend', gracious sir." : "Gracious lady, it means friend."),
                say(TRUFITUS, "And friends come in peace. <br>I assume that you come in peace?"),
                menu("Select an Option", labels("Yes, of course I do.", "What does a warrior like me know about peace?"),
                        steps(say(TRUFITUS, "Well, that is good news, as I may have a proposition for you."),
                                menu("Select an Option", labels("A proposition, eh? Sounds interesting.", "I am sorry, but I am very busy."),
                                        join(lines("I hoped you would think so. My people are afraid to stay in the village.",
                                                "They have returned to the jungle and I need to commune with the gods to see what fate befalls us.",
                                                "You can help me by collecting some herbs that I need."), help(p)),
                                        busy())),
                        lines("When you grow weary of violence and seek a more enlightened path, please pay me a visit as I may have a proposition for you.",
                                "For now, I must attend to the plight of my people. Please excuse me.")));
    }
    private List<Step> whereIsEveryone(Player p) {
        return steps(say(TRUFITUS, "My people are afraid to stay in the village. They have returned to the jungle. I need to commune with the gods to see what fate befalls us."),
                say(TRUFITUS, "You may be able to help with this."),
                menu("Select an Option", labels("Me? How can I help?", "I am sorry, but I am very busy."),
                        join(steps(me("Me? How can I help?")), help(p)), busy()));
    }
    private static List<Step> busy() {
        return lines("Very well, then. May your journeys bring you much joy. Perhaps you will pass this way again, and then take up my proposal? But for now, fare thee well.");
    }
    private List<Step> help(Player p) {
        return join(lines("I need to make a special brew! A potion that helps me to commune with the gods. For this potion, I need very special herbs, that are only found in the deep jungle.",
                        "I can only guide you so far, as the herbs are not easy to find. With some luck, you will find each herb in turn and bring it to me.",
                        "I will then give you details of where to find the next herb. In return for this great favour, I will give you training in Herblore."),
                steps(accept(p, KEY, "Jungle Potion",
                        steps(me("It sounds like just the challenge for me. <br>And it would make a nice break from killing things!"),
                                say(TRUFITUS, "That is excellent, bwana!"), say(TRUFITUS, SNAKE_CLUE)),
                        steps(me("Hmm, sounds difficult.<br> I don't know if I am ready for the challenge."),
                                // [sic] "once day": the transcript's own wording.
                                say(TRUFITUS, "Very well, bwana. <br>Perhaps once day you will return to me, invigorated and ready to take up the challenge.")))));
    }

    // ---- the herbs ------------------------------------------------------------------------------------------------------------
    private Step herbMenu(Player p, NPC n, Herb h) {
        List<Step> clue = lines(h.clue);
        return menu("Select an Option", labels("Of course!", "What's the clue again?", "Farewell."),
                steps(act(() -> handIn(p, n, h))),
                h.clueReturnsToMenu ? join(clue, steps(act(() -> steps(herbMenu(p, n, h))))) : clue,
                steps(END));
    }

    /** "Of course!": the clean herb is handed over in one exchange with the next stage; a grimy or missing herb is refused. */
    private List<Step> handIn(Player p, NPC n, Herb h) {
        int from = stage(p);
        if (!valid(p) || from != h.asked && from != h.found) return steps(END);
        // Wiki: the rogue's purse must come from the cavern walls (a drop, a Mort'ton herb or a bought one is refused).
        boolean acceptable = h.asked != ROGUES_PURSE || from == h.found;
        if (acceptable && Native950QuestExchange.ordinaryHeld(p, h.clean, 1)) {
            boolean given = Native950QuestExchange.exchange(p, new Item[]{new Item(h.clean, 1)}, new Item[0], () -> word(p),
                    () -> Native950QuestReach.nearNpc(p, n) && at(p, from), () -> set(p, h.next, 0));
            if (!given) return steps(END);
            List<Step> out = join(steps(item(h.clean, "You give the " + h.name + " to Trufitus.")), lines(h.thanks));
            return h.next == HERBS_RETURNED ? join(out, finish(p, n)) : out;
        }
        if (p.getInventory().containsItem(h.grimy, 1)) return lines("I don't recognise that grimy herb, bwana.");
        List<Step> deceive = lines("Please don't try to deceive me. <br>I really need that " + h.name + " if I am to make this potion.");
        return h.deceiveReturnsToMenu ? join(deceive, steps(herbMenu(p, n, h))) : deceive;
    }

    /** All herbs returned: the lamp needs a free backpack space (wiki); without one the quest waits at stage 11. */
    private List<Step> finish(Player p, NPC n) {
        return steps(act(() -> {
            if (!at(p, HERBS_RETURNED)) return steps(END);
            if (p.getInventory().getFreeSlots() < 1) { p.sendMessage(NO_SPACE); return steps(END); }
            Native950QuestRewards.complete(p, this, HERBS_RETURNED, 0, REWARD, () -> Native950QuestReach.nearNpc(p, n));
            return steps(END);
        }));
    }

    private List<Step> postQuest(Player p, NPC n) {
        List<Step> after = lines("My greatest respects, bwana. <br>I have communed with my gods and the future looks good for my people.",
                "We are happy now that the gods are not angry with us.", "With some blessings, we will be safe here.",
                "You should deliver the good news to Bwana Timfraku, Chief of Tai Bwo Wannai. He lives in a raised hut not far from here.");
        if (!Native950QuestRewards.owed(p, this)) return after;
        return steps(act(() -> Native950QuestRewards.claim(p, this, REWARD, () -> Native950QuestReach.nearNpc(p, n)) ? after : steps(END)));
    }

    /** Transcript:Trufitus, "Any clean herb from Jungle Potion": 1-4 coins for his collection once the quest is done. */
    private List<Step> sell(Player p, NPC n, Herb h) {
        int coins = 1 + Utils.random(4);
        return steps(say(TRUFITUS, "Many thanks for the herb, bwana, but you've already given me one of these. I'll add it to my collection."),
                act(() -> {
                    if (Native950QuestExchange.exchange(p, new Item[]{new Item(h.clean, 1)}, new Item[]{new Item(COINS, coins)}, () -> word(p),
                            () -> Native950QuestReach.nearNpc(p, n) && finished(p), () -> { }))
                        p.sendMessage("Trufitus gives you " + (coins == 1 ? "a coin" : coins + " coins") + " for the " + h.name + ".");
                    return null;
                }));
    }

    // ---- objects ---------------------------------------------------------------------------------------------------------------
    @Override public boolean acceptsObject(Player p, WorldObject o, int option) {
        return o != null && option == 1 && (herbByObject(o.getId()) != null || o.getId() == CAVE_ROCKS || o.getId() == HAND_HOLDS);
    }
    @Override public void useObject(Player p, WorldObject o, int option) {
        if (option != 1 || !Native950QuestReach.beside(p, o)) return;
        Herb h = herbByObject(o.getId());
        if (h != null) search(p, o, h);
        else if (o.getId() == CAVE_ROCKS) caveEntrance(p, o);
        else if (o.getId() == HAND_HOLDS) { p.sendMessage("You climb the rocks to get back out."); p.useStairs(-1, SURFACE_EXIT, 0, 1); }
    }

    /**
     * Search: nothing before Trufitus asked for this herb; afterwards a grimy herb every time there is room (the first one
     * records the "found" stage). A picked cavern wall is a fungus pattern until it regrows.
     */
    private void search(Player p, WorldObject o, Herb h) {
        int from = stage(p), flags = flags(p);
        if (!legalRow(from, flags) || from < h.asked) { p.sendMessage(h.nothing); return; }
        p.sendMessage(h.searchLine);
        int next = from == h.asked ? h.found : from;
        boolean found = Native950QuestExchange.exchange(p, new Item[0], new Item[]{new Item(h.grimy, 1)}, () -> word(p),
                () -> Native950QuestReach.beside(p, o) && stage(p) == from && flags(p) == flags, () -> { if (next != from) set(p, next, 0); });
        if (found && h.object == FUNGUS_WALL)
            World.spawnTemporaryObjectWithReplacement(new WorldObject(FUNGUS_PATTERN, o.getType(), o.getRotation(), o.getX(), o.getY(), o.getPlane()), o, FUNGUS_REGROW_TICKS);
        String text = found ? "You find a grimy herb." : p.getInventory().getFreeSlots() == 0 ? "You find a herb, but have no place to store it in your inventory." : null;
        if (text != null) p.getDialogueManager().startDialogue(new Native950QuestScript(() -> steps(item(h.grimy, text)), () -> Native950QuestReach.ready(p)));
    }

    /** Transcript "Searching the rocks": the Pothole Dungeon entrance north of Tai Bwo Wannai. */
    private void caveEntrance(Player p, WorldObject rocks) {
        p.getDialogueManager().startDialogue(new Native950QuestScript(() -> steps(
                box("You search the rocks and find an entrance into some caves."),
                menu("Would you like to enter the caves?", labels("Yes, I'll enter the cave.", "No, thanks."),
                        steps(box("You decide to enter the caves. <br>You climb down several steep rock faces into the cavern below."),
                                perform(() -> {
                                    if (!Native950QuestReach.beside(p, rocks)) return;
                                    p.getDialogueManager().finishDialogue();
                                    p.useStairs(-1, DUNGEON_ARRIVAL, 0, 1);
                                })),
                        steps(box("You decide to stay where you are!")))),
                () -> Native950QuestReach.beside(p, rocks)));
    }

    // ---- items -----------------------------------------------------------------------------------------------------------------
    @Override public boolean handlesItem(Player p, int id, String option) { return "Clean".equalsIgnoreCase(option) && herbByGrimy(id) != null; }
    @Override public void useInventory(Player p, int slot, int id, String option) {
        Herb h = herbByGrimy(id);
        if (h == null || !"Clean".equalsIgnoreCase(option)) return;
        p.getActionManager().setAction(new Native950ProductionAction(cleaning(h), 1));
    }
    /**
     * The clean herb's own production record (verified in {@link #verifyMore}): Herblore level 3, 2.5 XP, one grimy herb in,
     * one clean herb out, through the shared production action (ActionManager, Native950Skilling exchange, Skills.addXp).
     * Its second requirement (type 62, id 25-29) is the client's script-7163 check of varp 2484, mirrored by the gate.
     */
    Native950Production.Recipe cleaning(Herb h) {
        return new Native950Production.Recipe(ItemDefinitions.getItemDefinitions(h.clean).getName(), Skills.HERBLORE, CLEAN_LEVEL, CLEAN_XP_TENTHS / 10.0,
                -1, 0, new Item[]{new Item(h.grimy, 1)}, new Item[]{new Item(h.clean, 1)})
                .withGate(pl -> publishedStage(pl) >= h.asked ? null : CLEAN_REFUSAL);
    }

    // ---- cache -----------------------------------------------------------------------------------------------------------------
    @Override protected void verifyMore(Native950QuestCatalog.Quest q) {
        if (varbit() || variable() != QUEST_VARP || started() != STARTED || completed() != COMPLETE || q.points != 1)
            throw new IllegalStateException("Jungle Potion var row changed");
        if (q.skills.isEmpty() || q.skills.get(0)[0] != Skills.HERBLORE || q.skills.get(0)[1] != 3 || !q.prerequisites.isEmpty())
            throw new IllegalStateException("Jungle Potion requirements changed");
        if (!"775 Herblore XP lamp".equals(q.text(7818))) throw new IllegalStateException("Jungle Potion reward text changed: " + q.text(7818));
        npc(TRUFITUS, "Trufitus", "Talk to", 1); npc(IMIAGO, "Imiago", "Talk to", 3);
        for (int id : new int[]{JOGRE, JOGRE_2, JOGRE_3}) { npc(id, "Jogre", "Attack", 2); if (NPCDefinitions.getNPCDefinitions(id).combatLevel != 57) throw new IllegalStateException("Jogre " + id + " level changed"); }
        NPCDefinitions multi = NPCDefinitions.getNPCDefinitions(IMIAGO_MULTI);
        if (multi.varId != QUEST_VARP || multi.varbitId != -1 || multi.transformTo == null || multi.transformTo.length != 15)
            throw new IllegalStateException("Multi-NPC 871 changed");
        for (int v = 0; v < 15; v++) if (multi.transformTo[v] != (v == 12 || v == 13 ? IMIAGO : -1)) throw new IllegalStateException("Multi-NPC 871 form " + v + " changed");
        for (int i = 0; i < VILLAGERS; i++) {                                                   // the villagers: 0 hidden, 1 first child, 2-7 second
            int id = VILLAGER_MULTI + 3 * i;
            NPCDefinitions v = NPCDefinitions.getNPCDefinitions(id);
            VarBitDefinitions bit = VarBitDefinitions.getClientVarpBitDefinitions(VILLAGER_VARBIT + i);
            if (v.varbitId != VILLAGER_VARBIT + i || v.varId != -1 || v.transformTo == null || v.transformTo.length != 9
                    || bit == null || bit.baseVar != VILLAGER_VARP || bit.startBit != 3 * i || bit.endBit != 3 * i + 2)
                throw new IllegalStateException("Villager multi-NPC " + id + " changed");
            for (int value = 0; value < 9; value++)
                if (v.transformTo[value] != (value == 0 || value == 8 ? -1 : villagerChild(i, value == 1 ? 1 : 2)))
                    throw new IllegalStateException("Villager multi-NPC " + id + " form " + value + " changed");
            npc(villagerChild(i, 1), VILLAGER_NAMES[i], "Talk to", 1); npc(villagerChild(i, 2), VILLAGER_NAMES[i], "Talk to", 1);
        }
        String[][] objects = {{"" + VINE, "Marshy jungle vine", "Search"}, {"" + PALM, "Palm tree", "Search"}, {"" + SCORCHED_EARTH, "Scorched earth", "Search"},
                {"" + ROCK, "Rock", "Search"}, {"" + FUNGUS_WALL, "Fungus covered Cavern wall", "Search"}, {"" + CAVE_ROCKS, "Rocks", "Search"}, {"" + HAND_HOLDS, "Hand holds", "Climb"},
                {"" + VINE_PICKED, "Marshy jungle vine", null}, {"" + PALM_PICKED, "Palm tree", null}, {"" + SCORCHED_EARTH_PICKED, "Scorched earth", null},
                {"" + ROCK_PICKED, "Rock", null}, {"" + FUNGUS_PATTERN, "Fungus pattern", null}};
        for (String[] row : objects) {
            ObjectDefinitions d = ObjectDefinitions.getObjectDefinitions(Integer.parseInt(row[0]));
            String first = d.options == null ? null : d.options[0];
            if (!row[1].equals(d.name) || (row[2] == null ? first != null : !row[2].equals(first)) || d.transforms != null)
                throw new IllegalStateException("Object " + row[0] + " changed: " + d.name + " " + first);
        }
        for (Herb h : HERBS) {
            ItemDefinitions grimy = ItemDefinitions.getItemDefinitions(h.grimy), clean = ItemDefinitions.getItemDefinitions(h.clean);
            if (!("Grimy " + h.name).equals(grimy.getName()) || grimy.inventoryOptions == null || !"Clean".equals(grimy.inventoryOptions[0]) || !("Clean " + h.name).equals(clean.getName()))
                throw new IllegalStateException("Herb " + h.grimy + "/" + h.clean + " changed");
            if (clean.getCSOpcode(2640, 0) != HERBLORE_CATEGORY || clean.getCSOpcode(2645, 0) != CLEAN_LEVEL || clean.getCSOpcode(2696, 0) != HERBLORE_CATEGORY
                    || clean.getCSOpcode(2697, 0) != CLEAN_XP_TENTHS || clean.getCSOpcode(2655, 0) != h.grimy || clean.getCSOpcode(2665, 0) != 1
                    || clean.getCSOpcode(2641, 0) != QUEST_REQUIREMENT_TYPE || clean.getCSOpcode(2646, 0) != h.requirement)
                throw new IllegalStateException("Cleaning record " + h.clean + " changed");
        }
        ItemDefinitions lamp = ItemDefinitions.getItemDefinitions(LAMP);
        if (!"Herblore XP lamp".equals(lamp.getName()) || !Native950QuestLamps.isRewardLamp(LAMP) || Native950QuestLamps.skill(LAMP) != Skills.HERBLORE
                || Native950QuestLamps.xp(LAMP) != LAMP_XP || Native950QuestLamps.minimumLevel(LAMP) != 3)
            throw new IllegalStateException("Herblore XP lamp 39920 changed");
    }
    private static void npc(int id, String name, String option, int slot) {
        NPCDefinitions d = NPCDefinitions.getNPCDefinitions(id);
        if (!name.equals(d.getName()) || d.menuOptions == null || !option.equals(d.menuOptions[slot - 1])) throw new IllegalStateException("NPC " + id + " changed: " + d.getName());
    }
}
