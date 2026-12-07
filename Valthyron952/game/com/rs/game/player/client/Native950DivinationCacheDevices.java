package com.rs.game.player.client;

import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.player.Player;
import java.util.*;
import static com.rs.game.player.client.Native950DndGuthixianCache.*;

/** Exact-source unstable-material transactions. The unproven retail target cursor remains separate. */
final class Native950DivinationCacheDevices {
    private static final Set<Player> BUSY=Collections.newSetFromMap(new IdentityHashMap<Player,Boolean>());
    private Native950DivinationCacheDevices() { }
    static void verify(){Native950QuestPinFile.verify("/native950/divination-cache-devices-950.properties");}
    static boolean item(Native950DndGuthixianCache gc,Player p,int slot,int id,String option) {
        if(gc==null||!Native950QuestExchange.ready(p)||BUSY.contains(p)||slot<0||slot>=28)return false;
        Item source=p.getInventory().getItem(slot);
        if(source==null||source.getId()!=id||!Native950QuestExchange.ordinary(source)||source.getAmount()<1)return false;
        boolean destroy="Destroy".equalsIgnoreCase(option), throwing=id==DEVICE&&"Throw".equalsIgnoreCase(option);
        boolean weave=(id==ENERGY||id==UNSTABLE_MEMORY)&&"Weave".equalsIgnoreCase(option);
        if(!(id==ENERGY||id==UNSTABLE_MEMORY||id==DEVICE)||!(destroy||throwing||weave))return false;
        verify();
        Visit visit=gc.visit(p);
        if(!destroy&&(visit==null||visit.player!=p||!inCache(p))){p.sendMessage("That only works inside a Guthixian Cache.");return false;}
        Object channel=p.getRealChannel(),controller=p.getControlerManager().getControler(),action=p.getActionManager().getAction(),dialogue=p.getDialogueManager().getDialogue();
        Native950FeatureState saved=Native950FeatureState.stored(p);WorldTile origin=new WorldTile(p);
        List<Integer> slots=new ArrayList<>(),ids=new ArrayList<>(),amounts=new ArrayList<>();int count=0;
        if(destroy){
            for(int i=0;i<28;i++){Item item=p.getInventory().getItem(i);if(item!=null&&(item.getId()==ENERGY||item.getId()==UNSTABLE_MEMORY||item.getId()==DEVICE)){
                if(!Native950QuestExchange.ordinary(item))return false;slots.add(i);ids.add(item.getId());amounts.add(item.getAmount());}}
        }else if(throwing){slots.add(slot);ids.add(id);amounts.add(1);}
        else {
            count=Math.min(p.getInventory().getAmountOf(UNSTABLE_MEMORY)/2,p.getInventory().getAmountOf(ENERGY)/4);
            if(count<=0){p.sendMessage("You need two unstable memories and four unstable energy to weave a device.");return false;}
            if(!take(p,slots,ids,amounts,UNSTABLE_MEMORY,count*2)||!take(p,slots,ids,amounts,ENERGY,count*4))return false;
        }
        Native950Containers containers=Native950Skilling.containers(p);if(containers==null||!containers.ownsInventory(p))return false;
        Native950Containers.EquipmentChange plan;
        try{plan=containers.prepareItemExchange(ints(slots),ints(ids),ints(amounts),weave?new Item[]{new Item(DEVICE,count)}:new Item[0]);}
        catch(IllegalArgumentException|IllegalStateException bad){return false;}
        if(plan==null||plan.result.moved==0){if(weave)p.sendMessage("You need room for the unstable memory devices.");return false;}
        BUSY.add(p);
        try{
            for(int i=0;i<ids.size();i++)if(!p.getControlerManager().canDeleteInventoryItem(ids.get(i),amounts.get(i)))return false;
            if(weave&&!p.getControlerManager().canAddInventoryItem(DEVICE,count))return false;
            if(!Native950QuestExchange.ready(p)||p.getRealChannel()!=channel||p.getControlerManager().getControler()!=controller
                ||p.getActionManager().getAction()!=action||p.getDialogueManager().getDialogue()!=dialogue||!origin.matches(p)
                ||Native950FeatureState.stored(p)!=saved||Native950Skilling.containers(p)!=containers||!containers.ownsInventory(p)
                ||p.getInventory().getItem(slot)!=source||gc.visit(p)!=visit||!destroy&&(visit==null||visit.player!=p||!inCache(p)))return false;
            if(plan.commit().moved==0)return false;
            if(destroy)p.sendMessage("The unstable energy dissipates.");
            else if(weave){Native950DivinationCacheAppearance.humanAnimation(p,21234);p.sendMessage("You weave "+count+" unstable memory device"+(count==1?"":"s")+".");}
            else {gc.devices.add(new long[]{origin.getX(),origin.getY(),gc.tick+DEVICE_TICKS});for(Native950DndGuthixianCache.Auto a:gc.autos)a.distracted=false;
                Native950DivinationCacheAppearance.humanAnimation(p,827);p.sendMessage("The device bursts, drawing the nearby automatons to it.");}
            return true;
        }finally{BUSY.remove(p);}
    }
    private static boolean take(Player p,List<Integer> slots,List<Integer> ids,List<Integer> amounts,int id,int needed){
        for(int slot=0;slot<28&&needed>0;slot++){Item i=p.getInventory().getItem(slot);if(i==null||i.getId()!=id)continue;
            if(!Native950QuestExchange.ordinary(i))return false;int n=Math.min(needed,i.getAmount());slots.add(slot);ids.add(id);amounts.add(n);needed-=n;}
        return needed==0;
    }
    private static int[] ints(List<Integer> values){int[] out=new int[values.size()];for(int i=0;i<out.length;i++)out[i]=values.get(i);return out;}
}
