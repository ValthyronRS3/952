package com.rs.game.player.client;

import com.rs.game.item.Item;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.game.player.actions.Action;
import com.rs.game.player.TemporaryAttributes.Key;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/** Wiki pouch recipes/colours, with exact-instance upgrade and recolouring custody. */
final class Native950RunePouchCrafting {
    static final int THREAD=47661,FLAKES=52329,CLOTH=3188;
    // Dye, sealed small, sealed large, sealed grasping. Original colour has no dye.
    static final int[][] COLOURS={{-1,38450,38452,52215},{1763,44389,44391,52236},
        {1767,44394,44396,52218},{1765,44399,44401,52239},{1771,44404,44406,52224},
        {1773,44409,44411,52233},{1769,44414,44416,52227},{4622,44419,44421,52221},{6955,44424,44426,52230}};
    private Native950RunePouchCrafting() { }
    static List<Native950ProductionMenu.Choice> choices(Player p,int id,String option){
        List<Native950ProductionMenu.Choice> result=new ArrayList<>();
        if(id==THREAD&&"Weave".equalsIgnoreCase(option)){
            for(Native950Production.Recipe recipe:baseRecipes())result.add(new Native950ProductionMenu.Choice(recipe,n->p.getActionManager().setAction(new Native950ProductionAction(recipe,n))));
        }else if(id!=FLAKES||!"Craft".equalsIgnoreCase(option))return result;
        for(int slot=0;slot<28;slot++){
            Item pouch=p.getInventory().getItem(slot);int output=upgradeId(pouch==null?-1:pouch.getId());if(output<0)continue;
            final int selected=slot;final Item expected=pouch;final Native950ItemState state=Native950ItemState.capture(pouch);
            result.add(Native950ProductionMenu.Choice.nativeProduct(Native950Production.name(output),output,()->1,
                ()->upgradeRefusal(p,selected,expected,state),n->p.getActionManager().setAction(new Upgrade(selected,expected,state))));
        }
        return result;
    }
    static List<Native950Production.Recipe> baseRecipes(){return Arrays.asList(
        new Native950Production.Recipe("Weave small rune pouch",Skills.RUNECRAFTING,55,1500,-1,2,new Item[]{new Item(THREAD,30)},new Item[]{new Item(38450)}),
        new Native950Production.Recipe("Weave large rune pouch",Skills.RUNECRAFTING,90,10000,-1,2,new Item[]{new Item(THREAD,100)},new Item[]{new Item(38452)}));}
    static int upgradeId(int id){int[] row=Native950RunePouches.row(id);if(row==null||row[2]!=3)return -1;for(int[] colour:COLOURS)if(colour[2]==row[0])return colour[3];return -1;}
    static Item transform(Item source,int sealed){
        Native950RunePouches.Data old=Native950RunePouches.data(source);int count=Native950RunePouches.row(sealed)[2];int[] ids=new int[count],amounts=new int[count];Arrays.fill(ids,-1);
        for(int i=0;i<old.size();i++){if(i>=count&&old.amount(i)>0)throw new IllegalArgumentException("Rune pouch would lose contents");if(i<count){ids[i]=old.id(i);amounts[i]=old.amount(i);}}
        Item target=Native950RunePouches.with(new Item(sealed),new Native950RunePouches.Data(ids,amounts));
        if(target.getAttributes()!=null&&source.getAttributes()!=null){Object uuid=source.getAttributes().get(Key.ITEM_UUID);if(uuid instanceof UUID){ConcurrentHashMap<Key,Object> attributes=new ConcurrentHashMap<>(target.getAttributes());attributes.put(Key.ITEM_UUID,uuid);target.setAttributes(attributes);}}
        return target;
    }
    static String upgradeRefusal(Player p,int slot,Item expected,Native950ItemState state){
        if(!Native950Production.Recipe.ready(p)||slot<0||slot>=28||p.getInventory().getItem(slot)!=expected||!Native950ItemState.supported(expected)||!state.equals(Native950ItemState.capture(expected)))return "That rune pouch has changed.";
        if(p.getSkills().getLevel(Skills.RUNECRAFTING)<90)return "You need level 90 Runecrafting to make a grasping rune pouch.";
        if(upgradeId(expected.getId())<0)return "Use a large rune pouch.";
        if(Native950RunePouchCosts.plan(p,materials(),new Item[0])==null)return "You need 2,000 Croesus flakes and 15 magical thread.";
        return null;
    }
    private static Item[] materials(){return new Item[]{new Item(FLAKES,2000),new Item(THREAD,15)};}
    static boolean upgrade(Player p,int slot,Item expected,Native950ItemState state){
        if(upgradeRefusal(p,slot,expected,state)!=null)return false;Native950RunePouches.verify();
        Native950Containers.EquipmentChange plan=Native950RunePouchCosts.plan(p,materials(),new Item[0]);if(plan==null)return false;
        Item output=transform(expected,upgradeId(expected.getId()));plan.nextInventory[slot]=output;
        if(!Native950RunePouches.commit(p,plan,new Item[]{new Item(FLAKES,2000),new Item(THREAD,15),new Item(expected.getId())},new Item[]{output}))return false;
        p.getSkills().addXp(Skills.RUNECRAFTING,10000);Native950SkillingPets.experience(p,Skills.RUNECRAFTING,10000);return true;
    }
    private static final class Upgrade extends Action {
        final int slot;final Item item;final Native950ItemState state;boolean complete;
        Upgrade(int slot,Item item,Native950ItemState state){this.slot=slot;this.item=item;this.state=state;}
        public boolean start(Player p){String why=upgradeRefusal(p,slot,item,state);if(why!=null){p.sendMessage(why);return false;}setActionDelay(p,3);return true;}
        public boolean process(Player p){return !complete&&upgradeRefusal(p,slot,item,state)==null;}
        public int processWithDelay(Player p){if(!process(p))return -1;complete=true;upgrade(p,slot,item,state);return -1;}
        public void stop(Player p){setActionDelay(p,1);}
    }
    static int colourTarget(int pouch,int dye){int[] row=Native950RunePouches.row(pouch);if(row==null)return -1;
        if(dye==CLOTH)return row[2]==4&&row[0]!=52215?52215:-1;
        for(int[] colour:COLOURS)if(colour[0]==dye)return colour[row[2]-1]==row[0]?-1:colour[row[2]-1];return -1;
    }
    static boolean pair(int a,int b){return colourTarget(a,b)>=0||colourTarget(b,a)>=0;}
    static boolean dye(Player p,int aSlot,int a,int bSlot,int b){
        if(!Native950Production.Recipe.ready(p)||!pair(a,b)||aSlot<0||aSlot>=28||bSlot<0||bSlot>=28||aSlot==bSlot)return false;
        int slot=Native950RunePouches.pouch(a)?aSlot:bSlot,materialSlot=slot==aSlot?bSlot:aSlot;
        Item source=p.getInventory().getItem(slot),dye=p.getInventory().getItem(materialSlot);
        if(source==null||dye==null||source.getId()!=(slot==aSlot?a:b)||dye.getId()!=(materialSlot==aSlot?a:b)||!Native950ItemState.supported(source)||!Native950ItemState.supported(dye)||!Native950ItemState.capture(dye).isEmpty())return false;
        Native950RunePouches.verify();Item output=transform(source,colourTarget(source.getId(),dye.getId()));Native950Containers c=Native950Skilling.containers(p);if(c==null)return false;
        Native950Containers.EquipmentChange plan=c.prepareStateCheck();plan.nextInventory[slot]=output;plan.nextInventory[materialSlot]=dye.getAmount()==1?null:new Item(dye.getId(),dye.getAmount()-1);
        return Native950RunePouches.commit(p,plan,new Item[]{new Item(source.getId()),new Item(dye.getId())},new Item[]{output});
    }
}
