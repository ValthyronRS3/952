package com.rs.game.player.client;

import com.rs.cache.loaders.ItemDefinitions;
import com.rs.game.Animation;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.game.player.actions.Action;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/** Authored Make-X root6852: Cook Fish6856 and Cook Potato6857.
 * Wiki recipes specify two ticks. Burn probability retains the existing native range policy;
 * its no-burn threshold is not established as retail and remains a documented limitation.
 */
final class Native950DgCooking {
    static final int USE_MODE=190, RAW_POTATO=17817, POTATO=18093;
    private static final Object USE=new Object();
    static final class Product {
        final int raw,id,burnt,level,xp,category;
        Product(int raw,int id,int burnt,int level,int xp,int category){this.raw=raw;this.id=id;this.burnt=burnt;this.level=level;this.xp=xp;this.category=category;}
    }
    static final Product[] PRODUCTS={
        new Product(17797,18159,18179,1,22,6856),new Product(17799,18161,18181,10,41,6856),
        new Product(17801,18163,18183,20,61,6856),new Product(17803,18165,18185,30,82,6856),
        new Product(17805,18167,18187,40,103,6856),new Product(17807,18169,18189,50,124,6856),
        new Product(17809,18171,18191,60,146,6856),new Product(17811,18173,18193,70,168,6856),
        new Product(17813,18175,18195,80,191,6856),new Product(17815,18177,18197,90,215,6856),
        new Product(RAW_POTATO,POTATO,-1,1,9,6857)
    };
    private Native950DgCooking(){}
    static boolean ingredient(int id){for(Product r:PRODUCTS)if(r.raw==id)return true;return false;}
    static boolean isDungeonItem(int id){for(Product r:PRODUCTS)if(r.raw==id||r.id==id||r.burnt==id)return true;return false;}
    static void verify(){
        Native950QuestPinFile.verify("/native950/dg-cooking-950.properties");Native950ProductionMenu.verifyCacheBindings();
        for(Product r:PRODUCTS){ItemDefinitions d=Native950CacheItems.definition(r.id);
            if(d.getCSOpcode(2640,0)!=16||d.getCSOpcode(2645,0)!=r.level||d.getCSOpcode(2655,0)!=r.raw
                ||d.getCSOpcode(2665,0)!=1||d.getCSOpcode(2696,0)!=16||d.getCSOpcode(2697,0)!=r.xp*10
                ||d.getCSOpcode(2641,0)!=62||d.getCSOpcode(2646,0)!=5||Native950CacheItems.definition(r.raw).stackable!=(r.raw==RAW_POTATO?0:1)
                ||!Native950ProductionUiCatalog.byId(r.category).containsDisplay(r.id))throw new IllegalStateException("Changed dungeon Cooking recipe "+r.id);
        }
    }
    static boolean usable(Player p,WorldObject o,Native950DgFloor f){return p!=null&&f!=null&&f.high&&!f.ended&&Native950DgFloor.of(p)==f&&f.contains(p)&&f.contains(o)
        &&Native950DgConstruction.lit(p,o)&&Native950Mining.current(o)&&Native950Mining.inReach(p,o);}
    static int maximum(Player p,Product r){if(p.getSkills().getLevel(Skills.COOKING)<r.level)return 0;
        long n=0;for(Item i:p.getInventory().items.getItems())if(i!=null&&i.getId()==r.raw&&material(i))n+=i.getAmount();
        return (int)Math.min(60,n);
    }
    static boolean material(Item i){return i!=null&&i.getAmount()>0&&Native950QuestExchange.ordinary(i)
        &&(i.getAmount()==1||Native950CacheItems.definition(i.getId()).stackable==1);}
    static final class Use {
        final Native950DgFloor floor;final WorldObject object;final int id,type,rotation,tier,slot,itemId,amount;final WorldTile tile;
        final Object channel,controller;final Item item;final Native950DgFletching.Context inventory;
        Use(Player p,WorldObject o,int slot,int itemId){floor=Native950DgFloor.of(p);object=o;id=o.getId();type=o.getType();rotation=o.getRotation();tier=Native950DgConstruction.rangeTier(o);tile=new WorldTile(o);
            channel=p.getRealChannel();controller=p.getControlerManager().getControler();this.slot=slot;this.itemId=itemId;item=p.getInventory().getItem(slot);amount=item==null?0:item.getAmount();inventory=new Native950DgFletching.Context(p);}
        boolean held(Player p){if(p.getInventory().getItem(slot)!=item||item==null||item.getId()!=itemId||item.getAmount()!=amount||!material(item))return false;
            for(int n=0;n<28;n++){Item i=p.getInventory().getItem(n);if(i!=inventory.items[n]||i!=null&&(i.getId()!=inventory.ids[n]||i.getAmount()!=inventory.amounts[n]||inventory.states[n]==null
                ||!Native950ItemState.supported(i)||!inventory.states[n].equals(Native950ItemState.capture(i))))return false;}return true;}
        boolean arrived(Player p){return Native950DgFloor.of(p)==floor&&channel==p.getRealChannel()&&controller==p.getControlerManager().getControler()&&held(p)
            &&usable(p,object,floor)&&object.getId()==id&&object.getType()==type&&object.getRotation()==rotation&&object.matches(tile)&&World.getObjectWithType(tile,type)==object
            &&Native950DgConstruction.rangeTier(object)==tier&&Native950RunecraftingBow.free(p)&&Native950InventionScreens.centralFree(p)
            &&p.getActionManager().getAction()==null&&!p.getDialogueManager().hasDialogue();}
    }
    static boolean accepts(Player p,WorldObject o,int itemId){return ingredient(itemId)&&Native950DgConstruction.ownsLit(p,o);}
    static boolean capture(Player p,WorldObject o,int slot,int itemId){p.getTemporaryAttributtes().remove(USE);if(slot<0||slot>=28||!accepts(p,o,itemId))return false;
        Use use=new Use(p,o,slot,itemId);if(!use.held(p))return false;p.getTemporaryAttributtes().put(USE,use);return true;}
    static void use(Player p,WorldObject o,int slot,int itemId){Object value=p.getTemporaryAttributtes().remove(USE);if(!(value instanceof Use))return;Use use=(Use)value;
        if(use.object==o&&use.slot==slot&&use.itemId==itemId&&use.arrived(p))open(p,o,itemId,slot);}
    static final class Context {
        final Native950DgFloor floor;final WorldObject object;final int id,type,rotation,tier;final WorldTile tile,origin;final Object channel,controller;
        final Native950Containers containers;Native950DgFletching.Context inventory;int selectedSlot=-1;
        Context(Player p,WorldObject o){floor=Native950DgFloor.of(p);object=o;id=o.getId();type=o.getType();rotation=o.getRotation();tier=Native950DgConstruction.rangeTier(o);
            tile=new WorldTile(o);origin=new WorldTile(p);channel=p.getRealChannel();controller=p.getControlerManager().getControler();containers=Native950Skilling.containers(p);capture(p);}
        void capture(Player p){inventory=new Native950DgFletching.Context(p);}
        boolean environment(Player p){return containers!=null&&Native950Skilling.containers(p)==containers&&containers.ownsInventory(p)&&usable(p,object,floor)&&origin.matches(p)&&channel==p.getRealChannel()&&controller==p.getControlerManager().getControler()
            &&object.getId()==id&&object.getType()==type&&object.getRotation()==rotation&&object.matches(tile)&&World.getObjectWithType(tile,type)==object&&Native950DgConstruction.rangeTier(object)==tier;}
        boolean unchanged(Player p){return environment(p)&&inventory.unchanged(p);}
    }
    static void open(Player p,WorldObject o,int selected){open(p,o,selected,-1);}
    private static void open(Player p,WorldObject o,int selected,int slot){
        verify();if(!usable(p,o,Native950DgFloor.of(p))||p.getActionManager().getAction()!=null||p.getDialogueManager().hasDialogue()
            ||!Native950RunecraftingBow.free(p)||!Native950InventionScreens.centralFree(p))return;
        if(!Native950DgTasks.prepare(p)){p.sendMessage("Your Daemonheim task progress cannot be saved right now.");return;}
        Context c=new Context(p,o);c.selectedSlot=slot;List<Native950ProductionMenu.Choice> choices=new ArrayList<>();
        for(Product r:PRODUCTS){if(selected>=0&&r.raw!=selected)continue;
            choices.add(Native950ProductionMenu.Choice.nativeProduct(Native950CacheItems.definition(r.id).name,r.id,
                ()->c.unchanged(p)?maximum(p,r):0,
                ()->!c.unchanged(p)?"The range or your ingredients have changed.":p.getSkills().getLevel(Skills.COOKING)<r.level?"You need Cooking level "+r.level+".":maximum(p,r)<1?"You do not have the raw ingredients.":null,
                n->{if(c.unchanged(p))p.getActionManager().setAction(new Work(c,r,n));}));
        }
        if(!choices.isEmpty())p.getInterfaceManager().getNative950ProductionMenu().openChoices("Cook",choices);
    }
    static boolean success(Product r,int level,int tier,double roll){int burnLevel=Math.max(0,r.level+20-level);
        return r.burnt<0||burnLevel==0||roll*100<50-burnLevel+3*(tier+1);}
    static final class Work extends Action {
        final Context c;final Product r;int left;boolean stopped,busy;
        Work(Context c,Product r,int n){this.c=c;this.r=r;left=n;}
        public boolean start(Player p){if(left<1||left>60||!c.unchanged(p)||maximum(p,r)<left||!Native950DgTasks.prepare(p))return false;
            p.setNextFaceWorldTile(c.object);setActionDelay(p,1);return true;}
        public boolean process(Player p){return !stopped&&left>0&&p.getActionManager().getAction()==this&&c.unchanged(p)&&maximum(p,r)>0
            &&Native950RunecraftingBow.free(p)&&Native950InventionScreens.centralFree(p)&&Native950DgTasks.validSaved(Native950DgTasks.bytes(p));}
        public int processWithDelay(Player p){if(busy)return 0;if(!process(p))return end(p);busy=true;try{
            final int level=p.getSkills().getLevel(Skills.COOKING);final byte[] tasks=Native950DgTasks.bytes(p).clone();
            final boolean cooked=success(r,level,c.tier,Native950BossRandom.live().unit());final int output=cooked?r.id:r.burnt;
            int slot=c.selectedSlot;
            if(slot<0)for(int n=0;n<28;n++){Item i=p.getInventory().getItem(n);if(i!=null&&i.getId()==r.raw&&material(i)){slot=n;break;}}
            if(slot<0)return end(p);
            Native950Containers.EquipmentChange plan=c.containers.prepareItemExchange(new int[]{slot},new int[]{r.raw},new int[]{1},new Item[]{new Item(output)});
            if(plan.result.moved==0||!p.getControlerManager().canDeleteInventoryItem(r.raw,1)||!process(p)
                ||p.getSkills().getLevel(Skills.COOKING)!=level||!Arrays.equals(tasks,Native950DgTasks.bytes(p))
                ||!p.getControlerManager().canAddInventoryItem(output,1)||!process(p)||p.getSkills().getLevel(Skills.COOKING)!=level
                ||!Arrays.equals(tasks,Native950DgTasks.bytes(p))||plan.commit().moved==0)return end(p);
            left--;if(cooked)Native950DgTasks.cooked(p,r.id);
            c.selectedSlot=plan.nextInventory[slot]!=null&&plan.nextInventory[slot].getId()==r.raw?slot:-1;
            c.capture(p);p.setNextAnimation(new Animation(897));if(cooked)p.getSkills().addXp(Skills.COOKING,r.xp);
            return left>0?1:end(p);
        }finally{busy=false;}}
        int end(Player p){stopped=true;return p.getActionManager().getAction()==this?-1:0;}
        public void stop(Player p){stopped=true;}
    }
}
