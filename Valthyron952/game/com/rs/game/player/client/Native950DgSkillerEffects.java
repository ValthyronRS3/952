package com.rs.game.player.client;
import com.rs.game.Hit;
import com.rs.game.player.Player;
import com.rs.utils.Utils;
import java.util.Arrays;
import java.util.function.IntSupplier;

/** Earned passive skiller roles, quoted once for the actual receipt (never for a menu preview). */
final class Native950DgSkillerEffects {
    private Native950DgSkillerEffects() { }
    static IntSupplier rolls=()->Utils.random(100);
    static final class Claim {
        final Player player;final int role,percent;final byte[] saved;final boolean extra;
        Claim(Player p,int role,boolean roll){player=p;this.role=role;percent=Native950DgRing.skillerPercent(p,role);saved=Native950DgRing.bytes(p);extra=roll&&percent>0&&rolls.getAsInt()<percent;}
        boolean current(){return percent==Native950DgRing.skillerPercent(player,role)&&Arrays.equals(saved,Native950DgRing.bytes(player));}
    }
    static Claim gather(Player p){return new Claim(p,Native950DgRing.GATHERER,true);}
    /** Only explicitly identified skill failures call this; puzzle hazards and combat do not. */
    static int failureDamage(Player p,int damage){
        int result=Math.max(0,damage);
        result-=(int)((long)result*Native950DgRing.skillerPercent(p,Native950DgRing.GATHERER)/100);
        result-=(int)((long)result*Native950DgRing.skillerPercent(p,Native950DgRing.ARTISAN)/100);
        return result;
    }
    static void hurt(Player p,double fraction){p.applyHit(new Hit(p,failureDamage(p,(int)(p.getMaxHitpoints()*fraction)),Hit.HitLook.REGULAR_DAMAGE));}
}
