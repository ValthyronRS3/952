package com.rs.game.player.client;

import com.rs.cache.loaders.ItemDefinitions;
import com.rs.game.WorldTile;
import com.rs.game.npc.NPC;
import com.rs.game.item.Item;
import com.rs.game.player.Player;
import java.util.*;

/** Current Shadow Reef tables, including each floor's actual nothing slots. */
final class Native950ShadowReefLoot {
    static final String KEY="the-shadow-reef";
    static final Map<String,List<Map<String,String>>> GROUPS=new HashMap<>();
    static final Map<String,Map<String,String>> MOBS=new HashMap<>();
    static final Map<Integer,List<Map<String,String>>> OTHER=new HashMap<>();
    static final int[] PIECES={47490,47492,47494};
    static {
        for(Map<String,String> row:Native950BossDataTable.load(KEY,"loot.tsv"))GROUPS.computeIfAbsent(row.get("group"),k->new ArrayList<>()).add(row);
        for(Map<String,String> row:Native950BossDataTable.load(KEY,"mob-drops.tsv"))if(MOBS.put(row.get("npcId")+":"+row.get("floor"),row)!=null)throw new IllegalStateException("Duplicate Reef mob table");
        for(Map<String,String> row:Native950BossDataTable.load(KEY,"mob-other.tsv"))OTHER.computeIfAbsent(n(row,"npcId"),k->new ArrayList<>()).add(row);
    }
    static int n(Map<String,String> row,String key){return Integer.parseInt(row.get(key));}
    static void verify(){
        Native950QuestPinFile.verify(Native950BossDataTable.path(KEY,"pins.properties"));Native950BossRareDrops.verify();
        for(Map<String,String> row:Native950BossDataTable.load(KEY,"loot-items.tsv"))if(!row.get("name").equals(ItemDefinitions.getItemDefinitions(n(row,"itemId")).getName()))throw new IllegalStateException("Changed Reef loot "+row);
        for(List<Map<String,String>> rows:GROUPS.values())for(Map<String,String> row:rows){if(n(row,"weight")<1||n(row,"low")<1||n(row,"high")<n(row,"low"))throw new IllegalStateException("Invalid Reef loot row "+row);if(n(row,"itemId")>0&&Boolean.parseBoolean(row.get("noted"))&&ItemDefinitions.getItemDefinitions(n(row,"itemId")).getCertId()<1)throw new IllegalStateException("Missing Reef note "+row);}
        for(Map<String,String> r:MOBS.values())if(n(r,"alch")+n(r,"currency")+n(r,"supplies")+n(r,"extraWeight")>n(r,"denominator")||n(r,"lucky")>n(r,"currency"))throw new IllegalStateException("Invalid Reef mob weights "+r);
    }
    static Item item(Map<String,String> row,Native950BossRandom random){int id=n(row,"itemId");if(id==0)return null;if(Boolean.parseBoolean(row.get("noted")))id=ItemDefinitions.getItemDefinitions(id).getCertId();return new Item(id,random.between(n(row,"low"),n(row,"high")));}
    static Item pick(String group,Native950BossRandom random){return pick(group,random,false);}
    static Item pick(String group,Native950BossRandom random,boolean bookOwned){
        List<Map<String,String>> rows=GROUPS.get(group);if(rows==null)throw new IllegalStateException("Missing Reef group "+group);int total=0;
        for(Map<String,String> r:rows)total+=weight(r,bookOwned);int roll=random.between(0,total-1);
        for(Map<String,String> r:rows){int w=weight(r,bookOwned);if(roll<w)return item(r,random);roll-=w;}throw new AssertionError();
    }
    static int weight(Map<String,String> row,boolean bookOwned){return n(row,"weight")*(bookOwned&&n(row,"itemId")==42954?2:1);}
    static boolean custody(Player p,int id){return Native950LaboratoryLoot.custody(p,id);}
    static boolean petEligible(Player p){return !Native950BossPets.owned(p,4539)&&!custody(p,47535);}
    static double petChance(int total,int team){return Native950BossPets.chanceWithThreshold(total,0,team==1?300:team==2?1000:1500,team==1?60:team==2?200:300);}
    static void boss(Native950ShadowReefRun run,int boss,NPC npc,Player p,int team){
        if(boss<0||boss>2||team<1||team>3)throw new IllegalArgumentException("Invalid Reef reward context");
        WorldTile tile=run.tile(new WorldTile(new int[]{5471,5284,5411}[boss],new int[]{9110,9129,9187}[boss],new int[]{2,1,1}[boss]));
        Native950BossRandom random=run.battle.random();int id=new int[]{26050,26053,26062}[boss];
        Native950BossLoot.dropAuthored(KEY,p,tile,new Item(boss==0?35010:526,1));
        int total=Native950EliteDungeonRecords.count(p,KEY,boss,true)+Native950EliteDungeonRecords.count(p,KEY,boss,false),book=boss==0?47468:47469;
        if(run.progress.story){if(boss<2&&!Native950AminishiLoot.hasBook(p,book)&&random.chance(Math.min(1D,(10D+total)/100)))award(run,p,tile,new Item(book,1),true,id);return;}
        if(boss<2){boolean own=Native950AminishiLoot.hasBook(p,book);if(!own&&random.chance(Math.min(1D,((boss==0?150D:100D)+10D*total)/1000)))award(run,p,tile,new Item(book,1),true,id);else award(run,p,tile,pick((boss==0?"leviathan":"taraket")+team,random,own),true,id);}
        else {
            // Unique, main and secondary are separately published tables. Pet replaces the main roll.
            if(random.chance(1D/(team==1?55:team==2?111:166)))crossbow(run,p,tile);
            if(petEligible(p)&&random.chance(petChance(total,team)))award(run,p,tile,new Item(47535,1),true,id);else award(run,p,tile,pick("ambassador"+team,random),true,id);
            award(run,p,tile,pick("secondary"+team,random),true,id);
        }
        shared(run,p,tile,id,true,1000,250,650,100,150,3,2,0,0);tertiary(run,p,tile,id,true,true,true);
        if(random.chance(1D/50))award(run,p,tile,new Item(new int[]{63508,63510,63039}[boss],1),true,id);
        if(boss==2)trilogy(run,p,tile);
    }
    static boolean crossbow(Native950ShadowReefRun run,Player p,WorldTile tile){
        byte[] before=Native950BossState.get(p,KEY,1);int saved=Native950BossState.getInt(p,KEY,1,0),index=saved>=1&&saved<=3?saved-1:run.battle.random().between(0,2);
        // Reserve before chest mutation, avoiding a stale prepared envelope overwriting its new contents.
        if(!Native950BossState.setInt(p,KEY,1,0,(index+1)%3+1))return false;
        boolean delivered=false;try{delivered=award(run,p,tile,new Item(PIECES[index],1),true,26062)>0;return delivered;}
        finally{if(!delivered&&!Native950BossState.set(p,KEY,1,before))throw new IllegalStateException("Reef crossbow cycle rollback failed");}
    }
    static boolean trilogy(Native950ShadowReefRun run,Player p,WorldTile tile){
        if(run.progress.story||run.battle.practice())return false;
        Native950BossFight finalBoss=run.ambassador==null?null:run.ambassador.f;
        if(Native950BSysEliteDungeons.trilogy(p)!=2){Native950BSysEliteDungeons.completed(p,3,finalBoss);return false;}
        if(!Native950AchievementTrilogy.preflight(p,3,finalBoss))return false;
        return Native950AchievementTrilogy.reward(run,p,tile,new Item(run.battle.random().chance(1D/15)?47530:47531,1));
    }
    static Map<String,String> mobRow(int id,int floor){Map<String,String> r=MOBS.get(id+":"+floor);return r==null?MOBS.get(id+":0"):r;}
    static void mob(Native950ShadowReefRun run,NPC npc,Player p,boolean mini,int floor){
        Map<String,String> row=mobRow(npc.getId(),floor);if(row==null)return;WorldTile tile=new WorldTile(npc);int bones=n(row,"bones"),id=npc.getId();
        if(bones>0)Native950BossLoot.dropAuthored(KEY,p,tile,new Item(bones,1));if(run.progress.story)return;
        Native950BossRandom random=run.battle.random();
        for(Map<String,String> extra:OTHER.getOrDefault(id,Collections.emptyList()))if(n(extra,"denominator")==0||random.chance(1D/n(extra,"denominator")))award(run,p,tile,item(extra,random),mini,id);
        shared(run,p,tile,id,mini,n(row,"denominator"),n(row,"alch"),n(row,"currency"),n(row,"supplies"),n(row,"lucky"),n(row,"tier"),n(row,"suppliesTier"),n(row,"extra"),n(row,"extraWeight"));
        if(id==26212&&random.chance(1D/100))award(run,p,tile,pick("demon",random),mini,id);
        // Adrenaline urn44210 use/unlock is unavailable; current custody prevents duplicate held items.
        if((id>=26150&&id<=26153||id==26212)&&!custody(p,44210)&&random.chance(1D/(id==26212?400:1024)))award(run,p,tile,new Item(44210,1),mini,id);
        tertiary(run,p,tile,id,mini,n(row,"rdt")!=0,n(row,"charms")!=0);
    }
    static void shared(Native950ShadowReefRun run,Player p,WorldTile tile,int id,boolean boss,int denominator,int alch,int currency,int supplies,int lucky,int tier,int supplyTier,int extra,int extraWeight){
        Native950BossRandom random=run.battle.random();boolean charm=p.getInventory().containsItem(47519,1);int roll=random.between(0,denominator-1);
        if(roll<alch){award(run,p,tile,pick("alch"+tier,random),boss,id);return;}roll-=alch;
        int money=currency-(charm?lucky:0);if(roll<money){award(run,p,tile,pick("currency"+tier,random),boss,id);return;}roll-=money;
        if(roll<supplies){award(run,p,tile,pick("supplies"+supplyTier,random),boss,id);return;}roll-=supplies;
        if(charm){if(roll<lucky){if(Native950Skilling.consumeItem(p,47519,1))award(run,p,tile,pick("lucky",random),boss,id);return;}roll-=lucky;}
        if(roll<extraWeight){Item reward=extra==-1?pick("demon",random):new Item(extra,extra==32341?random.between(5,10):1);award(run,p,tile,reward,boss,id);}
    }
    static void tertiary(Native950ShadowReefRun run,Player p,WorldTile tile,int id,boolean boss,boolean rdt,boolean charms){
        Native950BossRandom random=run.battle.random();if(rdt&&random.chance(1D/150))for(Item item:Native950BossRareDrops.roll(random))Native950BSysEliteDungeons.award(p,"common-rares",tile,item,boss,random);
        if(charms){int roll=random.between(0,999999);int item=roll<93666?12158:roll<414026?12159:roll<668985?12163:-1;if(item>0)award(run,p,tile,new Item(item,1),boss,id);}
    }
    static int award(Native950ShadowReefRun run,Player p,WorldTile tile,Item item,boolean boss,int id){if(item==null)return 0;int received=Native950BSysEliteDungeons.awardAmount(p,KEY,tile,item,boss,run.battle.random());if(received>0)Native950BossRecords.recordDrop(p,id,item.getId(),received);return received;}
    private Native950ShadowReefLoot(){}
}
