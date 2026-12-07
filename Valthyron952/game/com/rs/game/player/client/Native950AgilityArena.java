package com.rs.game.player.client;

import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.npc.NPC;
import com.rs.game.player.Equipment;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * SKILLS11 agility: Brimhaven Agility Arena (RS3 wiki "Brimhaven Agility Arena", "Agility Arena Ticket Exchange").
 *
 * <ul>
 * <li><b>Admission</b>: Cap'n Izzy No-Beard "charges 200 coins for admission"; free after Rocking Out (quest gate
 *     predicate, enforced once the quest is native). The fee is taken by his Pay option and admits one trip down the
 *     ladder.</li>
 * <li><b>Obstacles</b>: the clickable crossings are course-13 rows of agility-courses-skills11-950.tsv; the walk-over
 *     hazards (floor spikes 24 XP / level 20, pressure pads 26 / 20, blades 0, spinning blades 28 / 40, darts 30 / 40)
 *     are floor triggers here. "Failing an obstacle will never hit for less than 20 life points"; darts also lower
 *     Agility by two. Karamja gloves 2/3/4 add 10% to obstacle and ticket experience.</li>
 * <li><b>Tickets</b>: one of the 24 ticket dispensers is active at a time and the active one changes every 59 seconds
 *     (a hint arrow marks it); the first tag starts a run and each following active dispenser tagged within its window
 *     gives an Agility Arena ticket.</li>
 * <li><b>Ticket exchange</b> (Pirate Jackie the Fruit): 1 / 10 / 100 / 1,000 tickets for 240 / 2,480 / 28,000 /
 *     320,000 Agility XP (264 / 2,728 / 30,800 / 352,000 with Karamja gloves 2 or better); herbs and the pirate hook.
 *     The native ticket shop delivers the four paired950 lamp items43254..43257 for later use.</li>
 * </ul>
 * Failure chances are not published; the wiki's qualitative column (very low .. high) is mapped to a success chance at
 * the obstacle's level rising to certainty at 99: APPROX (wiki silent). Hazard timing (blade/pads cycles) is not
 * modelled.
 */
public final class Native950AgilityArena {
    private Native950AgilityArena() { }

    static final int COURSE = Native950AgilityCourses.BRIMHAVEN;
    static final int TICKET = 2996, COINS = 995;                               // "Agility Arena ticket"
    static final int CAPN_IZZY = 437, PIRATE_JACKIE = 1055;
    static final int ENTRY_FEE = 200, ROCKING_OUT = 139;
    static final int[] DISPENSER_IDS = { 3608, 3581 };                         // "Ticket Dispenser" [Tag]
    static final int[] KARAMJA_GLOVES_2_PLUS = { 11138, 11140, 19754, 42474, 42475, 42476 };
    /** "race to the next active dispenser before 59 seconds is up". */
    static final long WINDOW_MILLIS = 59_000L;
    static final int X1 = 2759, Y1 = 9544, X2 = 2807, Y2 = 9592, PLANE = 3;

    /** The 24 dispensers at the platform centres; the north-east platform holds the ladder. */
    static final List<WorldTile> DISPENSERS = new ArrayList<>();
    static {
        for (int y = 9546; y <= 9590; y += 11) for (int x = 2761; x <= 2805; x += 11)
            if (!(x == 2805 && y == 9590)) DISPENSERS.add(new WorldTile(x, y, PLANE));
    }

    static java.util.function.LongSupplier clock = System::currentTimeMillis;

    static boolean inArena(WorldTile t) {
        return t != null && t.getPlane() == PLANE && t.getX() >= X1 && t.getX() <= X2 && t.getY() >= Y1 && t.getY() <= Y2;
    }

    // ---- active dispenser -------------------------------------------------------------------------------------------

    static long window() { return Math.floorDiv(clock.getAsLong(), WINDOW_MILLIS); }

    /**
     * The active dispenser of a window: a fixed pseudo-random pick whose index parity alternates with the window, so the
     * arrow always moves to a different pillar (the wiki publishes no order; APPROX).
     */
    static WorldTile active(long window) {
        long h = window * 0x9E3779B97F4A7C15L; h ^= (h >>> 29); h *= 0xBF58476D1CE4E5B9L; h ^= (h >>> 32);
        int index = (int) Math.floorMod(h, (long) (DISPENSERS.size() / 2)) * 2 + (int) Math.floorMod(window, 2L);
        return DISPENSERS.get(index);
    }
    private static int indexOf(WorldTile t) { for (int i = 0; i < DISPENSERS.size(); i++) if (DISPENSERS.get(i).matches(t)) return i; return -1; }

    static boolean isDispenser(WorldObject o) {
        if (o == null || o.getPlane() != PLANE) return false;
        boolean id = false; for (int d : DISPENSER_IDS) if (o.getId() == d) id = true;
        return id && indexOf(o) >= 0;
    }

    public static boolean handlesObject(WorldObject o, int option) { return option == 1 && isDispenser(o); }

    /** The free tile beside a dispenser that is nearest the player. */
    static WorldTile approach(Player p, WorldObject o) {
        WorldTile best = null; int distance = Integer.MAX_VALUE;
        for (int[] d : new int[][] { {0, -1}, {0, 1}, {-1, 0}, {1, 0} }) {
            WorldTile t = new WorldTile(o.getX() + d[0], o.getY() + d[1], o.getPlane());
            if (!com.rs.game.World.isFloorFree(t.getPlane(), t.getX(), t.getY(), 1)) continue;
            int n = Math.abs(t.getX() - p.getX()) + Math.abs(t.getY() - p.getY());
            if (n < distance) { best = t; distance = n; }
        }
        return best;
    }

    private static final String LAST_TAG = "S11ArenaLastTag", ARROW = "S11ArenaArrow", PAID = "S11ArenaPaid", HAZARD = "S11ArenaHazard", SAFE = "S11ArenaSafe";
    private static final Object TAG_STREAK=new Object();

    /** Tag: the retail messages are the 910 handler's for this minigame. Returns tickets gained. */
    static int tag(Player p, WorldObject o) {
        long w = window();
        if (!active(w).matches(o)) { p.sendMessage("You can only tag the ticket dispenser marked by the arrow."); return 0; } // local text
        Object prior = p.getTemporaryAttributtes().get(LAST_TAG);
        long last = prior instanceof Long ? (Long) prior : Long.MIN_VALUE;
        if (last == w) { p.sendMessage("You have already tagged this pillar, wait until the arrow moves again."); return 0; }
        p.getTemporaryAttributtes().put(LAST_TAG, w);
        Object priorStreak=p.getTemporaryAttributtes().get(TAG_STREAK);
        int streak=last==w-1&&priorStreak instanceof Integer?Math.min(30,(Integer)priorStreak+1):1;
        p.getTemporaryAttributtes().put(TAG_STREAK,streak);
        if(streak==30)Native950AchievementEvents.mark(p,405,0);
        if (last != w - 1) {
            p.sendMessage("You get tickets by tagging more than one pillar in a row. Tag the next pillar!");
            return 0;
        }
        if (p.getInventory().getFreeSlots() < 1 && !p.getInventory().containsItem(TICKET, 1)) {
            p.sendMessage("Inventory full. To make more room, sell, drop or bank something.");
            return 0;
        }
        // Karamja gloves 4: "25% chance of receiving double tickets" (Brimhaven Agility Arena #What to bring).
        int tickets = worn(p, 19754, 42476) && Native950AgilityCourses.rolls.getAsDouble() < 0.25 ? 2 : 1;
        if (!p.getInventory().addItem(TICKET, tickets)) return 0;
        Native950AchievementEvents.mark(p,2241,2);
        Native950AchievementEvents.mark(p,745,0);
        Native950AgilitySkills15.lapCompleted(p, COURSE); // SKILLS15 agility: Dojo Mojo pet "collecting an Agility ticket from the Brimhaven Agility Arena"
        p.sendMessage(tickets == 2 ? "You receive two Agility Arena tickets!" : "You receive an Agility Arena ticket.");
        return tickets;
    }

    // ---- hazards ----------------------------------------------------------------------------------------------------

    /** Walk-over hazards: {x1, y1, x2, y2, kind, axis (0 EW, 1 NS), gap low, gap high}. */
    static final int SPIKES = 0, PADS = 1, BLADE = 2, SPINNING = 3, DARTS = 4;
    static final double[] HAZARD_XP = { 24, 26, 0, 28, 30 };
    static final int[] HAZARD_LEVEL = { 20, 20, 1, 40, 40 };
    /** APPROX (wiki silent): the wiki's "Chance of failure" words mapped to a success chance at the obstacle level. */
    static final double[] HAZARD_BASE = { 0.75, 0.75, 1.0, 0.7, 0.7 };
    static final int[][] HAZARDS = {
        {2761, 9573, 2761, 9574, SPIKES, 1, 9571, 9576}, {2772, 9551, 2772, 9552, SPIKES, 1, 9549, 9554}, {2799, 9568, 2800, 9568, SPIKES, 0, 2797, 2802},
        {2772, 9584, 2772, 9585, PADS, 1, 9582, 9587}, {2799, 9557, 2800, 9557, PADS, 0, 2797, 2802}, {2799, 9579, 2800, 9579, PADS, 0, 2797, 2802},
        {2761, 9584, 2761, 9585, BLADE, 1, 9582, 9587}, {2783, 9551, 2783, 9552, BLADE, 1, 9549, 9554}, {2788, 9579, 2789, 9579, BLADE, 0, 2786, 2791},
        {2777, 9557, 2779, 9557, SPINNING, 0, 2775, 2780}, {2777, 9579, 2779, 9579, SPINNING, 0, 2775, 2780}, {2783, 9573, 2783, 9575, SPINNING, 1, 9571, 9576},
        {2788, 9557, 2789, 9557, DARTS, 0, 2786, 2791}, {2777, 9568, 2778, 9568, DARTS, 0, 2775, 2780},
    };

    static int hazardAt(WorldTile t) {
        if (t.getPlane() != PLANE) return -1;
        for (int i = 0; i < HAZARDS.length; i++) {
            int[] h = HAZARDS[i];
            if (t.getX() >= h[0] && t.getX() <= h[2] && t.getY() >= h[1] && t.getY() <= h[3]) return i;
        }
        return -1;
    }

    static double successChance(double base, int level, int required) {
        if (level < required) return 0;
        if (base >= 1 || level >= 99) return 1;
        return base + (1 - base) * (level - required) / (double) (99 - required);
    }

    /** Clickable obstacles: the wiki's failure words per obstacle, APPROX (wiki silent on numbers). */
    static double obstacleBase(Native950AgilityCourses.Obstacle row) {
        switch (row.id) {
            case 3565: return 0.95;                 // low wall: very low
            case 3553: case 3557: case 3564: return 0.9;   // log balance, monkey bars: low
            case 3566: case 3559: case 3561: return 0.85;  // rope swing, balancing ledge: medium-low
            case 3578: case 3551: return 0.8;       // pillar, balancing rope: medium
            case 3583: return 0.7;                  // hand holds: high
            default: return 1;                       // planks: "None (depending on player choice)"
        }
    }

    /** Planks: "One of the three planks is guaranteed to be safe, the other two ... unsafe" - lanes whose far plank is cracked. */
    static final Set<String> UNSAFE_LANES = new HashSet<>();
    static {
        for (Native950AgilityCourses.Obstacle row : Native950AgilityCourses.OBSTACLES)
            if (row.course == COURSE && row.id >= 3570 && row.id <= 3571) UNSAFE_LANES.add(lane(row));
    }
    static String lane(Native950AgilityCourses.Obstacle row) { return (Math.min(row.entry.getX(), row.end.getX())) + "," + row.entry.getY(); }
    static boolean unsafePlank(Native950AgilityCourses.Obstacle row) { return row.id >= 3570 && row.id <= 3572 && UNSAFE_LANES.contains(lane(row)); }

    static boolean fails(Player p, Native950AgilityCourses.Obstacle row) {
        if (row.stage == -1) return false;
        if (unsafePlank(row)) return true; // the cracked plank always breaks, cape or not
        if (Native950SkillcapePerks.agility(p)) return false;
        return Native950AgilityCourses.rolls.getAsDouble() >= successChance(obstacleBase(row), p.getSkills().getLevel(Skills.AGILITY), row.level);
    }

    /** "Damage received from failed obstacles scale with the player's current life points ... never ... less than 20". */
    static int damage(Player p) { return Math.max(20, (int) Math.floor(p.getHitpoints() * 10 * 0.1)); } // APPROX scale 10%

    static boolean karamjaGloves(Player p) { return worn(p, KARAMJA_GLOVES_2_PLUS); }
    static boolean worn(Player p, int... ids) {
        if (p == null || p.getEquipment() == null || p.getEquipment().getItem(Equipment.SLOT_HANDS) == null) return false;
        int hands = p.getEquipment().getItem(Equipment.SLOT_HANDS).getId();
        for (int id : ids) if (hands == id) return true;
        return false;
    }
    /** Karamja gloves 2/3/4: "a 10% boost to all experience gained via obstacles and tickets". */
    static double arenaXp(Player p, double base) { return karamjaGloves(p) ? base * 1.1 : base; }

    // ---- ticks ------------------------------------------------------------------------------------------------------

    public static void tick(Player p) {
        if (p == null || !p.isNative950()) return;
        boolean inside = inArena(p);
        Object arrow = p.getTemporaryAttributtes().get(ARROW);
        if (!inside) {
            if (arrow != null) { p.getTemporaryAttributtes().remove(ARROW); Native950QuestPresentation.clearHintArrow(p); }
            p.getTemporaryAttributtes().remove(HAZARD);
            return;
        }
        long w = window();
        if (!(arrow instanceof Long) || (Long) arrow != w) {
            p.getTemporaryAttributtes().put(ARROW, w);
            Native950QuestPresentation.hintArrow(p, active(w));
        }
        if (p.isLocked() || p.isDead()) return;
        int h = hazardAt(p);
        Object prior = p.getTemporaryAttributtes().get(HAZARD);
        int last = prior instanceof Integer ? (Integer) prior : -1;
        if (h < 0) p.getTemporaryAttributtes().put(SAFE, new WorldTile(p));
        if (h == last) return;
        if (h < 0) { p.getTemporaryAttributtes().remove(HAZARD); return; }
        p.getTemporaryAttributtes().put(HAZARD, h);
        int[] hz = HAZARDS[h]; int kind = hz[4];
        double base = kind == BLADE ? (p.getRun() ? 1.0 : 0.5) : HAZARD_BASE[kind]; // blade: "None if running" APPROX walking 50%
        boolean capeSaves = Native950SkillcapePerks.agility(p) && kind != BLADE;  // "The perk of the Agility cape will not guarantee success on this obstacle."
        boolean failed = !capeSaves && Native950AgilityCourses.rolls.getAsDouble() >= successChance(base, p.getSkills().getLevel(Skills.AGILITY), HAZARD_LEVEL[kind]) && !Native950AgilitySkills15.saved(p); // SKILLS15 agility: toadflax incense
        if (failed) {
            Native950AgilitySkills11.hurt(p, damage(p));
            if (kind == DARTS) p.getSkills().set(Skills.AGILITY, Math.max(1, p.getSkills().getLevel(Skills.AGILITY) - 2)); // "lower a player's Agility level by two"
            // Thrown back to the platform the player came from (the last tile they stood on outside a hazard).
            Object safe = p.getTemporaryAttributtes().get(SAFE);
            int from = safe instanceof WorldTile ? (hz[5] == 0 ? ((WorldTile) safe).getX() : ((WorldTile) safe).getY()) : (hz[5] == 0 ? p.getX() : p.getY());
            int back = from < hz[6] ? hz[6] - 1 : from > hz[7] ? hz[7] + 1 : hz[6] - 1;
            p.resetWalkSteps();
            p.setNextWorldTile(hz[5] == 0 ? new WorldTile(back, p.getY(), PLANE) : new WorldTile(p.getX(), back, PLANE));
            p.getTemporaryAttributtes().remove(HAZARD);
            p.sendMessage("You are hit by the trap and thrown back.");
            return;
        }
        if (HAZARD_XP[kind] > 0) Native950AgilityBoosts.award(p, arenaXp(p, HAZARD_XP[kind]));
    }

    // ---- admission and exchange -------------------------------------------------------------------------------------

    static boolean paid(Player p) { return Boolean.TRUE.equals(p.getTemporaryAttributtes().get(PAID)); }
    static boolean freeEntry(Player p) { return Native950QuestRegistry.implemented(ROCKING_OUT) && Native950QuestRegistry.status(p, ROCKING_OUT) == 2; }

    static String refusal(Player p, Native950AgilityCourses.Obstacle row) {
        if (row.stage == -1 && row.id == 3617 && !paid(p) && !freeEntry(p))
            return "You need to pay Cap'n Izzy No-Beard 200 coins before you can enter the arena."; // local text
        return null;
    }
    static void entered(Player p) { p.getTemporaryAttributtes().remove(PAID); }

    static boolean pay(Player p) {
        if (paid(p) || freeEntry(p)) { p.sendMessage("Cap'n Izzy No-Beard waves you through to the arena."); return true; }
        if (!p.getInventory().containsItem(COINS, ENTRY_FEE)) { p.sendMessage("You need 200 coins to enter the Brimhaven Agility Arena."); return false; }
        p.getInventory().deleteItem(COINS, ENTRY_FEE);
        p.getTemporaryAttributtes().put(PAID, Boolean.TRUE);
        p.sendMessage("You pay Cap'n Izzy No-Beard 200 coins to enter the arena.");
        return true;
    }

    /** Agility Arena Ticket Exchange: {tickets, Agility XP} for the four lamps. */
    static final int[][] XP_OFFERS = { {1, 240}, {10, 2480}, {100, 28000}, {1000, 320000} };
    /** {tickets, item}: toadflax 1, wergali 5, snapdragon 10, pirate hook (left) 800. */
    static final int[][] ITEM_OFFERS = { {1, 2998}, {5, 14854}, {10, 3000}, {800, 2997} };

    static boolean buyXp(Player p,int offer) { return offer>=0&&offer<4&&Native950AgilityArenaShop.buy(p,offer,1,()->true); }
    static boolean buyItem(Player p,int offer) { return offer>=0&&offer<4&&Native950AgilityArenaShop.buy(p,new int[]{5,7,9,10}[offer],1,()->true); }

    public static boolean handlesNpc(NPC npc, int option) {
        if (npc == null || option < 1 || option > 5) return false;
        String op = npc.getNative950MenuOption(option);
        if (npc.getId() == CAPN_IZZY) return "Pay".equalsIgnoreCase(op);
        if (npc.getId() == PIRATE_JACKIE) return "Trade".equalsIgnoreCase(op);
        return false;
    }

    public static void interactNpc(Player p, NPC npc, int option, Native950ProductionMenu menu) {
        if (npc.getId() == CAPN_IZZY) { pay(p); return; }
        Native950AgilityArenaShop.open(p,npc);
    }
}
