package com.rs.game.player.client;

import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.player.Bank;
import com.rs.game.player.Player;
import java.util.*;
import java.util.function.BooleanSupplier;

/** Bank backpack operation 9 (item param 1265): retrieve stored runes directly into the bank. */
final class Native950RunePouchBank {
    private static final Object BUSY=new Object();
    private Native950RunePouchBank() { }
    static boolean retrieve(Player p,int slot,BooleanSupplier available){
        if(!Native950RunePouches.live(p)||slot<0||slot>=28||available==null||!available.getAsBoolean()||!p.getInterfaceManager().containsBankInterface()||p.getTemporaryAttributtes().containsKey(BUSY))return false;
        Item pouch=p.getInventory().getItem(slot);if(pouch==null||!Native950RunePouches.filled(pouch.getId())||!Native950ItemState.supported(pouch))return false;
        Native950Containers c=Native950Skilling.containers(p);if(c==null)return false;
        Native950RunePouches.verify();p.getTemporaryAttributtes().put(BUSY,Boolean.TRUE);
        try{
            Native950Containers.EquipmentChange plan=c.prepareStateCheck();Item[][] tabs=p.getBank().bankTabs;if(tabs.length!=1)return false;
            Item[] original=tabs[0],identities=original.clone();List<Item> before=new ArrayList<>(),next=new ArrayList<>();
            for(Item item:original){Item copy=Native950ItemState.copy(item);before.add(copy);next.add(Native950ItemState.copy(item));}
            Native950RunePouches.Data data=Native950RunePouches.data(pouch);List<Item> moved=new ArrayList<>();
            for(int i=0;i<data.size();i++)if(data.amount(i)>0){int index=-1;for(int j=0;j<next.size();j++)if(next.get(j)!=null&&next.get(j).getId()==data.id(i)&&Native950ItemState.capture(next.get(j)).isEmpty()){index=j;break;}
                int held=index<0?0:next.get(index).getAmount(),amount=Math.min(data.amount(i),Integer.MAX_VALUE-held);
                if(amount==0||index<0&&next.size()>=Bank.MAX_BANK_SIZE)continue;
                Item rune=new Item(data.id(i),held+amount);if(index<0)next.add(rune);else next.set(index,rune);
                moved.add(new Item(data.id(i),amount));data=data.with(i,data.id(i),data.amount(i)-amount);
            }
            if(moved.isEmpty()){p.sendMessage("Your bank cannot hold any more of those runes.");return false;}
            plan.nextInventory[slot]=Native950RunePouches.with(pouch,data);Object channel=p.getRealChannel(),controller=p.getControlerManager().getControler();WorldTile at=new WorldTile(p);
            for(Item item:moved)if(!p.getControlerManager().canAddInventoryItem(item.getId(),item.getAmount()))return false;
            if(!Native950RunePouches.live(p)||!available.getAsBoolean()||!p.getInterfaceManager().containsBankInterface()||p.getRealChannel()!=channel||p.getControlerManager().getControler()!=controller||!at.matches(p)||p.getNextWorldTile()!=null||Native950Skilling.containers(p)!=c||p.getBank().bankTabs!=tabs||tabs[0]!=original||original.length!=before.size())return false;
            for(int i=0;i<original.length;i++)if(original[i]!=identities[i]||!Native950ItemState.same(original[i],before.get(i)))return false;
            if(plan.commit().moved==0)return false;
            p.getBank().bankTabs=new Item[][]{next.toArray(new Item[0])};return true;
        }finally{p.getTemporaryAttributtes().remove(BUSY);}
    }
}
