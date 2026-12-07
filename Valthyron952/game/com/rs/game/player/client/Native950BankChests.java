package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.WorldObject;
import java.io.InputStream;
import java.security.MessageDigest;
import java.util.HashMap;
import java.util.Map;
import java.util.Properties;

/**
 * Common RS3 Wiki Bank chest / Shantay chest variants whose Open or Use option is a full bank service.
 * Deliberately excludes upgrade/quest multilocs whose dedicated owners retain control (Manor Farm 112369,
 * May's caravan 112405, Fort Forinthry amenity children 125115 / 134035 via
 * {@link Native950ConstructionFortAmenities}), and option-less decorative shells.
 * All admitted identities are pinned to the installed OpenRS2 2721 / build 950.1 cache.
 */
public final class Native950BankChests {
    private Native950BankChests() { }
    /** Every pinned ordinary chest id (Bank chest with Use, plus Shantay chest 2693). */
    static final int[] IDS = {
            2693, 4483, 8981, 12985, 20607, 21301, 42192, 43807, 57437, 62691, 79036, 83634, 83954,
            85341, 85342, 86741, 88757, 88835, 89398, 90271, 90978, 90979, 92225, 92692, 92693,
            96537, 96775, 96801, 97884, 100198, 100955, 101084, 102510, 104002, 104435, 106235,
            106679, 107491, 107493, 107495, 107734, 107735, 107736, 114022, 114750, 115427, 118606,
            123725, 124914, 127271, 129031, 129756, 131378, 133358, 134034, 134036, 134037, 134038,
            134039, 134040, 134041, 136464, 141009
    };
    private static Object store;
    private static Properties pins;
    private static final Map<Integer, Boolean> checked = new HashMap<>();

    static boolean listed(int id) { for (int candidate : IDS) if (candidate == id) return true; return false; }

    public static boolean isOrdinaryChest(WorldObject object) {
        if (object == null || !listed(object.getId()) || !pinned(object.getId())) return false;
        com.rs.cache.loaders.ObjectDefinitions definition = object.getDefinitions();
        if (definition == null || !definition.loaded || definition.transforms != null || definition.options == null)
            return false;
        if ("Shantay chest".equals(definition.name)) {
            for (String option : definition.options) if ("Open".equals(option) || "Use".equals(option)) return true;
            return false;
        }
        if (!"Bank chest".equals(definition.name)) return false;
        for (String option : definition.options) if ("Use".equals(option)) return true;
        return false;
    }

    private static synchronized boolean pinned(int id) {
        if (Cache.STORE == null || !Cache.isFlatReadOnly()) return false;
        if (store != Cache.STORE) { store = Cache.STORE; checked.clear(); }
        if (checked.containsKey(id)) return checked.get(id);
        if (pins == null) {
            pins = new Properties();
            try (InputStream in = Native950BankChests.class.getResourceAsStream("/native950/world-bank-chests-950.properties")) {
                if (in == null) throw new IllegalStateException("Missing world bank-chest pins");
                pins.load(in);
            } catch (java.io.IOException failure) { throw new IllegalStateException(failure); }
        }
        boolean valid = false;
        try {
            byte[] bytes = Cache.STORE.getIndexes()[16].getFile(id >>> 8, id & 255);
            if (bytes != null) {
                StringBuilder digest = new StringBuilder();
                for (byte b : MessageDigest.getInstance("SHA-256").digest(bytes)) digest.append(String.format("%02x", b & 255));
                valid = digest.toString().equals(pins.getProperty("object." + id));
            }
        } catch (Exception absent) { valid = false; }
        checked.put(id, valid);
        return valid;
    }

    public static void verifyCacheBindings() {
        for (int id : IDS) if (!isOrdinaryChest(new WorldObject(id, 10, 0, 3215, 3257, 0)))
            throw new IllegalStateException("Common bank-chest cache identity changed: " + id);
    }
}
