package com.rs.game.player.client;

import com.rs.game.World;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import java.io.BufferedReader;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Tool-gizmo perks while gathering with an augmented pickaxe or hatchet (RS3 wiki perk pages; the Perks page's
 * tool table says which skills each affects). Only the augmented tool actually in use counts, and only while the
 * charge pack powers it.
 *
 * <ul>
 * <li>Honed: woodcutting success chance x(1 + 2%/rank); mining 2%/rank chance of an additional ore.</li>
 * <li>Furnace: woodcutting 5%/rank chance to consume the log for double experience; mining 5%/rank chance a
 *     swing makes no progress but gives double experience.</li>
 * <li>Polishing: 3%/rank chance the resource is transmuted one tier up (wiki table, invention-polishing-950.tsv);
 *     the experience stays that of the original.</li>
 * <li>Refined: 5%/rank chance a tree does not deplete.</li>
 * <li>Imp Souled: 3%/rank chance the gathered resource goes to the bank (ores to the metal bank) for 30 prayer
 *     points; never below 30 points.</li>
 * <li>Scraps: one extra log when a tree is felled.</li>
 * <li>Careless (mining): +2%/rank damage, stamina drain 10 + 1/rank per swing.</li>
 * <li>Fortune (ancient): 0.5%/rank chance the gathered resources are doubled into the bank.</li>
 * <li>Brassican (any gizmo): 50% chance of a cabbage each minute.</li>
 * </ul>
 * Every chance is x1.1 on a level-20 tool.
 */
public final class Native950InventionToolPerks {
    static Random random = null;
    private static Map<String, Map<Integer, List<Integer>>> polishing;
    public static final int CABBAGE = 1965;

    private Native950InventionToolPerks() {}

    static double unit() { return random != null ? random.nextDouble() : ThreadLocalRandom.current().nextDouble(); }
    static int nextInt(int bound) { return random != null ? random.nextInt(bound) : ThreadLocalRandom.current().nextInt(bound); }

    /** Augmentable fishing tools of this cache (Tavia's fishing rod, dragon harpoon, crystal fishing rod). */
    static final int[] FISHING_BASES = {42276, 60101, 35719, 37546, 50152}; // BIG8P2 invention: + rod-o-matic (new) originals

    /** The powered augmented tool the player wields for {@code skill}, or null. */
    public static Item tool(Player p, int skill) {
        if (p == null || !p.isNative950()) return null;
        try {
            if (skill == Skills.MINING && Native950InventionTools.pickaxe(p) == null) return null;
            if (skill == Skills.WOODCUTTING && Native950InventionTools.hatchet(p) == null) return null;
            if (skill == Skills.FISHING && fishingTool(p) == null) return null;
        } catch (RuntimeException unavailable) { return null; }
        if (skill != Skills.MINING && skill != Skills.WOODCUTTING && skill != Skills.FISHING) return null;
        Item held = p.getEquipment().getItem(3);
        return held != null && Native950ChargePack.powered(p, held) ? held : null;
    }

    /** The wielded augmented fishing tool (any charge state), or null. */
    static Item fishingTool(Player p) {
        Item held = p.getEquipment() == null ? null : p.getEquipment().getItem(3);
        if (held == null || !Native950ChargePack.isAugmented(held) || !Native950ChargePack.universal(held)) return null;
        int base = held.getInventionData().getOriginalItemId();
        for (int b : FISHING_BASES) if (b == base) return held;
        return null;
    }

    // ------------------------------------------------------------------ fishing

    /**
     * Charge for one fishing attempt with the tool the attempt resolved to. Only a wielded augmented fishing tool is
     * charged; an unpowered one refuses (like the augmented pickaxe/hatchet).
     */
    public static boolean fishingUse(Player p, int toolId) {
        Item held = fishingTool(p);
        if (held == null || held.getId() != toolId) return true;
        if (!Native950ChargePack.powered(p, held)) { p.sendMessage("Your augmented tool needs divine charges. Recharge your charge pack before gathering."); return false; }
        return Native950ChargePack.spend(p, Collections.singletonList(held));
    }

    /** Honed while fishing: "multiplies the highchance and lowchance". */
    public static int[] honedChances(Player p, int[] chances) {
        Item tool = tool(p, Skills.FISHING);
        double m = tool == null ? 0 : Native950InventionPerks.toolChance(p, tool, Native950InventionPerks.HONED, 0.02);
        if (m <= 0) return chances;
        return new int[]{(int) Math.floor(chances[0] * (1 + m)), (int) Math.floor(chances[1] * (1 + m))};
    }

    /** A caught fish: Furnace / Imp Souled / Fortune, then the tool's item XP. Returns the Fishing XP to award. */
    public static double fishingXp(Player p, int fishId, double xp) { return fishingXp(p,fishId,xp,false); }

    /** Shark-consumed fish still earn tool XP and can trigger Furnace, without deleting an older backpack fish. */
    public static double fishingXp(Player p, int fishId, double xp, boolean alreadyConsumed) {
        Item tool = tool(p, Skills.FISHING);
        if (tool == null) return xp;
        double out = afterGather(p, Skills.FISHING, fishId, 1, xp, alreadyConsumed);
        Native950InventionExperience.skilling(p, tool, Skills.FISHING, out);
        prosper(p, tool, Skills.FISHING);
        return out;
    }

    static boolean roll(Player p, Item tool, int perk, double perRank) {
        return tool != null && unit() < Native950InventionPerks.toolChance(p, tool, perk, perRank);
    }

    // ------------------------------------------------------------------ woodcutting

    /** Honed on the 1/2,560,000 woodcutting roll: both chances scale, so the interpolated value scales too. */
    public static int honedWoodcutting(Player p, int roll, int denominator) {
        Item tool = tool(p, Skills.WOODCUTTING);
        if (tool == null || roll <= 0) return roll;
        double m = Native950InventionPerks.toolChance(p, tool, Native950InventionPerks.HONED, 0.02);
        return m <= 0 ? roll : (int) Math.min(denominator - 1L, (long) Math.floor(roll * (1 + m)));
    }

    /** Refined: the tree survives this depletion roll. */
    public static boolean refinedKeeps(Player p, int skill) {
        Item tool = tool(p, skill);
        if (!roll(p, tool, Native950InventionPerks.REFINED, 0.05)) return false;
        p.sendMessage("Your refined perk prevented the resource from being depleted.");
        return true;
    }

    /** Scraps: one more log as the tree is felled (backpack, else the floor). */
    public static void scraps(Player p, int logId) {
        Item tool = tool(p, Skills.WOODCUTTING);
        if (tool == null || logId <= 0 || Native950InventionPerks.toolRank(p, tool, Native950InventionPerks.SCRAPS) == 0) return;
        giveOrDrop(p, logId, 1);
        p.sendMessage("Your Scraps perk gives you an extra log as the tree is felled!");
    }

    // ------------------------------------------------------------------ mining

    /** Careless: +2%/rank mining damage. */
    public static int miningDamage(Player p, int damage) { return miningDamage(p, damage, false); }

    /** Careless +2%/rank; Explosive +20% on core rocks (wiki: "your mining damage is increased by 20%"). */
    public static int miningDamage(Player p, int damage, boolean coreRock) {
        Item tool = tool(p, Skills.MINING);
        int careless = tool == null ? 0 : Native950InventionPerks.toolRank(p, tool, Native950InventionPerks.CARELESS);
        double m = (1 + 0.02 * careless) * (explosive(p, coreRock) ? 1.2 : 1);
        return m == 1 ? damage : (int) Math.floor(damage * m);
    }

    /** Explosive: on core rocks, +20% damage "but rockertunities will no longer spawn". */
    public static boolean explosive(Player p, boolean coreRock) {
        Item tool = coreRock ? tool(p, Skills.MINING) : null;
        return tool != null && Native950InventionPerks.toolRank(p, tool, Native950InventionPerks.EXPLOSIVE) > 0;
    }

    /** Careless: stamina per swing (10 base, +1 per rank). */
    public static int staminaCost(Player p, int base) {
        Item tool = tool(p, Skills.MINING);
        int careless = tool == null ? 0 : Native950InventionPerks.toolRank(p, tool, Native950InventionPerks.CARELESS);
        return base + careless * base / 10;
    }

    /** Furnace while mining: this swing makes no progress but its experience is doubled. */
    public static boolean miningFurnace(Player p) {
        Item tool = tool(p, Skills.MINING);
        if (!roll(p, tool, Native950InventionPerks.FURNACE, 0.05)) return false;
        p.sendMessage("Your furnace perk gives you extra XP, but causes no damage.");
        return true;
    }

    /** Honed while mining: an additional ore. */
    public static int honedExtraOre(Player p) {
        return roll(p, tool(p, Skills.MINING), Native950InventionPerks.HONED, 0.02) ? 1 : 0;
    }

    // ------------------------------------------------------------------ shared

    static synchronized Map<String, Map<Integer, List<Integer>>> polishing() {
        if (polishing != null) return polishing;
        Map<String, Map<Integer, List<Integer>>> out = new HashMap<>();
        try (BufferedReader in = new BufferedReader(Native950InventionPins.reader("invention-polishing-950.tsv"))) {
            for (String line = in.readLine(); line != null; line = in.readLine()) {
                if (line.isEmpty() || line.charAt(0) == '#') continue;
                String[] c = line.split("\t");
                out.computeIfAbsent(c[0], k -> new HashMap<>()).computeIfAbsent(Integer.parseInt(c[1]), k -> new ArrayList<>()).add(Integer.parseInt(c[2]));
            }
        } catch (IOException e) { throw new IllegalStateException(e); }
        polishing = Collections.unmodifiableMap(out);
        return polishing;
    }

    /** The upgraded resource id when Polishing triggers, else {@code resource}. */
    public static int polish(Player p, int skill, int resource) {
        int up = polishUpgrade(skill, resource);
        if (up < 0 || !roll(p, tool(p, skill), Native950InventionPerks.POLISHING, 0.03)) return resource;
        p.sendMessage("Your Polishing perk upgrades the gathered resource.");
        return up;
    }

    /**
     * Wiki Polishing / Endless Harvest table: one tier up for {@code resource}, or -1 when that skill has no
     * published upgrade. Branched rows (mithril -> adamantite or luminite) pick one target at random.
     */
    public static int polishUpgrade(int skill, int resource) {
        String key = skill == Skills.MINING ? "mining" : skill == Skills.WOODCUTTING ? "woodcutting" : skill == Skills.FISHING ? "fishing"
                : skill == Skills.RUNECRAFTING ? "runecrafting" : null;
        if (key == null || resource <= 0) return -1;
        List<Integer> targets = polishing().getOrDefault(key, Collections.<Integer, List<Integer>>emptyMap()).get(resource);
        if (targets == null || targets.isEmpty()) return -1;
        return targets.get(nextInt(targets.size()));
    }

    /** BIG8P2 invention: Polishing on crafted runes (wiki Polishing, Runecrafting tab; 12 May 2025) with the binding rod in use. */
    public static int polishRunes(Player p, Item tool, int rune) { return polishRunes(p, tool, rune, true); }
    static int polishRunes(Player p, Item tool, int rune, boolean announce) {
        List<Integer> targets = polishing().getOrDefault("runecrafting", Collections.<Integer, List<Integer>>emptyMap()).get(rune);
        if (targets == null || !roll(p, tool, Native950InventionPerks.POLISHING, 0.03)) return rune;
        if (announce) p.sendMessage("Your Polishing perk upgrades the crafted resource.");
        return targets.get(nextInt(targets.size()));
    }

    /**
     * After {@code amount} x {@code resource} reached the backpack: Furnace (woodcutting) consumes one for double
     * experience, Imp Souled banks them, Fortune banks a duplicate. Returns the experience to award.
     */
    public static double afterGather(Player p, int skill, int resource, int amount, double xp) {
        return afterGather(p,skill,resource,amount,xp,false);
    }
    /** Resources already banked by a porter still trigger Fortune and Charitable; no older backpack item is consumed. */
    public static double afterBankedGather(Player p,int skill,int resource,int amount,double xp){return afterGather(p,skill,resource,amount,xp,true);}
    private static double afterGather(Player p, int skill, int resource, int amount, double xp, boolean alreadyConsumed) {
        Item tool = tool(p, skill);
        if (tool == null || resource <= 0 || amount <= 0) return xp;
        charitable(p, tool, resource); // BIG8P2 invention
        if ((skill == Skills.WOODCUTTING || skill == Skills.FISHING) && roll(p, tool, Native950InventionPerks.FURNACE, 0.05)
                && (alreadyConsumed || Native950Skilling.exchange(p, new Item[]{new Item(resource, 1)}, new Item[0]))) {
            p.sendMessage(skill == Skills.FISHING ? "Your furnace perk consumes a fish and gives you extra XP." : "Your furnace perk consumes some wood and gives you extra XP.");
            xp *= 2;
            amount--;
        }
        if (!alreadyConsumed && amount > 0 && p.getPrayer().getPrayerpoints() >= 30 && roll(p, tool, Native950InventionPerks.IMP_SOULED, 0.03)) {
            boolean metal = skill == Skills.MINING && Native950MetalBank.deposit(p, resource, amount, false);
            if (!metal && Native950Skilling.exchange(p, new Item[]{new Item(resource, amount)}, new Item[0])) bank(p, resource, amount);
            p.getPrayer().drainPrayer(30, true);
            p.sendMessage("Your imp-souled perk transports your items to your " + (metal ? "metal bank" : "bank") + ": "
                    + Native950CacheItems.definition(resource).name);
        }
        if (roll(p, tool, Native950InventionPerks.FORTUNE, 0.005)) {
            int doubled = Math.max(1, amount);
            bank(p, resource, doubled);
            p.sendMessage("Your Fortune perk has doubled the following item and sent it to your bank: " + doubled + " x "
                    + Native950CacheItems.definition(resource).name + ".");
        }
        return xp;
    }

    /**
     * BIG8P2 invention: Charitable (wiki) - 1% per rank, when a resource is gathered, the same item appears at a random
     * nearby player's feet (up to four squares away), visible only to them at first.
     */
    static void charitable(Player p, Item tool, int resource) {
        if (Native950InventionPerks.toolRank(p, tool, Native950InventionPerks.CHARITABLE) <= 0 || !roll(p, tool, Native950InventionPerks.CHARITABLE, 0.01)) return;
        List<Player> near = new ArrayList<>();
        for (Player other : World.getPlayers())
            if (other != null && other != p && other.isActive() && !other.hasFinished() && other.getPlane() == p.getPlane()
                    && Math.abs(other.getX() - p.getX()) <= 4 && Math.abs(other.getY() - p.getY()) <= 4) near.add(other);
        if (near.isEmpty()) return;
        Player lucky = near.get(nextInt(near.size()));
        World.addGroundItem(new Item(resource, 1), new WorldTile(lucky), lucky, true, 60);
        String name = Native950CacheItems.definition(resource).name;
        p.sendFilteredMessage("Your charitable perk caused an item to appear at " + lucky.getDisplayName() + "'s feet.");
        lucky.sendMessage("<col=00ff00>" + p.getDisplayName() + "'s charitable perk caused an item to appear at your feet: " + name + "</col>");
    }

    static void bank(Player p, int id, int amount) {
        try {
            if (p.getBank() != null && (p.getBank().containsItem(id, 1) || p.getBank().hasBankSpace())) {
                p.getBank().addItem(new Item(id, amount), false);
                return;
            }
        } catch (RuntimeException unavailable) { /* fall through to the floor */ }
        World.addGroundItem(new Item(id, amount), new WorldTile(p), p, true, 60);
    }

    static void giveOrDrop(Player p, int id, int amount) {
        if (Native950Skilling.hasSpace(p, id, amount) && Native950Skilling.giveItem(p, id, amount)) return;
        World.addGroundItem(new Item(id, amount), new WorldTile(p), p, true, 60);
    }

    // ------------------------------------------------------------------ Prosper

    /** Wiki Prosper: per experience drop with the tool, at most once every 15 s; tier 1/20 easy, 2/20 medium, 10/20 hard, 7/20 elite (1% of those master). */
    static final String PROSPER = "native950.invention.prosperAt";

    static int prosperDenominator(int skill) {
        switch (skill) {
            case Skills.WOODCUTTING: case Skills.FIREMAKING: case Skills.FISHING: return 1280;
            case Skills.MINING: case Skills.ARCHAEOLOGY: case Skills.THIEVING: return 2560;
            case Skills.SMITHING: return 960;
            case Skills.RUNECRAFTING: return 120;
            default: return 0;
        }
    }

    public static void prosper(Player p, Item tool, int skill) {
        int denominator = prosperDenominator(skill);
        if (tool == null || denominator == 0 || Native950InventionPerks.toolRank(p, tool, Native950InventionPerks.PROSPER) == 0) return;
        long now = Native950InventionCombatPerks.state(p).tick;
        Object v = p.getTemporaryAttributtes().get(PROSPER);
        if (v instanceof Long && now < (Long) v) return;
        double chance = (1.0 / denominator) * (Native950InventionPerks.level20(p, tool, Native950InventionPerks.PROSPER) ? 1.1 : 1.0);
        if (unit() >= chance) return;
        p.getTemporaryAttributtes().put(PROSPER, now + 25);
        int roll = nextInt(2000), clue = roll < 100 ? 42006 : roll < 300 ? 42007 : roll < 1300 ? 42008 : roll < 1993 ? 42009 : 42010;
        giveOrDrop(p, clue, 1);
        p.sendMessage("Your Prosper perk allows you to find a new treasure trail: " + Native950CacheItems.definition(clue).name);
    }

    // ------------------------------------------------------------------ Brassican (timer, any gizmo)

    private static final Object BRASSICAN = new Object();

    /** Once per tick from the charge-pack tick: every 100 ticks a 50% chance of a cabbage. */
    public static void tick(Player p) {
        if (p == null || !p.isNative950()) return;
        int rank = Native950InventionPerks.rank(p, Native950InventionPerks.BRASSICAN);
        Item tool = p.getEquipment() == null ? null : p.getEquipment().getItem(3);
        if (rank == 0 && Native950InventionPerks.toolRank(p, tool, Native950InventionPerks.BRASSICAN) == 0) {
            p.getTemporaryAttributtes().remove(BRASSICAN);
            return;
        }
        Object v = p.getTemporaryAttributtes().get(BRASSICAN);
        int ticks = v instanceof Integer ? (Integer) v + 1 : 1;
        if (ticks >= 100) {
            ticks = 0;
            if (unit() < 0.5) giveOrDrop(p, CABBAGE, 1);
        }
        p.getTemporaryAttributtes().put(BRASSICAN, ticks);
    }
}
