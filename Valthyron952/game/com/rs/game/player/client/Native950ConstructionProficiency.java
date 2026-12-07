package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.ItemDefinitions;
import com.rs.game.item.Item;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import java.security.MessageDigest;
import java.util.Arrays;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.IntUnaryOperator;

/** Scroll of proficiency, RS3 Wiki revision37140941: one saving roll for each complete group of three planks. */
public final class Native950ConstructionProficiency {
    public static final int TAG = 189, SCROLL = 31451;
    private static final byte[] LEARNED = {1, 1};
    static IntUnaryOperator rolls = bound -> ThreadLocalRandom.current().nextInt(bound);
    private static Object verified;
    private Native950ConstructionProficiency() { }
    public static boolean learned(Player p) { return p != null && Arrays.equals(LEARNED, Native950FeatureState.stored(p).get(TAG)); }
    private static boolean known(Player p) {
        byte[] data = Native950FeatureState.stored(p).get(TAG);
        return data == null || Arrays.equals(LEARNED, data);
    }
    public static boolean handles(int id, String option) { return id == SCROLL && "Read".equalsIgnoreCase(option); }
    public static boolean read(Player p, int slot) {
        if (p == null || !Native950Production.Recipe.ready(p) || slot < 0 || slot >= 28) return false;
        verify();
        if (!known(p)) { p.sendMessage("Your saved Construction trait is unavailable; it has been preserved."); return false; }
        if (learned(p)) { p.sendMessage("You have already learned Proficient Construction."); return false; }
        if (p.getSkills().getLevelForXp(Skills.CONSTRUCTION) < 60 || p.getSkills().getLevelForXp(Skills.DUNGEONEERING) < 60) {
            p.sendMessage("You need level 60 Construction and Dungeoneering to read this scroll."); return false;
        }
        Item scroll = p.getInventory().getItem(slot);
        if (scroll == null || scroll.getId() != SCROLL || scroll.getAmount() != 1 || !Native950ItemState.capture(scroll).isEmpty()) return false;
        Native950Containers c = Native950Skilling.containers(p);
        if (c == null) return false;
        Native950Containers.EquipmentChange change = c.prepareItemExchange(new int[]{slot}, new int[]{SCROLL}, new int[]{1}, new Item[0]);
        Object controller = p.getControlerManager().getControler();
        if (change.result.moved == 0 || !p.getControlerManager().canDeleteInventoryItem(SCROLL, 1)) return false;
        if (!Native950Production.Recipe.ready(p) || p.getControlerManager().getControler() != controller || Native950Skilling.containers(p) != c
                || p.getInventory().getItem(slot) != scroll || !known(p) || learned(p)
                || p.getSkills().getLevelForXp(Skills.CONSTRUCTION) < 60 || p.getSkills().getLevelForXp(Skills.DUNGEONEERING) < 60) return false;
        if (change.commit().moved == 0) return false;
        Native950FeatureState.put(p, TAG, LEARNED.clone());
        p.sendMessage("The secret is yours! You unlock the ability to save planks when constructing.");
        return true;
    }
    /** Base probability. Refined planks, frames, proteans and unlisted plank types have no published scroll chance. */
    static double probability(int plank) {
        return plank == 960 ? 0.50 : plank == 8778 ? 0.25 : plank == 8780 ? 0.20 : plank == 8782 ? 0.10 : 0.0;
    }
    /** Rolls only after the whole furniture cost has been validated; the caller commits or discards this result. */
    static int saved(Player p, int plank, int required, double probability) {
        if (!learned(p) || required < 3 || probability(plank) <= 0 || !Double.isFinite(probability) || probability <= 0 || probability > 1) return 0;
        int saved = 0, threshold = (int) Math.round(probability * 10000);
        for (int group = 0; group < required / 3; group++) if (rolls.applyAsInt(10000) < threshold) saved++;
        return saved;
    }
    static void retained(Player p, int plank, int count) {
        if (count > 0) p.sendMessage("<col=3aae1e>Your Proficient Construction trait allows you to save: " + count + " x " + Native950Production.name(plank).toLowerCase(java.util.Locale.ROOT) + (count == 1 ? "." : "s.") + "</col>");
    }
    public static synchronized void verify() {
        if (verified == Cache.STORE && verified != null) return;
        if (Cache.STORE == null || !Cache.isFlatReadOnly()) throw new IllegalStateException("Proficiency requires the paired cache");
        try {
            byte[] raw = Cache.STORE.getIndexes()[19].getFile(SCROLL >>> 8, SCROLL & 255);
            StringBuilder hash = new StringBuilder();
            for (byte b : MessageDigest.getInstance("SHA-256").digest(raw)) hash.append(String.format("%02x", b & 255));
            ItemDefinitions d = ItemDefinitions.getItemDefinitions(SCROLL);
            if (!"600a46185b4d73a3c27cc3573c192a416db3b88c5d541820a19c863391dec571".equals(hash.toString())
                    || !"Scroll of proficiency".equals(d.getName()) || !Arrays.asList(d.inventoryOptions).contains("Read"))
                throw new IllegalStateException("Changed proficiency scroll binding");
            verified = Cache.STORE;
        } catch (RuntimeException e) { throw e; } catch (Exception e) { throw new IllegalStateException("Proficiency cache", e); }
    }
}
