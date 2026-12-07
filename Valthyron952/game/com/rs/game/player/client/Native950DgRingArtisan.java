package com.rs.game.player.client;
import com.rs.game.player.Player;
import java.util.Arrays;
import java.util.function.IntSupplier;
/** A single saved-tier claim per recipe receipt. One-material rare savings have no established rate. */
final class Native950DgRingArtisan {
    static IntSupplier rolls=()->com.rs.utils.Utils.random(100);
    private Native950DgRingArtisan(){}
    static final class Claim {
        final byte[] state;final int tier;final boolean retains;
        Claim(Player p,boolean roll){state=Native950DgRing.bytes(p);tier=Native950DgRing.passiveTier(p,Native950DgRing.ARTISAN);
            retains=roll&&tier>0&&rolls.getAsInt()<Native950DgRing.SKILLER[tier];}
        int cost(int required){return required-(retains?required/2:0);}
        boolean current(Player p){return tier==Native950DgRing.passiveTier(p,Native950DgRing.ARTISAN)&&Arrays.equals(state,Native950DgRing.bytes(p));}
    }
}
