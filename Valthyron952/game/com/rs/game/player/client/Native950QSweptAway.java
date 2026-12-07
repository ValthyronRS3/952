package com.rs.game.player.client;

import com.rs.cache.loaders.ItemDefinitions;
import com.rs.cache.loaders.NPCDefinitions;
import com.rs.cache.loaders.ObjectDefinitions;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.game.player.content.Magic;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import static com.rs.game.player.client.Native950QuestScript.*;

/**
 * Swept Away (catalogue key 153, definition 20, varbit 9847: started 5, completed 50). RS3 wiki Quick guide and
 * Transcript:Swept Away, read 30 Oct 2026. Free to play, 2 quest points. The three witch enchantments may be done
 * in any order.
 *
 * <p><b>Stages</b> of varbit 9847:
 * <pre>
 *  5 STARTED    accepted; broom given; any subset of the three enchantments
 * 20 ENCHANTED  Aggie, Betty and Hetty have all enchanted the broom
 * 30 STIRRED    the cauldron has been stirred with the broom
 * 50 COMPLETE   bowl given; the broom is kept; ten goulash portions can be filled
 * </pre>
 * <b>Flags</b> (quest bits; {@link Native950QuestRewards#DELIVERED} stays the framework's bit 30):
 * AGGIE 1, BETTY 2, HETTY 4, MAYSA 8, NETTY 16, BABA 32, KARDIA 64.
 * Lifetime goulash portions taken from the cauldron (0-10) sit in bits 16-19. That count is the ten drinks' supply:
 * each Fill-bowl consumes one, and a destroyed bowl is not refunded.
 *
 * <p><b>Approximations.</b> Sand lines, the two cauldrons, both trapdoors, Betty's chest and Hetty's three crates are
 * not on the overworld map, so they are spawned. Swept lines and crate labels are per player (temporary attributes
 * {@code swept-sand} and {@code swept-gus}) and the shared objects do not change appearance. Pen occupants are the
 * same kind of attribute ({@code swept-pens}); the animal NPCs are not placed, because a shared NPC cannot show a
 * different animal to each player. Those attributes are not in the quest save: logging out restores the sand, the
 * pens and the crates, and login removes carried animals and unused labels. Enchantment flags, the newt, the wand,
 * the ointment and the broom persist with the character. The cauldron sits beside the caravan (3081/3082, 3299)
 * because 3084,3299 is inside the caravan's footprint. Hetty's trapdoor is at 2969,3201 because 2968,3202 is the
 * house wall. The sand clearing is the quiet ground at 2600,3163 (the suggested 2590,3160 band). Kardia is not in
 * the 950 spawn tables; she stands beside Koftik at the Underground Pass entrance (2444,9608). Lunar Diplomacy and
 * Underground Pass have no native module, so Baba Yaga and Kardia are gated on Magic level only (the catalogue
 * stage is still honoured when a module exists, or when that quest's stage is already at least started). Goulash
 * XP uses the boosted current level. Broom Teleport, after the quest, goes to Maggie; Advanced Sweeping (the four
 * extra witches) is the Magic XP, not a further teleport lock.
 */
final class Native950QSweptAway extends Native950QuestBase {
    static final int KEY = 153, DEFINITION = 20, QUEST_VARBIT = 9847;
    static final int STARTED = 5, ENCHANTED = 20, STIRRED = 30, COMPLETE = 50;

    static final int AGGIE = 1, BETTY = 2, HETTY = 4, MAYSA = 8, NETTY = 16, BABA = 32, KARDIA = 64;
    static final int ENCHANTS = AGGIE | BETTY | HETTY;
    static final int POST = MAYSA | NETTY | BABA | KARDIA;
    static final int PORTION_SHIFT = 16, PORTION_MASK = 0xF << PORTION_SHIFT, PORTION_CAP = 10;

    static final int MAGGIE = 8078, WENDY = 8201, TROGS = 8202, NORMAN = 8203, BABE = 8204;
    static final int AGGIE_TOWN = 922, AGGIE_CLEAR = 8207, BETTY_NPC = 583, LOTTIE = 8206, HETTY_NPC = 307, GUS = 8205;
    static final int BAT_NPC = 8208, RAT_NPC = 8209, LIZARD_NPC = 8210, BIRD_NPC = 8211, SPIDER_NPC = 8212, SNAIL_NPC = 8213;
    static final int MAYSA_NPC = 1871, NETTY_NPC = 1695, BABA_NPC = 4513, KARDIA_NPC = 992;

    static final int BROOM = 14057, GOULASH = 14058, UNGUENT = 14061, OINTMENT = 14062, NEWT = 14064;
    static final int NEWTS_LABEL = 14065, TOADS_LABEL = 14066, MIX_LABEL = 14067, WAND = 14068, SLATE = 14069;
    static final int REPTILE_ITEM = 14070, BIRD_ITEM = 14071, BAT_ITEM = 14072, SPIDER_ITEM = 14073, RAT_ITEM = 14074, SNAIL_ITEM = 14075;
    static final int BOWL = 1923;

    static final int STIR = 39234, FILL = 39236, BETTY_LADDER = 39273, BETTY_DOOR = 39274, BETTY_DOOR_OPEN = 39275;
    static final int CHEST = 39278, CHEST_OPEN = 39279;
    static final int BIRD_PEN_OBJ = 39281, BAT_PEN_OBJ = 39287, SNAIL_PEN_OBJ = 39292, SPIDER_PEN_OBJ = 39297;
    static final int REPTILE_PEN_OBJ = 39303, RAT_PEN_OBJ = 39309, HOLD_PEN_OBJ = 39314;
    static final int[] PEN_BORDERS = {39280, 39286, 39291, 39296, 39302, 39308, 39313};
    static final int HETTY_LADDER = 39329, HETTY_DOOR = 39330, HETTY_DOOR_OPEN = 39331;
    static final int CRATE_TOADS = 39334, CRATE_NEWTS = 39335, CRATE_MIX = 39336;
    static final int RELABEL_NEWTS = 39337, RELABEL_TOADS = 39338, RELABEL_MIX = 39339;
    static final int RELABEL_NEWTS_B = 39340, RELABEL_TOADS_B = 39341, RELABEL_MIX_B = 39342;

    static final int MAYSA_LEVEL = 33, NETTY_LEVEL = 53, BABA_LEVEL = 73, KARDIA_LEVEL = 93;
    static final int MAYSA_XP = 1997, NETTY_XP = 7139, BABA_XP = 10338, KARDIA_XP = 14979;

    static final WorldTile MAGGIE_TILE = new WorldTile(3082, 3298, 0), WENDY_TILE = new WorldTile(3082, 3298, 0);
    static final WorldTile TROGS_TILE = new WorldTile(3075, 3299, 0), NORMAN_TILE = new WorldTile(3085, 3301, 0), BABE_TILE = new WorldTile(3087, 3302, 0);
    static final WorldTile AGGIE_TILE = new WorldTile(3085, 3260, 0), BETTY_TILE = new WorldTile(3012, 3259, 0), HETTY_TILE = new WorldTile(2968, 3206, 0);
    static final WorldTile MAYSA_TILE = new WorldTile(3344, 2989, 0), NETTY_TILE = new WorldTile(3463, 3558, 0);
    static final WorldTile BABA_TILE = new WorldTile(2083, 3931, 0), KARDIA_TILE = new WorldTile(2444, 9608, 0);
    /** Beside the caravan. 3084,3299 is inside the caravan footprint, so the cauldrons stand on the free tiles west of it. */
    static final WorldTile STIR_TILE = new WorldTile(3081, 3299, 0), FILL_TILE = new WorldTile(3082, 3299, 0);
    static final WorldTile MAGGIE_RETURN = new WorldTile(3082, 3295, 0), DRAYNOR_RETURN = new WorldTile(3086, 3259, 0);
    static final WorldTile BETTY_DOOR_TILE = new WorldTile(3016, 3257, 0), BETTY_DOWN = new WorldTile(3221, 4522, 0), BETTY_UP = new WorldTile(3013, 3258, 0);
    static final WorldTile BETTY_LADDER_TILE = new WorldTile(3220, 4522, 0), CHEST_TILE = new WorldTile(3222, 4523, 0), LOTTIE_TILE = new WorldTile(3221, 4524, 0);
    /** 2968,3202 is the house wall. The trapdoor is the free tile just south of it. */
    static final WorldTile HETTY_DOOR_TILE = new WorldTile(2969, 3201, 0), HETTY_DOWN = new WorldTile(3166, 4515, 0), HETTY_UP = new WorldTile(2969, 3200, 0);
    static final WorldTile HETTY_LADDER_TILE = new WorldTile(3165, 4514, 0), GUS_TILE = new WorldTile(3167, 4516, 0);
    static final WorldTile CRATE_WEST = new WorldTile(3168, 4518, 0), CRATE_MID = new WorldTile(3170, 4518, 0), CRATE_EAST = new WorldTile(3172, 4518, 0);
    /** Quiet ground north-east of Yanille. The pattern's sixteen lines are indexed in {@link Native950QSweptAwayAggie}. */
    static final WorldTile CLEARING = new WorldTile(2600, 3163, 0), CLEARING_STAND = new WorldTile(2600, 3167, 0), AGGIE_CLEAR_TILE = new WorldTile(2600, 3168, 0);

    static final String SAND = "swept-sand", PENS = "swept-pens", CARRY = "swept-carry", CARRY_FROM = "swept-from", GUS_STATE = "swept-gus", OINTMENT_GIVEN = "swept-ointment";

    static final Native950QuestRewards.Reward REWARD = Native950QuestRewards.Reward.of(new Item(BOWL, 1));

    private static final int[] ORTHO = {0, 1, 1, 0, 0, -1, -1, 0};
    private static final List<Native950QuestSpawns.Spawn> SPAWNS;
    static {
        List<Native950QuestSpawns.Spawn> rows = new ArrayList<Native950QuestSpawns.Spawn>();
        rows.add(Native950QuestSpawns.at(LOTTIE, LOTTIE_TILE.getX(), LOTTIE_TILE.getY(), 0));
        rows.add(Native950QuestSpawns.at(GUS, GUS_TILE.getX(), GUS_TILE.getY(), 0));
        rows.add(Native950QuestSpawns.at(AGGIE_CLEAR, AGGIE_CLEAR_TILE.getX(), AGGIE_CLEAR_TILE.getY(), 0)
                .shownTo((v, n) -> v != null && v.getPlane() == 0 && v.withinDistance(CLEARING, 24)));
        rows.add(Native950QuestSpawns.at(KARDIA_NPC, KARDIA_TILE.getX(), KARDIA_TILE.getY(), 0));
        SPAWNS = Collections.unmodifiableList(rows);
    }

    final Native950QSweptAwayDialogue talk = new Native950QSweptAwayDialogue(this);

    Native950QSweptAway() { super(KEY, DEFINITION, "Swept Away"); }

    static Native950QSweptAway module() {
        Object m = Native950QuestRegistry.implementation(KEY);
        return m instanceof Native950QSweptAway ? (Native950QSweptAway) m : null;
    }

    static int portions(int flags) { return (flags & PORTION_MASK) >>> PORTION_SHIFT; }
    static int withPortions(int flags, int count) { return (flags & ~PORTION_MASK) | ((count & 15) << PORTION_SHIFT); }

    // ================================================================= state
    @Override protected boolean legal(int stage, int flags) {
        if (portions(flags) > PORTION_CAP) return false;
        if (stage == 0) return flags == 0;
        if (stage == STARTED) return (flags & ~ENCHANTS) == 0;
        if (stage == ENCHANTED || stage == STIRRED) return flags == ENCHANTS;
        if (stage == COMPLETE) {
            int rest = flags & ~PORTION_MASK;
            return (rest & ENCHANTS) == ENCHANTS && (rest & ~(ENCHANTS | POST)) == 0;
        }
        return false;
    }

    @Override protected List<String> journal(Player p, int stage, int flags) {
        Native950QuestCatalog.Quest q = Native950QuestCatalog.get(KEY);
        if (stage == 0) return Arrays.asList(q.text(7814));
        if (stage >= COMPLETE) {
            List<String> done = new ArrayList<String>();
            done.add("<col=ffcc66>QUEST COMPLETE!</col>");
            if (Native950QuestRewards.owed(p, this)) done.add(owedLine(p));
            done.add("Goulash portions taken: " + portions(flags) + "/" + PORTION_CAP + ".");
            return done;
        }
        List<String> lines = new ArrayList<String>();
        switch (stage) {
            case STARTED:
                lines.add("Maggie wants Hetty, Betty and Aggie to enchant her broom. Any order is fine.");
                if ((flags & AGGIE) == 0) lines.add("Aggie in Draynor still needs to enchant it (a sand pattern).");
                if ((flags & BETTY) == 0) lines.add("Betty in Port Sarim still needs her wand from the menagerie.");
                if ((flags & HETTY) == 0) lines.add("Hetty in Rimmington still needs a newt, then her ointment on the broom.");
                if (!broomReady(p) && !Native950QuestExchange.owns(p, BROOM)) lines.add("I need Maggie's broom. She or Wendy can replace it.");
                break;
            case ENCHANTED:
                lines.add("All three witches have enchanted the broom. I should stir Maggie's cauldron with it.");
                break;
            case STIRRED:
                lines.add("I stirred the cauldron. Maggie should have the goulash ready.");
                break;
            default:
                break;
        }
        return lines;
    }

    @Override protected String owedLine(Player p) { return "Make room in your backpack, then take the bowl from Maggie."; }
    @Override public int[] completedState() { return new int[]{COMPLETE, ENCHANTS | Native950QuestRewards.DELIVERED}; }
    @Override public WorldTile devTile() { return new WorldTile(MAGGIE_TILE); }
    @Override public List<Native950QuestSpawns.Spawn> spawns() { return SPAWNS; }

    /** Lunar Diplomacy / Underground Pass are not native modules: Magic level is then the only gate. */
    static boolean partialQuest(Player p, String title) {
        String want = title.toLowerCase();
        for (Native950QuestCatalog.Quest quest : Native950QuestCatalog.all()) {
            if (quest.name == null || !quest.name.toLowerCase().contains(want)) continue;
            if (!Native950QuestRegistry.implemented(quest.key)) return true;
            if (quest.varps.isEmpty() && quest.varbits.isEmpty()) return true;
            int started = quest.varps.isEmpty() ? quest.varbits.get(0)[1] : quest.varps.get(0)[1];
            return Native950QuestProgress.stage(p, quest.key) >= started;
        }
        return true;
    }

    // ================================================================= verify
    @Override protected void verifyMore(Native950QuestCatalog.Quest q) {
        if (!varbit() || variable() != QUEST_VARBIT || started() != STARTED || completed() != COMPLETE)
            throw new IllegalStateException("Swept Away state var changed");
        if (q.members || q.points != 2 || !q.skills.isEmpty() || !q.prerequisites.isEmpty())
            throw new IllegalStateException("Swept Away requirements changed");
        if (!"Access to 10 portions of XP-giving goulash".equals(q.text(7818)))
            throw new IllegalStateException("Swept Away reward text 7818 changed: " + q.text(7818));
        if (!"Broomstick".equals(q.text(7823)))
            throw new IllegalStateException("Swept Away reward text 7823 changed: " + q.text(7823));
        npc(MAGGIE, "Maggie"); npc(WENDY, "Wendy"); npc(TROGS, "Trogs"); npc(NORMAN, "Norman"); npc(BABE, "Babe");
        npc(AGGIE_TOWN, "Aggie"); npc(AGGIE_CLEAR, "Aggie"); npc(BETTY_NPC, "Betty"); npc(LOTTIE, "Lottie");
        npc(HETTY_NPC, "Hetty"); npc(GUS, "Gus");
        npcName(BAT_NPC, "Bat"); npcName(RAT_NPC, "Rat"); npcName(LIZARD_NPC, "Lizard");
        npcName(BIRD_NPC, "Blackbird"); npcName(SPIDER_NPC, "Spider"); npcName(SNAIL_NPC, "Snail");
        npc(MAYSA_NPC, "Maysa the Hag"); npc(NETTY_NPC, "Netty"); npc(BABA_NPC, "Baba Yaga"); npc(KARDIA_NPC, "Kardia");
        pinItem(BROOM, "Broomstick", "Sweep", "Wield", "Teleport", "Destroy");
        pinItem(GOULASH, "Goulash", "Drink", "Destroy");
        pinItem(UNGUENT, "Magic unguent", "Empty", "Destroy");
        pinItem(OINTMENT, "Broom ointment", "Empty", "Destroy");
        pinItem(NEWT, "Newt", "Destroy");
        pinItem(NEWTS_LABEL, "Newt label", "Destroy");
        pinItem(TOADS_LABEL, "Toad label", "Destroy");
        pinItem(MIX_LABEL, "Newts and toads label", "Destroy");
        pinItem(WAND, "Betty's wand", "Destroy");
        pinItem(SLATE, "Magic slate", "View", "Destroy");
        pinItem(REPTILE_ITEM, "Reptile", "Destroy");
        pinItem(BIRD_ITEM, "Blackbird", "Destroy");
        pinItem(BAT_ITEM, "Bat", "Destroy");
        pinItem(SPIDER_ITEM, "Spider", "Destroy");
        pinItem(RAT_ITEM, "Rat", "Destroy");
        pinItem(SNAIL_ITEM, "Snail", "Destroy");
        ItemDefinitions bowl = ItemDefinitions.getItemDefinitions(BOWL);
        if (!"Bowl".equals(bowl.getName())) throw new IllegalStateException("Bowl 1923 changed: " + bowl.getName());
        pinObject(STIR, "Maggie's cauldron", "Stir");
        pinObject(FILL, "Maggie's cauldron", "Fill-bowl");
        pinObject(BETTY_LADDER, "Ladder", "Climb-up");
        pinObject(BETTY_DOOR, "Trapdoor", "Open");
        pinObject(BETTY_DOOR_OPEN, "Trapdoor", "Climb-down");
        ObjectDefinitions openDoor = ObjectDefinitions.getObjectDefinitions(BETTY_DOOR_OPEN);
        if (openDoor.options == null || openDoor.options.length < 2 || !"Close".equals(openDoor.options[1]))
            throw new IllegalStateException("Betty trapdoor Close changed");
        pinObject(CHEST, "Chest", "Open");
        pinObject(CHEST_OPEN, "Chest", "Close");
        ObjectDefinitions openChest = ObjectDefinitions.getObjectDefinitions(CHEST_OPEN);
        if (openChest.options == null || openChest.options.length < 2 || !"Search".equals(openChest.options[1]))
            throw new IllegalStateException("Chest Search changed");
        pinObject(BIRD_PEN_OBJ, "Blackbird pen", "Move-creature");
        pinObject(BAT_PEN_OBJ, "Bat pen", "Move-creature");
        pinObject(SNAIL_PEN_OBJ, "Snail pen", "Move-creature");
        pinObject(SPIDER_PEN_OBJ, "Spider pen", "Move-creature");
        pinObject(REPTILE_PEN_OBJ, "Reptile pen", "Move-creature");
        pinObject(RAT_PEN_OBJ, "Rat pen", "Move-creature");
        pinObject(HOLD_PEN_OBJ, "Holding pen", "Move-creature");
        for (int border : PEN_BORDERS) pinObject(border, "null", "Move-creature");
        pinObject(HETTY_LADDER, "Ladder", "Climb-up");
        pinObject(HETTY_DOOR, "Trapdoor", "Open");
        pinObject(HETTY_DOOR_OPEN, "Trapdoor", "Climb-down");
        ObjectDefinitions hettyOpen = ObjectDefinitions.getObjectDefinitions(HETTY_DOOR_OPEN);
        if (hettyOpen.options == null || hettyOpen.options.length < 2 || !"Close".equals(hettyOpen.options[1]))
            throw new IllegalStateException("Hetty trapdoor Close changed");
        pinObject(CRATE_TOADS, "Wrongly labelled crate (toads)", "Extract-creature");
        pinObject(CRATE_NEWTS, "Wrongly labelled crate (newts)", "Extract-creature");
        pinObject(CRATE_MIX, "Wrongly labelled crate (newts and toads)", "Extract-creature");
        pinObject(RELABEL_NEWTS, "Relabelled crate (newts)", "Extract-creature");
        pinObject(RELABEL_TOADS, "Relabelled crate (toads)", "Extract-creature");
        pinObject(RELABEL_MIX, "Relabelled crate (newts and toads)", "Extract-creature");
        pinObject(RELABEL_NEWTS_B, "Relabelled crate (newts)", "Extract-creature");
        pinObject(RELABEL_TOADS_B, "Relabelled crate (toads)", "Extract-creature");
        pinObject(RELABEL_MIX_B, "Relabelled crate (newts and toads)", "Extract-creature");
        for (int line : Native950QSweptAwayAggie.LINE_IDS) pinObject(line, "Line", "Sweep-away");
    }

    private static void npc(int id, String name) {
        NPCDefinitions d = NPCDefinitions.getNPCDefinitions(id);
        if (!name.equals(d.name) || d.menuOptions == null || !"Talk to".equals(d.menuOptions[0]))
            throw new IllegalStateException("NPC " + id + " changed: " + d.name);
    }
    private static void npcName(int id, String name) {
        NPCDefinitions d = NPCDefinitions.getNPCDefinitions(id);
        if (!name.equals(d.name)) throw new IllegalStateException("NPC " + id + " changed: " + d.name);
    }
    private static void pinItem(int id, String name, String... options) {
        ItemDefinitions d = ItemDefinitions.getItemDefinitions(id);
        if (!name.equals(d.getName())) throw new IllegalStateException("Item " + id + " name: " + d.getName());
        for (String opt : options) if (!d.containsOption(opt))
            throw new IllegalStateException("Item " + id + " missing " + opt + ": " + Arrays.toString(d.inventoryOptions));
    }
    private static void pinObject(int id, String name, String opt) {
        ObjectDefinitions d = ObjectDefinitions.getObjectDefinitions(id);
        String actual = d == null || d.name == null ? "null" : d.name;
        if (!name.equals(actual)) throw new IllegalStateException("Object " + id + " name: " + actual);
        boolean found = false;
        if (d != null && d.options != null) for (String o : d.options) if (opt.equals(o)) found = true;
        if (!found) throw new IllegalStateException("Object " + id + " missing " + opt + ": " + (d == null ? "?" : Arrays.toString(d.options)));
    }

    // ================================================================= ids
    @Override public int[] npcIds() {
        return new int[]{MAGGIE, WENDY, TROGS, NORMAN, BABE, AGGIE_TOWN, AGGIE_CLEAR, BETTY_NPC, LOTTIE, HETTY_NPC, GUS,
                MAYSA_NPC, NETTY_NPC, BABA_NPC, KARDIA_NPC};
    }
    @Override public int[] objectIds() { return objectIdList(Native950QSweptAwayAggie.LINE_IDS); }
    private static int[] objectIdList(int[] lines) {
        int[] base = {STIR, FILL, BETTY_LADDER, BETTY_DOOR, BETTY_DOOR_OPEN, CHEST, CHEST_OPEN,
                BIRD_PEN_OBJ, BAT_PEN_OBJ, SNAIL_PEN_OBJ, SPIDER_PEN_OBJ, REPTILE_PEN_OBJ, RAT_PEN_OBJ, HOLD_PEN_OBJ,
                HETTY_LADDER, HETTY_DOOR, HETTY_DOOR_OPEN, CRATE_TOADS, CRATE_NEWTS, CRATE_MIX};
        int[] ids = new int[base.length + PEN_BORDERS.length + lines.length];
        int n = 0;
        for (int id : base) ids[n++] = id;
        for (int id : PEN_BORDERS) ids[n++] = id;
        for (int id : lines) ids[n++] = id;
        return ids;
    }
    @Override public int[] itemIds() {
        return new int[]{BROOM, GOULASH, UNGUENT, OINTMENT, NEWT, NEWTS_LABEL, TOADS_LABEL, MIX_LABEL, WAND, SLATE,
                REPTILE_ITEM, BIRD_ITEM, BAT_ITEM, SPIDER_ITEM, RAT_ITEM, SNAIL_ITEM};
    }

    static boolean atTile(NPC n, int id, WorldTile tile) { return n != null && n.getId() == id && n.withinDistance(tile, 12); }
    static boolean maggie(NPC n) { return atTile(n, MAGGIE, MAGGIE_TILE); }
    static boolean wendy(NPC n) { return atTile(n, WENDY, WENDY_TILE); }
    static boolean trogs(NPC n) { return atTile(n, TROGS, TROGS_TILE); }
    static boolean norman(NPC n) { return atTile(n, NORMAN, NORMAN_TILE); }
    static boolean babe(NPC n) { return atTile(n, BABE, BABE_TILE); }
    static boolean aggieTown(NPC n) { return atTile(n, AGGIE_TOWN, AGGIE_TILE); }
    static boolean aggieClear(NPC n) { return atTile(n, AGGIE_CLEAR, AGGIE_CLEAR_TILE); }
    static boolean betty(NPC n) { return atTile(n, BETTY_NPC, BETTY_TILE); }
    static boolean lottie(NPC n) { return atTile(n, LOTTIE, LOTTIE_TILE); }
    static boolean hetty(NPC n) { return atTile(n, HETTY_NPC, HETTY_TILE); }
    static boolean gus(NPC n) { return atTile(n, GUS, GUS_TILE); }
    static boolean maysa(NPC n) { return atTile(n, MAYSA_NPC, MAYSA_TILE); }
    static boolean netty(NPC n) { return atTile(n, NETTY_NPC, NETTY_TILE); }
    static boolean baba(NPC n) { return atTile(n, BABA_NPC, BABA_TILE); }
    static boolean kardia(NPC n) { return atTile(n, KARDIA_NPC, KARDIA_TILE); }
    static boolean postWitch(NPC n) { return maysa(n) || netty(n) || baba(n) || kardia(n); }

    static boolean broomReady(Player p) {
        return p.getEquipment().getWeaponId() == BROOM || Native950QuestExchange.ordinaryHeld(p, BROOM, 1);
    }
    static boolean inClearing(Player p) { return p != null && p.getPlane() == 0 && p.withinDistance(CLEARING, 18); }

    // ================================================================= NPCs
    @Override public String topic(Player p, NPC n) {
        if (aggieTown(n) || betty(n) || hetty(n)) return valid(p) && stage(p) > 0 ? "Swept Away" : null;
        if (postWitch(n)) return valid(p) && stage(p) >= COMPLETE ? "Swept Away" : null;
        return null;
    }

    @Override public boolean handlesNpc(Player p, NPC n, int option) {
        if (n == null || p == null || option != 1 || !"Talk to".equalsIgnoreCase(n.getNative950MenuOption(option))) return false;
        if (maggie(n) || wendy(n) || trogs(n) || norman(n) || babe(n) || lottie(n) || gus(n) || aggieClear(n)) return true;
        if (aggieTown(n) || betty(n) || hetty(n)) return valid(p) && stage(p) > 0;
        return postWitch(n) && valid(p) && stage(p) >= COMPLETE;
    }

    @Override public void interactNpc(Player p, NPC n, int option) {
        if (!handlesNpc(p, n, option) || !Native950QuestReach.nearNpc(p, n)) return;
        verifyCacheBindings();
        Native950FaceLock.lock(p, n);
        if (maggie(n)) talk.maggie(p, n);
        else if (wendy(n)) talk.wendy(p, n);
        else if (trogs(n)) talk.trogs(p, n);
        else if (norman(n)) talk.norman(p, n);
        else if (babe(n)) talk.babe(p, n);
        else if (aggieTown(n)) talk.aggieTown(p, n);
        else if (aggieClear(n)) talk.aggieClear(p, n);
        else if (betty(n)) talk.betty(p, n);
        else if (lottie(n)) talk.lottie(p, n);
        else if (hetty(n)) talk.hetty(p, n);
        else if (gus(n)) talk.gus(p, n);
        else if (postWitch(n)) talk.witch(p, n);
    }

    @Override public boolean acceptsItemOnNpc(Player p, NPC n, int itemId) {
        if (n == null || p == null || !valid(p) || stage(p) < STARTED) return false;
        if ((aggieTown(n) || aggieClear(n)) && itemId == BROOM) return true;
        if (betty(n) && itemId == WAND) return stage(p) == STARTED && (questFlags(p) & BETTY) == 0;
        if (hetty(n) && itemId == NEWT) return stage(p) == STARTED && (questFlags(p) & HETTY) == 0;
        return false;
    }

    @Override public void useItemOnNpc(Player p, NPC n, int slot, int itemId) {
        if (!acceptsItemOnNpc(p, n, itemId) || !Native950QuestReach.nearNpc(p, n)) return;
        verifyCacheBindings();
        if (itemId == BROOM) talk.broomOnAggie(p, n);
        else if (itemId == WAND) talk.betty(p, n);
        else if (itemId == NEWT) talk.hetty(p, n);
    }

    // ================================================================= objects
    @Override public boolean acceptsObject(Player p, WorldObject o, int option) {
        if (o == null || p == null || option < 1 || option > 5) return false;
        int id = o.getId();
        if (id == STIR && option == 1 && o.matches(STIR_TILE)) return true;
        if (id == FILL && option == 1 && o.matches(FILL_TILE)) return true;
        // Purple Cat owns Betty's basement while that miniquest is mid-run.
        boolean purpleBetty = Native950QPurpleCat.bettyActive(p);
        if ((id == BETTY_DOOR || id == BETTY_DOOR_OPEN) && o.matches(BETTY_DOOR_TILE))
            return !purpleBetty && (option == 1 || (id == BETTY_DOOR_OPEN && option == 2));
        if (id == BETTY_LADDER && option == 1 && o.matches(BETTY_LADDER_TILE)) return !purpleBetty;
        if ((id == CHEST || id == CHEST_OPEN) && o.matches(CHEST_TILE))
            return !purpleBetty && (option == 1 || (id == CHEST_OPEN && option == 2));
        if (id == HETTY_LADDER && option == 1 && o.matches(HETTY_LADDER_TILE)) return true;
        if ((id == HETTY_DOOR || id == HETTY_DOOR_OPEN) && o.matches(HETTY_DOOR_TILE)) return option == 1 || (id == HETTY_DOOR_OPEN && option == 2);
        if ((id == CRATE_TOADS || id == CRATE_NEWTS || id == CRATE_MIX) && option == 1 && Native950QSweptAwayGus.crateIndex(o) >= 0) return true;
        if (Native950QSweptAwayAggie.lineIndex(o) >= 0 && option == 1) return true;
        return !purpleBetty && Native950QSweptAwayBetty.penAt(o) >= 0 && option == 1;
    }

    @Override public WorldTile approach(Player p, WorldObject o, int option) {
        if (o == null || p == null) return null;
        if (World.isFloorFree(o.getPlane(), o.getX(), o.getY(), 1)) return null;
        WorldTile best = null;
        int bestD = Integer.MAX_VALUE;
        for (int i = 0; i < ORTHO.length; i += 2) {
            int x = o.getX() + ORTHO[i], y = o.getY() + ORTHO[i + 1];
            if (!World.isFloorFree(o.getPlane(), x, y, 1)) continue;
            int d = Math.abs(p.getX() - x) + Math.abs(p.getY() - y);
            if (d < bestD) { bestD = d; best = new WorldTile(x, y, o.getPlane()); }
        }
        return best;
    }

    @Override public void useObject(Player p, WorldObject o, int option) {
        if (!acceptsObject(p, o, option) || !Native950QuestReach.ready(p) || p.getPlane() != o.getPlane() || !p.withinDistance(o, 2)) return;
        verifyCacheBindings();
        int id = o.getId();
        if (id == STIR) { stir(p); return; }
        if (id == FILL) { Native950QSweptAwayGoulash.fill(this, p, -1); return; }
        if (id == BETTY_DOOR) { swap(o, BETTY_DOOR_OPEN); p.sendMessage("You open the trapdoor."); return; }
        if (id == BETTY_DOOR_OPEN && option == 2) { swap(o, BETTY_DOOR); p.sendMessage("You close the trapdoor."); return; }
        if (id == BETTY_DOOR_OPEN) { descend(p, BETTY_DOWN, "You climb down into Betty's basement."); return; }
        if (id == BETTY_LADDER) { descend(p, BETTY_UP, "You climb back up into Betty's shop."); return; }
        if (id == HETTY_DOOR) { swap(o, HETTY_DOOR_OPEN); p.sendMessage("You open the trapdoor."); return; }
        if (id == HETTY_DOOR_OPEN && option == 2) { swap(o, HETTY_DOOR); p.sendMessage("You close the trapdoor."); return; }
        if (id == HETTY_DOOR_OPEN) { descend(p, HETTY_DOWN, "You climb down into Hetty's cellar."); return; }
        if (id == HETTY_LADDER) { descend(p, HETTY_UP, "You climb back up behind Hetty's house."); return; }
        if (id == CHEST) { Native950QSweptAwayBetty.openChest(this, p, o); return; }
        if (id == CHEST_OPEN && option == 2) { Native950QSweptAwayBetty.searchChest(this, p); return; }
        if (id == CHEST_OPEN) { swap(o, CHEST); p.sendMessage("You close the chest."); return; }
        int crate = Native950QSweptAwayGus.crateIndex(o);
        if (crate >= 0) { Native950QSweptAwayGus.extract(this, p, crate); return; }
        int line = Native950QSweptAwayAggie.lineIndex(o);
        if (line >= 0) { Native950QSweptAwayAggie.sweep(this, p, line); return; }
        int pen = Native950QSweptAwayBetty.penAt(o);
        if (pen >= 0) Native950QSweptAwayBetty.move(this, p, pen);
    }

    @Override public boolean acceptsItemOnObject(Player p, WorldObject o, int itemId) {
        if (o == null || p == null) return false;
        if (o.getId() == STIR && o.matches(STIR_TILE) && itemId == BROOM) return true;
        if (o.getId() == FILL && o.matches(FILL_TILE) && itemId == BOWL) return true;
        return Native950QSweptAwayGus.crateIndex(o) >= 0 && Native950QSweptAwayGus.isLabel(itemId);
    }

    @Override public void useItemOnObject(Player p, WorldObject o, int slot, int itemId) {
        if (!acceptsItemOnObject(p, o, itemId) || !Native950QuestReach.ready(p) || !p.withinDistance(o, 2)) return;
        verifyCacheBindings();
        if (o.getId() == STIR) { stir(p); return; }
        if (o.getId() == FILL) { Native950QSweptAwayGoulash.fill(this, p, slot); return; }
        Native950QSweptAwayGus.label(this, p, Native950QSweptAwayGus.crateIndex(o), itemId);
    }

    // ================================================================= items
    @Override public boolean handlesPair(Player p, int a, int b) {
        return a == OINTMENT && b == BROOM || a == BROOM && b == OINTMENT;
    }

    @Override public boolean combine(Player p, int slotA, int idA, int slotB, int idB) {
        if (!handlesPair(p, idA, idB) || !Native950QuestReach.ready(p)) return false;
        verifyCacheBindings();
        int ointmentSlot = idA == OINTMENT ? slotA : slotB;
        return applyOintment(p, ointmentSlot);
    }

    @Override public boolean handlesItem(Player p, int id, String option) {
        if (id == BROOM && ("Sweep".equalsIgnoreCase(option) || "Teleport".equalsIgnoreCase(option))) return true;
        if (id == GOULASH && "Drink".equalsIgnoreCase(option)) return true;
        // Purple Cat owns the slate view while its Betty basement puzzle is active.
        if (id == SLATE && "View".equalsIgnoreCase(option)) return !Native950QPurpleCat.bettyActive(p);
        return (id == UNGUENT || id == OINTMENT) && "Empty".equalsIgnoreCase(option);
    }

    @Override public boolean handlesWorn(Player p, int slot, int id, String option) {
        return id == BROOM && ("Sweep".equalsIgnoreCase(option) || "Teleport".equalsIgnoreCase(option));
    }

    @Override public void useWorn(Player p, int slot, int id, String option) {
        if (!handlesWorn(p, slot, id, option) || !Native950QuestReach.ready(p)) return;
        verifyCacheBindings();
        if (p.getEquipment().getItem(slot) == null || p.getEquipment().getItem(slot).getId() != BROOM) return;
        if ("Sweep".equalsIgnoreCase(option)) Native950QSweptAwayAggie.sweepNearest(this, p);
        else teleportBroom(p);
    }

    @Override public void useInventory(Player p, int slot, int id, String option) {
        if (!handlesItem(p, id, option) || !Native950QuestReach.ready(p)) return;
        verifyCacheBindings();
        Item item = p.getInventory().getItem(slot);
        if (item == null || item.getId() != id) return;
        if (id == BROOM && "Sweep".equalsIgnoreCase(option)) { Native950QSweptAwayAggie.sweepNearest(this, p); return; }
        if (id == BROOM) { teleportBroom(p); return; }
        if (id == GOULASH) { Native950QSweptAwayGoulash.drink(this, p, slot); return; }
        if (id == SLATE) { talk.slate(p); return; }
        emptyVial(p, slot, id);
    }

    @Override public void onLogin(Player p) {
        if (p == null || !valid(p) || stage(p) < STARTED) return;
        if ((questFlags(p) & BETTY) == 0) Native950QSweptAwayBetty.stripCarried(p);
        if ((questFlags(p) & HETTY) == 0 && !Native950QuestExchange.owns(p, NEWT) && !Native950QuestExchange.owns(p, OINTMENT))
            Native950QSweptAwayGus.stripLabels(p);
        int s = stage(p);
        if (s >= STARTED && s < COMPLETE) refreshGuide(p);
    }

    @Override public void onLogout(Player p) { Native950QuestGuide.clearIfOwned(p, KEY); }

    @Override protected Native950QuestGuide.Target guideTarget(Player p) {
        int s = stage(p), f = questFlags(p);
        if (s == STARTED) {
            if (!broomReady(p) && !Native950QuestExchange.owns(p, BROOM))
                return Native950QuestGuide.Target.npc(MAGGIE_TILE, "Get Maggie's broom from Maggie or Wendy.", MAGGIE, WENDY);
            if ((f & AGGIE) == 0)
                return Native950QuestGuide.Target.npc(AGGIE_TILE, "Have Aggie enchant the broom (sand pattern).", AGGIE_TOWN, AGGIE_CLEAR);
            if ((f & BETTY) == 0)
                return Native950QuestGuide.Target.npc(BETTY_TILE, "Get Betty's wand from her Port Sarim menagerie.", BETTY_NPC);
            if ((f & HETTY) == 0)
                return Native950QuestGuide.Target.npc(HETTY_TILE, "Bring Hetty a newt, then apply her ointment to the broom.", HETTY_NPC);
            return Native950QuestGuide.Target.npc(MAGGIE_TILE, "Return to Maggie once all three witches have enchanted the broom.", MAGGIE);
        }
        if (s == ENCHANTED)
            return Native950QuestGuide.Target.object(STIR_TILE, STIR, "Stir Maggie's cauldron with the enchanted broom.");
        if (s == STIRRED)
            return Native950QuestGuide.Target.npc(MAGGIE_TILE, "Talk to Maggie - the goulash should be ready.", MAGGIE);
        return null;
    }

    @Override public void worldTick() { ensureWorld(); }
    @Override public int populateRegion(int region) { return ensureRegion(region); }

    // ================================================================= actions
    /** One post-quest broom enchantment. {@code partialTitle} is ignored when that quest has no native module. */
    boolean enchantPost(Player p, int bit, int level, int xp, String partialTitle) {
        if (!at(p, COMPLETE) || (flags(p) & bit) != 0 || p.isXpLocked()) return false;
        if (p.getEquipment().getWeaponId() != BROOM || p.getSkills().getLevel(Skills.MAGIC) < level) return false;
        if (partialTitle != null && !partialQuest(p, partialTitle)) return false;
        final int now = flags(p);
        final int next = now | bit;
        if (!legalRow(COMPLETE, next)) return false;
        return Native950QuestExchange.exchange(p, new Item[0], new Item[0], () -> word(p),
                () -> at(p, COMPLETE) && flags(p) == now && !p.isXpLocked() && p.getEquipment().getWeaponId() == BROOM
                        && p.getSkills().getLevel(Skills.MAGIC) >= level && (partialTitle == null || partialQuest(p, partialTitle)),
                () -> {
                    set(p, COMPLETE, next);
                    p.getSkills().addNative950RewardXp(Skills.MAGIC, xp);
                });
    }

    void markEnchant(Player p, int bit) {
        if (!valid(p) || stage(p) != STARTED || (questFlags(p) & bit) != 0) return;
        int next = questFlags(p) | bit;
        if ((next & ENCHANTS) == ENCHANTS) {
            set(p, ENCHANTED, ENCHANTS);
            p.sendMessage("The broom is fully enchanted. Maggie is waiting at her caravan.");
        } else set(p, STARTED, next);
    }

    boolean giveBroom(Player p) {
        if (!valid(p) || stage(p) < STARTED) return false;
        if (Native950QuestExchange.owns(p, BROOM)) { p.sendMessage("You already have Maggie's broom."); return false; }
        boolean ok = Native950QuestExchange.exchange(p, new Item[0], new Item[]{new Item(BROOM, 1)}, () -> word(p),
                () -> valid(p) && stage(p) >= STARTED && !Native950QuestExchange.owns(p, BROOM), () -> { });
        if (!ok) p.sendMessage("You need a free backpack space for Maggie's broom.");
        return ok;
    }

    private void stir(Player p) {
        if (!valid(p) || stage(p) < ENCHANTED) { p.sendMessage("The brew isn't ready for the broom yet."); return; }
        if (stage(p) > ENCHANTED) { p.sendMessage("The cauldron has already been stirred."); return; }
        if (!broomReady(p)) { p.sendMessage("You need Maggie's broom in your backpack or your hand to stir the cauldron."); return; }
        if (!at(p, ENCHANTED)) return;
        set(p, STIRRED, ENCHANTS);
        p.sendMessage("There, that should do it.");
    }

    boolean finish(Player p) {
        if (!at(p, STIRRED)) return false;
        return Native950QuestRewards.complete(p, this, STIRRED, ENCHANTS, REWARD, () -> at(p, STIRRED));
    }

    boolean applyOintment(Player p, int slot) {
        if (!valid(p) || stage(p) != STARTED || (questFlags(p) & HETTY) != 0) {
            p.sendMessage(stage(p) > STARTED || (valid(p) && (questFlags(p) & HETTY) != 0)
                    ? "Hetty's ointment is already worked into the broom." : "You have no reason to rub ointment into this broom yet.");
            return false;
        }
        if (!broomReady(p) && !Native950QuestExchange.ordinaryHeld(p, BROOM, 1)) {
            p.sendMessage("You need Maggie's broom to use the ointment on.");
            return false;
        }
        Item item = p.getInventory().getItem(slot);
        if (item == null || item.getId() != OINTMENT) return false;
        final int before = questFlags(p);
        boolean ok = Native950QuestExchange.exchangeSlot(p, slot, OINTMENT, new Item[0], () -> word(p),
                () -> at(p, STARTED) && (questFlags(p) & HETTY) == 0 && questFlags(p) == before,
                () -> markEnchant(p, HETTY));
        if (ok) p.sendMessage("You smear the broom ointment onto Maggie's broom and feel it tingle as the enchantment permeates the wood.");
        return ok;
    }

    private void emptyVial(Player p, int slot, int id) {
        boolean ok = Native950QuestExchange.exchangeSlot(p, slot, id, new Item[0], () -> word(p), () -> true, () -> { });
        if (ok) p.sendMessage(id == OINTMENT ? "You empty the broom ointment onto the ground." : "You empty the magic unguent onto the ground.");
    }

    private void teleportBroom(Player p) {
        if (!valid(p) || stage(p) < COMPLETE) {
            p.sendMessage("The broomstick isn't enchanted enough to teleport yet.");
            return;
        }
        if (!travel(p, MAGGIE_RETURN)) return;
        p.sendMessage("The broomstick drops you beside Maggie's caravan.");
    }

    private void descend(Player p, WorldTile to, String message) {
        boolean down = to.matches(BETTY_DOWN) || to.matches(HETTY_DOWN);
        if (down && (!valid(p) || stage(p) < STARTED)) {
            p.sendMessage("You have no reason to climb down there.");
            return;
        }
        if (!travel(p, to)) return;
        p.sendMessage(message);
    }

    boolean travel(Player p, WorldTile to) {
        WorldTile dest = stand(to);
        if (!p.getControlerManager().processMagicTeleport(dest)) { p.sendMessage("You can't leave from here."); return false; }
        p.resetWalkSteps();
        p.setRouteEvent(null);
        p.setNextWorldTile(new WorldTile(dest));
        p.getControlerManager().magicTeleported(Magic.ITEM_TELEPORT);
        return true;
    }

    private static WorldTile stand(WorldTile intended) {
        World.getRegion(intended.getRegionId(), true);
        if (World.isFloorFree(intended.getPlane(), intended.getX(), intended.getY(), 1)) return intended;
        for (int r = 1; r <= 3; r++) for (int dy = -r; dy <= r; dy++) for (int dx = -r; dx <= r; dx++) {
            if (Math.max(Math.abs(dx), Math.abs(dy)) != r) continue;
            int x = intended.getX() + dx, y = intended.getY() + dy;
            World.getRegion(new WorldTile(x, y, intended.getPlane()).getRegionId(), true);
            if (World.isFloorFree(intended.getPlane(), x, y, 1)) return new WorldTile(x, y, intended.getPlane());
        }
        return intended;
    }

    private static void swap(WorldObject o, int id) {
        World.spawnObject(new WorldObject(id, o.getType(), o.getRotation(), o.getX(), o.getY(), o.getPlane()));
    }

    private void ensureWorld() {
        ensureRegion(STIR_TILE.getRegionId());
        ensureRegion(BETTY_DOOR_TILE.getRegionId());
        ensureRegion(CHEST_TILE.getRegionId());
        ensureRegion(HETTY_DOOR_TILE.getRegionId());
        ensureRegion(CRATE_WEST.getRegionId());
        ensureRegion(CLEARING.getRegionId());
    }

    private int ensureRegion(int region) {
        int n = 0;
        n += place(region, STIR, STIR_TILE);
        n += place(region, FILL, FILL_TILE);
        n += place(region, BETTY_DOOR, BETTY_DOOR_TILE);
        n += place(region, CHEST, CHEST_TILE);
        n += place(region, HETTY_DOOR, HETTY_DOOR_TILE);
        n += place(region, CRATE_TOADS, CRATE_WEST);
        n += place(region, CRATE_NEWTS, CRATE_MID);
        n += place(region, CRATE_MIX, CRATE_EAST);
        n += Native950QSweptAwayAggie.placeLines(region);
        return n;
    }

    static int place(int region, int id, WorldTile t) {
        if (t.getRegionId() != region) return 0;
        World.getRegion(t.getRegionId(), true);
        if (World.getObjectWithId(t, id) != null) return 0;
        if (World.getObjectWithId(t, BETTY_DOOR_OPEN) != null && id == BETTY_DOOR) return 0;
        if (World.getObjectWithId(t, HETTY_DOOR_OPEN) != null && id == HETTY_DOOR) return 0;
        if (World.getObjectWithId(t, CHEST_OPEN) != null && id == CHEST) return 0;
        World.spawnObject(new WorldObject(id, 10, 0, t.getX(), t.getY(), t.getPlane()));
        return 1;
    }
}
