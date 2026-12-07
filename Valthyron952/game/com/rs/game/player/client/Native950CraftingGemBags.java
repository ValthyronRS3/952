package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.ItemDefinitions;
import com.rs.game.item.Item;
import com.rs.game.item.floor.FloorItem;
import com.rs.game.player.Player;
import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/** Persistent native gem bags: regular100total, upgraded100each; separate from artificer storage. */
public final class Native950CraftingGemBags {
    public static final int TAG=191, REGULAR=18338, UPGRADED=31455;
    private static Object verified;
    private Native950CraftingGemBags() { }
    static final class State {
        boolean valid=true;final int[] regular=new int[4],upgraded=new int[8];
        int[] contents(int id){return id==REGULAR?regular:upgraded;}
        byte[] encode(){ByteBuffer b=ByteBuffer.allocate(25).put((byte)1);for(int n:regular)b.putShort((short)n);for(int n:upgraded)b.putShort((short)n);return b.array();}
    }
    static State decode(byte[] data){State s=new State();if(data==null)return s;if(data.length!=25||data[0]!=1){s.valid=false;return s;}ByteBuffer b=ByteBuffer.wrap(data);b.get();int total=0;for(int i=0;i<4;i++){s.regular[i]=b.getShort()&65535;total+=s.regular[i];}for(int i=0;i<8;i++){s.upgraded[i]=b.getShort()&65535;if(s.upgraded[i]>100)s.valid=false;}if(total>100)s.valid=false;return s;}
    public static boolean validSaved(byte[] data){return data!=null&&decode(data).valid;}
    static State state(Player p){return decode(Native950FeatureState.stored(p).get(TAG));}
    static void save(Player p,State s){if(!s.valid)throw new IllegalStateException("Invalid gem bag custody");Native950FeatureState.put(p,TAG,s.encode());}
    public static boolean bag(int id){return id==REGULAR||id==UPGRADED;}
    static int[] gems(int id){return id==REGULAR?new int[]{1623,1621,1619,1617}:Native950CraftingPerks.GEMS;}
    static int gem(int bag,int id){int[] gems=gems(bag);for(int i=0;i<gems.length;i++)if(id==gems[i]||id==gems[i]+1)return i;return -1;}
    public static boolean hasStored(Player p,int id){State s=state(p);if(!s.valid)return true;for(int n:s.contents(id))if(n>0)return true;return false;}
    static int space(State s,int id,int gem){if(id==UPGRADED)return 100-s.upgraded[gem];int total=0;for(int n:s.regular)total+=n;return 100-total;}
    static final class Anchor {
        final Player p;final int slot,id;final Item item;final Object controller;final io.netty.channel.Channel owner;
        Anchor(Player p,int slot){this.p=p;this.slot=slot;item=slot<0||slot>=28?null:p.getInventory().getItem(slot);id=item==null?-1:item.getId();controller=p.getControlerManager().getControler();owner=p.getRealChannel();}
        boolean current(){return bag(id)&&Native950CraftingPerks.live(p)&&owner==p.getRealChannel()&&controller==p.getControlerManager().getControler()&&p.getInventory().getItem(slot)==item&&item.getId()==id;}
    }
    public static boolean handles(int id,String option){return bag(id)&&("Fill".equalsIgnoreCase(option)||"Withdraw".equalsIgnoreCase(option)||"Inspect".equalsIgnoreCase(option)||"Empty".equalsIgnoreCase(option));}
    public static void item(Player p,int slot,String option,Native950ProductionMenu menu){
        verify();Anchor a=new Anchor(p,slot);if(!a.current())return;
        if("Fill".equalsIgnoreCase(option)){fill(a,-1);return;}
        if("Empty".equalsIgnoreCase(option)){withdraw(a,-1);return;}
        State s=state(p);if(!s.valid)return;
        if("Inspect".equalsIgnoreCase(option)){StringBuilder text=new StringBuilder("Your gem bag has ");int[] gems=gems(a.id),counts=s.contents(a.id);for(int i=0;i<gems.length;i++){if(i>0)text.append(", ");text.append(counts[i]).append(" x ").append(Native950Production.name(gems[i]));}p.sendMessage(text.append('.').toString());return;}
        List<Native950ProductionMenu.Choice> rows=new ArrayList<>();int single=-1;
        for(int i=0;i<gems(a.id).length;i++)if(s.contents(a.id)[i]>0){final int g=i;single=i;rows.add(new Native950ProductionMenu.Choice("Withdraw "+Native950Production.name(gems(a.id)[i])+" ("+s.contents(a.id)[i]+")",()->withdraw(a,g)));}
        if(rows.isEmpty())p.sendMessage("Your gem bag is empty.");else if(rows.size()==1)withdraw(a,single);else menu.openChoices("Withdraw options",rows);
    }
    public static boolean pair(int a,int b){return bag(a)&&gem(a,b)>=0||bag(b)&&gem(b,a)>=0;}
    public static boolean use(Player p,int aSlot,int aId,int bSlot,int bId){
        if(!pair(aId,bId)||aSlot==bSlot)return false;verify();int bagSlot=bag(aId)?aSlot:bSlot,gemSlot=bag(aId)?bSlot:aSlot,gemId=bag(aId)?bId:aId;
        Item selected=p.getInventory().getItem(gemSlot);Anchor a=new Anchor(p,bagSlot);if(!a.current()||selected==null||selected.getId()!=gemId)return false;return fill(a,gem(a.id,gemId))>0;
    }
    static int fill(Anchor a,int only){
        if(!a.current())return 0;Player p=a.p;State s=state(p);if(!s.valid)return 0;byte[] before=Native950FeatureState.stored(p).get(TAG);List<Integer> slots=new ArrayList<>(),ids=new ArrayList<>(),amounts=new ArrayList<>();int moved=0;
        for(int slot=0;slot<28;slot++){Item item=p.getInventory().getItem(slot);if(item==null||!Native950ItemState.capture(item).isEmpty())continue;int g=gem(a.id,item.getId());if(g<0||(only>=0&&g!=only))continue;int take=Math.min(item.getAmount(),space(s,a.id,g));if(take<=0)continue;slots.add(slot);ids.add(item.getId());amounts.add(take);s.contents(a.id)[g]+=take;moved+=take;}
        if(moved==0){p.sendMessage("You have no gems that fit in your gem bag.");return 0;}
        byte[] after=s.encode();Native950FeatureState.stored(p).with(TAG,after);Native950Containers.EquipmentChange change=Native950Skilling.containers(p).prepareItemExchange(ints(slots),ints(ids),ints(amounts),new Item[0]);
        for(int i=0;i<ids.size();i++)if(!p.getControlerManager().canDeleteInventoryItem(ids.get(i),amounts.get(i)))return 0;
        if(!a.current()||!Arrays.equals(before,Native950FeatureState.stored(p).get(TAG))||change.commit().moved==0)return 0;Native950FeatureState.put(p,TAG,after);Native950DgTasks.mark(p,570,1);p.sendFilteredMessage(moved==1?"You add the gem to your bag.":"You add the gems to your bag.");return moved;
    }
    private static int[] ints(List<Integer> rows){int[] result=new int[rows.size()];for(int i=0;i<result.length;i++)result[i]=rows.get(i);return result;}
    static int withdraw(Anchor a,int only){
        if(!a.current())return 0;Player p=a.p;State s=state(p);if(!s.valid)return 0;byte[] before=Native950FeatureState.stored(p).get(TAG);int free=p.getInventory().getFreeSlots();List<Item> output=new ArrayList<>();
        for(int i=0;i<gems(a.id).length&&free>0;i++)if(only<0||only==i){int n=Math.min(free,s.contents(a.id)[i]);s.contents(a.id)[i]-=n;free-=n;for(int j=0;j<n;j++)output.add(new Item(gems(a.id)[i]));}
        if(output.isEmpty()){p.sendMessage("You have no gems to withdraw, or no room in your backpack.");return 0;}
        byte[] after=s.encode();Native950FeatureState.stored(p).with(TAG,after);Native950Containers.EquipmentChange change=Native950Skilling.containers(p).prepareItemExchange(new int[0],new int[0],new int[0],output.toArray(new Item[0]));
        for(Item item:output)if(!p.getControlerManager().canAddInventoryItem(item.getId(),1))return 0;
        if(!a.current()||!Arrays.equals(before,Native950FeatureState.stored(p).get(TAG))||change.commit().moved==0)return 0;Native950FeatureState.put(p,TAG,after);p.sendMessage("You withdraw "+output.size()+" gems from your bag.");return output.size();
    }
    public static int emptyBank(Player p,int id){
        if(!bag(id)||!Native950CraftingPerks.live(p)||!p.getInventory().containsItem(id,1))return 0;verify();State s=state(p);if(!s.valid)return 0;int total=0;
        for(int i=0;i<gems(id).length;i++)if(s.contents(id)[i]>0){int n=s.contents(id)[i];s.contents(id)[i]=0;byte[] after=s.encode();Native950FeatureState.stored(p).with(TAG,after);if(Native950Skilling.containers(p).receiveBankItem(new Item(gems(id)[i],n)).moved>0){Native950FeatureState.put(p,TAG,after);total+=n;}else s.contents(id)[i]=n;}
        p.sendMessage("You empty "+total+" gems from your bag into the bank.");return total;
    }
    static Native950Containers.Result pickup(Player p,FloorItem item){
        int id=-1;if(item==null)return null;int all=Native950CraftingMeasure.gem(item.getId());if(all<0||item.getId()!=Native950CraftingPerks.GEMS[all])return null;
        // A present measure disables both bags' automatic storage, even when its own compartment is full.
        if(Native950CraftingPerks.measure(p)||p.getInventory().containsItem(Native950CraftingPerks.MEASURE,1))return null;
        if(p.getInventory().containsItem(UPGRADED,1))id=UPGRADED;else if(p.getInventory().containsItem(REGULAR,1))id=REGULAR;else return null;
        int g=gem(id,item.getId());if(g<0||!Native950ItemState.capture(item).isEmpty())return null;
        if(!Native950CraftingPerks.live(p))return Native950Containers.Result.STALE;verify();State s=state(p);if(!s.valid)return Native950Containers.Result.STALE;if(item.getAmount()>space(s,id,g))return null;
        s.contents(id)[g]+=item.getAmount();save(p,s);Native950DgTasks.mark(p,570,1);p.sendFilteredMessage("You add the gem to your bag.");return Native950Containers.Result.consumed(item.getAmount());
    }
    static String purchaseRefusal(Player p,int id){
        if(!bag(id))return null;if(!state(p).valid)return "Your saved gem bag contents are unavailable.";
        if(id==REGULAR&&Native950QuestExchange.owns(p,UPGRADED))return "You already own an upgraded gem bag.";
        if(id==UPGRADED){if(!p.getInventory().containsItem(REGULAR,1))return "You need an empty ordinary gem bag in your backpack to buy the upgrade.";if(hasStored(p,REGULAR))return "Empty your ordinary gem bag before upgrading it.";}
        return null;
    }
    public static synchronized void verify(){
        if(verified==Cache.STORE&&verified!=null)return;Native950CraftingPerks.verify();
        String[] hashes={"66a6c23987d853103392760227356d6ff1f4967396ec9b2b060e5f6cea3957f3","b717944d8b8f54c0baac9ca4e307591b6c8f27e238e6b8feca7de04cd0c7b0e0"};int[] ids={REGULAR,UPGRADED};
        for(int i=0;i<ids.length;i++)try{byte[] raw=Cache.STORE.getIndexes()[19].getFile(ids[i]>>>8,ids[i]&255);StringBuilder hash=new StringBuilder();for(byte b:java.security.MessageDigest.getInstance("SHA-256").digest(raw))hash.append(String.format("%02x",b&255));ItemDefinitions d=ItemDefinitions.getItemDefinitions(ids[i]);if(!hashes[i].equals(hash.toString())||!"Fill".equals(d.inventoryOptions[0])||!"Empty".equals(d.clientScriptData.get(1264)))throw new IllegalStateException("Changed950 gem bag "+ids[i]);}catch(java.security.NoSuchAlgorithmException e){throw new IllegalStateException(e);}verified=Cache.STORE;
    }
}