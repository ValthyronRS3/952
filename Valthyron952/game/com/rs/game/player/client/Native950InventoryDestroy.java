package com.rs.game.player.client;

import com.rs.cache.loaders.ItemDefinitions;
import com.rs.game.item.Item;
import com.rs.game.player.Player;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * The backpack Destroy option: the untradeable counterpart of {@link Native950InventoryDrop}.
 *
 * <p>Retail (RS3 wiki, <i>Destroy (option)</i>) removes the item permanently and never puts it on
 * the ground, so this class must never share a code path with the drop transaction. Nothing here
 * constructs a {@code FloorItem} or touches a region's ground list; the only mutation is the
 * container removal performed through {@link Native950Containers}' exact-slot seam.
 *
 * <p>Every destruction is confirmed first. {@link #offer} runs at click time and produces the
 * plan the confirmation box renders; {@link #destroy} runs when the player answers Yes or All
 * and re-validates the whole request against the backpack as it is at that instant, so a slot
 * that changed, was refilled, or never held the claimed item destroys nothing.
 *
 * <p>Quantities follow the cache's own confirmation layout (group 1183): "Yes" removes a single
 * item, "All" removes every one the player is carrying, and the "All" button is authored hidden
 * so it appears only when more than one is held.
 */
public final class Native950InventoryDestroy {

    /** The cache backpack caption this class answers. "Discard" is a different, area-owned action. */
    public static final String OPTION = "Destroy";

    /**
     * The fixed confirmation question. A full-cache scan finds this sentence nowhere in the 950
     * cache (only interface 398's "destroy this object?" and the per-item item-definition
     * warnings), so the question is supplied here exactly as the 910 engine supplied it, and the
     * cache's per-item line is appended to it.
     */
    public static final String QUESTION = "Are you sure you want to destroy this item?";

    /** Item definition param holding the per-item destroy warning (6,764 items in the 950 cache). */
    public static final int WARNING_PARAM = 5417;

    private Native950InventoryDestroy() { }

    /** A validated, not yet executed destruction. The item identity is captured, not just its ID. */
    public static final class Plan {
        public final int slot;
        public final int itemId;
        public final String name;
        public final String message;
        /** Total of this item the backpack held when the box opened; drives the "All" button only. */
        public final int held;
        public final boolean offersAll;
        final Item source;
        final Item sourceState;

        Plan(int slot, int itemId, String name, String message, int held, boolean offersAll, Item source) {
            this.slot = slot; this.itemId = itemId; this.name = name; this.message = message;
            this.held = held; this.offersAll = offersAll; this.source = source;
            this.sourceState = (Native950RunePouches.pouch(itemId)||Native950GraceOfTheElves.necklace(itemId)) ? Native950ItemState.copy(source) : null;
        }
    }

    /** Either a plan to confirm or the reason the click was refused; never both. */
    public static final class Offer {
        public final Plan plan;
        public final String reason;
        private Offer(Plan plan, String reason) { this.plan = plan; this.reason = reason; }
        static Offer refused(String reason) { return new Offer(null, reason); }
    }

    /** The committed result. {@code destroyed} counts items removed, and is 0 for every refusal. */
    public static final class Result {
        public final int destroyed;
        public final String reason;
        private Result(int destroyed, String reason) { this.destroyed = destroyed; this.reason = reason; }
        static Result refused(String reason) { return new Result(0, reason); }
    }

    /**
     * Click-time validation. The returned plan is inert: it changes nothing and is only safe to
     * execute through {@link #destroy}, which repeats every check below.
     */
    public static Offer offer(Player player, Native950Containers containers, int slot, int expectedId, String clickedOption) {
        return offer(player, containers, slot, expectedId, clickedOption, warning(expectedId));
    }

    /** Test seam: the cache warning lookup is the only part a unit test cannot open the cache for. */
    static Offer offer(Player player, Native950Containers containers, int slot, int expectedId,
                       String clickedOption, String warning) {
        String refusal = unavailable(player, containers);
        if (refusal != null) return Offer.refused(refusal);
        if(Native950InventionTutorial.protectedItem(player,expectedId))return Offer.refused("Keep this item until you complete Doc's Invention tutorial.");
        if (!OPTION.equalsIgnoreCase(clickedOption)) return Offer.refused("That item does not have a Destroy option.");
        if (slot < 0 || slot >= Native950Containers.INVENTORY_SIZE)
            return Offer.refused("That backpack slot is not available.");
        Item source = player.getInventory().items.get(slot);
        if (source == null || source.getId() != expectedId) return Offer.refused("The item in that slot has changed.");
        if (Native950InventionGizmoBag.isBag(expectedId) && Native950InventionGizmoBag.stored(player)>0) return Offer.refused("Empty your gizmo bag before destroying it.");
        if (expectedId == Native950CraftingPerks.MEASURE && Native950CraftingMeasure.hasStored(player)) return Offer.refused("Empty the gems from your artificer's measure before destroying it.");
        if (expectedId == Native950HerbloreBag.ITEM && Native950HerbloreBag.hasStored(player)) return Offer.refused("Empty your herb bag before destroying it.");
        if (Native950CraftingGemBags.bag(expectedId) && Native950CraftingGemBags.hasStored(player,expectedId)) return Offer.refused("Empty the gems from your gem bag before destroying it.");
        Native950ItemCatalog.Entry type = containers.itemType(expectedId);
        if (type == null) return Offer.refused("Destroying that item is not available yet.");
        if (!carriesDestroy(type)) return Offer.refused("That item does not have a Destroy option.");
        if (!ordinary(type, source)) return Offer.refused("Destroying that item's special state is not supported yet.");
        // Count what the box may offer to destroy. Any special-state copy elsewhere in the backpack
        // removes the "All" button rather than silently skipping that copy, which is the same rule
        // the 25 January 2016 patch note describes for items with stored state.
        int held = 0;
        boolean allOffered = true;
        for (int index = 0; index < Native950Containers.INVENTORY_SIZE; index++) {
            Item other = player.getInventory().items.get(index);
            if (other == null || other.getId() != expectedId) continue;
            if (!ordinary(type, other)) { allOffered = false; continue; }
            held += other.getAmount();
        }
        if (held < 1) return Offer.refused("The item in that slot has changed.");
        return new Offer(new Plan(slot, expectedId, type.name, message(QUESTION, warning),
                held, allOffered && held > 1 && !Native950RunePouches.pouch(expectedId) && !Native950GraceOfTheElves.necklace(expectedId), source), null);
    }

    /**
     * Commit the confirmed destruction. Re-validates the player, the slot, the exact item identity
     * and every copy involved; a single failure leaves the backpack byte-for-byte unchanged.
     *
     * @param all {@code false} destroys one item, {@code true} destroys every one carried.
     */
    public static Result destroy(Player player, Native950Containers containers, Plan plan, boolean all) {
        if (plan == null) return Result.refused("There is nothing to destroy.");
        if(Native950InventionTutorial.protectedItem(player,plan.itemId))return Result.refused("Keep this item until you complete Doc's Invention tutorial.");
        String refusal = unavailable(player, containers);
        if (refusal != null) return Result.refused(refusal);
        if (plan.slot < 0 || plan.slot >= Native950Containers.INVENTORY_SIZE)
            return Result.refused("That backpack slot is not available.");
        if (Native950InventionGizmoBag.isBag(plan.itemId) && Native950InventionGizmoBag.stored(player)>0) return Result.refused("Empty your gizmo bag before destroying it.");
        if (plan.itemId == Native950CraftingPerks.MEASURE && Native950CraftingMeasure.hasStored(player)) return Result.refused("Empty the gems from your artificer's measure before destroying it.");
        if (plan.itemId == Native950HerbloreBag.ITEM && Native950HerbloreBag.hasStored(player)) return Result.refused("Empty your herb bag before destroying it.");
        if (Native950CraftingGemBags.bag(plan.itemId) && Native950CraftingGemBags.hasStored(player,plan.itemId)) return Result.refused("Empty the gems from your gem bag before destroying it.");
        Native950ItemCatalog.Entry type = containers.itemType(plan.itemId);
        if (type == null || !carriesDestroy(type)) return Result.refused("Destroying that item is not available yet.");
        // The anchor slot must still hold the very item the box was opened for. A slot that was
        // emptied, swapped, or refilled with another copy of the same ID destroys nothing.
        Item anchor = player.getInventory().items.get(plan.slot);
        if (anchor != plan.source || anchor.getId() != plan.itemId || !ordinary(type, anchor)
                || (Native950RunePouches.pouch(plan.itemId)||Native950GraceOfTheElves.necklace(plan.itemId)) && !Native950ItemState.same(anchor,plan.sourceState))
            return Result.refused("The item in that slot has changed.");
        if (all && !plan.offersAll) return Result.refused("You are not carrying more than one of those.");
        if(Native950SafecrackingGuild.bagId(plan.itemId)){int removed=Native950SafecrackingGuild.destroy(player,plan.slot,anchor,all);return removed>0?new Result(removed,null):Result.refused("That loot bag cannot be destroyed right now.");}
        if(Native950RunecraftingPouchTxn.massive(plan.itemId)){int removed=Native950RunecraftingPouchTxn.destroy(player,plan.slot,anchor,all);return removed>0?new Result(removed,null):Result.refused("That pouch cannot be destroyed right now.");}

        if(Native950GraceOfTheElves.necklace(plan.itemId)) {
            Native950Containers.EquipmentChange change=containers.prepareStateCheck();change.nextInventory[plan.slot]=null;
            Native950FeatureState state=Native950FeatureState.stored(player);
            return Native950GraceOfTheElves.commit(player,change,state,state,new Item[]{new Item(plan.itemId)},new Item[0],()->true,()->{})?new Result(1,null):Result.refused("The necklace cannot be destroyed right now.");
        }
        if (Native950RunePouches.filledState(anchor)) {
            Native950Containers.EquipmentChange change=containers.prepareStateCheck();
            change.nextInventory[plan.slot]=null;
            if (!Native950RunePouches.commit(player,change,new Item[]{new Item(plan.itemId)},new Item[0]))
                return Result.refused("The item cannot be destroyed right now.");
            return new Result(1,null);
        }
        List<Integer> slots = new ArrayList<Integer>();
        List<Item> items = new ArrayList<Item>();
        int total = 0;
        if (all) {
            for (int index = 0; index < Native950Containers.INVENTORY_SIZE; index++) {
                Item other = player.getInventory().items.get(index);
                if (other == null || other.getId() != plan.itemId) continue;
                // Destroy All is all-or-nothing: a copy this transaction cannot prove ordinary
                // aborts the whole request instead of being quietly left behind.
                if (!ordinary(type, other)) return Result.refused("Destroying that item's special state is not supported yet.");
                slots.add(index); items.add(other); total += other.getAmount();
            }
        } else {
            slots.add(plan.slot); items.add(anchor);
            total = 1;
        }
        if (total < 1 || slots.isEmpty()) return Result.refused("The item in that slot has changed.");
        // The original controller veto for removing a backpack item. Destroying is a deletion,
        // never a drop, so canDropItem is deliberately not consulted here.
        if (!player.getControlerManager().canDeleteInventoryItem(plan.itemId, total))
            return Result.refused("You cannot destroy that item here.");
        // r6 systemsui: a clue item's saved Treasure Trail must follow its destruction (the Clues owner no longer
        // answers Destroy with its own menu). An unreadable trail refuses before anything is removed.
        boolean clue = Native950Clues.tracksDestroy(plan.itemId);
        boolean medium = !clue && Native950MediumClues.tracksDestroy(plan.itemId);
        boolean hard = !clue && !medium && Native950HardClues.tracksDestroy(plan.itemId);
        boolean elite = !clue && !medium && !hard && Native950EliteClues.tracksDestroy(plan.itemId);
        boolean master = !clue && !medium && !hard && !elite && Native950MasterClues.tracksDestroy(plan.itemId);
        if (clue && !Native950Clues.destroyReadable(player)) return Result.refused("Your saved easy trail is unavailable.");
        if (medium && !Native950MediumClues.destroyReadable(player)) return Result.refused("Your saved medium trail is unavailable.");
        if (hard && !Native950HardClues.destroyReadable(player)) return Result.refused("Your saved hard trail is unavailable.");
        if (elite && !Native950EliteClues.destroyReadable(player)) return Result.refused("Your saved elite trail is unavailable.");
        if (master && !Native950MasterClues.destroyReadable(player)) return Result.refused("Your saved master trail is unavailable.");

        // Owner-thread-only transaction. Each removal goes through the exact-slot seam, which
        // re-checks identity, quantity and ordinary state one last time; any failure restores
        // every slot already taken, in reverse order, before refusing.
        int removed = 0;
        for (int i = 0; i < slots.size(); i++) {
            int index = slots.get(i);
            Item item = items.get(i);
            int amount = item.getAmount();
            boolean partial = !all && type.stackable && amount > 1;
            if (!containers.removeInventorySlot(index, item, plan.itemId, amount)) {
                rollback(containers, slots, items, i);
                return Result.refused("The item in that slot has changed.");
            }
            if (partial) {
                // Yes on a stack removes a single item. The remainder is written back into the
                // same slot inside this transaction, so the backpack is never short by the stack.
                containers.restoreInventorySlot(index, new Item(plan.itemId, amount - 1));
                removed += 1;
            } else {
                removed += amount;
            }
        }
        // Same owner-thread transaction: if the trail cannot follow, every slot goes back.
        if (clue && !Native950Clues.afterDestroyed(player, plan.itemId, removed)
                || medium && !Native950MediumClues.afterDestroyed(player, plan.itemId, removed)
                || hard && !Native950HardClues.afterDestroyed(player, plan.itemId, removed)
                || elite && !Native950EliteClues.afterDestroyed(player, plan.itemId, removed)
                || master && !Native950MasterClues.afterDestroyed(player, plan.itemId, removed)) {
            // Also undoes a stack's written-back remainder (reward caskets share one stack).
            for (int i = slots.size() - 1; i >= 0; i--) {
                int index = slots.get(i);
                Item now = player.getInventory().items.get(index);
                if (now != null) containers.removeInventorySlot(index, now, plan.itemId, now.getAmount());
                containers.restoreInventorySlot(index, items.get(i));
            }
            return Result.refused(master ? "Your saved master trail is unavailable." : elite ? "Your saved elite trail is unavailable." : hard ? "Your saved hard trail is unavailable." : medium ? "Your saved medium trail is unavailable." : "Your saved easy trail is unavailable.");
        }
        Native950FarmingNatureAmulet.destroyed(player,plan.itemId);
        return new Result(removed, null);
    }

    private static void rollback(Native950Containers containers, List<Integer> slots, List<Item> items, int done) {
        for (int i = done - 1; i >= 0; i--) containers.restoreInventorySlot(slots.get(i), items.get(i));
    }

    /** Shared availability gate, identical in spirit to the Drop transaction's. */
    private static String unavailable(Player player, Native950Containers containers) {
        if (player == null || !player.isNative950() || containers == null || !containers.ownsInventory(player))
            return "That backpack is not available.";
        if (!player.isActive() || player.hasFinished() || player.isDead() || player.isLocked()
                || player.isNative950ForceMovementActive() || player.getNextWorldTile() != null
                || Boolean.TRUE.equals(player.getTemporaryAttributtes().get("teleporting")))
            return "You cannot destroy items right now.";
        return null;
    }

    static boolean carriesDestroy(Native950ItemCatalog.Entry type) {
        for (int option = 1; option <= 5; option++) if (OPTION.equalsIgnoreCase(type.option(option))) return true;
        return false;
    }

    /** No charges, item attributes or Invention data: exactly what the containers seam will accept. */
    private static boolean ordinary(Native950ItemCatalog.Entry type, Item item) {
        if(item!=null&&Native950GraceOfTheElves.necklace(item.getId()))return Native950GraceOfTheElves.charges(item)>=0;
        if(Native950RunePouches.filledState(item))return Native950RunePouches.row(item.getId())[2]==2;
        if(item!=null&&Native950SafecrackingGuild.bagId(item.getId()))return Native950SafecrackingGuild.usableBag(item);
        if(item!=null&&Native950RunecraftingPouchTxn.massive(item.getId()))return Native950RunecraftingPouchTxn.charges(item)>=0;
        return item != null && item.getAmount() >= 1 && item.getCharges() == 0 && item.getAttributes() == null
                && item.getInventionData() == null && (type.stackable || item.getAmount() == 1);
    }

    /** The per-item warning stored in the 950 item definition, or null when the item has none. */
    public static String warning(int itemId) {
        try {
            ItemDefinitions definition = Native950CacheItems.definition(itemId);
            if (definition == null || definition.clientScriptData == null) return null;
            Object value = definition.clientScriptData.get(WARNING_PARAM);
            return value instanceof String && !((String) value).isEmpty() ? (String) value : null;
        } catch (RuntimeException unreadable) { return null; }
    }

    /**
     * Compose what the box reads. Most of the cache's 6,764 warnings are a detail sentence that
     * follows the question ("This item cannot be reclaimed if destroyed."), but 1,275 of them are
     * authored as a complete sentence that already opens with the question; those are used as
     * written so the player never sees the question twice.
     */
    static String message(String question, String warning) {
        if (warning == null || warning.isEmpty()) return question;
        return warning.toLowerCase(Locale.ROOT).startsWith("are you sure") ? warning : question + " " + warning;
    }
}

