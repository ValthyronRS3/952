package com.rs.game.player.client;

import com.rs.game.*;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.*;
import com.rs.utils.Utils;
import java.util.*;

/** Functions on actual placed 2026 furniture. No pre-rework room or hotspot dispatch. */
public final class Native950HousingFurniture {
    static final Item[] NONE=new Item[0];
    private Native950HousingFurniture(){}
    /** Every delayed menu and production callback reclaims the exact currently installed placement. */
    static Native950HousingState.Furniture ready(Player p,Player owner,WorldObject object){
        if(p!=null&&owner==null){p.sendMessage("This house owner is offline; its functional furniture is temporarily unavailable.");return null;}
        if(p==null||owner==null||object==null||!Native950Production.Recipe.ready(p)||p.getNextWalkDirection()!=-1
            ||Native950HousingScene.owner(p)!=owner||Native950Housing.building(p)||!Native950Mining.current(object)||!Native950HousingScene.inReach(p,object))return null;
        Native950HousingState.Furniture f=Native950HousingScene.placement(p,object);
        if(f==null)return null;
        if(p!=owner&&Native950ShopTransactions.accountMode(p)!=0){p.sendMessage("Ironman accounts cannot use another player's house facilities.");return null;}
        return f;
    }
    static boolean ready(Player p,Player owner,WorldObject o,int id){Native950HousingState.Furniture f=ready(p,owner,o);return f!=null&&f.id==id;}
    static boolean message(Player p,String text){p.sendMessage(text);return true;}
    static void menu(Player p,String title,List<Native950ProductionMenu.Choice> choices){Native950ProductionMenu m=p.getInterfaceManager().getNative950ProductionMenu();if(m!=null)m.openChoices(title,choices);}
    public static boolean interact(Player p,Player owner,WorldObject object,Native950HousingCatalog.Furniture def,int option){
        if(def==null||option<1||option>5||!Native950HousingBurners.matches(def,object.getId()))return false;
        String[] options=object.getDefinitions().options;String label=options==null?null:options[option-1];if(label==null||"Move".equals(label))return false;
        Native950HousingState.Furniture placed=ready(p,owner,object);if(placed==null)return true;final int id=placed.id;
        if(Native950HousingBurners.burner(def.itemId))return Native950HousingBurners.light(p,owner,object,placed);
        if(Native950HousingTeleports.interact(p,owner,object,def,placed,label))return true;
        if(Native950HousingServices.interact(p,owner,object,def,placed,label))return true;
        if(Native950HousingCatalog.nexusCapacity(def.itemId)>0||Native950HousingCatalog.jewelleryTier(def.itemId)>0)return Native950HousingTravel.interact(p,owner,object,def,placed,label);
        if(Native950HousingCatalog.cauldronMinutes(def.itemId)>0)return Native950HousingCauldron.interact(p,owner,object,def,placed,option);
        if("Pray".equals(label)&&(altarPercent(def.itemId)>0||def.itemId>=62477&&def.itemId<=62489)){restore(p,object,false);return true;}
        if("Offer".equals(label)&&altarPercent(def.itemId)>0){offerMenu(p,owner,object,def,id,-1);return true;}
        if("Restore".equals(label)&&def.itemId==62675){restore(p,object,true);return true;}
        if("Renew points".equals(label)&&def.itemId==62179){restoreSummoning(p);p.sendMessage("You recharge your Summoning points and heal your familiar.");return true;}
        if(Native950Construction.handles(object,option)){Native950HousingUi.openConstruction(p,object);return true;}
        if(Native950Cooking.isCookOption(label)&&Native950Cooking.isCookingObject(object)){menu(p,def.name,Native950Cooking.choices(p,object));return true;}
        if("Fill".equals(label)){fill(p,owner,object,id);return true;}
        if("Craft".equals(label)&&Native950CraftingWikiPass.clockmakerTier(object)>0){menu(p,def.name,Native950CraftingWikiPass.clockmakerChoices(p,object));return true;} // Crafting wiki pass
        if("Search".equals(label)&&def.itemId>=61975&&def.itemId<=61979){larder(p,owner,object,def.itemId,id);return true;}
        // Other facilities need their native unlock/custody rules; a decorative object never grants items by name.
        return false;
    }
    public static boolean useItem(Player p,Player owner,WorldObject object,Native950HousingCatalog.Furniture def,int slot,int itemId){
        Native950HousingState.Furniture f=ready(p,owner,object);if(f==null)return true;
        if(slot<0||slot>=28||p.getInventory().getItem(slot)==null||p.getInventory().getItem(slot).getId()!=itemId)return true;
        if(Native950HousingBurners.burner(def.itemId)&&(itemId==251||itemId==590))return Native950HousingBurners.light(p,owner,object,f);
        if(Native950HousingCatalog.cauldronMinutes(def.itemId)>0)return Native950HousingCauldron.fill(p,owner,object,def,f,slot,itemId);
        if(altarPercent(def.itemId)>0&&Native950PrayerRemains.verified(itemId)!=null){offerMenu(p,owner,object,def,f.id,itemId);return true;}
        if(Native950HousingTea.useOn(p,object,object.getDefinitions().options,slot,itemId))return true;
        if(Native950HousingServices.useItem(p,owner,object,def,f,slot,itemId))return true;
        if(itemId==229&&Arrays.asList(object.getDefinitions().options).contains("Fill")){fill(p,owner,object,f.id);return true;}
        if(Native950Cooking.supportsRaw(itemId)&&Native950Cooking.isCookingObject(object)){menu(p,def.name,Native950Cooking.choices(p,object,itemId));return true;}
        return false;
    }
    /** Base multipliers from current Wiki Prayer table, before each lit burner's 50 percentage points. */
    public static int altarPercent(int item){switch(item){case 62263:return 150;case 62265:return 160;case 62267:return 170;case 62269:return 180;case 62271:return 190;case 62273:return 200;case 62275:return 250;default:return 0;}}
    private static void restore(Player p,WorldObject o,boolean summon){
        int maximum=p.getSkills().getLevelForXp(Skills.PRAYER)*10;if(p.getPrayer().getPrayerpoints()<maximum){p.getPrayer().setPrayerpoints(maximum);p.getPrayer().refreshPrayerPoints();}
        p.setNextFaceWorldTile(o);if(Native950PrayerAssets.pin("sequence",645))p.setNextAnimation(new Animation(645));
        if(summon)restoreSummoning(p);p.sendMessage(summon?"You recharge your Prayer and Summoning points and heal your familiar.":"You recharge your Prayer points.");
    }
    private static void restoreSummoning(Player p){p.getSkills().restoreSummoning();NPC familiar=Native950Familiars.current(p);if(familiar!=null&&!familiar.isDead())familiar.heal(familiar.getMaxHitpoints());}
    private static void offerMenu(Player p,Player owner,WorldObject o,Native950HousingCatalog.Furniture def,int placement,int only){
        List<Native950ProductionMenu.Choice> choices=new ArrayList<>();Set<Integer> seen=new HashSet<>();
        for(Item held:p.getInventory().items.getItems())if(held!=null&&seen.add(held.getId())&&(only<0||held.getId()==only)){
            final int item=held.getId();Native950PrayerRemains.Row row=Native950PrayerRemains.verified(item);if(row==null||!row.altar)continue;
            final Native950Production.Recipe r=new Native950Production.Recipe("Offer "+row.name,Skills.PRAYER,1,0,896,3,new Item[]{new Item(item,1)},NONE);
            choices.add(new Native950ProductionMenu.Choice(r.label,r,n->{if(!ready(p,owner,o,placement)||!Native950PrayerAssets.pin("sequence",896))return;p.getActionManager().setAction(new Native950ProductionAction(r,n){
                @Override protected boolean environment(Player actor){return ready(actor,owner,o,placement);}
                @Override protected boolean complete(Player actor){if(!super.complete(actor))return false;double xp=row.altarExperience(altarPercent(def.itemId)+Native950HousingBurners.bonus(actor,owner,o.getPlane()));actor.getSkills().addXp(Skills.PRAYER,xp);Native950SkillingPets.experience(actor,Skills.PRAYER,xp);return true;}
                @Override public int processWithDelay(Player actor){int delay=super.processWithDelay(actor);if(delay>=0)actor.addBonesOffered();return delay;}
            });}));
        }
        if(choices.isEmpty())p.sendMessage("Bring unnoted bones or demonic ashes to offer at this altar.");else menu(p,def.name,choices);
    }
    private static void fill(Player p,Player owner,WorldObject o,int id){
        final Native950Production.Recipe recipe=Native950HerbloreWater.recipe();if(recipe==null)return;
        menu(p,"Fill vials",Collections.singletonList(new Native950ProductionMenu.Choice(recipe.label,recipe,n->{if(ready(p,owner,o,id))p.getActionManager().setAction(new Native950ProductionAction(recipe,n){@Override protected boolean environment(Player actor){return ready(actor,owner,o,id);}});})));
    }
    private static void larder(Player p,Player owner,WorldObject o,int item,int id){
        int[] food=item==61975?new int[]{7738,1927}:item==61977?new int[]{7738,1927,1944,1933}:new int[]{7738,1927,1944,1933,1942,1550,1957,1985};
        List<Native950ProductionMenu.Choice> choices=new ArrayList<>();for(final int product:food)choices.add(new Native950ProductionMenu.Choice("Take "+Native950Production.name(product),()->{if(ready(p,owner,o,id)&&!Native950Skilling.giveItems(p,new Item[]{new Item(product,1)}))p.sendMessage("You need a free backpack slot.");}));menu(p,"Larder",choices);
    }
    /** Filled cauldrons cannot be removed along with a room; emptying returns all doses first. */
    public static boolean removable(Player owner,int placement){
        // Wiki House portal (wood): "can only be moved or rotated, but never removed".
        Native950HousingState.Furniture f=Native950HousingState.get(owner).furniture(placement);
        if(f!=null&&Native950HousingPortals.houseExitPortal(Native950HousingCatalog.furniture(f.itemId))){owner.sendMessage("Your house portal can be moved or rotated, but never removed.");return false;}
        if(Native950HousingCauldron.removable(owner,placement))return true;owner.sendMessage("Empty the cauldron before removing it or its room.");return false;}
}
