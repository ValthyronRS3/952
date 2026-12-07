package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.*;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import java.io.*;
import java.nio.file.Paths;
import java.util.*;
import java.util.concurrent.TimeUnit;

/** Portnight: real tutorial and encrypted voyage sends, native arrivals/collection and full saved-character reload.
 * UTC clock, success rolls, refusal-only missing crew/offers and storage exhaustion are fixtures.
 */
public final class Native950AchievementPortnightAcceptance {
    static int checks; static long clock=20717L*Native950Port.DAY+12*Native950Port.HOUR;
    static void check(boolean b,String s){checks++;if(!b)throw new AssertionError(s);}
    static int progress(Player p){Native950Achievements.refresh(p);return p.getVarsManager().getBitValue(42445);}
    static boolean done(Player p){Native950Achievements.refresh(p);return Native950Achievements.complete(p,410);}
    static Native950PortState state(Native950QuestTestFixture f){return Native950Port.port(f.player);}
    static void talk(Native950QuestTestFixture f,int id){Native950AchievementPortProgressAcceptance.talk(f,id);}
    static Native950QuestTestFixture fixture(String name)throws Exception{
        WorldTile portal=Native950PortArea.PORTALS[0];World.getRegion(portal.getRegionId(),true);
        Native950QuestTestFixture f=new Native950QuestTestFixture(name,new WorldTile(portal.getX()+1,portal.getY(),0));
        check(progress(f.player)==0&&!Native950Port.started(f.player),"Reading Portnight does not create a port");f.level(Skills.SLAYER,90);
        WorldObject door=World.getObjectWithType(portal,10);f.approach(door);f.objectClick(door,1,door.getId());f.run(6);return f;
    }
    static void tutorial(Native950QuestTestFixture f){
        Native950PortState s=state(f);talk(f,Native950PortArea.PARTNER);f.choose(1);Native950PortsPass2Acceptance.through(f);
        talk(f,Native950PortArea.NAVIGATOR);Native950PortsPass2Acceptance.sendFirstVoyage(f);
        check(s.tutorial==12&&s.ships[0].atSea()&&progress(f.player)==0&&s.lastDispatchDay==-1,"Actual first tutorial voyage does not start streak");
        talk(f,Native950PortArea.NAVIGATOR);talk(f,Native950PortArea.PARTNER);
        f.button(905,51,1,-1,-1);f.button(916,244,1,-1,-1);f.button(916,277,1,-1,-1);
        talk(f,Native950PortArea.PARTNER);talk(f,Native950PortArea.BARMAID);
        f.button(905,53,1,-1,-1);f.button(1373,36,1,-1,-1);f.button(1373,142,1,-1,-1);f.button(1373,53,1,-1,-1);
        talk(f,Native950PortArea.BARMAID);talk(f,Native950PortArea.PARTNER);f.choose(1);Native950PortsPass2Acceptance.through(f);
        talk(f,Native950PortVisitors.BAR_NPC[4]);Native950PortsPass2Acceptance.sendFirstVoyage(f);
        check(s.tutorial==36&&progress(f.player)==0&&s.lastDispatchDay==-1,"Actual second tutorial voyage and early stage save do not start streak");
        talk(f,Native950PortArea.PARTNER);f.button(905,51,1,-1,-1);f.button(916,244,1,-1,-1);f.button(916,277,1,-1,-1);
        f.button(905,53,1,-1,-1);f.button(1373,145,1,-1,-1);f.button(1373,36,1,-1,-1);f.button(1373,142,1,-1,-1);f.button(1373,53,1,-1,-1);
        Native950PortsPass2Acceptance.through(f);talk(f,Native950PortArea.PARTNER);
        check(s.tutorial==63&&progress(f.player)==0,"Real final lesson completes tutorial without a daily send");
    }
    static void prepare(Native950QuestTestFixture f){
        f.player.getDialogueManager().finishDialogue();Native950Port.reset(f.player);Native950PortUi.refresh(f.player);f.drain();
        Native950PortState s=state(f);check(s.standard[0]!=0,"Native daily voyage offer exists");
    }
    static void send(Native950QuestTestFixture f){
        prepare(f);f.button(905,49,1,-1,-1);f.button(950,222,1,-1,-1);Native950PortsPass2Acceptance.sendFirstVoyage(f);f.run(1);
        check(state(f).ships[0].atSea(),"Encrypted send starts actual offered voyage");
        check(Native950PortState.decode(Native950FeatureState.stored(f.player).get(Native950PortState.TAG)).ships[0].atSea(),"Accepted voyage is saved with its dispatch receipt");
    }
    static void special(Native950QuestTestFixture f){
        prepare(f);Native950PortState s=state(f);int voyage=s.special[0];check(voyage!=0,"Native daily adventurer offers a special voyage");
        f.button(905,49,1,-1,-1);f.button(950,220,1,-1,-1);f.button(950,15,1,-1,-1);f.button(950,83,1,-1,-1);f.button(950,163,1,-1,-1);f.button(950,193,1,-1,-1);f.run(1);
        check(s.ships[0].atSea()&&s.ships[0].voyage==voyage,"Encrypted special-tab send dispatches actual offered adventurer voyage");
        check(Native950PortState.decode(Native950FeatureState.stored(f.player).get(Native950PortState.TAG)).ships[0].voyage==voyage,"Special dispatch and daily receipt saved together");
    }
    static void collect(Native950QuestTestFixture f){
        Native950PortState s=state(f);if(!s.ships[0].atSea()&&!s.ships[0].returned)return;
        int before=s.dispatchStreak;Arrays.fill(s.ships[0].chance,100);Native950Port.save(f.player);clock=Math.max(clock,s.ships[0].returns+1);
        check(Native950Port.collect(f.player,0)!=null,"Actual returned voyage collects");
        check(!s.ships[0].atSea()&&!s.ships[0].returned&&s.dispatchStreak==before,"Collection clears ship without adding a dispatch day");
    }
    static void calendar()throws Exception{
        Native950QuestTestFixture f=fixture("port-days");try{
            tutorial(f);prepare(f);Native950PortState s=state(f);long day=Native950Port.day(clock);
            int captain=s.roster[0].item;s.roster[0].item=0;Native950PortsPass2Acceptance.sendFirstVoyage(f);check(!s.ships[0].atSea()&&progress(f.player)==0,"Encrypted captain refusal earns nothing");s.roster[0].item=captain;
            f.level(Skills.SLAYER,89);Native950PortsPass2Acceptance.sendFirstVoyage(f);check(!s.ships[0].atSea()&&progress(f.player)==0,"Encrypted skill refusal earns nothing");f.level(Skills.SLAYER,90);
            int offer=s.standard[0];s.standard[0]=0;Native950PortsPass2Acceptance.sendFirstVoyage(f);check(!s.ships[0].atSea()&&progress(f.player)==0,"Missing offered voyage cannot earn a day");s.standard[0]=offer;
            send(f);check(progress(f.player)==1&&s.dispatchStreak==1&&s.lastDispatchDay==day,"First accepted post-tutorial dispatch counts one day");
            byte[] sent=Native950FeatureState.stored(f.player).get(Native950PortState.TAG);Native950PortsPass2Acceptance.sendFirstVoyage(f);
            check(progress(f.player)==1&&Arrays.equals(sent,Native950FeatureState.stored(f.player).get(Native950PortState.TAG)),"Busy ship and replayed confirmation cannot change saved history");
            collect(f);check(Native950Port.day(clock)==day,"First voyage returns on same UTC date");send(f);check(progress(f.player)==1,"Second legitimate same-day voyage does not increment");collect(f);
            clock=(day+1)*Native950Port.DAY-1000;send(f);long lateDeparture=s.ships[0].departed;collect(f);
            check(Native950Port.day(clock)==day+1&&clock-lateDeparture<Native950Port.DAY,"Native voyage crosses midnight in less than24hours");send(f);check(progress(f.player)==2,"UTC midnight permits next day without waiting24hours");
            clock=(day+2)*Native950Port.DAY+12*Native950Port.HOUR;collect(f);send(f);check(progress(f.player)==3,"Third consecutive UTC day");
            f.move(3218,3258,0);f.run(2);byte[] beforeAging=Native950FeatureState.stored(f.player).get(Native950PortState.TAG);
            clock=(day+3)*Native950Port.DAY;check(progress(f.player)==3,"Yesterday's dispatch remains eligible throughout the next day");
            clock=(day+4)*Native950Port.DAY;check(progress(f.player)==0&&!done(f.player),"Missed day expires displayed progress outside port with unchanged source bytes");
            check(Arrays.equals(beforeAging,Native950FeatureState.stored(f.player).get(Native950PortState.TAG)),"Read-only expiry never modifies or creates saved port state");
            f=f.relog("port-gap");check(progress(f.player)==0,"Expired streak stays zero after full character reload");
            f.move(Native950PortArea.ARRIVAL.getX(),Native950PortArea.ARRIVAL.getY(),0);f.run(2);collect(f);send(f);s=state(f);
            check(progress(f.player)==1&&s.lastDispatchDay==day+4,"Next accepted voyage restarts a broken streak at one");
            collect(f);long present=clock;long last=s.lastDispatchDay;clock=(last-1)*Native950Port.DAY+12*Native950Port.HOUR;
            send(f);check(progress(f.player)==1&&s.lastDispatchDay==last,"Clock rollback cannot earn another day or rewind saved receipt");clock=present;collect(f);
            long first=s.lastDispatchDay;
            for(int count=2;count<=14;count++){
                clock=(first+count-1)*Native950Port.DAY+12*Native950Port.HOUR;collect(f);if(count==2)special(f);else send(f);s=state(f);
                check(progress(f.player)==count&&done(f.player)==(count==14),"Actual consecutive dispatch threshold "+count);
                if(count==7){Native950FeatureState.put(f.player,65000,new byte[]{4,1,0});f=f.relog("port-half");f.run(2);check(progress(f.player)==7&&state(f).lastDispatchDay==first+6,"Partial streak and exact last dispatch survive reload");}
            }
            long completedDay=s.lastDispatchDay;f.move(3218,3258,0);f.run(2);clock+=30*Native950Port.DAY;
            check(progress(f.player)==14&&done(f.player),"Completed Portnight never expires outside port");f=f.relog("port-done");check(progress(f.player)==14&&done(f.player),"Permanent completion survives long absence and reload");
            check(Arrays.equals(new byte[]{4,1,0},Native950FeatureState.stored(f.player).get(65000)),"Dispatches preserve unknown saved fields");
            f.move(Native950PortArea.ARRIVAL.getX(),Native950PortArea.ARRIVAL.getY(),0);f.run(2);collect(f);send(f);
            check(progress(f.player)==14&&state(f).lastDispatchDay==completedDay,"Later dispatch cannot reset or extend completed history");
        }finally{f.close();}
    }
    static byte[] trim(Native950PortState s,int tail)throws Exception{
        byte[] raw=s.encode();ByteArrayOutputStream ext=new ByteArrayOutputStream();s.writeExt(new DataOutputStream(ext));int at=raw.length-ext.size()-2,length=ext.size()-tail;
        byte[] old=Arrays.copyOf(raw,raw.length-tail);old[at]=(byte)(length>>>8);old[at+1]=(byte)length;return old;
    }
    static void codec()throws Exception{
        Native950PortState s=Native950Port.fresh();Native950PortTutorial.completeForTests(s);s.ships[0].scrollFocus=29;s.lastDispatchDay=20717;s.dispatchStreak=14;
        byte[] raw=s.encode();Native950PortState round=Native950PortState.decode(raw);check(round!=null&&round.dispatchStreak==14&&round.lastDispatchDay==20717&&round.ships[0].scrollFocus==29,"New dispatch and scroll fields round-trip together");
        Native950PortState previous=Native950PortState.decode(trim(s,9));check(previous!=null&&previous.dispatchStreak==0&&previous.lastDispatchDay==-1&&previous.ships[0].scrollFocus==29,"Previous four-scroll extension loads without invented daily history");
        Native950PortState original=Native950PortState.decode(trim(s,13));check(original!=null&&original.dispatchStreak==0&&original.lastDispatchDay==-1&&original.ships[0].scrollFocus==-1,"Original version2 without scroll tail remains readable");
        ByteArrayOutputStream ext=new ByteArrayOutputStream();s.writeExt(new DataOutputStream(ext));int at=raw.length-ext.size()-2;byte[] version1=Arrays.copyOf(raw,at);version1[0]=1;
        check(Native950PortState.decode(version1)!=null&&Native950PortState.decode(version1).dispatchStreak==0,"Version1 port starts without inferred history");
        for(int missing=1;missing<=8;missing++){byte[] partial=Arrays.copyOf(raw,raw.length-missing);int length=ext.size()-missing;partial[at]=(byte)(length>>>8);partial[at+1]=(byte)length;check(Native950PortState.decode(partial)==null,"Partial dispatch extension rejected "+missing);}
        byte[] invalid=raw.clone();invalid[invalid.length-1]=15;check(Native950PortState.decode(invalid)==null,"Streak greater than14 rejected");
        s.lastDispatchDay=-2;check(Native950PortState.decode(s.encode())==null,"Negative dispatch day rejected");s.lastDispatchDay=-1;check(Native950PortState.decode(s.encode())==null,"Positive count without dispatch date rejected");
        s.lastDispatchDay=20717;s.dispatchStreak=0;check(Native950PortState.decode(s.encode())==null,"Zero count with dispatch date rejected");s.dispatchStreak=1;s.tutorial=62;check(Native950PortState.decode(s.encode())==null,"Pre-tutorial receipt rejected");s.tutorial=63;s.lastDispatchDay=Long.MAX_VALUE;check(Native950PortState.decode(s.encode())==null,"Unrepresentable dispatch epoch rejected");
        byte[] trailing=Arrays.copyOf(raw,raw.length+1);check(Native950PortState.decode(trailing)==null,"Outer trailing bytes rejected");int length=ext.size()+1;trailing[at]=(byte)(length>>>8);trailing[at+1]=(byte)length;check(Native950PortState.decode(trailing)==null,"Unknown extension bytes rejected");
    }
    static List<Integer> fill(Player p)throws Exception{
        int remain=Native950FeatureState.MAX_BYTES-Native950AchievementPortProgressAcceptance.featureSize(p),tag=64000;List<Integer> tags=new ArrayList<>();
        while(remain>=6){int length=Math.min(Native950FeatureState.MAX_FIELD_BYTES,remain-6),residual=remain-6-length;if(residual>0&&residual<6)length-=6-residual;
            Native950FeatureState.put(p,tag,new byte[length]);tags.add(tag++);remain-=length+6;}
        check(remain==0,"Exact full feature-envelope fixture");return tags;
    }
    static void storage(boolean during)throws Exception{
        Native950QuestTestFixture f=fixture(during?"port-roll":"port-full");try{
            Native950PortState s=state(f);Native950PortTutorial.completeForTests(s);s.lastResetDay=-1;prepare(f);
            // Migration of an actual older block needs nine bytes; owner state and offered voyage are otherwise valid.
            byte[] legacy=trim(s,9);Native950FeatureState.put(f.player,Native950PortState.TAG,legacy);Native950Port.forget(f.player);s=state(f);
            byte[] before=s.encode();final List<Integer> filler=new ArrayList<>();Random prior=Native950Port.random;
            if(during){final Player p=f.player;Native950Port.random=new Random(410){boolean filled;@Override public long nextLong(){if(!filled){filled=true;try{filler.addAll(fill(p));}catch(Exception e){throw new RuntimeException(e);}}return super.nextLong();}};}
            else filler.addAll(fill(f.player));
            try{Native950PortsPass2Acceptance.sendFirstVoyage(f);}finally{Native950Port.random=prior;}
            check(!state(f).ships[0].atSea()&&state(f).dispatchStreak==0&&state(f).lastDispatchDay==-1,"Failed saved dispatch preserves docked ship and no history "+during);
            check(Arrays.equals(before,state(f).encode())&&Arrays.equals(legacy,Native950FeatureState.stored(f.player).get(Native950PortState.TAG)),"Failed dispatch preserves exact cached and durable port "+during);
            Native950PortVars.sync(f.player,null);check(progress(f.player)==0&&!done(f.player),"Failed dispatch UI sync cannot publish progress "+during);
            check(f.said("voyage could not be saved"),"Dispatch reports capacity refusal "+during);
            for(int tag:filler)Native950FeatureState.put(f.player,tag,null);
            Native950Port.save(f.player);check(!Native950PortState.decode(Native950FeatureState.stored(f.player).get(Native950PortState.TAG)).ships[0].atSea(),"Later unrelated save cannot flush refused dispatch "+during);
            send(f);check(progress(f.player)==1&&state(f).ships[0].atSea(),"Fresh accepted retry earns exactly one day "+during);
            f=f.relog("port-store");check(progress(f.player)==1&&state(f).ships[0].atSea(),"Accepted retry survives full checkpoint "+during);
        }finally{f.close();}
    }
    public static void main(String[] args){try{System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");Cache.initFlatReadOnly(Paths.get(args[0]));Native950Port.clock=()->clock;Native950Port.random=new Random(410);Native950World w=Native950World.getInstance();w.manualTicksForTest(true);w.execute(()->{Native950AchievementDefinitions.Condition c=Native950AchievementDefinitions.get(410).completion.get(0);check(c.kind==Native950AchievementDefinitions.Kind.VARBIT&&c.ids.length==1&&c.ids[0]==42445&&c.target==14,"Exact cache Portnight binding");World.getRegion(Native950PortArea.REGION,true);Native950PortArea.populateRegion(Native950PortArea.REGION);codec();calendar();storage(false);storage(true);return null;}).get(600,TimeUnit.SECONDS);System.out.println("PASS Native950AchievementPortnightAcceptance: "+checks+" checks");System.exit(0);}catch(Throwable t){System.err.println("FAIL after "+checks+" checks");t.printStackTrace();System.exit(1);}}
}