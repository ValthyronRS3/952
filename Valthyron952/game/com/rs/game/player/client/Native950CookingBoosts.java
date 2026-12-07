package com.rs.game.player.client;

import com.rs.cache.loaders.ItemDefinitions;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.utils.Utils;

import java.util.HashMap;
import java.util.Map;

/**
 * Cooking modifiers from the current RS3 wiki (fetched 26 Sep 2026; raw pages in temp/fmcook/wiki):
 *
 * <ul>
 *   <li><b>Sous chef's outfit</b> ("Each piece of the outfit grants 1% experience boost to Cooking when worn. When
 *       all of the pieces of the set are worn, a 1% set bonus is added; thus, the full five-piece set provides a
 *       6% boost"). Cooking gauntlets count as the mitts "if the player owns both" (a verified owned or worn
 *       mitts record also survives Diango storage). The modified sous chef's toque
 *       counts as the toque.</li>
 *   <li><b>Modified sous chef's toque</b>: "a 5% chance of cooking duplicate food. Duplicate food is banked
 *       automatically, and the effect also stacks with the 5% duplication effects of the portable range".</li>
 *   <li><b>Portable range</b>: "up to 21% more Cooking experience, along with a 5% chance of doubling it ... The
 *       chance of this effect is doubled while the player is wearing a Brooch of the Gods. No experience is gained
 *       from the doubled food, and the extra food is automatically sent to the bank. If the bank is full, the extra
 *       food is dropped."</li>
 *   <li><b>Cooking urns</b> (Urns): "For every 5 normal experience gained, 1 experience is added to the urn";
 *       only base experience counts, so an urn is full after its "XP to fill" (5 x its teleport experience) of normal
 *       Cooking experience. Capacities and teleport experience from the Urns page's Cooking table; the
 *       fill level is kept in the partly filled urn's own item charges (tenths of Cooking experience), which the
 *       existing per-item state already persists.</li>
 * </ul>
 * The bonfire's +10% is kept in {@link Native950Cooking}. Every item id is checked against its 950 cache name.
 */
public final class Native950CookingBoosts {
    private Native950CookingBoosts() { }

    static final int TOQUE = 25180, JACKET = 25181, TROUSERS = 25182, SHOES = 25183, MITTS = 25184;
    static final int MODIFIED_TOQUE = 34924, GAUNTLETS = Native950CookingTable.COOKING_GAUNTLETS;
    static final int BROOCH_OF_THE_GODS = 50462, PORTABLE_RANGE_ITEM = 31042, PORTABLE_RANGE = 89768;
    /** Portable range: "up to 21% more Cooking experience" (Portable range). */
    static final double PORTABLE_BONUS = 0.21;
    /** Percent chances out of 100. */
    static final int TOQUE_DUPLICATE = 5, PORTABLE_DUPLICATE = 5;

    /** Cooking urns: {empty, partly filled, full, highest food level accepted (0 = any), XP to fill x10, teleport XP x10}. */
    static final int[][] URNS = {
            {20352, 20353, 20354, 10, 20000, 4000},    // Cracked: food up to 10, 2,000 to fill, 400 teleport
            {20358, 20359, 20360, 25, 27500, 5500},    // Fragile: up to 25, 2,750 / 550
            {20364, 20365, 20366, 40, 47500, 9500},    // Plain: up to 40, 4,750 / 950
            {20370, 20371, 20372, 55, 52500, 10500},   // Strong: up to 55, 5,250 / 1,050
            {20376, 20377, 20378, 0, 77375, 15475},    // Decorated: any food, 7,737.5 / 1,547.5
            {59126, 59127, 59128, 0, 112300, 28075}};  // Exquisite: any food, 11,230 / 2,807.5

    /** SKILLS15 cooking: the "(full)" urn's teleport sequence per tier (left hand = that tier's full urn; see urnOption). */
    static final int[] TELEPORT_SEQUENCE = {6794, 6795, 7126, 7133, 8629, 36814};

    private static final Map<Integer, String> NAMES = new HashMap<Integer, String>();
    static {
        NAMES.put(TOQUE, "Sous chef's toque"); NAMES.put(JACKET, "Sous chef's jacket");
        NAMES.put(TROUSERS, "Sous chef's trousers"); NAMES.put(SHOES, "Sous chef's shoes");
        NAMES.put(MITTS, "Sous chef's mitts"); NAMES.put(MODIFIED_TOQUE, "Modified sous chef's toque");
        NAMES.put(GAUNTLETS, "Cooking gauntlets"); NAMES.put(BROOCH_OF_THE_GODS, "Brooch of the Gods");
        NAMES.put(PORTABLE_RANGE_ITEM, "Portable range");
        String[] tiers = {"Cracked", "Fragile", "Plain", "Strong", "Decorated", "Exquisite"};
        for (int t = 0; t < URNS.length; t++) {
            NAMES.put(URNS[t][0], tiers[t] + " cooking urn (empty)");
            NAMES.put(URNS[t][1], tiers[t] + " cooking urn");
            NAMES.put(URNS[t][2], tiers[t] + " cooking urn (full)");
        }
    }
    private static final Map<Integer, Boolean> CHECKED = new HashMap<Integer, Boolean>();

    static synchronized boolean named(int id) {
        Boolean known = CHECKED.get(id);
        if (known != null) return known;
        boolean ok;
        try {
            ItemDefinitions def = ItemDefinitions.getItemDefinitions(id);
            ok = NAMES.containsKey(id) && def != null && NAMES.get(id).equals(def.getName());
        } catch (RuntimeException unavailable) { ok = false; }
        CHECKED.put(id, ok);
        return ok;
    }

    /** Ids whose 950 cache name no longer matches the wiki name (empty when every boost is live). */
    static java.util.List<Integer> drifted() {
        java.util.List<Integer> out = new java.util.ArrayList<Integer>();
        for (int id : new java.util.TreeSet<Integer>(NAMES.keySet())) if (!named(id)) out.add(id);
        return out;
    }

    static boolean wearing(Player p, int id) {
        if (p == null || p.getEquipment() == null || !named(id)) return false;
        for (Item item : p.getEquipment().getItems().getItems()) if (item != null && item.getId() == id) return true;
        return false;
    }

    static boolean owns(Player p, int id) {
        if (p == null || !named(id)) return false;
        if (p.getInventory() != null && p.getInventory().containsItem(id, 1)) return true;
        if (wearing(p, id)) return true;
        try { return p.getBank() != null && p.getBank().containsItem(id, 1); } catch (RuntimeException none) { return false; }
    }

    // ------------------------------------------------------------------ experience

    /** Sous chef's outfit bonus in whole percent: 1 per piece, +1 for all five. */
    public static int outfitPercent(Player p) {
        int pieces = 0;
        if (wearing(p, TOQUE) || wearing(p, MODIFIED_TOQUE)) pieces++;
        if (wearing(p, JACKET)) pieces++;
        if (wearing(p, TROUSERS)) pieces++;
        if (wearing(p, SHOES)) pieces++;
        if (wearing(p, MITTS) || wearing(p, GAUNTLETS) && Native950SkillingOutfitHistory.cookingMittsOwned(p)) pieces++;
        return pieces + (pieces == 5 ? 1 : 0);
    }

    public static boolean isPortableRange(WorldObject object) {
        return object != null && object.getId() == PORTABLE_RANGE;
    }

    /** Station multiplier: player-lit fire +10% (Bonfire), portable range +21% (Portable range), else 1. */
    static double stationMultiplier(Player p, WorldObject object) {
        if (isPortableRange(object) || Native950LeagueRelics.portableBrooch(p)) return 1 + PORTABLE_BONUS;
        if (Native950Firemaking.isFireObject(object)) return 1 + Native950CookingTable.BONFIRE_BONUS;
        return 1;
    }

    /** Awarded experience for one cooked item: base x station x (1 + outfit%). */
    public static double experience(Player p, WorldObject object, double base) {
        return base * stationMultiplier(p, object) * (100 + outfitPercent(p)) / 100.0;
    }

    // ------------------------------------------------------------------ duplicate food

    /** Number of duplicate portions (0-2) for a random roll pair; each roll is a percent in [0,100). */
    static int duplicates(Player p, WorldObject object, int toqueRoll, int portableRoll) {
        return duplicates(p, object, -1, toqueRoll, portableRoll);
    }
    static int duplicates(Player p, WorldObject object, int product, int toqueRoll, int portableRoll) {
        int extra = 0;
        if (product != 26313 && product != 42254 && product != 48688 && wearing(p, MODIFIED_TOQUE) && toqueRoll < TOQUE_DUPLICATE) extra++;
        if (isPortableRange(object)) {
            int chance = PORTABLE_DUPLICATE * (Native950HerbloreSkills11P2.broochOfTheGods(p) ? 2 : 1);
            if (portableRoll < chance) extra++;
        }
        return extra;
    }

    /** Successful bonus servings grant no additional experience. The toque tries the backpack if banking fails. */
    static int duplicate(Player p, WorldObject object, int product) {
        return duplicate(p, object, product, Utils.random(100), Utils.random(100));
    }
    static int duplicate(Player p, WorldObject object, int product, int toqueRoll, int portableRoll) {
        int toque = duplicates(p, null, product, toqueRoll, 100);
        int range = duplicates(p, object, product, 100, portableRoll);
        if (toque > 0) {
            Native950Containers containers = Native950Skilling.containers(p);
            boolean banked = containers != null && containers.receiveBankItem(new Item(product)).moved == 1;
            if (!banked && !Native950Skilling.giveItem(p, product, 1))
                World.addGroundItem(new Item(product), new WorldTile(p), p, true, 60);
            p.sendFilteredMessage(banked ? "Your modified toque creates an extra serving and sends it to your bank."
                    : "Your modified toque creates an extra serving.");
        }
        if (range > 0) {
            bankOrDrop(p, product);
            p.sendFilteredMessage("The portable range creates an extra serving.");
        }
        return toque + range;
    }
    static void bankOrDrop(Player p, int product) {
        Native950Containers containers = Native950Skilling.containers(p);
        if (containers != null && containers.receiveBankItem(new Item(product)).moved == 1) return;
        World.addGroundItem(new Item(product), new WorldTile(p), p, true, 60);
    }
    // ------------------------------------------------------------------ portable range

    /** Portable range: "It vanishes after being placed for five minutes" (Portable range). */
    static final long PORTABLE_LIFE_MS = 5 * 60 * 1000L;

    public static boolean isDeployOption(int itemId, String option) {
        return itemId == PORTABLE_RANGE_ITEM && "Deploy".equalsIgnoreCase(option) && named(itemId);
    }

    /**
     * Deploys a portable range on the player's tile ("It can be placed anywhere that a fire can be lit") and steps
     * the player aside, as lighting a fire does. Its lifetime is shared with the authenticated Extend existing route.
     */
    public static WorldObject deploy(Player p, int slot, int itemId) {
        if (p == null || !isDeployOption(itemId, "Deploy") || slot < 0 || slot >= 28) return null;
        Item held = p.getInventory().getItem(slot);
        if (held == null || held.getId() != itemId || !Native950CookingAssets.object(PORTABLE_RANGE)) return null;
        WorldTile tile = new WorldTile(p);
        if (!World.canMoveNPC(tile.getPlane(), tile.getX(), tile.getY(), 1)
                || World.getObjectWithSlot(tile, com.rs.game.Region.OBJECT_SLOT_FLOOR) != null
                || World.getObjectWithType(tile, 10) != null) {
            p.sendMessage("You can't place a portable range here.");
            return null;
        }
        if (!Native950Skilling.exchangeSlot(p, slot, itemId, 1, new Item[0])) return null;
        WorldObject range = new WorldObject(PORTABLE_RANGE, 10, 0, tile.getX(), tile.getY(), tile.getPlane());
        Native950ProductionPortables.spawn(range);
        if (!p.addWalkSteps(p.getX() - 1, p.getY(), 1))
            if (!p.addWalkSteps(p.getX() + 1, p.getY(), 1))
                if (!p.addWalkSteps(p.getX(), p.getY() + 1, 1))
                    p.addWalkSteps(p.getX(), p.getY() - 1, 1);
        p.sendMessage("You deploy a portable range.");
        return range;
    }

    // ------------------------------------------------------------------ urns

    static int tierOf(int id) {
        for (int t = 0; t < URNS.length; t++) if (URNS[t][0] == id || URNS[t][1] == id || URNS[t][2] == id) return t;
        return -1;
    }

    static boolean accepts(int tier, int foodLevel) { return URNS[tier][3] == 0 || foodLevel <= URNS[tier][3]; }

    /**
     * Adds the base experience to the lowest-tier urn that accepts this food (Crafting wiki pass: the urn is full after
     * its "XP to fill" of normal experience, 5 x its teleport experience; storing a fifth made it fill five times too
     * slowly). A partly filled urn in
     * the backpack first, otherwise one empty urn is started. Leftover from a filled urn moves to the next one.
     * Returns the tenths of experience stored.
     */
    public static int fillUrn(Player p, int foodLevel, double baseXp) {
        if (p == null || p.getInventory() == null || baseXp <= 0) return 0;
        if (Native950LeagueRelics.infiniteUrns(p)) return 0;
        if (Native950DndEffigy.filling(p, com.rs.game.player.Skills.COOKING)) return 0;
        int tenths = (int) Math.round(baseXp * 10);
        int stored = 0;
        for (int guard = 0; guard < 4 && tenths > 0; guard++) {
            int slot = urnSlot(p, foodLevel);
            if (slot < 0) break;
            Item urn = p.getInventory().getItem(slot);
            int tier = tierOf(urn.getId());
            if (urn.getCharges() < 0 || urn.getCharges() > URNS[tier][4]) break;
            int room = URNS[tier][4] - urn.getCharges();
            int add = Math.min(room, tenths);
            urn.setCharges(urn.getCharges() + add);
            urn.generateUUID();
            tenths -= add; stored += add;
            if (urn.getCharges() >= URNS[tier][4]) {
                // The full urn carries no fill level: clear the per-item state first so the slot exchange sees a
                // plain item, and put it back if the exchange is refused.
                int full = urn.getCharges();
                urn.setCharges(0);
                if (Native950Skilling.exchangeSlot(p, slot, urn.getId(), 1, new Item[]{new Item(URNS[tier][2], 1)})) {
                    p.sendMessage("Your " + ItemDefinitions.getItemDefinitions(URNS[tier][1]).getName().toLowerCase()
                            + " is full and ready to teleport.");
                    if (Native950DropSocialSettings.enabled(p, 41748)) urnOption(p, slot, URNS[tier][2], "Teleport urn");
                } else { urn.setCharges(full); urn.generateUUID(); p.getInventory().refresh(slot); break; }
            }
            p.getInventory().refresh(slot);
        }
        return stored;
    }

    /** The backpack slot of the urn to fill, starting a new one from a stack of empties when none is in progress. */
    private static int urnSlot(Player p, int foodLevel) {
        boolean existing = false;
        for (int t = 0; t < URNS.length; t++) {
            if (!named(URNS[t][1])) continue;
            for (int slot = 0; slot < 28; slot++) {
                Item item = p.getInventory().getItem(slot);
                if (item == null || item.getId() != URNS[t][1]) continue;
                existing = true;
                if (accepts(t, foodLevel)) return slot;
            }
        }
        // One Cooking urn may be in progress: an unsuitable existing urn does not start another tier.
        if (existing) return -1;
        int banked = restoreBankUrn(p, foodLevel);
        if (banked != -2) return banked;
        for (int t = 0; t < URNS.length; t++) {
            if (!accepts(t, foodLevel) || !named(URNS[t][0]) || !named(URNS[t][1])) continue;
            if (!p.getInventory().containsItem(URNS[t][0], 1)&&!Native950BroochOfTheGods.available(p,URNS[t][0])) continue;
            if (URNS[t][0] != 59126 && started(p) >= 10) continue;
            if (!(p.getInventory().containsItem(URNS[t][0],1)?Native950Skilling.exchange(p, new Item[]{new Item(URNS[t][0], 1)}, new Item[]{new Item(URNS[t][1], 1)}):Native950BroochOfTheGods.activate(p,URNS[t][0],URNS[t][1]))) continue;
            for (int s = 0; s < 28; s++) {
                Item item = p.getInventory().getItem(s);
                if (item != null && item.getId() == URNS[t][1] && item.getCharges() == 0) return s;
            }
        }
        return -1;
    }

    /** A banked partial returns when an empty urn is carried. -2 means no partial exists; -1 means it cannot move. */
    private static int restoreBankUrn(Player p, int foodLevel) {
        Native950Containers containers = Native950Skilling.containers(p);
        if (containers == null || p.getBank() == null || p.getBank().bankTabs == null) return -2;
        boolean empty = false;
        for (int[] urn : URNS) empty |= p.getInventory().containsItem(urn[0], 1)||Native950BroochOfTheGods.available(p,urn[0]);
        for (int t = 0; t < URNS.length; t++) {
            Item[] bank = p.getBank().bankTabs[0];
            for (int index = 0; index < bank.length; index++) {
                Item selected = bank[index];
                if (selected == null || selected.getId() != URNS[t][1] || selected.getAmount() <= 0) continue;
                if (!empty || !accepts(t, foodLevel) || !named(selected.getId()) || p.getInventory().getFreeSlots() < 1) return -1;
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
    /** The ten-urn cap includes all non-exquisite Cooking urn tiers in the backpack and bank. */
    static int started(Player p) {
        long count = 0;
        for (int[] urn : URNS) {
            if (urn[0] == 59126) continue;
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

    /** "Teleport urn" awards the urn's Cooking experience (not affected by other multipliers); "Check level" reports. */
    public static boolean urnOption(Player p, int slot, int itemId, String option) {
        if (!isUrnOption(itemId, option) || slot < 0 || slot >= 28) return false;
        Item held = p.getInventory().getItem(slot);
        if (held == null || held.getId() != itemId) return false;
        int tier = tierOf(itemId);
        if ("Check level".equalsIgnoreCase(option)) {
            int percent = itemId == URNS[tier][2] ? 100 : held.getCharges() * 100 / URNS[tier][4];
            String name = ItemDefinitions.getItemDefinitions(URNS[tier][1]).getName();
            p.sendMessage(percent == 50 ? "This " + name.toLowerCase() + " is half full, or is it half empty?"
                    : "This " + name.toLowerCase() + " is " + percent + "% full.");
            return true;
        }
        if (!Native950Skilling.exchangeSlot(p, slot, itemId, 1, new Item[0])) return false;
        // SKILLS15 cooking: the per-urn teleport sequence, CACHE-PROVEN - each holds that full urn in the left hand (2,300 ms,
        // 50 frames): cracked 6794 (20354), fragile 6795 (20360), plain 7126 (20366), strong 7133 (20372), decorated 8629
        // (20378), exquisite 36814 (59128); SkillFx probe, crafting audit D13.
        if (Native950CookingAssets.sequence(TELEPORT_SEQUENCE[tier])) p.setNextAnimation(new com.rs.game.Animation(TELEPORT_SEQUENCE[tier]));
        p.getSkills().addXp(Skills.COOKING, URNS[tier][5] / 10.0);
        Native950InventionSupportDevices.urnTeleported(p, Skills.COOKING, URNS[tier][5] / 10.0);
        p.sendMessage("You teleport the urn away.");
        return true;
    }
}
