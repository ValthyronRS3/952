package com.rs.game.player.client;

import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.game.player.client.Native950DivinationMemorial.Engram;
import com.rs.game.player.client.Native950DivinationMemorial.State;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import static com.rs.game.player.client.Native950DivinationMemorial.*;
import static com.rs.game.player.client.Native950QuestScript.*;

/** Transcript-shaped Orla hand-in: the first engram precedes the additional-engram offer.
 * Exact retail wording and the tutorial completion popup remain separate presentation work.
 * Inventory, saved echo entitlement and XP share a prepared, callback-checked receipt.
 */
final class Native950DivinationEngramHandIn {
    private static final Object BUSY=new Object();
    private Native950DivinationEngramHandIn() { }
    static boolean eligible(Player p) {
        State s=state(p);
        for(Engram e:Engram.values())if((s.tutorial==T_DONE||s.tutorial==T_CHARGE&&e==Engram.NARAGI)
            &&(s.echoes&e.bit())==0&&p.getInventory().containsItem(e.charged,1))return true;
        return false;
    }
    private static final class Offer {
        final Engram engram;final int slot;final Item item;
        Offer(Engram e,int slot,Item item){engram=e;this.slot=slot;this.item=item;}
    }
    private static final class Receipt {
        final NPC npc;final WorldTile npcTile,origin;final int npcId;
        final Object channel,controller,action,central;final long expiry;
        final List<Offer> offers=new ArrayList<>();
        State expected;byte[] bytes,saved;Item[] inventory;int[] ids,amounts;Native950ItemState[] states;
        double xp;int completed;
        Receipt(Player p,NPC npc){
            this.npc=npc;npcId=npc.getId();npcTile=new WorldTile(npc);origin=new WorldTile(p);
            channel=p.getRealChannel();controller=p.getControlerManager().getControler();action=p.getActionManager().getAction();
            central=Native950InventionScreens.central(p);expiry=Native950Abilities.clock(p)+300;
            capture(p);
            for(Engram e:Engram.values())if((expected.tutorial==T_DONE||expected.tutorial==T_CHARGE&&e==Engram.NARAGI)
                &&(expected.echoes&e.bit())==0){int slot=Native950QuestExchange.findOrdinary(p,e.charged);
                if(slot>=0&&p.getInventory().getItem(slot).getAmount()==1)offers.add(new Offer(e,slot,p.getInventory().getItem(slot)));}
        }
        void capture(Player p){
            expected=state(p);bytes=expected.encode();saved=Native950FeatureState.stored(p).get(TAG);xp=p.getSkills().getXp(Skills.DIVINATION);
            inventory=p.getInventory().items.getItems().clone();ids=new int[28];amounts=new int[28];states=new Native950ItemState[28];
            for(int i=0;i<28;i++)if(inventory[i]!=null){ids[i]=inventory[i].getId();amounts[i]=inventory[i].getAmount();if(Native950ItemState.supported(inventory[i]))states[i]=Native950ItemState.capture(inventory[i]);}
        }
        boolean current(Player p){
            if(!Native950QuestExchange.ready(p)||p.hasWalkSteps()||!origin.matches(p)||channel!=p.getRealChannel()
                ||controller!=p.getControlerManager().getControler()||action!=p.getActionManager().getAction()
                ||central!=Native950InventionScreens.central(p)||Native950Abilities.clock(p)>=expiry
                ||npc.getId()!=npcId||npcId!=ORLA||!npcTile.matches(npc)||!Native950Divination.npcReach(p,npc)
                ||expected!=state(p)||!Arrays.equals(bytes,expected.encode())||!Arrays.equals(saved,Native950FeatureState.stored(p).get(TAG))
                ||xp!=p.getSkills().getXp(Skills.DIVINATION))return false;
            for(int i=0;i<28;i++){Item item=p.getInventory().getItem(i);if(item!=inventory[i]||item!=null&&(item.getId()!=ids[i]
                ||item.getAmount()!=amounts[i]||states[i]==null||!Native950ItemState.supported(item)||!states[i].equals(Native950ItemState.capture(item))))return false;}
            return true;
        }
    }
    static boolean open(Player p,NPC npc){
        if(p==null||npc==null||p.getTemporaryAttributtes().containsKey(BUSY)||!Native950QuestExchange.ready(p)||!Native950Divination.npcReach(p,npc))return false;
        byte[] saved=Native950FeatureState.stored(p).get(TAG);if(saved!=null&&!validSaved(saved))return false;
        Receipt receipt=new Receipt(p,npc);if(receipt.offers.isEmpty()||!validSaved(receipt.bytes)||!receipt.current(p))return false;
        p.getDialogueManager().startDialogue(new Native950QuestScript(()->steps(
            me("I've filled this engram with energy and memory strands. Will you examine it?"),
            say(ORLA,"This is perfect! The engram is brimming with energy from the past."),
            act(()->commit(p,receipt,1)?steps(say(ORLA,"I'll place its echo in the pool so you can harness its power."),
                act(()->additional(p,receipt))):steps(END))),()->receipt.current(p)));
        return true;
    }
    private static List<Step> additional(Player p,Receipt r){
        if(r.completed==r.offers.size())return steps(END);
        return steps(me("That wasn't the only charged engram I have."),
            say(ORLA,"You've been busy! I'll take the remaining engrams and add their echoes to the pool."),
            act(()->{commit(p,r,r.offers.size()-r.completed);return steps(END);}));
    }
    private static boolean commit(Player p,Receipt r,int count){
        if(count<1||r.completed+count>r.offers.size()||p.getTemporaryAttributtes().containsKey(BUSY)||!r.current(p))return false;
        Native950Containers containers=Native950Skilling.containers(p);if(containers==null||!containers.ownsInventory(p))return false;
        State next;try{next=State.decode(r.bytes);}catch(java.io.IOException bad){return false;}
        int[] slots=new int[count],ids=new int[count],amounts=new int[count];
        for(int i=0;i<count;i++){
            Offer offer=r.offers.get(r.completed+i);Engram e=offer.engram;
            if(p.getInventory().getItem(offer.slot)!=offer.item||!Native950QuestExchange.ordinary(offer.item)
                ||offer.item.getId()!=e.charged||offer.item.getAmount()!=1||(next.echoes&e.bit())!=0)return false;
            slots[i]=offer.slot;ids[i]=e.charged;amounts[i]=1;next.echoes|=e.bit();
            if((next.unlocked&e.bit())==0){next.unlocked|=e.bit();next.lockWeek=-1;}
            if(next.tutorial==T_CHARGE&&e==Engram.NARAGI)next.tutorial=T_PLINTH;
        }
        Native950FeatureState before=Native950FeatureState.stored(p),after;
        try{after=before.with(TAG,next.encode());if(!Native950FarmingPlanterPurchase.saveFits(p,after,TAG))return false;}
        catch(IllegalArgumentException full){return false;}
        Native950Containers.EquipmentChange plan;
        try{plan=containers.prepareItemExchange(slots,ids,amounts,new Item[0]);}catch(IllegalArgumentException|IllegalStateException bad){return false;}
        if(plan==null||plan.result.moved==0)return false;
        Object dialogue=p.getDialogueManager().getDialogue();p.getTemporaryAttributtes().put(BUSY,Boolean.TRUE);
        try{
            for(int id:ids)if(!p.getControlerManager().canDeleteInventoryItem(id,1))return false;
            if(!r.current(p)||dialogue!=p.getDialogueManager().getDialogue()||Native950FeatureState.stored(p)!=before
                ||Native950Skilling.containers(p)!=containers||!containers.ownsInventory(p)||!Native950FarmingPlanterPurchase.saveFits(p,after,TAG))return false;
            if(plan.commit().moved==0)return false;
            after.commit(p);save(p,next);
            // No controller callback follows the item/state commit. Preserve per-engram base-level XP scaling.
            for(int i=0;i<count;i++)p.getSkills().addXp(Skills.DIVINATION,engramXp(p.getSkills().getLevelForXp(Skills.DIVINATION)));
            r.completed+=count;r.capture(p);sendVars(p);
            return true;
        }finally{p.getTemporaryAttributtes().remove(BUSY);}
    }
}
