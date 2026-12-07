package com.rs.game.player.client;

import com.rs.game.Entity;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * SKILLS11P2 slayer - the SHARED finishing-blow capability (owner: slayer, AGENT-BRIEF ownership matrix).
 *
 * <p>Creatures that need a finishing blow cannot die from ordinary damage: their life points stop at the lowest engine
 * unit (10 LP) until the finishing item is USED on them (item-on-NPC, or the cache NPC option "Salt" / "Cool off" /
 * "Smash" / "Spray fungicide" with the item carried or on the tool belt) at or below the wiki threshold. With the
 * Slayer Rewards unlock "Learn how to deliver killing blows quicker" (400 points, {@link Native950SlayerRewards.Learn#QUICK_BLOWS})
 * they "die when they reach zero life points like normal monsters, as long as the item required to kill them is in the
 * backpack or tool belt. This ability functions with ranged and magic attacks" and "The item may still be used to kill a
 * monster slightly above zero life points as before" ({@code Template:Slayer Rewards stock}, fetched 29 Sep 2026).</p>
 *
 * <p>Thresholds are the creature pages' (29 Sep 2026); where an item page disagrees the creature page wins and the
 * disagreement is listed in the report:</p>
 * <ul>
 *   <li>[[Rock slug]]: "Rock slugs can only be successfully killed with a bag of salt (which is used up) or salt shaker
 *       when their life points drop to 1-607 (15% of their maximum life points) ... If the bag of salt is accidentally
 *       used before ... it will still be used up but have no effect" ([[Bag of salt]] says 240 - older text).</li>
 *   <li>[[Desert lizard]]: "Ice coolers must be used on them when they reach 1-30 life points ... If an ice cooler is
 *       accidentally used when there is more than 30 life points, it will still be used up" ([[Ice cooler]] says 10-20).</li>
 *   <li>[[Gargoyle]]: "A rock hammer ... is required to finish them off, when their health drops below 1,050 ... life
 *       points. This is done by right-clicking the gargoyle and selecting "Smash"" ([[Rock hammer]] says 1,005).</li>
 *   <li>[[Mutated zygomite]] / [[Fungicide spray]]: "reduce it to below about 350 life points and then use fungicide
 *       spray on it"; ten charges (7421 = 10 ... 7430 = 1, 7431 = 0); "Mutated zygomites can no longer be killed when a
 *       player has an empty fungicide spray can" (patch note); the fungicide shaker is an infinite spray on the tool belt.</li>
 * </ul>
 * Ids (cache 2721, names checked in dumps/items.txt, dumps/npcs.txt): bag of salt 4161, salt shaker 34960, ice cooler 6696,
 * ice shaker 34961, rock hammer 4162, fungicide spray 10..0 7421..7431, fungicide shaker 34962; rock slugs 1631/1632,
 * lizard 2803, desert lizards 2804-2806, small lizards 2807/2808, gargoyles 1610/1827/24721/24722, mutated zygomites
 * 3346/3347. The NPC option labels are the cache's own (op3 Salt / Cool off / Smash, op4 Spray fungicide).
 */
public final class Native950SlayerFinishingBlows {
    private Native950SlayerFinishingBlows() { }

    public static final int BAG_OF_SALT = 4161, SALT_SHAKER = 34960, ICE_COOLER = 6696, ICE_SHAKER = 34961,
            ROCK_HAMMER = 4162, SPRAY_FULL = 7421, SPRAY_EMPTY = 7431, FUNGICIDE_SHAKER = 34962;

    /** One finishing-blow family. */
    public static final class Spec {
        public final String name, option;
        public final int categoryId, thresholdLp, thresholdPercent;
        public final int[] npcIds, consumed, reusable;
        public final boolean spray;
        Spec(String name, int categoryId, String option, int thresholdLp, int thresholdPercent, int[] npcIds,
                int[] consumed, int[] reusable, boolean spray) {
            this.name = name; this.categoryId = categoryId; this.option = option; this.thresholdLp = thresholdLp;
            this.thresholdPercent = thresholdPercent; this.npcIds = npcIds; this.consumed = consumed; this.reusable = reusable;
            this.spray = spray;
        }
        /** Highest life points at which the finishing item works, for this creature's maximum. */
        public int threshold(int maxLifePoints) {
            return thresholdPercent > 0 ? maxLifePoints * thresholdPercent / 100 : thresholdLp;
        }
    }

    public static final Spec ROCK_SLUG = new Spec("rock slug", 51, "Salt", 0, 15, new int[] {1631, 1632},
            new int[] {BAG_OF_SALT}, new int[] {SALT_SHAKER}, false);
    public static final Spec DESERT_LIZARD = new Spec("lizard", 68, "Cool off", 30, 0, new int[] {2803, 2804, 2805, 2806, 2807, 2808},
            new int[] {ICE_COOLER}, new int[] {ICE_SHAKER}, false);
    /** "below 1,050" life points: 1,049 is the highest that works. */
    public static final Spec GARGOYLE = new Spec("gargoyle", 46, "Smash", 1049, 0, new int[] {1610, 1827, 24721, 24722},
            new int[0], new int[] {ROCK_HAMMER}, false);
    public static final Spec ZYGOMITE = new Spec("zygomite", 74, "Spray fungicide", 350, 0, new int[] {3346, 3347},
            new int[0], new int[] {FUNGICIDE_SHAKER}, true);

    private static final Map<Integer, Spec> BY_NPC;
    static {
        Map<Integer, Spec> m = new LinkedHashMap<>();
        for (Spec s : new Spec[] {ROCK_SLUG, DESERT_LIZARD, GARGOYLE, ZYGOMITE}) for (int id : s.npcIds) m.put(id, s);
        BY_NPC = Collections.unmodifiableMap(m);
    }
    public static Map<Integer, Spec> table() { return BY_NPC; }
    public static Spec spec(int npcId) { return BY_NPC.get(npcId); }
    public static boolean covers(int npcId) { return BY_NPC.containsKey(npcId); }

    /** The creature the current finishing blow is allowed to kill (world thread only). */
    private static NPC finishing;

    // ------------------------------------------------------------------------------------------ items
    static boolean isSpray(int itemId) { return itemId >= SPRAY_FULL && itemId <= SPRAY_EMPTY; }
    /** Charges left in a fungicide spray id (10 .. 0), or -1. */
    static int sprayCharges(int itemId) { return isSpray(itemId) ? SPRAY_EMPTY - itemId : -1; }
    /** A backpack item that may be used on the creature (an empty spray is accepted so it can say it is empty). */
    static boolean usable(Spec s, int itemId) {
        if (s == null) return false;
        if (s.spray && isSpray(itemId)) return true;
        for (int id : s.consumed) if (id == itemId) return true;
        for (int id : s.reusable) if (id == itemId) return true;
        return false;
    }
    private static boolean backpack(Player p, int id) {
        try { return p.getInventory() != null && p.getInventory().containsItem(id, 1); } catch (RuntimeException e) { return false; }
    }
    /** The item the finishing blow would use now: a tool-belt or backpack reusable, else a backpack consumable/charged spray. */
    static int carried(Player p, Spec s) {
        if (p == null || s == null) return -1;
        for (int id : s.reusable) if (Native950Toolbelt.has(p, id) || backpack(p, id)) return id;
        for (int id : s.consumed) if (backpack(p, id)) return id;
        // [[Fungicide spray]] trivia: "the spray with more charge is used first".
        if (s.spray) for (int id = SPRAY_FULL; id < SPRAY_EMPTY; id++) if (backpack(p, id)) return id;
        return -1;
    }
    /** Uses up the item's share: a bag of salt / ice cooler is consumed, a spray loses one charge, the rest are kept. */
    private static void spend(Player p, int itemId, int slot) {
        if (isSpray(itemId)) {
            int at = slot >= 0 && p.getInventory().getItem(slot) != null && p.getInventory().getItem(slot).getId() == itemId
                    ? slot : p.getInventory().getItems().getThisItemSlot(itemId);
            if (at < 0) return;
            p.getInventory().getItems().set(at, new Item(itemId + 1, 1));
            p.getInventory().refresh(at);
            return;
        }
        Spec any = null;
        for (Spec s : BY_NPC.values()) for (int id : s.consumed) if (id == itemId) any = s;
        if (any == null) return;
        if (slot >= 0 && p.getInventory().getItem(slot) != null && p.getInventory().getItem(slot).getId() == itemId)
            p.getInventory().deleteItem(slot, new Item(itemId, 1));
        else p.getInventory().deleteItem(itemId, 1);
    }

    // ------------------------------------------------------------------------------------------ the damage floor
    static boolean quickKills(Player p) { return p != null && Native950SlayerRewards.learned(p, Native950SlayerRewards.Learn.QUICK_BLOWS); }

    /**
     * {@code Native950MeleeCombat.damage} hook (every native hit on an NPC): a finishing-blow creature keeps its last
     * engine unit unless this is the finishing blow itself, or the attacker (or a familiar's owner) has Quicker killing
     * blows and carries the item - then the item's share is spent and the creature dies normally.
     */
    public static int damage(Entity source, NPC target, int requested) {
        if (target == null || requested <= 0) return requested;
        Spec s = spec(target.getId());
        if (s == null || finishing == target) return requested;
        int hp = target.getHitpoints();
        if (requested < hp) return requested;
        Player p = source instanceof Player ? (Player) source : source instanceof NPC ? Native950Familiars.owner((NPC) source) : null;
        int item = carried(p, s);
        if (quickKills(p) && item >= 0) {
            spend(p, item, -1); // APPROX (wiki silent): the quick kill spends the same share as a used item
            return requested;
        }
        int held = Math.max(0, hp - 1);
        if (p != null && hp > 1) p.sendMessage(item >= 0 ? floorMessage(s) : gearMessage(s)); // APPROX (wiki silent): hint text
        return held;
    }
    static String floorMessage(Spec s) { return "The " + s.name + " is weak enough to finish off."; }
    static String gearMessage(Spec s) {
        Native950SlayerAssets.Gear gear = Native950SlayerAssets.gear(s.categoryId);
        return gear != null && gear.message != null ? gear.message : "You need something to finish off the " + s.name + ".";
    }
    /**
     * The task-credit check: a covered creature can only die through this class (a used item, or a carried item with the
     * unlock), so its death needs no second "item carried" test - the last bag of salt may just have been used up.
     */
    public static boolean creditNeedsNoItem(int npcId) { return covers(npcId); }

    // ------------------------------------------------------------------------------------------ item-on-NPC and option
    /** Item-on-NPC claim ({@code Native950Interactions.itemOnNpc}, marked SKILLS11P2 slayer). */
    public static boolean acceptsItem(Player p, NPC npc, int itemId) {
        return p != null && p.isNative950() && npc != null && npc.isNative950() && usable(spec(npc.getId()), itemId);
    }
    /** The cache option (Salt / Cool off / Smash / Spray fungicide) of a covered creature. */
    public static boolean handlesOption(NPC npc, int option) {
        if (npc == null || !npc.isNative950()) return false;
        Spec s = spec(npc.getId());
        return s != null && s.option.equalsIgnoreCase(npc.getNative950MenuOption(option));
    }
    /** NPC option: the tool-belt or backpack item is used on the creature. */
    public static void option(Player p, NPC npc) {
        Spec s = npc == null ? null : spec(npc.getId());
        if (p == null || s == null) return;
        int item = carried(p, s);
        if (item < 0) {
            if (s.spray && backpack(p, SPRAY_EMPTY)) { p.sendMessage(emptySpray()); return; }
            p.sendMessage(gearMessage(s)); return;
        }
        String msg = use(p, npc, -1, item);
        if (msg != null) p.sendMessage(msg);
    }
    /** Item-on-NPC after arrival. */
    public static void useItem(Player p, NPC npc, int slot, int itemId) {
        String msg = use(p, npc, slot, itemId);
        if (msg != null) p.sendMessage(msg);
    }
    static String emptySpray() { return "Your fungicide spray is empty; refill it with fungicide."; } // APPROX (wiki silent): text

    /** Returns the message to show, or null after a successful finishing blow. */
    static String use(Player p, NPC npc, int slot, int itemId) {
        Spec s = npc == null ? null : spec(npc.getId());
        if (p == null || s == null || !usable(s, itemId)) return "Nothing interesting happens.";
        if (npc.isDead() || npc.hasFinished()) return null;
        if (itemId == SPRAY_EMPTY) return emptySpray();
        String refusal = Native950Slayer.attackRefusal(p, npc);
        if (refusal != null) return refusal;
        Native950MeleeCombat combat = p.getNative950Combat();
        if (combat == null || !combat.supports(npc)) return "You cannot attack that creature right now.";
        int lp = npc.getHitpoints() * Native950CombatUnits.LIFE_POINTS_PER_ENGINE_HP;
        int maxLp = npc.getMaxHitpoints() * Native950CombatUnits.LIFE_POINTS_PER_ENGINE_HP;
        boolean consumable = false;
        for (int id : s.consumed) consumable |= id == itemId;
        if (lp > s.threshold(maxLp)) {
            // [[Bag of salt]] / [[Ice cooler]]: used too early "it will still be used up but have no effect".
            if (consumable) spend(p, itemId, slot);
            return "The " + s.name + " is not weak enough yet."; // APPROX (wiki silent): text
        }
        if (consumable || isSpray(itemId)) spend(p, itemId, slot);
        finishing = npc;
        try { combat.abilityHit(p, npc, Math.max(1, npc.getHitpoints()) * 4, true); }
        finally { finishing = null; }
        return npc.isDead() ? null : "You cannot finish off the " + s.name + " right now.";
    }
}
