package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.GeneralRequirementMap;
import com.rs.cache.loaders.rs3.RS3ClientScriptMap;
import com.rs.game.*;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.client.ui.Native950Bindings;
import com.rs.network.protocol.modern950.Native950Packets;
import com.rs.utils.Utils;
import java.io.*;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.TimeUnit;

/** Encrypted rest/musician/title controls, real processed world ticks and full saved-character reload.
 * Travel, a headless ribbon bootstrap, refusal-only clock gaps and envelope exhaustion are fixtures.
 */
public final class Native950AchievementRestAcceptance {
    static int checks;
    static final WorldTile HOME=new WorldTile(3217,3257,0);
    static void check(boolean b,String s){checks++;if(!b)throw new AssertionError(s);}
    static void tick(int n){Native950BossSeamAcceptance.tick(n);}
    static int minutes(Player p){return Native950AchievementRest.minutes(p);}
    static boolean done(Player p){Native950Achievements.refresh(p);return Native950Achievements.complete(p,3263);}
    static Native950AgilityRest.RestAction action(Player p){check(p.getActionManager().getAction() instanceof Native950AgilityRest.RestAction,"Actual RestAction owns resting");return (Native950AgilityRest.RestAction)p.getActionManager().getAction();}
    static void orb(Native950BossSeamAcceptance.Client a){a.button(1465,15,2,-1,-1);tick(1);}
    static Native950AgilityRest.RestAction start(Native950BossSeamAcceptance.Client a){orb(a);check(a.player.isResting(),"Encrypted orb starts resting");return action(a.player);}
    static void stop(Native950BossSeamAcceptance.Client a){orb(a);check(!a.player.isResting(),"Encrypted orb stops resting");}
    static void title(Native950BossSeamAcceptance.Client a){
        List<Native950Packets.Packet> ribbon=Arrays.asList(Native950Packets.openSub(1477,65,1431,true));
        Native950World.mirrorBootstrapInterfaces(a.player,ribbon);for(Native950Packets.Packet packet:ribbon)a.channel.write(packet);
        a.button(1431,0,1,1,-1);tick(1);a.button(1477,715,1,19,-1);tick(1);
        check(a.player.getVarsManager().getBitValue(673)==3,"Encrypted Titles page opens");
        RS3ClientScriptMap titles=RS3ClientScriptMap.getMap(5991);int row=-1;
        for(int i=0;i<titles.getSize();i++)if(titles.getIntValue(i)==47074)row=i;
        check(row==616&&GeneralRequirementMap.getMap(47074).getStringValue(2533).equals("the Breaktaker"),"Paired cache title identity");
        int grid=RS3ClientScriptMap.getMap(5961).getIntValue(GeneralRequirementMap.getMap(47074).getIntValue(2532))&65535;
        a.button(1311,grid,1,row*3,-1);tick(1);a.button(1311,478,1,-1,-1);tick(1);
    }
    static Native950BossSeamAcceptance.Client login(Native950World w,Native950Content content,Native950SaveStore store,NPC banker,int seed)throws Exception{
        return new Native950BossSeamAcceptance.Client(w,"rest-achieve",1,new int[]{seed,3,7,11},HOME,content,store,banker);
    }
    static void release(Native950World w,Native950BossSeamAcceptance.Client a){w.releaseForTest(a.session);a.released=true;}
    static int size(Player p)throws Exception{ByteArrayOutputStream bytes=new ByteArrayOutputStream();Native950FeatureState.stored(p).encode(new DataOutputStream(bytes));return bytes.size();}
    static void full(Native950World w,Native950Content content,Native950SaveStore store,NPC banker)throws Exception{
        Native950BossSeamAcceptance.Client a=new Native950BossSeamAcceptance.Client(w,"rest-full",2,new int[]{43,5,7,9},HOME,content,store,banker);tick(1);
        List<Integer> filler=new ArrayList<>();int remain=Native950FeatureState.MAX_BYTES-size(a.player),tag=64000;
        while(remain>=6){int length=Math.min(Native950FeatureState.MAX_FIELD_BYTES,remain-6),residual=remain-6-length;if(residual>0&&residual<6)length-=6-residual;
            Native950FeatureState.put(a.player,tag,new byte[length]);filler.add(tag++);remain-=length+6;}
        check(remain==0&&size(a.player)==Native950FeatureState.MAX_BYTES,"Exact full optional envelope fixture");
        start(a);tick(200);check(minutes(a.player)==0&&!done(a.player)&&a.player.getVarsManager().getBitValue(52751)==0,"Rejected minute save cannot publish progress");
        check(a.said("achievement progress could not be saved"),"Failed minute save reports failure");
        for(int id:filler)Native950FeatureState.put(a.player,id,null);
        tick(100);check(minutes(a.player)==1,"Later actually rested minute saves after capacity is available");stop(a);
        a.healthy("rest full envelope");release(w,a);
    }
    static void run(Native950World w,Native950SaveStore store)throws Exception{
        Native950AchievementDefinitions.Definition d=Native950AchievementDefinitions.get(3263);
        check(d.completion.size()==1&&d.completion.get(0).target==150&&d.completion.get(0).ids[0]==52751,"Cache full-minute counter");
        check(Native950AchievementTitles.titles().get(47074)==3263,"Cache title reward mapping loaded");
        Native950Content content=Native950InstanceAcceptance.content(Native950Bindings.tryLoad());NPC banker=NPC.createNative950Diagnostic(394,HOME);w.addAuthoredNpc(banker,null,0);
        Native950BossSeamAcceptance.Client a=login(w,content,store,banker,17);tick(2);check(minutes(a.player)==0&&!done(a.player),"Fresh resting achievement");
        a.player.lock();orb(a);check(!a.player.isResting()&&minutes(a.player)==0,"Locked encrypted rest refuses");a.player.unlock();
        a.player.setAttackedByDelay(Utils.currentTimeMillis());orb(a);check(!a.player.isResting()&&minutes(a.player)==0,"Recent combat encrypted rest refuses");a.player.setAttackedByDelay(0);
        a.player.setResting(true);tick(200);check(minutes(a.player)==0,"Resting flag alone never grants time");a.player.setResting(false);
        Native950AgilityRest.RestAction current=start(a);check(current.achievement.startup==100,"Start tick does not count an elapsed tick");
        tick(99);check(current.achievement.startup==1&&minutes(a.player)==0,"First59.4seconds are invisible startup");
        for(int i=0;i<300;i++)current.process(a.player);
        check(current.achievement.startup==1&&minutes(a.player)==0,"Duplicate same-clock process cannot advance startup");
        tick(1);check(current.achievement.startup==0&&current.achievement.partial==0&&minutes(a.player)==0,"Full60second startup gives zero progress");
        tick(99);check(minutes(a.player)==0,"Partial counted minute does not publish");tick(1);check(minutes(a.player)==1&&a.player.getVarsManager().getBitValue(52751)==1,"First full minute saved after startup");
        tick(49);stop(a);tick(100);check(minutes(a.player)==1,"Standing discards partial minute and idle time");
        Native950AgilityRest.RestAction old=current;current=start(a);check(current.achievement.startup==100,"New rest repeats startup");
        Utils.advanceClockForTests(3600000);for(int i=0;i<300;i++)current.process(a.player);
        check(current.achievement.startup==100&&minutes(a.player)==1,"Elapsed wall time gives no progress");
        World.currentTime+=10000;current.process(a.player);check(current.achievement.startup==99&&minutes(a.player)==1,"World-clock gap contributes only one processed tick");
        old.process(a.player);check(old.achievement.partial==49&&minutes(a.player)==1,"Replaced action cannot contribute");
        tick(99);tick(99);a.walk(a.player.getX()+1,a.player.getY());tick(2);check(!a.player.isResting()&&minutes(a.player)==1,"Encrypted movement cancels a partial minute");
        a.move(new WorldTile(3110,3252,0));tick(3);NPC musician=null;for(NPC n:World.getNPCs())if(n!=null&&!n.hasFinished()&&n.getId()==30&&Math.abs(n.getX()-3110)<4&&Math.abs(n.getY()-3253)<4){musician=n;break;}
        check(musician!=null,"Shipped Draynor musician actor present");a.move(Native950BossAminishiAcceptance.adjacent(musician));tick(2);
        int option=-1;for(int i=1;i<=5;i++)if(Native950AgilityRest.isMusician(musician,i))option=i;check(option>0,"Real musician Listen to menu");
        a.npc(musician,option);for(int wait=0;wait<8&&!Native950AgilityRest.listening(a.player);wait++)tick(1);check(Native950AgilityRest.listening(a.player),"Encrypted musician Listen to starts rest");current=action(a.player);
        tick(100);check(minutes(a.player)==1,"Musician uses the same invisible startup");tick(100);check(minutes(a.player)==2,"Musician full minute contributes cumulative progress");tick(49);
        Native950FeatureState.put(a.player,65000,new byte[]{9,5,0});Player prior=a.player;old=current;release(w,a);
        a=login(w,content,store,banker,23);tick(2);check(minutes(a.player)==2&&!a.player.isResting(),"Full character reload retains whole minutes but no rest action");
        old.process(prior);check(minutes(a.player)==2,"Released session cannot contribute to new session");
        check(Arrays.equals(new byte[]{9,5,0},Native950FeatureState.stored(a.player).get(65000)),"Unknown feature state survives minute saves");
        title(a);check(!Native950AchievementTitles.owned(a.player,47074)&&a.player.getAppearence().getTitleId()!=611,"Breaktaker Apply refuses before completion");
        current=start(a);tick(100);check(minutes(a.player)==2,"Reloaded rest repeats full startup");
        for(int minute=3;minute<=150;minute++){tick(100);check(minutes(a.player)==minute,"Actual cumulative minute "+minute);if(minute==149)check(!done(a.player)&&!Native950AchievementTitles.owned(a.player,47074),"149minutes cannot complete title");}
        check(done(a.player)&&Native950AchievementTitles.owned(a.player,47074),"150actual cumulative minutes complete achievement and title");
        for(int remaining:new int[]{120,90,60,30,0})check(a.count("You can do it! "+remaining+" minutes to go!")==1,"Exact once30minute notice "+remaining);
        tick(300);for(int i=0;i<300;i++)current.process(a.player);a.drain();check(minutes(a.player)==150&&a.count("You can do it! 0 minutes to go!")==1,"Completed counter and notice remain capped");
        stop(a);title(a);check(a.player.getAppearence().getTitleId()==611,"Encrypted title Apply accepts earned Breaktaker");release(w,a);
        a=login(w,content,store,banker,29);tick(2);check(minutes(a.player)==150&&done(a.player)&&a.player.getAppearence().getTitleId()==611,"Full save/relogin restores completion and equipped title");
        check(Arrays.equals(new byte[]{9,5,0},Native950FeatureState.stored(a.player).get(65000)),"Unknown saved field preserved after title application");a.healthy("rest achievement");release(w,a);
        full(w,content,store,banker);check(Native950BossHooks.failures().isEmpty(),"No native hook failures");
    }
    public static void main(String[] args){try{System.setProperty(Utils.TEST_CLOCK_PROPERTY,"true");System.setProperty(Native950World.SPAWNS_PROPERTY,"true");System.setProperty(Native950Cities.OVERLAY_PROPERTY,"true");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");Cache.initFlatReadOnly(Paths.get(args[0]));Native950World w=Native950World.getInstance();w.manualTicksForTest(true);Native950SaveStore store=new Native950SaveStore(Files.createTempDirectory("950-rest-achievement-"));w.execute(()->{run(w,store);return null;}).get(900,TimeUnit.SECONDS);System.out.println("PASS Native950AchievementRestAcceptance: "+checks+" checks");System.exit(0);}catch(Throwable t){System.err.println("FAIL after "+checks+" checks");t.printStackTrace();System.exit(1);}}
}