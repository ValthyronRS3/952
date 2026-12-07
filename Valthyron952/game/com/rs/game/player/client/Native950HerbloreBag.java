package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.ItemDefinitions;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.item.floor.FloorItem;
import com.rs.game.player.Player;
import java.io.*;
import java.util.*;

/** RS3 Herb bag: nineteen cache-ordered compartments, preserving the original D&D save keys. */
public final class Native950HerbloreBag {
    public static final int ITEM=48056;
    static final int[] HERBS={199,203,201,205,207,3049,12174,209,14836,211,213,37975,3051,215,2485,217,219,48243,21626};
    static final int[] VARBITS={44368,44369,44370,44371,44372,44373,44374,44375,44376,44377,44378,44379,44380,44381,44382,44383,44384,44386,44385};
    static final String UPGRADE="herby.bought.BAG_UPGRADE", OWNED="herby.bought.BAG";
    private static Object verified;
    private Native950HerbloreBag() { }

    static final class State {
        final byte[] before;
        final Map<String,Long> values=new TreeMap<>();
        boolean valid=true;
        State(byte[] raw){before=raw;}
        int count(int index){return values.getOrDefault("herbbag."+HERBS[index],0L).intValue();}
        void count(int index,int value){String key="herbbag."+HERBS[index];if(value==0)values.remove(key);else values.put(key,(long)value);}
        int capacity(){return values.getOrDefault(UPGRADE,0L)==1L?100:50;}
        byte[] encode(){return Native950Dnd.encode(values);}
        boolean unchanged(Player p){return valid&&Arrays.equals(before,Native950FeatureState.stored(p).get(Native950Dnd.TAG));}
    }
    static State decode(byte[] raw){
        State s=new State(raw);if(raw==null)return s;
        try(DataInputStream in=new DataInputStream(new ByteArrayInputStream(raw))){
            if(in.readUnsignedByte()!=1)throw new IOException("Unknown D&D version");
            int n=in.readUnsignedShort();if(n>512)throw new IOException("Too many D&D keys");
            for(int i=0;i<n;i++){String key=in.readUTF();long value=in.readLong();if(s.values.put(key,value)!=null)throw new IOException("Duplicate D&D key");}
            if(in.available()!=0)throw new IOException("Trailing D&D state");
            for(Map.Entry<String,Long> e:s.values.entrySet()){
                if(e.getKey().startsWith("herbbag.")){
                    int id=Integer.parseInt(e.getKey().substring(8));
                    if(index(id)<0||e.getValue()<0||e.getValue()>100)throw new IOException("Invalid herb custody");
                }
                if((e.getKey().equals(UPGRADE)||e.getKey().equals(OWNED))&&(e.getValue()<0||e.getValue()>1))throw new IOException("Invalid herb bag purchase");
            }
        }catch(IOException|RuntimeException bad){s.valid=false;}
        return s;
    }
    public static boolean validSaved(byte[] raw){return decode(raw).valid;}
    static State state(Player p){return decode(Native950FeatureState.stored(p).get(Native950Dnd.TAG));}
    static int index(int id){for(int i=0;i<HERBS.length;i++)if(HERBS[i]==id)return i;return -1;}
    static int canonical(int id){
        if(index(id)>=0)return id;
        ItemDefinitions d=Native950CacheItems.definition(id);
        if(d==null||!d.noted||index(d.certId)<0)return -1;
        ItemDefinitions base=Native950CacheItems.definition(d.certId);
        return base!=null&&!base.noted&&base.certId==id?d.certId:-1;
    }
    static boolean live(Player p){return p!=null&&p.isNative950()&&p.isActive()&&!p.hasFinished()&&!p.isDead()&&!p.isLocked()
            &&!p.closeInterfaceLocked&&!p.isNative950ForceMovementActive()&&p.getNextWorldTile()==null
            &&p.getRealChannel()!=null&&p.getRealChannel().isActive()&&Native950Skilling.containers(p)!=null;}
    static final class Anchor {
        final Player p;final int slot;final Item selected;final Object controller;final io.netty.channel.Channel channel;final WorldTile origin;
        Anchor(Player p,int slot){this.p=p;this.slot=slot;selected=slot<0||slot>=28?null:p.getInventory().getItem(slot);
            controller=p.getControlerManager().getControler();channel=p.getRealChannel();origin=new WorldTile(p);}
        boolean current(){return live(p)&&selected!=null&&selected.getId()==ITEM&&selected.getAmount()==1
                &&p.getInventory().getItem(slot)==selected&&Native950ItemState.capture(selected).isEmpty()
                &&p.getControlerManager().getControler()==controller&&channel==p.getRealChannel()&&origin.matches(p);}
    }
    static Anchor carried(Player p){
        if(p==null||p.getInventory()==null)return null;
        for(int slot=0;slot<28;slot++){Item i=p.getInventory().getItem(slot);if(i!=null&&i.getId()==ITEM)return new Anchor(p,slot);}return null;
    }
    public static boolean hasStored(Player p){State s=state(p);if(!s.valid)return true;for(int i=0;i<HERBS.length;i++)if(s.count(i)>0)return true;return false;}
    static void save(Player p,State s){if(!s.valid)throw new IllegalStateException("Invalid herb bag custody");Native950FeatureState.put(p,Native950Dnd.TAG,s.encode());Native950HerbloreBagUi.sync(p);}
    public static void item(Player p,int slot,String option){
        Anchor a=new Anchor(p,slot);if(!a.current())return;verify();
        if(!state(p).valid){p.sendMessage("Your saved herb bag contents are unavailable.");return;}
        if("Fill".equalsIgnoreCase(option))fill(a);
        else if("Empty".equalsIgnoreCase(option))withdraw(a,-1,true);
        else if("Inspect".equalsIgnoreCase(option))Native950HerbloreBagUi.open(a);
    }
    static int fill(Anchor a){
        if(a==null||!a.current())return 0;verify();Player p=a.p;State s=state(p);if(!s.valid)return 0;
        List<Integer> slots=new ArrayList<>(),ids=new ArrayList<>(),amounts=new ArrayList<>();int moved=0;
        for(int slot=0;slot<28;slot++){
            Item item=p.getInventory().getItem(slot);if(item==null||!Native950ItemState.capture(item).isEmpty())continue;
            int i=index(canonical(item.getId()));if(i<0)continue;int take=Math.min(item.getAmount(),s.capacity()-s.count(i));if(take<=0)continue;
            slots.add(slot);ids.add(item.getId());amounts.add(take);s.count(i,s.count(i)+take);moved+=take;
        }
        if(moved==0){p.sendMessage("You have no grimy herbs that fit in your herb bag.");return 0;}
        Native950Containers.EquipmentChange change=Native950Skilling.containers(p).prepareItemExchange(ints(slots),ints(ids),ints(amounts),new Item[0]);
        for(int i=0;i<ids.size();i++)if(!p.getControlerManager().canDeleteInventoryItem(ids.get(i),amounts.get(i)))return 0;
        Native950FeatureState.stored(p).with(Native950Dnd.TAG,s.encode());
        if(!a.current()||!s.unchanged(p)||change.commit().moved==0)return 0;
        save(p,s);p.sendFilteredMessage("You put "+moved+" grimy herbs into your herb bag.");return moved;
    }
    private static int[] ints(List<Integer> rows){int[] out=new int[rows.size()];for(int i=0;i<out.length;i++)out[i]=rows.get(i);return out;}
    private static Item[] expanded(List<Item> items){
        List<Item> out=new ArrayList<>();
        for(Item item:items){
            if(Native950CacheItems.definition(item.getId()).isStackable())out.add(item);
            else for(int i=0;i<item.getAmount();i++){out.add(new Item(item.getId()));if(out.size()>28)return null;}
            if(out.size()>28)return null;
        }
        return out.toArray(new Item[0]);
    }
    static int withdraw(Anchor a,int only,boolean all){
        if(a==null||!a.current()||only<-1||only>=HERBS.length)return 0;verify();Player p=a.p;State s=state(p);if(!s.valid)return 0;
        int free=p.getInventory().getFreeSlots();List<Item> outputs=new ArrayList<>();
        for(int i=0;i<HERBS.length&&free>0;i++)if(only<0||only==i){int n=Math.min(free,Math.min(s.count(i),all?Integer.MAX_VALUE:1));if(n>0){outputs.add(new Item(HERBS[i],n));free-=n;s.count(i,s.count(i)-n);}}
        if(outputs.isEmpty()){p.sendMessage("Your herb bag is empty, or your backpack has no room.");return 0;}
        Item[] actual=expanded(outputs);if(actual==null)return 0;
        Native950Containers.EquipmentChange change=Native950Skilling.containers(p).prepareItemExchange(new int[0],new int[0],new int[0],actual);
        int moved=0;for(Item item:outputs){if(!p.getControlerManager().canAddInventoryItem(item.getId(),item.getAmount()))return 0;moved+=item.getAmount();}
        Native950FeatureState.stored(p).with(Native950Dnd.TAG,s.encode());
        if(!a.current()||!s.unchanged(p)||change.commit().moved==0)return 0;
        save(p,s);p.sendFilteredMessage("You withdraw "+moved+" grimy herbs from your herb bag.");return moved;
    }
    public static int emptyBank(Player p,int slot){
        Anchor a=new Anchor(p,slot);if(!a.current())return 0;verify();State s=state(p);if(!s.valid)return 0;int moved=0;
        for(int i=0;i<HERBS.length&&a.current();i++){
            int n=s.count(i);if(n<=0)continue;s.count(i,0);Native950FeatureState.stored(p).with(Native950Dnd.TAG,s.encode());
            if(Native950Skilling.containers(p).receiveBankItem(new Item(HERBS[i],n)).moved==n){Native950FeatureState.put(p,Native950Dnd.TAG,s.encode());moved+=n;}
            else s.count(i,n);
        }
        Native950HerbloreBagUi.sync(p);p.sendMessage(moved==0?"No herbs could be moved from your bag to the bank.":"You empty "+moved+" herbs from your bag into the bank.");return moved;
    }
    /** Atomically receive primary herbs into the bag and every remaining harvest item into the backpack. */
    public static boolean receiveHarvest(Player p,int herb,int eligible,Item[] allOutput){return receiveHarvest(p,herb,eligible,allOutput,null);}
    /** Collector callers can require their settings and source item to remain current after controller callbacks. */
    static boolean receiveHarvest(Player p,int herb,int eligible,Item[] allOutput,java.util.function.BooleanSupplier guard){
        int index=index(herb);Anchor a=index<0||eligible<=0?null:carried(p);
        if(a==null)return receiveBackpack(p,allOutput,guard);
        if(!a.current())return false;verify();State s=state(p);if(!s.valid)return false;
        int store=Math.min(eligible,Math.max(0,s.capacity()-s.count(index)));if(store==0)return receiveBackpack(p,allOutput,guard);
        List<Item> output=new ArrayList<>();int remove=store;
        for(Item item:allOutput){int n=item.getAmount();if(item.getId()==herb){int take=Math.min(remove,n);n-=take;remove-=take;}if(n>0)output.add(new Item(item.getId(),n));}
        if(remove!=0)return false;s.count(index,s.count(index)+store);
        Item[] actual=expanded(output);if(actual==null)return false;
        Native950Containers containers=Native950Skilling.containers(p);
        Native950Containers.EquipmentChange change=actual.length==0?containers.prepareStateCheck():containers.prepareItemExchange(new int[0],new int[0],new int[0],actual);
        for(Item item:allOutput)if(!p.getControlerManager().canAddInventoryItem(item.getId(),item.getAmount()))return false;
        Native950FeatureState.stored(p).with(Native950Dnd.TAG,s.encode());
        if(!a.current()||!s.unchanged(p)||guard!=null&&!guard.getAsBoolean()||change.commit().moved==0)return false;
        save(p,s);return true;
    }
    private static boolean receiveBackpack(Player p,Item[] output,java.util.function.BooleanSupplier guard){
        if(guard==null)return Native950Skilling.giveItems(p,output);
        if(!live(p)||!guard.getAsBoolean())return false;Item[] actual=expanded(Arrays.asList(output));if(actual==null)return false;
        Native950Containers.EquipmentChange change=Native950Skilling.containers(p).prepareItemExchange(new int[0],new int[0],new int[0],actual);
        for(Item item:output)if(!p.getControlerManager().canAddInventoryItem(item.getId(),item.getAmount()))return false;
        return live(p)&&guard.getAsBoolean()&&change.commit().moved>0;
    }
    static Native950Containers.Result pickup(Player p,FloorItem item){
        if(item==null||index(item.getId())<0||carried(p)==null||!Native950ItemState.capture(item).isEmpty())return null;
        return receiveHarvest(p,item.getId(),item.getAmount(),new Item[]{new Item(item.getId(),item.getAmount())})
                ?Native950Containers.Result.consumed(item.getAmount()):Native950Containers.Result.FULL;
    }
    public static synchronized void verify(){
        if(verified==Cache.STORE&&verified!=null)return;Native950QuestPinFile.verify("/native950/herblore-bag-950.properties");
        ItemDefinitions d=Native950CacheItems.definition(ITEM);
        if(d==null||!"Herb bag".equals(d.name)||!"Fill".equals(d.inventoryOptions[0])||!"Empty".equals(d.clientScriptData.get(1264)))throw new IllegalStateException("Changed native herb bag");
        for(int i=0;i<HERBS.length;i++)if(com.rs.cache.loaders.ClientScriptMap.getMap(15289).getIntValue(i)!=HERBS[i])throw new IllegalStateException("Changed herb bag order");
        verified=Cache.STORE;
    }
}
