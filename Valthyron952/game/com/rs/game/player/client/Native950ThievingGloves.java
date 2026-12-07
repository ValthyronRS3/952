package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.ItemDefinitions;
import com.rs.game.item.Item;
import com.rs.game.player.Equipment;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import java.security.MessageDigest;
import java.util.Arrays;

/** RS3 Wiki Gloves of silence, revision37014628: player-wide condition, 62 failures and fur/thread repair. */
public final class Native950ThievingGloves {
    public static final int TAG = 187, GLOVES = 10075, FUR = 10115, NEEDLE = 1733, THREAD = 1734, FULL = 62;
    private static final int[] IDS = {GLOVES, FUR, NEEDLE, THREAD, 39358, 39360};
    private static final String[] NAMES = {"Gloves of silence", "Dark kebbit fur", "Needle", "Thread", "Featherfingered necklace (new)", "Featherfingered necklace"};
    private static final String[] PINS = {
        "08c551d72a71d4f22f322292f724b66122d2fb66c9cd1546650124f900a2ef2f",
        "4f3a242405c9a155f2d15ff5e9c24d4c63d8d6564c11559aded5b22d4c4f0054",
        "318c9e8ab1612c829b71aec1f84e9c967f2e925484c91fbd507ee56d311e57dd",
        "3b4cc7d4a62baba12f43cfff2e174bd4206d28bb815d9a46521cebb3009497e0",
        "8c6d5253703703782beb76b98b6c50c111f5063b7e5388d4440f233e33af42a8",
        "ea56eb82125263b197fa4908fa8352e8d0d1569eeaf609f5da4af866473ffe96"};
    private static Object verified;
    private Native950ThievingGloves() { }

    /** v1 stores failures0..61; absent means new. Unknown state is retained and cannot grant an effect. */
    static int failures(Player p) {
        byte[] data = Native950FeatureState.stored(p).get(TAG);
        if (data == null) return 0;
        return data.length == 2 && data[0] == 1 && data[1] >= 0 && data[1] < FULL ? data[1] : -1;
    }
    static void save(Player p, int failures) {
        if (failures < 0 || failures >= FULL) throw new IllegalArgumentException("Glove condition");
        Native950FeatureState.put(p, TAG, failures == 0 ? null : new byte[]{1, (byte) failures});
    }
    public static int remaining(Player p) { int used = failures(p); return used < 0 ? 0 : FULL - used; }
    static Item worn(Player p) {
        if (p == null || p.getEquipment() == null) return null;
        Item item = p.getEquipment().getItem(Equipment.SLOT_HANDS);
        return item != null && item.getId() == GLOVES && item.getAmount() == 1 && Native950ThievingBoosts.named(GLOVES) ? item : null;
    }
    static boolean effective(Player p) { return worn(p) != null && remaining(p) > 0; }

    /** Every failed pickpocket wears the gloves, including damage-free failures and prevented stuns. */
    static void failedPickpocket(Player p) {
        Item gloves = worn(p);
        int before = failures(p);
        if (gloves == null || before < 0) return;
        int used = before + 1;
        if (used == FULL) {
            p.getEquipment().getItems().set(Equipment.SLOT_HANDS, null);
            save(p, 0);
            p.getEquipment().refresh(Equipment.SLOT_HANDS);
            if (p.getAppearence() != null) p.getAppearence().generateAppearenceData();
            p.sendMessage("Your gloves of silence fall apart.");
        } else {
            save(p, used);
            if (used == FULL - 1) p.sendMessage("<col=ff0000>Your gloves of silence are going to fall apart!</col>");
        }
    }
    static String condition(Player p) {
        int left = remaining(p);
        if (left == 0) return "Your gloves' condition could not be read.";
        if (left == FULL) return "Your gloves are new.";
        if (left >= 34) return "Your gloves are in good condition.";
        if (left >= 20) return "Your gloves are starting to look quite shabby.";
        if (left >= 10) return "Your gloves are starting to need repair.";
        if (left >= 2) return "Your gloves are in need of repair!";
        return "Your gloves are about to fall apart!";
    }
    public static boolean handles(int id, String option) {
        return id == GLOVES && "Check".equalsIgnoreCase(option)
                || (id == 39358 || id == 39360) && "Check charges".equalsIgnoreCase(option);
    }
    public static void check(Player p, Item item) {
        if (p == null || item == null) return;
        verify();
        if (item.getId() == GLOVES) p.sendMessage(condition(p));
        else if (item.getId() == 39358 || item.getId() == 39360)
            p.sendMessage("Your featherfingered necklace has " + Native950ThievingBoosts.necklaceCharges(item) + " charges remaining.");
    }
    public static boolean handlesPair(int first, int second) {
        return first == GLOVES && second == FUR || first == FUR && second == GLOVES;
    }
    private static boolean ready(Player p) { return p != null && p.isNative950() && Native950Production.Recipe.ready(p); }
    private static boolean needle(Player p) { return p.getInventory().containsItem(NEEDLE, 1) || Native950Toolbelt.has(p, NEEDLE); }
    private static int ordinarySlot(Player p, int id) {
        for (int slot = 0; slot < 28; slot++) {
            Item item = p.getInventory().getItem(slot);
            if (item != null && item.getId() == id && Native950ItemState.capture(item).isEmpty()) return slot;
        }
        return -1;
    }
    /** A spare pair in the backpack repairs the shared condition, including the pair still being worn. */
    public static boolean repair(Player p, int firstSlot, int secondSlot) {
        if (!ready(p) || firstSlot < 0 || firstSlot >= 28 || secondSlot < 0 || secondSlot >= 28 || firstSlot == secondSlot) return false;
        verify();
        Item first = p.getInventory().getItem(firstSlot), second = p.getInventory().getItem(secondSlot);
        if (first == null || second == null || !handlesPair(first.getId(), second.getId())) return false;
        int gloveSlot = first.getId() == GLOVES ? firstSlot : secondSlot;
        int furSlot = first.getId() == FUR ? firstSlot : secondSlot;
        Item gloves = p.getInventory().getItem(gloveSlot), fur = p.getInventory().getItem(furSlot);
        byte[] before = Native950FeatureState.stored(p).get(TAG);
        if (failures(p) < 0) { p.sendMessage("Your gloves' condition could not be read."); return false; }
        if (p.getSkills().getLevel(Skills.CRAFTING) < 64) { p.sendMessage("You need Crafting level 64 to repair gloves of silence."); return false; }
        if (!needle(p)) { p.sendMessage("You need a needle to repair your gloves of silence."); return false; }
        int threadSlot = ordinarySlot(p, THREAD);
        if (threadSlot < 0) { p.sendMessage("You need a spool of thread to repair your gloves of silence."); return false; }
        if (!Native950ItemState.capture(fur).isEmpty()) return false;
        Native950Containers containers = Native950Skilling.containers(p);
        if (containers == null) return false;
        Native950Containers.EquipmentChange change = containers.prepareItemExchange(new int[]{furSlot, threadSlot}, new int[]{FUR, THREAD}, new int[]{1, 1}, new Item[0]);
        Object controller = p.getControlerManager().getControler();
        if (change.result.moved == 0 || !p.getControlerManager().canDeleteInventoryItem(FUR, 1)
                || !p.getControlerManager().canDeleteInventoryItem(THREAD, 1)) return false;
        if (!ready(p) || p.getControlerManager().getControler() != controller || Native950Skilling.containers(p) != containers
                || p.getInventory().getItem(gloveSlot) != gloves || p.getInventory().getItem(furSlot) != fur
                || p.getSkills().getLevel(Skills.CRAFTING) < 64 || !needle(p)
                || !Arrays.equals(before, Native950FeatureState.stored(p).get(TAG))) return false;
        if (change.commit().moved == 0) return false;
        save(p, 0);
        p.sendMessage("You repair your gloves of silence.");
        return true;
    }
    public static synchronized void verify() {
        if (verified == Cache.STORE && verified != null) return;
        if (Cache.STORE == null || !Cache.isFlatReadOnly()) throw new IllegalStateException("Gloves require the paired cache");
        try {
            for (int i = 0; i < IDS.length; i++) {
                byte[] data = Cache.STORE.getIndexes()[19].getFile(IDS[i] >>> 8, IDS[i] & 255);
                StringBuilder hex = new StringBuilder();
                for (byte b : MessageDigest.getInstance("SHA-256").digest(data)) hex.append(String.format("%02x", b & 255));
                if (!PINS[i].equals(hex.toString()) || !NAMES[i].equals(ItemDefinitions.getItemDefinitions(IDS[i]).getName()))
                    throw new IllegalStateException("Changed Thieving support item " + IDS[i]);
            }
            ItemDefinitions gloves = ItemDefinitions.getItemDefinitions(GLOVES);
            if (!Arrays.asList(gloves.inventoryOptions).contains("Check") || !Arrays.asList(gloves.getEquipmentOptions()).contains("Check"))
                throw new IllegalStateException("Changed gloves Check options");
            for (int id : new int[]{39358, 39360}) {
                ItemDefinitions necklace = ItemDefinitions.getItemDefinitions(id);
                if (!Arrays.asList(necklace.inventoryOptions).contains("Check charges") || !Arrays.asList(necklace.getEquipmentOptions()).contains("Check charges"))
                    throw new IllegalStateException("Changed necklace Check options");
            }
            verified = Cache.STORE;
        } catch (RuntimeException e) { throw e; } catch (Exception e) { throw new IllegalStateException("Thieving support cache", e); }
    }
}
