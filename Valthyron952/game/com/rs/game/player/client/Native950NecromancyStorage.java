package com.rs.game.player.client;

import com.rs.cache.loaders.ItemDefinitions;
import com.rs.game.World;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.player.Player;
import java.io.*;
import java.util.*;

/**
 * SKILLS11 necromancy: the ritual chest, the focus storage and the small Necromancy progress block
 * (deathshead moths caught, Necromancy gear crafted at least once). Everything is saved in the
 * character's feature state: tag {@link #TAG_CONTAINERS} (140) holds the two containers, tag
 * {@link #TAG_PROGRESS} (141) the progress block. Both are read on demand and written back on every
 * change, so there is no login/save hook.
 *
 * <p><b>Ritual chest</b> (wiki: Ritual chest): "Ritual chests have a capacity of 24 slots (where
 * stackable items will occupy a single slot, but multiple unstackable items will occupy a slot for
 * each item). Upon reaching maximum capacity, additional items that would have been sent to the
 * chests will instead be placed in the player's backpack. If the backpack does not have free space
 * for the items, they will instead be dropped on the ground."</p>
 *
 * <p><b>Focus storage</b> (wiki: Focus storage): "room for 20 different stacks"; only focus objects
 * (the wiki's "Valid items" list) can be stored, noted or unnoted; "Withdrawing multiple withdraws them
 * as notes when applicable, and withdrawing a single item always yields an unnoted item". Rituals
 * consume a focus from the storage when the backpack has none. A moonstone "can't be stored".</p>
 *
 * <p>Retail opens both through container interfaces; the cache evidence for binding them natively is
 * not clear, so the chest and the storage open the native chat menu (reported as an approximation).</p>
 */
public final class Native950NecromancyStorage {
    public static final int TAG_CONTAINERS = 140, TAG_PROGRESS = 141;
    public static final int CHEST_SLOTS = 24, STORAGE_STACKS = 20, MAX_CRAFTED = 128;
    private static final int VERSION = 1;
    /** SKILLS11P2 necromancy: progress block version 2 adds the cape glyph and Lupe's weekly collection. */
    static final int PROGRESS_VERSION = 2;

    /**
     * Focus storage "Valid items" (wiki: Focus storage), by base item id: bones, pure essence,
     * mementos, necroplasm, unensouled bars, spider silk / mystic / subjugation armour, thread and the
     * four seasonal wools, algarum thread, bucket of slime, lost keepsakes and soul beacon.
     */
    static final int[] VALID = {
            526, 532, 534, 6812, 536, 6729, 30209, 14793, 4834, 35008, 51858, 48075, 18830, 35010, // bones
            7936,                                                                              // pure essence
            55623, 55625, 55627, 55629, 55631,                                                 // mementos
            55598, 55599, 55600,                                                               // weak/lesser/greater necroplasm
            55602, 55604, 55606,                                                               // unensouled bars
            25835, 25837, 25839, 25841, 25843,                                                 // spider silk
            4089, 4091, 4093, 4095, 4097,                                                      // mystic
            24992, 24995, 24998, 25004, 25007,                                                 // subjugation
            1734, 29864, 43977, 43975, 43981, 43979,                                           // thread, algarum, wools
            4286, 57068, 56758};                                                               // slime, keepsakes, beacon

    private Native950NecromancyStorage() { }

    // ------------------------------------------------------------------ saved model

    /** The two containers: ordered (id, amount) rows. */
    static final class Containers {
        final List<int[]> chest = new ArrayList<int[]>(), storage = new ArrayList<int[]>();
        byte[] encode() {
            if (chest.isEmpty() && storage.isEmpty()) return null;
            try {
                ByteArrayOutputStream bytes = new ByteArrayOutputStream();
                DataOutputStream out = new DataOutputStream(bytes);
                out.writeByte(VERSION);
                for (List<int[]> rows : Arrays.asList(chest, storage)) {
                    out.writeByte(rows.size());
                    for (int[] row : rows) { out.writeShort(row[0]); out.writeInt(row[1]); }
                }
                return bytes.toByteArray();
            } catch (IOException impossible) { throw new IllegalStateException(impossible); }
        }
        static Containers decode(byte[] data) throws IOException {
            Containers made = new Containers();
            if (data == null) return made;
            DataInputStream in = new DataInputStream(new ByteArrayInputStream(data));
            if (in.readUnsignedByte() != VERSION) throw new IOException("Unknown ritual container version");
            for (int pass = 0; pass < 2; pass++) {
                List<int[]> rows = pass == 0 ? made.chest : made.storage;
                int count = in.readUnsignedByte();
                if (count > (pass == 0 ? CHEST_SLOTS : STORAGE_STACKS)) throw new IOException("Too many saved ritual container rows");
                Set<Integer> seen = new HashSet<Integer>();
                for (int i = 0; i < count; i++) {
                    int id = in.readUnsignedShort(), amount = in.readInt();
                    if (id < 1 || id > 65534 || amount < 1 || !seen.add(id)) throw new IOException("Invalid saved ritual container row");
                    rows.add(new int[]{id, amount});
                }
            }
            if (in.available() != 0) throw new IOException("Trailing ritual container bytes");
            return made;
        }
    }

    /** Moths caught and the Necromancy gear the player has crafted at least once. */
    static final class Progress {
        int moths;
        final TreeSet<Integer> crafted = new TreeSet<Integer>();
        // SKILLS11P2 necromancy (progress version 2, version 1 still decodes): the alteration glyph the
        // Necromancy cape is attuned to (glyph record id, 0 = none) and the weekly period index of the last
        // free-supplies collection from Lupe (0 = never), the imp soul in a box's negotiated glyph (0 = none) and
        // the unfinished business request (target 0 = no request read; done; preferred ritual type; experience).
        int capeGlyph, impGlyph, ubTarget, ubDone, ubPreferred;
        long lupeWeek;
        double ubXp;
        // Underworld Grimoire: flags (bit 0 = bone collection OFF), the daily period index the teleport counters belong
        // to, smithy / ritual-site teleports used that day, and the daily period of the last Lupe teleport (0 = never).
        int grimoireFlags, smithyTeleports, siteTeleports;
        long teleportDay, lupeTeleportDay;
        long maskMothDay; // daily period of the last modified ritualist's mask moth (0 = never)
        byte[] encode() {
            if (moths == 0 && crafted.isEmpty() && capeGlyph == 0 && lupeWeek == 0 && impGlyph == 0 && ubTarget == 0
                    && grimoireFlags == 0 && teleportDay == 0 && lupeTeleportDay == 0 && maskMothDay == 0) return null;
            try {
                ByteArrayOutputStream bytes = new ByteArrayOutputStream();
                DataOutputStream out = new DataOutputStream(bytes);
                out.writeByte(PROGRESS_VERSION);
                out.writeShort(moths);
                out.writeShort(crafted.size());
                for (int id : crafted) out.writeShort(id);
                out.writeShort(capeGlyph);
                out.writeLong(lupeWeek);
                out.writeShort(impGlyph);
                out.writeByte(ubTarget);
                out.writeByte(ubDone);
                out.writeByte(ubPreferred);
                out.writeDouble(ubXp);
                out.writeByte(grimoireFlags);
                out.writeLong(teleportDay);
                out.writeByte(smithyTeleports);
                out.writeByte(siteTeleports);
                out.writeLong(lupeTeleportDay);
                out.writeLong(maskMothDay);
                return bytes.toByteArray();
            } catch (IOException impossible) { throw new IllegalStateException(impossible); }
        }
        static Progress decode(byte[] data) throws IOException {
            Progress made = new Progress();
            if (data == null) return made;
            DataInputStream in = new DataInputStream(new ByteArrayInputStream(data));
            int version = in.readUnsignedByte();
            if (version != VERSION && version != PROGRESS_VERSION) throw new IOException("Unknown Necromancy progress version");
            made.moths = in.readUnsignedShort();
            if (made.moths > 1000) throw new IOException("Invalid saved moth count");
            int count = in.readUnsignedShort();
            if (count > MAX_CRAFTED) throw new IOException("Too many saved crafted items");
            for (int i = 0; i < count; i++) {
                int id = in.readUnsignedShort();
                if (id < 1 || id > 65534 || !made.crafted.add(id)) throw new IOException("Invalid saved crafted item");
            }
            if (version == PROGRESS_VERSION) {
                made.capeGlyph = in.readUnsignedShort();
                made.lupeWeek = in.readLong();
                if (made.capeGlyph != 0 && !Native950NecromancyCape.isAlterationRecord(made.capeGlyph))
                    throw new IOException("Invalid saved cape glyph");
                if (made.lupeWeek < 0) throw new IOException("Invalid saved Lupe week");
                made.impGlyph = in.readUnsignedShort();
                made.ubTarget = in.readUnsignedByte();
                made.ubDone = in.readUnsignedByte();
                made.ubPreferred = in.readUnsignedByte();
                made.ubXp = in.readDouble();
                if (made.impGlyph != 0 && !Native950NecromancyCape.isAlterationRecord(made.impGlyph))
                    throw new IOException("Invalid saved imp glyph");
                if (made.ubTarget > 8 || made.ubDone > made.ubTarget || made.ubPreferred >= Native950NecromancyRitualExtras.TYPES.length
                        || !(made.ubXp >= 0 && made.ubXp < 1.0E9)) throw new IOException("Invalid saved unfinished business");
                made.grimoireFlags = in.readUnsignedByte();
                made.teleportDay = in.readLong();
                made.smithyTeleports = in.readUnsignedByte();
                made.siteTeleports = in.readUnsignedByte();
                made.lupeTeleportDay = in.readLong();
                made.maskMothDay = in.readLong();
                if ((made.grimoireFlags & ~1) != 0 || made.teleportDay < 0 || made.lupeTeleportDay < 0 || made.maskMothDay < 0
                        || made.smithyTeleports > 10 || made.siteTeleports > 10) throw new IOException("Invalid saved grimoire state");
            }
            if (in.available() != 0) throw new IOException("Trailing Necromancy progress bytes");
            return made;
        }
    }

    /** Feature-state validation hook (Native950FeatureState.decode). */
    public static void validateContainers(byte[] data) throws IOException { Containers.decode(data); }
    public static boolean validProgress(byte[] data) {
        try { Progress.decode(data); return true; } catch (IOException corrupt) { return false; }
    }

    static Containers containers(Player player) {
        try { return Containers.decode(Native950FeatureState.stored(player).get(TAG_CONTAINERS)); }
        catch (IOException corrupt) { throw new IllegalStateException("Corrupt ritual containers", corrupt); }
    }
    static void save(Player player, Containers containers) {
        Native950FeatureState.put(player, TAG_CONTAINERS, containers.encode());
    }
    static Progress progress(Player player) {
        try { return Progress.decode(Native950FeatureState.stored(player).get(TAG_PROGRESS)); }
        catch (IOException corrupt) { return new Progress(); }
    }
    static void save(Player player, Progress progress) {
        Native950FeatureState.put(player, TAG_PROGRESS, progress.encode());
    }

    // ------------------------------------------------------------------ item helpers

    static int base(int id) {
        ItemDefinitions d = ItemDefinitions.getItemDefinitions(id);
        if (d != null && d.certTemplateId >= 0 && d.certId > 0) return d.certId;
        return id;
    }
    static int noted(int id) {
        ItemDefinitions d = ItemDefinitions.getItemDefinitions(id);
        if (d == null || d.certTemplateId >= 0 || d.certId <= 0) return -1;
        ItemDefinitions n = ItemDefinitions.getItemDefinitions(d.certId);
        return n != null && n.certTemplateId >= 0 ? d.certId : -1;
    }
    static boolean stackable(int id) {
        ItemDefinitions d = ItemDefinitions.getItemDefinitions(id);
        return d != null && d.isStackable();
    }
    static String name(int id) {
        ItemDefinitions d = ItemDefinitions.getItemDefinitions(id);
        return d == null ? Integer.toString(id) : d.getName();
    }
    public static boolean validFocus(int id) {
        int base = base(id);
        for (int valid : VALID) if (valid == base) return true;
        return false;
    }
    private static int[] row(List<int[]> rows, int id) {
        for (int[] row : rows) if (row[0] == id) return row;
        return null;
    }

    // ------------------------------------------------------------------ ritual chest

    /** Slots used: a stackable row is one slot, an unstackable row one slot per item (wiki). */
    static int chestSlots(Containers c) {
        long used = 0;
        for (int[] row : c.chest) used += stackable(row[0]) ? 1 : row[1];
        return (int) Math.min(Integer.MAX_VALUE, used);
    }
    public static int chestAmount(Player player, int id) {
        int[] row = row(containers(player).chest, id);
        return row == null ? 0 : row[1];
    }
    public static int chestSlotsUsed(Player player) { return chestSlots(containers(player)); }
    public static List<Item> chestItems(Player player) {
        List<Item> out = new ArrayList<Item>();
        for (int[] row : containers(player).chest) out.add(new Item(row[0], row[1]));
        return out;
    }

    /** Places what fits into the chest; returns the amount that did not fit. */
    static int depositChest(Player player, int id, int amount) {
        if (amount < 1) return 0;
        Containers c = containers(player);
        int free = CHEST_SLOTS - chestSlots(c);
        int[] existing = row(c.chest, id);
        int fits;
        if (stackable(id)) fits = existing != null || free > 0 ? amount : 0;
        else fits = Math.max(0, Math.min(amount, free));
        if (existing != null && (long) existing[1] + fits > Integer.MAX_VALUE) fits = Integer.MAX_VALUE - existing[1];
        if (fits <= 0) return amount;
        if (existing != null) existing[1] += fits;
        else c.chest.add(new int[]{id, fits});
        save(player, c);
        return amount - fits;
    }

    /**
     * Ritual and disturbance output: the chest first, then the backpack, then the ground
     * (wiki: Ritual chest).
     */
    public static void deliver(Player player, int id, int amount) {
        if (amount < 1) return;
        if(Native950GameSettings.enabled(player,47643)&&validFocus(id)&&storeDirect(player,id,amount))return;
        int left = depositChest(player, id, amount);
        if (left <= 0) return;
        if (!stackable(id)) {
            while (left > 0 && Native950Skilling.giveItem(player, id, 1)) left--;
        } else if (Native950Skilling.giveItem(player, id, left)) left = 0;
        if (left <= 0) {
            player.sendMessage("Your ritual chest is full; " + name(id) + " is placed in your backpack.");
            return;
        }
        World.addGroundItem(new Item(id, left), new WorldTile(player), player, true, 180);
        player.sendMessage("Your ritual chest and backpack are full; " + left + " x " + name(id) + " drops at your feet.");
    }

    /** Takes one chest row into the backpack; multiple unstackables come out noted when a note exists. */
    public static int takeFromChest(Player player, int id) {
        Containers c = containers(player);
        int[] row = row(c.chest, id);
        if (row == null) return 0;
        int moved = give(player, id, row[1]);
        if (moved <= 0) { player.sendMessage("You have no room in your backpack for that."); return 0; }
        row[1] -= moved;
        if (row[1] <= 0) c.chest.remove(row);
        save(player, c);
        return moved;
    }
    public static int takeAllFromChest(Player player) {
        int taken = 0;
        for (Item item : chestItems(player)) taken += takeFromChest(player, item.getId());
        return taken;
    }

    /** Gives up to {@code amount}; notes when more than one unstackable item has a note. */
    static int give(Player player, int id, int amount) {
        if (amount < 1) return 0;
        int note = amount > 1 && !stackable(id) ? noted(id) : -1;
        if (note > 0) return Native950Skilling.giveItem(player, note, amount) ? amount : 0;
        if (stackable(id)) return Native950Skilling.giveItem(player, id, amount) ? amount : 0;
        int moved = 0;
        while (moved < amount && Native950Skilling.giveItem(player, id, 1)) moved++;
        return moved;
    }

    public static boolean openChest(final Player player, Native950ProductionMenu menu) {
        List<Item> items = chestItems(player);
        if (items.isEmpty()) {
            player.sendMessage("Your ritual chest is empty.");
            return true;
        }
        List<Native950ProductionMenu.Choice> choices = new ArrayList<Native950ProductionMenu.Choice>();
        choices.add(new Native950ProductionMenu.Choice("Take everything", new Runnable() {
            public void run() { takeAllFromChest(player); }
        }));
        for (final Item item : items)
            choices.add(new Native950ProductionMenu.Choice("Take " + item.getAmount() + " x " + name(item.getId()),
                    new Runnable() { public void run() { takeFromChest(player, item.getId()); } }));
        menu.openChoices("Ritual chest (" + chestSlotsUsed(player) + "/" + CHEST_SLOTS + " slots)", choices);
        return true;
    }

    // ------------------------------------------------------------------ focus storage

    public static int storageAmount(Player player, int id) {
        int[] row = row(containers(player).storage, base(id));
        return row == null ? 0 : row[1];
    }
    public static List<Item> storageItems(Player player) {
        List<Item> out = new ArrayList<Item>();
        for (int[] row : containers(player).storage) out.add(new Item(row[0], row[1]));
        return out;
    }

    /** Stores every valid focus object in the backpack (noted or unnoted); returns items stored. */
    public static int depositAll(Player player) {
        Containers c = containers(player);
        int stored = 0;
        boolean full = false;
        for (int slot = 0; slot < 28; slot++) {
            Item item = player.getInventory().getItem(slot);
            if (item == null || !validFocus(item.getId())) continue;
            int base = base(item.getId());
            int[] row = row(c.storage, base);
            if (row == null && c.storage.size() >= STORAGE_STACKS) { full = true; continue; }
            int amount = item.getAmount();
            if (row != null && (long) row[1] + amount > Integer.MAX_VALUE) continue;
            if (!Native950Skilling.exchangeSlot(player, slot, item.getId(), amount, new Item[0])) continue;
            if (row == null) c.storage.add(new int[]{base, amount});
            else row[1] += amount;
            stored += amount;
        }
        if (stored > 0) {
            save(player, c);
            if(atUmStorage(player))Native950AchievementEvents.mark(player,3378,0);
        }
        if (full) player.sendMessage("Your focus storage has room for only " + STORAGE_STACKS + " different items.");
        player.sendMessage(stored == 0 ? "You have nothing that can be kept in the focus storage."
                : "You place " + stored + " item(s) in the focus storage.");
        return stored;
    }

    /** SKILLS11P2 necromancy: puts {@code amount} of a valid focus object straight into the storage; false when it has no room. */
    public static boolean storeDirect(Player player, int id, int amount) {
        if (amount < 1 || !validFocus(id)) return false;
        Containers c = containers(player);
        int base = base(id);
        int[] row = row(c.storage, base);
        if (row == null && c.storage.size() >= STORAGE_STACKS) return false;
        if (row != null && (long) row[1] + amount > Integer.MAX_VALUE) return false;
        if (row == null) c.storage.add(new int[]{base, amount});
        else row[1] += amount;
        save(player, c);
        return true;
    }

    public static int withdraw(Player player, int id, int amount) {
        Containers c = containers(player);
        int[] row = row(c.storage, id);
        if (row == null || amount < 1) return 0;
        int moved = give(player, id, Math.min(amount, row[1]));
        if (moved <= 0) { player.sendMessage("You have no room in your backpack for that."); return 0; }
        row[1] -= moved;
        if (row[1] <= 0) c.storage.remove(row);
        save(player, c);
        return moved;
    }

    /** Takes a ritual focus from the storage; false when it does not hold enough. */
    public static boolean consumeFocus(Player player, int id, int amount) {
        Containers c = containers(player);
        int[] row = row(c.storage, id);
        if (row == null || row[1] < amount) return false;
        row[1] -= amount;
        if (row[1] <= 0) c.storage.remove(row);
        save(player, c);
        // Wiki (Rituals update history, 21 August 2023): "Added messaging that says how much of the
        // focus object is left in the focus storage when used."
        player.sendMessage("You use " + amount + " x " + name(id) + " from your focus storage; "
                + Math.max(0, row[1]) + " left.");
        return true;
    }

    private static boolean atUmStorage(Player player){
        if(player.getPlane()!=Native950NecromancyUngael.UM_PEDESTAL.getPlane()||!player.withinDistance(Native950NecromancyUngael.UM_PEDESTAL,32))return false;
        for(com.rs.game.WorldObject object:com.rs.game.World.getRegion(Native950NecromancyUngael.UM_PEDESTAL.getRegionId(),true).getAllObjects())
            if(object.getId()==Native950Necromancy.FOCUS_STORAGE&&Native950Mining.current(object)&&Native950Mining.inReach(player,object))return true;
        return false;
    }
    public static boolean openStorage(final Player player, Native950ProductionMenu menu) {
        List<Native950ProductionMenu.Choice> choices = new ArrayList<Native950ProductionMenu.Choice>();
        choices.add(new Native950ProductionMenu.Choice("Deposit all focus objects", new Runnable() {
            public void run() { depositAll(player); }
        }));
        for (final Item item : storageItems(player))
            choices.add(new Native950ProductionMenu.Choice("Withdraw " + name(item.getId()) + " (" + item.getAmount() + " stored)",
                    new java.util.function.IntConsumer() {
                        public void accept(int amount) { withdraw(player, item.getId(), amount); }
                    }));
        menu.openChoices("Focus storage (" + storageItems(player).size() + "/" + STORAGE_STACKS + ")", choices);
        return true;
    }

    // ------------------------------------------------------------------ progress block

    public static int mothsCaught(Player player) { return progress(player).moths; }
    static void setMothsCaught(Player player, int moths) {
        Progress p = progress(player);
        p.moths = Math.max(0, Math.min(1000, moths));
        save(player, p);
    }
    public static boolean crafted(Player player, int itemId) { return progress(player).crafted.contains(itemId); }
    public static void recordCrafted(Player player, int itemId) {
        Progress p = progress(player);
        if (p.crafted.size() >= MAX_CRAFTED || !p.crafted.add(itemId)) return;
        save(player, p);
    }
    /** SKILLS11P2 necromancy: the Necromancy cape's attuned alteration glyph record (0 = none). */
    public static int capeGlyph(Player player) { return progress(player).capeGlyph; }
    static void setCapeGlyph(Player player, int record) { Progress p = progress(player); p.capeGlyph = record; save(player, p); }
    /** SKILLS11P2 necromancy: weekly period index of the last free-supplies collection from Lupe (0 = never). */
    public static long lupeWeek(Player player) { return progress(player).lupeWeek; }
    static void setLupeWeek(Player player, long week) { Progress p = progress(player); p.lupeWeek = week; save(player, p); }
    public static int impGlyph(Player player) { return progress(player).impGlyph; }
    /** SKILLS11P2 necromancy: {flags, teleportDay (low 32 bits unused here), smithy, site} and the Lupe teleport day. */
    static Progress grimoire(Player player) { return progress(player); }
    static void saveGrimoire(Player player, Progress p) { save(player, p); }
    static void setImpGlyph(Player player, int record) { Progress p = progress(player); p.impGlyph = record; save(player, p); }
    /** {target, done, preferred} of the unfinished business request (target 0 = none) and its experience. */
    static int[] business(Player player) { Progress p = progress(player); return new int[]{p.ubTarget, p.ubDone, p.ubPreferred}; }
    static double businessXp(Player player) { return progress(player).ubXp; }
    static void setBusiness(Player player, int target, int done, int preferred, double xp) {
        Progress p = progress(player); p.ubTarget = target; p.ubDone = done; p.ubPreferred = preferred; p.ubXp = xp; save(player, p);
    }
}
