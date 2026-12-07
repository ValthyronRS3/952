package com.rs.game.player.client;
import com.rs.game.WorldObject;
import com.rs.game.player.Player;
/** Login publication and viewer-specific matching only; encounter modules own the actions. */
final class Native950BSysLairState implements Native950BossModule {
    public String key(){return "sys:lair-state";}
    public int[] objectIds(){return Native950BossLairState.objects();}
    public void verifyCacheBindings(){Native950BossLairState.verify();}
    public void onLogin(Player p){Native950BossLairState.publish(p);}
    public void onLogout(Player p){Native950BossLairState.onLogout(p);}
    public boolean matches(WorldObject o,int clickedId,Player p){return Native950BossLairState.matches(o,clickedId,p);}
}