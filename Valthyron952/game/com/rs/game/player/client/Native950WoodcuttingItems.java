package com.rs.game.player.client;

import com.rs.cache.loaders.ItemDefinitions;
import com.rs.game.World;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;
import java.util.concurrent.ThreadLocalRandom;

/**
 * The backpack side of Woodcutting: bird's nests (drop, Search, Search-all) and the wood boxes
 * (Fill, Inspect, Empty at a bank). Everything goes through the original container boundary in
 * Native950Skilling; nothing is consumed before the whole exchange is known to fit.
 */
public final class Native950WoodcuttingItems {
    /**
     * Per-attempt bird's nest chance. The RS3 wiki documents the modifiers (sentinel outfit,
     * scrimshaw, Brooch of the Gods) but never the base rate, so the long-standing community value
     * of 1/256 per chop attempt is used here and is recorded as an approximation in the report.
     */
    public static final int NEST_DENOMINATOR = 256;
    /** "It will disappear after two minutes" (wiki: Bird's nests) = 200 game ticks. */
    public static final int NEST_GROUND_SECONDS = 120;
    public static final int MAX_BOX_TYPES = 30;

    private Native950WoodcuttingItems() { }

    // ---------------------------------------------------------------- item identities

    /** Woodcutting's own backpack items: bird's nests, the empty nest, bark and the wood boxes. */
    static Native950ItemCatalog.Entry itemEntry(int id, ItemDefinitions item) {
        if (item == null || !Native950WoodcuttingAssets.pin("item",id)) return null;
        String[] options = new String[5];
        if(id==29558){options[0]="Shatter";options[1]="Shatter-all";return new Native950ItemCatalog.Entry(id,item.getName(),false,options);}
        if (Native950WoodcuttingTables.isNest(id)) {
            if (!item.containsInventoryOption(0,"Search")) return null;
            options[0] = "Search"; options[1] = "Search-all";
            return new Native950ItemCatalog.Entry(id,item.getName(),item.isStackable(),options);
        }
        Native950WoodcuttingTables.Box box = Native950WoodcuttingTables.box(id);
        if (box != null) {
            if (!item.containsInventoryOption(0,"Fill")) return null;
            options[0] = "Fill"; options[1] = "Empty"; options[2] = "Inspect";
            return new Native950ItemCatalog.Entry(id,item.getName(),item.isStackable(),options);
        }
        // Every produce this skill can hand over, including the logs whose Light option is not in
        // the second slot (arctic pine 10810) and the ones Firemaking cannot burn (bamboo 37770).
        if (id == 5075 || id == 3239 || Native950WoodcuttingTables.familyForLog(id) != null) {
            for (int i = 0; i < options.length; i++)
                if (item.containsInventoryOption(i,"Light") && Native950Firemaking.isSupportedLog(id)) options[i] = "Light";
            return new Native950ItemCatalog.Entry(id,item.getName(),item.isStackable(),options);
        }
        return null;
    }

    public static boolean handlesItem(int itemId, String option) {
        if (option == null) return false;
        String normalised = option.toLowerCase(Locale.ROOT);
        if (Native950WoodcuttingTables.isNest(itemId)) return normalised.equals("search") || normalised.equals("search-all");
        if (itemId == Native950WoodcuttingSkills15Eternal.SHARPENING_STONE) return normalised.equals("sharpen axe"); // SKILLS15 woodcutting
        if (Native950WoodcuttingTables.box(itemId) != null)
            return normalised.equals("fill") || normalised.equals("inspect");
        return false;
    }

    public static boolean handlesBankItem(int itemId, String option) {
        return option != null && option.toLowerCase(Locale.ROOT).startsWith("empty")
                && Native950WoodcuttingTables.box(itemId) != null;
    }

    // ---------------------------------------------------------------- bird's nests

    /** One nest roll for a single chop attempt; drops next to the player when it succeeds. */
    public static boolean rollNest(Player player, Native950WoodcuttingTables.Family family) {
        if (player == null || family == null || !family.nests) return false;
        // Bird's nests, "Obtaining": sentinel outfits +5%/+7% and Brooch of the Gods +20% on the base chance.
        int percent = 100 + Native950WoodcuttingBoosts.nestPercent(player);
        if (ThreadLocalRandom.current().nextInt(NEST_DENOMINATOR * 100) >= percent) return false;
        if (Native950DivinationBuffs.divineEgg(player)) return true; // SKILLS11P2 divination: Argento's Kindness
        int sample = ThreadLocalRandom.current().nextInt(Integer.MAX_VALUE);
        int grove3 = Native950WoodcuttingSkills15.groveNest(player, sample); // SKILLS15 woodcutting: tier 3 Grove nest table
        return drop(player, grove3 > 0 ? grove3 : pickNestType(sample));
    }

    public static int pickNestType(int sample) {
        Native950WoodcuttingTables.Nest nest = Native950WoodcuttingTables.pick(Native950WoodcuttingTables.nestTypes(), sample);
        return nest == null ? -1 : nest.itemId;
    }

    /** The nest falls at the player's feet and is theirs for two minutes. */
    public static boolean drop(Player player, int nestId) {
        if (player == null || nestId < 0 || !Native950WoodcuttingAssets.pin("item",nestId)) return false;
        // SKILLS15 woodcutting: Template:Obtaining bird's nests - the line names where the nest went (Grove tier, porter, wood box).
        player.sendMessage(Native950WoodcuttingSkills15.deliverNest(player, nestId), true);
        return true;
    }

    /** The contents of one nest; the nest itself becomes a Bird's nest (empty). */
    public static Item[] contents(int nestId, int sample) {
        Item[] grove3 = Native950WoodcuttingSkills15.nestContents(nestId, sample); // SKILLS15 woodcutting: tier 3 Grove nests
        if (grove3 != null) return grove3;
        Native950WoodcuttingTables.Nest nest = Native950WoodcuttingTables.nest(nestId);
        if (nest == null) return null;
        if (nest.reward > 0) return new Item[]{new Item(nest.reward,1), new Item(5075,1)};
        List<Native950WoodcuttingTables.Nest> table = nestId == 5074
                ? Native950WoodcuttingTables.nestRings() : Native950WoodcuttingTables.nestSeeds();
        Native950WoodcuttingTables.Nest reward = Native950WoodcuttingTables.pick(table, sample);
        return reward == null ? null : new Item[]{new Item(reward.itemId,1), new Item(5075,1)};
    }

    private static boolean search(Player player, int slot, int nestId) {
        Item[] produced = contents(nestId, ThreadLocalRandom.current().nextInt(Integer.MAX_VALUE));
        if (produced == null) return false;
        if (!Native950Skilling.exchangeSlot(player, slot, nestId, 1, produced)) return false;
        player.sendMessage(Native950WoodcuttingSkills15.searchLine(nestId, produced), true); // SKILLS15 woodcutting: enchanted nest transcript line
        Native950WoodcuttingSkills15.searched(player, produced);
        return true;
    }

    // ---------------------------------------------------------------- wood boxes

    /**
     * Boxes take logs BELOW their own param 8836 ceiling, and any bird's nest. Param 8836 is the
     * next tier's Woodcutting level, not the highest storable one: the basic Wood box has 8836 = 10
     * yet Template:Wood box types stores only Logs and Achey tree logs in it (tree level 1), the oak
     * box (20) stops at oak (10), and the acadia box (60) holds exactly acadia 50, arctic pine 54
     * and eucalyptus 58 while the yew box (80) holds yew 70 and blisterwood 76 - a strict "<" is the
     * only reading that reproduces every row of that table.
     */
    public static boolean storable(Native950WoodcuttingTables.Box box, int itemId) {
        if (box == null) return false;
        if (Native950WoodcuttingTables.isNest(itemId) || itemId == 5075) return true;
        Native950WoodcuttingTables.Family family = Native950WoodcuttingTables.familyForLog(itemId);
        return family != null && family.level < box.maxTreeLevel && !Native950WoodcuttingSkills15.notBoxable(itemId);
    }

    public static int stored(Player player, int boxId, int itemId) {
        return Native950WoodcuttingBox.stored(player,boxId,itemId);
    }

    public static int storedTypes(Player player, int boxId) {
        return Native950WoodcuttingBox.types(player,boxId);
    }

    /** Moves every storable backpack item into the box, newest tier first, and reports the total. */
    public static boolean fill(Player player, int boxId) {
        return Native950WoodcuttingBox.fill(player,boxId);
    }

    public static boolean inspect(Player player, int boxId) {
        return Native950WoodcuttingBox.inspect(player,boxId);
    }

    /** Retail only lets a wood box be emptied at a bank or deposit box. */
    public static boolean empty(Player player, int boxId, boolean bankOpen) {
        return Native950WoodcuttingBox.empty(player,boxId,bankOpen,false);
    }

    static boolean empty(Player player,int boxId,boolean bankOpen,int slot) {
        return Native950WoodcuttingBox.empty(player,boxId,bankOpen,false,slot);
    }

    /** Backpack router entry point; returns false when this option is not ours after all. */
    public static boolean item(Player player, int slot, int itemId, String option) {
        if (player == null || option == null) return false;
        String normalised = option.toLowerCase(Locale.ROOT);
        if (Native950WoodcuttingTables.isNest(itemId)) {
            // SKILLS15 woodcutting: Transcript:Enchanted bird's nest "You don't have enough space in your inventory to do that."
            if (normalised.equals("search")) { if (!search(player, slot, itemId)) player.sendMessage("You don't have enough space in your inventory to do that."); return true; }
            if (normalised.equals("search-all")) {
                int searched = 0;
                for (int i = 0; i < Native950Containers.INVENTORY_SIZE; i++) {
                    Item item = player.getInventory().getItem(i);
                    if (item == null || item.getId() != itemId) continue;
                    if (!search(player, i, itemId)) { player.sendMessage("You don't have enough space in your inventory to do that."); return true; }
                    searched++;
                }
                if (searched > 0) player.sendMessage("You have run out of nests to search."); // SKILLS15 woodcutting: Transcript:Enchanted bird's nest
                return true;
            }
            return false;
        }
        if (itemId == Native950WoodcuttingSkills15Eternal.SHARPENING_STONE && normalised.equals("sharpen axe")) return Native950WoodcuttingSkills15Eternal.sharpen(player, slot); // SKILLS15 woodcutting
        if (Native950WoodcuttingTables.box(itemId) != null) {
            if (normalised.equals("fill")) return Native950WoodcuttingBox.fillFromItem(player,itemId,slot);
            if (normalised.equals("inspect")) return Native950WoodcuttingBox.inspect(player,itemId,slot);
        }
        return false;
    }

    // ---------------------------------------------------------------- persistence

    /** Shared stock snapshot; legacy per-box snapshots remain readable through the migration helper. */
    public static int[] snapshot(Player player) {
        return Native950WoodcuttingBox.snapshot(player);
    }

    /** Bounded validation of a saved snapshot; throws rather than restoring anything impossible. */
    public static int[] validateSnapshot(int[] values) {
        return Native950WoodcuttingBox.validate(values);
    }

    public static void restore(Player player, int[] values) {
        Native950WoodcuttingBox.restore(player,values);
    }
}
