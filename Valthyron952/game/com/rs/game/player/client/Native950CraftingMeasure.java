package com.rs.game.player.client;

import com.rs.cache.loaders.ItemDefinitions;
import com.rs.game.item.Item;
import com.rs.game.item.floor.FloorItem;
import com.rs.game.player.Player;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/** Artificer's measures share eight 100-gem compartments; noted inputs become ordinary uncut gems. */
public final class Native950CraftingMeasure {
    private Native950CraftingMeasure() { }
    static final class Anchor {
        final Player p;final int slot;final boolean worn;final Item item;final Object controller;final io.netty.channel.Channel owner;
        Anchor(Player p,int slot,boolean worn){this.p=p;this.slot=slot;this.worn=worn;item=selected(p,slot,worn);controller=p.getControlerManager().getControler();owner=p.getRealChannel();}
        boolean current(){return Native950CraftingPerks.live(p)&&owner==p.getRealChannel()&&controller==p.getControlerManager().getControler()&&item!=null&&item.getId()==Native950CraftingPerks.MEASURE&&selected(p,slot,worn)==item;}
    }
    static Item selected(Player p,int slot,boolean worn){return p==null||slot<0||slot>=(worn?15:28)?null:worn?p.getEquipment().getItem(slot):p.getInventory().getItem(slot);}
    static int gem(int id){for(int i=0;i<Native950CraftingPerks.GEMS.length;i++){int base=Native950CraftingPerks.GEMS[i];if(id==base||id==base+1)return i;}return -1;}
    static String inventoryOption(int uiOption){return uiOption==2?"Fill":uiOption==3?"Withdraw":uiOption==7?"Empty":null;}
    public static boolean handles(int id,String option){return id==Native950CraftingPerks.MEASURE&&("Fill".equalsIgnoreCase(option)||"Withdraw".equalsIgnoreCase(option)||"Empty".equalsIgnoreCase(option));}
    public static boolean hasStored(Player p){Native950CraftingPerks.State s=Native950CraftingPerks.state(p);if(!s.valid)return true;for(int n:s.gems)if(n>0)return true;return false;}
    public static void item(Player p,int slot,boolean worn,String option,Native950ProductionMenu menu){
        Native950CraftingPerks.verify();Anchor a=new Anchor(p,slot,worn);if(!a.current())return;
        if("Fill".equalsIgnoreCase(option)){fill(a);return;}
        if("Empty".equalsIgnoreCase(option)){withdraw(a,-1);return;}
        Native950CraftingPerks.State s=Native950CraftingPerks.state(p);if(!s.valid)return;
        List<Native950ProductionMenu.Choice> rows=new ArrayList<>();int single=-1;
        for(int i=0;i<8;i++)if(s.gems[i]>0){final int g=i;single=i;rows.add(new Native950ProductionMenu.Choice("Withdraw "+Native950Production.name(Native950CraftingPerks.GEMS[i])+" ("+s.gems[i]+")",()->withdraw(a,g)));}
        if(rows.isEmpty()){p.sendMessage("Your artificer's measure is empty.");return;}
        if(rows.size()==1)withdraw(a,single);else menu.openChoices("Withdraw options",rows);
    }
    static int fill(Anchor a){
        if(!a.current())return 0;Player p=a.p;Native950CraftingPerks.State s=Native950CraftingPerks.state(p);if(!s.valid)return 0;
        byte[] before=Native950FeatureState.stored(p).get(Native950CraftingPerks.TAG);
        List<Integer> slots=new ArrayList<>(),ids=new ArrayList<>(),amounts=new ArrayList<>();int moved=0;
        for(int slot=0;slot<28;slot++){
            Item item=p.getInventory().getItem(slot);if(item==null||!Native950ItemState.capture(item).isEmpty())continue;int g=gem(item.getId());if(g<0)continue;
            int take=Math.min(item.getAmount(),100-s.gems[g]);if(take<=0)continue;
            slots.add(slot);ids.add(item.getId());amounts.add(take);s.gems[g]+=take;moved+=take;
        }
        if(moved==0){p.sendMessage("You have no gems that fit in your artificer's measure.");return 0;}
        byte[] after=s.encode();Native950FeatureState.stored(p).with(Native950CraftingPerks.TAG,after);
        Native950Containers.EquipmentChange change=Native950Skilling.containers(p).prepareItemExchange(ints(slots),ints(ids),ints(amounts),new Item[0]);
        for(int i=0;i<ids.size();i++)if(!p.getControlerManager().canDeleteInventoryItem(ids.get(i),amounts.get(i)))return 0;
        if(!a.current()||!Arrays.equals(before,Native950FeatureState.stored(p).get(Native950CraftingPerks.TAG))||change.commit().moved==0)return 0;
        Native950FeatureState.put(p,Native950CraftingPerks.TAG,after);p.sendFilteredMessage("You add "+moved+" gems to your artificer's measure.");return moved;
    }
    private static int[] ints(List<Integer> rows){int[] r=new int[rows.size()];for(int i=0;i<r.length;i++)r[i]=rows.get(i);return r;}
    static int withdraw(Anchor a,int only){
        if(!a.current())return 0;Player p=a.p;Native950CraftingPerks.State s=Native950CraftingPerks.state(p);if(!s.valid)return 0;
        byte[] before=Native950FeatureState.stored(p).get(Native950CraftingPerks.TAG);int free=p.getInventory().getFreeSlots();List<Item> output=new ArrayList<>();
        for(int i=0;i<8&&free>0;i++)if(only<0||only==i){int count=Math.min(free,s.gems[i]);s.gems[i]-=count;free-=count;for(int n=0;n<count;n++)output.add(new Item(Native950CraftingPerks.GEMS[i]));}
        if(output.isEmpty()){p.sendMessage("You have no gems to withdraw, or no room in your backpack.");return 0;}
        byte[] after=s.encode();Native950FeatureState.stored(p).with(Native950CraftingPerks.TAG,after);
        Native950Containers.EquipmentChange change=Native950Skilling.containers(p).prepareItemExchange(new int[0],new int[0],new int[0],output.toArray(new Item[0]));
        for(Item item:output)if(!p.getControlerManager().canAddInventoryItem(item.getId(),item.getAmount()))return 0;
        if(!a.current()||!Arrays.equals(before,Native950FeatureState.stored(p).get(Native950CraftingPerks.TAG))||change.commit().moved==0)return 0;
        Native950FeatureState.put(p,Native950CraftingPerks.TAG,after);p.sendMessage(output.size()==1?"You empty one gem into your inventory.":"You empty "+output.size()+" gems into your inventory.");return output.size();
    }
    /** Ordinary pickup legality, ownership and controller admission have already been checked by GroundPickup. */
    static Native950Containers.Result pickup(Player p,Native950Containers c,FloorItem item){
        int g=item==null?-1:gem(item.getId());
        if(g<0||item.getId()!=Native950CraftingPerks.GEMS[g]||!Native950ItemState.capture(item).isEmpty())return null;
        boolean held=Native950CraftingPerks.measure(p)||p.getInventory().containsItem(Native950CraftingPerks.MEASURE,1);if(!held)return null;
        Native950CraftingPerks.State s=Native950CraftingPerks.state(p);if(!s.valid)return Native950Containers.Result.STALE;
        if(!Native950CraftingPerks.live(p))return Native950Containers.Result.STALE;Native950CraftingPerks.verify();
        if(item.getAmount()>100-s.gems[g])return null;
        s.gems[g]+=item.getAmount();byte[] after=s.encode();Native950FeatureState.stored(p).with(Native950CraftingPerks.TAG,after);
        Native950FeatureState.put(p,Native950CraftingPerks.TAG,after);p.sendFilteredMessage("You add the gem to your artificer's measure."+(s.gems[g]==100?" It can hold no more: "+Native950Production.name(item.getId()):""));
        return Native950Containers.Result.consumed(item.getAmount());
    }
    /** Bank-menu action; each successfully admitted compartment is committed before advancing. */
    public static int emptyBank(Player p){
        if(!Native950CraftingPerks.live(p))return 0;Native950CraftingPerks.verify();Native950CraftingPerks.State s=Native950CraftingPerks.state(p);if(!s.valid)return 0;int total=0;
        for(int i=0;i<8;i++)if(s.gems[i]>0){int n=s.gems[i];s.gems[i]=0;byte[] after=s.encode();Native950FeatureState.stored(p).with(Native950CraftingPerks.TAG,after);
            if(Native950Skilling.containers(p).receiveBankItem(new Item(Native950CraftingPerks.GEMS[i],n)).moved>0){Native950FeatureState.put(p,Native950CraftingPerks.TAG,after);total+=n;}else s.gems[i]=n;
        }
        p.sendMessage("Emptied "+total+" gems into your bank.");return total;
    }
}