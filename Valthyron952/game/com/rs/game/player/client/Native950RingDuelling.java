package com.rs.game.player.client;

import com.rs.cache.loaders.ItemDefinitions;
import com.rs.game.World;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.player.Equipment;
import com.rs.game.player.Player;
import com.rs.utils.Utils;
import io.netty.channel.Channel;
import java.util.TreeMap;
import static com.rs.game.player.client.Native950QuestScript.*;

/** Ordinary eight-charge rings; actual applied Castle Wars arrivals own achievement468. */
final class Native950RingDuelling {
    private static final Object TRIP=new Object(),BUSY=new Object();
    static final int TASK=468;
    static final String[] LABELS={"Het's Oasis","Castle Wars","The Warforge","Fist of Guthix"};
    /** DIALOGUE-UI: the window's rows (wiki "Ring of duelling options.png"); LABELS stay the cache's worn options. */
    static final String[] MENU={"Het's Oasis","Castle Wars Arena","The Warforge","Fist of Guthix"};
    // Wiki36916500: Het's map marker3315,3235 is blocked in950; one tile north is clear.
    static final WorldTile[] DEST={new WorldTile(3315,3236,0),new WorldTile(2442,3089,0),new WorldTile(2413,2847,0),new WorldTile(1694,5601,0)};
    static boolean ring(int id){return id>=2552&&id<=2566&&(id&1)==0;}
    static boolean handles(int id,String option){if(!ring(id))return false;if("Rub".equals(option))return true;for(String label:LABELS)if(label.equals(option))return true;return false;}
    static void verify(){
        Native950QuestPinFile.verify("/native950/ring-duelling-950.properties");
        Native950AchievementDefinitions.Condition c=Native950AchievementDefinitions.get(TASK).completion.get(0);
        if(c.kind!=Native950AchievementDefinitions.Kind.VARBIT||c.ids[0]!=15839||c.target!=1)throw new IllegalStateException("Ring of duelling achievement drift");
        for(int id=2552;id<=2566;id+=2){ItemDefinitions d=Native950CacheItems.definition(id);String[] worn=d.getEquipmentOptions();if(!"Rub".equals(d.inventoryOptions[3])||!"Wear".equals(d.inventoryOptions[1]))throw new IllegalStateException("Ring of duelling inventory options drift");for(int n=0;n<LABELS.length;n++)if(!LABELS[n].equals(worn[n+1]))throw new IllegalStateException("Ring of duelling worn options drift");}
    }
    private static boolean ready(Player p){return p!=null&&p.isNative950()&&p.isActive()&&!p.hasFinished()&&!p.isDead()&&!p.isLocked()&&!p.closeInterfaceLocked&&!p.isStunned()&&!p.isNative950ForceMovementActive()&&p.getNextForceMovement()==null&&p.getNextWorldTile()==null&&!p.hasTeleported()&&p.getRealChannel()!=null&&p.getRealChannel().isActive()&&!Boolean.TRUE.equals(p.getTemporaryAttributtes().get("teleporting"))&&!Native950QuestScene.active(p);}
    static String refusal(Player p){if(!ready(p))return "You cannot use the ring right now.";if(p.getTeleBlockDelay()>Utils.currentTimeMillis())return "A teleblock prevents you from teleporting.";if(Native950FarmingSandSeed.wildernessBlocked(p))return "You cannot use this ring above level 20 Wilderness while opted into PvP.";if(Native950AgilitySerenity.onPost(p))return "You cannot teleport while on a serenity post.";return Native950BossHooks.teleportRefusal(p,null);}
    static final class Claim {
        final Player p;final int slot,id;final boolean worn;final Item item;final Channel channel;final Object controller,instance;
        final WorldTile from;final Native950Containers containers;
        Claim(Player p,int slot,boolean worn,int id){this.p=p;this.slot=slot;this.worn=worn;this.id=id;item=worn?p.getEquipment().getItem(slot):p.getInventory().getItem(slot);channel=p.getRealChannel();controller=p.getControlerManager().getControler();instance=Native950Instances.of(p);from=new WorldTile(p);containers=Native950Skilling.containers(p);}
        boolean current(){return ready(p)&&from.matches(p)&&channel==p.getRealChannel()&&controller==p.getControlerManager().getControler()&&instance==Native950Instances.of(p)&&containers!=null&&containers==Native950Skilling.containers(p)&&containers.ownsInventory(p)&&item!=null&&item==(worn?p.getEquipment().getItem(slot):p.getInventory().getItem(slot))&&item.getId()==id&&item.getAmount()==1&&Native950QuestExchange.ordinary(item);}
    }
    static void item(Player p,int slot,boolean worn,int id,String option){
        if(!handles(id,option)||slot<0||slot>=(worn?19:28)||worn&&slot!=Equipment.SLOT_RING||p==null)return;
        String why=refusal(p);if(why!=null){p.sendMessage(why);return;}verify();Claim c=new Claim(p,slot,worn,id);if(!c.current())return;
        p.stopAll();if(!c.current())return;
        for(int n=0;n<LABELS.length;n++)if(LABELS[n].equals(option)){teleport(c,n);return;}
        // DIALOGUE-UI: wiki "Ring of duelling options.png" is the 720 "Select an option" window, not chat options.
        java.util.List<Native950OptionSelector.Row> rows=new java.util.ArrayList<>();for(int n=0;n<MENU.length;n++){final int d=n;rows.add(Native950OptionSelector.Row.of(MENU[n],()->teleport(c,d)));}rows.add(Native950OptionSelector.Row.nowhere());
        if(Native950OptionSelector.open(p,Native950OptionSelector.WHERE,rows,c::current))return;
        p.getDialogueManager().startDialogue(new Native950QuestScript(()->steps(menu("Ring of duelling",labels(LABELS[0],LABELS[1],LABELS[2],LABELS[3],"Cancel"),steps(perform(()->teleport(c,0))),steps(perform(()->teleport(c,1))),steps(perform(()->teleport(c,2))),steps(perform(()->teleport(c,3))),steps(END))),c::current));
    }
    static Native950FeatureState marked(Player p){try{Native950FeatureState before=Native950FeatureState.stored(p);TreeMap<Integer,Integer> journal=Native950AchievementEvents.decode(before.get(301));journal.put(TASK<<16,1);Native950FeatureState next=before.with(301,Native950AchievementEvents.encode(journal));return Native950FarmingPlanterPurchase.saveFits(p,next,301)?next:null;}catch(IllegalArgumentException full){return null;}}
    static boolean teleport(Claim c,int destination){
        if(c==null||destination<0||destination>=DEST.length||!c.current()||refusal(c.p)!=null||c.p.getTemporaryAttributtes().containsKey(BUSY))return false;
        Player p=c.p;Object token=new Object();p.getTemporaryAttributtes().put(BUSY,token);
        try {
            WorldTile to=new WorldTile(DEST[destination]);World.getRegion(to.getRegionId(),true);
            if(!World.isFloorFree(to.getPlane(),to.getX(),to.getY(),1)||destination==1&&marked(p)==null)return false;
            Native950FeatureState before=Native950FeatureState.stored(p);Native950Containers.EquipmentChange plan=c.containers.prepareStateCheck();
            Item replacement=c.id==2566?null:new Item(c.id+2);if(c.worn)plan.nextEquipment[c.slot]=replacement;else plan.nextInventory[c.slot]=replacement;
            if(!p.getControlerManager().processItemTeleport(new WorldTile(to))||!c.current()||!p.getControlerManager().canDeleteInventoryItem(c.id,1)||!c.current())return false;
            if(replacement!=null&&!p.getControlerManager().canAddInventoryItem(replacement.getId(),1))return false;
            if(!c.current()||Native950FeatureState.stored(p)!=before||refusal(p)!=null)return false;
            p.stopAll();if(!c.current()||Native950FeatureState.stored(p)!=before||refusal(p)!=null||!World.isFloorFree(to.getPlane(),to.getX(),to.getY(),1))return false;
            if(plan.commit().moved==0)return false;
            p.getInventory().refresh();p.getEquipment().refresh();p.getAppearence().generateAppearenceData();
            WorldTile request=new WorldTile(to);p.setNextWorldTile(request);Arrival receipt=destination==1?new Arrival(p,to,request):null;if(receipt!=null)p.getTemporaryAttributtes().put(TRIP,receipt);
            p.getControlerManager().magicTeleported(com.rs.game.player.content.Magic.ITEM_TELEPORT);
            if(receipt!=null&&(p.getControlerManager().getControler()!=receipt.controller||p.getNextWorldTile()!=request))p.getTemporaryAttributtes().remove(TRIP,receipt);
            if(c.id==2566)p.sendMessage("Your ring of duelling crumbles to dust.");return true;
        }finally{p.getTemporaryAttributtes().remove(BUSY,token);}
    }
    private static final class Arrival {
        final Channel channel;final Object controller;final WorldTile to,request;final long generation;
        Arrival(Player p,WorldTile to,WorldTile request){channel=p.getRealChannel();controller=p.getControlerManager().getControler();this.to=new WorldTile(to);this.request=request;generation=p.getNative950TeleportArrivalGeneration()+1;}
    }
    static void arrived(Player p){Object value=p.getTemporaryAttributtes().get(TRIP);if(!(value instanceof Arrival))return;Arrival a=(Arrival)value;
        if(p.getNative950TeleportArrivalGeneration()<a.generation&&p.getNextWorldTile()==a.request)return;
        p.getTemporaryAttributtes().remove(TRIP,a);
        if(!p.hasNative950TeleportArrival(a.generation,a.request)||!a.to.matches(p)||a.channel!=p.getRealChannel()||a.controller!=p.getControlerManager().getControler()||p.isDead()||!p.isActive()||p.hasFinished()||p.isLocked()||p.getRealChannel()==null||!p.getRealChannel().isActive())return;
        Native950FeatureState next=marked(p);if(next!=null){next.commit(p);Native950AchievementEvents.publish(p);}
    }
    static void clear(Player p){p.getTemporaryAttributtes().remove(TRIP);}
    private Native950RingDuelling(){}
}
