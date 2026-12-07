package com.rs.game.player.client;

import com.google.gson.Gson;
import com.rs.cache.Cache;
import com.rs.cache.loaders.ItemDefinitions;
import com.rs.game.item.Item;
import com.rs.game.player.Player;
import com.rs.network.protocol.modern950.Native950Actions;
import com.rs.network.protocol.modern950.Native950Packets;
import io.netty.channel.Channel;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.*;

/** Current cache's 49-material store. Native container858 and screen487 share this persisted owner. */
public final class Native950MetalBank {
    static final int TAG=9, CONTAINER=858, FACE=487, HOST=727, WRAPPER=725;
    private static final class Data {Map<Integer,Integer> items;Map<String,String> pins;}
    private static final Data DATA=load();
    private static Object verified;
    private final Player player;private final Channel channel;private boolean open;private Runnable returnToBank;
    Native950MetalBank(Player p,Channel c){player=p;channel=c;}
    private static Data load(){try(InputStream in=Native950MetalBank.class.getResourceAsStream("/native950/metal-bank-950.json")){
        if(in==null)throw new IOException("Missing metal bank catalogue");Data d=new Gson().fromJson(new InputStreamReader(in,StandardCharsets.UTF_8),Data.class);
        if(d.items.size()!=49||new HashSet<>(d.items.values()).size()!=49)throw new IOException("Invalid metal catalogue");return d;
    }catch(IOException e){throw new ExceptionInInitializerError(e);}}
    static Collection<Integer> items(){return Collections.unmodifiableCollection(DATA.items.values());}
    public static boolean material(int id){return DATA.items.containsValue(id);}
    static Map<Integer,Integer> decode(byte[] raw){
        TreeMap<Integer,Integer> values=new TreeMap<>();if(raw==null)return values;
        try(DataInputStream in=new DataInputStream(new ByteArrayInputStream(raw))){
            if(in.readUnsignedByte()!=1)throw new IOException("Metal bank version");int count=in.readUnsignedByte();if(count>49)throw new IOException("Metal bank length");
            for(int n=0;n<count;n++){int id=in.readUnsignedShort(),amount=in.readInt();if(!material(id)||amount<1||values.put(id,amount)!=null)throw new IOException("Invalid metal bank record");}
            if(in.available()!=0)throw new IOException("Metal bank trailing bytes");return values;
        }catch(IOException ex){throw new IllegalStateException("Invalid saved metal bank",ex);}
    }
    public static void validateSaved(byte[] raw)throws IOException{try{decode(raw);}catch(RuntimeException ex){throw new IOException("Invalid economic metal-bank state",ex);}}
    static byte[] encode(Map<Integer,Integer> values){
        if(values.isEmpty())return null;try(ByteArrayOutputStream b=new ByteArrayOutputStream();DataOutputStream out=new DataOutputStream(b)){
            out.writeByte(1);out.writeByte(values.size());for(Map.Entry<Integer,Integer> e:new TreeMap<>(values).entrySet()){
                if(!material(e.getKey())||e.getValue()<1)throw new IOException("Invalid metal balance");out.writeShort(e.getKey());out.writeInt(e.getValue());}
            byte[] raw=b.toByteArray();decode(raw);return raw;
        }catch(IOException ex){throw new IllegalArgumentException(ex);}
    }
    static Map<Integer,Integer> balances(Player p){return decode(Native950FeatureState.stored(p).get(TAG));}
    public static int amount(Player p,int id){return p==null||!p.isNative950()||!material(id)?0:balances(p).getOrDefault(id,0);}
    static boolean ordinary(Item i){return i!=null&&Native950ItemState.supported(i)&&Native950ItemState.capture(i).isEmpty();}
    static int canonical(int id){
        if(material(id))return id;ItemDefinitions d=Native950CacheItems.definition(id);
        if(d==null||!d.noted||!material(d.certId))return -1;ItemDefinitions base=Native950CacheItems.definition(d.certId);
        return base!=null&&!base.noted&&base.certId==id?d.certId:-1;
    }
    static int note(int id){ItemDefinitions d=Native950CacheItems.definition(id);if(d==null||d.noted||d.certId<1)return -1;
        ItemDefinitions n=Native950CacheItems.definition(d.certId);return n!=null&&n.noted&&n.certId==id&&n.isStackable()?d.certId:-1;}
    static boolean ready(Player p){return Native950Production.Recipe.ready(p)&&p.getRealChannel()!=null&&p.getRealChannel().isActive();}
    private static final class Transfer {
        final Player p;final Native950Containers c;final Native950Containers.EquipmentChange change;
        final byte[] before;final Map<Integer,Integer> boxBefore,boxAfter;final Native950FeatureState feature;
        final Object controller;final Item[] outputs;final int[] slots,counts,ids;
        Transfer(Player p,Map<Integer,Integer> next,Map<Integer,Integer> selected,List<Item> outputs,Map<Integer,Integer> nextBox){
            this.p=p;c=Native950Skilling.containers(p);before=Native950FeatureState.stored(p).get(TAG);
            feature=Native950FeatureState.stored(p).with(TAG,encode(next));controller=p.getControlerManager().getControler();
            boxBefore=new TreeMap<>(p.getOreBoxContents());boxAfter=nextBox==null?boxBefore:nextBox;
            slots=new int[selected.size()];counts=new int[slots.length];ids=new int[slots.length];int k=0;
            for(Map.Entry<Integer,Integer> row:selected.entrySet()){slots[k]=row.getKey();counts[k]=row.getValue();ids[k++]=p.getInventory().getItem(row.getKey()).getId();}
            this.outputs=outputs.toArray(new Item[0]);change=c==null?null:slots.length==0&&this.outputs.length==0?c.prepareStateCheck():c.prepareItemExchange(slots,ids,counts,this.outputs);
        }
        boolean viable(){return c!=null&&c.ownsInventory(p)&&change!=null&&change.result.moved>0;}
        boolean commit(){return commit(()->true);}
        boolean commit(java.util.function.BooleanSupplier current){
            if(!viable()||!ready(p)||!current.getAsBoolean())return false;
            for(int n=0;n<ids.length;n++)if(!p.getControlerManager().canDeleteInventoryItem(ids[n],counts[n])||!current.getAsBoolean())return false;
            for(Item i:outputs)if(!p.getControlerManager().canAddInventoryItem(i.getId(),i.getAmount())||!current.getAsBoolean())return false;
            if(!ready(p)||!current.getAsBoolean()||controller!=p.getControlerManager().getControler()||c!=Native950Skilling.containers(p)||!c.ownsInventory(p)
                ||!Arrays.equals(before,Native950FeatureState.stored(p).get(TAG))||!boxBefore.equals(p.getOreBoxContents()))return false;
            // Reserve extension capacity before touching items. Preserve any unrelated feature written by a callback.
            Native950FeatureState next=Native950FeatureState.stored(p).with(TAG,feature.get(TAG));
            if(change.commit().moved==0)return false;
            Native950FeatureState.put(p,TAG,next.get(TAG));
            p.getOreBoxContents().clear();p.getOreBoxContents().putAll(boxAfter);publish(p);return true;
        }
    }
    /** All selected inventory and held-box ores are one exchange; cap excess stays where it was. */
    public static boolean deposit(Player p,int onlyId,int wanted,boolean includeBox){
        if(!ready(p)||wanted<1||onlyId!=-1&&!material(onlyId))return false;verify();
        Map<Integer,Integer> next=balances(p),selected=new LinkedHashMap<>(),box=new TreeMap<>(p.getOreBoxContents());long left=wanted,moved=0;
        for(int slot=0;slot<28;slot++){Item item=p.getInventory().getItem(slot);if(!ordinary(item))continue;int id=canonical(item.getId());if(id<1||onlyId!=-1&&id!=onlyId)continue;
            int take=(int)Math.min(left,Math.min((long)item.getAmount(),Integer.MAX_VALUE-(long)next.getOrDefault(id,0)));if(take==0)continue;
            selected.put(slot,take);next.put(id,next.getOrDefault(id,0)+take);moved+=take;if(onlyId!=-1)left-=take;}
        if(includeBox&&Native950OreBox.held(p)!=null)for(Map.Entry<Integer,Integer> e:box.entrySet()){
            int id=e.getKey();if(!material(id)||onlyId!=-1&&id!=onlyId)continue;int take=(int)Math.min(left,Math.min((long)e.getValue(),Integer.MAX_VALUE-(long)next.getOrDefault(id,0)));
            if(take==0)continue;next.put(id,next.getOrDefault(id,0)+take);e.setValue(e.getValue()-take);moved+=take;if(onlyId!=-1)left-=take;}
        box.values().removeIf(v->v==0);if(moved==0)return false;
        Transfer t=new Transfer(p,next,selected,Collections.emptyList(),box);
        return t.commit();
    }
    public static boolean withdraw(Player p,int id,int requested,boolean noted){
        if(!ready(p)||!material(id)||requested<1)return false;verify();int balance=amount(p,id),output=noted?note(id):id;if(balance==0||output<1)return false;
        int count=Math.min(balance,requested);Native950Containers c=Native950Skilling.containers(p);if(c==null)return false;
        if(!c.itemType(output).stackable)count=Math.min(count,28);
        else {long carried=0;for(Item i:p.getInventory().items.getItems())if(i!=null&&i.getId()==output)carried+=i.getAmount();count=(int)Math.min(count,Integer.MAX_VALUE-carried);}
        for(;count>0;count--){Map<Integer,Integer> next=balances(p);if(balance==count)next.remove(id);else next.put(id,balance-count);
            List<Item> out=outputs(p,output,count);Transfer t=new Transfer(p,next,Collections.emptyMap(),out,null);
            if(t.viable())return t.commit();if(c.itemType(output).stackable)break;
        }return false;
    }
    public static boolean withdrawAll(Player p){boolean moved=false;for(int id:items())if(amount(p,id)>0)moved=withdraw(p,id,Integer.MAX_VALUE,true)||moved;return moved;}
    private static List<Item> outputs(Player p,int id,int count){List<Item> out=new ArrayList<>();if(Native950Skilling.containers(p).itemType(id).stackable)out.add(new Item(id,count));else for(int i=0;i<count;i++)out.add(new Item(id,1));return out;}
    private static Transfer production(Player p,Item[] consumes,Item[] produces){return production(p,consumes,produces,false);}
    private static Transfer production(Player p,Item[] consumes,Item[] produces,boolean typed){
        if(p==null||Native950Skilling.containers(p)==null)return null;Map<Integer,Integer> next=balances(p),selected=new LinkedHashMap<>();
        for(Item need:consumes){int left=need.getAmount();for(int slot=0;slot<28&&left>0;slot++){
            Item i=p.getInventory().getItem(slot);if(i==null||i.getId()!=need.getId()||!ordinary(i))continue;
            int used=selected.getOrDefault(slot,0),take=Math.min(left,i.getAmount()-used);if(take>0){selected.put(slot,used+take);left-=take;}}
            if(left>0){int bank=next.getOrDefault(need.getId(),0);if(bank<left)return null;if(bank==left)next.remove(need.getId());else next.put(need.getId(),bank-left);}}
        List<Item> out=new ArrayList<>();for(Item i:produces){if(i.getAmount()>28&&!Native950Skilling.containers(p).itemType(i.getId()).stackable)return null;if(typed){if(i.getAmount()!=1||!Native950ItemState.supported(i))return null;out.add(Native950ItemState.copy(i));}else out.addAll(outputs(p,i.getId(),i.getAmount()));}
        return new Transfer(p,next,selected,out,null);
    }
    // SKILLS11 smithing: direct store credit/debit (double bars land in the metal bank; the autoheater burns coal from it).
    /** Adds {@code amount} of a storable material straight to the metal bank (no backpack involved). */
    public static boolean credit(Player p,int id,int amount){
        if(p==null||!p.isNative950()||!material(id)||amount<1)return false;Map<Integer,Integer> next=balances(p);long total=(long)next.getOrDefault(id,0)+amount;
        if(total>Integer.MAX_VALUE)return false;next.put(id,(int)total);Native950FeatureState.put(p,TAG,encode(next));publish(p);return true;
    }
    /** Removes {@code amount} of a material from the metal bank when it holds that many. */
    public static boolean debit(Player p,int id,int amount){
        if(p==null||!p.isNative950()||!material(id)||amount<1)return false;Map<Integer,Integer> next=balances(p);int have=next.getOrDefault(id,0);
        if(have<amount)return false;if(have==amount)next.remove(id);else next.put(id,have-amount);Native950FeatureState.put(p,TAG,encode(next));publish(p);return true;
    }
    public static boolean canProduce(Player p,Item[] inputs,Item[] outputs){Transfer t=production(p,inputs,outputs);return t!=null&&t.viable();}
    public static boolean produce(Player p,Item[] inputs,Item[] outputs){Transfer t=production(p,inputs,outputs);return t!=null&&t.commit();}
    /** Prepared single-instance outputs and a caller-owned liveness guard, committed with the same metal balance snapshot. */
    public static boolean produceGuarded(Player p,Item[] inputs,Item[] outputs,java.util.function.BooleanSupplier current){
        if(current==null||!current.getAsBoolean())return false;Transfer t=production(p,inputs,outputs,true);return t!=null&&t.commit(current);
    }
    public static void publish(Player p){
        if(p==null||p.getRealChannel()==null)return;int[] ids=new int[49],amounts=new int[49];Arrays.fill(ids,-1);int slot=0;
        for(Map.Entry<Integer,Integer> row:balances(p).entrySet()){ids[slot]=row.getKey();amounts[slot++]=row.getValue();}
        p.getRealChannel().write(Native950Packets.varbitSmall(43235,0));p.getRealChannel().write(Native950Packets.inventoryFull(CONTAINER,false,ids,amounts));p.getInventory().refresh();
    }
    void open(Runnable bank){if(!ready(player))return;verify();close();returnToBank=bank;open=true;publish(player);
        channel.write(Native950Packets.openSub(1477,HOST,FACE,true));player.getInterfaceManager().registerNativeOpen(FACE,1477,HOST);
        channel.write(Native950Packets.hideInterface(1477,WRAPPER,false));channel.write(Native950Packets.runClientScript(16589,1482,1489,bank==null?0:1));
        for(int component:new int[]{121,122})channel.write(Native950Packets.interfaceEvents(FACE,component,-1,-1,2));
    }
    void tick(){if(open&&(!ready(player)||player.getInterfaceManager().getInterfaceParentId(FACE)!=(1477<<16|HOST)))close();}
    boolean isOpen(){return open;}
    boolean handle(Native950Actions.InterfaceAction a){if(a.interfaceId()!=FACE)return false;if(!open)return true;
        if(!ready(player)||player.getInterfaceManager().getInterfaceParentId(FACE)!=(1477<<16|HOST)){close();return true;}
        if(a.option()==1&&a.slot()==-1&&a.itemId()==-1&&(a.componentId()==121||a.componentId()==122)){
            Runnable back=returnToBank;close();if(a.componentId()==122&&back!=null)back.run();}return true;}
    void close(){if(!open)return;open=false;returnToBank=null;player.getInterfaceManager().unregisterNativeOpen(FACE);
        channel.write(Native950Packets.closeSub(1477,HOST));channel.write(Native950Packets.hideInterface(1477,WRAPPER,true));channel.write(Native950Packets.runClientScript(1364));}
    public static synchronized void verify(){if(Cache.STORE==verified&&verified!=null)return;if(Cache.STORE==null||!Cache.isFlatReadOnly())throw new IllegalStateException("Metal bank requires current cache");
        try{for(Map.Entry<String,String> e:DATA.pins.entrySet()){String[] key=e.getKey().split("\\.");byte[] raw=Cache.STORE.getIndexes()[Integer.parseInt(key[0])].getFile(Integer.parseInt(key[1]),Integer.parseInt(key[2]));
            if(raw==null)throw new IOException("Missing "+e.getKey());StringBuilder hash=new StringBuilder();for(byte b:MessageDigest.getInstance("SHA-256").digest(raw))hash.append(String.format("%02x",b&255));
            if(!hash.toString().equals(e.getValue()))throw new IOException("Metal cache drift "+e.getKey());}
            for(int id:items())if(canonical(id)!=id||Native950CacheItems.definition(id).noted)throw new IOException("Invalid material pair "+id);
        }catch(Exception e){throw new IllegalStateException("Unverified metal bank",e);}verified=Cache.STORE;}
}
