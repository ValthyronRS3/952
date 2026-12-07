package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.player.Player;
import com.rs.network.protocol.modern950.Native950PlayerMasks;
import com.rs.utils.Utils;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import java.nio.file.Paths;
import java.util.concurrent.TimeUnit;

/** Cache pins, encrypted actual-menu clicks and native entity-mask bytes; no account or listener. */
public final class Native950EmotesAcceptance {
    private static int checks;
    private static void check(boolean ok,String why){checks++;if(!ok)throw new AssertionError(why);}
    public static void main(String[] args)throws Exception {
        if(args.length!=1)throw new IllegalArgumentException("Usage: Native950EmotesAcceptance <950-cache>");
        System.setProperty(Native950World.SPAWNS_PROPERTY,"false");
        System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");
        Cache.initFlatReadOnly(Paths.get(args[0]));Native950Emotes.verify();
        Native950World.getInstance().execute(()->{run();return null;}).get(120,TimeUnit.SECONDS);
        System.out.println("PASS base emotes: "+checks+" checks over22 encrypted menu routes, native masks and rejection gates");
    }
    private static void run() {
        try(Native950ProductionUiAcceptance.Fixture f=new Native950ProductionUiAcceptance.Fixture()) {
            Player p=f.player;
            check(p.getInterfaceManager().getInterfaceParentId(590)==((1477<<16)|410),"current Emotes root host");
            p.getAppearence().setMale(true);
            int[] sequences={855,856,858,859,857,14001,2113,862,864,861,2109,2111,866,2106,2107,2108,860,1374,2105,2110,865,2112};
            for(int row=0;row<22;row++) {
                clear(p);f.nativeButton(590,11,row,-1);f.drain();
                check(p.getNextAnimation()!=null&&p.getNextAnimation().getIds()[0]==sequences[row],"authored sequence for row"+row);
                check(p.getEmotesManager().isDoingEmote(),"emote action cooldown"+row);
                long refused=Native950EntityMasks.refusals();
                Native950PlayerMasks.Builder builder=Native950EntityMasks.playerMasks(p);
                check(builder!=null&&Native950EntityMasks.refusals()==refused,"entity mask admitted"+row);
                byte[] body=Native950PlayerMasks.encode(builder.build());
                check((body[0]&8)!=0&&body.length>=10,"native animation mask bit"+row);
                // Parser0x14012CBCD: four BE animation-smarts then the unchanged speed byte.
                int at=body.length-9;
                for(int slot=0;slot<4;slot++)check(((body[at+slot*2]&255)<<8|(body[at+slot*2+1]&255))==sequences[row],"four native sequence slots"+row);
                check(body[body.length-1]==0,"native animation speed");
                if(row==17)check(p.getNextGraphics1()!=null&&p.getNextGraphics1().getId()==1702,"Blow Kiss effect");
                p.resetMasks();f.nativeButton(590,11,row,-1);check(p.getNextAnimation()==null,"repeat click waits for emote"+row);
            }
            clear(p);f.nativeButton(590,11,22,-1);check(p.getNextAnimation()==null,"advanced row stays unavailable");
            clear(p);f.nativeButton(590,11,-1,-1);check(p.getNextAnimation()==null,"static forged slot refused");
            clear(p);f.nativeButton(590,8,0,-1);check(p.getNextAnimation()==null,"stale947 component refused");
            clear(p);f.nativeButton(590,11,0,995);check(p.getNextAnimation()==null,"item-bearing click refused");
            clear(p);click(f,0,2);check(p.getNextAnimation()==null,"unrelated second option refused");
            clear(p);p.lock();f.nativeButton(590,11,0,-1);check(p.getNextAnimation()==null&&p.isLocked(),"locked action preserved");p.unlock();
            clear(p);p.setAttackedByDelay(Utils.currentTimeMillis());f.nativeButton(590,11,0,-1);check(p.getNextAnimation()==null,"incoming combat refused");p.setAttackedByDelay(0);
            clear(p);p.setAttackingDelay(Utils.currentTimeMillis());f.nativeButton(590,11,0,-1);check(p.getNextAnimation()==null,"outgoing combat refused");p.setAttackingDelay(0);
            clear(p);p.setActive(false);f.nativeButton(590,11,0,-1);check(p.getNextAnimation()==null,"inactive player refused");p.setActive(true);
            clear(p);p.getAppearence().setMale(false);f.nativeButton(590,11,2,-1);check(p.getNextAnimation()==null,"female Curtsy is not mislabelled Bow");
            click(f,2,2);check(p.getNextAnimation()!=null&&p.getNextAnimation().getIds()[0]==858,"female second option is authored Bow");
            clear(p);p.getInterfaceManager().unregisterNativeOpen(590);f.nativeButton(590,11,0,-1);check(p.getNextAnimation()==null,"closed mount refuses stale click");f.drain();
        }
    }
    private static void clear(Player p){p.resetMasks();p.getEmotesManager().setNextEmoteEnd(-1);}
    private static void click(Native950ProductionUiAcceptance.Fixture f,int slot,int option) {
        int hash=(590<<16)|11;ByteBuf b=Unpooled.buffer(10);b.writeByte(((option==1?18:122)+f.clientCipher.getAsInt())&255);
        b.writeMedium(-1);b.writeByte(hash>>>16);b.writeByte(hash>>>24);b.writeByte(hash);b.writeByte(hash>>>8);b.writeShort(slot);f.send(b);
    }
}
