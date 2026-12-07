package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.ItemDefinitions;
import com.rs.game.Animation;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.game.player.actions.Action;
import java.util.Collections;

/** Original potato Make-X: CS7115's20007 alias calls12420 to count every juju cooking dose. */
public final class Native950CookingJuju {
    static final int POTATO=6701, STRANGE=19950, CATEGORY=6793;
    static final int[] VIALS={20010,20009,20008,20007}, FLASKS={23142,23141,23140,23139,23138,23137};
    private static final Object OPENING=new Object();
    private static Object verified;
    private Native950CookingJuju(){ }
    static int dose(int id){for(int n=0;n<VIALS.length;n++)if(VIALS[n]==id)return n+1;for(int n=0;n<FLASKS.length;n++)if(FLASKS[n]==id)return n+1;return 0;}
    static boolean flask(int id){for(int item:FLASKS)if(item==id)return true;return false;}
    public static boolean pair(int a,int b){return a==POTATO&&dose(b)>0||b==POTATO&&dose(a)>0;}
    static synchronized void verify(){
        if(verified==Cache.STORE)return;
        Native950QuestPinFile.verify("/native950/cooking-juju-950.properties");
        ItemDefinitions d=Native950CacheItems.definition(STRANGE);
        if(d.getCSOpcode(2640,0)!=16||d.getCSOpcode(2645,0)!=1||d.getCSOpcode(2655,0)!=POTATO||d.getCSOpcode(2656,0)!=20007
                ||d.getCSOpcode(2665,0)!=1||d.getCSOpcode(2666,0)!=1||d.getCSOpcode(2697,0)!=10
                ||!Native950ProductionUiCatalog.byId(CATEGORY).containsDisplay(STRANGE))throw new IllegalStateException("Changed juju cooking product");
        for(int[] ids:new int[][]{VIALS,FLASKS})for(int n=0;n<ids.length;n++)if(!Native950CacheItems.definition(ids[n]).name.endsWith("("+(n+1)+")"))throw new IllegalStateException("Changed juju cooking dose");
        verified=Cache.STORE;
    }
    static boolean plain(Item i){return i!=null&&i.getAmount()==1&&Native950QuestExchange.ordinary(i);}
    static final class Claim {
        final Player p;final WorldTile origin;final Object channel,controller;final Native950Containers containers;
        Item[] items;Native950Containers.Snapshot snapshot;int potion,potato;boolean valid;
        Claim(Player p,int a,int b){this.p=p;origin=new WorldTile(p);channel=p.getRealChannel();controller=p.getControlerManager().getControler();containers=Native950Skilling.containers(p);
            potion=a;potato=b;if(a>=0&&a<28&&p.getInventory().getItem(a)!=null&&p.getInventory().getItem(a).getId()==POTATO){potion=b;potato=a;}capture();}
        void capture(){items=p.getInventory().items.getItems().clone();valid=containers!=null;
            try{snapshot=valid?containers.inventorySnapshot():null;}catch(IllegalArgumentException|IllegalStateException bad){valid=false;}}
        boolean environment(){return valid&&Native950Production.Recipe.ready(p)&&Native950Skilling.containers(p)==containers&&containers.ownsInventory(p)
                &&channel==p.getRealChannel()&&controller==p.getControlerManager().getControler()&&origin.matches(p);}
        boolean current(){if(!environment()||potion<0||potion>=28||potato<0||potato>=28||potion==potato)return false;
            try{if(!snapshot.same(containers.inventorySnapshot()))return false;for(int n=0;n<28;n++)if(items[n]!=p.getInventory().getItem(n))return false;
                return plain(items[potion])&&dose(items[potion].getId())>0&&plain(items[potato])&&items[potato].getId()==POTATO;
            }catch(IllegalArgumentException|IllegalStateException bad){return false;}}
        int maximum(){if(!current())return 0;int potatoes=0,doses=0;for(Item i:items)if(plain(i)){if(i.getId()==POTATO)potatoes++;doses+=dose(i.getId());}return Math.min(60,Math.min(potatoes,doses));}
        String refusal(){return maximum()>0?null:"Your selected ingredients or surroundings have changed.";}
        boolean next(int retainedPotion){potato=-1;potion=retainedPotion;for(int n=0;n<28;n++){Item i=p.getInventory().getItem(n);if(!plain(i))continue;if(potato<0&&i.getId()==POTATO)potato=n;if(potion<0&&dose(i.getId())>0)potion=n;}capture();return current();}
    }
    public static void open(Player p,int a,int b,Runnable cleanup){
        if(p==null||p.getTemporaryAttributtes().containsKey(OPENING))return;verify();Claim claim=new Claim(p,a,b);if(!claim.current())return;
        p.getTemporaryAttributtes().put(OPENING,Boolean.TRUE);
        try{cleanup.run();if(!claim.current()||p.getActionManager().getAction()!=null||p.getDialogueManager().hasDialogue()||!Native950RunecraftingBow.free(p))return;
            p.getInterfaceManager().getNative950ProductionMenu().openChoices("Strange potato",Collections.singletonList(
                    Native950ProductionMenu.Choice.nativeProduct("Strange potato",STRANGE,claim::maximum,claim::refusal,n->{
                        if(n>0&&n<=claim.maximum())p.getActionManager().setAction(new Work(claim,n));
                    })));
        }finally{p.getTemporaryAttributtes().remove(OPENING);}
    }
    static final class Work extends Action {
        final Claim claim;int remaining;boolean busy;
        Work(Claim claim,int count){this.claim=claim;remaining=count;}
        public boolean start(Player p){if(!process(p))return false;setActionDelay(p,1);return true;}
        public boolean process(Player p){return p==claim.p&&remaining>0&&claim.current()&&Native950RunecraftingBow.free(p);}
        boolean current(Player p){return p.getActionManager().getAction()==this&&process(p);}
        int stopResult(Player p){return p.getActionManager().getAction()==this?-1:0;}
        public int processWithDelay(Player p){
            if(busy)return 0;if(!current(p))return stopResult(p);busy=true;
            try{
                int id=claim.items[claim.potion].getId(),left=dose(id)-1;
                int next=left>0?(flask(id)?FLASKS:VIALS)[left-1]:flask(id)?0:19996;
                Item[] out=next==0?new Item[]{new Item(STRANGE)}:new Item[]{new Item(STRANGE),new Item(next)};
                Native950Containers.EquipmentChange plan=claim.containers.prepareItemExchange(new int[]{claim.potion,claim.potato},new int[]{id,POTATO},new int[]{1,1},out);
                if(plan.result.moved==0)return stopResult(p);
                if(!p.getControlerManager().canDeleteInventoryItem(id,1)||!current(p)
                        ||!p.getControlerManager().canDeleteInventoryItem(POTATO,1)||!current(p))return stopResult(p);
                for(Item i:out)if(!p.getControlerManager().canAddInventoryItem(i.getId(),1)||!current(p))return stopResult(p);
                int retained=-1;
                if(left>0)for(int n=0;n<28;n++)if(plan.nextInventory[n]!=null&&plan.nextInventory[n].getId()==next
                        &&(plan.beforeInventory[n]==null||plan.beforeInventory[n].getId()!=next)){retained=n;break;}
                if(!current(p)||plan.commit().moved==0)return stopResult(p);
                Native950ProductionGloves.award(p,Skills.COOKING,(100+Native950CookingBoosts.outfitPercent(p))/100.0);
                Native950SkillingPets.experience(p,Skills.COOKING,1);
                Native950Tutorial.produced(p,Skills.COOKING,new Item[]{new Item(POTATO),new Item(id)},out);
                p.setNextAnimation(new Animation(Native950HerbloreAssets.MIX_ANIMATION));
                if(--remaining<1||!claim.environment()||!claim.next(retained))return stopResult(p);
                return 1; // Existing two-tick item-pair cadence; the current Wiki omits timing.
            }catch(IllegalArgumentException|IllegalStateException stale){return stopResult(p);}
            finally{busy=false;}
        }
        public void stop(Player p){p.setNextAnimation(new Animation(-1));setActionDelay(p,1);}
    }
}
