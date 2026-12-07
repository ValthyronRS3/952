package com.rs.game.player.client;

import com.rs.cache.loaders.ItemDefinitions;
import com.rs.cache.loaders.NPCDefinitions;
import com.rs.cache.loaders.ObjectDefinitions;
import com.rs.game.Animation;
import com.rs.game.ForceTalk;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.item.floor.FloorItem;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.function.BooleanSupplier;



/**
 * Pirate's Treasure (catalogue key 9, definition 60, varp 2227: started 1, completed 4). RS3 wiki
 * <a href="https://runescape.wiki/w/Pirate%27s_Treasure">Pirate's Treasure</a>, its Quick guide and
 * Transcript:Pirate's Treasure, plus Transcript:Luthas, Transcript:Wydin, Transcript:Redbeard Frank,
 * Transcript:Zembo, Banana Tree, Chest (Pirate's Treasure), Pirate message, Casket (Pirate's Treasure) and
 * Gardener - read 23 Sep 2026.
 *
 * <p><b>Stages</b> (the cache attaches no multi-NPC or multiloc to varp 2227, so the values are chosen monotonic
 * inside [1, 4]; wiki "Chest key (Pirate's Treasure)" trivia: reading the message "advances to the next quest stage"):
 * 1 rum wanted, 2 Frank gave the chest key, 3 the pirate message was read, 4 complete.
 *
 * <p><b>Flags</b> (server-only sub-state): bits 0-3 bananas in Luthas' export crate (0-10), bit 4 rum stashed in
 * it, bit 5 employed by Luthas, bit 6 a rum crate was shipped to Wydin's store (the rum waits in his back-room
 * crate), bit 7 hired by Wydin, bit 8 the gardener has already risen at the X (stages 2-3 only).
 *
 * <p>Conversations live in {@link Native950QPiratesTreasureTalk}; the world pieces (banana trees, the two crates,
 * the back-room door, Hector's chest, the dig, the casket, the rum that breaks off Karamja) are here.
 */
final class Native950QPiratesTreasure extends Native950QuestBase {
    static final int KEY = 9, DEFINITION = 60, VARP = 2227, RUM_DEAL = 92, PIECES_OF_HATE = 232;
    static final int STARTED = 1, KEY_GIVEN = 2, MESSAGE_READ = 3, COMPLETE = 4;
    static final int BANANA_MASK = 0xF, RUM_STASHED = 1 << 4, EMPLOYED = 1 << 5, RUM_SHIPPED = 1 << 6, HIRED = 1 << 7, GARDENER_MET = 1 << 8;
    static final int CRATE_BITS = BANANA_MASK | RUM_STASHED, JOB_BITS = CRATE_BITS | EMPLOYED | RUM_SHIPPED | HIRED, CRATE_CAPACITY = 10;

    // NPCs (dumps/npcs.txt, pinned)
    static final int FRANK = 375, LUTHAS = 379, WYDIN = 557, ZEMBO = 22710, ZEMBO_RETAIL = 31088, GARDENER = 3914;
    // Items (dumps/items.txt, pinned)
    static final int RUM = 431, CHEST_KEY = 432, MESSAGE = 433, CASKET = 7956, BANANA = 1963, WHITE_APRON = 1005,
            RUM_BANANA = 3164, RUM_SLICED = 3165, SPADE = 952, COINS = 995, EMERALD = 1605, GOLD_RING = 1635, BEER = 1917, JUG_OF_WINE = 1993;
    // Objects (dumps/objects.txt and the 950 map, pinned)
    static final int BACK_DOOR = 2069, WYDIN_CRATE = 2071, LUTHAS_CRATE = 2072, TREE_FULL = 2073, TREE_EMPTY = 2078, HECTOR_CHEST = 2079;
    /** The spade dig the clue steps already play (Native950Clues.dig), pinned. */
    static final int DIG_ANIMATION = 830;

    static final WorldTile FRANK_TILE = new WorldTile(3049, 3253, 0), LUTHAS_TILE = new WorldTile(2939, 3154, 0),
            WYDIN_TILE = new WorldTile(3014, 3204, 0), ZEMBO_TILE = new WorldTile(2926, 3145, 0);
    /** Door 2069 is a west wall on 3013,3204: the back room is x 3009-3012, y 3203-3210 (wall map, 950 cache). */
    static final WorldTile DOOR_INSIDE = new WorldTile(3012, 3204, 0), DOOR_OUTSIDE = new WorldTile(3013, 3204, 0);
    static final WorldTile LUTHAS_CRATE_TILE = new WorldTile(2943, 3151, 0), WYDIN_CRATE_TILE = new WorldTile(3009, 3207, 0),
            CHEST_TILE = new WorldTile(3219, 3396, 1), GERRANT_APRON = new WorldTile(3016, 3229, 0);
    /** Wiki "Casket (Pirate's Treasure)" map pin: the X which marks the spot. */
    static final WorldTile X_SPOT = new WorldTile(2999, 3383, 0);

    static final String MESSAGE_TEXT = "Visit the city of the White Knights. In the park, Saradomin faces the X which marks the spot.";
    static final String REWARD_TEXT = "One-Eyed Hector's treasure casket (containing 450 coins, an emerald and a gold ring)<br>"
            + "Ability to work as a menial labourer on a banana plantation (30 coins for each export crate you fill with 10 bananas)";
    static final String NO_ROOM = "You don't have enough inventory space.", NOTHING = "Nothing interesting happens.";
    static final Native950QuestRewards.Reward REWARD = Native950QuestRewards.Reward.of(new Item(CASKET, 1));
    /** Private-NPC local tag of the angry gardener. */
    static final int GARDENER_TAG = 0;
    /** Not on the wiki: a picked banana tree grows one banana back every 50 ticks (30 s) after its last change. */
    static final int REGROW_TICKS = 50;
    private static final Object RUM_BREAKS = new Object();

    Native950QPiratesTreasure() { super(KEY, DEFINITION, "Pirate's Treasure"); }

    // ================================================================================================ state
    @Override protected boolean legal(int stage, int flags) {
        if (stage == 0) return flags == 0;
        if (stage < STARTED || stage > COMPLETE || (flags & ~(JOB_BITS | GARDENER_MET)) != 0) return false;
        if ((flags & BANANA_MASK) > CRATE_CAPACITY) return false;
        if ((flags & (CRATE_BITS | RUM_SHIPPED)) != 0 && (flags & EMPLOYED) == 0) return false;
        return (flags & GARDENER_MET) == 0 || stage == KEY_GIVEN || stage == MESSAGE_READ;
    }
    static int bananas(int flags) { return flags & BANANA_MASK; }
    boolean flag(Player p, int bit) { return valid(p) && (questFlags(p) & bit) != 0; }
    boolean begun(Player p) { return valid(p) && stage(p) >= STARTED; }

    @Override protected List<String> journal(Player p, int stage, int flags) {
        List<String> out = new ArrayList<>();
        switch (stage) {
            case STARTED:
                out.add("I have agreed to bring Redbeard Frank some Karamjan rum.");
                out.add("Zembo sells it in the bar at Musa Point, on Karamja.");
                out.add("Customs confiscate rum leaving the island, and a");
                out.add("teleport breaks the bottle: I must smuggle it off.");
                break;
            case KEY_GIVEN:
                out.add("Frank gave me the key to One-Eyed Hector's chest in");
                out.add("his old room upstairs in the Blue Moon Inn, Varrock.");
                break;
            case MESSAGE_READ:
                out.add("Hector's chest held a message:");
                out.add("Visit the city of the White Knights. In the park,");
                out.add("Saradomin faces the X which marks the spot.");
                break;
            default:
                out.add("<col=ffcc66>QUEST COMPLETE!</col>");
                out.add(Native950QuestRewards.owed(p, this) ? "Make room, then dig at the X in Falador Park again." : "I found One-Eyed Hector's treasure.");
                break;
        }
        if ((flags & GARDENER_MET) != 0) out.add("An angry gardener rose when I dug at the X.");
        if ((flags & EMPLOYED) != 0) out.add("Luthas pays 30 coins for a crate of 10 bananas.");
        if ((flags & CRATE_BITS) != 0) out.add("His export crate holds " + bananas(flags) + " banana" + (bananas(flags) == 1 ? "" : "s") + ((flags & RUM_STASHED) != 0 ? " and my rum." : "."));
        if ((flags & RUM_SHIPPED) != 0) out.add("My rum was shipped to Wydin's store in Port Sarim.");
        if ((flags & HIRED) != 0) out.add("Wydin has hired me to tidy his back room.");
        return out;
    }
    @Override protected String owedLine(Player p) { return "Make room in your backpack, then dig at the X in Falador Park again for the casket."; }

    // ================================================================================================ cache
    @Override protected void verifyMore(Native950QuestCatalog.Quest q) {
        if (varbit() || variable() != VARP || started() != STARTED || completed() != COMPLETE || q.points != 2)
            throw new IllegalStateException("Pirate's Treasure var row changed");
        if (!REWARD_TEXT.equals(q.text(7823))) throw new IllegalStateException("Pirate's Treasure reward text changed: " + q.text(7823));
        Native950QuestCatalog.Quest rumDeal = Native950QuestCatalog.get(RUM_DEAL);
        if (rumDeal == null || !"Rum Deal".equals(rumDeal.name)) throw new IllegalStateException("Rum Deal key changed");
        Native950QuestCatalog.Quest hate = Native950QuestCatalog.get(PIECES_OF_HATE);
        if (hate == null || !"Pieces of Hate".equals(hate.name)) throw new IllegalStateException("Pieces of Hate key changed");
        npc(FRANK, "Redbeard Frank", 1, "Talk to"); npc(LUTHAS, "Luthas", 1, "Talk to"); npc(WYDIN, "Wydin", 1, "Talk to"); npc(WYDIN, "Wydin", 3, "Trade");
        npc(ZEMBO, "Zembo", 1, "Talk to"); npc(ZEMBO_RETAIL, "Zembo", 1, "Talk to"); npc(GARDENER, "Gardener", 2, "Attack");
        if (NPCDefinitions.getNPCDefinitions(GARDENER).combatLevel != 4) throw new IllegalStateException("The quest gardener is no longer level 4");
        item(RUM, "Karamjan rum", 4, "Drink"); item(CHEST_KEY, "Chest key", 0, null); item(MESSAGE, "Pirate message", 1, "Read"); item(MESSAGE, "Pirate message", 2, "Dig");
        item(CASKET, "Casket", 1, "Open"); item(SPADE, "Spade", 1, "Dig"); item(BANANA, "Banana", 1, "Eat"); item(WHITE_APRON, "White apron", 2, "Wear");
        item(RUM_BANANA, "Karamjan rum", 0, null); item(RUM_SLICED, "Karamjan rum", 0, null); item(COINS, "Coins", 0, null); item(EMERALD, "Emerald", 0, null);
        item(GOLD_RING, "Gold ring", 0, null); item(BEER, "Beer", 0, null); item(JUG_OF_WINE, "Jug of wine", 0, null);
        object(BACK_DOOR, "Door", 1, "Open"); object(WYDIN_CRATE, "Crate", 1, "Search"); object(LUTHAS_CRATE, "Crate", 1, "Search"); object(LUTHAS_CRATE, "Crate", 2, "Fill");
        for (int id = TREE_FULL; id < TREE_EMPTY; id++) object(id, "Banana Tree", 1, "Pick");
        object(TREE_EMPTY, "Banana Tree", 1, "Search"); object(HECTOR_CHEST, "Chest", 1, "Open");
    }
    private static void npc(int id, String name, int option, String label) {
        NPCDefinitions d = NPCDefinitions.getNPCDefinitions(id);
        if (!name.equals(d.name) || d.transformTo != null || d.menuOptions == null || !label.equals(d.menuOptions[option - 1])) throw new IllegalStateException("NPC " + id + " changed");
    }
    private static void item(int id, String name, int option, String label) {
        ItemDefinitions d = ItemDefinitions.getItemDefinitions(id);
        if (!name.equals(d.getName()) || option > 0 && (d.inventoryOptions == null || !label.equals(d.inventoryOptions[option - 1]))) throw new IllegalStateException("Item " + id + " changed");
    }
    private static void object(int id, String name, int option, String label) {
        ObjectDefinitions d = ObjectDefinitions.getObjectDefinitions(id);
        if (!name.equals(d.name) || d.transforms != null || d.options == null || !label.equals(d.options[option - 1])) throw new IllegalStateException("Object " + id + " changed");
    }

    // ================================================================================================ ids
    @Override public int[] npcIds() { return new int[]{FRANK, LUTHAS, WYDIN, ZEMBO, ZEMBO_RETAIL}; }
    @Override public int[] objectIds() { return new int[]{BACK_DOOR, WYDIN_CRATE, LUTHAS_CRATE, 2073, 2074, 2075, 2076, 2077, TREE_EMPTY, HECTOR_CHEST}; }
    @Override public int[] itemIds() { return new int[]{RUM, CHEST_KEY, MESSAGE, CASKET, SPADE, BANANA, WHITE_APRON}; }
    @Override public WorldTile devTile() { return new WorldTile(3053, 3248, 0); }

    // ================================================================================================ NPCs
    static boolean frank(NPC n) { return n != null && n.getId() == FRANK && n.getPlane() == 0 && n.withinDistance(FRANK_TILE, 8); }
    static boolean luthas(NPC n) { return n != null && n.getId() == LUTHAS && n.getPlane() == 0 && n.withinDistance(LUTHAS_TILE, 8); }
    static boolean wydin(NPC n) { return n != null && n.getId() == WYDIN && n.getPlane() == 0 && n.withinDistance(WYDIN_TILE, 6); }
    static boolean zembo(NPC n) { return n != null && (n.getId() == ZEMBO || n.getId() == ZEMBO_RETAIL) && n.getPlane() == 0 && n.withinDistance(ZEMBO_TILE, 6); }

    @Override public boolean handlesNpc(Player p, NPC n, int option) {
        if (option != 1 || p == null) return false;
        if (frank(n)) return true;                                              // every stage has Frank's lines
        if (luthas(n) || wydin(n)) return begun(p);                             // before the quest their ordinary transcripts play
        if (zembo(n)) return valid(p) && stage(p) == STARTED;                   // the rum is wanted: his store (see the Talk class)
        return false;
    }
    @Override public void interactNpc(Player p, NPC n, int option) {
        if (option != 1) return;
        if (frank(n)) Native950QPiratesTreasureTalk.frank(this, p, n);
        else if (luthas(n)) Native950QPiratesTreasureTalk.luthas(this, p, n);
        else if (wydin(n)) Native950QPiratesTreasureTalk.wydin(this, p, n);
        else if (zembo(n)) Native950QPiratesTreasureTalk.zembo(this, p, n);
    }
    @Override public boolean acceptsItemOnNpc(Player p, NPC n, int itemId) { return frank(n) && itemId == CASKET; }
    @Override public void useItemOnNpc(Player p, NPC n, int slot, int itemId) {
        Item held = p.getInventory().getItem(slot);
        if (!frank(n) || itemId != CASKET || held == null || held.getId() != CASKET || !Native950QuestReach.nearNpc(p, n)) return;
        Native950QPiratesTreasureTalk.share(this, p, n);
    }

    // ================================================================================================ objects
    static boolean at(WorldObject o, int id, WorldTile tile) { return o != null && o.getId() == id && o.getX() == tile.getX() && o.getY() == tile.getY() && o.getPlane() == tile.getPlane(); }
    static boolean tree(int id) { return id >= TREE_FULL && id <= TREE_EMPTY; }

    @Override public boolean acceptsObject(Player p, WorldObject o, int option) {
        if (o == null) return false;
        if (tree(o.getId())) return option == 1;
        if (at(o, BACK_DOOR, DOOR_OUTSIDE)) return option == 1;
        if (at(o, LUTHAS_CRATE, LUTHAS_CRATE_TILE)) return option == 1 || option == 2;
        if (at(o, WYDIN_CRATE, WYDIN_CRATE_TILE)) return option == 1;
        return at(o, HECTOR_CHEST, CHEST_TILE) && option == 1;
    }
    @Override public WorldTile approach(Player p, WorldObject o, int option) {
        return at(o, BACK_DOOR, DOOR_OUTSIDE) ? Native950QuestDoors.approach(p, DOOR_INSIDE, DOOR_OUTSIDE) : null;
    }
    @Override public void useObject(Player p, WorldObject o, int option) {
        if (o == null || !Native950QuestReach.ready(p)) return;
        if (tree(o.getId())) { pick(p, o); return; }
        if (at(o, BACK_DOOR, DOOR_OUTSIDE)) { door(p, o); return; }
        if (!Native950QuestReach.beside(p, o)) return;
        if (at(o, LUTHAS_CRATE, LUTHAS_CRATE_TILE)) { if (option == 1) p.sendMessage(crateSearch(p)); else fill(p, o); return; }
        if (at(o, WYDIN_CRATE, WYDIN_CRATE_TILE)) { Native950QPiratesTreasureTalk.wydinCrate(this, p, o); return; }
        if (at(o, HECTOR_CHEST, CHEST_TILE)) chest(p, o);
    }
    @Override public boolean acceptsItemOnObject(Player p, WorldObject o, int itemId) {
        if (at(o, LUTHAS_CRATE, LUTHAS_CRATE_TILE)) return itemId == RUM || itemId == BANANA;
        return at(o, HECTOR_CHEST, CHEST_TILE) && itemId == CHEST_KEY;
    }
    @Override public void useItemOnObject(Player p, WorldObject o, int slot, int itemId) {
        Item held = p.getInventory().getItem(slot);
        if (held == null || held.getId() != itemId || !Native950QuestReach.ready(p) || !Native950QuestReach.beside(p, o)) return;
        if (at(o, LUTHAS_CRATE, LUTHAS_CRATE_TILE)) { if (itemId == RUM) stash(p, o, slot); else fill(p, o); }
        else if (at(o, HECTOR_CHEST, CHEST_TILE)) chest(p, o);
    }

    // ---- Wydin's back-room door ----------------------------------------------------------------------------
    private void door(Player p, WorldObject o) {
        if (p.matches(DOOR_INSIDE)) { Native950QuestDoors.pass(p, o, DOOR_INSIDE, DOOR_OUTSIDE, null, null); return; } // leaving is always allowed
        if (!p.matches(DOOR_OUTSIDE)) return;
        if (flag(p, HIRED) && wearingApron(p)) { Native950QuestDoors.pass(p, o, DOOR_INSIDE, DOOR_OUTSIDE, pl -> flag(pl, HIRED) && wearingApron(pl), null); return; }
        Native950QPiratesTreasureTalk.doorRefusal(this, p, o);
    }
    static boolean wearingApron(Player p) {
        for (Item i : p.getEquipment().getItems().getItems()) if (i != null && i.getId() == WHITE_APRON) return true;
        return false;
    }
    static boolean carriesApron(Player p) { return wearingApron(p) || p.getInventory().getNumberOf(WHITE_APRON) > 0; }

    // ---- Luthas' export crate --------------------------------------------------------------------------------
    /** Transcript "Searching the crate". */
    String crateSearch(Player p) {
        int f = valid(p) ? questFlags(p) : 0, n = bananas(f);
        boolean rum = (f & RUM_STASHED) != 0;
        if (!rum) return n == 0 ? "The crate is completely empty." : n == CRATE_CAPACITY ? "The crate is filled with bananas." : "The crate has " + n + " banana" + (n == 1 ? "" : "s") + " inside.";
        if (n == 0) return "There is some rum in here, although no bananas to cover it. It is a little obvious.";
        return (n == CRATE_CAPACITY ? "The crate is filled with bananas." : "The crate has " + n + " banana" + (n == 1 ? "" : "s") + " stashed inside.") + " There is also some rum stashed in here too.";
    }
    /** Transcript "Filling the crate". */
    private void fill(Player p, WorldObject o) {
        if (!flag(p, EMPLOYED)) { p.sendMessage("I don't know what goes in there."); return; }
        final int flags = questFlags(p), stage = stage(p), have = bananas(flags);
        if (have >= CRATE_CAPACITY) { p.sendMessage("The crate is already full."); return; }
        final int carried = p.getInventory().getNumberOf(BANANA);
        if (carried <= 0) { p.sendMessage(NOTHING); return; }
        final int packed = Math.min(carried, CRATE_CAPACITY - have), next = (flags & ~BANANA_MASK) | (have + packed);
        if (!legalRow(stage, next)) return;
        boolean done = Native950QuestExchange.exchange(p, new Item[]{new Item(BANANA, packed)}, new Item[0], () -> word(p),
                () -> Native950QuestReach.beside(p, o) && at(p, stage) && questFlags(p) == flags, () -> set(p, stage, next));
        if (!done) return;
        p.sendMessage(have + packed == CRATE_CAPACITY ? "You fill the crate with bananas." : packed == 1 ? "You pack a banana into the crate." : "You pack all your bananas into the crate.");
    }
    /**
     * Transcript "Filling the crate: With Karamja rum". Wiki Karamjan rum, "Smuggling Karamjan rum": "This can only be done
     * during the quest" and not once Frank has his first bottle - the crate then says there is "no need to smuggle the rum off
     * the island" (the wiki paraphrases that line; no transcript quotes it).
     */
    static final String NO_NEED_TO_SMUGGLE = "You have no need to smuggle the rum off the island.";
    private void stash(Player p, WorldObject o, int slot) {
        if (!flag(p, EMPLOYED)) { p.sendMessage("I don't know what goes in there."); return; }
        if (!at(p, STARTED)) { p.sendMessage(NO_NEED_TO_SMUGGLE); return; }
        final int flags = questFlags(p), stage = stage(p);
        if (bananas(flags) >= CRATE_CAPACITY) { p.sendMessage("The crate is already full."); return; }
        if ((flags & RUM_STASHED) != 0) { p.sendMessage(NOTHING); return; }
        final int next = flags | RUM_STASHED;
        boolean done = Native950QuestExchange.exchangeSlot(p, slot, RUM, new Item[0], () -> word(p),
                () -> Native950QuestReach.beside(p, o) && at(p, stage) && questFlags(p) == flags, () -> set(p, stage, next));
        if (done) p.sendMessage("You stash the rum in the crate.");
    }

    // ---- Hector's chest (Blue Moon Inn, first floor) -----------------------------------------------------------
    private void chest(Player p, WorldObject o) {
        int slot = Native950QuestExchange.findOrdinary(p, CHEST_KEY);
        if (slot < 0) { p.sendMessage("The chest is locked."); return; }
        if (!valid(p) || stage(p) != KEY_GIVEN) {
            // wiki "Chest key (Pirate's Treasure)" trivia: a spare key used after the message was read
            if (valid(p) && stage(p) >= MESSAGE_READ && Native950QuestExchange.exchangeSlot(p, slot, CHEST_KEY, new Item[0], () -> word(p), () -> Native950QuestReach.beside(p, o), () -> { })) {
                p.sendMessage("The keys snaps in the lock."); p.sendMessage("Maybe you need to get the key for yourself...");
            } else p.sendMessage("The chest is locked.");
            return;
        }
        boolean done = Native950QuestExchange.exchangeSlot(p, slot, CHEST_KEY, new Item[]{new Item(MESSAGE, 1)}, () -> word(p),
                () -> Native950QuestReach.beside(p, o) && at(p, KEY_GIVEN), () -> { });
        if (!done) return;
        p.sendMessage("You unlock the chest."); p.sendMessage("All that's in a chest is a message..."); p.sendMessage("You take the message from the chest.");
    }

    // ---- banana trees (Musa Point plantation: 2073 five fruit ... 2077 one fruit, 2078 empty) ----------------------
    /** One depleted tree: the map object, the object standing in for it now, and when it last changed. */
    private static final class Tree { final WorldObject original; WorldObject shown; int bananas; long changed; Tree(WorldObject o, int n) { original = o; bananas = n; } }
    private static final Map<Long, Tree> TREES = new HashMap<>();
    private static long ticks;
    private static long key(WorldObject o) { return ((long) o.getPlane() << 32) | ((long) o.getX() << 16) | o.getY(); }

    private void pick(Player p, WorldObject o) {
        if (!Native950QuestReach.beside(p, o)) return;
        if (o.getId() == TREE_EMPTY) { p.sendMessage("There are no bananas left on the tree."); return; }
        Tree t = TREES.get(key(o));
        final int left = t == null ? 5 - (o.getId() - TREE_FULL) : t.bananas;
        if (t != null && o.getId() != TREE_FULL + 5 - left) return;       // a stale click on a form that has since changed
        if (p.getInventory().getFreeSlots() <= 0) { p.sendMessage(NO_ROOM); return; }
        final Tree tree = t != null ? t : new Tree(o, left);
        boolean done = Native950QuestExchange.exchange(p, new Item[0], new Item[]{new Item(BANANA, 1)}, () -> 0L,
                () -> Native950QuestReach.beside(p, o) && TREES.get(key(o)) == t && tree.bananas == left, () -> { });
        if (!done) return;
        tree.bananas = left - 1; tree.changed = ticks; TREES.put(key(o), tree);
        show(tree);
    }
    /** Publishes the tree's form for its banana count; a full tree is the untouched map object again. */
    private static void show(Tree t) {
        WorldObject o = t.original;
        if (t.bananas >= 5) { if (t.shown != null) World.removeObject(t.shown); t.shown = null; return; }
        WorldObject next = new WorldObject(TREE_FULL + (5 - t.bananas), o.getType(), o.getRotation(), o.getX(), o.getY(), o.getPlane());
        World.spawnObject(next); t.shown = next;
    }
    @Override public void worldTick() {
        ticks++;
        if (TREES.isEmpty()) return;
        for (Iterator<Tree> it = TREES.values().iterator(); it.hasNext(); ) {
            Tree t = it.next();
            if (ticks - t.changed < REGROW_TICKS) continue;
            t.bananas++; t.changed = ticks; show(t);
            if (t.bananas >= 5) it.remove();
        }
    }
    /** Tests: the banana count of the tree at this map object (5 when untouched). */
    static int treeBananas(WorldObject o) { Tree t = TREES.get(key(o)); return t == null ? 5 : t.bananas; }

    // ================================================================================================ items
    static boolean inDigArea(Player p) { return p.getPlane() == 0 && Math.abs(p.getX() - X_SPOT.getX()) <= 1 && Math.abs(p.getY() - X_SPOT.getY()) <= 1; }

    @Override public boolean handlesItem(Player p, int id, String option) {
        if (id == MESSAGE) return "Read".equals(option) || "Dig".equals(option);
        if (id == CASKET) return "Open".equals(option);
        return id == SPADE && "Dig".equals(option) && p != null && inDigArea(p);  // other digs stay with their owners
    }
    @Override public void useInventory(Player p, int slot, int id, String option) {
        Item held = p.getInventory().getItem(slot);
        if (held == null || held.getId() != id || !Native950QuestReach.ready(p)) return;
        if (id == MESSAGE && "Read".equals(option)) { Native950QPiratesTreasureTalk.read(this, p); return; }
        if (id == CASKET && "Open".equals(option)) { openCasket(p, slot); return; }
        if ("Dig".equals(option)) dig(p, id == MESSAGE);
    }

    /** Wiki: "Right-click Dig using the pirate message. Kill the gardener... Right-click Dig using the message again." */
    private void dig(Player p, boolean withMessage) {
        if (!inDigArea(p)) { if (withMessage) p.sendMessage(NOTHING); return; }
        p.setNextAnimation(new Animation(DIG_ANIMATION));
        int stage = valid(p) ? stage(p) : -1;
        if (stage == COMPLETE && Native950QuestRewards.owed(p, this)) {
            if (Native950QuestRewards.claim(p, this, REWARD, () -> inDigArea(p) && Native950QuestReach.ready(p))) { p.sendMessage("You dig a hole in the ground..."); p.sendMessage("and find a little chest of treasure."); }
            return;
        }
        boolean hunting = stage == MESSAGE_READ || stage == KEY_GIVEN && Native950QuestExchange.owns(p, MESSAGE);
        if (!hunting) { p.sendMessage(withMessage && stage == COMPLETE ? "You have already found the treasure!" : "It seems a shame to dig up these nice flowers for no reason."); return; }
        int flags = questFlags(p);
        if ((flags & GARDENER_MET) == 0) { summonGardener(p, stage, flags); return; }
        NPC gardener = Native950QuestKills.find(p, this, GARDENER_TAG);
        if (gardener != null && World.containsNPC(gardener) && !gardener.hasFinished() && !gardener.isDead()) { p.sendMessage("I can't dig up anything with him attacking me!"); return; }
        p.sendMessage("You dig a hole in the ground..."); p.sendMessage("and find a little chest of treasure.");
        Native950QuestRewards.complete(p, this, stage, flags & ~GARDENER_MET, REWARD, () -> inDigArea(p) && Native950QuestReach.ready(p));
    }
    private void summonGardener(Player p, int stage, int flags) {
        WorldTile spot = null;
        for (int[] d : new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}, {1, 1}, {-1, -1}, {1, -1}, {-1, 1}}) {
            if (World.isFloorFree(0, p.getX() + d[0], p.getY() + d[1], 1)) { spot = new WorldTile(p.getX() + d[0], p.getY() + d[1], 0); break; }
        }
        if (spot == null) { p.sendMessage(NOTHING); return; }
        // The foundation's private-fight recipe: the cache's own combat params (641 max hit, 14 speed, 29 accuracy, 2865
        // armour, 26 class, 2848 weakness - all present on 3914) with the wiki's life points and levels (Gardener, Pirate's
        // Treasure version: 150 LP, attack 3, defence 3). The inherited 910 stats row would give him 50 LP.
        Native950NpcCombatProfile profile;
        try { profile = Native950QuestKills.bossProfile(GARDENER, 150, 3, 3, Native950CombatStyles.MELEE, 1); }
        catch (IllegalStateException drifted) { profile = Native950QuestKills.catalogProfile(GARDENER); }
        NPC gardener = Native950QuestKills.summonBoss(p, this, GARDENER_TAG, GARDENER, spot, profile);
        if (gardener == null) return;
        set(p, stage, flags | GARDENER_MET);
        gardener.setNextForceTalk(new ForceTalk("First moles, now this! Take this, vandal!"));
    }

    /**
     * Transcript "Opening the casket": 450 coins, an emerald and a gold ring; "Without any additional space in backpack" the
     * coins and the ring are received and "The emerald falls to the floor." The coins go into the money pouch (wiki "Money
     * pouch": coins received "will be placed in the pouch automatically"), so the ring takes the casket's slot.
     */
    private void openCasket(Player p, int slot) {
        Coins c = coins(p, 450);
        if (Native950QuestExchange.exchangeSlot(p, slot, CASKET, c.with(new Item(EMERALD, 1), new Item(GOLD_RING, 1)), () -> 0L, c::current, c::credit)) {
            p.sendMessage("You open the casket, and find One-Eyed Hector's treasure."); return;
        }
        WorldTile feet = new WorldTile(p);
        if (Native950QuestExchange.exchangeSlot(p, slot, CASKET, c.with(new Item(GOLD_RING, 1)), () -> 0L, c::current,
                () -> { c.credit(); Native950QuestGroundItems.spawnPrivate(p, EMERALD, 1, feet); })) {
            p.sendMessage("You open the casket, and find One-Eyed Hector's treasure."); p.sendMessage("The emerald falls to the floor.");
            return;
        }
        p.sendMessage(NO_ROOM);
    }

    /**
     * A coin payment planned the RS3 way (wiki "Money pouch": coins received go into the pouch; "If the maximum storage for the
     * pouch has been reached, any additional coins will be placed in the player's inventory"). A controller that refuses the
     * pouch ({@code processMoneyPouch}) gets backpack coins instead. {@link #current} (the exchange guard) holds only while the
     * pouch still has the total the plan was made from; {@link #credit} (inside the exchange commit) adds the pouch share.
     */
    static final class Coins {
        final Player p; final long pouch; final int toPouch, toBackpack;
        Coins(Player p, int amount) {
            this.p = p; pouch = Native950MoneyPouch.total(p);
            toPouch = p.getControlerManager().processMoneyPouch() ? (int) Math.min(amount, Native950MoneyPouch.room(p)) : 0;
            toBackpack = amount - toPouch;
        }
        Item[] with(Item... others) {
            if (toBackpack <= 0) return others;
            Item[] out = new Item[others.length + 1]; out[0] = new Item(COINS, toBackpack);
            System.arraycopy(others, 0, out, 1, others.length); return out;
        }
        boolean current() { return Native950MoneyPouch.total(p) == pouch; }
        void credit() { if (toPouch > 0) p.setMoneyPouchValue(pouch + toPouch); }
    }
    static Coins coins(Player p, int amount) { return new Coins(p, amount); }

    // ---- Gerrant's white apron (world spawn 1005 at 3016,3229) -------------------------------------------------------
    @Override public boolean canTake(Player p, FloorItem item) {
        if (item == null || item.getId() != WHITE_APRON || item.getTile() == null || !item.getTile().matches(GERRANT_APRON)) return true;
        if (p.getInventory().getNumberOf(WHITE_APRON) > 0) { p.sendMessage("You already have one of those."); return false; }
        return true;
    }
    @Override public void taken(Player p, FloorItem item) {
        if (item != null && item.getId() == WHITE_APRON && item.getTile() != null && item.getTile().matches(GERRANT_APRON))
            p.sendMessage("You take an apron. It feels freshly starched and smells of laundry.");
    }

    // ================================================================================================ rum leaving Karamja
    /**
     * Karamja's surface on every plane, as a polygon drawn through the sea around the island (tile centres tested):
     * Brimhaven with its west shore and islet, Musa Point, the volcano, Tai Bwo Wannai, Shilo Village, Cairn Isle, the
     * Kharazi jungle, the Herblore Habitat and the Ship Yard, plus Crandor, which the Dragon Slayer secret wall (2836,9600)
     * joins to the volcano dungeon. Rimmington, Port Sarim, Mudskipper Point, Entrana and the Ardougne/Feldip coasts lie
     * outside. Drawn from the 950 map's walkable components (tools/quests100/pirates/IslandProbe.java); the acceptance
     * proves on the cache that no plane-0 walk step in x 2624-3071, y 2816-3391 crosses it (upper planes over the sea have no
     * clip data, so they are not checked).
     */
    static final int[] ISLAND_X = {2720, 2720, 2695, 2695, 2684, 2684, 2686, 2805, 2805, 2872, 2876, 2912, 2940, 2975, 2975, 3012, 3012},
            ISLAND_Y = {2870, 3135, 3142, 3195, 3200, 3232, 3262, 3262, 3318, 3318, 3228, 3200, 3180, 3160, 3100, 3070, 2870};
    /**
     * Karamja's underground and TzHaar, {x0, y0, x1, y1} on every plane: the volcano dungeon with Elvarg's lair under
     * Crandor (rocks 492 / rope 1764, hole 25154 / rope 25213), the Brimhaven Agility Arena (ladder 3617, plane 3), the
     * Brimhaven Dungeon (exit 77421), the adamant dragon dungeon (entrance 97054, world map area 680) and TzHaar
     * (entrance 68134 by the volcano). The acceptance floods every tile walkable from those passages' arrival tiles
     * and requires each to be inside.
     */
    static final int[] TZHAAR_BOX = {4544, 5056, 4799, 5183};
    static final int[][] UNDERGROUND = {{2816, 9536, 2879, 9663}, {2752, 9536, 2815, 9599}, {2624, 9408, 2751, 9599},
            {4480, 6016, 4543, 6103}, TZHAAR_BOX};

    /** True on Karamja's surface (any plane), its underground or TzHaar. */
    static boolean karamja(int x, int y, int plane) {
        for (int[] b : UNDERGROUND) if (x >= b[0] && x <= b[2] && y >= b[1] && y <= b[3]) return true;
        if (y < ISLAND_Y[0] || y > 3318) return false;
        boolean inside = false;                                            // crossing number, tile centre (x + .5, y + .5)
        for (int i = 0, j = ISLAND_X.length - 1; i < ISLAND_X.length; j = i++) {
            int yi = ISLAND_Y[i], yj = ISLAND_Y[j];
            if ((yi > y) == (yj > y)) continue;                           // y + .5 is between yi and yj exactly when this differs
            double cx = ISLAND_X[i] + (y + 0.5 - yi) * (double) (ISLAND_X[j] - ISLAND_X[i]) / (yj - yi);
            if (x + 0.5 < cx) inside = !inside;
        }
        return inside;
    }
    static boolean tzhaar(int x, int y) { return x >= TZHAAR_BOX[0] && x <= TZHAAR_BOX[2] && y >= TZHAAR_BOX[1] && y <= TZHAAR_BOX[3]; }
    /** A move no walk or run step makes: a plane change or more than two tiles in one tick (teleport, stairs, transport). */
    static boolean jump(int fromX, int fromY, int fromPlane, int x, int y, int plane) {
        return plane != fromPlane || Math.abs(x - fromX) > 2 || Math.abs(y - fromY) > 2;
    }
    static final String RUM_BROKEN = "Your Karamjan rum gets broken and spilled.", RUM_GONE = "Why is the rum gone?";
    /**
     * Transcript "Teleporting with Karamja rum in backpack" / wiki Karamjan rum: a bottle carried off Karamja any way but the
     * ferry (whose customs owner confiscates it first) breaks. Only a jump can leave the island - walking never breaks the
     * rum - and moves between Karamja's surface, its upper floors, its underground and TzHaar keep it. Wiki: "The high
     * temperatures in the volcano around TzHaar will make the bottles explode ... whilst the quest is active".
     */
    @Override public void afterMovement(Player p, int fromX, int fromY, int fromPlane) {
        int x = p.getX(), y = p.getY(), plane = p.getPlane();
        if (!jump(fromX, fromY, fromPlane, x, y, plane) || p.getInventory().getNumberOf(RUM) <= 0) return;
        if (tzhaar(x, y) && !tzhaar(fromX, fromY) && valid(p) && stage(p) >= STARTED && stage(p) < COMPLETE) p.getTemporaryAttributtes().put(RUM_BREAKS, RUM_GONE);
        else if (karamja(fromX, fromY, fromPlane) && !karamja(x, y, plane)) p.getTemporaryAttributtes().put(RUM_BREAKS, RUM_BROKEN);
    }
    @Override public void playerTick(Player p) {
        Object pending = p.getTemporaryAttributtes().get(RUM_BREAKS);
        if (pending == null || !Native950QuestReach.ready(p)) return;
        p.getTemporaryAttributtes().remove(RUM_BREAKS);
        BooleanSupplier still = RUM_GONE.equals(pending) ? () -> tzhaar(p.getX(), p.getY()) : () -> !karamja(p.getX(), p.getY(), p.getPlane());
        int n = p.getInventory().getNumberOf(RUM);
        if (n > 0 && still.getAsBoolean() && Native950QuestExchange.exchange(p, new Item[]{new Item(RUM, n)}, new Item[0], () -> 0L, still, () -> { }))
            p.sendMessage((String) pending);
    }

    // ================================================================================================ guide
    @Override public void onLogin(Player p) {
        int s = stage(p);
        if (s >= STARTED && s < COMPLETE) refreshGuide(p);
    }
    @Override public void onLogout(Player p) { Native950QuestGuide.clearIfOwned(p, KEY); }

    @Override protected Native950QuestGuide.Target guideTarget(Player p) {
        int s = stage(p), f = questFlags(p);
        if (s == STARTED) {
            if (p.getInventory().getNumberOf(RUM) > 0)
                return Native950QuestGuide.Target.npc(FRANK_TILE, "Bring the Karamjan rum to Redbeard Frank.", FRANK);
            if ((f & RUM_SHIPPED) != 0) {
                if ((f & HIRED) != 0)
                    return Native950QuestGuide.Target.object(WYDIN_CRATE_TILE, WYDIN_CRATE, "Search Wydin's back-room crate for your rum.");
                return Native950QuestGuide.Target.npc(WYDIN_TILE, "Talk to Wydin to retrieve your smuggled rum.", WYDIN);
            }
            if ((f & RUM_STASHED) != 0) {
                if (bananas(f) < CRATE_CAPACITY)
                    return Native950QuestGuide.Target.object(LUTHAS_CRATE_TILE, LUTHAS_CRATE,
                            "Fill Luthas' crate with bananas to cover the rum.");
                return Native950QuestGuide.Target.npc(LUTHAS_TILE, "Talk to Luthas to ship the export crate.", LUTHAS);
            }
            if ((f & EMPLOYED) != 0)
                return Native950QuestGuide.Target.npc(ZEMBO_TILE, "Buy Karamjan rum from Zembo on Musa Point.", ZEMBO, ZEMBO_RETAIL);
            return Native950QuestGuide.Target.npc(LUTHAS_TILE, "Talk to Luthas for work smuggling rum off Karamja.", LUTHAS);
        }
        if (s == KEY_GIVEN)
            return Native950QuestGuide.Target.object(CHEST_TILE, HECTOR_CHEST, "Open One-Eyed Hector's chest with the key.");
        if (s == MESSAGE_READ) {
            if (Native950QuestExchange.owns(p, MESSAGE))
                return Native950QuestGuide.Target.tile(X_SPOT, "Dig at the X in Falador Park with the pirate message.");
            return Native950QuestGuide.Target.npc(FRANK_TILE, "Talk to Redbeard Frank about the chest key.", FRANK);
        }
        return null;
    }
}
