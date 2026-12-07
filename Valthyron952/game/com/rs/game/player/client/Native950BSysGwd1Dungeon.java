package com.rs.game.player.client;

import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.utils.Utils;
import java.nio.ByteBuffer;
import java.util.*;

/** Persistent four-faction KC and the dungeon's real entrances. Soulstones are obsolete since July 2026. */
final class Native950BSysGwd1Dungeon implements Native950BossModule {
    static final String KEY="sys:gwd1-dungeon";
    static final String[] GODS={"Bandos","Saradomin","Armadyl","Zamorak"};
    private static final int[][] LOBBIES={{84022,2856,5357,2857,5357,2856,5357},{84026,2919,5265,2919,5264,2919,5265},{84024,2831,5284,2830,5284,2831,5284},{84028,2925,5340,2925,5339,2925,5340}};
    public String key(){return KEY;}
    public void verifyCacheBindings(){Native950QuestPinFile.verify("/native950/bosses/gwd1-dungeon/pins.properties");}
    static int count(Player p,int faction){return Math.max(0,Math.min(200,Native950BossState.getInt(p,KEY,0,faction)));}
    static void setCount(Player p,int faction,int amount){if(!Native950BossState.setInt(p,KEY,0,faction,Math.max(0,Math.min(200,amount))))throw new IllegalStateException("Unable to save faction kill count");}
    static String entryRefusal(Player p,int faction){
        if(p.getSkills().getLevelForXp(Native950Gwd1Room.ALL[faction].skill)<70)return "You need level 70 "+Skills.SKILL_NAME[Native950Gwd1Room.ALL[faction].skill]+" to enter this encampment.";
        if(count(p,faction)<40)return "You need 40 "+GODS[faction]+" kill count to enter this encounter.";
        try{Native950BossState.prepare(p,KEY,0,counts(p,faction,count(p,faction)-40));}catch(IllegalArgumentException full){return "Your boss progress could not be saved. No kill count has been spent.";}
        return null;
    }
    private static byte[] counts(Player p,int changed,int value){ByteBuffer out=ByteBuffer.allocate(16);for(int i=0;i<4;i++)out.putInt(i==changed?value:count(p,i));return out.array();}
    static void spend(Player p,int faction){String refusal=entryRefusal(p,faction);if(refusal!=null)throw new IllegalStateException(refusal);if(!Native950BossState.set(p,KEY,0,counts(p,faction,count(p,faction)-40)))throw new IllegalStateException("Faction entry progress was not saved");}
    static int faction(int id){
        if(id==6260||id==6261||id==6263||id==6265||id>=6268&&id<=6283||id==17098||id==17099||id==374||id==9184||id==9185)return 0;
        if(id==6247||id==6248||id==6250||id==6252||id>=6254&&id<=6259||id==17084||id==17085)return 1;
        if(id==6222||id==6223||id==6225||id==6227||id>=6229&&id<=6246||id==17095)return 2;
        if(id==6203||id==6204||id==6206||id==6208||id>=6210&&id<=6221||id==17093||id==17094||id==3406)return 3;
        return -1;
    }
    private static boolean dungeon(WorldTile t){return t!=null&&t.getPlane()==0&&t.getX()>=2800&&t.getX()<=2940&&t.getY()>=5230&&t.getY()<=5378;}
    private static boolean follower(NPC n){return n!=null&&dungeon(n)&&faction(n.getId())>=0&&Native950BossBattle.of(n)==null;}
    public int[] npcIds(){List<Integer> ids=new ArrayList<>();for(int i=6203;i<=6283;i++)if(faction(i)>=0)ids.add(i);for(int i:new int[]{17098,17099,17084,17085,17095,17093,17094,374,9184,9185,3406})ids.add(i);return ids.stream().mapToInt(Integer::intValue).toArray();}
    public void onNpcDeath(Player credited,NPC n){int faction=faction(n.getId());if(credited!=null&&faction>=0&&(dungeon(n)||Native950BossBattle.of(n)!=null))setCount(credited,faction,count(credited,faction)+1);}
    public int aggressionRadius(NPC n){return follower(n)?7:-1;}
    public Boolean tolerant(Player p,NPC n){return follower(n)?Boolean.FALSE:null;}
    public boolean aggressionSuppressed(Player p,NPC n){return follower(n)&&protectedByEquipment(p,faction(n.getId()));}
    static boolean protectedByEquipment(Player p,int faction){
        for(Item item:p.getEquipment().getItems().getItems())if(item!=null&&(Native950Gwd1GodEquipment.mask(item.getId())&(1<<faction))!=0)return true;return false;
    }
    static void pray(Player p,int faction){
        if(p.getAttackedByDelay()>Utils.currentTimeMillis()){p.sendMessage("You must wait until you are out of combat to pray at this altar.");return;}
        int bonus=0;for(Item item:p.getEquipment().getItems().getItems())if(item!=null&&Native950Gwd1GodEquipment.mask(item.getId())==(1<<faction))bonus+=10;
        p.getPrayer().setPrayerpoints(p.getSkills().getLevelForXp(Skills.PRAYER)*10+bonus);p.sendMessage("You recharge your Prayer points.");
    }
    public int[] objectIds(){return new int[]{84022,84024,84026,84028,26384,26439,75462,75463,26293,35390};}
    public boolean acceptsObject(Player p,WorldObject o,int option){
        if(o==null)return false;for(int[] row:LOBBIES)if(o.getId()==row[0]&&o.getX()==row[1]&&o.getY()==row[2]&&o.getPlane()==0)return option==1;
        if(o.getPlane()!=0)return false;
        return option==1&&(o.getId()==26384&&o.getX()==2851&&o.getY()==5334||o.getId()==26439&&o.getX()==2887&&(o.getY()==5338||o.getY()==5344)||o.getId()==75463&&o.getX()==2872&&o.getY()==5276||o.getId()==75462&&o.getX()>=2912&&o.getX()<=2920&&o.getY()>=5276&&o.getY()<=5299||o.getId()==26293&&o.getX()==2882&&o.getY()==5312)||o.getId()==35390&&o.getX()==2907&&o.getY()==3709&&(option==1||option==2&&!Native950Agility.handles(o,2)/* SKILLS11P2 agility: Squeeze past is the Agility shortcut row */);
    }
    public void useObject(Player p,WorldObject o,int option){
        for(int f=0;f<LOBBIES.length;f++){int[] r=LOBBIES[f];if(o.getId()!=r[0])continue;boolean inside=f==0?p.getX()>r[1]:f==2?p.getX()<r[1]:p.getY()<r[2];if(!inside&&count(p,f)<40){p.sendMessage("You need 40 "+GODS[f]+" kill count to pass this door.");return;}move(p,r[inside?5:3],r[inside?6:4]);return;}
        int id=o.getId();
        // The chasm has two exact, cache-validated banks. Reuse the navigation owner's
        // placement/side/level checks: the old north landing (2872,5278) is inside the chasm
        // in cache 2721, so the boss hook intercepted and refused every return journey.
        if(id==75463){
            String refusal=Native950ObjectDestinations.use(p,o,option);
            if(refusal!=null)p.sendMessage(refusal);
            else if(p.getNative950Combat()!=null)p.getNative950Combat().stop(p);
            return;
        }
        if(id==26293){move(p,2916,3739);return;}
        if(id==35390){int skill=option==1?Skills.STRENGTH:Skills.AGILITY;if(p.getSkills().getLevel(skill)<60){p.sendMessage("You need level 60 "+Skills.SKILL_NAME[skill]+" to pass the boulder.");return;}move(p,2907,p.getY()<3711?3713:3708);return;}
        int skill=id==26384?Skills.STRENGTH:id==26439?Skills.HITPOINTS:Skills.AGILITY;
        boolean entering=id==26384?p.getX()>=2851:id==26439?p.getY()<=5338:id==75462;
        if(entering&&p.getSkills().getLevelForXp(skill)<70){p.sendMessage("You need an unboosted "+Skills.SKILL_NAME[skill]+" level of 70.");return;}
        if(id==26384){if(entering&&!p.getInventory().containsItem(2347,1)&&!Native950Toolbelt.has(p,2347)){p.sendMessage("You need a hammer to sound the gong.");return;}move(p,entering?2850:2851,5334);}
        else if(id==26439){if(entering)p.getPrayer().setPrayerpoints(0);move(p,2887,entering?5344:5338);}
        else if(o.getX()<2918)move(p,p.getX()<2913?2915:2911,5298);else move(p,2919,p.getY()>5277?5275:5279);
    }
    private static void move(Player p,int x,int y){WorldTile t=Native950Gwd1Room.tile(x,y);if(!Native950BossAreas.floorFree(t,1)){p.sendMessage("That landing tile is obstructed.");return;}if(p.getNative950Combat()!=null)p.getNative950Combat().stop(p);p.setNextWorldTile(t);}
    public String describe(Player p){return "God Wars kill count: Bandos "+count(p,0)+", Saradomin "+count(p,1)+", Armadyl "+count(p,2)+", Zamorak "+count(p,3)+".";}
}
