package com.rs.game.player.client;

import com.rs.game.*;
import com.rs.game.item.Item;
import com.rs.game.player.*;
import java.util.*;

/** Wiki36969964: the selected Earth key and the exact applied ruins arrival own948. */
final class Native950AchievementEarthAltar {
    private static final Object USE=new Object(),TRIP=new Object();
    static final int TASK=948;
    static boolean earth(WorldObject o){return Native950RunecraftingTravel.isRuins(o)&&Native950RunecraftingTravel.gateway(o)==Native950RunecraftingTravel.Gateway.EARTH;}
    static boolean live(Player p){return p!=null&&p.isNative950()&&p.isActive()&&!p.hasFinished()&&!p.isDead()&&p.getRealChannel()!=null&&p.getRealChannel().isActive();}
    static final class Claim {
        final Player p;final WorldTile from;final WorldObject object;final Object channel,controller,instance;final Native950Containers containers;
        final int slot,id,amount,hood;final boolean worn;final Item item;final Native950ItemState state;
        Claim(Player p,WorldObject object,int slot,boolean worn){this.p=p;from=new WorldTile(p);this.object=object;this.slot=slot;this.worn=worn;channel=p.getRealChannel();controller=p.getControlerManager().getControler();instance=Native950Instances.of(p);containers=Native950Skilling.containers(p);item=slot<0?null:worn?p.getEquipment().getItem(slot):p.getInventory().getItem(slot);id=item==null?-1:item.getId();amount=item==null?0:item.getAmount();state=item==null?null:Native950ItemState.capture(item);hood=Native950RunecraftingHood.unlocks(p);}
        boolean current(){return live(p)&&channel==p.getRealChannel()&&controller==p.getControlerManager().getControler()&&instance==Native950Instances.of(p)&&containers!=null&&containers==Native950Skilling.containers(p)&&containers.ownsInventory(p)&&item!=null&&item==(worn?p.getEquipment().getItem(slot):p.getInventory().getItem(slot))&&item.getId()==id&&item.getAmount()==amount&&Native950QuestExchange.ordinary(item)&&state.equals(Native950ItemState.capture(item))&&(id!=22332||hood==Native950RunecraftingHood.unlocks(p));}
        boolean qualifies(){return earth(object)&&(id==1440||id==5535||id==22332&&Native950RunecraftingHood.unlocked(p,Native950RunecraftingTravel.Gateway.EARTH));}
    }
    static Claim key(Player p,WorldObject object,int usedSlot,int usedId){
        if(!live(p)||usedId>=0&&!Native950RunecraftingTravel.isEntryItem(usedId,object))return null;Native950RunecraftingTravel.Gateway g=Native950RunecraftingTravel.gateway(object);if(g==null)return null;
        int slot=usedSlot;boolean worn=false;
        if(usedId<0){slot=Native950QuestExchange.findOrdinary(p,g.talisman);if(slot<0)slot=Native950QuestExchange.findOrdinary(p,13649);
            if(slot<0){int hat=p.getEquipment().getHatId();if(hat==g.tiara||hat==13655||hat==22332&&Native950RunecraftingHood.unlocked(p,g)){slot=Equipment.SLOT_HAT;worn=true;}}
            if(slot<0){int weapon=p.getEquipment().getWeaponId();if(weapon==g.staff||weapon==13642){slot=Equipment.SLOT_WEAPON;worn=true;}}
        }else if(slot<0)slot=Native950QuestExchange.findOrdinary(p,usedId);
        if(slot<0)return null;Claim claim=new Claim(p,object,slot,worn);return claim.current()&&(usedId<0||claim.id==usedId)?claim:null;
    }
    static boolean capture(Player p,WorldObject object,int slot,int id){p.getTemporaryAttributtes().remove(USE);Claim c=key(p,object,slot,id);if(c==null)return false;p.getTemporaryAttributtes().put(USE,c);return true;}
    static Claim consume(Player p,WorldObject object,int slot,int id){Object v=p.getTemporaryAttributtes().remove(USE);if(!(v instanceof Claim))return null;Claim c=(Claim)v;return c.object==object&&c.slot==slot&&c.id==id&&c.current()?c:null;}
    static Native950FeatureState marked(Player p){try{Native950FeatureState before=Native950FeatureState.stored(p);TreeMap<Integer,Integer> journal=Native950AchievementEvents.decode(before.get(301));journal.put(TASK<<16,1);Native950FeatureState after=before.with(301,Native950AchievementEvents.encode(journal));return Native950FarmingPlanterPurchase.saveFits(p,after,301)?after:null;}catch(IllegalArgumentException full){return null;}}
    private static final class Arrival {final Claim claim;final WorldTile request,to;final long generation;Arrival(Claim c,WorldTile request){claim=c;this.request=request;to=new WorldTile(request);generation=c.p.getNative950TeleportArrivalGeneration()+1;}}
    static void departed(Player p,Claim c,WorldTile request){p.getTemporaryAttributtes().remove(TRIP);if(c!=null&&c.current()&&c.qualifies()&&p.getNextWorldTile()==request&&Native950RunecraftingTravel.Gateway.EARTH.inside().matches(request))p.getTemporaryAttributtes().put(TRIP,new Arrival(c,request));}
    static void arrived(Player p){Object v=p.getTemporaryAttributtes().get(TRIP);if(!(v instanceof Arrival))return;Arrival a=(Arrival)v;
        if(p.getNative950TeleportArrivalGeneration()<a.generation&&p.getNextWorldTile()==a.request)return;
        p.getTemporaryAttributtes().remove(TRIP,a);
        if(!a.claim.current()||p.isLocked()||!p.hasNative950TeleportArrival(a.generation,a.request)||!a.to.matches(p))return;
        verify();Native950FeatureState next=marked(p);if(next!=null){next.commit(p);Native950AchievementEvents.publish(p);}
    }
    static void verify(){Native950QuestPinFile.verify("/native950/achievement-earth-altar-pins.properties");Native950AchievementDefinitions.Definition d=Native950AchievementDefinitions.get(TASK);if(d==null||d.removed||!"Journey to the Centre of the Earth Altar".equals(d.name)||d.completion.size()!=1)throw new IllegalStateException("Earth Altar task drift");Native950AchievementDefinitions.Condition c=d.completion.get(0);if(c.kind!=Native950AchievementDefinitions.Kind.VARBIT||c.target!=1||!Arrays.equals(c.ids,new int[]{15575}))throw new IllegalStateException("Earth Altar condition drift");}
    private Native950AchievementEarthAltar(){}
}
