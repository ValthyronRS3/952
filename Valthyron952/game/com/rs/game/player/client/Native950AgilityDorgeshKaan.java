package com.rs.game.player.client;

import com.rs.game.Animation;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Equipment;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;

/**
 * SKILLS11P2 agility (29 Sep 2026): the Dorgesh-Kaan Agility Course (RS3 wiki "Dorgesh-Kaan Agility Course", "Turgall",
 * "Pylon (Dorgesh-Kaan Agility Course)"). The obstacle rows are course 17 in {@code agility-dorgeshkaan-skills11p2-950.tsv} and run
 * through {@link Native950AgilityCourses}; this class owns what is specific to the course:
 * <ul>
 * <li>80 Agility and Death to the Dorgeshuun (quest gate coded, open while the quest is not native);</li>
 * <li>Turgall (NPC 5779, Talk to / Help) hands out a spanner and asks for one heavy part (power box, lever, cog - from the boiler)
 *     and one delicate part (capacitor, fuse, meter - from the console) of the disused south-west generator; a request stays the
 *     same until that part is delivered ("the next requested part of that type will be random of the three choices, but the other
 *     part type will still remain the same");</li>
 * <li>two routes: the Agility Course Route (380 Agility each way) and the Ranged Grapple Route (18 Agility out / 36 back, plus 18
 *     Ranged and 18 Strength per pylon; 80 Ranged and Strength, a crossbow and a mithril grapple or an enhanced grappling hook;
 *     "a 1/25 chance of the grapple being destroyed"); heavy parts must come back by the Agility Course Route, delicate parts by
 *     the grapple route;</li>
 * <li>delivery: 4,740 Agility (Agility route both ways, heavy part); 1,142 Ranged (grapple both ways, delicate part);
 *     2,370 Agility + 571 Ranged for a mixed trip - so an Agility-route lap is 380 + 380 + 4,740 = 5,500;</li>
 * <li>failing a cable or ladder drops the player to the lower level for "about 100 damage", damaging any carried part.</li>
 * </ul>
 */
public final class Native950AgilityDorgeshKaan {
    private Native950AgilityDorgeshKaan() { }

    static final int COURSE = 17;
    static final int TURGALL = 5779, SPANNER = 10975;                          // "Turgall", "Spanner"
    /** Heavy parts (boiler): Power box, Lever, Cog. Delicate parts (console): Capacitor, Fuse, Meter. dumps/items.txt, cache 2721. */
    static final int[] HEAVY = { 10993, 10991, 10983 }, DELICATE = { 10989, 10985, 10987 };
    static final String[] HEAVY_NAMES = { "power box", "lever", "cog" }, DELICATE_NAMES = { "capacitor", "fuse", "meter" };
    static final int BOILER = 22635, CONSOLE = 22634;
    static final int DEATH_TO_THE_DORGESHUUN = 28;
    static final int LEVEL = 80, GRAPPLE_RANGED = 80, GRAPPLE_STRENGTH = 80;
    /** Dorgesh-Kaan Agility Course, Turgall's rewards. */
    static final double AGILITY_BOTH = 4740, RANGED_BOTH = 1142, MIXED_AGILITY = 2370, MIXED_RANGED = 571;
    /** Grapple pylons: "18 Ranged, 18 Strength" per pylon, in both directions. */
    static final double PYLON_RANGED = 18, PYLON_STRENGTH = 18;
    /** Strategies: "there is a 1/25 chance of the grapple being destroyed upon usage" (Mod Ash). */
    static final double GRAPPLE_BREAK = 1.0 / 25;
    /** "A fall will drop a player to the lower level of the dungeon, inflicting about 100 damage". */
    static final int FALL_LIFE_POINTS = 100;
    /** APPROX (wiki silent): failure is "uncommon even at the minimum level of 80" - 95% success at 80 rising to 100% at 99. */
    static final double SUCCESS_AT_80 = 0.95;
    /** Lap-counter slots: 17 = deliveries (Native950AgilityProgress.recordLap), 18/19 = requested heavy/delicate part (index+1). */
    static final int SLOT_HEAVY = 18, SLOT_DELICATE = 19;

    static final int OUT_AGILITY = 0, BACK_AGILITY = 10, OUT_GRAPPLE = 20, BACK_GRAPPLE = 30, STAIRS = 90;
    static final int ROUTE_NONE = 0, ROUTE_AGILITY = 1, ROUTE_GRAPPLE = 2;

    static boolean owns(int course) { return course == COURSE; }

    // ---- requests ---------------------------------------------------------------------------------------------------
    /** The requested heavy (index 0..2) or delicate part; assigned at random the first time and kept until delivered. */
    static int requested(Player p, boolean heavy) {
        int slot = heavy ? SLOT_HEAVY : SLOT_DELICATE;
        int v = Native950AgilityProgress.laps(p, slot);
        if (v < 1 || v > 3) { v = 1 + (int) (Native950AgilitySkills11.rolls().getAsDouble() * 3) % 3; Native950AgilityProgress.set(p, slot, v); }
        return v - 1;
    }
    static void newRequest(Player p, boolean heavy) {
        Native950AgilityProgress.set(p, heavy ? SLOT_HEAVY : SLOT_DELICATE, 1 + (int) (Native950AgilitySkills11.rolls().getAsDouble() * 3) % 3);
    }
    static int carriedPart(Player p, boolean heavy) {
        for (int id : heavy ? HEAVY : DELICATE) if (p.getInventory() != null && p.getInventory().containsItem(id, 1)) return id;
        return -1;
    }

    // ---- trip state (transient: a trip is abandoned by logging out) ----------------------------------------------------
    private static final String OUT_A = "P2DkOutA", OUT_G = "P2DkOutG", BACK_A = "P2DkBackA", BACK_G = "P2DkBackG";
    private static int mask(Player p, String key) { Object v = p.getTemporaryAttributtes().get(key); return v instanceof Integer ? (Integer) v : 0; }
    private static void mask(Player p, String key, int v) { p.getTemporaryAttributtes().put(key, v); }
    static final int FULL_AGILITY = 0xff, FULL_GRAPPLE = 0x7;

    /** The route completed on the way to the south-west generator (the most recent complete one), or ROUTE_NONE. */
    static int outRoute(Player p) {
        Object v = p.getTemporaryAttributtes().get("P2DkOutRoute");
        return v instanceof Integer ? (Integer) v : ROUTE_NONE;
    }
    static int backRoute(Player p) {
        if (mask(p, BACK_A) == FULL_AGILITY) return ROUTE_AGILITY;
        if (mask(p, BACK_G) == FULL_GRAPPLE) return ROUTE_GRAPPLE;
        return ROUTE_NONE;
    }
    static void resetBack(Player p) { mask(p, BACK_A, 0); mask(p, BACK_G, 0); }
    static void resetTrip(Player p) { mask(p, OUT_A, 0); mask(p, OUT_G, 0); resetBack(p); p.getTemporaryAttributtes().remove("P2DkOutRoute"); }

    // ---- gates ------------------------------------------------------------------------------------------------------
    static String refusal(Player p, Native950AgilityCourses.Obstacle row) {
        if (row.stage == STAIRS) return null;
        if (!Native950AgilitySkills11P2.questDone(p, DEATH_TO_THE_DORGESHUUN, false))
            return "You need to have completed Death to the Dorgeshuun to use this course.";
        boolean back = row.stage >= BACK_AGILITY && row.stage < OUT_GRAPPLE || row.stage >= BACK_GRAPPLE;
        boolean grapple = row.stage >= OUT_GRAPPLE;
        // "the heavy parts must be returned via the Agility Course Route" (and the delicate parts via the grapple route)
        if (back && grapple && carriedPart(p, true) != -1) return "The heavy part is too heavy to carry across on a grapple."; // local text
        if (back && !grapple && carriedPart(p, false) != -1) return "The delicate part would be damaged on this route."; // local text
        if (grapple) {
            if (p.getSkills().getLevel(Skills.RANGE) < GRAPPLE_RANGED) return "You need a Ranged level of " + GRAPPLE_RANGED + " to use this obstacle.";
            if (p.getSkills().getLevel(Skills.STRENGTH) < GRAPPLE_STRENGTH) return "You need a Strength level of " + GRAPPLE_STRENGTH + " to use this obstacle.";
            if (!Native950AgilitySkills11.hasGrapple(p)) return "You need a mithril grapple and a crossbow equipped, or an enhanced grappling hook, to use this obstacle.";
        }
        return null;
    }

    // ---- failure ----------------------------------------------------------------------------------------------------
    static boolean fails(Player p, Native950AgilityCourses.Obstacle row) {
        if (row.fail != Native950AgilityFailure.FALL) return false;
        int level = p.getSkills().getLevel(Skills.AGILITY);
        double success = level >= 99 ? 1 : SUCCESS_AT_80 + (1 - SUCCESS_AT_80) * Math.max(0, level - LEVEL) / (99.0 - LEVEL);
        return Native950AgilitySkills11.rolls().getAsDouble() >= success;
    }

    /** A free plane-0 tile under the obstacle (the lower level of the dungeon). APPROX tile (wiki: "the lower level"). */
    static WorldTile below(Native950AgilityCourses.Obstacle row) {
        int cx = (row.entry.getX() + row.end.getX()) / 2, cy = (row.entry.getY() + row.end.getY()) / 2;
        World.getRegion(new WorldTile(cx, cy, 0).getRegionId(), true);
        for (int r = 0; r <= 12; r++)
            for (int dx = -r; dx <= r; dx++) for (int dy = -r; dy <= r; dy++) {
                if (Math.max(Math.abs(dx), Math.abs(dy)) != r) continue;
                if (World.isFloorFree(0, cx + dx, cy + dy, 1)) return new WorldTile(cx + dx, cy + dy, 0);
            }
        return new WorldTile(2716, 5240, 0);
    }

    static boolean applyFall(Player p, Native950AgilityCourses.Obstacle row) {
        if (row.fail != Native950AgilityFailure.FALL) return false;
        Native950AgilitySkills11.hurt(p, FALL_LIFE_POINTS);
        boolean damaged = false;
        for (boolean heavy : new boolean[] { true, false }) {
            int part = carriedPart(p, heavy);
            if (part != -1) { p.getInventory().deleteItem(part, 1); damaged = true; }
        }
        resetBack(p);
        p.resetWalkSteps();
        p.setNextWorldTile(below(row));
        p.sendMessage(damaged ? "You fall to the level below and the part you were carrying is damaged beyond use." // local text
                : "You lose your grip and fall to the level below.");
        return true;
    }

    // ---- completion -------------------------------------------------------------------------------------------------
    static double complete(Player p, Native950AgilityCourses.Obstacle row) {
        int s = row.stage;
        if (s == STAIRS) return 0;
        if (s >= OUT_AGILITY && s < OUT_AGILITY + 8) {
            int m = mask(p, OUT_A) | 1 << s;
            if (s == OUT_AGILITY) m = 1;          // the first obstacle starts a new outward run
            mask(p, OUT_A, m);
            if (m == FULL_AGILITY) p.getTemporaryAttributtes().put("P2DkOutRoute", ROUTE_AGILITY);
        } else if (s >= BACK_AGILITY && s < BACK_AGILITY + 8) {
            int m = s == BACK_AGILITY ? 1 : mask(p, BACK_A) | 1 << (s - BACK_AGILITY);
            mask(p, BACK_A, m);
        } else if (s >= OUT_GRAPPLE && s < OUT_GRAPPLE + 3) {
            int m = s == OUT_GRAPPLE ? 1 : mask(p, OUT_G) | 1 << (s - OUT_GRAPPLE);
            mask(p, OUT_G, m);
            if (m == FULL_GRAPPLE) p.getTemporaryAttributtes().put("P2DkOutRoute", ROUTE_GRAPPLE);
            pylon(p);
        } else if (s >= BACK_GRAPPLE && s < BACK_GRAPPLE + 3) {
            int m = s == BACK_GRAPPLE ? 1 : mask(p, BACK_G) | 1 << (s - BACK_GRAPPLE);
            mask(p, BACK_G, m);
            pylon(p);
        }
        return row.xp;
    }

    /** Ranged and Strength experience of a pylon, and the 1/25 mithril grapple break. */
    static void pylon(Player p) {
        p.getSkills().addXp(Skills.RANGE, PYLON_RANGED);
        p.getSkills().addXp(Skills.STRENGTH, PYLON_STRENGTH);
        if (Native950AgilitySkills11.wearing(p, Native950AgilitySkills11.ENHANCED_GRAPPLING_HOOK)
                || p.getInventory() != null && p.getInventory().containsItem(Native950AgilitySkills11.ENHANCED_GRAPPLING_HOOK, 1)) return;
        if (Native950AgilitySkills11.rolls().getAsDouble() < 1 - GRAPPLE_BREAK) return;
        for (int slot = 0; slot < 19; slot++) {
            Item item = p.getEquipment() == null ? null : p.getEquipment().getItem(slot);
            if (item != null && (item.getId() == Native950AgilitySkills11.MITHRIL_GRAPPLE || item.getId() == Native950AgilitySkills11.MITHRIL_GRAPPLE_ALT)) {
                p.getEquipment().getItems().set(slot, null);
                p.getEquipment().refresh(slot);
                p.sendMessage("Your grapple breaks."); // local text
                return;
            }
        }
    }

    // ---- the south-west generator ----------------------------------------------------------------------------------
    static boolean handlesObject(WorldObject o, int option) {
        return option == 1 && o != null && o.getPlane() == 2
                && (o.getId() == BOILER && o.getX() == 2702 && o.getY() == 5190 || o.getId() == CONSOLE && o.getX() == 2701 && o.getY() == 5191);
    }

    /** Take-part: the boiler gives the requested heavy part, the console the requested delicate part (spanner needed). */
    static boolean takePart(Player p, WorldObject o) {
        if (p == null || !handlesObject(o, 1)) return false;
        if (Math.abs(p.getX() - o.getX()) > 2 || Math.abs(p.getY() - o.getY()) > 2 || p.getPlane() != o.getPlane()) return false;
        boolean heavy = o.getId() == BOILER;
        p.faceObject(o);
        if (!p.getInventory().containsItem(SPANNER, 1) && !Native950Toolbelt.has(p, SPANNER)) {
            p.sendMessage("You need a spanner to take a part from the generator."); return true; // local text
        }
        if (carriedPart(p, heavy) != -1) { p.sendMessage("You already have a " + (heavy ? "heavy" : "delicate") + " part."); return true; }
        if (p.getInventory().getFreeSlots() < 1) { p.sendMessage("You need a free backpack space."); return true; }
        int index = requested(p, heavy);
        p.setNextAnimation(new Animation(828));
        p.getInventory().addItem((heavy ? HEAVY : DELICATE)[index], 1);
        resetBack(p);
        p.sendMessage("You take a " + (heavy ? HEAVY_NAMES : DELICATE_NAMES)[index] + " from the " + (heavy ? "boiler." : "console."));
        return true;
    }

    // ---- Turgall ----------------------------------------------------------------------------------------------------
    static boolean handlesNpc(NPC npc, int option) {
        if (npc == null || npc.getId() != TURGALL) return false;
        String op = npc.getNative950MenuOption(option);
        return op != null && (op.equalsIgnoreCase("Help") || op.equalsIgnoreCase("Talk to") || op.equalsIgnoreCase("Talk-to"));
    }

    /**
     * Talk to / Help (the right-click Help has "reduced chat"): delivers a carried requested part when the trip went out by one
     * route and came back by the right one, hands out a spanner when the player has none, and states the two requests.
     * Returns the Agility experience paid (0 when nothing was delivered).
     */
    static double help(Player p) {
        double paid = 0;
        for (boolean heavy : new boolean[] { true, false }) {
            int want = (heavy ? HEAVY : DELICATE)[requested(p, heavy)];
            if (!p.getInventory().containsItem(want, 1)) continue;
            int out = outRoute(p), back = backRoute(p);
            int needBack = heavy ? ROUTE_AGILITY : ROUTE_GRAPPLE;
            if (out == ROUTE_NONE || back != needBack) {
                p.sendMessage("Turgall: That's the right part, but you need to bring it back through the course."); // local text
                continue;
            }
            p.getInventory().deleteItem(want, 1);
            double agility, ranged;
            if (out == back) { agility = heavy ? AGILITY_BOTH : 0; ranged = heavy ? 0 : RANGED_BOTH; }
            else { agility = MIXED_AGILITY; ranged = MIXED_RANGED; }
            if (agility > 0) Native950AgilityBoosts.award(p, agility);
            if (ranged > 0) p.getSkills().addXp(Skills.RANGE, ranged);
            paid += agility;
            newRequest(p, heavy);
            resetTrip(p);
            p.addLapsRan();
            Native950AgilityProgress.recordLap(p, COURSE);
            p.sendMessage("You give Turgall the " + (heavy ? HEAVY_NAMES : DELICATE_NAMES)[indexOf(heavy ? HEAVY : DELICATE, want)] + ".");
        }
        if (!p.getInventory().containsItem(SPANNER, 1) && !Native950Toolbelt.has(p, SPANNER) && p.getInventory().getFreeSlots() > 0) {
            p.getInventory().addItem(SPANNER, 1);
            p.sendMessage("Turgall gives you a spanner.");
        }
        p.sendMessage("Turgall: I need a " + HEAVY_NAMES[requested(p, true)] + " from the boiler or a " + DELICATE_NAMES[requested(p, false)]
                + " from the console of the old generator to the south-west."); // local text
        return paid;
    }
    private static int indexOf(int[] ids, int id) { for (int i = 0; i < ids.length; i++) if (ids[i] == id) return i; return 0; }
}
