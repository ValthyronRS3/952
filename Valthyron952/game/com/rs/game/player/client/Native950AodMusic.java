package com.rs.game.player.client;

import com.rs.game.player.Player;

/**
 * BOSSAUTH zaros: the Angel of Death arena's music. Wiki "Angel of Death (Prelude)" (track 1372, hint "This track unlocks
 * prior to fight with Nex - Angel of Death") plays before the fight and "Angel of Death" (track 1373, "This track unlocks
 * during fight with Nex - Angel of Death") once the flowing energy is interrupted; Nex, Angel of Death update history
 * (22 July 2019): "The two music tracks for Angel of Death are now unlocked on entry to the arena." The arena's source
 * region (11292) has no regional track in the 950 catalogue, so the session's regional lookup asks this first.
 */
final class Native950AodMusic {
    static final int PRELUDE = 1372, FIGHT = 1373;
    private Native950AodMusic() { }

    /** The track for a player inside an AoD instance; anyone else keeps the regional track. */
    static Native950RegionMusicCatalog.Track track(Player p, Native950RegionMusicCatalog.Track regional) {
        Native950BossInstances.Session s = p == null ? null : Native950BossInstances.of(p);
        if (s == null || !Native950BNexAngelOfDeath.KEY.equals(s.key()) || Native950Instances.of(p) != s.instance()) return regional;
        Native950BossModule m = Native950BossRegistry.module(Native950BNexAngelOfDeath.KEY);
        Native950AodRun run = m instanceof Native950BNexAngelOfDeath ? ((Native950BNexAngelOfDeath) m).of(p) : null;
        Native950MusicUi.Row row = Native950MusicUi.row(run != null && run.started ? FIGHT : PRELUDE);
        return row == null ? regional : new Native950RegionMusicCatalog.Track(row.name, row.id, row.archive);
    }

    /** Both tracks unlock on entry to the arena. */
    static void unlock(Player p) {
        for (int id : new int[]{PRELUDE, FIGHT}) { Native950MusicUi.Row row = Native950MusicUi.row(id); if (row != null) Native950MusicPlayer.unlock(p, row.id, row.name); }
    }
}
