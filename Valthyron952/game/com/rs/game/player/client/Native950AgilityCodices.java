package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.ItemDefinitions;
import com.rs.cache.loaders.ObjectDefinitions;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.item.floor.FloorItem;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import java.nio.ByteBuffer;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.List;

/** RS3 Codex page: ten per island lap, one-time 25-page search, and 500/750-page lectern recipes. */
public final class Native950AgilityCodices {
    public static final int TAG = 186, LECTERN = 113677, PAGE = 47925;
    public static final int SEARCH_PAGES = 25, LAP_PAGES = 10;
    private static final int[] PRODUCTS = {47926, 47929, 47927, 47930};
    private static final String[] NAMES = {"Double Surge codex (untradeable)", "Double Escape codex (untradeable)", "Double Surge codex", "Double Escape codex"};
    private static final String[] HASHES = {
        "fe59457aae93b43c7484d502fb275ca8883777e80f96d451e4ad3dded45d002c",
        "a861ab125ce1162cce518dd88f8c4bc1a105f2178f72216e1913fdc7634f53dd",
        "886f558b1270879ceadfe9b5703fd2fab306d5382f76ec37ee3596dc0dd09d0e",
        "8e552790c8334eb2fab068fbd8c310915abb44812ececd3e723a3fad2e53e7f9"};
    private static Object store;
    private Native950AgilityCodices() { }

    /** v1: version byte, search-claimed byte, nonnegative pending page count. Unknown versions are retained. */
    static final class State {
        boolean valid = true, claimed;
        int pending;
        byte[] encode() { return ByteBuffer.allocate(6).put((byte) 1).put((byte) (claimed ? 1 : 0)).putInt(pending).array(); }
    }
    static State state(Player p) {
        State s = new State();
        byte[] data = p == null ? null : Native950FeatureState.stored(p).get(TAG);
        if (data == null) return s;
        if (data.length != 6 || data[0] != 1 || data[1] < 0 || data[1] > 1) { s.valid = false; return s; }
        s.claimed = data[1] == 1; s.pending = ByteBuffer.wrap(data, 2, 4).getInt();
        if (s.pending < 0) { s.valid = false; s.pending = 0; }
        return s;
    }
    private static void save(Player p, State s) {
        Native950FeatureState.put(p, TAG, !s.claimed && s.pending == 0 ? null : s.encode());
    }
    public static boolean searched(Player p) { State s = state(p); return s.valid && s.claimed; }
    public static int pendingPages(Player p) { State s = state(p); return s.valid ? s.pending : 0; }

    /** Record the earned entitlement before any inventory/controller decision can refuse delivery. */
    public static boolean completedLap(Player p) {
        if (p == null || !p.isNative950()) return false;
        State s = state(p);
        if (!s.valid || s.pending > Integer.MAX_VALUE - LAP_PAGES) return false;
        s.pending += LAP_PAGES; save(p, s); deliverPending(p); return true;
    }
    /** A full backpack places pages at the player's feet, as the Wiki describes. A refusal keeps saved credit. */
    public static boolean deliverPending(Player p) {
        if (p == null || !p.isNative950()) return false;
        State s = state(p);
        if (!s.valid) return false;
        if (s.pending == 0) return true;
        // Earned counters remain valid without an attached cache/container; only delivery needs item definitions.
        if (Cache.STORE == null || !Cache.isFlatReadOnly()) return false;
        verify();
        final int amount = s.pending;
        if (!p.getControlerManager().canAddInventoryItem(PAGE, amount)) return false;
        boolean floor = false;
        if (!Native950Skilling.giveItems(p, new Item[]{new Item(PAGE, amount)})) {
            // Preserve credit when no native container is attached (e.g. login/reset), not a fake floor payout.
            if (Native950Skilling.containers(p) == null || Native950Skilling.hasSpace(p, PAGE, amount)) return false;
            FloorItem item = World.addGroundItem(new Item(PAGE, amount), new WorldTile(p), p, true,
                    Native950Loot.PRIVATE_SECONDS, 2, Native950Loot.PUBLIC_SECONDS, false);
            if (item == null) return false;
            item.setPublicTransferAllowed(false); floor = true;
        }
        s.pending = 0; save(p, s);
        p.sendMessage("You receive " + amount + " codex pages." + (floor ? " As you have no inventory space, they've been placed at your feet." : ""));
        return true;
    }
    private static boolean lectern(WorldObject o) {
        return o != null && o.getId() == LECTERN && o.getX() == 5441 && o.getY() == 2330
                && o.getPlane() == 0 && o.getType() == 10 && o.getRotation() == 1;
    }
    public static boolean handlesObject(WorldObject o, int option) {
        if (!lectern(o) || (option != 1 && option != 2)) return false;
        verify(); return true;
    }
    private static boolean beside(Player p, WorldObject o) {
        return p != null && p.isNative950() && p.isActive() && !p.hasFinished() && !p.isDead()
                && !p.isLocked() && p.getNextWorldTile() == null && lectern(o) && Native950Mining.current(o)
                && p.getPlane() == o.getPlane() && p.withinDistance(o, 2);
    }
    public static void interact(Player p, WorldObject o, int option, Native950ProductionMenu menu) {
        if (!handlesObject(o, option) || !beside(p, o)) return;
        if (option == 2) { search(p, o); return; }
        deliverPending(p);
        List<Native950ProductionMenu.Choice> choices = new ArrayList<>();
        for (int i = 0; i < PRODUCTS.length; i++) {
            Native950Production.Recipe recipe = recipe(i).withGate(who -> beside(who, o) ? null : "You need to be beside the Anachronia lectern.");
            choices.add(new Native950ProductionMenu.Choice(recipe, count -> p.getActionManager().setAction(new Native950ProductionAction(recipe, count))));
        }
        menu.openChoices("Assemble an ability codex", choices);
    }
    static boolean search(Player p, WorldObject o) {
        if (!beside(p, o)) return false;
        State s = state(p);
        if (!s.valid) return false;
        if (s.claimed) { deliverPending(p); p.sendMessage("You find no more codex pages in the lectern."); return false; }
        if (s.pending > Integer.MAX_VALUE - SEARCH_PAGES) return false;
        s.claimed = true; s.pending += SEARCH_PAGES; save(p, s); deliverPending(p); return true;
    }
    static Native950Production.Recipe recipe(int index) {
        verify(); int pages = index < 2 ? 500 : 750;
        // No casting animation is asserted; the cache supplies the actual Make-X item models and ingredients.
        return new Native950Production.Recipe(NAMES[index], Skills.CRAFTING, 1, 10, -1, 0,
                new Item[]{new Item(PAGE, pages)}, new Item[]{new Item(PRODUCTS[index])});
    }
    public static boolean handlesItem(int id, String option) { return id == PAGE && "Convert".equalsIgnoreCase(option); }
    public static void convert(Player p) {
        p.sendMessage("You can assemble these pages into an ability codex at the lectern south-east of the Anachronia lodestone.");
    }
    public static synchronized void verify() {
        if (store == Cache.STORE && store != null) return;
        if (Cache.STORE == null || !Cache.isFlatReadOnly()) throw new IllegalStateException("Paired 950 cache required");
        pin(16, LECTERN, "57fdcbfc6551c1b61e0a4bbb0d757595d14d818ca5bca95cc474c91720c1d4bf");
        pin(19, PAGE, "09c8bc6204cdd116955e4e7513dc0ea7bddd2badd2af9b71da12bda9c9d54730");
        ObjectDefinitions o = ObjectDefinitions.getObjectDefinitions(LECTERN);
        if (!"Lectern".equals(o.name) || !"Study".equals(o.options[0]) || !"Search".equals(o.options[1])) throw new IllegalStateException("Anachronia lectern changed");
        if (!"Codex page".equals(ItemDefinitions.getItemDefinitions(PAGE).getName())) throw new IllegalStateException("Codex page changed");
        for (int i = 0; i < PRODUCTS.length; i++) {
            pin(19, PRODUCTS[i], HASHES[i]); ItemDefinitions d = ItemDefinitions.getItemDefinitions(PRODUCTS[i]);
            if (!NAMES[i].equals(d.getName()) || d.getCSOpcode(2655, -1) != PAGE || d.getCSOpcode(2665, -1) != (i < 2 ? 500 : 750)) throw new IllegalStateException("Codex recipe changed: " + PRODUCTS[i]);
        }
        store = Cache.STORE;
    }
    private static void pin(int index, int id, String expected) {
        byte[] raw = Cache.STORE.getIndexes()[index].getFile(id >>> 8, id & 255);
        try {
            if (raw == null) throw new IllegalStateException("Missing codex asset " + id);
            StringBuilder hash = new StringBuilder(); for (byte b : MessageDigest.getInstance("SHA-256").digest(raw)) hash.append(String.format("%02x", b & 255));
            if (!expected.equals(hash.toString())) throw new IllegalStateException("Changed codex asset " + id);
        } catch (java.security.NoSuchAlgorithmException e) { throw new IllegalStateException(e); }
    }
}