package com.rs.game.player.client;
import com.rs.cache.Cache;import com.rs.game.*;import com.rs.game.player.*;import com.rs.game.player.controllers.Controller;import java.nio.file.Paths;import java.util.*;import java.util.concurrent.TimeUnit;
public final class Native950AchievementFaladorClimbsAcceptance {
    static int checks;
    static void check(boolean b,String why){checks++;if(!b)throw new AssertionError(why);}
    static boolean marked(Player p,int id){return Native950AchievementEvents.decode(Native950FeatureState.stored(p).get(301)).containsKey(id<<16);}
    static WorldObject object(int[]r){return Native950AchievementRegionalCraftAcceptance.object(r[0],r[3],r[4],r[5]);}
    static void clear(Player p,int id){TreeMap<Integer,Integer> m=Native950AchievementEvents.decode(Native950FeatureState.stored(p).get(301));m.remove(id<<16);Native950FeatureState.put(p,301,Native950AchievementEvents.encode(m));Native950AchievementEvents.publish(p);}
    static void run()throws Exception{
        Native950AchievementFaladorClimbs.verify();Native950ObjectDestinations.verifyCacheBindings();
        Native950QuestTestFixture f=new Native950QuestTestFixture("falclimb",new WorldTile(2968,3348,0));
        try{
            for(int group=0;group<2;group++)for(int[]r:group==0?Native950AchievementFaladorClimbs.CASTLE:Native950AchievementFaladorClimbs.GUILD){int task=group==0?655:683;WorldObject o=object(r);clear(f.player,task);f.level(Skills.MINING,60);f.approach(o);f.objectClick(o,1,o.getId());check(!marked(f.player,task),"Click/start is not completed arrival "+task);f.run(7);check(marked(f.player,task)&&Native950Achievements.complete(f.player,task),"Actual cache climb awards "+task+" at "+o);check(f.player.getPlane()==(group==0?3:0),"Actual target plane");if(group==1)check(f.player.getX()==r[6]&&f.player.getY()==r[7],"Exact underground ladder arrival");f=f.relog("falclimb");check(marked(f.player,task),"Whole-codec task persistence "+task);}
            WorldObject guild=object(Native950AchievementFaladorClimbs.GUILD[3]);clear(f.player,683);f.level(Skills.MINING,59);f.approach(guild);f.objectClick(guild,1,guild.getId());f.run(7);check(!marked(f.player,683)&&f.player.getY()<6400,"Visible Mining59 refuses entry and task");f.player.getSkills().setLevelWithoutRefresh(Skills.MINING,60);f.objectClick(guild,1,guild.getId());f.run(7);check(marked(f.player,683)&&f.player.getSkills().getLevelForXp(Skills.MINING)==59,"Real ladder accepts visible60 boost with base59");
            for(int mode=0;mode<7;mode++){
                clear(f.player,683);f.level(Skills.MINING,60);f.player.getControlerManager().forceStop();f.approach(guild);
                if(mode==4){TreeMap<Integer,Integer> full=new TreeMap<>();for(int i=1;i<=Native950AchievementEvents.MAX_ENTRIES;i++)full.put(i,1);Native950FeatureState.put(f.player,301,Native950AchievementEvents.encode(full));}
                f.objectClick(guild,1,guild.getId());f.run(1);check(!marked(f.player,683),"One tick delayed ladder has not arrived");WorldTile queued=f.player.getNextWorldTile();check(queued!=null,"Actual delayed ladder schedules its movement");
                if(mode==0)f.player.setNextWorldTile(new WorldTile(queued));
                if(mode==1)f.player.setNextWorldTile(null);
                if(mode==2)f.player.getControlerManager().startControler(new Controller(){public void start(){}});
                if(mode==3)World.spawnObject(new WorldObject(guild));
                if(mode==5){f.player.setNextWorldTile(new WorldTile(3200,3200,0));}
                if(mode==6)f=f.relog("falclimb");
                f.run(7);check(!marked(f.player,683),"Replaced/cancelled/controller/source/full journal/unrelated/logout cannot award "+mode);f.player.getControlerManager().forceStop();if(mode==3)World.removeObject(World.getObjectWithType(guild,guild.getType()));if(mode==4)Native950FeatureState.put(f.player,301,null);
            }
            clear(f.player,655);f.move(2982,3351,3);check(!marked(f.player,655),"Unrelated teleport to castle roof cannot award climb");
            clear(f.player,683);f.level(Skills.MINING,60);f.approach(guild);Native950FeatureState before=Native950FeatureState.stored(f.player);f.player.addFireImmune(600000);Native950FeatureState captured=Native950FeatureState.capture(f.player),base=captured.with(Native950PotionTimers.TAG,null);int timer=Native950AchievementMoleEntryAcceptance.size(captured)-Native950AchievementMoleEntryAcceptance.size(base);TreeMap<Integer,Integer> rows=Native950AchievementEvents.decode(base.get(301));rows.put(683<<16,1);int growth=Native950AchievementMoleEntryAcceptance.size(base.with(301,Native950AchievementEvents.encode(rows)))-Native950AchievementMoleEntryAcceptance.size(base);check(timer>0&&growth>0,"Live timer and climb task need separate saved bytes");Native950AchievementMoleEntryAcceptance.fill(base,timer+growth-1).commit(f.player);f.objectClick(guild,1,guild.getId());f.run(7);check(f.player.getY()>6400&&!marked(f.player,683),"Actual arrival cannot grant task outside full live save envelope");before.commit(f.player);
        }finally{f.player.getControlerManager().forceStop();f.close();}
        System.out.println("PASS Native950AchievementFaladorClimbsAcceptance "+checks+" checks,7 actual castle/guild climbs,boosted gate,encrypted inputs and7 full-codec relogs");
    }
    public static void main(String[]args){try{System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");Cache.initFlatReadOnly(Paths.get(args[0]));Native950World.getInstance().manualTicksForTest(true);Native950World.getInstance().execute(()->{run();return null;}).get(300,TimeUnit.SECONDS);System.exit(0);}catch(Throwable t){t.printStackTrace();System.exit(1);}}
}
