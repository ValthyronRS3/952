package com.rs.game.player.client;

import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.player.Player;
import com.rs.game.player.client.Native950DivinationMemorial.Engram;
import com.rs.game.player.client.Native950DivinationMemorial.State;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import static com.rs.game.player.client.Native950QuestScript.*;

/** Memorial's documented Check dialogue, with a receipt for the actual selected uncharged engram. */
final class Native950DivinationEngramCharge {
    private static final Object BUSY = new Object();
    private Native950DivinationEngramCharge() { }

    private static final class Quote {
        final int slot, energy, strands; final Engram engram; final Item original; final State state;
        final byte[] stateBytes, saved; final WorldTile origin; final Object channel, controller, action, central;
        final long expiry;
        Quote(Player p, int slot, Engram e) {
            this.slot=slot; engram=e; original=p.getInventory().getItem(slot); state=Native950DivinationMemorial.state(p);
            stateBytes=state.encode(); saved=Native950FeatureState.stored(p).get(Native950DivinationMemorial.TAG);
            energy=e.energyCost(state.prestige); strands=e.strandCost(state.prestige); origin=new WorldTile(p);
            channel=p.getRealChannel(); controller=p.getControlerManager().getControler(); action=p.getActionManager().getAction();
            central=Native950InventionScreens.central(p); expiry=Native950Abilities.clock(p)+300;
        }
        boolean current(Player p) {
            return Native950QuestExchange.ready(p)&&!p.hasWalkSteps()&&origin.matches(p)&&p.getRealChannel()==channel
                &&p.getControlerManager().getControler()==controller&&p.getActionManager().getAction()==action
                &&Native950InventionScreens.central(p)==central&&Native950Abilities.clock(p)<expiry
                &&p.getInventory().getItem(slot)==original&&original!=null&&original.getId()==engram.item&&original.getAmount()==1
                &&Native950QuestExchange.ordinary(original)&&Native950DivinationMemorial.state(p)==state
                &&Arrays.equals(stateBytes,state.encode())&&Arrays.equals(saved,Native950FeatureState.stored(p).get(Native950DivinationMemorial.TAG));
        }
    }
    private static Quote quote(Player p,int slot,Engram e) {
        if(p==null||e==null||!Native950QuestExchange.ready(p)||p.getTemporaryAttributtes().containsKey(BUSY)||slot<0||slot>=28)return null;
        Item item=p.getInventory().getItem(slot);
        if(item==null||item.getId()!=e.item||item.getAmount()!=1||!Native950QuestExchange.ordinary(item))return null;
        byte[] saved=Native950FeatureState.stored(p).get(Native950DivinationMemorial.TAG);
        if(saved!=null&&!Native950DivinationMemorial.validSaved(saved))return null;
        Quote q=new Quote(p,slot,e);
        return Native950DivinationMemorial.validSaved(q.stateBytes)&&q.current(p)?q:null;
    }
    static boolean check(Player p,int slot,Engram e) {
        Quote q=quote(p,slot,e); if(q==null)return false;
        String cost="This engram needs "+String.format(Locale.ROOT,"%,d",q.strands)+" memory strands and "
            +String.format(Locale.ROOT,"%,d",q.energy)+" "+e.energyName.toLowerCase(Locale.ROOT)+" energy to charge.";
        if(!affordable(p,q)){p.sendMessage(cost);return true;}
        // The article explicitly describes a dialogue. Do not replace it with an inferred selector window.
        p.getDialogueManager().startDialogue(new Native950QuestScript(
            ()->steps(box(cost),menu("Charge the "+e.name+" engram?",labels("Yes.","No."),steps(perform(()->commit(p,q))),steps(END))),
            ()->q.current(p)));
        return true;
    }
    static boolean charge(Player p,int slot,Engram e) { Quote q=quote(p,slot,e); return q!=null&&commit(p,q); }
    private static boolean affordable(Player p,Quote q) {
        return (long)q.state.pouch+p.getInventory().getAmountOf(Native950DivinationMemorial.STRAND)>=q.strands
            &&Native950QuestExchange.ordinaryHeld(p,q.engram.energy,q.energy);
    }
    private static boolean commit(Player p,Quote q) {
        if(p.getTemporaryAttributtes().containsKey(BUSY)||!q.current(p)||!affordable(p,q))return false;
        Native950Containers c=Native950Skilling.containers(p);if(c==null||!c.ownsInventory(p))return false;
        State next;try{next=State.decode(q.stateBytes);}catch(java.io.IOException bad){return false;}
        int fromPouch=Math.min(next.pouch,q.strands),fromPack=q.strands-fromPouch;next.pouch-=fromPouch;
        if(fromPack>0&&!Native950QuestExchange.ordinaryHeld(p,Native950DivinationMemorial.STRAND,fromPack))return false;
        Native950FeatureState before=Native950FeatureState.stored(p),after;
        try{after=before.with(Native950DivinationMemorial.TAG,next.encode());if(!Native950FarmingPlanterPurchase.saveFits(p,after,Native950DivinationMemorial.TAG))return false;}
        catch(IllegalArgumentException full){return false;}
        List<Integer> slots=new ArrayList<>(),ids=new ArrayList<>(),amounts=new ArrayList<>();
        slots.add(q.slot);ids.add(q.engram.item);amounts.add(1);
        if(!take(p,slots,ids,amounts,q.engram.energy,q.energy)||!take(p,slots,ids,amounts,Native950DivinationMemorial.STRAND,fromPack))return false;
        Native950Containers.EquipmentChange plan;
        try{plan=c.prepareItemExchange(ints(slots),ints(ids),ints(amounts),new Item[]{new Item(q.engram.charged)});}
        catch(IllegalArgumentException|IllegalStateException bad){return false;}
        if(plan==null||plan.result.moved==0)return false;
        Object dialogue=p.getDialogueManager().getDialogue();p.getTemporaryAttributtes().put(BUSY,Boolean.TRUE);
        try{
            for(int i=0;i<ids.size();i++)if(!p.getControlerManager().canDeleteInventoryItem(ids.get(i),amounts.get(i)))return false;
            if(!p.getControlerManager().canAddInventoryItem(q.engram.charged,1))return false;
            if(!q.current(p)||p.getDialogueManager().getDialogue()!=dialogue||Native950Skilling.containers(p)!=c||!c.ownsInventory(p)
                ||Native950FeatureState.stored(p)!=before||!Native950FarmingPlanterPurchase.saveFits(p,after,Native950DivinationMemorial.TAG))return false;
            if(plan.commit().moved==0)return false;
            // No external callback remains between the prepared inventory and saved-currency commits.
            after.commit(p);Native950DivinationMemorial.save(p,next);
            p.sendMessage("You charge the "+q.engram.name+" engram.");return true;
        }finally{p.getTemporaryAttributtes().remove(BUSY);}
    }
    private static boolean take(Player p,List<Integer> slots,List<Integer> ids,List<Integer> amounts,int id,int needed) {
        for(int slot=0;slot<28&&needed>0;slot++){Item item=p.getInventory().getItem(slot);if(item==null||item.getId()!=id)continue;
            if(!Native950QuestExchange.ordinary(item))return false;int amount=Math.min(needed,item.getAmount());
            slots.add(slot);ids.add(id);amounts.add(amount);needed-=amount;}
        return needed==0;
    }
    private static int[] ints(List<Integer> values){int[] out=new int[values.size()];for(int i=0;i<out.length;i++)out[i]=values.get(i);return out;}
}
