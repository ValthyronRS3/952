package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.ClientScriptMap;
import com.rs.cache.loaders.InventionDefinitions;
import com.rs.cache.loaders.ItemDefinitions;
import com.rs.game.Animation;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.game.player.actions.Action;

/**
 * The junk refiner (wiki: Junk refiner, Refined components).
 *
 * 100 junk becomes one refined component every 5 game ticks for 10 Invention experience; the device breaks
 * after a level-dependent number of components (9 below level 22, then one more per ten levels, capped at 20
 * at level 120). Level 5 Invention is required, which is what the cache recipe for item 36375 stores.
 * Produced-component counts travel on the used item; the old player counter is migrated once on use.
 */
public final class Native950InventionRefiner {
    public static final int NEW = 39659, REFINER = 36388, REFINED_ITEM = 36375, JUNK_PER_SET = 100;
    /** Items this class needs pinned: the device and the refined-component identity. */
    public static final int[] ITEMS = {NEW, REFINER, REFINED_ITEM};
    /** DB column 0 of the refined-components material row (DB row 484). */
    static final int REFINED_MATERIAL_ID = 141;
    static final double XP_PER_SET = 10.0;
    static final int LEVEL = 5;
    private static final String STATE = "native950.invention.refinerProgress";
    private static Object verifiedStore;

    private Native950InventionRefiner() {}

    public static int progress(Player p) {
        Object v = p.getTemporaryAttributtes().get(STATE);
        return v instanceof Integer ? validate((Integer) v) : 0;
    }

    public static int validate(int produced) {
        if (produced < 0 || produced > 20) throw new IllegalArgumentException("Invalid junk refiner progress");
        return produced;
    }

    public static void restore(Player p, int produced) { p.getTemporaryAttributtes().put(STATE, validate(produced)); }

    /** Wiki Junk refiner "Components per level"; boosts raise the count but never above 20. */
    public static int capacity(int level) { return level < 22 ? 9 : level < 30 ? 10 : Math.min(20, level / 10 + 8); }

    public static int capacity(Player p) { return capacity(p.getSkills().getLevel(Skills.INVENTION)); }

    public static int refinedMaterial() {
        int index = InventionDefinitions.getMaterialIndex(REFINED_MATERIAL_ID);
        return index < 0 || index >= Native950Invention.MATERIAL_SLOTS ? -1 : index;
    }

    public static boolean handlesItem(int itemId, String option) {
        return (itemId == REFINER || itemId == NEW) && ("Refine".equalsIgnoreCase(option) || "Check".equalsIgnoreCase(option));
    }

    public static void item(Player p, int slot, int itemId, String option) {
        if (p == null || !handlesItem(itemId, option) || slot < 0 || slot >= 28) return;
        Item held = p.getInventory().getItem(slot);
        if (held == null || held.getId() != itemId) return;
        if ("Check".equalsIgnoreCase(option)) {
            int done = produced(p, held);
            p.sendMessage(done < 0 ? "This junk refiner has invalid charge data." : "This junk refiner has produced " + done + " of " + capacity(p) + " refined components.");
            return;
        }
        open(p, slot);
    }

    /** The zero-charge old used item reads the legacy save counter until its first committed set. */
    static int produced(Player p, Item item) {
        if (item == null || !Native950ItemState.supported(item) || item.getInventionData() != null || item.getChargesData() != null) return -1;
        if (item.getId() == NEW) return item.getCharges() == 0 && item.getAttributes() == null ? 0 : -1;
        if (item.getId() != REFINER || item.getAmount() != 1 || item.getCharges() < 0 || item.getCharges() > 20) return -1;
        return item.getCharges() == 0 ? progress(p) : item.getCharges();
    }

    /** Cache category10741 is the native refined-components production card, not an inventory reward. */
    public static boolean open(Player p, int slot) {
        if (!Native950InventionScreens.live(p) || !Native950Invention.disassemblyReady(p) || slot < 0 || slot >= 28) return false;
        Item selected = p.getInventory().getItem(slot);
        if (produced(p, selected) < 0) return false;
        verifyCacheBindings();
        Native950ProductionMenu menu = p.getInterfaceManager().getNative950ProductionMenu();
        if (menu == null) return false;
        Item snapshot = Native950ItemState.copy(selected); WorldTile origin = new WorldTile(p);
        Object controller = p.getControlerManager().getControler(); io.netty.channel.Channel channel = p.getRealChannel();
        java.util.function.BooleanSupplier current = () -> Native950InventionScreens.live(p) && p.getRealChannel() == channel
            && controller == p.getControlerManager().getControler() && origin.matches(p)
            && p.getInventory().getItem(slot) == selected && Native950ItemState.same(selected, snapshot);
        Native950InventionScreens.closeAll(p); Native950InventionClientVars.sync(p);
        menu.openChoices("Refine junk", java.util.Collections.singletonList(Native950ProductionMenu.Choice.nativeProduct(
            "Refined components", REFINED_ITEM, () -> current.getAsBoolean() ? maximum(p, slot) : 0,
            () -> current.getAsBoolean() ? refusal(p, slot) : "The selected junk refiner has changed.",
            amount -> { if (current.getAsBoolean()) start(p, slot, amount); })));
        return menu.isNativeOpen();
    }

    static int maximum(Player p, int slot) {
        if (refusal(p, slot) != null) return 0;
        Item held = p.getInventory().getItem(slot);
        if (held.getId() == NEW && held.getAmount() > 1 && p.getInventory().getFreeSlots() == 0) return 0;
        int[] stock = Native950Invention.materials(p);
        return Math.min(capacity(p) - produced(p, held), Math.min(stock[Native950Invention.JUNK_SLOT] / JUNK_PER_SET,
            Native950Invention.materialCap(refinedMaterial()) - stock[refinedMaterial()]));
    }

    public static boolean start(Player p, int slot) { return start(p, slot, 20); }
    static boolean start(Player p, int slot, int amount) {
        if (p == null || Cache.STORE == null || amount < 1 || amount > 20) return false;
        verifyCacheBindings();
        String why = refusal(p, slot);
        if (why != null) { p.sendMessage(why); return false; }
        return p.getActionManager().setAction(new Refine(slot, amount));
    }

    static String refusal(Player p, int slot) {
        if (!Native950Invention.disassemblyReady(p)) return "Stand still to use the junk refiner.";
        String why = Native950Invention.requirement(p);
        if (why != null) return why;
        if (p.getSkills().getLevelForXp(Skills.INVENTION) < LEVEL) return "You need Invention level " + LEVEL + " to refine junk.";
        Item held = slot < 0 || slot > 27 ? null : p.getInventory().getItem(slot);
        if (produced(p, held) < 0) return "You need a junk refiner in your backpack.";
        if (refinedMaterial() < 0) return "Refined components are unavailable in this cache.";
        if (produced(p, held) >= capacity(p)) return "That junk refiner is spent.";
        if (Native950Invention.materials(p)[Native950Invention.JUNK_SLOT] < JUNK_PER_SET)
            return "You need " + JUNK_PER_SET + " junk in your component pouch to refine a set.";
        if (Native950Invention.materials(p)[refinedMaterial()] >= Native950Invention.materialCap(refinedMaterial()))
            return "Your refined components are at their storage cap.";
        return null;
    }

    private static final class Refine extends Action {
        int slot, remaining;
        Item selected, snapshot;
        WorldTile origin;
        Object controller;
        io.netty.channel.Channel channel;
        Refine(int slot, int amount) { this.slot = slot; remaining = amount; }
        public boolean start(Player p) {
            String why = refusal(p, slot);
            if (why != null) { p.sendMessage(why); return false; }
            selected = p.getInventory().getItem(slot); snapshot = Native950ItemState.copy(selected);
            origin = new WorldTile(p); channel = p.getRealChannel();
            controller = p.getControlerManager().getControler();
            setActionDelay(p, 1);
            return true;
        }
        public boolean process(Player p) {
            if (remaining <= 0 || p.getActionManager().getAction() != this || origin == null || !origin.matches(p)
                    || controller != p.getControlerManager().getControler() || channel != p.getRealChannel()
                    || p.getInventory().getItem(slot) != selected || !Native950ItemState.same(selected, snapshot)) return false;
            String why = refusal(p, slot);
            if (why != null) p.sendMessage(why);
            return why == null;
        }
        public int processWithDelay(Player p) {
            if (!process(p)) return -1;
            int refined = refinedMaterial(), done = produced(p, selected) + 1, legacy = progress(p);
            boolean migrating = selected.getId() == REFINER && selected.getCharges() == 0;
            int[] stock = Native950Invention.materials(p);
            boolean broken = done >= capacity(p);
            Item next = broken ? null : Native950ItemState.capture(selected).materialize(REFINER, 1);
            if (next != null) { next.setCharges(done); next.generateUUID(); }
            Native950Containers.EquipmentChange change = Native950Skilling.containers(p).prepareItemExchange(
                new int[]{slot}, new int[]{selected.getId()}, new int[]{1}, next == null ? new Item[0] : new Item[]{next});
            if (!p.getControlerManager().canDeleteInventoryItem(selected.getId(), 1)
                    || next != null && !p.getControlerManager().canAddInventoryItem(REFINER, 1)
                    || !process(p) || progress(p) != legacy || !java.util.Arrays.equals(stock, Native950Invention.materials(p))) return -1;
            if (change.commit().moved == 0) { p.sendMessage("You need backpack space to use this junk refiner."); return -1; }
            stock[Native950Invention.JUNK_SLOT] -= JUNK_PER_SET; stock[refined]++;
            Native950Invention.restoreMaterials(p, stock); remaining--;
            if (migrating) restore(p, 0);
            p.getSkills().addXp(Skills.INVENTION, XP_PER_SET);
            p.setNextAnimation(new Animation(27997));
            if (broken) { p.sendMessage("Your junk refiner has broken after producing " + done + " refined components."); return -1; }
            for (int i = 0; i < 28; i++) if (Native950ItemState.same(p.getInventory().getItem(i), next)) {
                slot = i; selected = p.getInventory().getItem(i); snapshot = Native950ItemState.copy(selected); return 4;
            }
            return -1;
        }
        public void stop(Player p) { p.setNextAnimation(new Animation(-1)); setActionDelay(p, 1); }
    }

    public static synchronized void verifyCacheBindings() {
        if (Cache.STORE == null || !Cache.isFlatReadOnly()) throw new IllegalStateException("Junk refiner requires the paired 950 cache");
        if (verifiedStore == Cache.STORE) return;
        for (int id : ITEMS) if (!Native950InventionPins.item(id)) throw new IllegalStateException("Junk refiner item " + id);
        int refined = refinedMaterial();
        if (refined < 0 || !"Refined components".equals(InventionDefinitions.getMaterialName(refined)))
            throw new IllegalStateException("Refined components material moved");
        // The cache's own conversion row is the authority for the level, XP, tick delay and the junk cost.
        ItemDefinitions d = ItemDefinitions.getItemDefinitions(REFINED_ITEM);
        if (d.getCSOpcode(2640, 0) != 27 || d.getCSOpcode(2645, 0) != LEVEL || d.getCSOpcode(2653, 1) != 1
                || d.getCSOpcode(2697, -1) != (int) (XP_PER_SET * 10) || d.getCSOpcode(5446, -1) != 5)
            throw new IllegalStateException("Refined components recipe changed");
        int junkCost = 0;
        for (int i = 0; i < 10; i++) {
            if (d.getCSOpcode(2655 + i, 0) != 36365) continue;
            int material = InventionDefinitions.getMaterialIndex(d.getCSOpcode(5456 + i, -1));
            if (material == Native950Invention.JUNK_SLOT) junkCost += d.getCSOpcode(2665 + i, 0);
        }
        if (junkCost != JUNK_PER_SET) throw new IllegalStateException("Refined components junk cost changed: " + junkCost);
        if (ClientScriptMap.getMap(10742).getSize() != 83) throw new IllegalStateException("Material enum size changed");
        verifiedStore = Cache.STORE;
    }
}
