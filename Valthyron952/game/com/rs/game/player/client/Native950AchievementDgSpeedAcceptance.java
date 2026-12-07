package com.rs.game.player.client;
import com.rs.game.player.Player;
import java.util.*;

/** All threshold/mode bindings plus the genuine generated-floor completion path. */
public final class Native950AchievementDgSpeedAcceptance {
    private static int checks;
    private static void check(boolean ok,String label){if(!ok)throw new AssertionError(label);checks++;}
    static final int[] FLOORS={1,12,18,30,36,48};
    private static void clear(Player p){
        TreeMap<Integer,Integer> values=Native950AchievementEvents.decode(Native950FeatureState.stored(p).get(301));
        for(int id=4952;id<=4993;id++){values.remove(id<<16);Native950AchievementSources.value(p,id,0,0);}
        Native950FeatureState.put(p,301,Native950AchievementEvents.encode(values));
    }
    private static Native950Dungeoneering.Run planned(List<Player> party,int floor,int complexity,int size,int difficulty){
        Native950Dungeoneering.Run r=new Native950Dungeoneering.Run(-1,floor,120,complexity,size,-1,0);r.partySize=party.size();r.bossDefeated=true;
        r.generated=Native950DgFloor.plan(floor,complexity,size,difficulty,1701+floor,party,Native950DgBossData.select(floor,Native950BossRandom.scripted(0)));
        r.generated.members.addAll(party);for(Native950DgFloor.RoomState room:r.generated.rooms.values())room.revealed=true;return r;
    }
    private static boolean done(Player p,int id){return Native950Achievements.complete(p,id);}
    private static void matrices(Player p,List<Player> party){
        for(int mode=0;mode<2;mode++){
            List<Player> members=mode==0?Collections.singletonList(p):party;int first=4952+mode*21;
            for(int theme=0;theme<6;theme++){
                Native950Dungeoneering.Run r=planned(members,FLOORS[theme],1,2,members.size());
                for(int tier=0;tier<3;tier++){
                    int id=first+theme*3+tier;long limit=Native950AchievementDungeoneering.SPEED_LIMITS[mode][tier];clear(p);
                    Native950AchievementDungeoneering.completed(p,r,limit+1);check(!done(p,id),"One millisecond over deadline fails "+id);
                    clear(p);Native950AchievementDungeoneering.completed(p,r,limit);check(done(p,id),"Exact deadline succeeds "+id);
                    check(!done(p,first+18+tier),"One theme cannot earn all-theme award "+id);
                    Native950FeatureState.capture(p).commit(p);Native950Achievements.refresh(p);check(done(p,id),"Earned tier persists "+id);
                }
            }
            clear(p);
            for(int theme=0;theme<6;theme++){
                Native950Dungeoneering.Run r=planned(members,FLOORS[theme],1,2,members.size());Native950AchievementDungeoneering.completed(p,r,1);
                for(int tier=0;tier<3;tier++)check(done(p,first+18+tier)==(theme==5),"Each of six themes required for aggregate "+mode+"/"+tier);
                Native950FeatureState.capture(p).commit(p);
            }
            for(int id=first;id<first+21;id++)check(done(p,id),"Every native achievement in mode complete "+id);
        }
        for(int failure=0;failure<10;failure++){
            clear(p);List<Player> members=failure==3?party.subList(0,2):Collections.singletonList(p);
            Native950Dungeoneering.Run r=planned(members,1,failure==1?0:1,failure==1?0:failure==2?1:2,members.size());
            if(failure==0)r.bossDefeated=false;if(failure==4)r.generated.rooms.values().iterator().next().revealed=false;
            if(failure==5)r.generated.ended=true;if(failure==6)r.partySize=5;if(failure==7)r.generated.members.clear();if(failure==8)r.generated=null;
            Native950AchievementDungeoneering.completed(p,r,failure==9?-1:1);
            for(int id=4952;id<=4993;id++)check(!done(p,id),"Invalid completion grants no speed achievement "+failure+"/"+id);
        }
        clear(p);Native950Dungeoneering.Run wrongDifficulty=planned(party,1,1,2,1);Native950AchievementDungeoneering.completed(p,wrongDifficulty,1);check(!done(p,4973),"5:1 difficulty cannot earn5:5 achievement");
    }
    static void run(Native950World w,Native950BossSeamAcceptance.Client a,Native950BossSeamAcceptance.Client b)throws Exception{
        List<Player> party=new ArrayList<>();party.add(a.player);party.add(b.player);
        List<io.netty.channel.embedded.EmbeddedChannel> channels=new ArrayList<>();
        try{
            for(int i=0;i<3;i++){io.netty.channel.embedded.EmbeddedChannel c=new io.netty.channel.embedded.EmbeddedChannel();channels.add(c);Player p=Player.createNative950("speed"+i,Native950Dungeoneering.outside(),c);p.setActive(true);party.add(p);}
            matrices(a.player,party);clear(a.player);
            Native950DgFloor floor=Native950DgTasksAcceptance.start(a,1,1,2,Collections.singletonList(a.player));
            Native950DgTasksAcceptance.finish(w,a,floor);check(!done(a.player,4952),"Real large-floor completion with unexplored rooms fails speed requirement");
            clear(a.player);floor=Native950DgTasksAcceptance.start(a,1,1,2,Collections.singletonList(a.player));
            // Exploration is seeded here; actual room mechanics are covered by the existing floor/puzzle suites.
            for(Native950DgFloor.RoomState room:floor.rooms.values())room.revealed=true;
            Native950DgTasksAcceptance.finish(w,a,floor);
            check(done(a.player,4952)&&done(a.player,4953)&&done(a.player,4954),"Actual native boss, vote, reward and Leave commit all fast solo tiers");
            byte[] before=Native950FeatureState.stored(a.player).get(301);a.button(933,180,1,-1,-1);Native950DgTasksAcceptance.safe(a.player,3);
            check(Arrays.equals(before,Native950FeatureState.stored(a.player).get(301)),"Replayed completion input cannot change achievement journal");
            System.out.println("PASS: 42 Dungeoneering speed achievements, "+checks+" threshold/mode/exploration/save and native completion checks; exploration seeded for integration");
        }finally{for(io.netty.channel.embedded.EmbeddedChannel c:channels)c.finishAndReleaseAll();}
    }
    public static void main(String[] args){System.setProperty("dg.only","achievement-speeds");Native950DgPass2Acceptance.main(args);}
}
