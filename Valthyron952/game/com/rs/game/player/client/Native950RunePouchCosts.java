package com.rs.game.player.client;

import com.rs.game.item.Item;
import com.rs.game.player.Player;
import com.rs.game.player.Equipment;
import java.util.*;

/** One transaction pays stored runes and loose ingredients and creates all outputs.
 * Wiki Small rune pouch: large pouches precede small pouches, then loose inventory runes. */
final class Native950RunePouchCosts {
    private Native950RunePouchCosts() { }
    static boolean uses(Player p,Item[] consumed){
        if(p==null||consumed==null)return false;
        for(Item item:consumed)if(item!=null&&Native950RunePouches.stored(p,item.getId())>0)return true;
        return false;
    }
    static Native950Containers.EquipmentChange plan(Player p,Item[] consumed,Item[] produced){
        Native950Containers c=Native950Skilling.containers(p);if(c==null||consumed==null||produced==null)return null;
        Native950Containers.EquipmentChange plan=c.prepareStateCheck();Map<Integer,Long> needs=new LinkedHashMap<>();
        for(Item item:consumed){if(item==null||item.getAmount()<1||!Native950ItemState.capture(item).isEmpty())return null;needs.put(item.getId(),needs.getOrDefault(item.getId(),0L)+item.getAmount());}
        for(Map.Entry<Integer,Long> need:needs.entrySet()){
            int id=need.getKey();long left=need.getValue();
            if(Native950RunePouches.rune(id)){
                // Equipped large/grasping first, then carried large/grasping, then small.
                Item worn=plan.nextEquipment[Equipment.SLOT_ARROWS];
                if(Native950RunePouches.usable(p,worn)&&Native950RunePouches.row(worn.getId())[2]>=3){long n=take(plan.nextEquipment,Equipment.SLOT_ARROWS,id,left);left-=n;}
                for(int group=0;group<2&&left>0;group++)for(int slot=0;slot<28&&left>0;slot++){
                    Item item=plan.nextInventory[slot];if(!Native950RunePouches.usable(p,item))continue;
                    if((Native950RunePouches.row(item.getId())[2]==2)!=(group==1))continue;
                    left-=take(plan.nextInventory,slot,id,left);
                }
            }
            for(int slot=0;slot<28&&left>0;slot++){
                Item item=plan.nextInventory[slot];if(item==null||item.getId()!=id||!Native950ItemState.capture(item).isEmpty())continue;
                int amount=(int)Math.min(left,item.getAmount());plan.nextInventory[slot]=amount==item.getAmount()?null:new Item(id,item.getAmount()-amount);left-=amount;
            }
            if(left>0)return null;
        }
        for(Item item:produced){
            if(item==null||item.getAmount()<1)return null;Native950ItemCatalog.Entry type=Native950Skilling.itemType(p,item.getId());if(type==null)return null;
            if(type.stackable||item.getAmount()==1){if(!c.addPlannedOutput(plan,item))return null;}
            else {if(item.getAmount()>28||!Native950ItemState.capture(item).isEmpty())return null;for(int i=0;i<item.getAmount();i++)if(!c.addPlannedOutput(plan,new Item(item.getId())))return null;}
        }
        Item worn=plan.nextEquipment[Equipment.SLOT_ARROWS];
        if(worn!=null&&Native950RunePouches.pouch(worn.getId())&&!Native950RunePouches.filled(worn.getId())&&c.addPlannedOutput(plan,worn))plan.nextEquipment[Equipment.SLOT_ARROWS]=null;
        return plan;
    }
    private static int take(Item[] items,int slot,int id,long wanted){
        Item item=items[slot];Native950RunePouches.Data data=Native950RunePouches.data(item);int index=data.slot(id);if(index<0)return 0;
        int amount=(int)Math.min(wanted,data.amount(index));items[slot]=Native950RunePouches.with(item,data.with(index,id,data.amount(index)-amount));return amount;
    }
    static boolean canExchange(Player p,Item[] consumed,Item[] produced){return plan(p,consumed,produced)!=null;}
    static boolean exchange(Player p,Item[] consumed,Item[] produced){
        Native950Containers.EquipmentChange plan=plan(p,consumed,produced);if(plan==null||!Native950RunePouches.commit(p,plan,consumed,produced))return false;
        warn(p,plan.beforeInventory,plan.nextInventory);warn(p,plan.beforeEquipment,plan.nextEquipment);return true;
    }
    private static void warn(Player p,Item[] before,Item[] after){
        for(int slot=0;slot<before.length;slot++){
            Item old=before[slot];if(old==null||!Native950RunePouches.filled(old.getId()))continue;
            Native950RunePouches.Data data=Native950RunePouches.data(old);Item next=after[slot];Native950RunePouches.Data remaining=next==null?null:Native950RunePouches.data(next);
            for(int i=0;i<data.size();i++)if(data.amount(i)>=500){int index=remaining==null?-1:remaining.slot(data.id(i));int amount=index<0?0:remaining.amount(index);if(amount<500)p.sendMessage("You have fewer than 500 "+Native950Production.name(data.id(i))+"s in your rune pouch.");}
        }
    }
}
