package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.ItemDefinitions;
import com.rs.cache.loaders.VarBitDefinitions;
import com.rs.game.player.Player;
import com.rs.game.player.client.ui.Native950CacheReader;
import com.rs.network.protocol.modern950.Native950Packets;
import io.netty.channel.Channel;
import java.io.*;
import java.util.*;

/** Real post-death/drop records only. Optional native save field 26, not inventory-derived credit. */
public final class Native950BossRecords {
    public static final int TAG=26;
    static final Properties DATA=load();
    static final int[] LOGS=ids(DATA.getProperty("logs"));
    static final Map<Integer,Boss> BOSSES=new LinkedHashMap<>();
    static final Map<Integer,Integer> ITEM_BITS=new TreeMap<>();
    /** Extra NPC ids that credit an existing boss row (Dagannoth Kings, Barrows, Legiones). */
    static final Map<Integer,Integer> ALIASES=new TreeMap<>();
    private static Object verified;
    static {
        for(String key:DATA.stringPropertyNames()) {
            if(key.startsWith("boss.")){int id=Integer.parseInt(key.substring(5));BOSSES.put(id,new Boss(id,ids(DATA.getProperty(key))));}
            if(key.startsWith("alias.")){int npc=Integer.parseInt(key.substring(6));ALIASES.put(npc,Integer.parseInt(DATA.getProperty(key)));}
            if(key.startsWith("item.")&&key.endsWith(".bit"))ITEM_BITS.put(Integer.parseInt(key.substring(5,key.length()-4)),Integer.parseInt(DATA.getProperty(key)));
        }
    }
    static final class Boss {
        final int structure,npc,log,achievement,category,subcategory,killsBit;
        Boss(int id,int[] a){structure=id;npc=a[0];log=a[1];achievement=a[2];category=a[3];subcategory=a[4];killsBit=a[5];}
    }
    static final class State {
        final TreeMap<Integer,Integer> kills=new TreeMap<>(),items=new TreeMap<>();
        int favourite=-1,share;
    }
    private Native950BossRecords(){}
    static int[] ids(String text){if(text==null||text.isEmpty())return new int[0];String[] values=text.split(",");int[] out=new int[values.length];for(int i=0;i<out.length;i++)out[i]=Integer.parseInt(values[i]);return out;}
    static int[] items(int log){return ids(DATA.getProperty("log."+log+".items"));}
    static String name(int log){return DATA.getProperty("log."+log+".name","");}
    static int ordinal(int log){for(int i=0;i<LOGS.length;i++)if(LOGS[i]==log)return i;return -1;}
    public static int kills(Player p,int boss){return get(read(p).kills,boss);}
    public static int collected(Player p,int item){return get(read(p).items,item);}
    private static int get(Map<Integer,Integer> values,int id){Integer n=values.get(id);return n==null?0:n;}
    private static int sum(int a,int b){return (int)Math.min(Integer.MAX_VALUE,(long)a+b);}
    private static Boss npc(int npc){Integer alias=ALIASES.get(npc);if(alias!=null)return BOSSES.get(alias);Boss found=null;for(Boss b:BOSSES.values())if(b.npc==npc){if(found!=null)return null;found=b;}return found;}
    /** Call once after a real credited NPC death, alongside Slayer/XP; never from a UI request. */
    public static void recordKill(Player p,int npcId){
        if(p==null||!p.isNative950())return;Boss b=npc(npcId);if(b==null)return;
        State s=read(p);s.kills.put(b.structure,sum(get(s.kills,b.structure),1));if(!save(p,s))return;
        if(p.getRealChannel()!=null&&p.getRealChannel().isActive())publishBit(p,p.getRealChannel(),b.killsBit,get(s.kills,b.structure));
    }
    /** Call only after creating the credited boss's actual reward; a spawned/banked item is not credit. */
    public static void recordDrop(Player p,int npcId,int itemId,int quantity){
        if(p==null||!p.isNative950()||quantity<=0)return;Boss b=npc(npcId);if(b==null)return;
        boolean valid=false;for(int i:items(b.log))if(i==itemId){valid=true;break;}if(!valid)return;
        State s=read(p);s.items.put(itemId,sum(get(s.items,itemId),quantity));if(!save(p,s))return;
        if(p.getRealChannel()!=null&&p.getRealChannel().isActive())publishBit(p,p.getRealChannel(),itemBit(itemId),get(s.items,itemId));
    }
    static int itemBit(int item){
        Integer bit=ITEM_BITS.get(item);if(bit!=null)return bit;
        // Param8994 is a packed dynamic-variable reference consumed by CS214500's getvar_dynamic,
        // not a raw varbit id: high byte1 denotes a player varbit, low24bits identify its definition.
        int reference=ItemDefinitions.getItemDefinitions(item).getCSOpcode(8994,-1);
        return reference>>>24==1?reference&0xffffff:-1;
    }
    static void publish(Player p,Channel c){
        verify();State s=read(p);for(Boss b:BOSSES.values())publishBit(p,c,b.killsBit,get(s.kills,b.structure));
        Set<Integer> items=new TreeSet<>();for(int log:LOGS)for(int item:items(log))items.add(item);
        for(int item:items)publishBit(p,c,itemBit(item),get(s.items,item));
        // The collection favourite is an authored varbit, not a completed collection.
        publishBit(p,c,46028,s.favourite<0?63:s.favourite);p.getVarsManager().setVar(9800,s.share);c.write(Native950Packets.varp(9800,s.share));
    }
    static void publishBit(Player p,Channel c,int bit,int value){
        if(bit<0)return;VarBitDefinitions d=VarBitDefinitions.getClientVarpBitDefinitions(bit);if(d.baseVar<0||d.varDomain!=0)return;
        long mask=d.endBit-d.startBit>=31?Integer.MAX_VALUE:(1L<<(d.endBit-d.startBit+1))-1;
        int amount=(int)Math.min(mask,Math.max(0,value));p.getVarsManager().setVarBit(bit,amount);c.write(Native950Packets.varbitLarge(bit,amount));
    }
    static boolean favourite(Player p,int ordinal){State s=read(p);s.favourite=s.favourite==ordinal?-1:ordinal;return save(p,s);}
    static boolean toggleShare(Player p,int mask){State s=read(p);s.share^=mask;return save(p,s);}
    static State read(Player p){return decode(Native950FeatureState.stored(p).get(TAG));}
    static State decode(byte[] bytes){
        State s=new State();if(bytes==null)return s;
        try(DataInputStream in=new DataInputStream(new ByteArrayInputStream(bytes))){
            if(in.readUnsignedByte()!=1)return s;int favourite=in.readShort(),share=in.readUnsignedByte();
            if(favourite < -1||favourite>=LOGS.length||share>15)return new State();s.favourite=favourite;s.share=share;
            int count=in.readUnsignedShort();if(count>BOSSES.size())return new State();
            for(int i=0;i<count;i++){int id=in.readInt(),n=in.readInt();if(!BOSSES.containsKey(id)||n<=0||s.kills.put(id,n)!=null)return new State();}
            count=in.readUnsignedShort();if(count>600)return new State();
            Set<Integer> allowed=new HashSet<>();for(int log:LOGS)for(int id:items(log))allowed.add(id);
            for(int i=0;i<count;i++){int id=in.readInt(),n=in.readInt();if(!allowed.contains(id)||n<=0||s.items.put(id,n)!=null)return new State();}
            if(in.available()!=0)return new State();return s;
        }catch(IOException malformed){return new State();}
    }
    static byte[] encode(State s){try{ByteArrayOutputStream bytes=new ByteArrayOutputStream();DataOutputStream out=new DataOutputStream(bytes);
        out.writeByte(1);out.writeShort(s.favourite);out.writeByte(s.share);out.writeShort(s.kills.size());
        for(Map.Entry<Integer,Integer> e:s.kills.entrySet()){out.writeInt(e.getKey());out.writeInt(e.getValue());}
        out.writeShort(s.items.size());for(Map.Entry<Integer,Integer> e:s.items.entrySet()){out.writeInt(e.getKey());out.writeInt(e.getValue());}
        return bytes.toByteArray();}catch(IOException impossible){throw new AssertionError(impossible);}}
    private static boolean save(Player p,State s){
        try{Native950FeatureState.put(p,TAG,encode(s));return true;}
        catch(IllegalArgumentException full){p.sendMessage("Your boss record could not be saved because your character's optional storage is full.");return false;}
    }
    public static synchronized void verify(){
        if(Cache.STORE==null||!Cache.isFlatReadOnly())throw new IllegalStateException("Boss records require the paired 950 cache");if(verified==Cache.STORE)return;
        Native950CacheReader r=new Native950CacheReader.Flat();for(String key:DATA.stringPropertyNames())if(key.startsWith("pin.")){
            String[] ids=key.substring(4).split("/");if(!DATA.getProperty(key).equals(r.sha256(Integer.parseInt(ids[0]),Integer.parseInt(ids[1]),Integer.parseInt(ids[2]))))throw new IllegalStateException("Changed boss progress binding "+key);}
        for(Map.Entry<Integer,Integer> alias:ALIASES.entrySet())if(!BOSSES.containsKey(alias.getValue()))throw new IllegalStateException("Unknown boss alias "+alias.getKey()+"->"+alias.getValue());
        verified=Cache.STORE;
    }
    private static Properties load(){Properties p=new Properties();try(InputStream in=Native950BossRecords.class.getResourceAsStream("/native950/beasts-progress-950.properties")){
        if(in==null)throw new IllegalStateException("Missing boss progress catalogue");p.load(in);
        if(!"1".equals(p.getProperty("catalog.version")))throw new IllegalStateException("Unknown boss progress catalogue");return p;
    }catch(IOException e){throw new IllegalStateException(e);}}
}
