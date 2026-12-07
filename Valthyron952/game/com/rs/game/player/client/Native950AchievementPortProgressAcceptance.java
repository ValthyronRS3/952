package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import java.io.ByteArrayOutputStream;
import java.io.DataOutputStream;
import java.nio.file.Paths;
import java.util.Arrays;
import java.util.Random;
import java.util.concurrent.TimeUnit;

/** Actual tutorial packets, native voyage dispatch/arrival/collection, saved owner projections and codec refusal.
 * Long-running histories, offered voyages and success chances are fixtures; no real-time months or UI rendering.
 */
public final class Native950AchievementPortProgressAcceptance {
    static int checks;
    static long clock=1_790_000_000_000L;
    static void check(boolean ok,String why){if(!ok)throw new AssertionError(why);checks++;}
    static boolean done(Player p,int task){Native950Achievements.refresh(p);return Native950Achievements.complete(p,task);}
    static void save(Player p){Native950Port.save(p);Native950Achievements.refresh(p);}
    static void bindings(){
        int[][] rows={{408,17458,4100000},{409,17495,63},{414,17457,1},{415,9610,400},{416,9610,800},
                {417,9610,1200},{418,9610,1600},{419,9610,2000},{420,9610,3500},{421,9610,4500},{422,21320,4}};
        for(int[] row:rows){
            Native950AchievementDefinitions.Definition d=Native950AchievementDefinitions.get(row[0]);
            check(d!=null&&d.visible()&&d.completion.size()==1,"One real port completion input "+row[0]);
            Native950AchievementDefinitions.Condition c=d.completion.get(0);
            check(c.ids.length==1&&c.ids[0]==row[1]&&c.target==row[2]
                    &&c.kind==(row[0]>=415&&row[0]<=421?Native950AchievementDefinitions.Kind.VARP:Native950AchievementDefinitions.Kind.VARBIT),"Exact paired port binding "+row[0]);
        }
        Native950AchievementDefinitions.Definition all=Native950AchievementDefinitions.get(3267);
        check(all!=null&&all.completion.size()==5,"Five grouped scroll conditions");
        int[] targets={16,16,16,48,12};java.util.Set<Integer> ids=new java.util.HashSet<>();
        for(int n=0;n<5;n++){Native950AchievementDefinitions.Condition c=all.completion.get(n);check(c.target==targets[n]&&c.kind==Native950AchievementDefinitions.Kind.VARBIT,"Exact scroll group target "+n);for(int id:c.ids)check(ids.add(id),"Every scroll input distinct");}
        for(int id:Native950PortVars.SCROLL_VARBITS)if(id!=0)check(ids.remove(id),"Port and achievement share real scroll bit "+id);
        check(ids.isEmpty(),"All 27 scroll rows accounted for");
    }
    static void talk(Native950QuestTestFixture f,int id){Native950PortsPass2Acceptance.talkTo(f,id);Native950PortsPass2Acceptance.through(f);}
    static void tutorial()throws Exception{
        WorldTile portal=Native950PortArea.PORTALS[0];World.getRegion(portal.getRegionId(),true);
        Native950QuestTestFixture f=new Native950QuestTestFixture("port-tasks",new WorldTile(portal.getX()+1,portal.getY(),0));
        try{
            check(!done(f.player,414)&&!done(f.player,409)&&!Native950Port.started(f.player),"Achievement refresh does not start a port or grant title/tutorial");
            WorldObject door=World.getObjectWithType(portal,10);f.approach(door);f.objectClick(door,1,door.getId());f.run(6);
            Native950PortState s=Native950Port.port(f.player);
            check(Native950PortArea.inPort(f.player)&&s.tutorial==0,"Underlevel player can visit Meg without starting tutorial");
            talk(f,Native950PortArea.PARTNER);check(s.tutorial==0&&!done(f.player,414)&&!done(f.player,409),"Underlevel tutorial refusal earns neither achievement");
            check(Native950PortVars.read(Native950PortVars.varps(s,null,clock),17457)==0,"Port UI cannot invent first title for zero score");
            f.level(Skills.SLAYER,90);
            talk(f,Native950PortArea.PARTNER);f.choose(1);Native950PortsPass2Acceptance.through(f);
            check(s.tutorial==5&&!done(f.player,414),"Accepting tutorial alone has no score title");
            talk(f,Native950PortArea.NAVIGATOR);Native950PortsPass2Acceptance.sendFirstVoyage(f);
            check(s.tutorial==12&&!done(f.player,409),"First ship sailing does not finish tutorial");
            talk(f,Native950PortArea.NAVIGATOR);talk(f,Native950PortArea.PARTNER);
            f.button(905,51,1,-1,-1);f.button(916,244,1,-1,-1);f.button(916,277,1,-1,-1);
            talk(f,Native950PortArea.PARTNER);talk(f,Native950PortArea.BARMAID);
            f.button(905,53,1,-1,-1);f.button(1373,36,1,-1,-1);f.button(1373,142,1,-1,-1);f.button(1373,53,1,-1,-1);
            check(s.buildings[Native950PortState.B_BAR]==1&&Native950Port.portScore(s)>0&&done(f.player,414),"Actual paid bar upgrade earns the first score title");
            check(!done(f.player,409),"First title does not prematurely finish tutorial");
            talk(f,Native950PortArea.BARMAID);talk(f,Native950PortArea.PARTNER);f.choose(1);Native950PortsPass2Acceptance.through(f);
            talk(f,Native950PortVisitors.BAR_NPC[4]);Native950PortsPass2Acceptance.sendFirstVoyage(f);
            talk(f,Native950PortArea.PARTNER);f.button(905,51,1,-1,-1);f.button(916,244,1,-1,-1);f.button(916,277,1,-1,-1);
            f.button(905,53,1,-1,-1);f.button(1373,145,1,-1,-1);f.button(1373,36,1,-1,-1);f.button(1373,142,1,-1,-1);f.button(1373,53,1,-1,-1);
            Native950PortsPass2Acceptance.through(f);check(s.tutorial==39&&!done(f.player,409),"Office built, final lesson still required");
            talk(f,Native950PortArea.PARTNER);check(s.tutorial==63&&done(f.player,409),"Actual final tutorial conversation completes Port Life");
            f.move(3218,3258,0);f=f.relog("port-reload");
            check(done(f.player,409)&&done(f.player,414),"Tutorial and title restore outside port after real save codec");
        }finally{f.close();}
    }
    static Native950PortState ready(Native950QuestTestFixture f){
        f.level(Skills.SLAYER,99);Native950PortState s=Native950Port.port(f.player);
        Native950PortTutorial.completeForTests(s);s.voyageRerolls=0;s.eventDay=Native950Port.day(clock);save(f.player);return s;
    }
    static Native950PortData.Voyage scrollVoyage(){
        for(Native950PortData.Voyage v:Native950PortData.voyages().values())if(v.type==Native950PortData.T_SCROLL)
            for(int reward:v.rewardType)if(reward==Native950PortData.R_SCROLL)return v;
        throw new AssertionError("No native scroll voyage");
    }
    static void dispatch(Native950QuestTestFixture f,Native950PortData.Voyage v,int chance){
        Native950PortState s=Native950Port.port(f.player);s.standard[0]=v.id;
        check(Native950Port.send(f.player,0,false,0)==null,"Native dispatch accepts offered voyage "+v.id);
        // Pin the outcome after exercising dispatch; crew RNG and hours of waiting are outside this achievement test.
        Arrays.fill(s.ships[0].chance,chance);save(f.player);
        check(Native950Port.collect(f.player,0)==null,"Voyage cannot be collected before its arrival");
    }
    static Native950Port.Result collect(Native950QuestTestFixture f){
        Native950PortState s=Native950Port.port(f.player);clock=s.ships[0].returns+1;
        Native950Port.Result r=Native950Port.collect(f.player,0);check(r!=null,"Clock arrival collects actual dispatched voyage");
        check(s.ships[0].scrollFocus==-1,"Collection clears departure selection");return r;
    }
    static void scrolls()throws Exception{
        Native950QuestTestFixture f=new Native950QuestTestFixture("port-scroll",new WorldTile(3218,3258,0));
        try{
            Native950PortState s=ready(f);Native950PortData.Voyage voyage=scrollVoyage();
            Native950FeatureState.put(f.player,65000,new byte[]{1,9,5,0});
            s.focusScroll=29;s.scrollPieces[29]=3;s.scrollPieces[28]=3;s.scrollsFound=6;save(f.player);
            check(!done(f.player,422),"Three reef scroll pieces are insufficient");
            dispatch(f,voyage,100);s.focusScroll=28;save(f.player);f=f.relog("scroll-load");s=Native950Port.port(f.player);
            check(s.ships[0].scrollFocus==29&&s.focusScroll==28,"Departure scroll focus survives real save independently of current focus");
            check(collect(f).success&&s.scrollPieces[29]==4&&s.scrollPieces[28]==3&&done(f.player,422),"Arrival awards departure-selected reef piece after selection swap");
            byte[] saved=Native950FeatureState.stored(f.player).get(Native950PortState.TAG);
            check(Native950Port.collect(f.player,0)==null&&Arrays.equals(saved,Native950FeatureState.stored(f.player).get(Native950PortState.TAG)),"Replayed collection cannot add another piece");
            s.focusScroll=0;dispatch(f,voyage,100);s.focusScroll=28;save(f.player);int before=s.scrollsFound;
            collect(f);check(s.scrollsFound==before&&s.scrollPieces[0]==0&&s.scrollPieces[28]==3,"No selection at departure cannot be replaced at collection or earn hidden row zero");
            s.focusScroll=29;dispatch(f,voyage,100);collect(f);check(s.scrollsFound==before,"Completed scroll voyage cannot add a fifth piece");
            s.focusScroll=28;dispatch(f,voyage,0);check(!collect(f).success&&s.scrollPieces[28]==3,"Failed scroll voyage cannot earn a piece");
            s.focusScroll=29;dispatch(f,voyage,100);s.focusScroll=28;
            Native950FeatureState.put(f.player,Native950PortState.TAG,legacyBytes(s));Native950Port.forget(f.player);s=Native950Port.port(f.player);
            check(s.ships[0].scrollFocus==-1,"Old in-flight voyage has no invented snapshot");
            check(collect(f).success&&s.scrollPieces[28]==4,"Old in-flight voyage retains prior current-focus reward semantics");
            // One real successful collection completes each of the cache's 27 scrolls from a seeded 3/4 history.
            s=Native950Port.port(f.player);s.scrollsFound=0;Arrays.fill(s.scrollPieces,0);
            for(int n=1;n<Native950PortVars.SCROLL_VARBITS.length;n++)if(Native950PortVars.SCROLL_VARBITS[n]!=0){s.scrollPieces[n]=3;s.scrollsFound+=3;}
            save(f.player);check(!done(f.player,3267),"Partial history cannot complete all scrolls");int left=27;
            for(int n=1;n<Native950PortVars.SCROLL_VARBITS.length;n++)if(Native950PortVars.SCROLL_VARBITS[n]!=0){
                s.focusScroll=n;dispatch(f,voyage,100);check(collect(f).success&&s.scrollPieces[n]==4,"Real voyage awards final distinct scroll "+n);
                check(done(f.player,3267)==(--left==0),"Every grouped scroll is required "+n);
            }
            check(s.scrollsFound==108,"Exactly 108 eastern scroll pieces");
            f=f.relog("scroll-final");check(done(f.player,422)&&done(f.player,3267),"Full scroll achievements survive save outside port");
            check(Arrays.equals(new byte[]{1,9,5,0},Native950FeatureState.stored(f.player).get(65000)),"Port extension preserves unrelated feature fields");
        }finally{f.close();}
    }
    static void scoreHistory(Native950PortState s,int target){
        Arrays.fill(s.buildings,0);s.scrollsFound=s.storiesDone=s.cluesFound=s.partsUnlockedCount=s.metAdventurers=0;s.distance=0;
        int need=Math.max(0,target-1000);
        s.storiesDone=Math.min(84,need/20);need-=s.storiesDone*20;
        int adventurers=Math.min(12,need/50);s.metAdventurers=((1<<adventurers)-1)<<1;need-=adventurers*50;
        s.scrollsFound=Math.min(108,need/3);need-=s.scrollsFound*3;
        s.partsUnlockedCount=Math.min(62,need/5);need-=s.partsUnlockedCount*5;
        s.cluesFound=Math.min(18,need/10);need-=s.cluesFound*10;
        if(need>0)for(int b=0;b<=Native950PortState.B_WAREHOUSE;b++){
            Native950PortBuildings.Row[] rows=Native950PortBuildings.rows(b);
            for(int row=1;row<rows.length;row++)if(Native950PortBuildings.tier(b,row)*10<=need)s.buildings[b]=row;
            need-=Native950PortBuildings.tier(b,s.buildings[b])*10;
        }
        int historical=Native950Port.portScore(s);check(target>=historical&&target-historical<1200,"Fixture history fits real score limits");s.distance=(long)(target-historical)*5000;
        check(Native950Port.portScore(s)==target,"Fixture starts at exact preceding score");
    }
    static void distanceAndScores()throws Exception{
        Native950QuestTestFixture f=new Native950QuestTestFixture("port-score",new WorldTile(3218,3258,0));
        try{
            Native950PortState s=ready(f);Native950PortData.Voyage arc=Native950PortData.voyage(1);
            s.distance=4100000-125;save(f.player);check(!done(f.player,408),"Shield distance boundary minus one old-region voyage");
            dispatch(f,arc,100);check(!done(f.player,408),"Departure does not add voyage distance");collect(f);
            check(s.distance==4100000&&done(f.player,408),"Actual voyage collection unlocks the Shield at exact distance");
            int[] thresholds={400,800,1200,1600,2000,3500,4500};
            for(int i=0;i<thresholds.length;i++){
                scoreHistory(s,thresholds[i]-1);s.distance+=4875;save(f.player);
                check(!done(f.player,415+i),"Score just below title threshold "+thresholds[i]);
                dispatch(f,arc,100);collect(f);check(Native950Port.portScore(s)==thresholds[i]&&done(f.player,415+i),"Collected voyage crosses exact title threshold "+thresholds[i]);
                if(i<6)check(!done(f.player,416+i),"Next title remains unearned");
            }
            f=f.relog("score-reload");check(done(f.player,421)&&done(f.player,414),"Final score title restores through real save codec");
        }finally{f.close();}
    }
    static byte[] legacyBytes(Native950PortState s)throws Exception{
        byte[] raw=s.encode();ByteArrayOutputStream extension=new ByteArrayOutputStream();s.writeExt(new DataOutputStream(extension));int at=raw.length-extension.size()-2;
        byte[] old=Arrays.copyOf(raw,raw.length-13);int length=extension.size()-13;old[at]=(byte)(length>>>8);old[at+1]=(byte)length;return old;
    }
    static int featureSize(Player p)throws Exception{
        ByteArrayOutputStream bytes=new ByteArrayOutputStream();Native950FeatureState.stored(p).encode(new DataOutputStream(bytes));return bytes.size();
    }
    static void fullEnvelope()throws Exception{
        Native950QuestTestFixture f=new Native950QuestTestFixture("port-full",new WorldTile(3218,3258,0));
        try{
            Native950PortState s=Native950Port.port(f.player);s.tutorial=62;s.distance=4099999;s.scrollPieces[29]=3;s.scrollsFound=3;save(f.player);
            f=f.relog("port-full-r");s=Native950Port.port(f.player);
            byte[] old=legacyBytes(s);Native950FeatureState.put(f.player,Native950PortState.TAG,old);Native950Port.forget(f.player);s=Native950Port.port(f.player);
            int remaining=Native950FeatureState.MAX_BYTES-featureSize(f.player),tag=64000;
            while(remaining>=6){int length=Math.min(Native950FeatureState.MAX_FIELD_BYTES,remaining-6),residual=remaining-6-length;
                if(residual>0&&residual<6)length-=6-residual;
                Native950FeatureState.put(f.player,tag++,new byte[length]);remaining-=length+6;
            }
            check(remaining==0&&featureSize(f.player)==Native950FeatureState.MAX_BYTES,"Full optional envelope fixture");
            check(!done(f.player,408)&&!done(f.player,409)&&!done(f.player,422),"Saved checkpoint below all three milestones");
            // Migrating the old fixed-size port needs four scroll bytes and nine dispatch-history bytes. Exhaustion must not publish attempted progress.
            s.distance=4100000;s.tutorial=63;s.scrollPieces[29]=4;s.scrollsFound=4;Native950Port.save(f.player);
            check(Arrays.equals(old,Native950FeatureState.stored(f.player).get(Native950PortState.TAG)),"Refused enlarged save preserves old port bytes");
            Native950PortVars.sync(f.player,null);f.drain();
            check(!done(f.player,408)&&!done(f.player,409)&&!done(f.player,422),"Mutable UI sync cannot publish achievements after refused save");
            check(f.player.getVarsManager().getBitValue(17458)==4099999&&f.player.getVarsManager().getBitValue(17495)==62&&f.player.getVarsManager().getBitValue(21320)==3,"Saved projection corrects all attempted UI values");
            f=f.relog("port-full-r2");check(!done(f.player,408)&&!done(f.player,409)&&!done(f.player,422),"Refused milestone remains unearned after real save/relogin");
        }finally{f.close();}
    }
    static void codec()throws Exception{
        Native950PortState s=Native950Port.fresh();s.ships[0].scrollFocus=29;s.ships[1].scrollFocus=0;
        byte[] raw=s.encode();check(Native950PortState.decode(raw).ships[0].scrollFocus==29,"New voyage snapshot codec");
        ByteArrayOutputStream extension=new ByteArrayOutputStream();s.writeExt(new DataOutputStream(extension));int at=raw.length-extension.size()-2;
        byte[] old=legacyBytes(s);int length=extension.size()-13;
        Native950PortState legacy=Native950PortState.decode(old);check(legacy!=null&&legacy.ships[0].scrollFocus==-1,"Previous version2 extension remains readable without invented departure evidence");
        byte[] partial=Arrays.copyOf(raw,raw.length-1);length=extension.size()-1;partial[at]=(byte)(length>>>8);partial[at+1]=(byte)length;
        check(Native950PortState.decode(partial)==null,"Partial new snapshot rejected");
        byte[] invalid=raw.clone();invalid[invalid.length-13]=(byte)255;check(Native950PortState.decode(invalid)==null,"Out-of-range new scroll snapshot rejected");
        byte[] trailing=Arrays.copyOf(raw,raw.length+1);check(Native950PortState.decode(trailing)==null,"Trailing outer bytes rejected");
        length=extension.size()+1;trailing[at]=(byte)(length>>>8);trailing[at+1]=(byte)length;check(Native950PortState.decode(trailing)==null,"Unknown trailing extension byte rejected");
    }
    public static void main(String[] args){try{
        System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");Cache.initFlatReadOnly(Paths.get(args[0]));
        Native950Port.clock=()->clock;Native950Port.random=new Random(950);Native950World.getInstance().manualTicksForTest(true);
        Native950World.getInstance().execute(()->{bindings();World.getRegion(Native950PortArea.REGION,true);Native950PortArea.populateRegion(Native950PortArea.REGION);tutorial();scrolls();distanceAndScores();codec();fullEnvelope();return null;}).get(300,TimeUnit.SECONDS);
        System.out.println("PASS: 12 port progression achievements, "+checks+" tutorial, dispatch/collection, refusal, save and codec checks. Historical progress, offers and outcomes are fixtures.");System.exit(0);
    }catch(Throwable failure){failure.printStackTrace();System.exit(1);}}
}
