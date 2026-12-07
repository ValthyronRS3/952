package com.rs.game.player.client;

import com.rs.cache.loaders.ItemDefinitions;
import com.rs.game.item.Item;
import com.rs.game.WorldTile;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.game.player.content.Pots;

import java.util.HashMap;
import java.util.Map;
import java.util.function.IntUnaryOperator;

/**
 * Farming modifiers from the current RS3 wiki (pages fetched 26 Sep 2026 into temp/farming/wiki).
 *
 * <ul>
 *   <li><b>Low/high modifiers</b> (Magic secateurs, Amulet of nature, Ring of Whispers; 6 May 2025 Game Jam update):
 *       magic secateurs +10% to both values from the backpack, tool belt or equipment; an equipped amulet of nature
 *       +8% to the high value; an equipped Ring of Whispers a flat +1% to both. Since the 2025 update they stack
 *       additively ("the effect stacks additively with the magic secateurs' yield-boosting effect"; Ring of Whispers
 *       "stacks with the amulet of nature's +8% and magic secateurs' +10%"). The older Farming#Modifiers text (no
 *       stacking, ring useless alone) predates that update and is superseded by the item pages.</li>
 *   <li><b>Ring of Whispers</b>: +3 invisible Farming levels, applied to the harvest-life stat roll (still capped at 99).</li>
 *   <li><b>Farmer's outfit</b>: 1% Farming experience per piece and 1% for the set (6%). The crop, tree, animal and
 *       master farmer pieces inherit their corresponding previously worn farmer's-outfit piece. Persistent history
 *       records the required prior wear. The modified farmer's hat counts as
 *       the hat and saves a seed 2% of the time when sowing (the master outfit does the same if the hat is owned).</li>
 *   <li><b>Crop / master farmer outfit</b>: a 5% / 10% second chance to keep a harvest life after a failed roll, never
 *       on the last life; planted hop, flower and allotment patches are auto-watered; herbs are cleaned on harvest with
 *       the Herblore experience for cleaning.</li>
 *   <li><b>Tree / master farmer outfit</b>: protection payments reduced by 1 / 2 (minimum 1); 5% / 10% chance of bonus
 *       produce from fruit trees and bushes; 5% / 10% chance of a second set of roots from a stump (Oak roots page).</li>
 *   <li><b>Falador shield 2+</b>: +10% Farming experience on the allotment south of Falador (Farming#Allotments).</li>
 *   <li><b>Familiars</b> (Farming "Useful items"): giant ent, 50% chance of one extra item from cactus, fruit tree,
 *       nightshade and bush patches (14 Nov 2022 patch), no extra experience; wolpertinger doubles bush yield and
 *       experience.</li>
 *   <li><b>Juju farming potion</b>: 1/3 chance of an extra herb per herb harvested, no extra experience; the perfect
 *       juju also gives harmony moss at the per-patch chances listed in the 6 May 2025 update notes.</li>
 *   <li><b>Farming urns</b> (Urns, Farming table): the base check-health and harvest experience fills the lowest-tier
 *       urn that accepts the crop's level until its "XP to fill"; fill level kept in the partly filled urn's charges.</li>
 * </ul>
 * Every item id is checked against its 950 cache name before it counts.
 */
public final class Native950FarmingBoosts {
    private Native950FarmingBoosts() { }

    static final int RING_OF_WHISPERS = 39431, AMULET_OF_NATURE = 6040, MAGIC_SECATEURS = 7409;
    static final int MODIFIED_HAT = 34926, TIRANNWN_QUIVER_4 = 33722, HARMONY_MOSS = 32947;
    /** Farmer's outfit hat, jacket, legwear, cuffs, boots. */
    static final int[] FARMER = {31347, 31346, 31345, 31344, 31343};
    /** head, body, legs, hands, feet for the animal, crop, tree and master farmer outfits. */
    static final int[][] ELITE = {{44002, 44003, 44004, 44005, 44006}, {44007, 44008, 44009, 44010, 44011},
            {44012, 44013, 44014, 44015, 44016}, {44017, 44018, 44019, 44020, 44021}};
    static final int ANIMAL = 0, CROP = 1, TREE = 2, MASTER = 3;
    static final String[] ELITE_NAME = {"Animal farmer", "Crop farmer", "Tree farmer", "Master farmer"};
    static final String[] ELITE_PART = {"hat", "jacket", "legwear", "gloves", "boots"};
    static final String[] FARMER_NAME = {"Farmer's hat", "Farmer's jacket", "Farmer's legwear", "Farmer's cuffs", "Farmer's boots"};
    static final int[] FALADOR_SHIELDS = {14578, 14579, 19749};
    /** Patches of the allotment south of Falador: two allotments, the flower and the herb patch. */
    static final int[] FALADOR_ALLOTMENT = {8550, 8551, 7847, 8150};
    static final int GIANT_ENT_A = 6800, GIANT_ENT_B = 6801, WOLPERTINGER_A = 6869, WOLPERTINGER_B = 6870;
    /** Farming urns: {empty, partly filled, full, highest crop level accepted (0 = any), XP to fill x10, teleport XP x10}. */
    static final int[][] URNS = {
            {40808, 40809, 40810, 12, 11000, 2200},   // Cracked: level 12, 1,100 to fill, 220 teleport
            {40816, 40817, 40818, 30, 25000, 5000},   // Fragile: 30, 2,500 / 500
            {40824, 40825, 40826, 53, 45000, 9000},   // Plain: 53, 4,500 / 900
            {40832, 40833, 40834, 72, 55000, 11000},  // Strong: 72, 5,500 / 1,100
            {40840, 40841, 40842, 0, 70000, 14000},   // Decorated: any patch, 7,000 / 1,400
            {59145, 59146, 59147, 0, 113000, 28250}}; // Exquisite: any patch, 11,300 / 2,825

    /** SKILLS15: teleport sequences per tier; 30959-30963 hold 40810/40818/40826/40834/40842 and 36818 holds 59147 (SkillFx probe). */
    static final int[] URN_TELEPORT = {30959, 30960, 30961, 30962, 30963, 36818};
    private static final Map<Integer, String> NAMES = new HashMap<>();
    static {
        NAMES.put(RING_OF_WHISPERS, "Ring of Whispers");
        NAMES.put(AMULET_OF_NATURE, "Amulet of nature");
        NAMES.put(MAGIC_SECATEURS, "Magic secateurs");
        NAMES.put(MODIFIED_HAT, "Modified farmer's hat");
        NAMES.put(TIRANNWN_QUIVER_4, "Tirannwn quiver 4");
        NAMES.put(HARMONY_MOSS, "Harmony moss");
        for (int i = 0; i < 5; i++) NAMES.put(FARMER[i], FARMER_NAME[i]);
        for (int s = 0; s < 4; s++) for (int p = 0; p < 5; p++) NAMES.put(ELITE[s][p], ELITE_NAME[s] + " " + ELITE_PART[p]);
        NAMES.put(14578, "Falador shield 2"); NAMES.put(14579, "Falador shield 3"); NAMES.put(19749, "Falador shield 4");
        String[] tiers = {"Cracked", "Fragile", "Plain", "Strong", "Decorated", "Exquisite"};
        for (int t = 0; t < URNS.length; t++) {
            NAMES.put(URNS[t][0], tiers[t] + " farming urn (empty)");
            NAMES.put(URNS[t][1], tiers[t] + " farming urn");
            NAMES.put(URNS[t][2], tiers[t] + " farming urn (full)");
        }
    }
    private static final Map<Integer, Boolean> CHECKED = new HashMap<>();

    static synchronized boolean named(int id) {
        Boolean known = CHECKED.get(id);
        if (known != null) return known;
        boolean ok;
        try {
            ItemDefinitions d = ItemDefinitions.getItemDefinitions(id);
            ok = d != null && NAMES.get(id) != null && NAMES.get(id).equals(d.getName());
        } catch (RuntimeException unavailable) { ok = false; }
        CHECKED.put(id, ok);
        return ok;
    }

    static java.util.List<Integer> drifted() {
        java.util.List<Integer> out = new java.util.ArrayList<>();
        for (int id : new java.util.TreeSet<>(NAMES.keySet())) if (!named(id)) out.add(id);
        return out;
    }

    static boolean wearing(Player p, int... ids) {
        if (p == null || p.getEquipment() == null) return false;
        for (Item item : p.getEquipment().getItems().getItems())
            if (item != null) for (int id : ids) if (item.getId() == id && named(id)) return true;
        return false;
    }

    static boolean owned(Player p, int id) {
        if (p == null || !named(id)) return false;
        if (p.getInventory() != null && p.getInventory().containsItem(id, 1)) return true;
        if (wearing(p, id)) return true;
        try { return p.getBank() != null && p.getBank().containsItem(id, 1); } catch (RuntimeException none) { return false; }
    }

    static boolean fullSet(Player p, int set) {
        if (set < 0 || set > MASTER) return false;
        for (int part = 0; part < 5; part++)
            if (!wearing(p, ELITE[set][part]) && (set == MASTER || !wearing(p, ELITE[MASTER][part]))) return false;
        return true;
    }
    static boolean master(Player p) { return fullSet(p, MASTER); }
    static boolean cropEffects(Player p) { return fullSet(p, CROP) || master(p); }
    static boolean treeEffects(Player p) { return fullSet(p, TREE) || master(p); }

    // ------------------------------------------------------------------ low/high pair and stat level

    /** {lowPercent, highPercent}, both >= 100: secateurs +10/+10, amulet +0/+8, ring +1/+1, additive. */
    static int[] pairModifiers(Player p, boolean secateurs) {
        if (p == null) return new int[]{100, 100};
        int low = 100, high = 100;
        if (secateurs) { low += 10; high += 10; }
        if (wearing(p, AMULET_OF_NATURE)) high += 8;
        if (wearing(p, RING_OF_WHISPERS)) { low += 1; high += 1; }
        return new int[]{low, high};
    }

    /** Ring of Whispers: +3 invisible Farming levels. */
    static int invisibleLevels(Player p) { return wearing(p, RING_OF_WHISPERS) ? 3 : 0; }

    /** Crop / master farmer outfit: the second chance, in percent, to keep a life after a failed roll. */
    static int lifeSavePercent(Player p) { return master(p) ? 10 : fullSet(p, CROP) ? 5 : 0; }

    // ------------------------------------------------------------------ experience

    /** Farmer's outfit (inherited by worn elite pieces) plus the Falador shield on the Falador allotment, in percent. */
    static int experiencePercent(Player p, int objectId) {
        Native950SkillingOutfitHistory.recordWorn(p);
        int pieces = 0;
        for (int slot = 0; slot < 5; slot++) {
            boolean on = wearing(p, FARMER[slot]) || slot == 0 && wearing(p, MODIFIED_HAT);
            if (Native950SkillingOutfitHistory.wasWorn(p, FARMER[slot]))
                for (int s = 0; s < 4 && !on; s++) on = wearing(p, ELITE[s][slot]);
            if (on) pieces++;
        }
        int percent = pieces + (pieces == 5 ? 1 : 0);
        for (int id : FALADOR_ALLOTMENT) if (id == objectId && wearing(p, FALADOR_SHIELDS)) { percent += 10; break; }
        return percent;
    }

    // ------------------------------------------------------------------ yields

    static int familiar(Player p) {
        NPC npc = Native950Familiars.activeNpc(p);
        return npc == null || npc.hasFinished() ? -1 : npc.getId();
    }
    static boolean giantEnt(Player p) { int f = familiar(p); return f == GIANT_ENT_A || f == GIANT_ENT_B; }
    static boolean wolpertinger(Player p) { int f = familiar(p); return f == WOLPERTINGER_A || f == WOLPERTINGER_B; }

    /** Extra items (no experience) on one predetermined-yield pick: giant ent 50%, tree/master outfit 5%/10% bonus produce. */
    static int bonusProduce(Player p, int family, IntUnaryOperator rolls) {
        int extra = 0;
        boolean entFamily = family == Native950FarmingPatches.CACTUS || family == Native950FarmingPatches.FRUIT_TREE
                || family == Native950FarmingPatches.NIGHTSHADE || family == Native950FarmingPatches.BUSH;
        if (entFamily && giantEnt(p) && rolls.applyAsInt(2) == 0) extra++;
        if (family == Native950FarmingPatches.FRUIT_TREE || family == Native950FarmingPatches.BUSH) {
            int chance = master(p) ? 10 : fullSet(p, TREE) ? 5 : 0;
            if (chance > 0 && rolls.applyAsInt(100) < chance) extra++;
        }
        return extra;
    }

    /** Juju farming potion (and the perfect juju): a 1/3 chance of one extra herb from a herb or vine herb patch. */
    static boolean jujuExtraHerb(Player p, int family, IntUnaryOperator rolls) {
        if (family != Native950FarmingPatches.HERB && family != Native950FarmingPatches.VINE_HERB) return false;
        if (p == null || p.jujuPotions == null) return false;
        boolean active = p.jujuPotions.isActive(Pots.Effects.FARMING_JUJU) || p.jujuPotions.isActive(Pots.Effects.PERFECT_FARMING_JUJU);
        return active && rolls.applyAsInt(3) == 0;
    }

    /** Perfect juju farming: harmony moss 1 in N per harvest, by patch family (6 May 2025 update notes). */
    static int harmonyMossDenominator(int family) {
        switch (family) {
            case Native950FarmingPatches.TREE: return 40;
            case Native950FarmingPatches.FRUIT_TREE: return 20;
            case Native950FarmingPatches.ALLOTMENT: return 81;
            case Native950FarmingPatches.HOPS: return 32;
            case Native950FarmingPatches.BUSH: return 24;
            case Native950FarmingPatches.SPIRIT: return 3;
            case Native950FarmingPatches.FLOWER: return 90;
            case Native950FarmingPatches.MUSHROOM: return 5;
            case Native950FarmingPatches.CACTUS: return 24;
            case Native950FarmingPatches.NIGHTSHADE: return 5;
            case Native950FarmingPatches.HERB: return 60;
            case Native950FarmingPatches.ELDER: return 1;
            default: return 0;
        }
    }
    static boolean harmonyMoss(Player p, int family, IntUnaryOperator rolls) {
        int n = harmonyMossDenominator(family);
        if (n <= 0 || p == null || p.jujuPotions == null || !p.jujuPotions.isActive(Pots.Effects.PERFECT_FARMING_JUJU)) return false;
        return rolls.applyAsInt(n) == 0;
    }

    /** Modified farmer's hat worn (or the master outfit with the hat owned): 2% to keep the seeds when sowing. */
    static boolean savesSeed(Player p, IntUnaryOperator rolls) {
        boolean hat = wearing(p, MODIFIED_HAT) || master(p) && owned(p, MODIFIED_HAT);
        return hat && rolls.applyAsInt(100) < 2;
    }

    /** Tree / master farmer outfit: 5% / 10% for a second set of roots. */
    static int rootBonusPercent(Player p) { return master(p) ? 10 : fullSet(p, TREE) ? 5 : 0; }

    /** Tree / master farmer outfit: protection payments are 1 / 2 lower, never below 1. */
    static int payment(Player p, int amount) {
        int off = master(p) ? 2 : fullSet(p, TREE) ? 1 : 0;
        return Math.max(1, amount - off);
    }

    static int crystalBlossoms(Player p) { return wearing(p, TIRANNWN_QUIVER_4) ? 2 : 1; }

    // ------------------------------------------------------------------ urns

    static int tierOf(int id) {
        for (int t = 0; t < URNS.length; t++) if (URNS[t][0] == id || URNS[t][1] == id || URNS[t][2] == id) return t;
        return -1;
    }
    static boolean accepts(int tier, int cropLevel) { return URNS[tier][3] == 0 || cropLevel <= URNS[tier][3]; }

    /**
     * The base experience goes to the lowest-tier urn accepting this crop level; the urn is full after its "XP to fill"
     * of normal experience (Crafting wiki pass: storing a fifth filled it five times too slowly). Returns tenths stored.
     */
    public static int fillUrn(Player p, int cropLevel, double baseXp) {
        if (p == null || p.getInventory() == null || !Double.isFinite(baseXp) || baseXp <= 0) return 0;
        if(Native950DndEffigy.filling(p,Skills.FARMING))return 0;
        int tenths = (int) Math.min(Integer.MAX_VALUE, Math.round(baseXp * 10)), stored = 0;
        for (int guard = 0; guard < 8 && tenths > 0; guard++) {
            int slot = urnSlot(p, cropLevel);
            if (slot < 0) break;
            Item urn = p.getInventory().getItem(slot);
            int tier = tierOf(urn.getId());
            if(urn.getAmount()!=1||urn.getCharges()<0||urn.getCharges()>URNS[tier][4])break;
            int add = Math.min(URNS[tier][4] - urn.getCharges(), tenths);
            urn.setCharges(urn.getCharges() + add);
            urn.generateUUID();
            tenths -= add; stored += add;
            if (urn.getCharges() >= URNS[tier][4]) {
                int full = urn.getCharges();
                urn.setCharges(0);
                if (Native950Skilling.exchangeSlot(p, slot, urn.getId(), 1, new Item[]{new Item(URNS[tier][2], 1)})) {
                    p.sendMessage("Your " + ItemDefinitions.getItemDefinitions(URNS[tier][1]).getName().toLowerCase() + " is full and ready to teleport.");
                    if(Native950DropSocialSettings.enabled(p,41748))urnOption(p,slot,URNS[tier][2],"Teleport urn");
                }
                else { urn.setCharges(full); urn.generateUUID(); p.getInventory().refresh(slot); break; }
            }
            p.getInventory().refresh(slot);
        }
        return stored;
    }

    private static int urnSlot(Player p, int cropLevel) {
        boolean existing = false;
        for (int t = 0; t < URNS.length; t++) {
            if (!named(URNS[t][1])) continue;
            for (int slot = 0; slot < 28; slot++) {
                Item item = p.getInventory().getItem(slot);
                if (item == null || item.getId() != URNS[t][1]) continue;
                existing = true;
                if (accepts(t, cropLevel)) return slot;
            }
        }
        // One Farming urn may be in progress: an unsuitable existing urn does not start another tier.
        if (existing) return -1;
        int banked = restoreBankUrn(p, cropLevel);
        if (banked != -2) return banked;
        for (int t = 0; t < URNS.length; t++) {
            if (!accepts(t, cropLevel) || !named(URNS[t][0]) || !named(URNS[t][1])) continue;
            if (!p.getInventory().containsItem(URNS[t][0], 1)&&!Native950BroochOfTheGods.available(p,URNS[t][0])) continue;
            if (URNS[t][0] != 59145 && started(p) >= 10) continue;
            if (!(p.getInventory().containsItem(URNS[t][0],1)?Native950Skilling.exchange(p, new Item[]{new Item(URNS[t][0], 1)}, new Item[]{new Item(URNS[t][1], 1)}):Native950BroochOfTheGods.activate(p,URNS[t][0],URNS[t][1]))) continue;
            for (int s = 0; s < 28; s++) {
                Item item = p.getInventory().getItem(s);
                if (item != null && item.getId() == URNS[t][1] && item.getCharges() == 0) return s;
            }
        }
        return -1;
    }

    /** A banked partial returns when an empty urn is carried. -2 means no partial exists; -1 means it cannot move. */
    private static int restoreBankUrn(Player p, int cropLevel) {
        Native950Containers containers = Native950Skilling.containers(p);
        if (containers == null || p.getBank() == null || p.getBank().bankTabs == null) return -2;
        boolean empty = false;
        for (int[] urn : URNS) empty |= p.getInventory().containsItem(urn[0], 1)||Native950BroochOfTheGods.available(p,urn[0]);
        for (int t = 0; t < URNS.length; t++) {
            Item[] bank = p.getBank().bankTabs[0];
            for (int index = 0; index < bank.length; index++) {
                Item selected = bank[index];
                if (selected == null || selected.getId() != URNS[t][1] || selected.getAmount() <= 0) continue;
                if (!empty || !accepts(t, cropLevel) || !named(selected.getId()) || p.getInventory().getFreeSlots() < 1) return -1;
                Native950ItemState state = Native950ItemState.capture(selected);
                Native950Containers.Snapshot before = containers.inventorySnapshot().detachedCopy();
                Object controller = p.getControlerManager().getControler();
                io.netty.channel.Channel channel = p.getRealChannel(); WorldTile tile = new WorldTile(p);
                if (!p.getControlerManager().canAddInventoryItem(selected.getId(), 1)) return -1;
                if (controller != p.getControlerManager().getControler() || channel != p.getRealChannel() || !tile.matches(p)
                        || !Native950Production.Recipe.ready(p) || !before.same(containers.inventorySnapshot())
                        || p.getBank().bankTabs[0].length <= index || p.getBank().bankTabs[0][index] != selected
                        || !state.equals(Native950ItemState.capture(selected))) return -1;
                if (containers.withdraw(index, selected.getId(), 1).moved != 1) return -1;
                p.getInventory().refresh(); p.getBank().refreshItems();
                for (int slot = 0; slot < 28; slot++) {
                    Item item = p.getInventory().getItem(slot);
                    if (item != null && item.getId() == selected.getId() && state.equals(Native950ItemState.capture(item))) return slot;
                }
                return -1;
            }
        }
        return -2;
    }
    /** The ten-urn cap includes all non-exquisite Farming urn tiers in the backpack and bank. */
    static int started(Player p) {
        long count = 0;
        for (int[] urn : URNS) {
            if (urn[0] == 59145) continue;
            for (int id : new int[]{urn[1], urn[2]}) {
                count += p.getInventory().getAmountOf(id);
                if (p.getBank() != null && p.getBank().bankTabs != null)
                    for (Item[] tab : p.getBank().bankTabs) for (Item item : tab)
                        if (item != null && item.getId() == id) count += item.getAmount();
            }
        }
        return (int) Math.min(Integer.MAX_VALUE, count);
    }
    public static boolean isUrnOption(int itemId, String option) {
        int tier = tierOf(itemId);
        if (tier < 0 || option == null || !named(itemId)) return false;
        return "Teleport urn".equalsIgnoreCase(option) && itemId == URNS[tier][2]
                || "Check level".equalsIgnoreCase(option) && itemId != URNS[tier][0];
    }

    /** "Teleport urn" awards the urn's Farming experience; "Check level" reports the fill. */
    public static boolean urnOption(Player p, int slot, int itemId, String option) {
        if (!isUrnOption(itemId, option) || slot < 0 || slot >= 28) return false;
        Item held = p.getInventory().getItem(slot);
        if (held == null || held.getId() != itemId) return false;
        int tier = tierOf(itemId);
        if ("Check level".equalsIgnoreCase(option)) {
            int percent = itemId == URNS[tier][2] ? 100 : (int)((long)held.getCharges() * 100 / URNS[tier][4]);
            String name = ItemDefinitions.getItemDefinitions(URNS[tier][1]).getName().toLowerCase();
            p.sendMessage(percent == 50 ? "This " + name + " is half full, or is it half empty?" : "This " + name + " is " + percent + "% full.");
            return true;
        }
        if (!Native950Skilling.exchangeSlot(p, slot, itemId, 1, new Item[0])) return false;
        // SKILLS15: the urn's own teleport sequence (2,300 ms, the "(full)" urn in the left hand; CACHE-PROVEN by hand item).
        p.setNextAnimation(new com.rs.game.Animation(URN_TELEPORT[tier]));
        p.getSkills().addXp(Skills.FARMING, URNS[tier][5] / 10.0);
        Native950InventionSupportDevices.urnTeleported(p,Skills.FARMING,URNS[tier][5]/10.0);
        p.sendMessage("You teleport the urn away.");
        return true;
    }
}
