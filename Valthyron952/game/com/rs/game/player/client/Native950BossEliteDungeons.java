package com.rs.game.player.client;

import com.rs.game.WorldTile;
import com.rs.game.player.Player;

import java.util.List;

/**
 * BOSSES foundation (C0 skeleton; the elite-dungeons wave-8 pre-step fills; API fixed now, FOUNDATION 2.26): Elite
 * Dungeon runs (story/normal mode, solo or group, checkpoints) for Temple of Aminishi, Dragonkin Laboratory and The
 * Shadow Reef.
 *
 * <p><b>C0 behaviour.</b> Every entry throws "elite-dungeons not landed".
 */
final class Native950BossEliteDungeons {
    enum Mode { STORY, NORMAL }

    private static IllegalStateException notLanded() { return new IllegalStateException("elite-dungeons not landed"); }

    static final class Run {
        private Run() { }
        Native950BossInstances.Session session() { throw notLanded(); }
        List<Player> group() { throw notLanded(); }
        Mode mode() { throw notLanded(); }
        boolean solo() { throw notLanded(); }
        void checkpoint(WorldTile source) { throw notLanded(); }
    }

    private Native950BossEliteDungeons() { }

    static Run start(List<Player> group, String key, Mode mode) { throw notLanded(); }
    static Run of(Player p) { throw notLanded(); }
}
