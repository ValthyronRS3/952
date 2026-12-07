package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.ItemDefinitions;
import com.rs.cache.loaders.ObjectDefinitions;
import com.rs.game.Animation;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.game.player.actions.Action;
import java.util.*;
import java.util.function.IntSupplier;

/** September 2026 Construction proteans: tutorial, actual workbench and XP-only native production. */
public final class Native950ConstructionProteans {
    public static final int ITEM=50443, OBJECT=117926;
    static IntSupplier rolls=()->com.rs.utils.Utils.random(1000);
    private static Object verified;
    private Native950ConstructionProteans(){ }
    public static boolean plank(int id){return id==30037||id==56718;}
    static boolean iron(Player p){return p.isIronMan()||p.isHCIronMan()||p.isNoviceIronMan()||p.isExpertIronMan()||p.isIntermediateIronMan();}
    static boolean tutorial(Player p){return Native950HousingState.get(p).tutorialStage>=Native950HousingTutorial.COMPLETE;}
    public static boolean portable(WorldObject o){return o!=null&&o.getId()==OBJECT;}
    public static synchronized void verify(){
        if(verified==Cache.STORE&&verified!=null)return;
        Native950QuestPinFile.verify("/native950/construction-proteans-950.properties");
        if(!"Portable workbench".equals(ObjectDefinitions.getObjectDefinitions(OBJECT).name)||!"Construct".equals(ObjectDefinitions.getObjectDefinitions(OBJECT).options[0]))throw new IllegalStateException("Changed workbench");
        for(Native950ConstructionTables.Row row:Native950ConstructionTables.rows())if(row.family==Native950ConstructionTables.Family.PROTEAN){ItemDefinitions d=ItemDefinitions.getItemDefinitions(row.itemId);if(d.getCSOpcode(2640,-1)!=22||d.getCSOpcode(2645,-1)!=row.level||Math.abs(d.getCSOpcode(2697,-1)/10.0-row.xp)>.001)throw new IllegalStateException("Changed protean record "+row.itemId);}
        verified=Cache.STORE;
    }
    static boolean station(Player p,WorldObject o){return Native950ProteanBoosts.live(p)&&o!=null&&World.getObjectWithType(o,o.getType())==o&&Native950Mining.inReach(p,o)
            &&(o.getId()==139147||o.getId()==139586||portable(o)&&Native950ProductionPortables.remaining(o)>0&&!iron(p));}
    static boolean bonus(Player p,WorldObject o){return portable(o)&&station(p,o)&&tutorial(p);}
    static boolean saved(Player p,WorldObject o){return bonus(p,o)&&rolls.getAsInt()<(p.getEquipment().getItems().getNumberOf(50462)>0?150:75);}
    static Native950ConstructionTables.Row row(int input,int level){Native950ConstructionTables.Row best=null;for(Native950ConstructionTables.Row r:Native950ConstructionTables.rows())if(r.family==Native950ConstructionTables.Family.PROTEAN&&r.level<=level&&r.recipe.usesInput(input)&&(best==null||r.level>best.level))best=r;return best;}
    static final class Anchor {
        final Player p;final WorldObject object;final int slot,id;final Item selected,copy;final WorldTile origin;final Object controller;final io.netty.channel.Channel owner;
        Anchor(Player p,WorldObject o,int slot){this.p=p;object=o;this.slot=slot;selected=p.getInventory().getItem(slot);copy=Native950ItemState.copy(selected);id=selected.getId();origin=new WorldTile(p);controller=p.getControlerManager().getControler();owner=p.getRealChannel();}
        boolean context(){return station(p,object)&&tutorial(p)&&p.getRealChannel()==owner&&p.getControlerManager().getControler()==controller&&origin.matches(p);}
        boolean same(){return context()&&p.getInventory().getItem(slot)==selected&&Native950ItemState.same(selected,copy);}
    }
    static List<Native950ProductionMenu.Choice> choices(Player p,WorldObject o,int slot){
        if(!station(p,o)||!tutorial(p)||slot<0||slot>=28)return Collections.emptyList();Item item=p.getInventory().getItem(slot);
        if(item==null||!plank(item.getId())||!Native950ItemState.capture(item).isEmpty())return Collections.emptyList();verify();Anchor a=new Anchor(p,o,slot);if(!a.same())return Collections.emptyList();
        Native950ConstructionTables.Row row=row(a.id,p.getSkills().getLevelForXp(Skills.CONSTRUCTION));if(row==null)return Collections.emptyList();
        Native950Production.Recipe recipe=new Native950Production.Recipe(row.name,Skills.CONSTRUCTION,row.level,0,3683,8,new Item[]{new Item(a.id)},new Item[0]);
        return Collections.singletonList(new Native950ProductionMenu.Choice(row.name,recipe,row.itemId,()->Native950ProteanBoosts.batchLimit(p),count->{if(a.same())p.getActionManager().setAction(new Training(a,count));}));
    }
    static boolean open(Player p,WorldObject o,int input){
        if(!plank(input))return false;
        if(!tutorial(p)){p.sendMessage("Complete There's No Place Like Home... before using protean planks at a workbench.");return true;}
        if(!station(p,o)){p.sendMessage("Use these planks at a furniture workbench or an available portable workbench.");return true;}
        int slot=p.getInventory().items.lookupSlot(input);if(slot<0)return true;
        p.getInterfaceManager().getNative950ProductionMenu().openChoices("Protean Construction",choices(p,o,slot));return true;
    }
    /** Inventory Convert must not bypass the workbench; actual item-on-object selects the exact carried type. */
    public static void item(Player p,int id){if(plank(id))p.sendMessage("Use this protean plank on a furniture workbench or portable workbench to train Construction.");}
    static List<Native950ProductionMenu.Choice> nearbyChoices(Player p,int input){
        for(int dx=-3;dx<=3;dx++)for(int dy=-3;dy<=3;dy++){WorldTile t=new WorldTile(p.getX()+dx,p.getY()+dy,p.getPlane());WorldObject o=World.getObjectWithType(t,10);if(station(p,o))return choices(p,o,p.getInventory().items.lookupSlot(input));}return Collections.emptyList();
    }
    /** A carried protean gives an explicit choice; the normal furniture catalog remains available. */
    static boolean request(Player p,WorldObject o){
        if(portable(o)&&(!tutorial(p)||iron(p))){p.sendMessage(iron(p)?"Iron accounts cannot use portable workbenches.":"Complete There's No Place Like Home... before using a portable workbench.");return true;}
        if(!station(p,o)||!tutorial(p))return false;
        List<Native950ProductionMenu.Choice> options=new ArrayList<>();final WorldTile tile=new WorldTile(p);final Object controller=p.getControlerManager().getControler();
        for(final int id:new int[]{30037,56718})if(p.getInventory().items.getNumberOf(id)>0)options.add(new Native950ProductionMenu.Choice("Use "+Native950Production.name(id).toLowerCase(),()->{if(tile.matches(p)&&controller==p.getControlerManager().getControler())open(p,o,id);}));
        if(options.isEmpty())return false;
        options.add(new Native950ProductionMenu.Choice("Construct furniture",()->{if(tile.matches(p)&&controller==p.getControlerManager().getControler())Native950HousingUi.openFurniture(p,o);}));
        p.getInterfaceManager().getNative950ProductionMenu().openChoices("Workbench",options);return true;
    }
    public static boolean deployOption(int id,String option){return id==ITEM&&"Deploy".equalsIgnoreCase(option);}
    private static boolean free(WorldTile t){return World.canMoveNPC(t.getPlane(),t.getX(),t.getY(),1)&&World.getObjectWithSlot(t,com.rs.game.Region.OBJECT_SLOT_FLOOR)==null&&World.getObjectWithType(t,10)==null;}
    public static WorldObject deploy(Player p,int slot){
        if(!Native950ProteanBoosts.live(p)||slot<0||slot>=28)return null;verify();if(!tutorial(p)||iron(p)){p.sendMessage(iron(p)?"Iron accounts cannot use portable workbenches.":"Complete There's No Place Like Home... before using a portable workbench.");return null;}
        Item item=p.getInventory().getItem(slot);if(item==null||item.getId()!=ITEM||!Native950ItemState.capture(item).isEmpty())return null;WorldTile tile=new WorldTile(p);if(!free(tile))return null;
        Object controller=p.getControlerManager().getControler();io.netty.channel.Channel channel=p.getRealChannel();Native950Containers.EquipmentChange change=Native950Skilling.containers(p).prepareItemExchange(new int[]{slot},new int[]{ITEM},new int[]{1},new Item[0]);
        if(!p.getControlerManager().canDeleteInventoryItem(ITEM,1)||!Native950ProteanBoosts.live(p)||!tutorial(p)||iron(p)||controller!=p.getControlerManager().getControler()||channel!=p.getRealChannel()||!tile.matches(p)||!free(tile)||change.commit().moved==0)return null;
        WorldObject object=new WorldObject(OBJECT,10,0,tile);Native950ProductionPortables.spawn(object);
        if(!p.addWalkSteps(p.getX()-1,p.getY(),1))if(!p.addWalkSteps(p.getX()+1,p.getY(),1))if(!p.addWalkSteps(p.getX(),p.getY()+1,1))p.addWalkSteps(p.getX(),p.getY()-1,1);
        p.sendMessage("You deploy a portable workbench.");return object;
    }
    static final class Training extends Action {
        final Anchor anchor;int left;boolean busy;
        Training(Anchor a,int count){anchor=a;left=count;}
        public boolean start(Player p){if(left<1||left>Native950ProteanBoosts.batchLimit(p)||!anchor.same()||!process(p))return false;animate(p);setActionDelay(p,Native950ProteanBoosts.delay(p,8)-1);return true;}
        public boolean process(Player p){Item held=p.getInventory().getItem(anchor.slot);return left>0&&anchor.context()&&p.getSkills().getLevel(Skills.CONSTRUCTION)>=row(anchor.id,p.getSkills().getLevelForXp(Skills.CONSTRUCTION)).level&&held!=null&&held.getId()==anchor.id&&held.getAmount()>0&&Native950ItemState.capture(held).isEmpty();}
        public int processWithDelay(Player p){if(busy||!process(p))return -1;busy=true;try{
            Item held=p.getInventory().getItem(anchor.slot),copy=Native950ItemState.copy(held);boolean save=saved(p,anchor.object);
            Native950Containers.EquipmentChange plan=Native950Skilling.containers(p).prepareItemExchange(new int[]{anchor.slot},new int[]{anchor.id},new int[]{1},save?new Item[]{new Item(anchor.id)}:new Item[0]);
            if(!p.getControlerManager().canDeleteInventoryItem(anchor.id,1)||!process(p)||p.getInventory().getItem(anchor.slot)!=held||!Native950ItemState.same(held,copy)||plan.commit().moved==0)return -1;
            Native950ConstructionTables.Row row=row(anchor.id,p.getSkills().getLevelForXp(Skills.CONSTRUCTION));double xp=row.xp;
            p.getSkills().addXp(Skills.CONSTRUCTION,xp*(1+Native950ConstructionOutfit.percent(p)/100.0+(bonus(p,anchor.object)?.1:0))+Native950CraftingPerks.experienceBonus(p,xp));
            if(save)p.sendMessage("The portable workbench saves you a plank.");
            // No inventory proxy, pet, urn or furniture construction reward is produced by a protean.
            if(--left<1)return -1;animate(p);return Native950ProteanBoosts.delay(p,8)-1;
        }finally{busy=false;}}
        private void animate(Player p){p.faceObject(anchor.object);p.setNextAnimation(new Animation(3683));}
        public void stop(Player p){p.setNextAnimation(new Animation(-1));setActionDelay(p,0);}
    }
}

