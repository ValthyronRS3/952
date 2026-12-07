package com.rs.game.player.client;

import com.rs.cache.loaders.ItemDefinitions;
import com.rs.cache.loaders.NPCDefinitions;
import com.rs.cache.loaders.ObjectDefinitions;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import static com.rs.game.player.client.Native950QuestScript.*;

/**
 * Helping Laniakea (miniquest): RS3 wiki <a href="https://runescape.wiki/w/Helping_Laniakea_(miniquest)">Helping Laniakea
 * (miniquest)</a>, its Quick guide and Transcript:Helping Laniakea (miniquest), read 12 Oct 2026.
 *
 * <p>The cache quest is catalogue key 298, definition 461, named "Helping Laniakea" (0 quest points, a miniquest). Its
 * only variable is varbit 44190 (varp 8644 bits 0-1): 0 not started, 1 started, 2 still in progress, 3 completed.
 * That same varbit is the mucky water's multiloc (113915): 0 and 3 draw 113916 (no options) and 1 and 2 draw 113917
 * (Wash). Stage 2 is the catch: the water stays usable until the fugu is handed over.
 *
 * <p>The five gathering objects and Laniakea, Eliza, Alpheus and the strange bird already stand in the world. The
 * strange fishing spot does not: the wiki pin (3736, 4351) converts into this cache as 5272, 2431, which is not a
 * free floor tile, so the spot stands on the nearest free shore tile, 5279, 2431. The base-camp Town Hall is not
 * built by this port; Eliza and Alpheus already stand at the camp and take the block of stone whenever it is brought
 * to them. The cache states no skill requirement. Ironman Hunter 75 and Slayer 55 on the wiki are how an ironman
 * obtains raw arcane apoterrasaur meat (47948), which this miniquest only consumes. The cooked meat is 47950.
 */
final class Native950QHelpingLaniakea extends Native950QuestBase {
    static final int KEY = 298, DEFINITION = 461, VARBIT = 44190, STARTED = 1, CAUGHT = 2, COMPLETE = 3;
    static final int LANIAKEA = 26558, ALPHEUS = 26427, ELIZA = 26429, BIRD = 26571, SPOT = 26464;
    static final int FEATHER = 48064, SPRING = 48065, ARBUCK = 48066, HERBY = 48067, LURE = 48068, ROD = 48069,
            VINE = 48070, STONE = 48071, DIRTY = 48072, STICK = 48073, FUGU = 48074, TOTEM = 48123, MEAT = 47948;
    static final int CRATE = 113911, VINES = 113912, ROCK = 113913, FOLIAGE = 113914, WATER = 113915,
            WATER_PLAIN = 113916, WATER_WASH = 113917;
    static final String POISONS = "Tell me about your poisons.", ROCK_TOPIC = "I found this strange rock.",
            STICK_TOPIC = "About this dirty stick.", NO_SPACE = "You don't have enough space in your backpack.",
            NOTHING = "Nothing interesting happens.", MISSING = "I think I'm missing something to make this fishing lure.";
    static final WorldTile LANIAKEA_CAMP = new WorldTile(5460, 2354, 0), LANIAKEA_RUINS = new WorldTile(5668, 2138, 0),
            ALPHEUS_TILE = new WorldTile(5431, 2333, 0), ELIZA_TILE = new WorldTile(5432, 2334, 0),
            BIRD_TILE = new WorldTile(5487, 2096, 0),
            // Wiki pin 3736,4351 is 5272,2431 here, open water. Nearest free shore tile.
            SPOT_TILE = new WorldTile(5279, 2431, 0);
    static final int CRATE_X = 5335, CRATE_Y = 2190, VINES_X = 5668, VINES_Y = 2407, ROCK_X = 5672, ROCK_Y = 2110,
            FOLIAGE_X = 5630, FOLIAGE_Y = 2449, WATER_X = 5429, WATER_Y = 2333;
    private static final List<Native950QuestSpawns.Spawn> SPAWNS = Collections.singletonList(
            Native950QuestSpawns.at(SPOT, SPOT_TILE.getX(), SPOT_TILE.getY(), 0));

    Native950QHelpingLaniakea() { super(KEY, DEFINITION, "Helping Laniakea"); }

    @Override protected boolean legal(int stage, int flags) {
        return flags == 0 && (stage == 0 || stage == STARTED || stage == CAUGHT || stage == COMPLETE);
    }
    @Override public int[] completedState() { return new int[]{COMPLETE, Native950QuestRewards.DELIVERED}; }
    @Override public WorldTile devTile() { return new WorldTile(5461, 2354, 0); }
    @Override public List<Native950QuestSpawns.Spawn> spawns() { return SPAWNS; }
    @Override protected String owedLine(Player p) { return "Make room in your backpack, then collect the totem piece from Laniakea."; }

    boolean progress(Player p) { return at(p, STARTED) || at(p, CAUGHT); }
    boolean washable(Player p) { return progress(p); }
    static boolean held(Player p, int id) { return Native950QuestExchange.ordinaryHeld(p, id, 1); }
    static boolean owns(Player p, int id) { return Native950QuestExchange.owns(p, id); }
    static boolean lureParts(Player p) { return held(p, FEATHER) && held(p, SPRING) && held(p, HERBY); }
    static boolean tackle(Player p) { return held(p, ROD) && held(p, LURE); }

    @Override protected List<String> journal(Player p, int stage, int flags) {
        if (stage == 0) return Arrays.asList("Laniakea at Anachronia's base camp needs a strong poison.", "I can offer to help her catch a fugu.");
        if (stage == COMPLETE) return Arrays.asList("<col=ffcc66>QUEST COMPLETE!</col>", "I caught a fugu for Laniakea so she could make a potent poison.", "She gave me the middle piece of a Totem of Intimidation.");
        if (stage == CAUGHT) return Arrays.asList("I caught a fugu in the warm water west of the volcano.", "I should take it to Laniakea.");
        return Arrays.asList("Laniakea needs a fugu. A normal rod will not do.", "I need an old spring, a shimmering feather, a jungle vine,", "a block of stone and an ancient arbuck from around Anachronia.", "Eliza or Alpheus can break the stone open, and the mucky water", "at the base camp will clean what is inside it.");
    }

    // ---- who -------------------------------------------------------------------------------------------------
    static boolean camp(NPC n) { return home(n, LANIAKEA_CAMP) || home(n, LANIAKEA_RUINS); }
    static boolean home(NPC n, WorldTile t) {
        WorldTile h = n.getRespawnTile();
        return h != null && h.matches(t) && n.getPlane() == t.getPlane() && n.withinDistance(t, 4);
    }
    boolean laniakea(NPC n) { return n != null && n.getId() == LANIAKEA && camp(n); }
    boolean archaeologist(NPC n) {
        return n != null && (n.getId() == ALPHEUS && home(n, ALPHEUS_TILE) || n.getId() == ELIZA && home(n, ELIZA_TILE));
    }
    boolean bird(NPC n) { return n != null && n.getId() == BIRD && home(n, BIRD_TILE); }
    boolean spot(NPC n) { return n != null && n.getId() == SPOT && home(n, SPOT_TILE); }
    static boolean at(WorldObject o, int id, int x, int y) { return o != null && o.getId() == id && o.getX() == x && o.getY() == y && o.getPlane() == 0; }
    static boolean crate(WorldObject o) { return at(o, CRATE, CRATE_X, CRATE_Y); }
    static boolean vines(WorldObject o) { return at(o, VINES, VINES_X, VINES_Y); }
    static boolean rock(WorldObject o) { return at(o, ROCK, ROCK_X, ROCK_Y); }
    static boolean foliage(WorldObject o) { return at(o, FOLIAGE, FOLIAGE_X, FOLIAGE_Y); }
    static boolean water(WorldObject o) { return at(o, WATER, WATER_X, WATER_Y); }
    static boolean gathering(WorldObject o) { return crate(o) || vines(o) || rock(o) || foliage(o); }

    int waterForm(Player p) { return washable(p) ? WATER_WASH : WATER_PLAIN; }

    @Override public int[] npcIds() { return new int[]{LANIAKEA, ALPHEUS, ELIZA, BIRD, SPOT}; }
    @Override public int[] objectIds() { return new int[]{CRATE, VINES, ROCK, FOLIAGE, WATER}; }
    @Override public int[] itemIds() { return new int[]{FEATHER, SPRING, ARBUCK, HERBY, LURE, ROD, VINE, STONE, DIRTY, STICK, FUGU, MEAT}; }

    @Override public boolean matches(WorldObject o, int clickedId, Player p) { return water(o) && p != null && clickedId == waterForm(p); }

    @Override public boolean handlesNpc(Player p, NPC n, int option) {
        if (p == null || n == null) return false;
        String label = n.getNative950MenuOption(option);
        if (laniakea(n)) return "Talk to".equalsIgnoreCase(label);
        if (bird(n)) return "Inspect".equalsIgnoreCase(label);
        if (spot(n)) return "Fish".equalsIgnoreCase(label);
        return archaeologist(n) && "Talk to".equalsIgnoreCase(label) && progress(p) && (held(p, STONE) || held(p, DIRTY));
    }
    @Override public String topic(Player p, NPC n) {
        if (laniakea(n)) return POISONS;
        if (!archaeologist(n) || !progress(p)) return null;
        if (held(p, STONE)) return ROCK_TOPIC;
        return held(p, DIRTY) ? STICK_TOPIC : null;
    }
    @Override public void interactNpc(Player p, NPC n, int option) {
        if (!handlesNpc(p, n, option) || !Native950QuestReach.nearNpc(p, n)) return;
        verifyCacheBindings();
        if (bird(n)) { inspectBird(p, n); return; }
        if (spot(n)) { fish(p, n); return; }
        Native950QHelpingLaniakeaDialogue.open(this, p, n);
    }
    @Override public boolean acceptsItemOnNpc(Player p, NPC n, int itemId) { return laniakea(n) && itemId == FUGU; }
    @Override public void useItemOnNpc(Player p, NPC n, int slot, int itemId) {
        if (!acceptsItemOnNpc(p, n, itemId) || !Native950QuestReach.nearNpc(p, n) || !held(p, FUGU)) return;
        verifyCacheBindings();
        if (progress(p)) Native950QHelpingLaniakeaDialogue.finish(this, p, n);
        else p.sendMessage(NOTHING);
    }

    @Override public boolean acceptsObject(Player p, WorldObject o, int option) {
        if (p == null || option != 1) return false;
        if (gathering(o)) return true;
        return water(o) && washable(p);
    }
    @Override public void useObject(Player p, WorldObject o, int option) {
        if (!acceptsObject(p, o, option) || !Native950QuestReach.beside(p, o)) return;
        verifyCacheBindings();
        if (crate(o)) gather(p, o, SPRING, owns(p, LURE), "I made a lure with one of these springs, I don't need another.",
                owns(p, SPRING), "I already have one of these springs sitting around somewhere, I don't need another.",
                "Perfect, a spring. It looks strong enough that I can use this as the base for the fishing lure.");
        else if (vines(o)) gather(p, o, VINE, owns(p, ROD), "I made a fishing rod with some of these vines, I don't need another.",
                owns(p, VINE), "I already have one of these vines sitting around somewhere, I don't need another.",
                "This vine is pretty strong. I bet I could use this as a fishing line.");
        else if (rock(o)) gather(p, o, STONE, owns(p, ROD), "I made a fishing rod from one of these rocks, I don't think I need another.",
                owns(p, STONE) || owns(p, DIRTY) || owns(p, STICK), "I already have one of these sitting around somewhere, I don't think I need another.",
                "There's a strange looking rock here. I wonder if the Archaeologists back at camp can tell me anything about it?");
        else if (foliage(o)) gather(p, o, ARBUCK, owns(p, LURE), "I have already made a lure from one of these herbs, I don't need another.",
                owns(p, HERBY), "I already have the herby meat I need to make the fishing lure, I don't need another.",
                owns(p, ARBUCK) ? "I already have one of these herbs sitting around somewhere, I don't need another." : null,
                "This is one old looking herb, it really smells. I wonder if I could use this with some meat to make the fishing lure Laniakea said I needed.");
        else if (water(o)) wash(p, o, -1);
    }
    @Override public boolean acceptsItemOnObject(Player p, WorldObject o, int itemId) { return p != null && (gathering(o) || water(o)); }
    @Override public void useItemOnObject(Player p, WorldObject o, int slot, int itemId) {
        if (!acceptsItemOnObject(p, o, itemId) || !Native950QuestReach.beside(p, o)) return;
        verifyCacheBindings();
        if (water(o) && washable(p)) wash(p, o, itemId);
        else p.sendMessage(NOTHING);
    }

    private void gather(Player p, WorldObject o, int item, boolean crafted, String craftedLine, boolean owned, String ownedLine, String found) {
        gather(p, o, item, crafted, craftedLine, owned, ownedLine, owned ? ownedLine : null, found);
    }
    /** {@code blocked} non-null means the player already has this piece (or what it became) and is told {@code blocked}. */
    private void gather(Player p, WorldObject o, int item, boolean crafted, String craftedLine, boolean owned, String ownedLine, String blocked, String found) {
        if (!progress(p)) { p.sendMessage(NOTHING); return; }
        String have = crafted ? craftedLine : owned ? ownedLine : blocked;
        if (have != null) { say(p, () -> Native950QuestReach.beside(p, o), me(have)); return; }
        if (p.getInventory().getFreeSlots() < 1) { p.sendMessage(NO_SPACE); return; }
        say(p, () -> Native950QuestReach.beside(p, o) && progress(p),
                act(() -> progress(p) && !owns(p, item) && Native950QuestReach.beside(p, o)
                        && Native950QuestExchange.exchange(p, new Item[0], new Item[]{new Item(item, 1)}, () -> word(p),
                        () -> progress(p) && !owns(p, item) && Native950QuestReach.beside(p, o) && p.getInventory().getFreeSlots() > 0, () -> {})
                        ? null : steps(END)),
                me(found));
    }

    private void wash(Player p, WorldObject o, int used) {
        if (!washable(p)) { p.sendMessage(NOTHING); return; }
        if (used != -1 && used != DIRTY || !held(p, DIRTY)) {
            say(p, () -> Native950QuestReach.beside(p, o), me("I don't have anything I can clean in here."));
            return;
        }
        say(p, () -> Native950QuestReach.beside(p, o) && washable(p),
                act(() -> washable(p) && held(p, DIRTY) && Native950QuestReach.beside(p, o)
                        && Native950QuestExchange.exchange(p, new Item[]{new Item(DIRTY, 1)}, new Item[]{new Item(STICK, 1)}, () -> word(p),
                        () -> washable(p) && held(p, DIRTY) && Native950QuestReach.beside(p, o), () -> {})
                        ? null : steps(END)),
                me("Wow, thats one clean stick!"));
    }

    private void inspectBird(Player p, NPC n) {
        if (!progress(p)) { say(p, () -> Native950QuestReach.nearNpc(p, n), me("I don't see anything here that could be of any use to me.")); return; }
        gatherNpc(p, n, FEATHER, owns(p, LURE), "I made a lure with one of these feathers, I don't need another.",
                owns(p, FEATHER), "I already have one of these feathers sitting around somewhere, I don't need another.",
                "I bet I could use this to make my fishing lure more attractive for the fish Laniakea has asked me to catch.");
    }
    private void gatherNpc(Player p, NPC n, int item, boolean crafted, String craftedLine, boolean owned, String ownedLine, String found) {
        String have = crafted ? craftedLine : owned ? ownedLine : null;
        if (have != null) { say(p, () -> Native950QuestReach.nearNpc(p, n), me(have)); return; }
        if (p.getInventory().getFreeSlots() < 1) { p.sendMessage(NO_SPACE); return; }
        say(p, () -> Native950QuestReach.nearNpc(p, n) && progress(p),
                act(() -> progress(p) && !owns(p, item) && Native950QuestReach.nearNpc(p, n)
                        && Native950QuestExchange.exchange(p, new Item[0], new Item[]{new Item(item, 1)}, () -> word(p),
                        () -> progress(p) && !owns(p, item) && Native950QuestReach.nearNpc(p, n) && p.getInventory().getFreeSlots() > 0, () -> {})
                        ? null : steps(END)),
                me(found));
    }

    private void fish(Player p, NPC n) {
        java.util.function.BooleanSupplier here = () -> Native950QuestReach.nearNpc(p, n) && spot(n);
        if (valid(p) && stage(p) >= COMPLETE) { say(p, here, me("I've already caught a Fugu for Laniakea, I don't think I need another.")); return; }
        if (!progress(p) || !tackle(p)) { say(p, here, me("Something very odd is swimming down there, I don't think I should take a look.")); return; }
        if (owns(p, FUGU)) { say(p, here, me("I've already caught a Fugu, I don't think I need another.")); return; }
        if (p.getInventory().getFreeSlots() < 1) { p.sendMessage(NO_SPACE); return; }
        int next = at(p, STARTED) ? CAUGHT : stage(p);
        say(p, here,
                act(() -> progress(p) && tackle(p) && !owns(p, FUGU) && here.getAsBoolean()
                        && Native950QuestExchange.exchange(p, new Item[0], new Item[]{new Item(FUGU, 1)}, () -> word(p),
                        () -> progress(p) && tackle(p) && !owns(p, FUGU) && here.getAsBoolean() && p.getInventory().getFreeSlots() > 0,
                        () -> { if (legalRow(next, 0)) set(p, next, 0); })
                        ? null : steps(END)),
                me("Wow, I caught that quick. It's not a very pretty looking fish."));
    }

    static boolean questItem(int id) {
        switch (id) {
            case FEATHER: case SPRING: case ARBUCK: case HERBY: case LURE: case ROD: case VINE: case STONE: case DIRTY: case STICK: case FUGU:
                return true;
            default: return false;
        }
    }
    static boolean lurePart(int id) { return id == FEATHER || id == SPRING || id == HERBY; }
    @Override public boolean handlesPair(Player p, int a, int b) {
        if (a == b) return false;
        if (a == MEAT && b == ARBUCK || a == ARBUCK && b == MEAT) return true;
        return questItem(a) && questItem(b);
    }
    @Override public boolean combine(Player p, int slotA, int idA, int slotB, int idB) {
        if (!handlesPair(p, idA, idB) || !Native950QuestReach.ready(p)) return false;
        verifyCacheBindings();
        if (!progress(p)) { p.sendMessage(NOTHING); return false; }
        if (idA == ARBUCK && idB == MEAT || idA == MEAT && idB == ARBUCK) return make(p, new Item[]{new Item(ARBUCK, 1), new Item(MEAT, 1)}, HERBY,
                () -> held(p, ARBUCK) && held(p, MEAT), "Wow, that meat smells, I'm not sure if it's a vile or pleasant smell. Regardless, this should work as bait for the fishing lure.");
        if (idA == STICK && idB == VINE || idA == VINE && idB == STICK) return make(p, new Item[]{new Item(STICK, 1), new Item(VINE, 1)}, ROD,
                () -> held(p, STICK) && held(p, VINE), "Perfect, this rod is just what I need to catch the fish for Laniakea.");
        if (lurePart(idA) && lurePart(idB)) {
            if (!lureParts(p)) { say(p, () -> Native950QuestReach.ready(p), me(MISSING)); return false; }
            return make(p, new Item[]{new Item(FEATHER, 1), new Item(SPRING, 1), new Item(HERBY, 1)}, LURE, () -> lureParts(p),
                    "That is one good looking fishing lure! I think?");
        }
        p.sendMessage(NOTHING);
        return false;
    }
    private boolean make(Player p, Item[] consumed, int product, java.util.function.BooleanSupplier holds, String line) {
        if (!holds.getAsBoolean()) { p.sendMessage(NOTHING); return false; }
        if (!Native950QuestExchange.exchange(p, consumed, new Item[]{new Item(product, 1)}, () -> word(p),
                () -> progress(p) && holds.getAsBoolean(), () -> {})) return false;
        say(p, () -> Native950QuestReach.ready(p), me(line));
        return true;
    }

    /** Hands the fugu over. The totem replaces it, so a full backpack still has room. */
    boolean finish(Player p, NPC n) {
        if (!progress(p) || !held(p, FUGU) || !laniakea(n) || !Native950QuestReach.nearNpc(p, n)) return false;
        boolean done = Native950QuestExchange.exchange(p, new Item[]{new Item(FUGU, 1)}, new Item[]{new Item(TOTEM, 1)}, () -> word(p),
                () -> progress(p) && held(p, FUGU) && laniakea(n) && Native950QuestReach.nearNpc(p, n),
                () -> set(p, COMPLETE, Native950QuestRewards.DELIVERED));
        if (!done) { p.sendMessage("You cannot hand that over right now."); return false; }
        p.getDialogueManager().finishDialogue();
        Native950QuestRegistry.complete(p, KEY);
        return true;
    }

    private static void say(Player p, java.util.function.BooleanSupplier guard, Step... steps) {
        p.getDialogueManager().startDialogue(new Native950QuestScript(() -> steps(steps), guard));
    }

    @Override protected void verifyMore(Native950QuestCatalog.Quest q) {
        if (!varbit() || variable() != VARBIT || started() != STARTED || completed() != COMPLETE || q.points != 0 || !q.miniquest()
                || !q.skills.isEmpty() || !"Totem of Intimidation middle".equals(q.text(7823)))
            throw new IllegalStateException("Helping Laniakea cache definition changed");
        npc(LANIAKEA, "Laniakea", "Talk to");
        npc(ALPHEUS, "Alpheus", "Talk to");
        npc(ELIZA, "Eliza", "Talk to");
        npc(BIRD, "Strange bird", "Inspect");
        npc(SPOT, "Strange fishing spot", "Fish");
        item(FEATHER, "Shimmering feather"); item(SPRING, "Old spring"); item(ARBUCK, "Ancient arbuck"); item(HERBY, "Herby meat");
        item(LURE, "Custom fishing lure"); item(ROD, "Custom jungle fishing rod"); item(VINE, "Jungle vine"); item(STONE, "Block of stone");
        item(DIRTY, "Dirty stick"); item(STICK, "Immaculate jungle stick"); item(FUGU, "Fugu"); item(MEAT, "Raw arcane apoterrasaur meat");
        item(TOTEM, "Totem of Intimidation middle");
        object(CRATE, "Crate", "Search"); object(VINES, "Dense jungle vines", "Investigate"); object(ROCK, "Rock", "Investigate");
        object(FOLIAGE, "Strange foliage", "Investigate"); object(WATER_PLAIN, "Mucky water", null); object(WATER_WASH, "Mucky water", "Wash");
        ObjectDefinitions water = ObjectDefinitions.getObjectDefinitions(WATER);
        if (water.configFileId != VARBIT || water.transforms == null || water.transforms.length != 4
                || water.transforms[0] != WATER_PLAIN || water.transforms[1] != WATER_WASH || water.transforms[2] != WATER_WASH || water.transforms[3] != WATER_PLAIN)
            throw new IllegalStateException("Mucky water multiloc changed");
    }
    private static void npc(int id, String name, String option) {
        NPCDefinitions d = NPCDefinitions.getNPCDefinitions(id);
        if (d == null || !name.equals(d.name) || d.menuOptions == null || !option.equals(d.menuOptions[0]))
            throw new IllegalStateException("Helping Laniakea NPC " + id + " changed");
    }
    private static void item(int id, String name) {
        if (!name.equals(ItemDefinitions.getItemDefinitions(id).getName())) throw new IllegalStateException("Helping Laniakea item " + id + " changed");
    }
    private static void object(int id, String name, String option) {
        ObjectDefinitions d = ObjectDefinitions.getObjectDefinitions(id);
        if (d == null || !name.equals(d.name) || (option != null && (d.options == null || !option.equals(d.options[0]))))
            throw new IllegalStateException("Helping Laniakea object " + id + " changed");
    }
}
