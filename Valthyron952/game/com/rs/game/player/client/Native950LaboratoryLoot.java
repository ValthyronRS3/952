package com.rs.game.player.client;

import com.rs.cache.loaders.ItemDefinitions;
import com.rs.game.*;
import com.rs.game.npc.NPC;
import com.rs.game.item.Item;
import com.rs.game.player.Player;
import java.util.*;

final class Native950LaboratoryLoot {
    static final String KEY = Native950BDragonkinLaboratory.KEY;
    static final Map<String,List<Map<String,String>>> GROUPS = new HashMap<>();
    static final Map<Integer,Map<String,String>> MOBS = new HashMap<>();
    static final Map<Integer,List<Map<String,String>>> OTHER = new HashMap<>();
    static {
        for (Map<String,String> row : Native950BossDataTable.load(KEY,"loot.tsv")) GROUPS.computeIfAbsent(row.get("group"),k->new ArrayList<>()).add(row);
        for (Map<String,String> row : Native950BossDataTable.load(KEY,"mob-drops.tsv")) MOBS.put(n(row,"npcId"),row);
        for (Map<String,String> row : Native950BossDataTable.load(KEY,"mob-other.tsv")) OTHER.computeIfAbsent(n(row,"npcId"),k->new ArrayList<>()).add(row);
    }
    static int n(Map<String,String> row,String key) { return Integer.parseInt(row.get(key)); }
    static void verify() {
        Native950QuestPinFile.verify(Native950BossDataTable.path(KEY,"pins.properties")); Native950BossRareDrops.verify();
        for (Map<String,String> row : Native950BossDataTable.load(KEY,"loot-items.tsv")) if (!row.get("name").equals(ItemDefinitions.getItemDefinitions(n(row,"itemId")).getName())) throw new IllegalStateException("Changed Laboratory loot " + row);
    }
    static Item item(Map<String,String> row,Native950BossRandom random) {
        int id=n(row,"itemId"); if (Boolean.parseBoolean(row.get("noted"))) id=ItemDefinitions.getItemDefinitions(id).getCertId();
        if (id<1) throw new IllegalStateException("Missing noted Laboratory reward");
        return new Item(id,random.between(n(row,"low"),n(row,"high")));
    }
    static Item pick(String group,Native950BossRandom random) {
        List<Map<String,String>> rows=GROUPS.get(group);int total=0;for(Map<String,String> row:rows)total+=n(row,"weight");
        int roll=random.between(0,total-1);for(Map<String,String> row:rows){if(roll<n(row,"weight"))return item(row,random);roll-=n(row,"weight");}throw new AssertionError();
    }
    static Item noted(int id,int count) { return new Item(ItemDefinitions.getItemDefinitions(id).getCertId(),count); }
    static boolean custody(Player p,int id) {
        if (p.getInventory().containsItem(id,1)) return true;
        for(Item[] tab:p.getBank().bankTabs)for(Item item:tab)if(item!=null&&item.getId()==id)return true;
        for(Item item:Native950BossRewardContainers.contents(p,Native950BSysEliteDungeons.KEY))if(item.getId()==id)return true;
        return false;
    }
    static void boss(Native950LaboratoryRun run,int boss,NPC npc,Player p,int team) {
        WorldTile tile=run.tile(new WorldTile(new int[]{4972,5125,4910}[boss],new int[]{9144,9034,9037}[boss],0));
        Native950BossRandom random=run.battle.random(); int id=new int[]{25653,25656,25662}[boss];
        Native950BossLoot.dropAuthored(KEY,p,tile,new Item(35010,1));
        int total=Native950EliteDungeonRecords.count(p,KEY,boss,true)+Native950EliteDungeonRecords.count(p,KEY,boss,false);
        int book=boss==0?43374:43373;
        if(run.progress.story){if(boss<2&&!Native950AminishiLoot.hasBook(p,book)&&random.chance(Math.min(1D,(10D+total)/100)))award(run,p,tile,new Item(book,1),true,id);return;}
        if(boss==0)award(run,p,tile,noted(new int[]{1751,1749,1747}[random.between(0,2)],random.between(5,10)),true,id);
        if(boss==1)award(run,p,tile,noted(24372,random.between(10,15)),true,id);
        boolean pet=boss==2&&!Native950BossPets.owned(p,4537)&&!custody(p,43397)&&!custody(p,47546)
                &&random.chance(Native950BossPets.chanceWithThreshold(total,0,team==1?300:team==2?1000:1500,team==1?60:team==2?200:300));
        if(pet)award(run,p,tile,new Item(43397,1),true,id);
        else if(random.chance(1D/(team==1?83:team==2?166:250)))award(run,p,tile,new Item(new int[]{43391,43389,43393}[boss],1),true,id);
        else if(boss<2){
            if(!Native950AminishiLoot.hasBook(p,book)&&random.chance(Math.min(1D,((team==1?75D:team==2?50D:42D)+total)/1000)))award(run,p,tile,new Item(book,1),true,id);
            else {int low=boss==0?5:10;int high=team==1?(boss==0?25:30):team==2?(boss==0?14:19):low;award(run,p,tile,new Item(42954,random.between(low,high)),true,id);}
        } else award(run,p,tile,new Item(43165,energy(team,random)),true,id);
        if(boss==2)award(run,p,tile,pick("dragon-main",random),true,id);
        shared(run,p,tile,id,true,340,650,10,40);tertiary(run,p,tile,id,true);
        if(random.chance(1D/50))award(run,p,tile,new Item(new int[]{63504,63506,63071}[boss],1),true,id);
    }
    static int energy(int team,Native950BossRandom random) {
        int[][] weights={{505,250,150,80,10,5},{498,250,150,86,11,5},{498,250,150,87,10,5}};
        int[][][] amounts={{{4,8},{7,11},{11,19},{20,40},{40,60},{90,110}},{{2,4},{4,6},{6,10},{10,20},{20,30},{45,55}},{{1,2},{2,3},{4,7},{7,14},{13,20},{30,37}}};
        int roll=random.between(0,999),i=0;while(roll>=weights[team-1][i])roll-=weights[team-1][i++];return random.between(amounts[team-1][i][0],amounts[team-1][i][1]);
    }
    static void mob(Native950LaboratoryRun run,NPC npc,Player p,boolean mini) {
        Map<String,String> row=MOBS.get(npc.getId());if(row==null)return;WorldTile tile=new WorldTile(npc);int bones=n(row,"bones");
        if(bones>0)Native950BossLoot.dropAuthored(KEY,p,tile,new Item(bones,1));
        for(Map<String,String> extra:OTHER.getOrDefault(npc.getId(),Collections.emptyList()))if(n(extra,"weight")==0)award(run,p,tile,item(extra,run.battle.random()),mini,npc.getId());
        if(run.progress.story)return;
        if(npc.getId()==25681)award(run,p,tile,new Item(new int[]{1751,1749,1747}[run.battle.random().between(0,2)],1),mini,npc.getId());
        shared(run,p,tile,npc.getId(),mini,n(row,"alch"),n(row,"currency"),n(row,"supplies"),n(row,"lucky"));tertiary(run,p,tile,npc.getId(),mini);
    }
    static void shared(Native950LaboratoryRun run,Player p,WorldTile tile,int id,boolean boss,int alch,int currency,int supplies,int lucky) {
        Native950BossRandom random=run.battle.random();boolean charm=p.getInventory().containsItem(43378,1);int roll=random.between(0,999);
        if(roll<alch){award(run,p,tile,pick("alch",random),boss,id);return;}roll-=alch;
        int money=currency-(charm?lucky:0);if(roll<money){award(run,p,tile,pick("currency",random),boss,id);return;}roll-=money;
        if(roll<supplies){award(run,p,tile,pick("supplies",random),boss,id);return;}roll-=supplies;
        if(charm){if(roll<lucky){if(Native950Skilling.consumeItem(p,43378,1))award(run,p,tile,pick("lucky",random),boss,id);return;}roll-=lucky;}
        for(Map<String,String> extra:OTHER.getOrDefault(id,Collections.emptyList())){int weight=n(extra,"weight");if(weight==0||id==25681&&n(extra,"itemId")!=31189)continue;if(roll<weight){award(run,p,tile,item(extra,random),boss,id);return;}roll-=weight;}
    }
    static void tertiary(Native950LaboratoryRun run,Player p,WorldTile tile,int id,boolean boss) {
        Native950BossRandom random=run.battle.random();if(random.chance(1D/150))for(Item item:Native950BossRareDrops.roll(random))Native950BSysEliteDungeons.award(p,"common-rares",tile,item,boss,random);
        int charm=random.between(0,999999);int item=charm<93666?12158:charm<414026?12159:charm<668985?12163:-1;if(item>0)award(run,p,tile,new Item(item,1),boss,id);
    }
    static void award(Native950LaboratoryRun run,Player p,WorldTile tile,Item item,boolean boss,int id) {
        int received=Native950BSysEliteDungeons.awardAmount(p,KEY,tile,item,boss,run.battle.random());if(received>0)Native950BossRecords.recordDrop(p,id,item.getId(),received);
    }
    private Native950LaboratoryLoot() { }
}
