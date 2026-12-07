package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.player.Player;
import java.nio.file.Paths;
import java.util.*;
import java.util.concurrent.TimeUnit;

/** Boundary audit of real persisted boss counters; encounter mechanics are exercised by the boss suites. */
public final class Native950AchievementKillCountersAcceptance {
    private static int checks;
    private static void check(boolean ok,String message){if(!ok)throw new AssertionError(message);checks++;}
    interface Counter {void seed(Player p,int count);void kill(Player p);}
    static Map<Integer,Counter> counters(){
        Map<Integer,Counter> out=new TreeMap<>();
        for(Native950BossRecords.Boss b:Native950BossRecords.BOSSES.values()){
            Native950BossKey identity=null;
            for(Object[] row:Native950BossModuleTable.ROWS){Native950BossKey key=Native950BossKey.of((String)row[1]);if(key!=null&&key.beastsStruct==b.structure){identity=key;break;}}
            final Native950BossKey key=identity;
            out.put(b.killsBit,new Counter(){
                public void seed(Player p,int count){Native950BossRecords.State s=Native950BossRecords.read(p);if(count>0)s.kills.put(b.structure,count);else s.kills.remove(b.structure);Native950FeatureState.put(p,Native950BossRecords.TAG,Native950BossRecords.encode(s));}
                public void kill(Player p){if(key!=null)Native950BossKillCount.record(p,key,false,100);else Native950BossRecords.recordKill(p,b.npc);}
            });
        }
        String[] hardKeys={"giant-mole","vorago","general-graardor","kree-arra","kril-tsutsaroth","commander-zilyana","gregorovic","helwyr","twin-furies","vindicta-gorvek","kerapac","zemouregal-vorkath","kezalam","nakatra","amascut"};
        int[] hardTasks={1294,1425,1626,1641,1656,1671,1691,1705,1720,1735,2992,3419,3479,3492,4051};
        for(int i=0;i<hardKeys.length;i++){
            final String key=hardKeys[i];int bit=Native950AchievementDefinitions.get(hardTasks[i]).completion.get(0).ids[0];
            out.put(bit,new Counter(){
                public void seed(Player p,int count){check(Native950BossState.setInt(p,key,15,1,count),"Hard counter state saves");}
                public void kill(Player p){Native950BossKillCount.record(p,Native950BossKey.of(key),true,100);}
            });
        }
        for(int mode=0;mode<2;mode++){
            final boolean duo=mode==1;
            out.put(48687+mode,new Counter(){
                public void seed(Player p,int count){check(Native950BossState.setInt(p,"raksha",1,duo?1:0,count),"Raksha mode counter saves");}
                public void kill(Player p){Native950BossKillCount.record(p,Native950BossKey.of("raksha"),false,100);Native950BRaksha.recordMode(p,duo);}
            });
        }
        String[] dungeonKeys={"temple-of-aminishi","dragonkin-laboratory","the-shadow-reef"};
        int[][] soloTasks={{1455,1471,1488},{1514,1529,1544},{1573,1590,1607}};
        for(int dungeon=0;dungeon<3;dungeon++)for(int boss=0;boss<3;boss++){
            Native950AchievementDefinitions.Definition task=Native950AchievementDefinitions.get(soloTasks[dungeon][boss]);
            Native950BossRecords.Boss binding=null;
            for(Native950BossRecords.Boss b:Native950BossRecords.BOSSES.values())if(b.subcategory==task.subcategory){check(binding==null,"Unique dungeon boss binding");binding=b;}
            check(binding!=null,"Dungeon boss has a saved Beasts binding");
            final Native950BossRecords.Boss b=binding;final String key=dungeonKeys[dungeon];final int index=boss;
            final Counter normal=out.get(b.killsBit);
            for(int mode=0;mode<2;mode++){
                final boolean solo=mode==1;int bit=solo?task.completion.get(0).ids[0]:b.killsBit;
                out.put(bit,new Counter(){
                    public void seed(Player p,int count){check(Native950BossState.setInt(p,key,10+index,solo?1:0,count),"Dungeon mode count saves");if(!solo)normal.seed(p,count);}
                    public void kill(Player p){check(Native950EliteDungeonRecords.record(p,key,index,b.structure,solo,100),"Real dungeon kill record commits");}
                });
            }
        }
        for(int mode=0;mode<2;mode++){
            final boolean solo=mode==0;final int field=solo?Native950BZamorakRewards.KILLS_SOLO:Native950BZamorakRewards.KILLS_GROUP;
            out.put(51440+mode,new Counter(){
                public void seed(Player p,int count){Native950BZamorakRewards.put(p,field,count);}
                public void kill(Player p){Native950BZamorakFight fight=new Native950BZamorakFight(null,null,null,Native950BZamorakRules.Mode.NORMAL,0);fight.team=solo?1:2;Native950BZamorakRewards.completed(fight,Collections.singletonList(p),100);}
            });
        }
        return out;
    }
    private static void reset(Player p){
        Native950FeatureState.put(p,Native950BossRecords.TAG,null);Native950FeatureState.put(p,Native950BossState.TAG,null);
        Native950AchievementSources.publish(p);
    }
    private static void run()throws Exception{
        Map<Integer,Counter> owners=counters();Set<Integer> audited=new TreeSet<>();
        try(Native950ProductionThirdPassAcceptance.Fixture f=new Native950ProductionThirdPassAcceptance.Fixture()){
            Player p=f.player;
            for(Native950AchievementDefinitions.Definition task:Native950AchievementDefinitions.all().values()){
                if(!task.visible()||task.completion.isEmpty())continue;
                Native950AchievementDefinitions.Condition c=task.completion.get(0);
                if(c.kind!=Native950AchievementDefinitions.Kind.VARBIT||c.target<1||c.ids.length==0)continue;
                boolean supported=true;for(int id:c.ids)if(!owners.containsKey(id))supported=false;if(!supported)continue;
                for(int id:c.ids){
                    reset(p);Counter owner=owners.get(id);owner.seed(p,(int)c.target-1);Native950AchievementSources.publish(p);
                    check(!Native950Achievements.complete(p,task.id),"Kill milestone rejects one short: "+task.id+" counter "+id);
                    owner.kill(p);Native950AchievementSources.publish(p);
                    check(Native950Achievements.complete(p,task.id),"Actual kill record reaches exact threshold: "+task.id+" counter "+id);
                    Native950FeatureState.capture(p).commit(p);Native950AchievementSources.publish(p);
                    check(Native950Achievements.complete(p,task.id),"Kill milestone survives state restore "+task.id);
                }
                if(c.ids.length>1&&c.target>=2){
                    reset(p);owners.get(c.ids[0]).seed(p,(int)c.target-1);owners.get(c.ids[1]).seed(p,1);Native950AchievementSources.publish(p);
                    check(Native950Achievements.complete(p,task.id),"Combined mode achievement sums distinct counters "+task.id);
                }
                audited.add(task.id);
            }
        }
        check(audited.size()>=390,"Expected broad boss kill counter coverage: "+audited.size());
        System.out.println("AUDITED_KILL_IDS="+audited);
        System.out.println("PASS: "+audited.size()+" boss kill achievements, "+checks+" threshold/mode/persistence checks");
    }
    public static void main(String[] args)throws Exception{
        System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");Cache.initFlatReadOnly(Paths.get(args[0]));
        Native950World.getInstance().execute(()->{run();return null;}).get(240,TimeUnit.SECONDS);System.exit(0);
    }
}
