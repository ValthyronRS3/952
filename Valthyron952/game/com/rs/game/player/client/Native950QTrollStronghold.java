package com.rs.game.player.client;

import com.rs.cache.loaders.ItemDefinitions;
import com.rs.cache.loaders.NPCDefinitions;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.item.floor.FloorItem;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import java.util.*;

/** Troll Stronghold: paired950 definition85; Wiki37182727 and transcript37180550. */
final class Native950QTrollStronghold extends Native950QuestBase {
    static final int KEY=113, DEFINITION=85, VARIABLE=2347, STARTED=10, GODRIC_FREE=40, COMPLETE=50;
    static final int DAD_DEFEATED=1, EADGAR_FREE=2, PRISON_OPEN=4, SECRET_OPEN=8, LAMPS_SHIFT=4, LAMPS_MASK=3<<LAMPS_SHIFT;
    static final int DENULTH=1060,DUNSTAN=1082,DAD=1125,GODRIC=879,EADGAR=880;
    static final int PRISON_KEY=3135,CELL_KEY_1=3136,CELL_KEY_2=3137,LAMP=13227,BOOTS=18788,ROCK_BOOTS=3105;
    static final WorldTile DENULTH_TILE=t(2918,3561,0),DUNSTAN_TILE=t(2926,3551,0),DAD_TILE=t(2920,3606,0),GODRIC_TILE=t(2827,10077,0),EADGAR_TILE=t(2829,10083,0);
    static final int[] NPCS={DENULTH,DUNSTAN,DAD,1115,1116,1117,1126,1127,1128,1129,GODRIC,EADGAR,1113,1114};
    static final int[] OBJECTS={34836,34839,3748,35391,34395,3758,3761,3762,3765,3767,3780,3788,3789};
    static final Native950QuestRewards.Reward REWARD=Native950QuestRewards.Reward.of(new Item(LAMP),new Item(LAMP));
    Native950QTrollStronghold(){super(KEY,DEFINITION,"Troll Stronghold");}
    static Native950QTrollStronghold module(){return (Native950QTrollStronghold)Native950QuestRegistry.implementation(KEY);}
    static WorldTile t(int x,int y,int z){return new WorldTile(x,y,z);}
    static boolean near(NPC n,int id,WorldTile home){return n!=null&&n.getId()==id&&n.getPlane()==home.getPlane()&&n.withinDistance(home,5);}
    boolean flag(Player p,int mask){return valid(p)&&(questFlags(p)&mask)==mask;}
    boolean active(Player p){return valid(p)&&stage(p)>=STARTED&&stage(p)<COMPLETE;}
    boolean freed(Player p,int who){return valid(p)&&(who==GODRIC?stage(p)>=GODRIC_FREE:flag(p,EADGAR_FREE));}
    static int lampsUsed(int flags){return (flags&LAMPS_MASK)>>>LAMPS_SHIFT;}
    @Override protected boolean legal(int s,int f){
        if(s==0)return f==0;
        if((f&~(DAD_DEFEATED|EADGAR_FREE|PRISON_OPEN|SECRET_OPEN|LAMPS_MASK))!=0||lampsUsed(f)>2)return false;
        if((f&(PRISON_OPEN|EADGAR_FREE|SECRET_OPEN))!=0&&(f&DAD_DEFEATED)==0)return false;
        if((f&(EADGAR_FREE|SECRET_OPEN))!=0&&(f&PRISON_OPEN)==0)return false;
        if(s==STARTED)return (f&LAMPS_MASK)==0;
        if(s==GODRIC_FREE)return (f&(DAD_DEFEATED|PRISON_OPEN))==(DAD_DEFEATED|PRISON_OPEN)&&(f&LAMPS_MASK)==0;
        return s==COMPLETE&&(f&(DAD_DEFEATED|PRISON_OPEN|EADGAR_FREE))==(DAD_DEFEATED|PRISON_OPEN|EADGAR_FREE);
    }
    @Override public int[] completedState(){return new int[]{COMPLETE,DAD_DEFEATED|PRISON_OPEN|EADGAR_FREE|Native950QuestRewards.DELIVERED};}
    @Override protected List<String> journal(Player p,int s,int f){
        if(s==0)return Arrays.asList("I can begin this quest by speaking to Commander Denulth in Burthorpe.","I need to have completed Death Plateau, with level 15 Agility and level 30 Thieving.");
        if(s==COMPLETE)return Arrays.asList("<col=ffcc66>QUEST COMPLETE!</col>","I rescued Godric and Eadgar from the troll prison.","Dunstan rewarded me with two mysterious lamps.");
        List<String> lines=new ArrayList<>();lines.add("I promised Commander Denulth that I would rescue Godric.");
        if((f&DAD_DEFEATED)==0)lines.add("I need climbing boots to cross the rocks, then I must defeat Dad in the troll arena.");
        else if((f&PRISON_OPEN)==0)lines.add("A troll general carries the key to the prison in the stronghold.");
        else {if(s<GODRIC_FREE)lines.add("Twig carries the key to Godric's cell.");if((f&EADGAR_FREE)==0)lines.add("Berry carries the key to Eadgar's cell.");if(s==GODRIC_FREE&&(f&EADGAR_FREE)!=0)lines.add("Both prisoners are free. I should return to Dunstan in Burthorpe.");}
        return lines;
    }
    @Override protected String owedLine(Player p){return "Make room in your backpack, then collect your lamps from Dunstan.";}
    @Override protected void verifyMore(Native950QuestCatalog.Quest q){
        if(variable()!=VARIABLE||varbit()||started()!=STARTED||completed()!=COMPLETE||q.points!=1||q.number(7158,-1)!=123||!q.prerequisites.equals(Collections.singletonList(140)))throw new IllegalStateException("Troll quest identity changed");
        if(q.skills.size()!=2||!Arrays.equals(q.skills.get(0),new int[]{Skills.AGILITY,15})||!Arrays.equals(q.skills.get(1),new int[]{Skills.THIEVING,30}))throw new IllegalStateException("Troll requirements changed");
        Native950AchievementDefinitions.Definition achievement=Native950AchievementDefinitions.get(123);if(achievement==null||achievement.removed||!"Troll Stronghold".equals(achievement.name)||achievement.completion.size()!=1)throw new IllegalStateException("Troll achievement changed");Native950AchievementDefinitions.Condition condition=achievement.completion.get(0);if(condition.kind!=Native950AchievementDefinitions.Kind.QUEST||condition.target!=1||!Arrays.equals(condition.ids,new int[]{DEFINITION}))throw new IllegalStateException("Troll achievement quest binding changed");
        for(int[] row:new int[][]{{DAD,77},{1115,91},{1116,91},{1117,91},{1126,75},{1127,75},{1128,75},{1129,75}})if(NPCDefinitions.getNPCDefinitions(row[0]).combatLevel!=row[1])throw new IllegalStateException("Troll level changed "+row[0]);
        String[] names={"Commander Denulth","Dunstan","Dad","Troll general","Troll general","Troll general","Twig","Berry","Twig","Berry","Godric","Eadgar"};
        for(int i=0;i<names.length;i++)if(!names[i].equals(NPCDefinitions.getNPCDefinitions(NPCS[i]).name))throw new IllegalStateException("Troll NPC changed "+NPCS[i]);
        if(!"Pickpocket".equals(NPCDefinitions.getNPCDefinitions(1128).menuOptions[2])||!"Pickpocket".equals(NPCDefinitions.getNPCDefinitions(1129).menuOptions[2]))throw new IllegalStateException("Guard options changed");
        NPCDefinitions godric=NPCDefinitions.getNPCDefinitions(1114);if(godric.varId!=VARIABLE||godric.transformTo.length!=41)throw new IllegalStateException("Godric morph changed");for(int i=0;i<40;i++)if(godric.transformTo[i]!=GODRIC)throw new IllegalStateException("Godric stage changed");if(godric.transformTo[40]!=-1)throw new IllegalStateException("Godric completion changed");
        NPCDefinitions eadgar=NPCDefinitions.getNPCDefinitions(1113);com.rs.cache.loaders.VarBitDefinitions bit=com.rs.cache.loaders.VarBitDefinitions.getClientVarpBitDefinitions(10909);if(eadgar.varbitId!=10909||!Arrays.equals(eadgar.transformTo,new int[]{EADGAR,-1})||bit.baseVar!=2348||bit.startBit!=0||bit.endBit!=0)throw new IllegalStateException("Eadgar release state changed");
        String[] itemNames={"Prison key","Cell key 1","Cell key 2","Mysterious lamp"};for(int i=0;i<4;i++)if(!itemNames[i].equals(ItemDefinitions.getItemDefinitions(itemIds()[i]).getName()))throw new IllegalStateException("Troll item changed");
        ItemDefinitions lamp=ItemDefinitions.getItemDefinitions(LAMP);if(lamp.getCSOpcode(58)!=100000||lamp.getCSOpcode(124)!=30||!"Rub".equals(lamp.inventoryOptions[0]))throw new IllegalStateException("Troll lamp changed");
    }
    @Override protected void extraVars(Player p){if(valid(p))writeBit(p,10909,freed(p,EADGAR)?1:0);}
    @Override public int[] npcIds(){return NPCS.clone();}
    @Override public int[] objectIds(){return OBJECTS.clone();}
    @Override public int[] itemIds(){return new int[]{PRISON_KEY,CELL_KEY_1,CELL_KEY_2,LAMP};}
    @Override public WorldTile devTile(){return DENULTH_TILE;}
    @Override public String topic(Player p,NPC n){return n.getId()==DENULTH||n.getId()==DUNSTAN?"Troll Stronghold":null;}
    @Override public boolean handlesNpc(Player p,NPC n,int op){
        if(!valid(p)||n==null)return false;
        if(op==1&&(near(n,DENULTH,DENULTH_TILE)||near(n,DUNSTAN,DUNSTAN_TILE)))return n.getId()==DENULTH?(stage(p)>0||Native950QuestRequirements.met(p,Native950QuestRequirements.definition(KEY))):stage(p)>0;
        if(Native950QTrollStrongholdEncounter.owns(p,n)){if(op==3&&(n.getId()==1128||n.getId()==1129))return active(p)&&flag(p,PRISON_OPEN);return op==1&&(n.getId()==DAD||n.getId()==GODRIC||n.getId()==EADGAR);}
        return false;
    }
    @Override public void interactNpc(Player p,NPC n,int op){if(!handlesNpc(p,n,op)||!Native950QuestReach.nearNpc(p,n))return;if(op==3)Native950QTrollStrongholdEncounter.pickpocket(this,p,n);else Native950QTrollStrongholdTalk.talk(this,p,n);}
    @Override public boolean handlesItem(Player p,int id,String option){return id==LAMP&&"Rub".equalsIgnoreCase(option);}
    @Override public void useInventory(Player p,int slot,int id,String option){if(handlesItem(p,id,option))Native950QTrollStrongholdLamps.rub(this,p,slot);}
    @Override public void onNpcDeath(Player p,NPC n){Native950QTrollStrongholdEncounter.died(this,p,n);}
    @Override public String attackRefusal(Player p,NPC n){return Native950QTrollStrongholdEncounter.attackRefusal(this,p,n);}
    @Override public boolean visible(Player p,NPC n){return Native950QTrollStrongholdEncounter.visible(this,p,n);}
    @Override public void playerTick(Player p){Native950QTrollStrongholdEncounter.tick(this,p);}
    @Override public void afterMovement(Player p,int x,int y,int z){Native950QTrollStrongholdRoute.moved(this,p);}
    @Override public void onLogout(Player p){Native950QTrollStrongholdEncounter.clear(p);}
    @Override public void onPlayerDeath(Player p){Native950QTrollStrongholdEncounter.clear(p);}
    @Override public boolean canTake(Player p,FloorItem item){return item.getId()!=PRISON_KEY&&item.getId()!=CELL_KEY_1&&item.getId()!=CELL_KEY_2||active(p)&&flag(p,DAD_DEFEATED)&&!Native950QuestExchange.owns(p,item.getId());}
    @Override public boolean acceptsObject(Player p,WorldObject o,int op){return op==1&&Native950QTrollStrongholdRoute.handles(o);}
    @Override public WorldTile approach(Player p,WorldObject o,int op){return Native950QTrollStrongholdRoute.approach(p,o);}
    @Override public void useObject(Player p,WorldObject o,int op){if(acceptsObject(p,o,op))Native950QTrollStrongholdRoute.use(this,p,o);}
    @Override public boolean acceptsItemOnObject(Player p,WorldObject o,int item){return Native950QTrollStrongholdRoute.key(o)==item;}
    @Override public void useItemOnObject(Player p,WorldObject o,int slot,int item){Item held=p.getInventory().getItem(slot);if(held!=null&&held.getId()==item&&acceptsItemOnObject(p,o,item))Native950QTrollStrongholdRoute.unlock(this,p,o,slot);}
    void dadDefeated(Player p){if(active(p)&&!flag(p,DAD_DEFEATED))set(p,stage(p),flags(p)|DAD_DEFEATED);}
    boolean bothFree(Player p){return at(p,GODRIC_FREE)&&flag(p,EADGAR_FREE);}
    void complete(Player p,NPC n){if(bothFree(p))Native950QuestRewards.complete(p,this,GODRIC_FREE,questFlags(p),REWARD,()->near(n,DUNSTAN,DUNSTAN_TILE)&&Native950QuestReach.nearNpc(p,n)&&bothFree(p));}
}
