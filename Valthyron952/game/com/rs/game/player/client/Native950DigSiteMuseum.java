package com.rs.game.player.client;
import com.rs.game.*;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.Equipment;
import com.rs.game.player.Skills;
import java.util.*;
import static com.rs.game.player.client.Native950QuestScript.*;
import static com.rs.game.player.client.Native950QTheDigSite.*;

/** Museum specimen cleaning, learned ruby enchantment and exact pendant charge/arrival receipts.
 * RS3 Wiki Specimen cleaning, Uncleaned find, Clean necklace and Dig Site pendant, read 2026-10-03.
 */
final class Native950DigSiteMuseum {
    private static final Object TRIP=new Object();
    static final int[] FINDS={11182,11181,11178,11180,11179}, CASES={12137,12138,12139,12234,15484},
        BITS={16317,16316,16320,16318,16319}, FILLED={24539,24540,24542,24548,24549}, NUMBERS={36,37,39,44,45};
    static final WorldTile IN=new WorldTile(3261,3446,0),OUT=new WorldTile(3261,3447,0);
    static final WorldTile[] DEST={new WorldTile(3358,3396,0),new WorldTile(3378,3444,0),new WorldTile(3362,3345,0)};
    private Native950DigSiteMuseum(){}
    static int[] objectIds(int[] prefix){int[] extra={24535,24536,125040,24556,12137,12138,12139,12234,15484};int[] all=Arrays.copyOf(prefix,prefix.length+extra.length);System.arraycopy(extra,0,all,prefix.length,extra.length);return all;}
    static boolean museum(WorldTile o){return inside(o,3250,3440,3270,3457);}
    static boolean museumNpc(NPC n){return n!=null&&n.getId()>=5932&&n.getId()<=5937&&museum(n);}
    static boolean handlesNpc(Player p,NPC n,int op){return op==1&&museumNpc(n);}
    static boolean complete(Player p){return Native950QuestRegistry.status(p,KEY)==2;}
    static boolean unlocked(Player p){try{return complete(p)&&Native950AchievementEvents.decode(Native950FeatureState.stored(p).get(Native950AchievementEvents.TAG)).getOrDefault(2168<<16,0)>0;}catch(IllegalArgumentException malformed){return false;}}
    static String enchantRefusal(Player p){return unlocked(p)?null:"Complete The Dig Site and show a clean necklace to a Varrock Museum archaeologist first.";}
    static int index(int id,int[] table){for(int i=0;i<table.length;i++)if(id==table[i])return i;return -1;}
    static boolean shown(Native950QTheDigSite q,Player p,int i){return q.flag(p,1<<(25+i));}
    static int kudos(Native950QTheDigSite q,Player p){int count=0;for(int i=0;i<5;i++)if(shown(q,p,i))count+=10;return count;}
    static void publish(Native950QTheDigSite q,Player p){for(int i=0;i<5;i++)Native950QuestBase.writeBit(p,BITS[i],shown(q,p,i)?1:0);}
    static boolean matches(Native950QTheDigSite q,Player p,WorldObject o,int clicked){int i=index(o.getId(),CASES);return i>=0&&museum(o)&&clicked==(shown(q,p,i)?FILLED[i]:i==2?24543:24550);}
    static boolean acceptsObject(Player p,WorldObject o,int op){return o!=null&&museum(o)&&op==1&&(o.getId()==24535||o.getId()==24536||o.getId()==125040||index(o.getId(),CASES)>=0);}
    static WorldTile approach(Player p,WorldObject o){if(o==null)return null;if(o.getId()==24536&&museum(o))return Native950QuestDoors.approach(p,IN,OUT);if(o.getId()==24535&&museum(o))return new WorldTile(o);return null;}
    static void object(Native950QTheDigSite q,Player p,WorldObject o,int op){if(!complete(p)){p.sendMessage("Complete The Dig Site before working with museum finds.");return;}
        if(o.getId()==24536){Native950QuestDoors.pass(p,o,IN,OUT,Native950DigSiteMuseum::complete,"Complete The Dig Site first.");return;}
        Claim c=new Claim(p,null,o);if(!c.current()&&!(o.getId()==24535&&p.matches(o)&&Native950QuestReach.current(o)))return;
        if(o.getId()==125040){q.change(p,q.stage(p),q.flags(p),NONE,new Item[]{new Item(11175)},()->c.current()&&complete(p),()->{});return;}
        if(o.getId()==24535){p.getDialogueManager().startDialogue(new Native950QuestScript(()->steps(menu("Museum tools",labels("Trowel","Rock pick","Specimen brush","Leather gloves","Leather boots"),tool(q,p,c,676),tool(q,p,c,675),tool(q,p,c,670),tool(q,p,c,1059),tool(q,p,c,1061))),()->c.context()&&complete(p)&&Native950QuestReach.current(o)&&p.matches(o)));return;}
        int i=index(o.getId(),CASES);if(i>=0)p.sendMessage("Display case "+NUMBERS[i]+": "+(shown(q,p,i)?Native950CacheItems.definition(FINDS[i]).name:"awaiting a suitable specimen")+". Your specimen exhibits have earned "+kudos(q,p)+" Kudos.");
    }
    static List<Step> tool(Native950QTheDigSite q,Player p,Claim c,int id){return steps(perform(()->q.supply(p,id,()->c.context()&&complete(p)&&Native950QuestReach.current(c.o)&&p.matches(c.o))));}
    static boolean equipment(Player p){return p.getEquipment().getItem(Equipment.SLOT_HANDS)!=null&&p.getEquipment().getItem(Equipment.SLOT_HANDS).getId()==1059&&p.getEquipment().getItem(Equipment.SLOT_FEET)!=null&&p.getEquipment().getItem(Equipment.SLOT_FEET).getId()==1061&&Native950QuestExchange.ordinaryHeld(p,676,1)&&Native950QuestExchange.ordinaryHeld(p,675,1)&&Native950QuestExchange.ordinaryHeld(p,670,1);}
    static boolean acceptsItemOnObject(Player p,WorldObject o,int id){return o!=null&&museum(o)&&(o.getId()==24556&&id==11175||index(o.getId(),CASES)>=0&&index(id,FINDS)>=0);}
    static void useObject(Native950QTheDigSite q,Player p,WorldObject o,int slot,int id){if(!complete(p))return;Claim c=new Claim(p,null,o);if(!c.current())return;Item item=p.getInventory().getItem(slot);if(item==null||item.getId()!=id||!Native950QuestExchange.ordinary(item))return;
        if(o.getId()==24556){if(!equipment(p)){p.sendMessage("Wear leather gloves and boots, and carry a trowel, rock pick and specimen brush.");return;}
            p.getActionManager().setAction(new Work(c,4,()->{if(!equipment(p)||p.getInventory().getItem(slot)!=item)return false;Item[] out=cleanLoot(q,p);return Native950QuestExchange.exchangeSlot(p,slot,id,out,()->q.word(p),()->c.current()&&complete(p)&&equipment(p)&&p.getInventory().getItem(slot)==item,()->p.sendMessage(out.length==0?"The find crumbles while you clean it.":"You clean the find and uncover "+Native950CacheItems.definition(out[0].getId()).name+"."));}));return;}
        int i=index(o.getId(),CASES);if(i>=0){if(id!=FINDS[i]||!q.flag(p,1<<(20+i))||shown(q,p,i)){p.sendMessage("That specimen does not belong in this display.");return;}q.advance(p,9,1<<(25+i),new Item[]{new Item(id)},NONE,()->c.current()&&p.getInventory().getItem(slot)==item);return;}

    }
    static Item[] cleanLoot(Native950QTheDigSite q,Player p){if(roll(100)<14)return NONE;int n=roll(51),id=n<3?11182:n<6?11181:n<9?11179:n<12?11180:n==12?11195:new int[]{11178,11177,11183,11176}[roll(4)];int i=index(id,FINDS);
        if(id==11195&&(unlocked(p)||Native950QuestExchange.owns(p,id))||i>=0&&id!=11178&&(shown(q,p,i)||Native950QuestExchange.owns(p,id))){int r=roll(9);id=r<2?687:r<4?1469:r<6?1203:r==6?1627:r==7?526:995;}
        return new Item[]{new Item(id,id==995?(roll(2)==0?5:17):1)};}
    static boolean acceptsItemOnNpc(NPC n,int id){return museumNpc(n)&&(id==11195||id==11177||index(id,FINDS)>=0);}
    static void talk(Player p,NPC n){Claim c=new Claim(p,n,null);if(!c.current())return;int slot=Native950QuestExchange.findOrdinary(p,11195);if(slot>=0&&!unlocked(p)){useNpc(quest(),p,n,slot,11195);return;}p.getDialogueManager().startDialogue(new Native950QuestScript(()->steps(say(n.getId(),"Use a cleaned find on me for identification. Rare finds belong in the numbered displays.")),c::current));}
    static void useNpc(Native950QTheDigSite q,Player p,NPC n,int slot,int id){if(!complete(p)||!museumNpc(n))return;Claim c=new Claim(p,n,null);if(!c.current())return;Item source=p.getInventory().getItem(slot);if(source==null||source.getId()!=id||!Native950QuestExchange.ordinary(source))return;
        if(id==11195&&!unlocked(p)){Native950FeatureState before=Native950FeatureState.stored(p),after=marked(p,2168);if(after==null)return;
            if(Native950QuestExchange.exchangeSlot(p,slot,id,NONE,()->q.word(p),()->c.current()&&complete(p)&&Native950FeatureState.stored(p)==before,()->{after.commit(p);Native950AchievementEvents.publish(p);}))p.sendMessage("The archaeologist teaches you how to enchant ruby necklaces into Dig Site pendants.");return;}
        int i=index(id,FINDS);if(i>=0){if(q.advance(p,9,1<<(20+i),NONE,NONE,()->c.current()&&p.getInventory().getItem(slot)==source))p.sendMessage("Place this specimen in display case "+NUMBERS[i]+".");return;}
        if(id==11177)Native950QuestExchange.exchangeSlot(p,slot,id,new Item[]{new Item(995,5)},()->q.word(p),c::current,()->{});
    }
    static Native950FeatureState marked(Player p,int task){try{Native950FeatureState before=Native950FeatureState.stored(p);TreeMap<Integer,Integer> map=Native950AchievementEvents.decode(before.get(Native950AchievementEvents.TAG));map.put(task<<16,1);Native950FeatureState next=before.with(Native950AchievementEvents.TAG,Native950AchievementEvents.encode(map));return Native950FarmingPlanterPurchase.saveFits(p,next,Native950AchievementEvents.TAG)?next:null;}catch(IllegalArgumentException full){return null;}}
    static boolean pair(int a,int b){return Native950QTheDigSite.pair(a,b,8018,1660);}
    static boolean combine(Player p,int sa,int a,int sb,int b){if(!pair(a,b)||enchantRefusal(p)!=null)return false;Claim c=new Claim(p,null,null);Item x=p.getInventory().getItem(sa),y=p.getInventory().getItem(sb);return Native950QuestExchange.exchange(p,new Item[]{new Item(8018),new Item(1660)},new Item[]{new Item(11194)},()->quest().word(p),()->c.current()&&unlocked(p)&&p.getInventory().getItem(sa)==x&&p.getInventory().getItem(sb)==y,()->{});}
    static boolean pendant(int id){return id>=11190&&id<=11194;}
    static boolean handlesItem(int id,String op){return pendant(id)&&("Rub".equalsIgnoreCase(op)||"Varrock Dig Site".equals(op)||"Senntisten Temple".equals(op)||"Exam Centre".equals(op));}
    static final class PendantClaim {final Player p;final Claim claim;final int slot,id;final boolean worn;final Item source;final Native950Containers container;
        PendantClaim(Player p,int slot,boolean worn,int id){this.p=p;this.slot=slot;this.worn=worn;this.id=id;claim=new Claim(p,null,null);source=worn?p.getEquipment().getItem(slot):p.getInventory().getItem(slot);container=Native950Skilling.containers(p);}
        boolean current(){return claim.current()&&unlocked(p)&&container==Native950Skilling.containers(p)&&(worn?p.getEquipment().getItem(slot):p.getInventory().getItem(slot))==source&&source!=null&&source.getId()==id&&source.getAmount()==1&&Native950QuestExchange.ordinary(source);}}
    static void item(Player p,int slot,boolean worn,int id,String op){if(!pendant(id)||slot<0||slot>=(worn?19:28)||!Native950QuestReach.ready(p))return;String refusal=enchantRefusal(p);if(refusal!=null){p.sendMessage(refusal);return;}PendantClaim c=new PendantClaim(p,slot,worn,id);if(!c.current())return;int dest="Varrock Dig Site".equals(op)?0:"Senntisten Temple".equals(op)?1:"Exam Centre".equals(op)?2:-1;if(dest>=0){teleport(c,dest);return;}
        p.getDialogueManager().startDialogue(new Native950QuestScript(()->steps(menu("Dig Site pendant",labels("Varrock Dig Site","Senntisten Temple","Exam Centre","Cancel"),steps(perform(()->teleport(c,0))),steps(perform(()->teleport(c,1))),steps(perform(()->teleport(c,2))),steps(END))),c::current));}
    static final class Arrival {final Object channel,controller;final WorldTile to,scheduled;final long generation;Arrival(Player p,WorldTile to,WorldTile scheduled){generation=p.getNative950TeleportArrivalGeneration()+1;channel=p.getRealChannel();controller=p.getControlerManager().getControler();this.to=new WorldTile(to);this.scheduled=scheduled;}}
    static boolean teleport(PendantClaim c,int dest){Player p=c.p;if(!c.current()||Native950MagicTeleports.refusal(p)!=null||Native950FarmingSandSeed.wildernessBlocked(p))return false;WorldTile to=new WorldTile(DEST[dest]);World.getRegion(to.getRegionId(),true);if(!World.isFloorFree(0,to.getX(),to.getY(),1))return false;Native950FeatureState before=Native950FeatureState.stored(p);if(dest==0&&marked(p,964)==null)return false;
        Native950Containers.EquipmentChange plan=c.container.prepareStateCheck();if(c.worn)plan.nextEquipment[c.slot]=c.id==11190?null:new Item(c.id-1);else plan.nextInventory[c.slot]=c.id==11190?null:new Item(c.id-1);
        if(!p.getControlerManager().processItemTeleport(new WorldTile(to))||!c.current()||!p.getControlerManager().canDeleteInventoryItem(c.id,1)||!c.current())return false;
        if(c.id>11190&&!p.getControlerManager().canAddInventoryItem(c.id-1,1))return false;if(!c.current()||Native950FeatureState.stored(p)!=before||Native950MagicTeleports.refusal(p)!=null)return false;
        p.stopAll();if(!c.current()||Native950FeatureState.stored(p)!=before||!World.isFloorFree(0,to.getX(),to.getY(),1)||Native950MagicTeleports.refusal(p)!=null)return false;
        if(plan.commit().moved==0)return false;p.getInventory().refresh();p.getEquipment().refresh();p.getAppearence().generateAppearenceData();WorldTile scheduled=new WorldTile(to);p.setNextWorldTile(scheduled);if(dest==0)p.getTemporaryAttributtes().put(TRIP,new Arrival(p,to,p.getNextWorldTile()));p.getControlerManager().magicTeleported(com.rs.game.player.content.Magic.ITEM_TELEPORT);
        Object pending=p.getTemporaryAttributtes().get(TRIP);if(pending instanceof Arrival&&(((Arrival)pending).controller!=p.getControlerManager().getControler()||p.getNextWorldTile()!=((Arrival)pending).scheduled))p.getTemporaryAttributtes().remove(TRIP);return true;}
    static void arrived(Player p){Object value=p.getTemporaryAttributtes().get(TRIP);if(!(value instanceof Arrival))return;Arrival a=(Arrival)value;
        if(p.getNative950TeleportArrivalGeneration()<a.generation&&p.getNextWorldTile()==a.scheduled)return;
        p.getTemporaryAttributtes().remove(TRIP);if(!p.hasNative950TeleportArrival(a.generation,a.scheduled)||!a.to.matches(p)||a.channel!=p.getRealChannel()||a.controller!=p.getControlerManager().getControler()||!unlocked(p)||p.isDead()||!p.isActive()||p.hasFinished()||p.getRealChannel()==null||!p.getRealChannel().isActive())return;
        Native950FeatureState next=marked(p,964);if(next!=null){next.commit(p);Native950AchievementEvents.publish(p);}}
    static void clear(Player p){p.getTemporaryAttributtes().remove(TRIP);}
}
