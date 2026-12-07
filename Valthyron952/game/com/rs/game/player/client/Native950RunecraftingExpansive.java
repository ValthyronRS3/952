package com.rs.game.player.client;

import com.rs.game.Animation;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.game.player.actions.Action;
import java.nio.ByteBuffer;

/**
 * Creating the expansive pouch (RS3 wiki "Expansive pouch" creation process, 110 Runecrafting update, 3 March 2025).
 *
 * <ul>
 *   <li>Shielded pouch exterior 58454: use the sign of runic protection 58459 on any non-necrotic rune altar (Ourania included)
 *       with 1 royal dragon leather 24374, 2 dinosaur leather 48025 and 10 felt 50692; 105 Runecrafting, 250 ticks,
 *       1 XP every 5 ticks (50 XP).</li>
 *   <li>Expansive pouch cord 58455: use Ilme's thread 58458 on an elemental or catalytic altar (not Ourania, not necrotic) with
 *       100 magical thread 47661; 105, 250 ticks, 50 XP.</li>
 *   <li>Hungry dimensional pouch 58457: feed the hungry hood 58460 an empty small, medium, large, giant and massive pouch.
 *       Medium/large/giant must not be degraded; a degraded massive pouch is accepted. 105 Runecrafting.</li>
 *   <li>Sated dimensional pouch 58456: use unnoted runecrafting talismans on the hungry pouch until it is sated; the number is
 *       random (players report 2 to 54, average about 28), any mix of types, and only the needed amount is consumed.</li>
 *   <li>Sealed expansive pouch 58453: use any of the three components on an elemental or catalytic altar; 105, 500 ticks,
 *       1 XP every 5 ticks (100 XP).</li>
 *   <li>Bottomless expansive pouch 58452: Unseal the sealed pouch. APPROXIMATION: the wiki's large RuneSudoku puzzle has no
 *       native implementation, so Unseal opens the pouch directly.</li>
 *   <li>Expansive pouch 58451: mine rune essence with the bottomless pouch in the backpack; the essence is consumed and each
 *       mining action may finish the pouch (players report 3 to 44 actions).</li>
 * </ul>
 * The three altar processes can be interrupted and resumed; their progress, the talisman hunger and the mining count persist
 * in feature tag {@link #TAG}. Materials are taken when a process completes. The unpublished random counts are drawn
 * uniformly across the reported ranges (2-54 has the reported ~28 mean).
 */
public final class Native950RunecraftingExpansive {
    static final int TAG = 45, VERSION = 1, BYTES = 11, LEVEL = 105, STEP_TICKS = 5;
    static final int SIGN = 58459, ROYAL_LEATHER = 24374, DINO_LEATHER = 48025, FELT = 50692;
    static final int EXTERIOR = 58454, CORD = 58455, SATED = 58456, HUNGRY = 58457, HOOD = 58460;
    static final int SEALED = 58453, BOTTOMLESS = 58452, EXPANSIVE = 58451;
    static final int ILME = Native950RunecraftingProgress.ILME_THREAD, MAGICAL_THREAD = Native950RunecraftingProgress.MAGICAL_THREAD;
    static final int[] TALISMANS = {1438, 1440, 1442, 1444, 1446, 1448, 1450, 1452, 1454, 1456, 1458, 1460, 1462, 5516, 13649};
    static final int HUNGER_MIN = 2, HUNGER_MAX = 54, FILL_MIN = 3, FILL_MAX = 44;

    /** The three timed altar processes. */
    enum Process {
        EXTERIOR_P(EXTERIOR, 50, true, new Item[]{new Item(SIGN, 1), new Item(ROYAL_LEATHER, 1), new Item(DINO_LEATHER, 2), new Item(FELT, 10)}),
        CORD_P(CORD, 50, false, new Item[]{new Item(ILME, 1), new Item(MAGICAL_THREAD, 100)}),
        SEALED_P(SEALED, 100, false, new Item[]{new Item(EXTERIOR, 1), new Item(CORD, 1), new Item(SATED, 1)});
        final int product, steps; final boolean ourania; final Item[] materials;
        Process(int product, int steps, boolean ourania, Item[] materials) { this.product = product; this.steps = steps; this.ourania = ourania; this.materials = materials; }
    }

    private Native950RunecraftingExpansive() { }

    static boolean verified(int id) { return Native950Runecrafting.verifiedItem(id) != null; }

    static java.util.List<Native950ItemCatalog.Entry> itemEntries() {
        java.util.List<Native950ItemCatalog.Entry> out = new java.util.ArrayList<>();
        for (int id : new int[]{SIGN, ROYAL_LEATHER, DINO_LEATHER, FELT, EXTERIOR, CORD, SATED, HUNGRY, HOOD, SEALED, BOTTOMLESS, EXPANSIVE, 5520}) {
            Native950ItemCatalog.Entry e = Native950RunecraftingWikiPassAssets.item(id); if (e != null) out.add(e);
        }
        return out;
    }

    // ---- persisted state: {exterior steps, cord steps, sealed steps, hunger target, hunger fed, fill target, fill done} ----

    static int[] read(Player p) {
        int[] none = new int[7];
        byte[] raw = p == null ? null : Native950FeatureState.stored(p).get(TAG);
        if (raw == null || raw.length != BYTES || raw[0] != VERSION) return none;
        ByteBuffer b = ByteBuffer.wrap(raw); b.get();
        int[] v = {b.getShort(), b.getShort(), b.getShort(), b.get(), b.get(), b.get(), b.get()};
        for (int i = 0; i < 3; i++) if (v[i] < 0 || v[i] > Process.values()[i].steps) v[i] = 0;
        if (v[3] < 0 || v[3] > HUNGER_MAX || v[4] < 0 || v[4] > HUNGER_MAX) v[3] = v[4] = 0;
        if (v[5] < 0 || v[5] > FILL_MAX || v[6] < 0 || v[6] > FILL_MAX) v[5] = v[6] = 0;
        return v;
    }

    static void write(Player p, int[] v) {
        ByteBuffer b = ByteBuffer.allocate(BYTES);
        b.put((byte) VERSION).putShort((short) v[0]).putShort((short) v[1]).putShort((short) v[2])
                .put((byte) v[3]).put((byte) v[4]).put((byte) v[5]).put((byte) v[6]);
        Native950FeatureState.put(p, TAG, b.array());
    }

    private static boolean level(Player p) { return p.getSkills().getLevelForXp(Skills.RUNECRAFTING) >= LEVEL; }

    // ---- altar processes ----

    static Process process(int item) {
        if (item == SIGN) return Process.EXTERIOR_P;
        if (item == ILME) return Process.CORD_P;
        if (item == EXTERIOR || item == CORD || item == SATED) return Process.SEALED_P;
        return null;
    }

    static boolean handlesItem(Native950Runecrafting.Altar altar, int item) {
        Process pr = process(item);
        return altar != null && pr != null && verified(item) && verified(pr.product);
    }

    static boolean use(Player p, WorldObject object, Native950Runecrafting.Altar altar, int item) {
        Process pr = process(item);
        if (p == null || !p.isNative950() || pr == null) return false;
        if (altar == Native950Runecrafting.Altar.OURANIA && !pr.ourania) { p.sendMessage("This needs an elemental or catalytic altar."); return true; }
        if (!level(p)) { p.sendMessage("You need a Runecrafting level of " + LEVEL + " to do that."); return true; }
        for (Item m : pr.materials) if (!p.getInventory().containsItem(m.getId(), m.getAmount())) { p.sendMessage(missing(pr)); return true; }
        p.getActionManager().setAction(new Work(object, altar, pr));
        return true;
    }

    private static String missing(Process pr) {
        switch (pr) {
            case EXTERIOR_P: return "You need a sign of runic protection, a royal dragon leather, 2 dinosaur leather and 10 felt.";
            case CORD_P: return "You need Ilme's thread and 100 magical thread.";
            default: return "You need a shielded pouch exterior, an expansive pouch cord and a sated dimensional pouch.";
        }
    }

    private static final class Work extends Action {
        final WorldObject object; final Native950Runecrafting.Altar altar; final Process pr; WorldTile origin; Object controller; boolean stopped;
        Work(WorldObject object, Native950Runecrafting.Altar altar, Process pr) { this.object = object; this.altar = altar; this.pr = pr; }
        private boolean materials(Player p) { for (Item m : pr.materials) if (!p.getInventory().containsItem(m.getId(), m.getAmount())) return false; return true; }
        private boolean environment(Player p) {
            return !stopped && controller == p.getControlerManager().getControler() && !Native950Thieving.underCombat(p) && Native950Runecrafting.stationary(p)
                    && origin != null && p.matches(origin) && Native950Mining.current(object) && Native950Mining.inReach(p, object)
                    && Native950Runecrafting.definition(object) == altar && materials(p);
        }
        @Override public boolean start(Player p) {
            origin = new WorldTile(p); controller = p.getControlerManager().getControler();
            if (!environment(p)) return false;
            p.setNextFaceWorldTile(object); p.sendMessage("You begin to channel the altar's power into the materials.");
            setActionDelay(p, Native950Skilling.cadence(STEP_TICKS)); return true;
        }
        @Override public boolean process(Player p) { return environment(p); }
        @Override public int processWithDelay(Player p) {
            if (!process(p)) return -1;
            int[] s = read(p); int i = pr.ordinal();
            s[i] = Math.min(pr.steps, s[i] + 1);
            p.getSkills().addXp(Skills.RUNECRAFTING, 1); Native950SkillingPets.experience(p, Skills.RUNECRAFTING, 1);
            p.setNextAnimation(new Animation(Native950Runecrafting.CRAFT_SEQUENCE));
            if (s[i] < pr.steps) { write(p, s); return Native950Skilling.cadence(STEP_TICKS); }
            if (!Native950Skilling.exchange(p, pr.materials, new Item[]{new Item(pr.product, 1)})) { write(p, s); return -1; }
            s[i] = 0; write(p, s);
            p.sendMessage(pr == Process.EXTERIOR_P ? "You create a shielded pouch exterior." : pr == Process.CORD_P ? "You weave an expansive pouch cord."
                    : "The components bind together into a sealed expansive pouch.");
            return -1;
        }
        @Override public void stop(Player p) { stopped = true; p.setNextAnimation(new Animation(-1)); setActionDelay(p, 1); }
    }

    // ---- backpack combinations ----

    static boolean isTalisman(int id) { for (int t : TALISMANS) if (t == id) return true; return false; }
    private static boolean pouchPart(int id) {
        Native950RunecraftingPouches.Pouch pouch = Native950RunecraftingPouches.pouch(id);
        return pouch != null && pouch != Native950RunecraftingPouches.Pouch.EXPANSIVE;
    }

    static boolean handlesPair(int a, int b) {
        return (a == HOOD && pouchPart(b) || b == HOOD && pouchPart(a) || a == HUNGRY && isTalisman(b) || b == HUNGRY && isTalisman(a)) && verified(HOOD);
    }

    static boolean combine(Player p, int a, int b) {
        if (p == null || !p.isNative950() || !handlesPair(a, b)) return false;
        if (!level(p)) { p.sendMessage("You need a Runecrafting level of " + LEVEL + " to do that."); return false; }
        if (a == HUNGRY || b == HUNGRY) return feedTalisman(p, a == HUNGRY ? b : a);
        return feedPouches(p);
    }

    /** All five pouches at once: the recipe's materials are the hood and one empty, undegraded pouch of each size. */
    static boolean feedPouches(Player p) {
        java.util.List<Item> consumed = new java.util.ArrayList<>(); consumed.add(new Item(HOOD, 1));
        for (Native950RunecraftingPouches.Pouch pouch : Native950RunecraftingPouches.Pouch.values()) {
            if (pouch == Native950RunecraftingPouches.Pouch.EXPANSIVE) continue;
            boolean healthy = p.getInventory().containsItem(pouch.id, 1);
            boolean degradedOk = pouch == Native950RunecraftingPouches.Pouch.MASSIVE && p.getInventory().containsItem(pouch.degradedId, 1);
            if (!healthy && !degradedOk) {
                p.sendMessage(pouch.decays() && p.getInventory().containsItem(pouch.degradedId, 1)
                        ? "Your " + pouch.name.toLowerCase() + " must be repaired before the hood will take it."
                        : "The hood hungers for a small, medium, large, giant and massive pouch.");
                return false;
            }
            if (Native950RunecraftingPouches.stored(p, pouch) > 0) { p.sendMessage("Empty your " + pouch.name.toLowerCase() + " first."); return false; }
            consumed.add(new Item(healthy ? pouch.id : pouch.degradedId, 1));
        }
        if (!Native950Skilling.exchange(p, consumed.toArray(new Item[0]), new Item[]{new Item(HUNGRY, 1)})) return false;
        int[] s = read(p); s[3] = Native950BossRandom.live().between(HUNGER_MIN, HUNGER_MAX); s[4] = 0; write(p, s);
        p.sendMessage("The hood devours your pouches and becomes a hungry dimensional pouch.");
        return true;
    }

    static boolean feedTalisman(Player p, int talisman) {
        int[] s = read(p);
        if (s[3] <= 0) { s[3] = Native950BossRandom.live().between(HUNGER_MIN, HUNGER_MAX); s[4] = 0; }
        int held = p.getInventory().getAmountOf(talisman);
        int eaten = Math.min(held, s[3] - s[4]);
        if (eaten <= 0) return false;
        boolean sated = s[4] + eaten >= s[3];
        Item[] out = sated ? new Item[]{new Item(SATED, 1)} : new Item[0];
        Item[] in = sated ? new Item[]{new Item(talisman, eaten), new Item(HUNGRY, 1)} : new Item[]{new Item(talisman, eaten)};
        if (!Native950Skilling.exchange(p, in, out)) return false;
        if (sated) { s[3] = s[4] = 0; p.sendMessage("The dimensional pouch is sated."); }
        else { s[4] += eaten; p.sendMessage("The pouch devours " + (eaten == 1 ? "the talisman" : eaten + " talismans") + ", but is still hungry."); }
        write(p, s);
        return true;
    }

    // ---- item options ----

    static boolean handlesOption(int item) { return (item == SEALED || item == HUNGRY || item == HOOD || item == BOTTOMLESS) && verified(item); }

    static boolean option(Player p, int slot, int item, String label) {
        if (p == null || !p.isNative950() || !handlesOption(item)) return false;
        if (item == SEALED && "Unseal".equals(label)) {
            if (!level(p)) { p.sendMessage("You need a Runecrafting level of " + LEVEL + " to unseal the pouch."); return true; }
            if (!Native950Skilling.exchangeSlot(p, slot, SEALED, 1, new Item[]{new Item(BOTTOMLESS, 1)})) return false;
            int[] s = read(p); s[5] = Native950BossRandom.live().between(FILL_MIN, FILL_MAX); s[6] = 0; write(p, s);
            p.sendMessage("The seal breaks. The pouch seems bottomless; perhaps filling it with freshly mined rune essence would help.");
            return true;
        }
        if (item == HUNGRY && "Inspect".equals(label)) { p.sendMessage("The pouch hungers for runecrafting talismans."); return true; }
        if (item == HOOD && "Inspect".equals(label)) { p.sendMessage("The hood hungers for a small, medium, large, giant and massive pouch."); return true; }
        if (item == BOTTOMLESS && "Check".equals(label)) { p.sendMessage("The pouch seems bottomless. Freshly mined rune essence might fill it."); return true; }
        return false;
    }

    // ---- mining ----

    /** Called for each completed rune essence mining action; true when the bottomless pouch consumed the essence. */
    public static boolean feedBottomless(Player p) {
        if (p == null || !p.isNative950() || !p.getInventory().containsItem(BOTTOMLESS, 1) || !verified(BOTTOMLESS)) return false;
        int[] s = read(p);
        if (s[5] <= 0) { s[5] = Native950BossRandom.live().between(FILL_MIN, FILL_MAX); s[6] = 0; }
        s[6]++;
        if (s[6] >= s[5]) {
            int slot = p.getInventory().getItems().getThisItemSlot(BOTTOMLESS);
            if (slot >= 0 && Native950Skilling.exchangeSlot(p, slot, BOTTOMLESS, 1, new Item[]{new Item(EXPANSIVE, 1)})) {
                s[5] = s[6] = 0; write(p, s);
                p.sendMessage("<col=f2490c>The pouch finally fills and settles into an expansive pouch!");
                return true;
            }
        }
        write(p, s);
        p.sendMessage("The essence vanishes into the bottomless pouch.", true);
        return true;
    }
}
