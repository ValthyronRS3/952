package com.rs.game.player.client;

import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.item.Item;
import com.rs.game.player.Player;
import com.rs.game.tasks.WorldTask;
import com.rs.game.tasks.WorldTasksManager;
import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

/** Shared lifecycle for production portables: range, well, crafter, sawmill and fletcher. RS3 Wiki, 30 September 2026 UTC. */
public final class Native950ProductionPortables {
    public static final int ITEM_ON_OBJECT_MODE=181;
    static final int FIVE_MINUTES=500, MAXIMUM=6000;
    private static final Map<WorldObject,Life> LIVE=new IdentityHashMap<WorldObject,Life>();
    private static final String ATTUNED="native950.production.portableAttunement";
    private static final class Life { int ticks=FIVE_MINUTES; }
    private Native950ProductionPortables(){ }
    static int item(WorldObject object){
        if(object==null)return -1;
        int id=object.getId();
        if(id==89768)return 31042;
        if(id==89770)return 31044;
        if(id==89769)return 31043;
        if(id==117926)return 50443;
        if(id>=106598&&id<=106600)return 35227;
        if(id>=106594&&id<=106597)return 35226;
        return -1;
    }
    public static boolean handles(int itemId,String option){
        return (itemId==31042||itemId==31043||itemId==31044||itemId==35226||itemId==35227||itemId==50443)&&"Extend existing".equalsIgnoreCase(option);
    }
    public static boolean accepts(WorldObject object,int itemId){return itemId>0&&item(object)==itemId;}
    private static boolean standing(WorldObject object){return object!=null&&World.getObjectWithType(object,object.getType())==object;}
    static void spawn(final WorldObject object){
        if(item(object)<0)throw new IllegalArgumentException("Unsupported production portable");
        final Life life=new Life();World.spawnObject(object);LIVE.put(object,life);
        WorldTasksManager.schedule(new WorldTask(){
            @Override public void run(){
                if(LIVE.get(object)!=life){stop();return;}
                if(standing(object)&&--life.ticks>0)return;
                LIVE.remove(object);if(standing(object))World.removeObject(object);stop();
            }
        },0,0);
    }
    static int remaining(WorldObject object){Life life=LIVE.get(object);return life!=null&&standing(object)?life.ticks:0;}
    static List<WorldObject> live(){return new ArrayList<WorldObject>(LIVE.keySet());}
    /** A different station invalidates the previous portable bonus; each skill retains its own documented radius. */
    static void attune(Player p,WorldObject object){if(p!=null&&item(object)>0)p.getTemporaryAttributtes().put(ATTUNED,object);}
    static boolean attuned(Player p,WorldObject object){
        Object current=p.getTemporaryAttributtes().get(ATTUNED);
        return current==null||current==object;
    }
    /** Inventory Extend existing uses adjacent stations; the exact retail search radius needs client evidence. */
    public static void open(Player p,int slot,int itemId,Native950ProductionMenu menu){
        if(p==null||menu==null||!handles(itemId,"Extend existing")||!Native950Production.Recipe.ready(p))return;
        List<WorldObject> nearby=new ArrayList<WorldObject>();
        for(WorldObject object:live())if(item(object)==itemId&&remaining(object)>0&&Native950Mining.inReach(p,object))nearby.add(object);
        if(nearby.isEmpty()){p.sendMessage("Stand beside a deployed "+Native950Production.name(itemId).toLowerCase()+" to extend it.");return;}
        if(nearby.size()==1){open(p,nearby.get(0),slot,itemId,menu);return;}
        List<Native950ProductionMenu.Choice> choices=new ArrayList<Native950ProductionMenu.Choice>();
        for(final WorldObject object:nearby)choices.add(new Native950ProductionMenu.Choice("Station "+bearing(p,object)+" ("+minutes(remaining(object))+" minutes left)",()->open(p,object,slot,itemId,menu)));
        menu.openChoices("Choose a portable to extend",choices);
    }
    public static void open(Player p,WorldObject object,int slot,int itemId,Native950ProductionMenu menu){
        if(p==null||menu==null||slot<0||slot>=28||!accepts(object,itemId)||!Native950Production.Recipe.ready(p)||!Native950Mining.inReach(p,object))return;
        final Item selected=p.getInventory().getItem(slot);
        int left=remaining(object);
        if(selected==null||selected.getId()!=itemId||left<=0){p.sendMessage("That portable is no longer available to extend.");return;}
        int max=Math.min(selected.getAmount(),(MAXIMUM-left)/FIVE_MINUTES);
        if(max<1){p.sendMessage("That portable cannot be extended beyond 60 minutes.");return;}
        List<Native950ProductionMenu.Choice> choices=new ArrayList<Native950ProductionMenu.Choice>();
        choices.add(choice(p,object,slot,itemId,selected,1));
        if(max>1)choices.add(choice(p,object,slot,itemId,selected,max));
        menu.openChoices("Extend "+Native950Production.name(itemId).toLowerCase(),choices);
    }
    private static Native950ProductionMenu.Choice choice(Player p,WorldObject object,int slot,int id,Item selected,int count){
        return new Native950ProductionMenu.Choice("Add "+(count*5)+" minutes ("+count+" portable"+(count==1?"":"s")+")",()->{
            if(p.getInventory().getItem(slot)!=selected||!extend(p,object,slot,id,count))p.sendMessage("The portable or your items changed. Try extending it again.");
        });
    }
    /** All item policies and both instance identities are rechecked before the token and timer commit. */
    static boolean extend(Player p,WorldObject object,int slot,int id,int count){
        if(p==null||slot<0||slot>=28||count<1||count>12||!accepts(object,id)||!Native950Production.Recipe.ready(p)||!Native950Mining.inReach(p,object))return false;
        Life life=LIVE.get(object);int before=remaining(object);
        Item held=p.getInventory().getItem(slot);
        if(life==null||before<1||count*FIVE_MINUTES>MAXIMUM-before||held==null||held.getId()!=id||held.getAmount()<count||!Native950ItemState.capture(held).isEmpty())return false;
        Native950Containers containers=Native950Skilling.containers(p);if(containers==null)return false;
        Native950Containers.EquipmentChange change=containers.prepareItemExchange(new int[]{slot},new int[]{id},new int[]{count},new Item[0]);
        Object controller=p.getControlerManager().getControler();
        if(change.result.moved==0||!p.getControlerManager().canDeleteInventoryItem(id,count))return false;
        if(!Native950Production.Recipe.ready(p)||p.getControlerManager().getControler()!=controller||!Native950Mining.inReach(p,object)||!standing(object)||LIVE.get(object)!=life||life.ticks!=before)return false;
        if(change.commit().moved==0)return false;
        life.ticks+=count*FIVE_MINUTES;
        p.sendMessage("You extend the "+Native950Production.name(id).toLowerCase()+". It has "+minutes(life.ticks)+" minutes remaining.");
        return true;
    }
    private static String bearing(Player p,WorldObject object){
        String north=object.getY()>p.getY()?"north":object.getY()<p.getY()?"south":"";
        String east=object.getX()>p.getX()?"east":object.getX()<p.getX()?"west":"";
        return north+east;
    }
    private static int minutes(int ticks){return (ticks+99)/100;}
}