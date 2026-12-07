package com.rs.game.player.client;
import com.rs.game.player.Player;
/** Native calendar and soft-reset owner; no wall-clock combat timers. */
final class Native950BSysRotations implements Native950BossModule {
    public String key(){return Native950BossEnrage.OWNER;}
    public void onLogin(Player p){Native950BossEnrage.onLogin(p);}
}
