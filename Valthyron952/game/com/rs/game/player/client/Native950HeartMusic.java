package com.rs.game.player.client;

import com.rs.game.player.Player;

/**
 * BOSSAUTH heart: the Heart of Gielinor generals' boss tracks play inside their boss instances only.
 *
 * <p>Wiki "Heart of Gielinor" (revid 37187608): "the Dragon Rider / Helwyr's Hymn / Song of the Furies music track is
 * unlocked upon entering the boss instance"; the track pages: "Dragon Rider is a music track unlocked in the Heart of Gielinor
 * by entering the boss battle with Vindicta &amp; Gorvek" (likewise Helwyr's Hymn with Helwyr, Song of the Furies with the Twin
 * Furies). Cache 950: enum 1345 names tracks 1314 / 1312 / 1313 "Dragon Rider" / "Helwyr's Hymn" / "Song of the Furies",
 * enum 1351 maps them to archives 21485 / 21050 / 21211 ({@link Native950MusicUi#row}).
 *
 * <p>The session's regional music asks {@link #track} for every region lookup: a player standing inside one of these three
 * boss instances hears the general's track (and unlocks it, as any regional track); everyone else - including a player in
 * the general's antechamber, which shares the boss arena's 64x64 map square - keeps the regional catalog's choice. Gregorovic
 * (owner telos) plays track 1315 "Gregorovic" the same way (added at merge, telos report section 8).
 */
final class Native950HeartMusic {
    private Native950HeartMusic() { }

    /** The general's music track id (enum 1345/1351), or -1 for any other boss key. */
    static int trackId(String key) {
        if ("vindicta-gorvek".equals(key)) return 1314; // Dragon Rider
        if ("helwyr".equals(key)) return 1312; // Helwyr's Hymn
        if ("twin-furies".equals(key)) return 1313; // Song of the Furies
        if ("gregorovic".equals(key)) return 1315; // BOSSAUTH telos (merged by the coordinator): "Gregorovic", archive 21334 (wiki Heart of Gielinor rev 37187608)
        return -1;
    }

    /** The track to play for {@code p}: the general's inside his boss instance, otherwise {@code fallback}. */
    static Native950RegionMusicCatalog.Track track(Player p, Native950RegionMusicCatalog.Track fallback) {
        Native950BossInstances.Session s = p == null ? null : Native950BossInstances.of(p);
        int id = s == null ? -1 : trackId(s.key());
        if (id < 0 || s.instance() == null || Native950BossAreas.sourceOf(s.instance(), p) == null) return fallback;
        Native950MusicUi.Row row = Native950MusicUi.row(id);
        return row == null ? fallback : new Native950RegionMusicCatalog.Track(row.name, row.id, row.archive);
    }

    /** Startup check: the three rows exist in the 950 music catalog. */
    static void verify() {
        for (String key : new String[]{"vindicta-gorvek", "helwyr", "twin-furies", "gregorovic"})
            if (Native950MusicUi.row(trackId(key)) == null) throw new IllegalStateException("Heart music track " + trackId(key) + " missing for " + key);
    }
}
