package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.ItemDefinitions;
import com.rs.game.item.Item;
import com.rs.game.player.Player;
import com.rs.game.player.Prayer;
import com.rs.game.player.dialogue.Dialogue;

/**
 * The native unlock route for the codex prayers. Before this pass {@code Prayer.codexPrayers} was
 * only ever filled for rights 2, so an ordinary native player could never activate Malevolence,
 * Desolation or Affliction even though their effects were implemented, and Ruination, Eclipsed
 * Soul and Divine Rage arrived in the same state.
 *
 * <p>Cache evidence: all three codex items carry "Read" in inventory option slot 0 of this cache
 * (probe {@code tools/prayer/PrayerIconProbe.java items}); the ids and names are
 * 39584 "Praesul codex", 57156 "Divine Rage prayer codex" and 57544 "Eclipsed Soul prayer codex"
 * in {@code dumps/items.txt}, and each is SHA-256 pinned in
 * {@code resources/native950/prayers-r2-950.properties}.
 *
 * <p>Wiki: the praesul codex "can be used to unlock one of four curses: Malevolence, Desolation,
 * Affliction, or Ruination", and "Reading the codex provides the player with a choice to unlock
 * one of the following Ancient Curses" - the three listed there are Malevolence, Desolation and
 * Affliction. Ruination is unlocked by handing the same codex to Selene in the City of Um at
 * level 95 Necromancy, which is NPC content this pass does not add; reading the item therefore
 * offers exactly the three the wiki's reading table lists, and Ruination stays locked.
 *
 * <p>The exchange is atomic: the codex is taken through {@code Native950Skilling.exchangeSlot}
 * and the flag is only set once that has succeeded, so a full or changed backpack cannot produce
 * an unlock without a consumed codex, and a re-entered dialogue cannot consume two.
 */
public final class Native950PrayerCodex {

    public static final int PRAESUL_CODEX = 39584, DIVINE_RAGE_CODEX = 57156, ECLIPSED_SOUL_CODEX = 57544;
    public static final String OPTION = "Read";

    /** Indices into {@code Prayer.CODEX_PRAYERS}. */
    public static final int MALEVOLENCE = 0, DESOLATION = 1, AFFLICTION = 2, RUINATION = 3,
            ECLIPSED_SOUL = 4, DIVINE_RAGE = 5;

    private static final String[] NAMES = {"Malevolence", "Desolation", "Affliction", "Ruination",
            "Eclipsed Soul", "Divine Rage"};

    private static Object verifiedStore;
    private static boolean verified;
    private static String problem = "not verified";

    private Native950PrayerCodex() { }

    public static boolean handlesItem(int itemId, String option) {
        return OPTION.equalsIgnoreCase(option)
                && (itemId == PRAESUL_CODEX || itemId == DIVINE_RAGE_CODEX || itemId == ECLIPSED_SOUL_CODEX);
    }

    /** The name of the prayer a codex index unlocks. */
    public static String prayerName(int index) {
        return index < 0 || index >= NAMES.length ? null : NAMES[index];
    }

    /** The single prayer a one-prayer codex unlocks, or -1 for the praesul codex's choice. */
    public static int singleUnlock(int itemId) {
        return itemId == DIVINE_RAGE_CODEX ? DIVINE_RAGE : itemId == ECLIPSED_SOUL_CODEX ? ECLIPSED_SOUL : -1;
    }

    /**
     * "Read" on a codex. A one-prayer codex unlocks straight away; the praesul codex opens the
     * wiki's three-way choice.
     */
    public static void read(Player player, int slot, int itemId) {
        if (player == null || !handlesItem(itemId, OPTION)) return;
        if (!verifyCacheBindings()) { player.sendMessage("That codex is not available on this cache: " + problem); return; }
        int single = singleUnlock(itemId);
        if (single >= 0) { unlock(player, slot, itemId, single); return; }
        player.getDialogueManager().startDialogue(new Choice(slot, itemId));
    }

    /**
     * Consumes one codex and sets the flag, in that order. Returns true when the prayer became
     * available on this call.
     */
    public static boolean unlock(Player player, int slot, int itemId, int index) {
        if (player == null || index < 0 || index >= Prayer.CODEX_COUNT) return false;
        Prayer prayer = player.getPrayer();
        if (prayer == null) return false;
        if (prayer.hasCodexPrayer(index)) {
            player.sendMessage("You have already learned " + NAMES[index] + ".");
            return false;
        }
        if (!Native950Skilling.exchangeSlot(player, slot, itemId, 1, new Item[0])) return false;
        prayer.unlockCodexPrayer(index);
        Native950QuickPrayers.persist(player, prayer);
        player.sendMessage("You study the codex and learn the " + NAMES[index] + " prayer.");
        if (prayer.hasCodexPrayer(MALEVOLENCE) && prayer.hasCodexPrayer(DESOLATION)
                && prayer.hasCodexPrayer(AFFLICTION) && prayer.hasCodexPrayer(RUINATION))
            Native950LeaguesGlobal.praesul(player);
        return true;
    }

    /** The praesul codex's own three-way choice, worded from the wiki's reading table. */
    private static final class Choice extends Dialogue {
        private final int slot, itemId;
        private Object owner;
        Choice(int slot, int itemId) { this.slot = slot; this.itemId = itemId; }
        private boolean alive() {
            return player.getDialogueManager().getDialogue() == this && owner == player.getRealChannel();
        }
        @Override public void start() {
            owner = player.getRealChannel();
            stage = 1;
            sendOptionsDialogue("Which curse will you learn?", "Malevolence (Melee)", "Desolation (Ranged)",
                    "Affliction (Magic)", "Nothing for now.");
        }
        @Override public void run(int face, int component) {
            if (!alive()) { end(); return; }
            if (face != 1188 || component < 8 || component > 28 || (component - 8) % 5 != 0) return;
            int index = component == OPTION_1 ? MALEVOLENCE : component == OPTION_2 ? DESOLATION
                    : component == OPTION_3 ? AFFLICTION : -1;
            if (index >= 0) unlock(player, slot, itemId, index);
            end();
        }
        @Override public void finish() { }
    }

    /** Why {@link #verifyCacheBindings()} last refused. */
    public static synchronized String problem() { return problem; }

    /**
     * Every codex item must still be the definition this route was written against: the pinned
     * raw bytes, the cache's own name, and "Read" in inventory option slot 0.
     */
    public static synchronized boolean verifyCacheBindings() {
        if (verifiedStore == Cache.STORE && verifiedStore != null) return verified;
        verifiedStore = Cache.STORE; verified = false;
        try {
            if (Cache.STORE == null || !Cache.isFlatReadOnly()) { problem = "no paired read-only cache"; return false; }
            if (!Native950PrayerPins.verify()) { problem = Native950PrayerPins.problem(); return false; }
            for (int itemId : new int[] {PRAESUL_CODEX, DIVINE_RAGE_CODEX, ECLIPSED_SOUL_CODEX}) {
                ItemDefinitions definition = ItemDefinitions.getItemDefinitions(itemId);
                if (definition == null || definition.inventoryOptions == null
                        || definition.inventoryOptions.length < 1
                        || !OPTION.equalsIgnoreCase(definition.inventoryOptions[0])) {
                    problem = "item " + itemId + " no longer carries a Read option"; return false;
                }
            }
            problem = null;
            verified = true;
        } catch (Exception unavailable) {
            problem = "codex bindings did not decode: " + unavailable;
        }
        return verified;
    }

}
