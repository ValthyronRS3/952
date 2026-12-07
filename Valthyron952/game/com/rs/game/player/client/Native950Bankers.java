package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.WorldObject;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;

import java.io.InputStream;
import java.security.MessageDigest;
import java.util.Map;
import java.util.Properties;
import java.util.WeakHashMap;

/**
 * Round 7 stream {@code reach}: every banker NPC and every bank booth the 950 cache defines, not only
 * the single development banker (NPC 494) the M2b whitelist knew.
 *
 * <p>The live session of 22 September showed the gap: the Grand Exchange banker (3418, index 716)
 * answered its "Bank" option with nothing at all, and the Varrock West bank booth (object 782)
 * answered "Bank" with "That object action is not available yet". The 950 cache gives every banker
 * the same menu - {@code [Bank, -, Talk to, Collect, Load Last Preset from]} (NPC ops 1..5; ids 44,
 * 45, 494, 553, 2718, 2759, 3418, 24855, 24856 read the same) - and the booth
 * {@code [-, Bank, Collect, Load Last Preset from, -]} (object ops 1..5). Both are keyed here by the
 * label the cache itself carries in the clicked slot, so a banker or booth anywhere in the world is
 * served the same way; the ids this stream's tests rely on are pinned in
 * {@code resources/native950/reach-950.properties}.</p>
 *
 * <p>What each option does (RuneScape Wiki, Transcript:Bank booth and Transcript:Banker):</p>
 * <ul>
 * <li>Bank - opens the bank ({@code Tact|opens=Bank}); the existing owner {@code Bank.openBank()} via
 *     the native bank open recipe.</li>
 * <li>Talk to - "Good day. How may I help you?" and the banker's options; the existing native
 *     {@code Banker} dialogue (its Bank answer opens the same bank).</li>
 * <li>Collect - opens the Grand Exchange collection box (interface 109 through Native950GrandExchangeUi.openCollection;
 *     bankui review 27 Sep: the earlier "not ported" note here was stale).</li>
 * <li>Load Last Preset from - "Your preset is being withdrawn. Please see below for any issues whilst
 *     trying to load it..." then the last preset used is withdrawn; the existing owner
 *     {@link Native950BankPresets#load}. "Last used" is remembered for the session only (no save tag
 *     was allocated to this stream); with none this session the player is told so.</li>
 * </ul>
 */
public final class Native950Bankers {
    private Native950Bankers() { }

    public enum Service { BANK, TALK, COLLECT, LAST_PRESET }

    static final String BANK = "Bank", TALK = "Talk to", COLLECT = "Collect", LAST_PRESET = "Load Last Preset from";
    static final String PINS = "/native950/reach-950.properties";

    /** RS3 Transcript:Bank booth, "Load Last Preset from", first line. */
    static final String PRESET_WITHDRAWING =
            "Your preset is being withdrawn. Please see below for any issues whilst trying to load it...";
    static final String NO_LAST_PRESET = "You have not loaded a bank preset yet this session, so there is no last preset to load.";
    static final String COLLECTION_UNAVAILABLE =
            "The Grand Exchange is not available yet, so there is nothing in your collection box.";

    // ------------------------------------------------------------------ NPCs

    private static String npcLabel(NPC npc, int option) {
        if (npc == null || !npc.isNative950() || option < 1 || option > 5) return null;
        try { return npc.getNative950MenuOption(option); } catch (RuntimeException unavailable) { return null; }
    }

    /** True when the NPC's 950 menu carries a "Bank" option: a banker, whatever its id. */
    public static boolean isBanker(NPC npc) {
        for (int slot = 1; slot <= 5; slot++) if (BANK.equals(npcLabel(npc, slot))) return true;
        return false;
    }

    /** The same question by definition id (the router's NPC whitelist asks it by id). */
    public static boolean isBankerId(int id) {
        if (id < 0 || Cache.STORE == null || !Cache.isFlatReadOnly()) return false;
        try {
            String[] ops = com.rs.cache.loaders.NPCDefinitions.getNPCDefinitions(id).menuOptions;
            if (ops != null) for (String op : ops) if (BANK.equals(op)) return true;
        } catch (RuntimeException unavailable) { return false; }
        return false;
    }

    /** The service a banker's clicked slot asks for, or null when this is not a banker service. */
    public static Service npcService(NPC npc, int option) {
        String label = npcLabel(npc, option);
        if (label == null || !isBanker(npc)) return null;
        if (BANK.equals(label)) return Service.BANK;
        // A banker with its own wiki transcript (Banker Nathan 32533) keeps it: Transcripts claims that Talk to.
        if (Native950Transcripts.isTalkOption(label)) return Native950Transcripts.handles(npc, option) ? null : Service.TALK;
        if (COLLECT.equals(label)) return Service.COLLECT;
        if (LAST_PRESET.equals(label)) return Service.LAST_PRESET;
        return null;
    }

    public static boolean handles(NPC npc, int option) { return npcService(npc, option) != null; }

    // ------------------------------------------------------------------ objects

    private static String[] ops(WorldObject object) {
        try { return object == null || object.getDefinitions() == null ? null : object.getDefinitions().options; }
        catch (RuntimeException unavailable) { return null; }
    }

    /** True when the object's 950 menu carries a "Bank" option (a bank booth or counter). */
    public static boolean isBankObject(WorldObject object) {
        if (Native950BankChests.isOrdinaryChest(object)) return true;
        if (fortBankChest(object)) return true;
        String[] ops = ops(object);
        if (ops == null) return false;
        for (String op : ops) if (BANK.equals(op)) return true;
        // Bank chests often have no "Bank" label; their Collect / Last Preset services already share this path.
        // Use is admitted separately for the pinned common variants in Native950BankChests.
        for (String op : ops) if (LAST_PRESET.equals(op)) return true;
        return false;
    }

    /** Fort Forinthry amenity view drawn as a Bank chest (Workshop / Town Hall / Chapel / Kitchen / Ranger). */
    static boolean fortBankChest(WorldObject object) {
        if (object == null) return false;
        // Prefer the amenity owner: Views, amenity-form copies, and known fort bank-chest children.
        if (object instanceof Native950ConstructionFortAmenities.View) {
            Native950ConstructionFortAmenities.View view = (Native950ConstructionFortAmenities.View) object;
            return Native950ConstructionFortAmenities.isBankChest(view.viewer, view);
        }
        if (Native950ConstructionFortAmenities.isFortBankChild(object.getId())) return true;
        com.rs.cache.loaders.ObjectDefinitions d = object.getDefinitions();
        if (d == null || !"Bank chest".equals(d.name) || d.options == null) return false;
        if (!Native950ConstructionFortAmenities.isAmenityForm(object)) return false;
        for (String op : d.options) if ("Use".equals(op)) return true;
        return false;
    }

    /** The service a bank booth's clicked slot asks for, or null. */
    public static Service objectService(WorldObject object, int option) {
        String[] ops = ops(object);
        if (ops == null || option < 1 || option > ops.length || !isBankObject(object)) return null;
        String label = ops[option - 1];
        if (BANK.equals(label)) return Service.BANK;
        if ("Use".equals(label) && (Native950BankChests.isOrdinaryChest(object) || fortBankChest(object))) return Service.BANK;
        if ("Open".equals(label) && Native950BankChests.isOrdinaryChest(object)) return Service.BANK; // Shantay chest
        if (COLLECT.equals(label)) return Service.COLLECT;
        if (LAST_PRESET.equals(label)) return Service.LAST_PRESET;
        return null;
    }

    // ------------------------------------------------------------------ last preset (session memory)

    private static final Map<Player, Integer> LAST = new WeakHashMap<Player, Integer>();

    /** Called by the bank preset screen after a preset has really been loaded. */
    static synchronized void presetLoaded(Player player, int index) {
        if (player != null && index >= 0 && index < Native950BankPresets.COUNT) LAST.put(player, Integer.valueOf(index));
    }

    /** The preset this player last loaded this session, or -1. */
    static synchronized int lastPreset(Player player) {
        Integer index = player == null ? null : LAST.get(player);
        return index == null ? -1 : index.intValue();
    }

    // ------------------------------------------------------------------ cache pins

    private static Object verifiedStore;

    /**
     * The ids this stream's acceptance and census name: each must still hash to its pin, carry its
     * pinned name and show the pinned label in the pinned slot. The label-keyed routing above does not
     * need the ids, but a test that names "the Varrock West banker 2759" must be naming that NPC.
     */
    public static synchronized void verifyCacheBindings() {
        if (verifiedStore == Cache.STORE && verifiedStore != null) return;
        if (Cache.STORE == null || !Cache.isFlatReadOnly()) throw new IllegalStateException("The paired 950 cache is required");
        Properties pins = new Properties();
        try (InputStream in = Native950Bankers.class.getResourceAsStream(PINS)) {
            if (in == null) throw new IllegalStateException("Missing " + PINS);
            pins.load(in);
        } catch (java.io.IOException failure) { throw new IllegalStateException("Unreadable " + PINS, failure); }
        int checked = 0;
        for (String key : pins.stringPropertyNames()) {
            if (key.endsWith(".name") || key.endsWith(".op")) continue;
            String[] parts = key.split("\\.");
            if (parts.length != 2) continue;
            int id = Integer.parseInt(parts[1]);
            boolean object = "object".equals(parts[0]);
            byte[] raw = object ? Cache.STORE.getIndexes()[16].getFile(id >>> 8, id & 255)
                    : Cache.STORE.getIndexes()[18].getFile(id >>> 7, id & 127);
            NativeCacheVerification.requireBinding("Bankers", key, pins.getProperty(key), raw == null ? "" : sha256(raw));
            String name = pins.getProperty(key + ".name");
            String actualName = object ? com.rs.cache.loaders.ObjectDefinitions.getObjectDefinitions(id).name
                    : com.rs.cache.loaders.NPCDefinitions.getNPCDefinitions(id).name;
            if (name != null) NativeCacheVerification.requireBinding("Bankers", key + ".name", name, String.valueOf(actualName));
            String op = pins.getProperty(key + ".op");
            if (op != null) {
                int slot = Integer.parseInt(op.substring(0, op.indexOf(':')));
                String[] labels = object ? com.rs.cache.loaders.ObjectDefinitions.getObjectDefinitions(id).options
                        : com.rs.cache.loaders.NPCDefinitions.getNPCDefinitions(id).menuOptions;
                String actual = labels == null || slot < 1 || slot > labels.length ? null : labels[slot - 1];
                NativeCacheVerification.requireBinding("Bankers", key + ".op", op, slot + ":" + actual);
            }
            checked++;
        }
        if (checked == 0) throw new IllegalStateException(PINS + " pins nothing");
        Native950BankChests.verifyCacheBindings();
        verifiedStore = Cache.STORE;
    }

    static String sha256(byte[] data) {
        try {
            StringBuilder hex = new StringBuilder();
            for (byte value : MessageDigest.getInstance("SHA-256").digest(data)) hex.append(String.format("%02x", value & 255));
            return hex.toString();
        } catch (java.security.NoSuchAlgorithmException impossible) { throw new AssertionError(impossible); }
    }
}
