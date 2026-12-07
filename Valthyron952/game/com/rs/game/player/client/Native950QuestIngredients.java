package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.ObjectDefinitions;
import com.rs.game.WorldObject;
import com.rs.game.item.Item;
import com.rs.game.player.Player;
import java.io.InputStream;
import java.security.MessageDigest;
import java.util.Properties;

/**
 * Native dairy cows, wheat fields, and the three floors of Mill Lane Mill.
 * Identities and the flour-bin varp are pinned to the installed cache. Inventory exchanges commit
 * atomically; the hopper and flour belong to the player, never to a globally replaced object.
 */
public final class Native950QuestIngredients {
    public static final int BUCKET = 1925, MILK = 1927, POT = 1931, FLOUR = 1933, WHEAT = 1947;
    private static final int FLOUR_VARP = 3193, BIN = 36880, EMPTY_BIN = 36879, FULL_BIN = 36878;
    private static final Object STATE_KEY = new Object();
    private static volatile boolean verified;
    private Native950QuestIngredients() { }

    private static State state(Player player) {
        Object prior = player.getTemporaryAttributtes().get(STATE_KEY);
        if (prior instanceof State) return (State) prior;
        State created = new State();
        player.getTemporaryAttributtes().put(STATE_KEY, created);
        return created;
    }
    /** {@code mill}: which mill's hopper holds the wheat this session, -1 when restored from a save (any). */
    private static final class State { boolean hopper; int flour; int mill = -1; }

    /**
     * r6/worldnav: every hopper / controls / flour-bin triple whose bin reads varp 3193. RS3 wiki
     * *Flour bin*: "All flour bins across Gielinor are linked", which is exactly what one per-player
     * varp shows at every bin. Placements are exact (id, tile, plane) from the 950 map
     * (tools/worldnav/WorldnavScan.java). Taverley (67770, varbit 16630 on varp 3259) and Harmony
     * Island (22493, varbit 9015 on varp 2084) read other variables and "Investigate" hoppers in
     * this cache, so they are not linked here.
     */
    static final class Mill {
        final String name; final int bin, binX, binY, empty, full, hopper, hopperX, hopperY, hopperPlane, controls, controlsX, controlsY;
        Mill(String name, int bin, int binX, int binY, int empty, int full, int hopper, int hopperX, int hopperY, int hopperPlane,
                int controls, int controlsX, int controlsY) {
            this.name = name; this.bin = bin; this.binX = binX; this.binY = binY; this.empty = empty; this.full = full;
            this.hopper = hopper; this.hopperX = hopperX; this.hopperY = hopperY; this.hopperPlane = hopperPlane;
            this.controls = controls; this.controlsX = controlsX; this.controlsY = controlsY;
        }
    }
    static final Mill[] MILLS = {
        new Mill("Mill Lane Mill", BIN, 3166, 3306, EMPTY_BIN, FULL_BIN, 70034, 3166, 3307, 2, 2718, 3165, 3305),
        new Mill("Cooks' Guild", 954, 3140, 3449, 24069, 24070, 24071, 3142, 3452, 2, 24072, 3141, 3453),
        new Mill("Zanaris", 52548, 2405, 4457, 52549, 52550, 70032, 2405, 4457, 1, 52552, 2404, 4456),
        new Mill("Mill Road Mill", 1781, 2632, 3383, 5792, 1782, 70035, 2632, 3384, 2, 2721, 2634, 3385),
        new Mill("Marigold Farm", 136461, 3567, 1499, 136463, 136462, 136460, 3567, 1500, 2, 136459, 3568, 1498),
    };
    /** The prized dairy cow in the Lumbridge cow field (RS3 wiki *Prized dairy cow*: milked with a bucket). */
    static final int PRIZED_COW = 137437;

    /** The mill a hopper, controls or flour-bin placement belongs to, or -1. */
    static int millOf(WorldObject object) {
        if (object == null) return -1;
        int id = object.getId(), x = object.getX(), y = object.getY(), plane = object.getPlane();
        for (int i = 0; i < MILLS.length; i++) {
            Mill m = MILLS[i];
            if (id == m.bin && x == m.binX && y == m.binY && plane == 0
                    || id == m.hopper && x == m.hopperX && y == m.hopperY && plane == m.hopperPlane
                    || id == m.controls && x == m.controlsX && y == m.controlsY && plane == m.hopperPlane) return i;
        }
        return -1;
    }
    public static int[] snapshot(Player player) {
        State s = state(player); return new int[]{s.hopper ? 1 : 0, s.flour};
    }
    public static void restore(Player player, int[] values) {
        if (values == null || values.length != 2 || values[0] < 0 || values[0] > 1
                || values[1] < 0 || values[1] > 30)
            throw new IllegalArgumentException("Invalid Mill Lane Mill progress");
        State s = state(player); s.hopper = values[0] == 1; s.flour = values[1]; s.mill = -1;
        player.getVarsManager().setVar(FLOUR_VARP, s.flour);
    }
    public static void refresh(Player player) {
        player.getVarsManager().forceSendVar(FLOUR_VARP, state(player).flour);
    }
    /**
     * QUESTS100 death seam: the hopper and flour-bin state lives in the temporary attributes that
     * {@code Entity.reset(true)} clears, and {@code Native950FeatureState.capture} rebuilds the saved MILL
     * field from it, so {@code Native950PotionEffects.snapshotAcrossReset} carries it across the reset.
     */
    public static Object snapshotAcrossReset(Player player) {
        return player == null ? null : player.getTemporaryAttributtes().get(STATE_KEY);
    }
    public static void restoreAfterReset(Player player, Object kept) {
        if (player != null && kept instanceof State) player.getTemporaryAttributtes().put(STATE_KEY, kept);
    }
    private static int kind(WorldObject object) {
        if (object == null || (object.getType() != 10 && object.getType() != 11)) return 0;
        int id = object.getId();
        if (id == 137442 || id == 137443 || id == PRIZED_COW) return 1;
        if (id == 313 || id >= 15506 && id <= 15508 || id >= 67266 && id <= 67268) return 2;
        int mill = millOf(object);
        if (mill < 0) return 0;
        if (id == MILLS[mill].hopper) return 3;
        if (id == MILLS[mill].controls) return 4;
        if (id == MILLS[mill].bin) return 5;
        return 0;
    }
    public static boolean accepts(Player player, WorldObject object, int option) {
        int kind = kind(object);
        if (kind == 0 || option < 1 || option > 5) return false;
        if (kind == 5) return option == 1 && state(player).flour > 0;
        String[] options = object.getDefinitions().options;
        String expected = kind == 1 ? "Milk" : kind == 2 ? "Pick" : kind == 3 ? "Fill" : "Operate";
        return options != null && option <= options.length && expected.equalsIgnoreCase(options[option - 1]);
    }
    /** Exact current transform child, for real client clicks which name the visible flour bin. */
    public static boolean matches(WorldObject object, int clickedId, Player player) {
        if (kind(object) != 5) return false;
        Mill mill = MILLS[millOf(object)];
        return clickedId == (state(player).flour > 0 ? mill.full : mill.empty);
    }
    public static boolean acceptsItem(WorldObject object, int itemId) {
        int kind = kind(object);
        return kind == 1 && itemId == BUCKET || kind == 3 && itemId == WHEAT || kind == 5 && itemId == POT;
    }
    public static void use(Player player, WorldObject object, int option) {
        if (accepts(player, object, option)) perform(player, object, -1);
    }
    public static void useItem(Player player, WorldObject object, int slot, int itemId) {
        if (!acceptsItem(object, itemId) || slot < 0 || slot >= 28) return;
        Item live = player.getInventory().getItem(slot);
        if (live == null || live.getId() != itemId) return;
        perform(player, object, slot);
    }
    private static void perform(Player player, WorldObject object, int slot) {
        if (!Native950Production.Recipe.ready(player) || !Native950Mining.current(object)
                || !Native950Mining.inReach(player, object)) return;
        verifyCacheBindings();
        State s = state(player);
        switch (kind(object)) {
            case 1:
                if (!exchange(player, slot, BUCKET, MILK)) {
                    player.sendMessage("You need an empty bucket to collect the milk."); return;
                }
                player.sendMessage(object.getId() == PRIZED_COW ? "You milk the prized dairy cow." : "You milk the dairy cow.");
                Native950LeaguesLumbridge.milked(player); break;
            case 2:
                if (!Native950Skilling.giveItem(player, WHEAT, 1)) {
                    player.sendMessage("You need room in your backpack for the wheat."); return;
                }
                player.sendMessage("You pick some wheat.");
                Native950LeaguesGlobal.wheat(player); break;
            case 3:
                if (s.hopper) { player.sendMessage("There is already wheat in the hopper. Operate the controls."); return; }
                if (s.flour >= 30) { player.sendMessage("Collect some flour from the bin before making more."); return; }
                if (!exchange(player, slot, WHEAT, -1)) { player.sendMessage("You need some wheat to fill the hopper."); return; }
                s.hopper = true; s.mill = millOf(object); player.sendMessage("You put the wheat into the hopper."); break;
            case 4:
                // The wheat is in the hopper it was put into; another mill's controls grind nothing.
                // A hopper restored from a save does not record its mill, so any mill grinds it.
                if (!s.hopper || s.mill >= 0 && s.mill != millOf(object)) { player.sendMessage("Put some wheat in the hopper first."); return; }
                if (s.flour >= 30) return;
                s.hopper = false; s.mill = -1; s.flour++; refresh(player);
                player.sendMessage("You operate the hopper controls. The wheat is ground into flour."); break;
            case 5:
                if (s.flour < 1) { player.sendMessage("The flour bin is empty."); return; }
                if (!exchange(player, slot, POT, FLOUR)) {
                    player.sendMessage("You need an empty pot to collect the flour."); return;
                }
                s.flour--; refresh(player); player.sendMessage("You fill your pot with flour.");
                Native950LeaguesGlobal.flour(player); break;
            default: return;
        }
    }
    private static boolean exchange(Player player, int slot, int input, int output) {
        Item[] produced = output < 0 ? new Item[0] : new Item[]{new Item(output, 1)};
        return slot < 0 ? Native950Skilling.exchange(player, new Item[]{new Item(input, 1)}, produced)
                : Native950Skilling.exchangeSlot(player, slot, input, 1, produced);
    }
    public static synchronized void verifyCacheBindings() {
        if (verified) return;
        if (!Cache.isFlatReadOnly()) throw new IllegalStateException("Quest ingredients require the paired cache");
        Properties pins = new Properties();
        try (InputStream in = Native950QuestIngredients.class.getResourceAsStream("/native950/quest-ingredients-950.properties")) {
            if (in == null) throw new IllegalStateException("Missing quest ingredient identity pins");
            pins.load(in);
            for (String key : pins.stringPropertyNames()) {
                String[] parts = key.split("\\.");
                int id = Integer.parseInt(parts[1]), index = "object".equals(parts[0]) ? 16 : 19;
                byte[] raw = Cache.STORE.getIndexes()[index].getFile(id >>> 8, id & 255);
                if (raw == null) throw new IllegalStateException("Missing ingredient identity " + key);
                StringBuilder hash = new StringBuilder();
                for (byte value : MessageDigest.getInstance("SHA-256").digest(raw)) hash.append(String.format("%02x", value & 255));
                if (!pins.getProperty(key).equals(hash.toString())) throw new IllegalStateException("Ingredient cache drift: " + key);
            }
            ObjectDefinitions bin = ObjectDefinitions.getObjectDefinitions(BIN);
            if (bin.configId != FLOUR_VARP || bin.transforms == null || bin.transforms.length != 32
                    || bin.transforms[0] != EMPTY_BIN || bin.transforms[30] != FULL_BIN)
                throw new IllegalStateException("Mill Lane flour-bin transform changed");
            // r6/worldnav: the linked mills and the prized cow are pinned in worldnav-950.properties.
            Native950WorldNav.verifyCacheBindings();
            for (Mill mill : MILLS) {
                ObjectDefinitions linked = ObjectDefinitions.getObjectDefinitions(mill.bin);
                if (linked.configId != FLOUR_VARP || linked.transforms == null || linked.transforms.length < 31
                        || linked.transforms[0] != mill.empty)
                    throw new IllegalStateException(mill.name + " flour bin is not on varp " + FLOUR_VARP);
                for (int value = 1; value <= 30; value++)
                    if (linked.transforms[value] != mill.full) throw new IllegalStateException(mill.name + " flour-bin state " + value + " changed");
                if (!"Hopper".equals(ObjectDefinitions.getObjectDefinitions(mill.hopper).name)
                        || !"Hopper controls".equals(ObjectDefinitions.getObjectDefinitions(mill.controls).name))
                    throw new IllegalStateException(mill.name + " hopper identity changed");
            }
            if (!"Prized dairy cow".equals(ObjectDefinitions.getObjectDefinitions(PRIZED_COW).name))
                throw new IllegalStateException("Prized dairy cow identity changed");
        } catch (Exception failure) { throw new IllegalStateException("Quest ingredient cache verification failed", failure); }
        verified = true;
    }
}