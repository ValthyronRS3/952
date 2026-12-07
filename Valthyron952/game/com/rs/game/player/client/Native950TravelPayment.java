package com.rs.game.player.client;

import com.rs.game.item.Item;
import com.rs.game.player.Player;
import java.util.function.BooleanSupplier;

/** Pouch-first travel payment, committed only after controller callbacks and context revalidation. */
final class Native950TravelPayment {
    private Native950TravelPayment(){}
    static boolean pay(Player player,int cost,BooleanSupplier current){return pay(player,cost,current,tx->true);}
    static boolean pay(Player player,int cost,BooleanSupplier current,java.util.function.Predicate<Native950Leprechaun.Tx> extraRemoval){
        final long pouch=player.getMoneyPouchValue();if(pouch<0||cost<0||!current.getAsBoolean())return false; // COINS64: long pouch
        final int pouchPaid=(int)Math.min(pouch,cost);
        if(pouchPaid>0&&!player.getControlerManager().processMoneyPouch())return false;
        if(!current.getAsBoolean()||player.getMoneyPouchValue()!=pouch)return false;
        Native950Leprechaun.Tx tx=new Native950Leprechaun.Tx(player,()->current.getAsBoolean()&&player.getMoneyPouchValue()==pouch);
        int remaining=cost-pouchPaid;
        for(int slot=0;slot<28&&remaining>0;slot++){
            Item i=player.getInventory().getItem(slot);if(i==null||i.getId()!=995)continue;
            int amount=Math.min(remaining,i.getAmount());if(amount<=0||!tx.remove(slot,amount))return false;remaining-=amount;
        }
        if(remaining!=0||!extraRemoval.test(tx)||!tx.commit(null,false))return false;
        player.setMoneyPouchValue(pouch-pouchPaid);return true;
    }
}