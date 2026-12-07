package com.rs.game.player.client;

import com.rs.game.item.Item;
import com.rs.game.player.Bank;
import com.rs.game.player.Equipment;
import com.rs.game.player.Player;
import java.util.*;

/** Quotes the destination and necklace together; a refused destination consumes no charges. */
final class Native950GracePorter {
    private Native950GracePorter() { }
    /** Shared quote for gathering owners that already atomically consume stone/wood spirits. */
    static final class Quote {
        final Player player;final Item necklace;final Native950ItemState state;final byte[] settings;final int charges;
        Quote(Player p,Item item){player=p;necklace=item;state=Native950ItemState.capture(item);settings=Native950GraceOfTheElves.settings(p);charges=Native950GraceOfTheElves.charges(item);}
        boolean current(){return Native950GraceOfTheElves.worn(player)==necklace&&Native950ItemState.capture(necklace).equals(state)&&Arrays.equals(settings,Native950GraceOfTheElves.settings(player))&&Native950DivinationPorter.charges(player)==0;}
        void debit(Native950Containers.EquipmentChange plan,int cost){if(cost<0||cost>charges)throw new IllegalArgumentException("Grace charge bill");plan.nextEquipment[Equipment.SLOT_AMULET]=Native950GraceOfTheElves.withCharges(necklace,charges-cost);}
        void publish(){Native950GraceOfTheElves.refresh(player);}
    }
    static Quote quote(Player p){Item item=Native950GraceOfTheElves.worn(p);return item!=null&&Native950GraceOfTheElves.charges(item)>0&&Native950GraceOfTheElves.enabled(p)&&Native950DivinationPorter.charges(p)==0?new Quote(p,item):null;}
    static Item[] bank(Player p,Item[] rewards) {
        if(p==null||rewards==null||!p.isNative950()||p.getActionManager().getAction()==null)return rewards;
        List<Item> kept=new ArrayList<>();boolean moved=false;
        for(Item reward:rewards) {
            if(reward!=null&&transfer(p,reward,false)){moved=true;continue;}
            kept.add(reward);
        }
        return moved?kept.toArray(new Item[0]):rewards;
    }
    static boolean transfer(Player p,Item reward,boolean pickup) {
        if(!Native950RunePouches.live(p)||reward==null||reward.getAmount()<1||reward.getAmount()>2000
                ||!Native950Nexus.ordinary(reward)||!Native950GraceOfTheElves.enabled(p))return false;
        Item neck=Native950GraceOfTheElves.worn(p);int charges=Native950GraceOfTheElves.charges(neck),amount=reward.getAmount();
        if(charges<amount)return false;
        String category=pickup?(Native950DivinationPorter.otherCategory(reward.getId())?"Other":null):Native950DivinationPorter.category(reward.getId());
        if(category==null)return false;
        Native950Containers c=Native950Skilling.containers(p);if(c==null)return false;
        Native950Containers.EquipmentChange plan=c.prepareStateCheck();
        if(pickup) {
            int left=amount;
            for(int i=0;i<28&&left>0;i++){Item item=plan.nextInventory[i];if(item==null||item.getId()!=reward.getId()||!Native950Nexus.ordinary(item))continue;
                int take=Math.min(left,item.getAmount());left-=take;plan.nextInventory[i]=take==item.getAmount()?null:new Item(item.getId(),item.getAmount()-take);}
            if(left!=0)return false;
        }
        Native950FeatureState before=Native950FeatureState.stored(p),after=before;
        Runnable publish=()->{};java.util.function.BooleanSupplier current=()->true;
        if("Mining".equals(category)&&Native950MetalBank.material(reward.getId())) {
            Map<Integer,Integer> next=new TreeMap<>(Native950MetalBank.balances(p));
            long total=(long)next.getOrDefault(reward.getId(),0)+amount;if(total>Integer.MAX_VALUE)return false;
            next.put(reward.getId(),(int)total);after=before.with(Native950MetalBank.TAG,Native950MetalBank.encode(next));
        } else if("Archaeology".equals(category)&&Native950Archaeology.materialSlot(reward.getId())>=0) {
            int slot=Native950Archaeology.materialSlot(reward.getId());int[] original=Native950Archaeology.materials(p),next=original.clone();
            if(Native950ArchaeologyGuild.capacityFull(p,next,slot)||(long)next[slot]+amount>Integer.MAX_VALUE)return false;
            next[slot]+=amount;current=()->Arrays.equals(original,Native950Archaeology.materials(p));publish=()->Native950Archaeology.restoreMaterials(p,next);
        } else {
            if(p.getBank()==null||p.getBank().bankTabs==null||p.getBank().bankTabs.length!=1)return false;
            Item[][] tabs=p.getBank().bankTabs;Item[] original=tabs[0],identities=original.clone(),snapshot=new Item[original.length];List<Item> next=new ArrayList<>();int at=-1;
            for(int i=0;i<original.length;i++){snapshot[i]=Native950ItemState.copy(original[i]);next.add(Native950ItemState.copy(original[i]));
                if(original[i]!=null&&original[i].getId()==reward.getId()&&Native950Nexus.ordinary(original[i]))at=i;}
            int held=at<0?0:next.get(at).getAmount();if((long)held+amount>Integer.MAX_VALUE||at<0&&next.size()>=Bank.MAX_BANK_SIZE)return false;
            Item received=new Item(reward.getId(),held+amount);if(at<0)next.add(received);else next.set(at,received);
            current=()->{if(p.getBank().bankTabs!=tabs||tabs[0]!=original)return false;
                for(int i=0;i<original.length;i++)if(original[i]!=identities[i]||!Native950ItemState.same(original[i],snapshot[i]))return false;return true;};
            Item[][] result=new Item[][]{next.toArray(new Item[0])};publish=()->p.getBank().bankTabs=result;
        }
        Native950DivinationCacheBoost.Offer boost=Native950DivinationCacheBoost.prepare(p,amount,true);
        plan.nextEquipment[Equipment.SLOT_AMULET]=Native950GraceOfTheElves.withCharges(neck,charges-boost.cost(amount));
        final java.util.function.BooleanSupplier destination=current;
        boolean result=Native950GraceOfTheElves.commit(p,plan,before,after,pickup?new Item[]{reward}:new Item[0],new Item[]{reward},
                ()->destination.getAsBoolean()&&boost.current(p,amount),publish);
        if(result)boost.complete(p,amount);return result;
    }
}
