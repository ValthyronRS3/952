package com.rs.game.player.client;

import com.rs.game.WorldTile;
import com.rs.game.player.Player;
import java.util.*;

/**
 * BOSSAUTH elite: the music of an elite-dungeon run. The session's region-music source (re-evaluated every tick) asks
 * {@link #track}; members of an elite-dungeon instance get the track of the boss fight they stand in, else of the dungeon
 * section, from {@code bosses/<key>/music.tsv} (every row cites its music-track page). Areas the wiki does not place keep
 * the caller's fallback (no regional track exists in these instances). A '-' track clears the music (the Ambassador's
 * dying monologue). Never throws into the session tick.
 */
final class Native950BossEliteDungeonsMusic {
    static final String ED1 = "temple-of-aminishi", ED2 = "dragonkin-laboratory", ED3 = "the-shadow-reef";
    private static final Map<String, Map<String, String>> AREAS = new HashMap<String, Map<String, String>>();
    private static final Map<String, Native950RegionMusicCatalog.Track> TRACKS = new HashMap<String, Native950RegionMusicCatalog.Track>();
    private Native950BossEliteDungeonsMusic() { }

    static synchronized Map<String, String> table(String key) {
        Map<String, String> t = AREAS.get(key);
        if (t != null) return t;
        t = new HashMap<String, String>();
        for (Map<String, String> row : Native950BossDataTable.load(key, "music.tsv")) {
            Native950BossDataTable.required(row, "page");
            if (!Native950BossDataTable.required(row, "revid").matches("[0-9]+")) throw new IllegalArgumentException("Uncited music row " + row);
            t.put(Native950BossDataTable.required(row, "area"), Native950BossDataTable.required(row, "track"));
        }
        t = Collections.unmodifiableMap(t);
        AREAS.put(key, t);
        return t;
    }

    /** The cache's own track (enum 1345 name -> id, Native950MusicUi row -> archive); null when the name is unknown. */
    static synchronized Native950RegionMusicCatalog.Track resolve(String name) {
        if (TRACKS.containsKey(name)) return TRACKS.get(name);
        int id = Native950QuestPresentation.trackId(name);
        Native950MusicUi.Row row = id < 0 ? null : Native950MusicUi.row(id);
        Native950RegionMusicCatalog.Track t = row == null ? null : new Native950RegionMusicCatalog.Track(row.name, row.id, row.archive);
        TRACKS.put(name, t);
        return t;
    }

    static Native950RegionMusicCatalog.Track track(Player p, Native950RegionMusicCatalog.Track fallback) {
        try {
            Native950BossInstances.Session s = p == null ? null : Native950BossInstances.of(p);
            if (s == null) return fallback;
            String key = s.key();
            if (!ED1.equals(key) && !ED2.equals(key) && !ED3.equals(key)) return fallback;
            String area = area(key, p);
            String name = area == null ? null : table(key).get(area);
            if (name == null) return fallback;
            if ("-".equals(name)) return null;
            Native950RegionMusicCatalog.Track t = resolve(name);
            return t == null ? fallback : t;
        } catch (RuntimeException unexpected) {
            return fallback;
        }
    }

    /**
     * The music area of a run member: the boss room they stand in while its fight runs or after its defeat (only the
     * Ambassador's death clears the track - "the only boss from the first three elite dungeons to not play a jingle upon
     * defeat. Instead, the current track that is playing is cleared"; the others keep theirs), else a placed dungeon
     * section, else null.
     */
    static String area(String key, Player p) {
        Native950BossModule m = Native950BossRegistry.module(key);
        if (m instanceof Native950BTempleOfAminishi) {
            Native950AminishiRun r = ((Native950BTempleOfAminishi) m).of(p);
            return r == null ? null : temple(r, p);
        }
        if (m instanceof Native950BDragonkinLaboratory) {
            Native950LaboratoryRun r = ((Native950BDragonkinLaboratory) m).of(p);
            if (r == null) return null;
            if (fought(r.astellarn, p)) return "astellarn";
            if (fought(r.verak, p)) return "verak-lith";
            if (fought(r.dragon, p)) return r.dragon.done || r.dragon.phase >= 3 ? "black-stone-dragon-unleashed" : "black-stone-dragon";
            return null;
        }
        if (m instanceof Native950BTheShadowReef) {
            Native950ShadowReefRun r = ((Native950BTheShadowReef) m).of(p);
            if (r == null) return null;
            if (fought(r.leviathan, p)) return "leviathan";
            if (fought(r.taraket, p)) return "taraket";
            Native950ShadowReefAmbassador a = r.ambassador;
            if (fought(a, p)) return a.done ? "ambassador-dead" : "ambassador";
            return null;
        }
        return null;
    }

    static String temple(Native950AminishiRun r, Player p) {
        Native950AminishiSeiryu s = r.seiryu;
        if (s != null && s.f != null && (s.started || s.down || s.done) && s.arena(s.f).contains(p))
            return s.done || !s.down && s.knockdowns > 0 ? "seiryu-second" : s.down ? "seiryu-down" : "seiryu";
        Native950AminishiGuardian g = r.guardian;
        if (g != null && g.f != null && (g.started || g.done) && g.arena(g.f).contains(p)) return "sanctum-guardian";
        Native950AminishiMasuta ma = r.masuta;
        if (ma != null && ma.f != null && (ma.started || ma.done) && ma.arena(ma.f).contains(p)) return "masuta";
        WorldTile src = r.source(p);
        if (src.getPlane() == 0) return "section1";
        if (in(src, 4696, 9120, 4823, 9311)) return "section2";
        if (in(src, 4480, 9024, 4671, 9151)) return "section3";
        if (in(src, 4608, 9152, 4671, 9279)) return "section4";
        return null;
    }

    /** In the boss's room while its fight runs or after its defeat. */
    static boolean fought(Native950LaboratoryBoss b, Player p) { return b != null && b.f != null && (b.started || b.done) && b.arena(b.f).contains(p); }
    static boolean fought(Native950ShadowReefBoss b, Player p) { return b != null && b.f != null && (b.started || b.done) && b.arena(b.f).contains(p); }
    private static boolean in(WorldTile t, int x0, int y0, int x1, int y1) { return t.getX() >= x0 && t.getX() <= x1 && t.getY() >= y0 && t.getY() <= y1; }
}
