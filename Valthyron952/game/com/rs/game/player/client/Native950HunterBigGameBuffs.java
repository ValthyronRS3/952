package com.rs.game.player.client;
import com.rs.game.player.Player;
import java.util.Arrays;
/** Original nine species-specific BGH hiding debuffs; tag193 is authoritative and expires in real time. */
public final class Native950HunterBigGameBuffs {
    private Native950HunterBigGameBuffs(){}
    private static final Object KEY=new Object();
    static final int[] STRUCTS={30522,30758,30759,30821,30828,30964,31386,31562,31918};
    static final String[] NAMES={"Arcane apoterrasaur","Scimitops","Bagrada rex","Spicati apoterrasaur","Asciatops","Corbicula rex","Oculi apoterrasaur","Malletops","Pavosaurus rex"};
    private static final class View {
        byte[] saved;Native950HunterBigGameState.State state;final long[] expiry=new long[9],sync=new long[9];
    }
    static void tick(Player p){
        if(p==null||!Native950BuffBar.mounted(p))return;
        byte[] raw=Native950FeatureState.stored(p).get(Native950HunterBigGameState.TAG);
        View v=(View)p.getTemporaryAttributtes().get(KEY);if(v==null){if(raw==null)return;v=new View();p.getTemporaryAttributtes().put(KEY,v);}
        if(v.state==null||!Arrays.equals(raw,v.saved)){v.saved=raw==null?null:raw.clone();v.state=Native950HunterBigGameState.decode(raw);}
        long now=Native950HunterBigGame.clock.getAsLong();
        for(int i=0;i<9;i++){
            Native950HunterBigGame.Session session=v.state.valid?v.state.sessions.get(NAMES[i]):null;
            long expiry=session!=null&&session.huntsLeft==0?session.hidingUntil:0;
            if(expiry<=now){Native950BuffBar.clear(p,STRUCTS[i]);v.expiry[i]=0;v.sync[i]=now;continue;}
            if(v.expiry[i]!=expiry||Native950BuffBar.shown(p,STRUCTS[i])<0||now<v.sync[i]||now-v.sync[i]>=60000){
                // ceil to a server tick; only the actual one-hour remainder is exposed, never a fresh hour on login.
                long remaining=Math.min(Native950HunterBigGame.COOLDOWN_MS,expiry-now);int ticks=(int)((remaining+599)/600);
                Native950BuffBar.until(p,STRUCTS[i],Native950Abilities.clock(p)+ticks);v.expiry[i]=expiry;v.sync[i]=now;
            }
        }
    }
}
