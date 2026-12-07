package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.ObjectDefinitions;
import com.rs.cache.loaders.VarBitDefinitions;
import com.rs.game.WorldObject;
import com.rs.game.item.Item;
import com.rs.game.player.Player;
import java.util.*;
import java.util.function.IntFunction;

/** Per-viewer lair multilocs. Module slots 0..13 hold persistent state; slots 14/15 belong to pets/records. */
final class Native950BossLairState {
    private static final Map<Integer,Row> OBJECTS=new LinkedHashMap<Integer,Row>();
    private static final Map<Integer,Row> BITS=new LinkedHashMap<Integer,Row>();
    private static final Map<Player,Map<Integer,Integer>> TRANSIENT=Collections.synchronizedMap(new WeakHashMap<Player,Map<Integer,Integer>>());
    private static Object verifiedStore;
    private static int revision,verifiedRevision=-1;
    private static final class Row {
        final String owner;final int object,bit,slot;final boolean persistent;final IntFunction<Integer> child;
        Row(String owner,int object,int bit,IntFunction<Integer> child,boolean persistent,int slot){this.owner=owner;this.object=object;this.bit=bit;this.child=child;this.persistent=persistent;this.slot=slot;}
    }
    private Native950BossLairState() { }
    /** Call from module static initialization/constructor, before hook indexes are built. Same-varbit aliases share one slot. */
    static synchronized void register(String owner,int object,int bit,IntFunction<Integer> child,boolean persistent,int slot){
        if(Native950BossModuleTable.row(owner)==null||object<1||bit<0||child==null||persistent&&(slot<0||slot>13))throw new IllegalArgumentException("Invalid lair state registration");
        Row prior=OBJECTS.get(object);
        if(prior!=null){if(prior.owner.equals(owner)&&prior.bit==bit&&prior.slot==slot&&prior.persistent==persistent)return;throw new IllegalStateException("Conflicting lair object "+object);}
        Row shared=BITS.get(bit);
        if(shared!=null&&(!shared.owner.equals(owner)||shared.persistent!=persistent||shared.slot!=slot))throw new IllegalStateException("Conflicting lair varbit "+bit);
        if(persistent)for(Row row:BITS.values())if(row.bit!=bit&&row.persistent&&row.owner.equals(owner)&&row.slot==slot)throw new IllegalStateException("Two lair varbits share a saved slot");
        Row row=new Row(owner,object,bit,child,persistent,slot);OBJECTS.put(object,row);if(shared==null)BITS.put(bit,row);revision++;Native950BossRegistry.invalidate();
    }
    static synchronized int[] objects(){int[] ids=new int[OBJECTS.size()];int at=0;for(Integer id:OBJECTS.keySet())ids[at++]=id;return ids;}
    static synchronized void verify(){
        if(Cache.STORE==null||!Cache.isFlatReadOnly())throw new IllegalStateException("Lair state requires the paired read-only cache");
        if(verifiedStore==Cache.STORE&&verifiedRevision==revision)return;
        for(Row row:OBJECTS.values()){
            ObjectDefinitions object=ObjectDefinitions.getObjectDefinitions(row.object);VarBitDefinitions bit=VarBitDefinitions.getClientVarpBitDefinitions(row.bit);
            if(object.configFileId!=row.bit||object.transforms==null||object.transforms.length<2||bit.varDomain!=0||bit.baseVar<0||bit.startBit<0||bit.endBit<bit.startBit||bit.endBit>31)throw new IllegalStateException("Changed lair multiloc binding "+row.object+"/"+row.bit);
            for(int i=0;i<object.transforms.length-1;i++){Integer expected=row.child.apply(i);if(expected==null||expected!=object.transforms[i])throw new IllegalStateException("Changed lair child "+row.object+" value "+i);}
        }
        verifiedStore=Cache.STORE;verifiedRevision=revision;
    }
    static int value(Player p,int bit){Row row=BITS.get(bit);if(p==null||row==null)return 0;if(row.persistent)return Native950BossState.getInt(p,row.owner,row.slot,0);synchronized(TRANSIENT){Map<Integer,Integer> values=TRANSIENT.get(p);return values==null||!values.containsKey(bit)?0:values.get(bit);}}
    private static Row validate(Player p,int bit,int value){
        Row row=BITS.get(bit);if(p==null||!p.isNative950()||row==null)throw new IllegalArgumentException("Unknown player lair state "+bit);verify();
        VarBitDefinitions def=VarBitDefinitions.getClientVarpBitDefinitions(bit);long max=def.endBit-def.startBit>=31?Integer.MAX_VALUE:(1L<<(def.endBit-def.startBit+1))-1;
        if(value<0||value>max)throw new IllegalArgumentException("Lair value outside varbit");
        for(Row alias:OBJECTS.values())if(alias.bit==bit){ObjectDefinitions object=ObjectDefinitions.getObjectDefinitions(alias.object);int expected=object.transforms[value<object.transforms.length-1?value:object.transforms.length-1];Integer declared=alias.child.apply(value);if(declared==null||declared!=expected)throw new IllegalArgumentException("Unsupported lair child value");}
        return row;
    }
    static void set(Player p,int bit,int value){Row row=validate(p,bit,value);if(row.persistent){if(!Native950BossState.setInt(p,row.owner,row.slot,0,value))throw new IllegalStateException("Lair progress storage is full");}else transientValue(p,bit,value);publish(p,bit,value);}
    /** Prepares saved state before exact-slot item consumption, so a full progress envelope never eats a rope. */
    static boolean consumeAndSet(Player p,int bit,int value,int inventorySlot,int itemId){
        Row row=validate(p,bit,value);Native950BossState.Prepared prepared=null;
        if(row.persistent)try{prepared=Native950BossState.prepare(p,row.owner,row.slot,java.nio.ByteBuffer.allocate(4).putInt(value).array());}catch(IllegalArgumentException full){return false;}
        if(!Native950Skilling.exchangeSlot(p,inventorySlot,itemId,1,new Item[0]))return false;
        if(prepared!=null)prepared.next.commit(p);else transientValue(p,bit,value);publish(p,bit,value);return true;
    }
    private static void transientValue(Player p,int bit,int value){synchronized(TRANSIENT){Map<Integer,Integer> state=TRANSIENT.get(p);if(state==null){state=new HashMap<Integer,Integer>();TRANSIENT.put(p,state);}state.put(bit,value);}}
    private static void publish(Player p,int bit,int value){p.getVarsManager().setVarBit(bit,value);if(p.getRealChannel()!=null&&p.getRealChannel().isActive())p.getRealChannel().write(com.rs.network.protocol.modern950.Native950Packets.varbitLarge(bit,value));}
    static void publish(Player p){if(p==null||!p.isNative950())return;verify();for(Integer bit:BITS.keySet()){int value=value(p,bit);validate(p,bit,value);publish(p,bit,value);}}
    static void onLogout(Player p){TRANSIENT.remove(p);}
    static boolean matches(WorldObject object,int clickedId,Player p){if(object==null||p==null||!p.isNative950())return false;Row row=OBJECTS.get(object.getId());if(row==null)return false;int value=value(p,row.bit);validate(p,row.bit,value);Integer child=row.child.apply(value);return child!=null&&child>=0&&child==clickedId;}
}