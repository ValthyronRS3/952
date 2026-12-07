package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.Animation;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.game.player.actions.Action;
import com.rs.game.player.actions.invention.InventionData.Gizmo;
import com.rs.game.player.actions.invention.InventionData.Perk;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Gizmo creation (wiki: Gizmo, Perks, Calculator:Perks, Ancient gizmos).
 *
 * <p>The perk roll is {@link Native950InventionPerkRoll} over the current perk tables read out of the 950 cache
 * ({@link Native950InventionPerkData}); the 910 perkGenerationData.json (which still rolled the perks the wiki
 * lists as removed and lacked every perk added since) is no longer used. A common part costs five per slot,
 * anything else one (junk included, which gives no perks and no experience); the experience is the sum of each
 * filled slot's wiki material experience and is paid only when a perk is generated - a failed build consumes
 * nothing (wiki Perks: "When perk creation fails, no materials are lost nor is the gizmo").
 *
 * <p>Ancient gizmo shells have nine slots and need level 85 plus the Ancient gizmos blueprint (id 153); only
 * they accept the four ancient-only materials, and they scale ordinary materials by 80%. A material with a
 * blueprint (DB column 9, e.g. Knightly components -> blueprint 34) can only be added once it is discovered.
 *
 * <p>The native material board (interface 1708/1712) is not bound in 950, so the slots are filled one at a time
 * through the already-bound production menu.
 */
public final class Native950InventionGizmos {
    /** Weapon, armour, tool shells and the gizmos they become; then the ancient ones. */
    public static final int[] SHELLS = {36719, 36721, 36723, 50176, 50178, 50180};
    public static final int[] GIZMOS = {36720, 36722, 36724, 50177, 50179, 50181};
    public static final int SLOTS = 5, ANCIENT_SLOTS = 9, ANCIENT_LEVEL = 85, ANCIENT_BLUEPRINT = 153;
    private static final String STATE = "native950.invention.gizmoBoard", ROLLED = "native950.invention.gizmoPerks";
    private static final String[] SLOT_NAMES = {"middle", "top", "left", "right", "bottom", "top-left", "top-right", "bottom-left", "bottom-right"};
    private static Object verifiedStore;
    static Random random = new Random();

    private Native950InventionGizmos() {}

    /** 0 weapon, 1 armour, 2 tool (for either shell family), -1 when not a shell. */
    public static int gizmoType(int shellId) {
        for (int i = 0; i < SHELLS.length; i++) if (SHELLS[i] == shellId) return i % 3;
        return -1;
    }

    public static boolean ancient(int shellId) {
        for (int i = 3; i < SHELLS.length; i++) if (SHELLS[i] == shellId) return true;
        return false;
    }

    static int product(int shellId) {
        for (int i = 0; i < SHELLS.length; i++) if (SHELLS[i] == shellId) return GIZMOS[i];
        return -1;
    }

    public static int slotCount(int shellId) { return ancient(shellId) ? ANCIENT_SLOTS : SLOTS; }

    /** Wiki Materials: a part costs five per slot, a component (or junk) one. */
    public static int cost(int material) {
        Native950InventionPerkData.MaterialDef d = Native950InventionPerkData.material(material);
        return d == null ? Integer.MAX_VALUE : d.slotCost();
    }

    public static double materialXp(int material) {
        Native950InventionPerkData.MaterialDef d = Native950InventionPerkData.material(material);
        return d == null ? 0 : d.xp;
    }

    // ------------------------------------------------------------------ the board

    static int[] board(Player p, int shellId) {
        int slots = slotCount(shellId);
        Object v = p.getTemporaryAttributtes().get(STATE);
        if (v instanceof int[] && ((int[]) v).length == slots + 1 && ((int[]) v)[slots] == shellId) return (int[]) v;
        int[] fresh = new int[slots + 1];
        for (int i = 0; i < slots; i++) fresh[i] = -1;
        fresh[slots] = shellId;
        p.getTemporaryAttributtes().put(STATE, fresh);
        return fresh;
    }

    public static int[] slots(Player p, int shellId) {
        int[] raw = board(p, shellId);
        int[] out = new int[raw.length - 1];
        System.arraycopy(raw, 0, out, 0, out.length);
        return out;
    }

    public static void clear(Player p) { p.getTemporaryAttributtes().remove(STATE); }

    /** The perks rolled by the last build, as "<name> <rank>, ..."; empty until one is built. */
    public static String lastPerks(Player p) {
        Object v = p.getTemporaryAttributtes().get(ROLLED);
        return v instanceof String ? (String) v : "";
    }

    /** Acceptance helper: fill the slots directly, exactly as the production menu would. */
    public static void setBoard(Player p, int shellId, int[] materials) {
        int[] live = board(p, shellId);
        for (int i = 0; i < live.length - 1; i++) live[i] = materials != null && i < materials.length ? materials[i] : -1;
    }

    public static boolean handlesItem(int itemId, String option) {
        return gizmoType(itemId) >= 0 && "Add materials".equalsIgnoreCase(option);
    }

    public static void item(Player p, int slot, int itemId, String option) {
        if (!handlesItem(itemId, option)) return;
        // BIG8P2 invention: the retail gizmo board (interface 1712); the chatbox board stays for sessionless fixtures.
        if (Native950InventionScreens.live(p)) Native950InventionGizmoUi.open(p, slot, itemId); else open(p, slot, itemId);
    }

    /** Total of each material this board consumes, so the check and the deduction cannot drift apart. */
    static int[] totals(int[] slots) {
        int[] need = new int[Native950Invention.MATERIAL_SLOTS];
        for (int material : slots) if (material >= 0) need[material] += cost(material);
        return need;
    }

    /** Why this material may not go into this shell for this player, or null. */
    static String materialRefusal(Player p, int shellId, int material) {
        Native950InventionPerkData.MaterialDef d = Native950InventionPerkData.material(material);
        if (d == null) return "That is not an Invention material.";
        if (d.ancientOnly() && !ancient(shellId)) return d.name + " can only be used in an ancient gizmo.";
        if (d.blueprintId >= 0 && !Native950InventionDiscovery.discoveredId(p, d.blueprintId))
            return "You must discover how to use " + d.name + " first.";
        return null;
    }

    static String refusal(Player p, int slot, int shellId) {
        if (!Native950Invention.disassemblyReady(p)) return "Stand still to build a gizmo.";
        String why = Native950Invention.requirement(p);
        if (why != null) return why;
        if (gizmoType(shellId) < 0) return "That is not a gizmo shell.";
        if (ancient(shellId)) {
            if (p.getSkills().getLevel(Skills.INVENTION) < ANCIENT_LEVEL) return "You need level " + ANCIENT_LEVEL + " Invention to use an ancient gizmo shell.";
            if (!Native950InventionDiscovery.discoveredId(p, ANCIENT_BLUEPRINT)) return "You must discover the Ancient gizmos blueprint first.";
        }
        Item held = slot < 0 || slot > 27 ? null : p.getInventory().getItem(slot);
        if (held == null || held.getId() != shellId) return "That gizmo shell has changed.";
        return null;
    }

    public static void open(final Player p, final int slot, final int shellId) {
        String why = refusal(p, slot, shellId);
        if (why != null) { p.sendMessage(why); return; }
        verifyCacheBindings();
        Native950ProductionMenu menu = p.getInterfaceManager().getNative950ProductionMenu();
        if (menu == null) { p.sendMessage("The gizmo board is not available."); return; }
        final int[] chosen = slots(p, shellId);
        int filled = 0;
        StringBuilder summary = new StringBuilder();
        for (int i = 0; i < chosen.length; i++) if (chosen[i] >= 0) {
            filled++;
            if (summary.length() > 0) summary.append(", ");
            summary.append(SLOT_NAMES[i]).append(": ").append(Native950Invention.materialName(chosen[i]));
        }
        List<Native950ProductionMenu.Choice> rows = new ArrayList<Native950ProductionMenu.Choice>();
        rows.add(new Native950ProductionMenu.Choice("Build gizmo (" + filled + "/" + chosen.length + ": " + (filled == 0 ? "empty" : summary) + ")",
                () -> start(p, slot, shellId)));
        if (filled > 0) rows.add(new Native950ProductionMenu.Choice("Remove all materials", () -> { clear(p); open(p, slot, shellId); }));
        if (filled < chosen.length) {
            int[] stock = Native950Invention.materials(p);
            int[] committed = totals(chosen);
            for (Native950InventionPerkData.MaterialDef d : Native950InventionPerkData.materials()) {
                if (materialRefusal(p, shellId, d.index) != null) continue;
                int price = d.slotCost();
                if (stock[d.index] - committed[d.index] < price) continue;
                final int pick = d.index;
                rows.add(new Native950ProductionMenu.Choice("Add " + d.name + " (" + price + ")", () -> {
                    if (refusal(p, slot, shellId) != null) { p.sendMessage("That gizmo shell has changed."); return; }
                    int[] live = board(p, shellId);
                    for (int i = 0; i < live.length - 1; i++) if (live[i] < 0) { live[i] = pick; break; }
                    open(p, slot, shellId);
                }));
            }
        }
        menu.openChoices("Gizmo: " + Native950Production.name(shellId), rows);
    }

    public static boolean start(Player p, int slot, int shellId) {
        if (p == null || Cache.STORE == null) return false;
        verifyCacheBindings();
        String why = buildRefusal(p, slot, shellId);
        if (why != null) { p.sendMessage(why); return false; }
        return p.getActionManager().setAction(new Build(slot, shellId));
    }

    static String buildRefusal(Player p, int slot, int shellId) {
        String why = refusal(p, slot, shellId);
        if (why != null) return why;
        int[] chosen = slots(p, shellId);
        int filled = 0;
        for (int material : chosen) if (material >= 0) {
            filled++;
            String bad = materialRefusal(p, shellId, material);
            if (bad != null) return bad;
        }
        if (filled == 0) return "Add at least one material to the gizmo shell first.";
        int[] need = totals(chosen), stock = Native950Invention.materials(p);
        for (int i = 0; i < need.length; i++)
            if (need[i] > stock[i]) return "You need " + need[i] + " " + Native950Invention.materialName(i) + " (stored: " + stock[i] + ").";
        if (!Native950Skilling.canExchangeSlot(p, slot, shellId, 1, new Item[]{new Item(product(shellId), 1)}))
            return "You need backpack space for the finished gizmo.";
        return null;
    }

    public static String describe(List<Perk> perks) {
        StringBuilder names = new StringBuilder();
        for (Perk perk : perks) {
            if (perk == null) continue;
            if (names.length() > 0) names.append(", ");
            Native950InventionPerkData.PerkDef d = Native950InventionPerkData.perk(perk.getId());
            names.append(d == null ? "perk " + perk.getId() : d.name);
            if (d == null || d.maxRank() > 1) names.append(' ').append(perk.getRank());
        }
        return names.toString();
    }

    // ------------------------------------------------------------------ BIG8P2 invention: retail board (1712) build

    /** One board build: a refusal, or the perks rolled (empty = the build failed and consumed nothing) and the XP paid. */
    public static final class Outcome {
        public final String refusal;
        public final List<Perk> perks;
        public final double xp;
        Outcome(String refusal, List<Perk> perks, double xp) { this.refusal = refusal; this.perks = perks; this.xp = xp; }
        public boolean built() { return refusal == null && perks != null && !perks.isEmpty(); }
    }

    /** First backpack slot holding this shell, or -1. */
    static int shellSlot(Player p, int shellId) {
        for (int i = 0; i < 28; i++) { Item it = p.getInventory().getItem(i); if (it != null && it.getId() == shellId) return i; }
        return -1;
    }

    /** Why the retail board cannot build these materials (board index order) into this kind of shell, or null. */
    static String boardRefusal(Player p, int shellId, int[] chosen) {
        String lesson=Native950InventionTutorial.gizmoRefusal(p,shellId);if(lesson!=null)return lesson;
        String why = Native950Invention.requirement(p);
        if (why != null) return why;
        if (gizmoType(shellId) < 0) return "That is not a gizmo shell.";
        if (ancient(shellId)) {
            if (p.getSkills().getLevel(Skills.INVENTION) < ANCIENT_LEVEL) return "You need level " + ANCIENT_LEVEL + " Invention to use an ancient gizmo shell.";
            if (!Native950InventionDiscovery.discoveredId(p, ANCIENT_BLUEPRINT)) return "You must discover the Ancient gizmos blueprint first.";
        }
        if (shellSlot(p, shellId) < 0) return "You need an empty gizmo shell to create a gizmo.";
        if (chosen == null || chosen.length != slotCount(shellId)) return "That gizmo shell has changed.";
        int filled = 0;
        for (int material : chosen) if (material >= 0) {
            filled++;
            String bad = materialRefusal(p, shellId, material);
            if (bad != null) return bad;
        }
        if (filled == 0) return "You must have at least one material in the gizmo.";
        int[] need = totals(chosen), stock = Native950Invention.materials(p);
        for (int i = 0; i < need.length; i++)
            if (need[i] > stock[i]) return "You do not have enough " + Native950Invention.materialName(i) + " (stored: " + stock[i] + ").";
        return null;
    }

    /**
     * Build from the retail board: any shell of this kind in the backpack, the board's materials. A failed roll
     * consumes nothing (wiki Perks); a success swaps the shell for the gizmo, spends the materials and pays the
     * summed material experience.
     */
    public static Outcome buildFromBoard(Player p, int shellId, int[] chosen) {
        if (p == null || Cache.STORE == null) return new Outcome("You cannot do that right now.", null, 0);
        verifyCacheBindings();
        String why = boardRefusal(p, shellId, chosen);
        if (why != null) return new Outcome(why, null, 0);
        int slot = shellSlot(p, shellId);
        int type = gizmoType(shellId);
        boolean isAncient = ancient(shellId);
        List<Perk> perks = Native950InventionPerkRoll.generate(p.getSkills().getLevel(Skills.INVENTION), type, chosen, isAncient, random);
        if (perks.isEmpty()) return new Outcome(null, perks, 0);
        int[] need = totals(chosen), stock = Native950Invention.materials(p);
        double xp = 0;
        int[][] used = new int[chosen.length][2];
        for (int i = 0; i < chosen.length; i++) {
            if (chosen[i] < 0) { used[i] = new int[]{-1, -1}; continue; }
            used[i] = new int[]{chosen[i], cost(chosen[i])};
            xp += materialXp(chosen[i]);
        }
        Perk[] pair = new Perk[2];
        for (int i = 0; i < perks.size(); i++) pair[i] = perks.get(i);
        Item shell = p.getInventory().getItem(slot);
        Item output = Native950InventionItems.gizmo(product(shellId), new Gizmo(pair, used));
        if (!Native950InventionItems.exchange(p, new int[]{slot}, new int[]{shellId}, new int[]{1}, new Item[]{output},
                () -> p.getInventory().getItem(slot) == shell && boardRefusal(p,shellId,chosen)==null && java.util.Arrays.equals(stock, Native950Invention.materials(p))))
            return new Outcome("You cannot create a gizmo right now.", null, 0);
        for (int i = 0; i < need.length; i++) stock[i] -= need[i];
        Native950Invention.restoreMaterials(p, stock);
        Native950InventionTutorial.award(p,xp);Native950InventionTutorial.built(p,shellId); Native950SkillingPets.experience(p, Skills.INVENTION, xp);
        p.getTemporaryAttributtes().put(ROLLED, describe(perks));
        p.setNextAnimation(new Animation(27997));
        return new Outcome(null, perks, xp);
    }

    /** How many more times the stored materials cover this board (Integer.MAX_VALUE for an empty board). */
    static int repeats(Player p, int[] chosen) {
        int[] need = totals(chosen), stock = Native950Invention.materials(p);
        int best = Integer.MAX_VALUE;
        for (int i = 0; i < need.length; i++) if (need[i] > 0) best = Math.min(best, stock[i] / need[i]);
        return best;
    }

    private static final class Build extends Action {
        final int slot, shellId;
        WorldTile origin;
        Object controller;
        Item shell; int shellAmount; Native950ItemState shellState; int[] selected;
        Build(int slot, int shellId) { this.slot = slot; this.shellId = shellId; }
        public boolean start(Player p) {
            String why = buildRefusal(p, slot, shellId);
            if (why != null) { p.sendMessage(why); return false; }
            origin = new WorldTile(p);
            controller = p.getControlerManager().getControler();
            shell = p.getInventory().getItem(slot); shellAmount = shell.getAmount(); shellState = Native950ItemState.capture(shell); selected = slots(p, shellId);
            p.setNextAnimation(new Animation(27997));
            setActionDelay(p, 3);
            return true;
        }
        public boolean process(Player p) {
            return p.getActionManager().getAction() == this && origin != null && origin.matches(p)
                    && controller == p.getControlerManager().getControler() && p.getInventory().getItem(slot) == shell
                    && shell.getAmount() == shellAmount && shellState.equals(Native950ItemState.capture(shell))
                    && java.util.Arrays.equals(selected, slots(p, shellId)) && buildRefusal(p, slot, shellId) == null;
        }
        public int processWithDelay(Player p) {
            if (!process(p)) return -1;
            int type = gizmoType(shellId);
            boolean ancient = ancient(shellId);
            int[] chosen = slots(p, shellId);
            // Wiki Calculator:Perks: the boosted Invention level (including above 120) sets the budget.
            List<Perk> perks = Native950InventionPerkRoll.generate(p.getSkills().getLevel(Skills.INVENTION), type, chosen, ancient, random);
            if (perks.isEmpty()) { p.sendMessage("You fail to create a gizmo with those materials; nothing was used."); return -1; }
            int[] need = totals(chosen), stock = Native950Invention.materials(p);
            double xp = 0;
            int[][] used = new int[chosen.length][2];
            for (int i = 0; i < chosen.length; i++) {
                if (chosen[i] < 0) { used[i] = new int[]{-1, -1}; continue; }
                used[i] = new int[]{chosen[i], cost(chosen[i])};
                xp += materialXp(chosen[i]);
            }
            Perk[] pair = new Perk[2];
            for (int i = 0; i < perks.size(); i++) pair[i] = perks.get(i);
            Gizmo rolled = new Gizmo(pair, used);
            Item output = Native950InventionItems.gizmo(product(shellId), rolled);
            if (!Native950InventionItems.exchange(p, new int[]{slot}, new int[]{shellId}, new int[]{1}, new Item[]{output},
                    () -> process(p) && java.util.Arrays.equals(stock, Native950Invention.materials(p))
                            && java.util.Arrays.equals(chosen, slots(p, shellId)))) return -1;
            for (int i = 0; i < need.length; i++) stock[i] -= need[i];
            Native950Invention.restoreMaterials(p, stock);
            clear(p);
            p.getSkills().addXp(Skills.INVENTION, xp); Native950SkillingPets.experience(p, Skills.INVENTION, xp);
            String names = describe(perks);
            p.getTemporaryAttributtes().put(ROLLED, names);
            p.sendMessage("You build a " + Native950Production.name(product(shellId)) + ": " + names + ".");
            return -1;
        }
        public void stop(Player p) { p.setNextAnimation(new Animation(-1)); setActionDelay(p, 1); }
    }

    public static synchronized void verifyCacheBindings() {
        if (Cache.STORE == null || !Cache.isFlatReadOnly()) throw new IllegalStateException("Gizmos require the paired 950 cache");
        if (verifiedStore == Cache.STORE) return;
        Native950InventionPerkData.verify();
        for (int id : SHELLS) if (!Native950CacheItems.definition(id).name.endsWith("gizmo shell")) throw new IllegalStateException("Gizmo shell " + id);
        for (int id : GIZMOS) if (!Native950CacheItems.definition(id).name.endsWith("gizmo")) throw new IllegalStateException("Gizmo " + id);
        verifiedStore = Cache.STORE;
    }
}
