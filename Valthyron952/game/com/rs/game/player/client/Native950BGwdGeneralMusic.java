package com.rs.game.player.client;

import com.rs.game.WorldTile;
import com.rs.game.player.Player;

/**
 * BOSSAUTH gwd1: the music of Bandos's Stronghold. Wiki "Bandos's Stronghold" (rev 37133256) infobox
 * {@code music = [[Bandos Battalion]]}; "Bandos Battalion" (rev 36623697) "is a music track that is unlocked in Bandos'
 * Stronghold" (track id 492). The stronghold shares region 11347 with the main hall, whose track is Armageddon
 * (rev 36623696 "unlocked in the main area of the God Wars Dungeon"), and the native region catalogue resolves the whole
 * region from the 910 name table to Armageddon. This class answers the stronghold's own track by tile: the camp behind
 * the gong door (a flood fill of the 950 collision map from 2850,5334 - one walkable span per row, never interleaved
 * with the main hall), the lobby (2857-2862 x 5351-5363) and General Graardor's chamber (2863-2876 x 5353-5371); boss
 * instances resolve through their copied source tiles. Saradomin's Encampment (Strength of Saradomin, region 11602) and
 * Zamorak's Fortress (Zamorak Zoo, region 11603) already resolve correctly per region.
 */
final class Native950BGwdGeneralMusic {
    static final int BANDOS_BATTALION = 492;
    /** Camp rows y = 5315..5364: walkable x span {min, max} (flood fill of cache 2721 from 2850,5334, stopping at walls/doors). */
    private static final int CAMP_Y0 = 5315;
    private static final int[][] CAMP = {
        {2828, 2831}, {2828, 2831}, {2826, 2832}, {2828, 2843}, {2830, 2844}, {2830, 2845}, {2831, 2844}, {2831, 2844}, {2831, 2844}, {2831, 2844},
        {2831, 2844}, {2830, 2844}, {2829, 2844}, {2828, 2844}, {2828, 2845}, {2828, 2847}, {2827, 2847}, {2827, 2848}, {2827, 2849}, {2827, 2850},
        {2826, 2849}, {2827, 2848}, {2827, 2848}, {2827, 2848}, {2828, 2848}, {2828, 2849}, {2828, 2849}, {2827, 2849}, {2836, 2850}, {2834, 2852},
        {2834, 2854}, {2833, 2855}, {2830, 2854}, {2829, 2854}, {2830, 2854}, {2831, 2854}, {2831, 2855}, {2830, 2855}, {2831, 2855}, {2833, 2855},
        {2833, 2854}, {2833, 2855}, {2832, 2856}, {2832, 2855}, {2833, 2854}, {2835, 2855}, {2838, 2855}, {2839, 2855}, {2842, 2855}, {2842, 2845}};

    private Native950BGwdGeneralMusic() { }

    /** True for a source tile inside Bandos's Stronghold (camp, lobby or Graardor's chamber). */
    static boolean stronghold(int x, int y, int plane) {
        if (plane != 0) return false;
        if (x >= 2857 && x <= 2862 && y >= 5351 && y <= 5363) return true;          // lobby
        if (x >= 2863 && x <= 2876 && y >= 5353 && y <= 5371) return true;          // General Graardor's chamber
        int row = y - CAMP_Y0;
        return row >= 0 && row < CAMP.length && x >= CAMP[row][0] && x <= CAMP[row][1];
    }

    /** The regional track a native player hears: Bandos Battalion in the stronghold (and its instances), else {@code fallback}. */
    static Native950RegionMusicCatalog.Track track(Player p, Native950RegionMusicCatalog.Track fallback) {
        if (p == null) return fallback;
        WorldTile at = p;
        Native950BossInstances.Session s = Native950BossInstances.of(p);
        if (s != null) { WorldTile source = Native950BossAreas.sourceOf(s.instance(), p); if (source != null) at = source; }
        if (!stronghold(at.getX(), at.getY(), at.getPlane())) return fallback;
        Native950MusicUi.Row row = Native950MusicUi.row(BANDOS_BATTALION);
        return row == null ? fallback : new Native950RegionMusicCatalog.Track(row.name, row.id, row.archive);
    }
}
