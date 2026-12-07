package com.rs.game.player.client;

import com.rs.game.item.Item;
import com.rs.game.player.Bank;
import com.rs.game.player.Player;
import java.util.*;
import java.util.function.BooleanSupplier;

/** Bank backpack Retrieve contents, preserving the account-wide nexus store. */
final class Native950NexusBank {
    private Native950NexusBank() { }
    static boolean retrieve(Player p,int slot,int id,BooleanSupplier available) {
        if(!Native950RunePouches.live(p)||slot<0||slot>=28||available==null||!available.getAsBoolean()
                ||!p.getInterfaceManager().containsBankInterface())return false;
        Item item=p.getInventory().getItem(slot);
        if(!Native950Nexus.ordinary(item)||item.getId()!=id||!Native950Nexus.nexus(id))return false;
        Native950Containers c=Native950Skilling.containers(p);if(c==null)return false;
        Native950FeatureState state=Native950FeatureState.stored(p);int[] counts=Native950Nexus.decode(state.get(Native950Nexus.TAG));
        Item[][] tabs=p.getBank().bankTabs;if(tabs.length!=1)return false;
        Item[] original=tabs[0],identities=original.clone(),before=new Item[original.length];List<Item> next=new ArrayList<>(),moved=new ArrayList<>();
        for(int i=0;i<original.length;i++){before[i]=Native950ItemState.copy(original[i]);next.add(Native950ItemState.copy(original[i]));}
        for(int i=0;i<counts.length;i++)if(counts[i]>0) {
            int at=-1;for(int j=0;j<next.size();j++)if(next.get(j)!=null&&next.get(j).getId()==Native950Nexus.IDS[i]&&Native950ItemState.capture(next.get(j)).isEmpty()){at=j;break;}
            int held=at<0?0:next.get(at).getAmount(),amount=Math.min(counts[i],Integer.MAX_VALUE-held);
            if(amount==0||at<0&&next.size()>=Bank.MAX_BANK_SIZE)continue;
            Item runes=new Item(Native950Nexus.IDS[i],held+amount);if(at<0)next.add(runes);else next.set(at,runes);
            counts[i]-=amount;moved.add(new Item(Native950Nexus.IDS[i],amount));
        }
        if(moved.isEmpty()){p.sendMessage("Your nexus is empty, or your bank cannot hold its contents.");return false;}
        BooleanSupplier current=()->{
            if(!available.getAsBoolean()||!p.getInterfaceManager().containsBankInterface()||p.getBank().bankTabs!=tabs||tabs[0]!=original)return false;
            for(int i=0;i<original.length;i++)if(original[i]!=identities[i]||!Native950ItemState.same(original[i],before[i]))return false;
            return true;
        };
        Item[][] nextTabs=new Item[][]{next.toArray(new Item[0])};
        return Native950Nexus.commit(p,c.prepareStateCheck(),state,counts,new Item[0],moved.toArray(new Item[0]),current,()->p.getBank().bankTabs=nextTabs);
    }
}
