package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.item.Item;
import com.rs.game.player.Player;

import java.io.InputStream;
import java.security.MessageDigest;
import java.util.Locale;
import java.util.Properties;

/**
 * The backpack money-pouch options on coins: cache option 1 "Add to pouch" and cache option 2
 * "Add X to pouch".
 *
 * <p><b>Retail behaviour</b> (RS3 wiki, <i>Money pouch</i> and <i>Coins</i>). The pouch is a
 * coins-only store that behaves as an extra inventory slot; "Add to pouch" moves the clicked stack
 * into it and "Add X to pouch" asks for a quantity first. The pouch holds at most
 * 2,147,483,649,147,483,647 coins, and "if the maximum storage for the pouch has been reached, any
 * additional coins will be placed in the player's inventory" - so reaching the ceiling is a partial
 * move, never a refusal that eats coins. The wiki's <i>Coins</i> infobox is the authority for the
 * two option captions and for the item ids: 995 (base coins, "Add to pouch, Add X to pouch") and
 * 54830 (the 1B coin introduced by the 12 June 2023 Max Cash Update, "Add to pouch" only).
 *
 * <p><b>What this port can hold (COINS64).</b> The pouch total is a {@code long}
 * ({@code Player.getMoneyPouchValue()}), bounded by {@link #LIMIT} = {@link Native950Coins#MAX} =
 * 2,147,483,649,147,483,647, the wiki's post-2023 maximum. Backpack stacks stay int, so a withdrawal
 * moves at most 2,147,483,647 at a time. Item 54830 (the 1B coin) is accepted by its own cache option
 * "Add to pouch" at 1,000,000,000 coins apiece. The client is told the total as the two stacks it
 * sums itself (container 623: 995 units + 54830 billions, see {@link Native950MoneyPouchUi#counterPacket}).
 *
 * <p><b>Accounting.</b> {@code Player.money} is the single source of truth for the pouch, exactly
 * as {@code Native950Interactions.redirectPouchCoins} treats it (that method exists for the
 * opposite direction: the 910 {@code Bank.withdrawItem} pouches withdrawn coins, and the verified
 * 947/950 open recipe promises them to the backpack, so it moves them back and restores the pouch
 * total). Coins leave the backpack through the shared atomic transaction
 * {@link Native950Skilling#exchangeSlot} and the pouch is credited only once that has committed, so
 * a refused exchange leaves both sides untouched and no path can duplicate or lose a coin.
 */
public final class Native950MoneyPouch {

    /** Base coins. The only item this port adds to the pouch. */
    public static final int COINS = 995;
    /** Retail's 1B coin (wiki <i>Coins</i>, id2): "Add to pouch" credits 1,000,000,000 coins apiece. */
    public static final int BILLION_COIN = Native950Coins.BILLION_COIN;

    /** Cache option 1 on item 995. */
    public static final String ADD_OPTION = "Add to pouch";
    /** Cache option 2 on item 995. */
    public static final String ADD_X_OPTION = "Add X to pouch";

    /**
     * The pouch ceiling: retail's since 12 June 2023, 2,147,483,649,147,483,647 ({@link #RETAIL_LIMIT}).
     * COINS64: was Integer.MAX_VALUE while {@code Player.money} was an int.
     */
    public static final long LIMIT = Native950Coins.MAX;
    /** Retail's documented maximum, kept for the report and the refusal message. */
    public static final String RETAIL_LIMIT = Native950Coins.MAX_TEXT;

    static final String PINS = "/native950/money-pouch-950.properties";

    /** Adding to the pouch produces nothing in the backpack; the coins become pouch total. */
    private static final Item[] NOTHING = new Item[0];

    private static final Properties PROPERTIES = new Properties();
    private static Object verifiedStore;

    private Native950MoneyPouch() { }

    /** True for the caption cache option 1 carries on coins. */
    public static boolean isAddOption(String option) { return ADD_OPTION.equalsIgnoreCase(option); }

    /** True for the caption cache option 2 carries on coins. */
    public static boolean isAddXOption(String option) { return ADD_X_OPTION.equalsIgnoreCase(option); }

    /** True for either money-pouch caption, whatever item carries it. */
    public static boolean handles(String option) { return isAddOption(option) || isAddXOption(option); }

    /** The pouch total, clamped into 0..LIMIT so a corrupted field cannot make room negative. */
    public static long total(Player player) {
        if (player == null) return 0;
        return Native950Coins.clamp(player.getMoneyPouchValue());
    }

    /** Coins the pouch can still accept, 0 when it is full. Never negative, never overflows. */
    public static long room(Player player) {
        return Native950Coins.room(total(player));
    }

    /** Coins one item of {@code itemId} is worth in the pouch: 1 for base coins, 1e9 for the 1B coin, else 0. */
    public static long unit(int itemId) {
        return itemId == COINS ? 1L : itemId == BILLION_COIN ? Native950Coins.BILLION : 0L;
    }

    /** How many items of {@code itemId} the pouch can still take (an int, since a backpack stack is an int). */
    public static int roomFor(Player player, int itemId) {
        long unit = unit(itemId);
        return unit <= 0 ? 0 : (int) Math.min(Integer.MAX_VALUE, room(player) / unit);
    }

    /** A validated, not yet executed transfer. The clicked item identity is captured, not just its id. */
    public static final class Plan {
        public final int slot;
        public final int itemId;
        /** Items in the clicked slot when the option was clicked; the "Add to pouch" amount. */
        public final int held;
        /** Room in the pouch, in items of this kind, when the option was clicked; re-read at commit time. */
        public final int room;
        final Item source;

        Plan(int slot, int itemId, int held, int room, Item source) {
            this.slot = slot; this.itemId = itemId; this.held = held; this.room = room; this.source = source;
        }
    }

    /** Either a plan to execute or the reason the click was refused; never both. */
    public static final class Offer {
        public final Plan plan;
        public final String reason;
        private Offer(Plan plan, String reason) { this.plan = plan; this.reason = reason; }
        static Offer refused(String reason) { return new Offer(null, reason); }
    }

    /**
     * The committed result, in COINS (a 1B coin counts 1,000,000,000). {@code moved} is 0 for every refusal;
     * {@code left} is what stayed behind (in the backpack for an add, in the pouch for a withdrawal).
     */
    public static final class Result {
        public final long moved;
        public final long left;
        public final String reason;
        private Result(long moved, long left, String reason) { this.moved = moved; this.left = left; this.reason = reason; }
        static Result refused(String reason) { return new Result(0, 0, reason); }
    }

    /**
     * Click-time validation for either option. The returned plan is inert: nothing moves until
     * {@link #add} runs, and {@link #add} repeats every check below against the backpack as it is
     * at that instant.
     */
    public static Offer offer(Player player, Native950Containers containers, int slot, int expectedId,
                              String clickedOption) {
        String refusal = unavailable(player, containers);
        if (refusal != null) return Offer.refused(refusal);
        if (!handles(clickedOption)) return Offer.refused("That item does not have a money-pouch option.");
        if (expectedId != COINS && expectedId != BILLION_COIN) return Offer.refused("Only coins can go in your money pouch.");
        if (slot < 0 || slot >= Native950Containers.INVENTORY_SIZE)
            return Offer.refused("That backpack slot is not available.");
        Item source = player.getInventory().items.get(slot);
        if (source == null || source.getId() != expectedId) return Offer.refused("The item in that slot has changed.");
        Native950ItemCatalog.Entry type = containers.itemType(expectedId);
        // The caption must be the one this cache authors at the option the player actually clicked,
        // so a renamed or reordered coin definition refuses instead of moving a stack by name alone.
        if (type == null || !type.stackable || !carriesOption(type, clickedOption))
            return Offer.refused("Adding that item to your money pouch is not available yet.");
        if (!ordinary(source)) return Offer.refused("Those coins carry state the money pouch cannot hold.");
        if (!player.getControlerManager().processMoneyPouch())
            return Offer.refused("You cannot add coins to your money pouch here.");
        int room = roomFor(player, expectedId);
        if (room <= 0) return Offer.refused("Your money pouch is full.");
        return new Offer(new Plan(slot, expectedId, source.getAmount(), room, source), null);
    }

    /**
     * Commit the transfer. Re-validates the player, the slot, the exact item identity and the pouch
     * ceiling; moves {@code min(requested, the stack, the room left)} coins, and leaves the rest of
     * the stack in the backpack exactly as retail does at the ceiling. A single failure leaves the
     * backpack and the pouch byte-for-byte unchanged.
     *
     * @param requested how many items the player asked for; the whole stack for option 1.
     */
    public static Result add(Player player, Native950Containers containers, Plan plan, long requested) {
        if (plan == null) return Result.refused("There is nothing to add to your money pouch.");
        if (requested < 1) return Result.refused("You must add at least one coin.");
        String refusal = unavailable(player, containers);
        if (refusal != null) return Result.refused(refusal);
        long unit = unit(plan.itemId);
        if (unit <= 0) return Result.refused("Only coins can go in your money pouch.");
        if (plan.slot < 0 || plan.slot >= Native950Containers.INVENTORY_SIZE)
            return Result.refused("That backpack slot is not available.");
        Native950ItemCatalog.Entry type = containers.itemType(plan.itemId);
        if (type == null || !type.stackable || !carriesOption(type, ADD_OPTION))
            return Result.refused("Adding that item to your money pouch is not available yet.");
        // The anchor slot must still hold the very stack the option was clicked on. A slot that was
        // emptied, swapped, or refilled with another equal stack moves nothing.
        Item anchor = player.getInventory().items.get(plan.slot);
        if (anchor != plan.source || anchor.getId() != plan.itemId || !ordinary(anchor))
            return Result.refused("The item in that slot has changed.");
        if (!player.getControlerManager().processMoneyPouch())
            return Result.refused("You cannot add coins to your money pouch here.");
        long before = total(player);
        int room = roomFor(player, plan.itemId);
        if (room <= 0) return Result.refused("Your money pouch is full.");
        int available = anchor.getAmount();
        int moved = (int) Math.min(Math.min(requested, available), room);
        if (moved < 1) return Result.refused("The item in that slot has changed.");
        // The shared atomic exchange: it re-checks the slot, the identity, the quantity, the
        // ordinary-resource rule and the controller's delete veto, and either removes exactly
        // `moved` coins or changes nothing at all.
        if (!Native950Skilling.exchangeSlot(player, plan.slot, plan.itemId, moved, NOTHING))
            return Result.refused("Those coins could not leave your backpack.");
        // Credit only after the removal has committed, so no path can create or destroy coins.
        // moved <= room / unit, so before + moved * unit <= LIMIT: this cannot overflow.
        player.setMoneyPouchValue(before + moved * unit);
        return new Result(moved * unit, (available - moved) * unit, null);
    }

    /**
     * Coins the backpack can still take, in long arithmetic so it can never overflow.
     *
     * <p>Coins are stackable, so the room is the headroom of an existing 995 stack, or the whole
     * int range when there is an empty slot, or zero when the backpack is full and holds no coins.
     */
    public static int backpackRoom(Player player, Native950Containers containers) {
        if (player == null || containers == null || !containers.ownsInventory(player)) return 0;
        Native950Containers.Snapshot inventory = containers.inventorySnapshot();
        for (int slot = 0; slot < inventory.ids.length; slot++) {
            if (inventory.ids[slot] != COINS) continue;
            long room = (long) Integer.MAX_VALUE - inventory.amounts[slot];
            return room <= 0 ? 0 : (int) room;
        }
        for (int slot = 0; slot < inventory.ids.length; slot++) if (inventory.ids[slot] < 0) return Integer.MAX_VALUE;
        return 0;
    }

    /**
     * Take coins back out of the pouch, the wiki's "Withdraw money pouch".
     *
     * <p>Moves {@code min(requested, the pouch total, the room in the backpack)}. A backpack that
     * cannot take the whole amount is a <b>partial</b> move with the remainder left in the pouch and
     * a message saying so - never a silent loss, and never a refusal that strands the coins. The
     * coins are added to the backpack first, through the shared atomic
     * {@link Native950Skilling#giveItem} (which consults the controller's {@code canAddInventoryItem}
     * and either adds exactly {@code moved} or nothing), and the pouch is debited only once that has
     * committed. There is no path that can create or destroy a coin, and no {@code items.set} here.
     *
     * @param requested how many coins the player asked for; more than the pouch holds means "all that fits".
     */
    public static Result withdraw(Player player, Native950Containers containers, long requested) {
        if (requested < 1) return Result.refused("You must withdraw at least one coin.");
        String refusal = unavailable(player, containers);
        if (refusal != null) return Result.refused(refusal);
        Native950ItemCatalog.Entry type = containers.itemType(COINS);
        if (type == null || !type.stackable)
            return Result.refused("Taking coins out of your money pouch is not available yet.");
        if (!player.getControlerManager().processMoneyPouch())
            return Result.refused("You cannot use your money pouch here.");
        long before = total(player);
        if (before <= 0) return Result.refused("Your money pouch is empty.");
        int room = backpackRoom(player, containers);
        if (room <= 0) return Result.refused("Your backpack is too full to take any coins out of your money pouch.");
        // A backpack stack is an int (wiki Coins: "The maximum amount that can be held in the inventory or bank
        // remain unchanged"), so one withdrawal moves at most 2,147,483,647 however large the pouch is.
        int moved = (int) Math.min(Math.min(requested, before), room);
        if (moved < 1) return Result.refused("Your money pouch is empty.");
        // The backpack side commits first; a refused add leaves the pouch untouched.
        if (!Native950Skilling.giveItem(player, COINS, moved))
            return Result.refused("Those coins could not leave your money pouch.");
        // Debit only after the add committed. The subtraction cannot go negative: `moved` was
        // clamped to the total read in this same tick, and this is the world thread.
        player.setMoneyPouchValue(before - moved);
        return new Result(moved, before - moved, null);
    }

    /** The message retail prints, in the 910 engine's own wording. */
    public static String withdrawnMessage(long moved) {
        return moved == 1 ? "One coin has been removed from your money pouch."
                : String.format(Locale.US, "%,d", moved) + " coins have been removed from your money pouch.";
    }

    /** Said when the backpack, not the player, decided how much came out. */
    public static String partialWithdrawMessage(long left) {
        return "Your backpack is full. " + String.format(Locale.US, "%,d", left)
                + (left == 1 ? " coin stays" : " coins stay") + " in your money pouch.";
    }

    /** The message retail prints, in the 910 engine's own wording. */
    public static String addedMessage(long moved) {
        return moved == 1 ? "One coin has been added to your money pouch."
                : String.format(Locale.US, "%,d", moved) + " coins have been added to your money pouch.";
    }

    /** Said when the ceiling, not the player, decided how much moved. */
    public static String cappedMessage(long left) {
        return "Your money pouch is full. " + String.format(Locale.US, "%,d", left)
                + (left == 1 ? " coin stays" : " coins stay") + " in your backpack.";
    }

    /** Shared availability gate, the same one the Drop and Destroy transactions use. */
    private static String unavailable(Player player, Native950Containers containers) {
        if (player == null || !player.isNative950() || containers == null || !containers.ownsInventory(player))
            return "That backpack is not available.";
        if (!player.isActive() || player.hasFinished() || player.isDead() || player.isLocked()
                || player.isNative950ForceMovementActive() || player.getNextWorldTile() != null
                || Boolean.TRUE.equals(player.getTemporaryAttributtes().get("teleporting")))
            return "You cannot use your money pouch right now.";
        return null;
    }

    static boolean carriesOption(Native950ItemCatalog.Entry type, String option) {
        for (int index = 1; index <= 5; index++) if (option.equalsIgnoreCase(type.option(index))) return true;
        return false;
    }

    /** No charges, item attributes or Invention data: exactly what the containers seam will accept. */
    private static boolean ordinary(Item item) {
        return item != null && item.getAmount() >= 1 && item.getCharges() == 0
                && item.getAttributes() == null && item.getInventionData() == null;
    }

    /**
     * COINS64 save format. The historical s32 slot in {@link Native950SkillProgress} keeps its place and holds
     * {@code min(total, 2^31-1)}; a larger total ALSO writes feature tag {@value #SAVE_TAG} = {@code u8 version (1),
     * s64 total}. A save written before COINS64 has no tag, so its s32 is the whole pouch: nothing to migrate.
     * The tag is economic custody: a malformed one refuses the load (original profile retained), never zeroes it.
     */
    public static final int SAVE_TAG = 200;
    static final int SAVE_VERSION = 1;

    /** The s32 the historical slot carries. */
    public static int savedLow(long total) { return (int) Math.min(Integer.MAX_VALUE, Native950Coins.clamp(total)); }

    /** The feature-tag payload, or null when the s32 slot already holds the whole pouch. */
    public static byte[] savedHigh(long total) {
        long t = Native950Coins.clamp(total);
        if (t <= Integer.MAX_VALUE) return null;
        byte[] out = new byte[9];
        out[0] = SAVE_VERSION;
        for (int i = 0; i < 8; i++) out[1 + i] = (byte) (t >>> (56 - 8 * i));
        return out;
    }

    /** A well-formed tag: version 1, eight bytes, a total above 2^31-1 and at most {@link #LIMIT}. */
    public static boolean validSavedHigh(byte[] data) {
        if (data == null || data.length != 9 || data[0] != SAVE_VERSION) return false;
        long t = readLong(data);
        return t > Integer.MAX_VALUE && t <= LIMIT;
    }

    /**
     * Rebuild the pouch from the s32 slot and the tag. When the slot is exactly 2^31-1 the tag is the total. A slot
     * below that means an older build (which saw a full int pouch) spent {@code 2^31-1 - low} coins before saving, so
     * that much is taken off the tag - never more than it holds.
     */
    public static long restoreSaved(long low, byte[] high) {
        if (!validSavedHigh(high)) throw new IllegalArgumentException("Invalid saved money pouch");
        long spent = Integer.MAX_VALUE - Math.max(0, Math.min(Integer.MAX_VALUE, low));
        return Native950Coins.clamp(readLong(high) - spent);
    }

    private static long readLong(byte[] data) {
        long t = 0;
        for (int i = 1; i <= 8; i++) t = (t << 8) | (data[i] & 255L);
        return t;
    }

    /** Bounds the saved pouch total into 0..LIMIT; a corrupted profile loses the pouch, never the character. */
    public static long validateSaved(long total) { return Native950Coins.clamp(total); }

    /** Persistence seam used by {@link Native950SkillProgress}. */
    public static long snapshot(Player player) { return total(player); }

    /** Persistence seam used by {@link Native950SkillProgress}. */
    public static void restore(Player player, long total) {
        if (player != null) player.setMoneyPouchValue(validateSaved(total));
    }

    /**
     * Pins every cache file this feature reads: the coin definition that authors the two captions,
     * and the Hero Summary group whose component 22 is the money-pouch readout this port drives.
     */
    public static synchronized boolean verifyCacheBindings() {
        if (Cache.STORE == null || !Cache.isFlatReadOnly())
            throw new IllegalStateException("The 950 money pouch requires the paired flat cache");
        if (verifiedStore == Cache.STORE) return true;
        if (PROPERTIES.isEmpty()) load();
        boolean valid = true;
        for (String key : PROPERTIES.stringPropertyNames()) {
            String[] words = key.split("\\.");
            int index = Integer.parseInt(words[0]), group = Integer.parseInt(words[1]), file = Integer.parseInt(words[2]);
            byte[] data = Cache.STORE.getIndexes()[index].getFile(group, file);
            if (data == null) throw new IllegalStateException("Missing money-pouch cache file " + key);
            valid &= NativeCacheVerification.requireBinding("950 money pouch",
                    index + "/" + group + "/" + file, PROPERTIES.getProperty(key), sha256(data));
        }
        verifiedStore = Cache.STORE;
        return valid;
    }

    private static void load() {
        try (InputStream in = Native950MoneyPouch.class.getResourceAsStream(PINS)) {
            if (in == null) throw new IllegalStateException("Missing 950 money-pouch cache bindings");
            PROPERTIES.load(in);
        } catch (java.io.IOException unreadable) {
            throw new IllegalStateException("Cannot read the 950 money-pouch cache bindings", unreadable);
        }
    }

    private static String sha256(byte[] data) {
        try {
            StringBuilder hex = new StringBuilder();
            for (byte b : MessageDigest.getInstance("SHA-256").digest(data)) hex.append(String.format("%02x", b & 255));
            return hex.toString();
        } catch (java.security.NoSuchAlgorithmException impossible) { throw new AssertionError(impossible); }
    }
}
