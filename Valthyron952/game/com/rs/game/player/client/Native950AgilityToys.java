package com.rs.game.player.client;

import com.rs.game.World;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.utils.Utils;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * SKILLS11P2 agility (29 Sep 2026): clockwork toys and silverhawk feathers.
 * <ul>
 * <li><b>Toy mouse</b> (RS3 wiki "Toy mouse"): Wind (7767 -> 7769 "Toy mouse (wound)"), Release (a Toy Mouse NPC 3597
 *     [Pick-up] runs about), catching it pays 3 Agility XP (Agility info: level 1, XP 3) and returns the unwound mouse;
 *     success chance: Skilling success chart low 60 / high 250.</li>
 * <li><b>Clockwork suit</b> ("Clockwork suit"): Wind (10595 -> 10596), Release (Penguin suit NPC 5446 [Pick-up]);
 *     "Catching it gives 12.5 Agility experience", level 30, chart 180 / 250, and "you gain the Agility experience regardless of
 *     success at catching the suit".</li>
 * <li><b>Silverhawk feathers</b> ("Silverhawk feathers", "Silverhawk boots" #Mechanics): Charge boots adds one charge per
 *     feather (at most 1,000); "Each charge drains the boots and gives Agility experience equal to 10% of the experience rewarded
 *     from a small XP lamp", "for every minute spent running".</li>
 * </ul>
 * APPROX (wiki silent): a released toy stops moving after 30 seconds and is then picked up without experience; the mouse pays
 * its 3 XP on every catch attempt like the suit; silverhawk charges are kept per player (lap-counter slot 20), not per boots, and
 * only running drains them (the skilling and ultimate-ability drains are not wired).
 */
public final class Native950AgilityToys {
    private Native950AgilityToys() { }

    static final int TOY_MOUSE = 7767, TOY_MOUSE_WOUND = 7769, MOUSE_NPC = 3597;
    static final int CLOCKWORK_SUIT = 10595, CLOCKWORK_SUIT_WOUND = 10596, SUIT_NPC = 5446;
    static final double MOUSE_XP = 3, SUIT_XP = 12.5;
    static final int MOUSE_LEVEL = 1, SUIT_LEVEL = 30;
    static final int MOUSE_LOW = 60, MOUSE_HIGH = 250, SUIT_LOW = 180, SUIT_HIGH = 250;
    static final long RUN_MILLIS = 30_000;

    static final int SILVERHAWK_FEATHERS = 30915, SILVERHAWK_SLOT = 20, MAX_CHARGES = 1000, RUN_TICKS_PER_CHARGE = 100;

    static boolean handlesItem(int id, String option) {
        if (option == null) return false;
        if ((id == TOY_MOUSE || id == CLOCKWORK_SUIT) && option.equalsIgnoreCase("Wind")) return true;
        if ((id == TOY_MOUSE_WOUND || id == CLOCKWORK_SUIT_WOUND) && option.equalsIgnoreCase("Release")) return true;
        return id == SILVERHAWK_FEATHERS && option.equalsIgnoreCase("Charge boots");
    }

    static final class Toy {
        final Player owner; final boolean suit; final long released;
        Toy(Player owner, boolean suit) { this.owner = owner; this.suit = suit; this.released = Utils.currentTimeMillis(); }
    }
    private static final Map<NPC, Toy> TOYS = new WeakHashMap<>();

    static void item(Player p, int slot, int id, String option) {
        Item item = p.getInventory().getItem(slot);
        if (item == null || item.getId() != id) return;
        if (id == SILVERHAWK_FEATHERS) { chargeBoots(p, slot); return; }
        if (option.equalsIgnoreCase("Wind")) {
            p.getInventory().getItems().set(slot, new Item(id == TOY_MOUSE ? TOY_MOUSE_WOUND : CLOCKWORK_SUIT_WOUND, 1));
            p.getInventory().refresh(slot);
            p.sendMessage("You wind up the " + (id == TOY_MOUSE ? "toy mouse." : "clockwork suit.")); // local text
            return;
        }
        release(p, slot, id == CLOCKWORK_SUIT_WOUND);
    }

    static NPC release(Player p, int slot, boolean suit) {
        WorldTile at = null;
        for (int[] d : new int[][] { {0,-1}, {1,0}, {-1,0}, {0,1} })
            if (at == null && World.isFloorFree(p.getPlane(), p.getX() + d[0], p.getY() + d[1], 1)) at = new WorldTile(p.getX() + d[0], p.getY() + d[1], p.getPlane());
        if (at == null) { p.sendMessage("There is no room to release it here."); return null; }
        NPC toy = NPC.createNative950Diagnostic(suit ? SUIT_NPC : MOUSE_NPC, at);
        if (!Native950AuthoredSources.placeAuthored(toy, null, 3, "agilityToys")) { p.sendMessage("There is no room to release it here."); return null; }
        p.getInventory().getItems().set(slot, null);
        p.getInventory().refresh(slot);
        synchronized (TOYS) { TOYS.put(toy, new Toy(p, suit)); }
        p.sendMessage("You release the " + (suit ? "clockwork suit." : "toy mouse.")); // local text
        return toy;
    }

    static Toy toy(NPC npc) { synchronized (TOYS) { return TOYS.get(npc); } }

    static boolean handlesNpc(NPC npc, int option) {
        if (npc == null || npc.getId() != MOUSE_NPC && npc.getId() != SUIT_NPC || toy(npc) == null) return false;
        return "Pick-up".equalsIgnoreCase(npc.getNative950MenuOption(option));
    }

    /** Catch success on the RS3 skilling success chart (Toy mouse 60/250, Clockwork suit 180/250). */
    static double success(boolean suit, int level) {
        return Native950AgilityFailure.chartSuccess(level, suit ? SUIT_LOW : MOUSE_LOW, suit ? SUIT_HIGH : MOUSE_HIGH);
    }

    /** Pick-up: XP for an attempt while the toy still runs; success (or a stopped toy) returns the unwound item. */
    static void pickUp(Player p, NPC npc) {
        Toy t = toy(npc);
        if (t == null || t.owner != p) { p.sendMessage("That isn't yours."); return; }
        boolean stopped = Utils.currentTimeMillis() - t.released > RUN_MILLIS;
        int level = p.getSkills().getLevel(Skills.AGILITY);
        if (!stopped && t.suit && level < SUIT_LEVEL) { p.sendMessage("You need an Agility level of " + SUIT_LEVEL + " to catch the clockwork suit."); return; }
        if (p.getInventory().getFreeSlots() < 1) { p.sendMessage("You need a free backpack space."); return; }
        boolean caught = stopped || Native950SkillcapePerks.agility(p) || Native950AgilitySkills11.rolls().getAsDouble() < success(t.suit, level);
        if (!stopped) Native950AgilityBoosts.award(p, t.suit ? SUIT_XP : MOUSE_XP);
        if (!caught) { p.sendMessage("You fail to catch it."); return; } // local text
        synchronized (TOYS) { TOYS.remove(npc); }
        npc.finish();
        p.getInventory().addItem(t.suit ? CLOCKWORK_SUIT : TOY_MOUSE, 1);
        p.sendMessage("You catch the " + (t.suit ? "clockwork suit." : "toy mouse."));
    }

    // ---- silverhawk feathers ----------------------------------------------------------------------------------------
    static int charges(Player p) { return Native950AgilityProgress.laps(p, SILVERHAWK_SLOT); }

    static void chargeBoots(Player p, int slot) {
        boolean boots = false;
        for (int id : Native950AgilityBoosts.SILVERHAWK_BOOTS)
            if (Native950AgilitySkills11.wearing(p, id) || p.getInventory().containsItem(id, 1)) boots = true;
        if (!boots) { p.sendMessage("You need silverhawk boots to charge."); return; }
        int room = MAX_CHARGES - charges(p);
        if (room <= 0) { p.sendMessage("Your silverhawk boots are fully charged."); return; }
        int n = Math.min(room, p.getInventory().getNumberOf(SILVERHAWK_FEATHERS));
        p.getInventory().deleteItem(SILVERHAWK_FEATHERS, n);
        Native950AgilityProgress.set(p, SILVERHAWK_SLOT, charges(p) + n);
        p.sendMessage("Your silverhawk boots now hold " + charges(p) + " charges.");
    }

    /** "10% of the experience rewarded from a small XP lamp", rounded down (Silverhawk feathers). */
    static double chargeXp(int level) { return Math.floor(Native950XpLamps.reward(Skills.AGILITY, Math.max(1, Math.min(120, level)), 0) * 0.1); }

    private static final Object RUN_TICKS = new Object();
    /** Per-tick: a minute (100 ticks) spent running in charged silverhawk boots spends one charge for its XP. */
    static void tick(Player p) {
        if (p == null || charges(p) <= 0) return;
        boolean worn = false;
        for (int id : Native950AgilityBoosts.SILVERHAWK_BOOTS) if (Native950AgilitySkills11.wearing(p, id)) worn = true;
        if (!worn || p.getNextRunDirection() == -1) return;
        tickRunning(p);
    }

    /** One running tick in charged boots. */
    static void tickRunning(Player p) {
        if(Native950AgilityBoosts.brawling(p))return; // Brawling gloves suppress silverhawk activations (Wiki).
        Object v = p.getTemporaryAttributtes().get(RUN_TICKS);
        int ticks = (v instanceof Integer ? (Integer) v : 0) + 1;
        if (ticks < RUN_TICKS_PER_CHARGE) { p.getTemporaryAttributtes().put(RUN_TICKS, ticks); return; }
        p.getTemporaryAttributtes().put(RUN_TICKS, 0);
        Native950AgilityProgress.set(p, SILVERHAWK_SLOT, charges(p) - 1);
        p.getSkills().addXp(Skills.AGILITY, chargeXp(p.getSkills().getLevelForXp(Skills.AGILITY)));
    }
}
