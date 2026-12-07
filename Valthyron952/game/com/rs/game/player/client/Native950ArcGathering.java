package com.rs.game.player.client;

import com.rs.game.Animation;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.game.player.actions.Action;

import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.IntUnaryOperator;

/**
 * The Arc's own skilling nodes that no existing native skill table can express (the fishing spots and tortles use the
 * Fishing and Hunter tables; bamboo, bundles and tortle bowls were already native):
 *
 * <ul>
 *   <li><b>Salty crabletines</b> (NPC 8931, "Mine", Cyclosis/Aminishi): Mining 90, the wiki's Infobox ores (hardness
 *       185, 800 hit points of salt, XP multiplier 0.78). A swing every 4 ticks deals the RS3 Mining damage
 *       ({@code Mining + floor(Strength/10) + pickaxe roll + min(penetration - hardness, 0)}), earns
 *       {@code damage x 0.78 x 0.4} XP (the native Mining rule) and every 800 damage yields a sea salt - "on average
 *       every four swings", ~90,000 XP/h at 99 (wiki). Crabletines "do not deplete".</li>
 *   <li><b>Positive and negative energy springs</b> (NPCs 23377/23378, "Harvest"): Divination 90, 33.5 XP per energy.
 *       "Harvesting either negative energy or positive energy with the opposite in your inventory will consume it and
 *       result in ancestral energy". APPROXIMATION: one energy every 3 ticks, which reproduces the wiki's ~68,000 XP/h
 *       at 99; the wiki publishes no per-level harvest chance.</li>
 *   <li><b>Mushroom clusters</b> (objects 104657 Turtles, 104653 Goshima, "Forage"): Farming 90, 25 XP, the wiki's
 *       Skilling success chart (low 44 / high 74), 30 mushrooms then a one-minute replenish, and the thorn prick
 *       (5% of maximum life points every 100 XP drops of foraging). Mushroom kind: the island's four common kinds
 *       with the rare one (buttercap/toastool) at 1 in 20 - ASSUMPTION, the wiki publishes no rates.</li>
 *   <li><b>Rumberry bushes</b> (104662, Tuai Leit, "Forage"): Farming 86, "25 Farming experience every 3 seconds,
 *       occasionally yielding a rumberry"; berry on the success chart 44/74, rumberry 29/30 or rumberry seed 1/30.</li>
 *   <li><b>Birds of the Arc</b> ("Inspect"): the journal records a spotted bird.</li>
 *   <li>The Waiko grill, the Whale's Maw campfire and deposit box refuse until Boni's unlock is bought.</li>
 * </ul>
 */
final class Native950ArcGathering {
    static final int CRABLETINE = 8931, POSITIVE = 23377, NEGATIVE = 23378;
    static final int SEA_SALT = 37772, POSITIVE_ENERGY = 38612, NEGATIVE_ENERGY = 38617, ANCESTRAL_ENERGY = 38622;
    static final int CLUSTER_TURTLES = 104657, CLUSTER_GOSHIMA = 104653, RUMBERRY_BUSH = 104662;
    static final int RUMBERRY = 38627, RUMBERRY_SEED = 38643;
    static final int GRILL = 104003, CAMPFIRE = 104004, DEPOSIT_BOX = 104006;
    static final int CRABLETINE_HARDNESS = 185, CRABLETINE_HP = 800;
    static final double CRABLETINE_MULTIPLIER = 0.78, ENERGY_XP = 33.5, MUSHROOM_XP = 25, BERRY_XP = 25;
    static final int[] GOSHIMA_MUSHROOMS = {38723, 38725, 38724, 38731}, TURTLE_MUSHROOMS = {38723, 38726, 38727, 38730};
    static final int BUTTERCAP = 38728, TOASTOOL = 38734;
    /** The sixteen birds of the Arc (Inspect children 23540-23555); the journal bit is the index. */
    static final int FIRST_BIRD = 23540, LAST_BIRD = 23555;
    static final int CLUSTER_STOCK = 30, CLUSTER_REPLENISH_TICKS = 100;
    static final int FORAGE_ANIM = 2281, HARVEST_ANIM = 21231;

    /** Random source; acceptances install a deterministic one. */
    static volatile IntUnaryOperator random = bound -> ThreadLocalRandom.current().nextInt(bound);

    private static final Map<Long, int[]> CLUSTERS = new HashMap<>(); // tile -> {stock, replenishTick}
    private static int worldTicks;

    private Native950ArcGathering() { }

    static int[] npcIds() {
        int[] fixed = {CRABLETINE, POSITIVE, NEGATIVE, Native950ArcUncharted.SALTY_CRABLET, Native950ArcUncharted.ALAEA_CRABLET,
                Native950ArcUncharted.IDOL_CRABLET, Native950ArcUncharted.ANCESTRAL_SPRING};
        int[] ids = new int[fixed.length + (LAST_BIRD - FIRST_BIRD + 1)];
        System.arraycopy(fixed, 0, ids, 0, fixed.length);
        for (int b = FIRST_BIRD; b <= LAST_BIRD; b++) ids[fixed.length + b - FIRST_BIRD] = b;
        return ids;
    }
    static int[] objectIds() {
        return new int[]{CLUSTER_TURTLES, CLUSTER_GOSHIMA, RUMBERRY_BUSH, GRILL, CAMPFIRE, DEPOSIT_BOX, Native950ArcUncharted.GOLDEN_BAMBOO,
                Native950ArcUncharted.CLUSTER, Native950ArcUncharted.EXUBERRY, Native950ArcUncharted.ROWBOAT, Native950ArcUncharted.CHEST_T1,
                Native950ArcUncharted.CHEST_T2, Native950ArcUncharted.CHEST_T3};
    }
    static int[] itemIds() {
        int[] ids = new int[3 + Native950ArcCooking.SLICE.length];
        ids[0] = 37745; ids[1] = 37746; ids[2] = Native950ArcUncharted.CLAIM_FLAG;
        for (int i = 0; i < Native950ArcCooking.SLICE.length; i++) ids[3 + i] = Native950ArcCooking.SLICE[i][0];
        return ids;
    }

    /**
     * Crablet-type mining nodes (wiki Infobox ores; all hardness 185 and 800 hit points of deposit): salty crabletine
     * 8931 (Mining 90, x0.78, sea salt, never depletes), salty crablet 8932 (90, x0.82, sea salt, 5 min 30 s per
     * crablet), alaea crablet 8933 (97, x1.5, alaea sea salt, 40 each), idol crablet 8935 (98, x1.5, one golden idol).
     */
    static final class Crab {
        final int id, level, product; final double multiplier; final String name;
        Crab(int id, int level, double multiplier, int product, String name) { this.id = id; this.level = level; this.multiplier = multiplier; this.product = product; this.name = name; }
    }
    static final Crab[] CRABS = {
            new Crab(CRABLETINE, 90, 0.78, SEA_SALT, "sea salt"),
            new Crab(Native950ArcUncharted.SALTY_CRABLET, 90, 0.82, SEA_SALT, "sea salt"),
            new Crab(Native950ArcUncharted.ALAEA_CRABLET, 97, 1.5, 37773, "alaea sea salt"),
            new Crab(Native950ArcUncharted.IDOL_CRABLET, 98, 1.5, 37774, "a golden idol")};
    static Crab crab(int id) { for (Crab c : CRABS) if (c.id == id) return c; return null; }

    /** Success chance of the wiki's Skilling success chart: {@code (floor(low(99-L)/98) + floor(high(L-1)/98)) / 255.0001}. */
    static double chart(int level, int low, int high) {
        double v = (Math.floor(low * (99.0 - level) / 98.0) + Math.floor(high * (level - 1.0) / 98.0)) / 255.0001;
        return Math.max(0, Math.min(1, v));
    }
    static boolean roll(double chance) { return random.applyAsInt(1_000_000) < (int) Math.round(chance * 1_000_000); }

    // ------------------------------------------------------------------ NPC nodes

    static boolean handlesNpc(NPC n, String label) {
        int id = n.getId();
        if (crab(id) != null) return "Mine".equalsIgnoreCase(label) || "Prospect".equalsIgnoreCase(label);
        if (id == POSITIVE || id == NEGATIVE || id == Native950ArcUncharted.ANCESTRAL_SPRING) return "Harvest".equalsIgnoreCase(label);
        if (id >= FIRST_BIRD && id <= LAST_BIRD) return "Inspect".equalsIgnoreCase(label);
        return false;
    }

    static void interactNpc(Player p, NPC n, String label) {
        int id = n.getId();
        Crab c = crab(id);
        if (c != null && "Prospect".equalsIgnoreCase(label)) { p.sendMessage("Its back is encrusted with " + c.name + " (Mining " + c.level + ")."); return; }
        if (c != null) { startMining(p, n); return; }
        if (id == POSITIVE || id == NEGATIVE || id == Native950ArcUncharted.ANCESTRAL_SPRING) { startHarvest(p, n); return; }
        if (id >= FIRST_BIRD && id <= LAST_BIRD) { Native950ArcBirds.inspect(p, n); return; } // PASS 2: Birds of the Arc
    }

    static boolean startMining(Player p, NPC n) {
        Crab c = crab(n.getId());
        if (c == null) return false;
        if (p.getSkills().getLevel(Skills.MINING) < c.level) { p.sendMessage("You need a Mining level of " + c.level + " to mine " + c.name + " here."); return false; }
        Native950Mining.PickaxeDef pick = Native950Mining.bestPickaxe(p);
        if (pick == null) { p.sendMessage("You need a pickaxe to mine this crabletine."); return false; }
        return p.getActionManager().setAction(new CrabletineAction(n));
    }

    /** One swing of the RS3 damage model against a crabletine (hardness 185); returns the damage. */
    static int swingDamage(Player p, Native950Mining.PickaxeDef pick) {
        int min = pick.minDamage, max = pick.maxDamage;
        int roll = min + random.applyAsInt(max - min + 1);
        int penalty = Math.min(pick.penetration - CRABLETINE_HARDNESS, 0);
        return Math.max(1, p.getSkills().getLevel(Skills.MINING) + p.getSkills().getLevel(Skills.STRENGTH) / 10 + roll + penalty);
    }

    static final class CrabletineAction extends Action {
        final NPC npc; final Crab crab; int progress;
        CrabletineAction(NPC npc) { this.npc = npc; this.crab = crab(npc.getId()); }
        @Override public boolean start(Player p) { if (!process(p)) return false; swingAnim(p); setActionDelay(p, 4); return true; }
        @Override public boolean process(Player p) {
            return !npc.hasFinished() && p.withinDistance(npc, 2) && p.getPlane() == npc.getPlane() && Native950Mining.bestPickaxe(p) != null
                    && p.getSkills().getLevel(Skills.MINING) >= crab.level;
        }
        void swingAnim(Player p) {
            Native950Mining.PickaxeDef pick = Native950Mining.bestPickaxe(p);
            if (pick != null) p.setNextAnimation(new Animation(Native950Mining.animation(pick)));
            p.setNextFaceEntity(npc);
        }
        @Override public int processWithDelay(Player p) {
            if (!process(p)) return -1;
            if (Native950ArcUncharted.crabletExpired(p, npc)) { p.sendMessage("The crablet scuttles off into the sea."); return -1; }
            Native950Mining.PickaxeDef pick = Native950Mining.bestPickaxe(p);
            int damage = Math.min(swingDamage(p, pick), CRABLETINE_HP);
            p.getSkills().addXp(Skills.MINING, damage * crab.multiplier * 0.4);
            progress += damage;
            if (progress >= CRABLETINE_HP) {
                progress -= CRABLETINE_HP;
                if (!Native950Skilling.giveItem(p, crab.product, 1)) { p.sendMessage("Your backpack is too full to hold any more."); return -1; }
                p.sendMessage("You mine " + (crab.product == 37774 ? crab.name : "some " + crab.name) + " from its back.");
                if (crab.product != 37774) Native950ArcBirds.skill(p, Native950ArcBirds.Trigger.SALT); // PASS 2: the Awah Guan
                if (!Native950ArcUncharted.takeNpc(p, npc) || crab.id == Native950ArcUncharted.IDOL_CRABLET) { p.sendMessage("The deposit is exhausted."); return -1; }
            }
            swingAnim(p);
            return Native950Skilling.cadence(4);
        }
        @Override public void stop(Player p) { p.setNextAnimation(new Animation(-1)); p.setNextFaceEntity(null); }
    }

    static boolean startHarvest(Player p, NPC n) {
        int need = n.getId() == Native950ArcUncharted.ANCESTRAL_SPRING ? 95 : 90;
        if (p.getSkills().getLevel(Skills.DIVINATION) < need) { p.sendMessage("You need a Divination level of " + need + " to harvest this energy."); return false; }
        return p.getActionManager().setAction(new SpringAction(n));
    }

    /** One harvested unit at a spring: the energy, or ancestral energy when the opposite energy is carried. */
    static boolean harvestOnce(Player p, int springId) {
        if (springId == Native950ArcUncharted.ANCESTRAL_SPRING) {
            // Ancestral energy (spring): Divination 95, 53.5 XP; 75 energy per spring on an uncharted isle.
            if (!Native950Skilling.giveItem(p, ANCESTRAL_ENERGY, 1)) return false;
            p.getSkills().addXp(Skills.DIVINATION, 53.5);
            return true;
        }
        int own = springId == POSITIVE ? POSITIVE_ENERGY : NEGATIVE_ENERGY, other = springId == POSITIVE ? NEGATIVE_ENERGY : POSITIVE_ENERGY;
        boolean ok = p.getInventory().containsItem(other, 1)
                ? Native950Skilling.exchange(p, new Item[]{new Item(other, 1)}, new Item[]{new Item(ANCESTRAL_ENERGY, 1)})
                : Native950Skilling.giveItem(p, own, 1);
        if (!ok) return false;
        p.getSkills().addXp(Skills.DIVINATION, ENERGY_XP);
        Native950ArcContracts.gathered(p, own, 1);
        return true;
    }

    static final class SpringAction extends Action {
        final NPC npc;
        SpringAction(NPC npc) { this.npc = npc; }
        @Override public boolean start(Player p) { if (!process(p)) return false; anim(p); setActionDelay(p, 3); return true; }
        @Override public boolean process(Player p) { return !npc.hasFinished() && p.withinDistance(npc, 3) && p.getPlane() == npc.getPlane(); }
        void anim(Player p) { p.setNextAnimation(new Animation(HARVEST_ANIM)); p.setNextFaceEntity(npc); }
        @Override public int processWithDelay(Player p) {
            if (!process(p)) return -1;
            if (!harvestOnce(p, npc.getId())) { p.sendMessage("You don't have enough backpack space to hold any more energy."); return -1; }
            Native950ArcBirds.skill(p, Native950ArcBirds.Trigger.SIPHON); // PASS 2: the Cyansoul Kakapo
            if (!Native950ArcUncharted.takeNpc(p, npc)) { p.sendMessage("The spring runs dry."); return -1; }
            anim(p);
            return Native950Skilling.cadence(3);
        }
        @Override public void stop(Player p) { p.setNextAnimation(new Animation(-1)); p.setNextFaceEntity(null); }
    }

    // ------------------------------------------------------------------ object nodes

    static String option(WorldObject o, int option) {
        try { return o.getDefinitions().getOption(option); } catch (RuntimeException absent) { return null; }
    }

    static boolean acceptsObject(Player p, WorldObject o, int option) {
        int id = o.getId();
        String label = option(o, option);
        if (id == CLUSTER_TURTLES || id == CLUSTER_GOSHIMA || id == RUMBERRY_BUSH || id == Native950ArcUncharted.CLUSTER || id == Native950ArcUncharted.EXUBERRY)
            return "Forage".equalsIgnoreCase(label);
        if (id == Native950ArcUncharted.GOLDEN_BAMBOO) return "Chop down".equalsIgnoreCase(label);
        if (Native950ArcUncharted.handlesObject(o, option)) return true;
        Native950ArcState s = Native950ArcState.get(p);
        if (id == GRILL) return !s.unlocked(Native950ArcState.UNLOCK_GRILL);
        if (id == CAMPFIRE) return !s.unlocked(Native950ArcState.UNLOCK_CAMPFIRE);
        if (id == DEPOSIT_BOX) return option == 1 || option == 2;
        return false;
    }

    static void useObject(Player p, WorldObject o, int option) {
        int id = o.getId();
        if (id == DEPOSIT_BOX && Native950ArcState.get(p).unlocked(Native950ArcState.UNLOCK_DEPOSIT_BOX)) {
            Native950BankDepositBox.use(p, o, option); return; // the retail deposit box: Deposit -> interface 11, Deposit-All
        }
        if (id == GRILL || id == CAMPFIRE || id == DEPOSIT_BOX) {
            p.sendMessage("You need to buy the " + (id == GRILL ? "Waiko grill" : id == CAMPFIRE ? "Whale's Maw campfire" : "Whale's Maw deposit box")
                    + " unlock from Boni in Waiko market before you can use this.");
            return;
        }
        if (id == Native950ArcUncharted.GOLDEN_BAMBOO) { startGoldenBamboo(p, o); return; }
        if (Native950ArcUncharted.handlesObject(o, option)) { Native950ArcUncharted.useObject(p, o, option); return; }
        if (id == RUMBERRY_BUSH || id == Native950ArcUncharted.EXUBERRY) { startForage(p, o, true); return; }
        startForage(p, o, false);
    }

    /*
     * The Whale's Maw deposit box (104006 [Deposit, Deposit-All]) once Boni's unlock is bought is an ordinary bank deposit
     * box (wiki: "A bank deposit box at the south-eastern pier (must be unlocked from the Waiko Reward Shop)"): the Arc
     * module only keeps the unlock gate and hands the unlocked box to the bank-UI owner's Native950BankDepositBox, so
     * "Deposit" opens the retail window (interface 11) and "Deposit-All" banks the whole backpack under the bank's rules.
     */

    static long key(WorldTile t) { return ((long) t.getPlane() << 40) | ((long) t.getX() << 20) | t.getY(); }

    /** Stock left in a named-island mushroom cluster (30 before depleting; replenished a minute after). */
    static synchronized int clusterStock(WorldObject o) {
        int[] c = CLUSTERS.get(key(o));
        if (c == null) return CLUSTER_STOCK;
        if (c[0] <= 0 && worldTicks >= c[1]) { CLUSTERS.remove(key(o)); return CLUSTER_STOCK; }
        return c[0];
    }

    static synchronized void takeFromCluster(WorldObject o) {
        int[] c = CLUSTERS.computeIfAbsent(key(o), k -> new int[]{CLUSTER_STOCK, 0});
        if (--c[0] <= 0) c[1] = worldTicks + CLUSTER_REPLENISH_TICKS;
    }

    static boolean uncharted(WorldObject o) { return o.getId() == Native950ArcUncharted.CLUSTER || o.getId() == Native950ArcUncharted.EXUBERRY; }

    /** Stock left for this forage node: named clusters replenish, uncharted nodes run down for the visit. */
    static int stock(Player p, WorldObject o, boolean bush) {
        if (uncharted(o)) return Native950ArcUncharted.objectStock(p, o);
        return bush ? Integer.MAX_VALUE : clusterStock(o);
    }

    static boolean startForage(Player p, WorldObject o, boolean bush) {
        int need = bush ? 86 : o.getId() == Native950ArcUncharted.CLUSTER ? 94 : 90;
        if (p.getSkills().getLevel(Skills.FARMING) < need) { p.sendMessage("You need a Farming level of " + need + " to forage here."); return false; }
        if (stock(p, o, bush) <= 0) { p.sendMessage(bush ? "This bush has no berries left." : "This cluster has been picked clean. It will replenish shortly."); return false; }
        return p.getActionManager().setAction(new ForageAction(o, bush));
    }

    /** Uncharted-isle mushrooms (wiki Mushroom cluster: seven kinds; russula and summertwirl are the rare ones, 1 in 20 - assumed). */
    static final int[] UNCHARTED_MUSHROOMS = {38736, 38729, 38735, 38732, 38733}, UNCHARTED_RARE = {38737, 38738};

    /** A mushroom from this cluster's island: four common kinds, the rare one 1 in 20 (assumed). */
    static int mushroom(WorldObject o) {
        if (o.getId() == Native950ArcUncharted.CLUSTER) {
            if (random.applyAsInt(20) == 0) return UNCHARTED_RARE[random.applyAsInt(UNCHARTED_RARE.length)];
            return UNCHARTED_MUSHROOMS[random.applyAsInt(UNCHARTED_MUSHROOMS.length)];
        }
        boolean goshima = o.getId() == CLUSTER_GOSHIMA;
        if (random.applyAsInt(20) == 0) return goshima ? BUTTERCAP : TOASTOOL;
        int[] common = goshima ? GOSHIMA_MUSHROOMS : TURTLE_MUSHROOMS;
        return common[random.applyAsInt(common.length)];
    }

    static final class ForageAction extends Action {
        final WorldObject object; final boolean bush; int attempts; double xpSincePrick;
        ForageAction(WorldObject object, boolean bush) { this.object = object; this.bush = bush; }
        @Override public boolean start(Player p) { if (!process(p)) return false; anim(p); setActionDelay(p, bush ? 5 : 1); return true; }
        @Override public boolean process(Player p) {
            return World.getObjectWithId(object, object.getId()) != null && p.withinDistance(object, 2) && p.getPlane() == object.getPlane()
                    && stock(p, object, bush) > 0;
        }
        void anim(Player p) { p.setNextAnimation(new Animation(FORAGE_ANIM)); p.setNextFaceWorldTile(object); }
        @Override public int processWithDelay(Player p) {
            if (!process(p)) { if (stock(p, object, bush) <= 0) p.sendMessage(bush ? "The bush has no berries left." : "The mushrooms have been exhausted for today."); return -1; }
            int level = p.getSkills().getLevel(Skills.FARMING);
            boolean unchartedCluster = object.getId() == Native950ArcUncharted.CLUSTER;
            boolean success = roll(unchartedCluster ? chart(level, 29, 43) : chart(level, 44, 74));
            if (bush) {
                // "25 Farming experience every 3 seconds, occasionally yielding a rumberry" (exuberry the same: 29/30 berry, 1/30 seed).
                p.getSkills().addXp(Skills.FARMING, BERRY_XP);
                if (success) {
                    boolean exu = object.getId() == Native950ArcUncharted.EXUBERRY;
                    int item = random.applyAsInt(30) == 0 ? (exu ? 38644 : RUMBERRY_SEED) : (exu ? 38628 : RUMBERRY);
                    if (!Native950Skilling.giveItem(p, item, 1)) { p.sendMessage("Your backpack is too full."); return -1; }
                    Native950ArcBirds.skill(p, Native950ArcBirds.Trigger.FORAGE); // PASS 2: the Pumpkin Limpkin
                    if (exu && !Native950ArcUncharted.takeObject(p, object)) {
                        World.removeObject(object);
                        World.spawnObject(new WorldObject(Native950ArcUncharted.EXUBERRY_EMPTY, object.getType(), object.getRotation(), object));
                        p.sendMessage("The bush has no berries left.");
                        return -1;
                    }
                }
                anim(p);
                return Native950Skilling.cadence(5);
            }
            if (success) {
                int m = mushroom(object);
                if (!Native950Skilling.giveItem(p, m, 1)) { p.sendMessage("Your backpack is too full."); return -1; }
                Native950ArcDiscoveries.mushroom(p, m); // PASS 2: the journal's Mushrooms of the Arc
                Native950ArcBirds.skill(p, Native950ArcBirds.Trigger.FORAGE); // PASS 2: the Pumpkin Limpkin
                if (unchartedCluster) { if (!Native950ArcUncharted.takeObject(p, object)) p.sendMessage("The mushrooms have been exhausted for today."); }
                else takeFromCluster(object);
                p.getSkills().addXp(Skills.FARMING, unchartedCluster ? 41.7 : MUSHROOM_XP);
                Native950ArcContracts.gathered(p, m, 1);
                xpSincePrick += MUSHROOM_XP;
            }
            // "every 100 experience drops, including failed mushroom gathers (5 minutes), players will be pricked by a
            // thorn ... damaging the player equal to 5% of their maximum life points".
            if (++attempts >= 100) {
                attempts = 0;
                int damage = Math.max(1, p.getMaxHitpoints() / 20);
                p.applyHit(new com.rs.game.Hit(p, damage, com.rs.game.Hit.HitLook.REGULAR_DAMAGE));
                p.sendMessage("Ouch! You were pricked by a thorn.");
                return -1;
            }
            anim(p);
            // Cadence 1,2,1,2...: 1.5 ticks per attempt on average, which with the chart's level-99 chance gives the wiki's
            // "Farming experience on average once every 5 game ticks".
            return Native950Skilling.cadence(attempts % 2 == 0 ? 2 : 1);
        }
        @Override public void stop(Player p) { p.setNextAnimation(new Animation(-1)); }
    }

    // ------------------------------------------------------------------ gumbo / shark soup (Mix)

    static final int BOWL = 37745, SHINY_BOWL = 37746, BUNDLE = 37744, FISH_OIL = 37734, WOBBEGONG_OIL = 37739,
            ALAEA_SALT = 37773, SLICED_MUSHROOMS = 37760, UNCOOKED_GUMBO = 37747, UNCOOKED_SOUP = 37750;

    static boolean handlesItem(int id, String option) {
        return (id == BOWL || id == SHINY_BOWL) && "Mix".equalsIgnoreCase(option) || id == Native950ArcUncharted.CLAIM_FLAG && "Plant".equalsIgnoreCase(option)
                || Native950ArcCooking.isSliceable(id) && "Slice".equalsIgnoreCase(option);
    }

    static void useInventory(Player p, int slot, int id, String option) {
        if (id == Native950ArcUncharted.CLAIM_FLAG) { Native950ArcUncharted.plantFlag(p, slot); return; }
        if (Native950ArcCooking.isSliceable(id)) { Native950ArcCooking.slice(p, id); return; }
        if (handlesItem(id, option)) Native950ArcCooking.mix(p, id == SHINY_BOWL);
    }

    // ------------------------------------------------------------------ golden bamboo (uncharted isles)

    /** Golden Bamboo (tree): Woodcutting 96, 655.5 XP, cut chance 4.35 / ratio 17500 (wiki Woodcutting success chart), 100 per plant. */
    static final int GOLDEN_BAMBOO_ITEM = 37771, GOLDEN_CHANCE = 43500, GOLDEN_RATIO = 17500;

    static boolean startGoldenBamboo(Player p, WorldObject o) {
        if (p.getSkills().getLevel(Skills.WOODCUTTING) < 96) { p.sendMessage("You need a Woodcutting level of 96 to chop golden bamboo."); return false; }
        Native950WoodcuttingTables.Hatchet hatchet = Native950Woodcutting.bestHatchet(p);
        if (hatchet == null) { p.sendMessage("You need a hatchet to chop this."); return false; }
        if (Native950ArcUncharted.objectStock(p, o) <= 0) { p.sendMessage("The bamboo plant has been exhausted for today."); return false; }
        return p.getActionManager().setAction(new GoldenBambooAction(o));
    }

    static final class GoldenBambooAction extends Action {
        final WorldObject object;
        GoldenBambooAction(WorldObject object) { this.object = object; }
        @Override public boolean start(Player p) { if (!process(p)) return false; anim(p); setActionDelay(p, Native950WoodcuttingRates.ATTEMPT_TICKS); return true; }
        @Override public boolean process(Player p) {
            return World.getObjectWithId(object, object.getId()) != null && p.withinDistance(object, 2) && Native950Woodcutting.bestHatchet(p) != null
                    && Native950ArcUncharted.objectStock(p, object) > 0;
        }
        void anim(Player p) { Native950WoodcuttingTables.Hatchet h = Native950Woodcutting.bestHatchet(p); if (h != null) p.setNextAnimation(new Animation(Native950Woodcutting.animation(h))); p.setNextFaceWorldTile(object); }
        @Override public int processWithDelay(Player p) {
            if (!process(p)) return -1;
            int level = p.getSkills().getLevel(Skills.WOODCUTTING);
            Native950WoodcuttingTables.Hatchet h = Native950Woodcutting.bestHatchet(p);
            double chance = Native950WoodcuttingRates.chance(GOLDEN_CHANCE, GOLDEN_RATIO, h.power(level), level);
            if (roll(chance)) {
                if (!Native950Skilling.giveItem(p, GOLDEN_BAMBOO_ITEM, 1)) { p.sendMessage("Your backpack is too full."); return -1; }
                p.getSkills().addXp(Skills.WOODCUTTING, 655.5);
                Native950ArcBirds.skill(p, Native950ArcBirds.Trigger.BAMBOO); // PASS 2: the Great Pecker
                if (!Native950ArcUncharted.takeObject(p, object)) {
                    World.removeObject(object);
                    World.spawnObject(new WorldObject(Native950ArcUncharted.BAMBOO_STUMPS, object.getType(), object.getRotation(), object));
                    p.sendMessage("The bamboo plant has been exhausted for today.");
                    return -1;
                }
            }
            anim(p);
            return Native950Skilling.cadence(Native950WoodcuttingRates.ATTEMPT_TICKS);
        }
        @Override public void stop(Player p) { p.setNextAnimation(new Animation(-1)); }
    }

    static boolean handlesPair(Player p, int a, int b) { return Native950ArcCooking.handlesPair(a, b); }
    static boolean combine(Player p, int slotA, int idA, int slotB, int idB) { return Native950ArcCooking.combine(p, idA, idB); }

    static boolean acceptsItemOnNpc(Player p, NPC n, int itemId) { return false; }
    static void useItemOnNpc(Player p, NPC n, int slot, int itemId) { }

    /**
     * A tortle checked from a tortle trap (called by Native950HunterTraps): "Tortles may also rarely drop a taijitu and
     * chimes when caught" - an uncommon single chime and a rare taijitu, with the wiki's own messages. ASSUMPTION: the
     * wiki gives only "uncommon"/"rare", so 1 in 25 and 1 in 250 are used.
     */
    static void tortleFind(Player p) {
        Native950ArcBirds.skill(p, Native950ArcBirds.Trigger.TORTLE); // PASS 2: the Tortleshell Plover
        if (random.applyAsInt(25) == 0) { Native950ArcChimes.grant(p, 1); p.sendMessage("The tortle unearthed a chime in the sand!"); }
        if (random.applyAsInt(250) == 0) { Native950ArcChimes.grantTaijitu(p, 1); p.sendMessage("The tortle unearthed a rare taijitu in the sand!"); }
    }

    static final int EGG = 38604, EGG_PERIOD = 100;

    static synchronized void worldTick() {
        worldTicks++;
        if (worldTicks % EGG_PERIOD == 0) layEggs();
    }

    /**
     * Pekins "will also periodically lay eggs" (wiki Chimes, "Pekins"): every minute each Waiko pekin has a 1 in 5 chance to
     * leave an Egg (The Arc) on its tile, public ground loot sold to Tang for 1 chime. ASSUMPTION: the wiki gives no rate.
     */
    static int layEggs() {
        int laid = 0;
        for (NPC n : Native950ArcPopulation.placed()) {
            if (n.getId() < 23362 || n.getId() > 23365 || n.isDead() || n.hasFinished()) continue;
            if (random.applyAsInt(5) != 0) continue;
            World.addGroundItem(new Item(EGG, 1), new WorldTile(n), null, false, 0);
            laid++;
        }
        return laid;
    }
    static synchronized void worldCleared() { CLUSTERS.clear(); }

    static void verifyCacheBindings() {
        if (com.rs.cache.Cache.STORE == null) return;
        String[][] names = {{"37772", "Sea salt"}, {"38612", "Positive energy"}, {"38617", "Negative energy"}, {"38622", "Ancestral energy"},
                {"38627", "Rumberry"}, {"38643", "Rumberry seed"}, {"38723", "Wushroom"}, {"38728", "Buttercap"}, {"38734", "Toastool"}};
        for (String[] n : names)
            if (!n[1].equals(com.rs.cache.loaders.ItemDefinitions.getItemDefinitions(Integer.parseInt(n[0])).getName()))
                throw new IllegalStateException("Arc item identity changed: " + n[0] + " " + n[1]);
    }
}
