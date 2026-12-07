package com.rs.game.player.client;
import com.rs.game.player.Player;
/** Solo wave saves/logout. Scenario modules own entry, safe death and rewards. */
final class Native950BSysWaveMinigames implements Native950BossModule {
 public String key(){return "sys:wave-minigames";}
 public String logoutRequest(Player p){return Native950BossWaves.logoutRequest(p);}
 public void onLogout(Player p){Native950BossWaves.onLogout(p);}
 public void onLogin(Player p){Native950BossWaves.onLogin(p);}
 public void onPlayerDeath(Player p){Native950BossWaves.died(p);}
 public void worldCleared(){Native950BossWaves.worldCleared();}
 public void worldTick(){Native950BossWaves.tick();}
}