package com.rs.game.player.client;

import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Equipment;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;

import java.nio.ByteBuffer;

/**
 * SKILLS11 slayer: the [[Slayer Rewards]] Buy and Learn tabs ({@code Template:Slayer Rewards stock}, fetched
 * 28 Sep 2026). The Assignment tab (cancel 30 / block 100 / extend 30 / prefer 100) and the Slayer XP purchase (400)
 * stay in {@link Native950Slayer}; broad ammunition fletching (300) in {@link Native950FletchingGates}; the
 * bonecrusher/herbicide/seedicide tool belt lessons (500) in {@link Native950DropCleaners}.
 *
 * <p>Persisted in feature tag {@link #TAG} (SKILLS11 slayer range 120-124): version byte + one long of learned
 * bits. A wrong length or version decodes as "nothing learned" (old saves keep loading).</p>
 */
public final class Native950SlayerRewards {
    private Native950SlayerRewards() { }

    public static final int TAG = 120, VERSION = 1, BYTES = 9;

    /** Learn-tab unlocks (and the helm upgrades' first-purchase marks, which make re-upgrades cost 10%). */
    public enum Learn {
        // [[Slayer Rewards]] Learn: "Persuade Slayer masters to assign ..." 50 points each; toggling off is free and
        // "Turning the task back on will require re-payment." Slayer level: base level, "boosts will not work".
        AQUANITES(50, "aquanite assignment", 78),
        MUSPAH(50, "muspah assignment", 76),
        NIHIL(50, "nihil assignment", 76),
        GLACORS(50, "glacor assignment", 0),
        TORMENTED(50, "tormented demon assignment", 0),
        NIGHTMARE(50, "nightmare creature assignment", 0),
        RING_CRAFTING(300, "ring of slaying crafting", 0),
        // "It is stated in-game that 75 Slayer is required for this ability, but neither purchasing it nor using it
        // actually requires the stated level."
        QUICK_BLOWS(400, "quicker killing blows", 0),
        HELM_CRAFTING(400, "Slayer helmet crafting", 0),
        FUSE_RINGS(500, "ring fusing", 0),
        ICE_WYRM(2000, "ice strykewyrm technique", 93),
        // Buy tab, "unique": Ferocious ring upgrade (for use in Morvran's dungeon, with 90 Slayer).
        FEROCIOUS(100, "ferocious ring upgrade", 90),
        // First-purchase marks of the four Full Slayer Helmet upgrades (not sold as such).
        HELM_T1(0, "tier 1 helmet upgrade", 0), HELM_T2(0, "tier 2 helmet upgrade", 0),
        HELM_T3(0, "tier 3 helmet upgrade", 0), HELM_T4(0, "tier 4 helmet upgrade", 0);
        public final int cost, slayerLevel;
        public final String label;
        Learn(int cost, String label, int slayerLevel) { this.cost = cost; this.label = label; this.slayerLevel = slayerLevel; }
        long bit() { return 1L << ordinal(); }
        /** The six assignment toggles the Learn tab can switch off again for free. */
        public boolean toggle() { return ordinal() <= NIGHTMARE.ordinal(); }
    }

    // ---------------------------------------------------------------- persisted state
    static long bits(Player p) {
        byte[] raw = p == null ? null : Native950FeatureState.stored(p).get(TAG);
        if (!validSaved(raw)) return 0L;
        return ByteBuffer.wrap(raw, 1, 8).getLong();
    }
    static void store(Player p, long bits) {
        Native950FeatureState.put(p, TAG, bits == 0L ? null : ByteBuffer.allocate(BYTES).put((byte) VERSION).putLong(bits).array());
    }
    /** Native950FeatureState.decode: a corrupt field is dropped alone. */
    public static boolean validSaved(byte[] data) { return data != null && data.length == BYTES && data[0] == VERSION; }
    public static boolean learned(Player p, Learn l) { return (bits(p) & l.bit()) != 0; }
    static void set(Player p, Learn l, boolean on) {
        long b = bits(p);
        store(p, on ? b | l.bit() : b & ~l.bit());
    }

    // ---------------------------------------------------------------- Learn tab
    /** Buys a Learn-tab unlock (or the ferocious ring upgrade). */
    static String learn(Player player, NPC master, Learn l) {
        if (!Native950Slayer.nearMaster(player, master)) return "Speak to a Slayer master nearby.";
        if (l.cost <= 0) return "That is not for sale.";
        if (learned(player, l)) return "You have already unlocked the " + l.label + ".";
        if (l.slayerLevel > 0 && player.getSkills().getLevelForXp(Skills.SLAYER) < l.slayerLevel)
            return "You need a Slayer level of " + l.slayerLevel + " to unlock the " + l.label + ".";
        String quest = questFor(l);
        if (quest != null && !Native950SlayerRequirements.questDone(player, quest))
            return "You need to complete " + quest + " to unlock the " + l.label + ".";
        if (!player.getNative950Slayer().spend(l.cost)) return "The " + l.label + " costs " + l.cost + " Slayer points.";
        set(player, l, true);
        return "You spend " + l.cost + " Slayer points and unlock the " + l.label + ".";
    }
    /** [[Slayer Rewards]] Learn: the quest named in the toggle's description. */
    static String questFor(Learn l) {
        switch (l) {
            case MUSPAH: case NIHIL: return "Fate of the Gods";
            case GLACORS: return "Ritual of the Mahjarrat";
            case TORMENTED: return "While Guthix Sleeps";
            case NIGHTMARE: return "Children of Mah";
            default: return null;
        }
    }
    /** Learn tab: an assignment toggle switched off - free, and switching it on again costs the full price. */
    static String toggleOff(Player player, NPC master, Learn l) {
        if (!Native950Slayer.nearMaster(player, master)) return "Speak to a Slayer master nearby.";
        if (!l.toggle() || !learned(player, l)) return "That assignment is not switched on.";
        set(player, l, false);
        return "Slayer masters will no longer assign you " + l.label.replace(" assignment", "s") + ".";
    }

    /** SKILLS11P2 slayer: cache unlock 62/46 ("Ring bling") on the ring of slaying record 13281. */
    public static final int RING_BLING_UNLOCK = 46;
    /**
     * Crafting record gate for param 2641 = 62 unlocks this class owns: [[Ring of slaying]] "Unlock the ability to craft
     * rings of slaying from a slayer master" (Learn 300 points). Null (unanswered) for any other unlock value.
     */
    static java.util.function.Function<Player, String> craftingGate(int unlock) {
        if (unlock != RING_BLING_UNLOCK) return null;
        return p -> learned(p, Learn.RING_CRAFTING) ? null : "You need to learn how to craft rings of slaying from a Slayer master first.";
    }

    // ---------------------------------------------------------------- Buy tab
    public enum Buy {
        // [[Slayer Rewards]] Buy: 35 points, quantity by Slayer level 1/5/15/25/35 -> 50/100/150/200/250.
        BROAD_ARROWS(35, "broad arrows"), BROAD_BOLTS(35, "broad bolts"), DART_RUNES(35, "runes for Slayer Dart"),
        RING_OF_SLAYING(75, "ring of slaying"), USHABTI(20, "ushabti");
        public final int cost; public final String label;
        Buy(int cost, String label) { this.cost = cost; this.label = label; }
    }
    public static final int BROAD_ARROW = 4160, BROAD_BOLTS = 13280, AIR_RUNE = 556, DEATH_RUNE = 560,
            RING_OF_SLAYING_8 = 13281, USHABTI_EMPTY = 40407, CORRUPTED_GEM = 40334;
    /** Level-scaled bundle size: 50 at 1, 100 at 5, 150 at 15, 200 at 25, 250 at 35+. */
    static int bundle(int slayerLevel) {
        return slayerLevel >= 35 ? 250 : slayerLevel >= 25 ? 200 : slayerLevel >= 15 ? 150 : slayerLevel >= 5 ? 100 : 50;
    }
    static Item[] goods(Player player, Buy b) {
        int n = bundle(player.getSkills().getLevelForXp(Skills.SLAYER));
        switch (b) {
            case BROAD_ARROWS: return new Item[] { new Item(BROAD_ARROW, n) };
            case BROAD_BOLTS: return new Item[] { new Item(BROAD_BOLTS, n) };
            case DART_RUNES: return new Item[] { new Item(DEATH_RUNE, n), new Item(AIR_RUNE, n * 3) };
            case RING_OF_SLAYING: return new Item[] { new Item(RING_OF_SLAYING_8, 1) };
            default: return new Item[] { new Item(USHABTI_EMPTY, 1) };
        }
    }
    static String buy(Player player, NPC master, Buy b) {
        if (!Native950Slayer.nearMaster(player, master)) return "Speak to a Slayer master nearby.";
        Item[] items = goods(player, b);
        for (Item i : items) if (Native950CacheItems.definition(i.getId()) == null) return "That item is not available.";
        if (player.getNative950Slayer().points() < b.cost) return "The " + b.label + " cost " + b.cost + " Slayer points.";
        if (!Native950Skilling.canGiveItems(player, items)) return "You do not have enough backpack space.";
        if (!player.getNative950Slayer().spend(b.cost)) return "The " + b.label + " cost " + b.cost + " Slayer points.";
        Native950Skilling.giveItems(player, items);
        return "You spend " + b.cost + " Slayer points on " + (items.length == 1 && items[0].getAmount() > 1
                ? items[0].getAmount() + " " : "") + b.label + ".";
    }

    // ---------------------------------------------------------------- helmet upgrades
    /** Base prices of the four upgrades ([[Slayer Rewards]] Buy; re-upgrades cost 10%). */
    static final int[] UPGRADE_COST = {100, 400, 600, 1000};
    /** Worn helmet -> its upgrade, by cache id (base and fused (f) lines, names checked at run time). */
    static int upgradeOf(int helm) {
        switch (helm) {
            case 15492: case 15496: case 15497: return 30656;  // Full -> Reinforced slayer helmet
            case 30641: return 30671;                          // Full (f) -> Reinforced (f)
            case 30656: return 30686; case 30671: return 30701; // -> Strong
            case 30686: return 30716; case 30701: return 30731; // -> Mighty
            case 30716: return 40377;                           // -> Corrupted (needs a corrupted gem)
            default: return -1;
        }
    }
    /** Upgrade tier (1-4) of the worn helmet's next step, or 0. */
    static int nextTier(Player player) {
        Item helm = player.getEquipment().getItem(Equipment.SLOT_HAT);
        int to = helm == null ? -1 : upgradeOf(helm.getId());
        if (to < 0) return 0;
        return Native950SlayerHelmet.tier(to) - 1;
    }
    static int upgradeCost(Player player, int tier) {
        Learn mark = Learn.values()[Learn.HELM_T1.ordinal() + tier - 1];
        return learned(player, mark) ? UPGRADE_COST[tier - 1] / 10 : UPGRADE_COST[tier - 1];
    }
    /** "Chosen helmet must be worn to be eligible for upgrade" (+ a corrupted gem in the backpack for tier 4). */
    static String upgradeHelmet(Player player, NPC master) {
        if (!Native950Slayer.nearMaster(player, master)) return "Speak to a Slayer master nearby.";
        Item helm = player.getEquipment().getItem(Equipment.SLOT_HAT);
        int to = helm == null ? -1 : upgradeOf(helm.getId());
        if (to < 0 || Native950CacheItems.definition(to) == null
                || Native950SlayerHelmet.tier(helm.getId()) + 1 != Native950SlayerHelmet.tier(to))
            return "You must be wearing a full slayer helmet (or an upgraded one) to upgrade it.";
        int tier = Native950SlayerHelmet.tier(to) - 1;
        int cost = upgradeCost(player, tier);
        if (tier == 4 && !player.getInventory().containsItem(CORRUPTED_GEM, 1))
            return "You need a corrupted gem in your backpack for this upgrade.";
        if (player.getNative950Slayer().points() < cost) return "This upgrade costs " + cost + " Slayer points.";
        if (!player.getNative950Slayer().spend(cost)) return "This upgrade costs " + cost + " Slayer points.";
        if (tier == 4) player.getInventory().deleteItem(CORRUPTED_GEM, 1);
        player.getEquipment().getItems().set(Equipment.SLOT_HAT, new Item(to, 1));
        player.getEquipment().refresh(Equipment.SLOT_HAT);
        player.getAppearence().generateAppearenceData();
        set(player, Learn.values()[Learn.HELM_T1.ordinal() + tier - 1], true);
        return "Your helmet is upgraded to a " + Native950CacheItems.definition(to).name.toLowerCase() + " for " + cost + " Slayer points.";
    }
}
