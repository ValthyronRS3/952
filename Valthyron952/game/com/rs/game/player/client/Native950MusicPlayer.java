package com.rs.game.player.client;

import com.rs.game.player.Player;
import java.util.Arrays;
import java.util.Set;
import java.util.TreeSet;

/**
 * Unlocked music tracks.
 *
 * <p>Keyed by the cache's own track id, which is the same id {@link Native950RegionMusicCatalog}
 * resolves from a region's music names, so the unlock list and the played track agree by
 * construction. A track unlocks the first time the region plays it, exactly like the retail
 * "You have unlocked the music track" popup. Persisted by the version-5 music block.
 */
public final class Native950MusicPlayer {
    private static final Object KEY = new Object();
    public static final int MAX_TRACKS = 2048;

    private Native950MusicPlayer() { }

    @SuppressWarnings("unchecked")
    private static Set<Integer> unlocked(Player p) {
        Object value = p.getTemporaryAttributtes().get(KEY);
        if (!(value instanceof Set)) {
            value = new TreeSet<Integer>();
            p.getTemporaryAttributtes().put(KEY, value);
        }
        return (Set<Integer>) value;
    }

    /** Records a track the player has heard. Returns true when it was newly unlocked. */
    public static boolean unlock(Player p, int trackId, String name) {
        if (p == null || !p.isNative950() || trackId < 0 || trackId > 32767) return false;
        if (unlocked(p).size() >= MAX_TRACKS || !unlocked(p).add(trackId)) return false;
        p.sendMessage("You have unlocked the music track: " + (name == null ? "track " + trackId : name) + ".");
        return true;
    }

    public static int count(Player p) { return p == null ? 0 : unlocked(p).size(); }

    public static boolean isUnlocked(Player p, int trackId) { return p != null && unlocked(p).contains(trackId); }

    /** Ascending, duplicate-free track ids. */
    public static int[] snapshot(Player p) {
        Set<Integer> set = unlocked(p);
        int[] out = new int[set.size()];
        int index = 0;
        for (int value : set) out[index++] = value;
        return out;
    }

    /** Out-of-range or duplicate entries are dropped, never thrown on. */
    public static int[] validateSnapshot(int[] values) {
        if (values == null || values.length > MAX_TRACKS) return new int[0];
        int[] copy = values.clone();
        Arrays.sort(copy);
        int kept = 0;
        for (int value : copy) {
            if (value < 0 || value > 32767) continue;
            if (kept == 0 || copy[kept - 1] != value) copy[kept++] = value;
        }
        return Arrays.copyOf(copy, kept);
    }

    public static void restore(Player p, int[] values) {
        Set<Integer> set = unlocked(p);
        set.clear();
        for (int value : validateSnapshot(values)) set.add(value);
    }
}
