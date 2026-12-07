package com.rs.game.player.client;
import com.rs.cache.Cache;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.player.Skills;
import com.rs.network.protocol.modern950.Native950Protocol.ServerPacket;
import java.nio.file.Paths;
import java.util.concurrent.TimeUnit;

/** Actual encrypted rift Empower drives the cache's ten-minute Memory Overflow entry. */
public final class Native950DivinationOverflowAcceptance {
    static int checks;static long now=1800000000000L;
    static void check(boolean ok,String why){checks++;if(!ok)throw new AssertionError(why);}
    public static void main(String[] args)throws Exception{
        System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");Cache.initFlatReadOnly(Paths.get(args[0]));
        Native950World.getInstance().execute(()->{run();return null;}).get(180,TimeUnit.SECONDS);
        System.out.println("PASS Memory Overflow native display: "+checks+" checks; actual rift Empower, nearby recipients, exact ten-minute timer, refresh, remount and expiry.");System.exit(0);
    }
    static void run()throws Exception{
        Native950DivinationBoosts.clock=()->now;
        Native950Divination.Colony colony=Native950Divination.colony("pale");WorldObject rift=colony.rift();
        try(Native950QuestTestFixture a=new Native950QuestTestFixture("overflow-a",colony.standing(),1);
            Native950QuestTestFixture b=new Native950QuestTestFixture("overflow-b",new WorldTile(3123,3215,0),2);
            Native950QuestTestFixture far=new Native950QuestTestFixture("overflow-far",new WorldTile(3150,3215,0),3)){
            World.spawnObject(rift);Native950Divination.resetRiftPower(rift);
            for(Native950QuestTestFixture f:new Native950QuestTestFixture[]{a,b,far}){f.level(Skills.DIVINATION,99);Native950BuffBar.attach(f.player);Native950BuffBar.bootstrap(f.player);f.drain();check(Native950BuffBar.mounted(f.player),"Buff bar did not mount");}
            a.give(51489,5);a.give(29293,20);a.objectClick(rift,3,rift.getId());a.run(3);a.choose(1);a.run(2); /* SKILLS15 divination: Transcript:Energy rift Empower confirmation */b.run(1);far.run(1);
            check(a.amount(51489)==0&&a.amount(29293)==0&&Native950Divination.riftPowerPercent(rift)==0,"Actual Empower did not spend30 charges/reset rift");
            check(Native950DivinationBoosts.overflow(a.player)&&Native950DivinationBoosts.overflow(b.player)&&!Native950DivinationBoosts.overflow(far.player),"Nearby buff recipients changed");
            for(Native950QuestTestFixture f:new Native950QuestTestFixture[]{a,b}){
                f.drain();check(Native950BuffBar.shown(f.player,32590)==1000,"Wrong ten-minute native duration");check(script(f,4252,32590,1000)&&script(f,10624,32590,1),"Missing exact native timer/toggle");
            }
            check(Native950BuffBar.shown(far.player,32590)<0,"Remote player received native buff");
            a.frames.clear();now+=300000;a.run(1);check(a.frames.stream().noneMatch(f->f.kind==ServerPacket.RUNCLIENTSCRIPT&&Native950QuestTestFixture.be(f.body,f.body.length-4)==4252),"Unchanged buff repeatedly reset countdown");
            Native950BuffBar.bootstrap(a.player);Native950DivinationBoosts.refreshOverflow(a.player);a.drain();check(Native950BuffBar.shown(a.player,32590)==500&&script(a,4252,32590,500),"HUD remount did not restore remaining duration");
            a.frames.clear();a.give(29293,30);a.objectClick(rift,3,rift.getId());a.run(3);a.choose(1);a.run(2);/* SKILLS15 divination: Empower confirmation */check(Native950BuffBar.shown(a.player,32590)==1000&&script(a,4252,32590,1000),"Second overflow failed to reset to ten minutes");
            now+=599999;Native950DivinationBuffs.tick(a.player);check(Native950DivinationBoosts.overflow(a.player)&&Native950BuffBar.shown(a.player,32590)>0,"Buff expired before final millisecond");
            now++;Native950DivinationBuffs.tick(a.player);a.drain();check(!Native950DivinationBoosts.overflow(a.player)&&Native950BuffBar.shown(a.player,32590)==-1&&script(a,10624,32590,0),"Exact expiry did not remove effects/native entry");
            Native950DivinationBoosts.grantOverflow(a.player);a.player.getTemporaryAttributtes().remove(Native950DivinationBoosts.OVERFLOW_KEY);Native950DivinationBuffs.tick(a.player);check(Native950BuffBar.shown(a.player,32590)==-1,"Removed gameplay state retained ghost buff");
            check(Native950BuffBar.route(32590)==Native950BuffBar.ROUTE_DURATION&&Native950BuffBar.side(32590)==Native950BuffBar.SIDE_BUFF,"Cache route changed");
        }finally{Native950DivinationBoosts.clock=com.rs.utils.Utils::currentTimeMillis;World.removeObject(rift);}
    }
    static boolean script(Native950QuestTestFixture f,int id,int... args){for(Native950QuestTestFixture.Frame frame:f.frames){byte[] b=frame.body;if(frame.kind!=ServerPacket.RUNCLIENTSCRIPT||b.length!=args.length*5+5)continue;
        if(Native950QuestTestFixture.be(b,b.length-4)!=id||b[args.length]!=0)continue;boolean same=true;for(int i=0;i<args.length;i++)if(b[i]!='i'||Native950QuestTestFixture.be(b,args.length+1+4*(args.length-i-1))!=args[i])same=false;if(same)return true;}return false;}
}
