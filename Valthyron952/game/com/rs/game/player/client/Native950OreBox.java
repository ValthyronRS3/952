package com.rs.game.player.client;

import com.rs.game.player.Player;
import com.rs.game.player.Skills;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Native ore boxes (RS3 wiki "Ore boxes"). One box is usable at a time, its contents are shared between every box the
 * player owns, explicit Fill stores ores, and stone spirits of the same or a higher tier may be stored alongside the ore.
 *
 * <p>Backing store: {@code Player.getOreBoxContents()} - the same map the original 910 {@code OreBox} uses, so a
 * character keeps one set of contents whichever path filled it. Saved bytes: see {@code Native950SkillProgress}.</p>
 */
public final class Native950OreBox {

    /** Bound for the saved block and for validation; 47 rows exist today. */
    public static final int MAX_ROWS = 64;
    public static final int MAX_AMOUNT = 150;

    private Native950OreBox() { }

    // ------------------------------------------------------------- routing

    public static boolean handles(int itemId, String option) {
        return option != null && Native950MiningData.box(itemId) != null
                && ("Fill".equalsIgnoreCase(option) || "Empty".equalsIgnoreCase(option)
                || "Inspect".equalsIgnoreCase(option) || "View metal bank".equalsIgnoreCase(option));
    }

    /** Backpack menu entry point; Fill and Inspect preserve the current gathering action. */
    public static void item(Player player, int slot, int itemId, String option) {
        Native950MiningData.OreBoxTier box = Native950MiningData.box(itemId);
        if (box == null || player == null || !player.isNative950()) return;
        if (player.getInventory().getItem(slot) == null || player.getInventory().getItem(slot).getId() != itemId) {
            player.sendMessage("The item in that slot has changed.");
            return;
        }
        if ("Fill".equalsIgnoreCase(option) && countBoxes(player) > 1) {
            player.sendMessage("I can't hold all these ore boxes!");
            return;
        }
        if ("Fill".equalsIgnoreCase(option)) { Native950OreBoxStorage.fill(player,slot,-1); return; }
        if ("Inspect".equalsIgnoreCase(option)) { inspect(player, box); return; }
        if ("Empty".equalsIgnoreCase(option)) { player.sendMessage("You can only empty your ore box into a bank, deposit box or metal bank."); return; }
        // No native metal bank surface exists in this port (see reports/mining.md, out-of-reach C3).
        player.sendMessage("Use the View metal bank option to inspect your stored metals.");
    }

    // ------------------------------------------------------------ mechanics

    /** The single ore box in the backpack, or null when the player has none or more than one. */
    public static Native950MiningData.OreBoxTier held(Player player) {
        if (player == null) return null;
        Native950MiningData.OreBoxTier found = null;
        int boxes = 0;
        for (com.rs.game.item.Item item : player.getInventory().getItems().getItems()) {
            if (item == null) continue;
            Native950MiningData.OreBoxTier box = Native950MiningData.box(item.getId());
            if (box == null) continue;
            boxes += item.getAmount();
            found = box;
        }
        return boxes == 1 ? found : null;
    }

    private static int countBoxes(Player player) {
        int count = 0;
        for (com.rs.game.item.Item item : player.getInventory().getItems().getItems())
            if (item != null && Native950MiningData.box(item.getId()) != null) count += item.getAmount();
        return count;
    }

    public static int stored(Player player, int itemId) {
        Integer amount = player.getOreBoxContents().get(itemId);
        return amount == null ? 0 : amount;
    }

    public static int capacity(Player player, Native950MiningData.OreBoxTier box, Native950MiningData.OreBoxItem item) {
        if (box == null || item == null || item.tier > box.tier) return 0;
        // Wiki "Ore boxes": +20 "as the player reaches certain level milestones" - the level reached
        // may be temporarily boosted (Template:Ore box mechanics).
        int capacity=item.capacity(player.getSkills().getLevel(Skills.MINING));
        if(!item.spirit&&!item.fixedCapacity&&Native950AchievementEvents.oresome(player))capacity+=20;
        if(!item.spirit&&!item.fixedCapacity)capacity+=Native950AchievementResourceBoxes.oreBonus(player);
        return capacity;
    }

    public static int freeCapacity(Player player, Native950MiningData.OreBoxTier box, int itemId) {
        Native950MiningData.OreBoxItem item = Native950MiningData.boxItem(itemId);
        return item == null ? 0 : Math.max(0, capacity(player, box, item) - stored(player, itemId));
    }

    /** Compatibility storage helper. Native Mining deliberately leaves mined ore in the backpack. */
    public static int autofill(Player player, int itemId, int amount) {
        Native950MiningData.OreBoxTier box = held(player);
        if (box == null || amount < 1) return 0;
        int room = freeCapacity(player, box, itemId);
        int stored = Math.min(amount, room);
        if (stored <= 0) return 0;
        put(player, itemId, stored);
        return stored;
    }

    /** Rollback for an autofill whose backpack remainder could not be delivered. */
    public static void unstore(Player player, int itemId, int amount) {
        if (amount > 0) put(player, itemId, -amount);
    }

    /** Largest number of units the backpack can still receive (unstackable ore fills one slot each). */
    public static int backpackRoom(Player player, int itemId, int wanted) {
        return largestThatFits(player, itemId, Math.max(0, wanted));
    }

    /** Stone spirits are spent from the backpack stack first, then from the ore box stack. */
    public static int consumeSpirits(Player player, int spiritItem, int amount) {
        if (spiritItem < 0 || amount < 1) return 0;
        int carried=player.getInventory().getNumberOf(spiritItem);
        if(carried>0){int take=Math.min(amount,carried);return Native950Skilling.consumeItem(player,spiritItem,take)?take:0;}
        int fromBox=held(player)==null?0:Math.min(amount,stored(player,spiritItem));
        return fromBox>0&&Native950OreBoxStorage.consume(player,spiritItem,fromBox)?fromBox:0;
    }

    /** A carried stack takes priority and is never topped up from the box for the same ore batch. */
    public static int availableSpirits(Player player,int spiritItem){
        if(player==null||spiritItem<0)return 0;int carried=player.getInventory().getNumberOf(spiritItem);
        return carried>0?carried:held(player)==null?0:stored(player,spiritItem);
    }

    private static void put(Player player, int itemId, int delta) {
        Map<Integer, Integer> contents = player.getOreBoxContents();
        long total = (long)stored(player, itemId) + delta;
        int cap=maximumSavedAmount(itemId);
        if(total<0||total>cap)throw new IllegalStateException("Ore box transfer exceeds capacity for "+itemId);
        if (total == 0) contents.remove(itemId);
        else contents.put(itemId, (int)total);
    }

    // ------------------------------------------------------------- options

    /** Binary search for the largest unit count the backpack can still receive (unstackable ore fills slots). */
    private static int largestThatFits(Player player, int itemId, int wanted) {
        int low = 0, high = wanted;
        while (low < high) {
            int middle = (low + high + 1) >>> 1;
            if (Native950Skilling.hasSpace(player, itemId, middle)) low = middle; else high = middle - 1;
        }
        return low;
    }

    private static void inspect(Player player, Native950MiningData.OreBoxTier box) {
        String prefix=box.name+": ";StringBuilder message=new StringBuilder(prefix);boolean any=false;
        for(Native950MiningData.OreBoxItem item:Native950MiningData.boxItems()){
            int amount=stored(player,item.itemId);if(amount<=0)continue;
            String entry=Native950Mining.itemName(item.itemId)+" "+amount;
            if(!item.spirit&&item.tier<=box.tier)entry+="/"+capacity(player,box,item);
            // Wiki's2020 Inspect fix: keep every complete entry inside a conservative chat-line bound.
            if(message.length()+entry.length()+2>240&&message.length()>prefix.length()){
                player.sendMessage(message.toString());message=new StringBuilder(prefix);
            }
            if(message.length()>prefix.length())message.append(", ");message.append(entry);any=true;
        }
        player.sendMessage(any?message.toString():"Your "+box.name.toLowerCase(Locale.ROOT)+" is empty.");
    }

    // --------------------------------------------------------- persistence

    /** Saved as (itemId, amount) pairs, ore-box rows only, ordered by item id. */
    public static int[] snapshot(Player player) {
        if (player == null) return new int[0];
        List<int[]> rows = new ArrayList<int[]>();
        for (Native950MiningData.OreBoxItem item : Native950MiningData.boxItems()) {
            int amount = stored(player, item.itemId);
            if (amount > 0) rows.add(new int[]{item.itemId, amount});
        }
        int[] out = new int[Math.min(rows.size(), MAX_ROWS) * 2];
        for (int i = 0; i * 2 < out.length; i++) { out[i * 2] = rows.get(i)[0]; out[i * 2 + 1] = rows.get(i)[1]; }
        return validateSnapshot(out);
    }

    static int maximumSavedAmount(int itemId) {
        Native950MiningData.OreBoxItem item=Native950MiningData.boxItem(itemId);
        return item!=null&&item.spirit?Integer.MAX_VALUE:MAX_AMOUNT;
    }

    /** Known rows only: ore1..150, spirit1..Integer.MAX_VALUE, no duplicates. */
    public static int[] validateSnapshot(int[] values) {
        if (values == null) return new int[0];
        if ((values.length & 1) != 0 || values.length > MAX_ROWS * 2)
            throw new IllegalArgumentException("Invalid ore box snapshot length");
        java.util.Set<Integer> seen = new java.util.HashSet<Integer>();
        for (int i = 0; i < values.length; i += 2) {
            if (Native950MiningData.boxItem(values[i]) == null || !seen.add(values[i]))
                throw new IllegalArgumentException("Invalid saved ore box item " + values[i]);
            if (values[i + 1] < 1 || values[i + 1] > maximumSavedAmount(values[i]))
                throw new IllegalArgumentException("Invalid saved ore box amount " + values[i + 1]);
        }
        return values.clone();
    }

    public static void restore(Player player, int[] values) {
        int[] copy = validateSnapshot(values);
        Map<Integer, Integer> contents = player.getOreBoxContents();
        contents.clear();
        for (int i = 0; i < copy.length; i += 2) contents.put(copy[i], copy[i + 1]);
    }
}
