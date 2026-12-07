package com.rs.game.player.client;

import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.utils.Utils;

import java.util.ArrayList;
import java.util.List;

/**
 * Portable crafter (RS3 wiki "Portable crafter"; Crafting wiki pass, 26 Sep 2026): deployed from the backpack for five
 * minutes; "Craft", "Cut Gems", "Clay Crafting" (forming and firing) and "Tan Leather" ("for the same cost as a standard
 * tannery"). Using it gives "a 10% experience boost, a 10% chance to save 1 hide or clay per item crafted, a chance to
 * save an unfired clay item when firing it, and a 5% chance to save a gem when cutting them (excluding moonstone, onyx,
 * and hydrix)"; the chances double with a Brooch of the Gods. It "has a 3x3 area of effect (centred on the crafter)
 * after being interacted with", so crafting from the backpack beside it gets the same bonuses. The firing save's rate
 * is not published; the clay rate (10%) is used. Configure selects one of the four native variants.
 */
public final class Native950PortableCrafter {
    private Native950PortableCrafter(){}

    static final int ITEM=35226,FIRST=106594,LAST=106597,BROOCH_OF_THE_GODS=50462;
    static final long LIFE_MS=5*60*1000L;
    static final int XP_PERCENT=10,SAVE_PERCENT=10,GEM_PERCENT=5;
    static final int[] UNSAVED_GEMS={6571,31853,56398};
    static java.util.function.IntSupplier rolls=()->Utils.random(100);
    private static final String ATTUNED="native950.portableCrafter";

    public static boolean isCrafter(WorldObject o){return o!=null&&o.getId()>=FIRST&&o.getId()<=LAST&&Native950CraftingAssets.pin("object",o.getId(),16,8);}
    public static boolean isDeployOption(int itemId,String option){return itemId==ITEM&&"Deploy".equalsIgnoreCase(option)&&Native950CraftingAssets.item(ITEM);}

    /** Deploys on the player's tile and steps them aside, as the portable range does. */
    public static WorldObject deploy(Player p,int slot,int itemId){
        if(p==null||!isDeployOption(itemId,"Deploy")||slot<0||slot>=28)return null;
        Item held=p.getInventory().getItem(slot);
        if(held==null||held.getId()!=itemId||!Native950CraftingAssets.pin("object",FIRST,16,8))return null;
        WorldTile tile=new WorldTile(p);
        if(!World.canMoveNPC(tile.getPlane(),tile.getX(),tile.getY(),1)||World.getObjectWithSlot(tile,com.rs.game.Region.OBJECT_SLOT_FLOOR)!=null
                ||World.getObjectWithType(tile,10)!=null){p.sendMessage("You can't place a portable crafter here.");return null;}
        if(!Native950Skilling.exchangeSlot(p,slot,itemId,1,new Item[0]))return null;
        WorldObject crafter=new WorldObject(FIRST,10,0,tile.getX(),tile.getY(),tile.getPlane());
        Native950ProductionPortables.spawn(crafter);
        if(!p.addWalkSteps(p.getX()-1,p.getY(),1))if(!p.addWalkSteps(p.getX()+1,p.getY(),1))if(!p.addWalkSteps(p.getX(),p.getY()+1,1))p.addWalkSteps(p.getX(),p.getY()-1,1);
        p.sendMessage("You deploy a portable crafter.");
        return crafter;
    }

    private static String label(WorldObject o,int option){
        String[] ops=o.getDefinitions().options;return ops==null||option<1||option>ops.length?null:ops[option-1];
    }
    public static boolean accepts(WorldObject o,int option){
        if(!isCrafter(o))return false;String op=label(o,option);
        return "Craft".equalsIgnoreCase(op)||"Cut Gems".equalsIgnoreCase(op)||"Clay Crafting".equalsIgnoreCase(op)||"Tan Leather".equalsIgnoreCase(op)||"Configure".equalsIgnoreCase(op);
    }

    static boolean family(Native950Production.Recipe r,String op){
        if("Cut Gems".equalsIgnoreCase(op))return r.label.startsWith("Cut gem:");
        if("Clay Crafting".equalsIgnoreCase(op))return r.label.startsWith("Pottery:")||r.label.startsWith("Fire pottery:");
        if("Tan Leather".equalsIgnoreCase(op))return r.label.startsWith("Tan:");
        return r.label.startsWith("Sew:")||r.label.startsWith("Craft:")||r.label.startsWith("Glass:")||r.label.startsWith("Battlestaff:");
    }

    /** The menu for one of the crafter's options: rows the player carries a material for. */
    public static List<Native950ProductionMenu.Choice> choices(Player p,WorldObject o,int option){
        List<Native950ProductionMenu.Choice> list=new ArrayList<>();
        String op=label(o,option);
        if(!isCrafter(o)||op==null)return list;
        if("Configure".equalsIgnoreCase(op))return configurations(p,o);
        if("Craft".equalsIgnoreCase(op))for(int slot=0;slot<28;slot++){
            Item held=p.getInventory().getItem(slot);if(held!=null&&Native950CraftingProtean.hide(held.getId())){attune(p,o);return Native950CraftingProtean.choices(p,o,slot);}
        }
        attune(p,o);
        for(Native950Production.Recipe r:Native950Crafting.recipes()){
            if(!family(r,op)||!(hasPrimaryMaterial(p,r)||Native950CraftingLongProjects.held(p,r)))continue;
            list.add(Native950CraftingLongProjects.handles(r)?Native950CraftingLongProjects.choice(p,r,o):Native950CraftingBowMaterials.owns(r)?Native950CraftingBowMaterials.choice(p,r):new Native950ProductionMenu.Choice(Native950Production.name(r.produced()[0].getId())+" (level "+r.level+")",r,n->start(p,o,r,n)));
        }
        if(list.isEmpty())p.sendMessage("You don't have anything to craft with the portable crafter.");
        return list;
    }
    /** Left-click Craft follows the carried primary material. Shared thread is not a material family. */
    private static boolean hasPrimaryMaterial(Player p,Native950Production.Recipe recipe){
        Item[] inputs=recipe.consumed();return inputs.length>0&&p.getInventory().containsItem(inputs[0].getId(),1);
    }
    private static boolean current(Player p,WorldObject o){return Native950ProteanBoosts.live(p)&&isCrafter(o)&&World.getObjectWithType(o,o.getType())==o&&Native950Mining.inReach(p,o);}
    private static List<Native950ProductionMenu.Choice> configurations(Player p,WorldObject o){
        List<Native950ProductionMenu.Choice> list=new ArrayList<>();if(!current(p,o))return list;
        Object controller=p.getControlerManager().getControler();io.netty.channel.Channel channel=p.getRealChannel();WorldTile origin=new WorldTile(p);
        String[] labels={"Craft","Cut Gems","Clay Crafting","Tan Leather"};
        for(int i=0;i<labels.length;i++){final int variant=FIRST+i;final String label=labels[i];list.add(new Native950ProductionMenu.Choice(label,()->{
            if(!current(p,o)||p.getControlerManager().getControler()!=controller||p.getRealChannel()!=channel||!origin.matches(p))return;
            World.removeObject(o);o.setId(variant);World.spawnObject(o);p.sendMessage("The portable crafter's left-click option is now "+label+".");
        }));}return list;
    }
    static boolean start(Player p,WorldObject o,Native950Production.Recipe r,int n){
        if(p==null||r==null||n<1||n>10000||!isCrafter(o))return false;
        attune(p,o);p.setNextFaceWorldTile(o);
        if(Native950CraftingLongProjects.handles(r))return Native950CraftingLongProjects.start(p,r,o,n);
        if(Native950Crafting.startInventory(p,r,n))return true; // backpack families: the crafting action applies the bonuses
        return p.getActionManager().setAction(new Native950ProductionAction(r,n){
            @Override protected boolean environment(Player player){return attuned(player)!=null;}
            @Override protected boolean complete(Player player){
                if(!super.complete(player))return false;
                completed(player,recipe);return true;
            }
        });
    }

    // ---------------------------------------------------------------- the 3x3 attunement and its bonuses

    static void attune(Player p,WorldObject o){p.getTemporaryAttributtes().put(ATTUNED,o);Native950ProductionPortables.attune(p,o);}
    /** The crafter this player last used, while it stands and the player is within its 3x3 area. */
    static WorldObject attuned(Player p){
        Object o=p==null?null:p.getTemporaryAttributtes().get(ATTUNED);
        if(!(o instanceof WorldObject))return null;
        WorldObject crafter=(WorldObject)o;
        if(!isCrafter(crafter)||World.getObjectWithType(crafter,crafter.getType())!=crafter||!Native950ProductionPortables.attuned(p,crafter)){p.getTemporaryAttributtes().remove(ATTUNED);return null;}
        return crafter.getPlane()==p.getPlane()&&Math.abs(crafter.getX()-p.getX())<=1&&Math.abs(crafter.getY()-p.getY())<=1?crafter:null;
    }
    static boolean eligible(Native950Production.Recipe r){
        return r.label.startsWith("Cut gem:")||r.label.startsWith("Pottery:")||r.label.startsWith("Fire pottery:")||r.label.startsWith("Tan:")
                ||r.label.startsWith("Sew:")||r.label.startsWith("Craft:")||r.label.startsWith("Glass:")||r.label.startsWith("Battlestaff:");
    }
    /** After one Crafting completion beside an attuned crafter: +10% experience and the resource saves. */
    static void completed(Player p,Native950Production.Recipe r){
        if(attuned(p)==null||!eligible(r))return;
        if(r.xp>0)p.getSkills().addXp(Skills.CRAFTING,r.xp*XP_PERCENT/100.0);
        int doubled=Native950HerbloreSkills11P2.broochOfTheGods(p)?2:1;
        Item first=r.consumed()[0];
        int saved=-1;
        if(r.label.startsWith("Cut gem:")){
            boolean unsaved=false;for(int id:UNSAVED_GEMS)unsaved|=id==first.getId();
            if(!unsaved&&rolls.getAsInt()<GEM_PERCENT*doubled)saved=first.getId();
        }else if(r.label.startsWith("Fire pottery:")||r.label.startsWith("Pottery:")||r.label.startsWith("Sew:")||r.label.startsWith("Craft:")||r.label.startsWith("Tan:")){
            // "1 hide or clay per item crafted", and the unfired item when firing.
            if(rolls.getAsInt()<SAVE_PERCENT*doubled&&saveable(first.getId(),r))saved=first.getId();
        }
        if(saved<0)return;
        if(Native950Skilling.giveItem(p,saved,1))p.sendMessage("The portable crafter saves you some resources. 1x "+Native950Production.name(saved)+" has been added to your inventory.");
        else Native950CookingBoosts.bankOrDrop(p,saved);
    }
    private static boolean saveable(int id,Native950Production.Recipe r){
        String name=Native950Production.name(id).toLowerCase();
        if(r.label.startsWith("Fire pottery:"))return true;
        return name.contains("clay")||name.contains("hide")||name.contains("leather")||name.contains("dragonhide")||name.contains("snakeskin");
    }
}
