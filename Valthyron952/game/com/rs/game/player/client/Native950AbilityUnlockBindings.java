package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.player.Player;
import com.rs.network.protocol.modern950.Native950Packets;
import io.netty.channel.Channel;
import java.io.InputStream;
import java.security.MessageDigest;
import java.util.*;

/** Cache-authored unlock and icon-morph variables, pinned before any native write.
 * CS2 8248 chooses upgraded styles; 15411 checks learned abilities; 8247 morphs
 * Dismember, conjures and Spectral Scythe. Encoded CS2 operands are var id << 8.
 * This only publishes actual saved progress. It never marks an unrelated quest complete.
 */
public final class Native950AbilityUnlockBindings {
    private static final Object KEY=new Object();
    private static final String PINS="/native950/ability-unlock-bindings-950.properties";
    private static Object verified;
    private static final Set<Integer> BITS=new HashSet<>(Arrays.asList(32628,48721,34061,34066,21067,21069,22464,28742,28743,28747,28754,34065,35826,41436,41437,41438,48719,48720,49568,49799,50371,51565,51566,51567,52857,53571,53572,53573,53574,53575,53576,53577,53578,53579,53580,53581,53582,53583,53584,53585,53586,53587,54631,54732,55973,55974,62141));
    private static final Set<Integer> VARPS=new HashSet<>(Arrays.asList(12643,12646,10994,11006,11018,11820,11051,11054,10986,11035));
    private static final Map<String,Integer> FLAGS=new LinkedHashMap<>();
    static {
        // CS2 15411 reads param9487: struct53444 = 0x0100f2bd, dynamic varbit62141.
        FLAGS.put("sanguine_offering",62141);
        FLAGS.put("ingenuity",34061); // CS15411 switch21+1+206 => getvarbit8719616.
        FLAGS.put("reprisal",32628); // CS15411(33650) reads8352768.
        FLAGS.put("onslaught",28754); // CS15411(31984) reads7361024.
        FLAGS.put("storm_shards",28747); // Both CS15411 cases31982/31983 read7359232.
        FLAGS.put("greater_flurry",41436);FLAGS.put("greater_fury",41437);FLAGS.put("greater_barge",41438);
        FLAGS.put("chaos_roar",51565);FLAGS.put("bladed_dive",35826);
        FLAGS.put("greater_ricochet",48719);FLAGS.put("greater_chain",48720);
        FLAGS.put("greater_concentrated_blast",49799);FLAGS.put("greater_sonic_wave",52857);
        FLAGS.put("magma_tempest",50371);FLAGS.put("corruption_blast",28743);FLAGS.put("corruption_shot",28742);
        FLAGS.put("divert",48721);FLAGS.put("limitless",34066);FLAGS.put("golden_touch",34065);FLAGS.put("greater_deaths_swiftness",51566);FLAGS.put("greater_sunshine",51567);
    }
    private Native950AbilityUnlockBindings(){}
    private static final class Sent {final Channel channel;final Map<Integer,Integer> values=new HashMap<>();Sent(Channel c){channel=c;}}
    private static Sent state(Player p){Object old=p.getTemporaryAttributtes().get(KEY);Sent s=old instanceof Sent?(Sent)old:null;
        if(s==null||s.channel!=p.getRealChannel()){s=new Sent(p.getRealChannel());p.getTemporaryAttributtes().put(KEY,s);}return s;}
    private static boolean live(Player p){return p!=null&&p.isNative950()&&p.getRealChannel()!=null&&p.getRealChannel().isActive()&&Cache.STORE!=null&&Cache.isFlatReadOnly();}
    /** Persistent codices only; the Necromancy expansion publishes its talent and command states. */
    public static void refresh(Player p){if(!live(p))return;verify();
        for(Map.Entry<String,Integer> flag:FLAGS.entrySet())bit(p,flag.getValue(),Native950AbilityUnlocks.has(p,flag.getKey())?1:0);
        bit(p,21067,Native950DefensiveAbilities.questUnlocked(p,"sacrifice",187)?1:0);
        // CS15411 switch21 +1 +offset254 => instruction276, getvarbit5393664.
        bit(p,21069,Native950DefensiveAbilities.questUnlocked(p,"transfigure",187)?1:0);
        bit(p,22464,Native950IceAsylum.unlocked(p)?1:0);
    }
    public static void bit(Player p,int id,int value){
        if(!BITS.contains(id))throw new IllegalArgumentException("Unbound ability varbit "+id);
        if(value<0||value>(id==53587?3:1))throw new IllegalArgumentException("Invalid ability unlock value "+value);
        if(!live(p))return;verify();p.getVarsManager().setVarBit(id,value);Sent s=state(p);Integer previous=s.values.put(id,value);
        if(previous==null||previous!=value)s.channel.write(Native950Packets.varbitSmall(id,value));
    }
    public static void varp(Player p,int id,int value){
        if(!VARPS.contains(id)||value<0||value>(id==10986?12:id==11035?5:1))throw new IllegalArgumentException("Unbound ability morph "+id+"="+value);
        if(!live(p))return;verify();p.getVarsManager().setVar(id,value);Sent s=state(p);Integer previous=s.values.put(65536+id,value);
        if(previous==null||previous!=value)s.channel.write(Native950Packets.varp(id,value));
    }
    public static void meleeRecast(Player p,int stage){varp(p,12643,stage==1?1:0);varp(p,12646,stage==2?1:0);}
    public static synchronized void verify(){
        if(Cache.STORE==null||!Cache.isFlatReadOnly())throw new IllegalStateException("Ability bindings require the paired 950 cache");
        if(verified==Cache.STORE)return;Properties pins=new Properties();
        try(InputStream in=Native950AbilityUnlockBindings.class.getResourceAsStream(PINS)){
            if(in==null)throw new IllegalStateException("Missing ability binding pins");pins.load(in);
        }catch(java.io.IOException e){throw new IllegalStateException(e);}
        if(!"950".equals(pins.getProperty("revision")))throw new IllegalStateException("Wrong ability binding revision");
        Set<Integer> checked=new HashSet<>();int scripts=0;
        for(String key:pins.stringPropertyNames()){
            int dot=key.indexOf('.');if(dot<0)continue;int id=Integer.parseInt(key.substring(dot+1));byte[] raw;
            if(key.startsWith("script.")){raw=Cache.STORE.getIndexes()[12].getFile(id,0);scripts++;}
            else if(key.startsWith("varbit.")){raw=Cache.STORE.getIndexes()[2].getFile(69,id);checked.add(id);}
            else if(key.startsWith("struct."))raw=Cache.STORE.getIndexes()[22].getFile(id>>5,id&31);
            else if(key.startsWith("item."))raw=Cache.STORE.getIndexes()[19].getFile(id>>8,id&255);
            else throw new IllegalStateException("Unknown ability binding pin "+key);
            if(raw==null||!pins.getProperty(key).equals(sha(raw)))throw new IllegalStateException("Changed ability binding "+key);
        }
        if(scripts!=6||!checked.equals(BITS))throw new IllegalStateException("Incomplete ability binding evidence");
        if(com.rs.cache.loaders.GeneralRequirementMap.getMap(53444).getIntValue(9487)!=0x0100f2bd)throw new IllegalStateException("Changed Sanguine offering unlock reference");
        verified=Cache.STORE;
    }
    private static String sha(byte[] data){try{StringBuilder out=new StringBuilder();for(byte b:MessageDigest.getInstance("SHA-256").digest(data))out.append(String.format("%02x",b&255));return out.toString();}
        catch(java.security.NoSuchAlgorithmException e){throw new AssertionError(e);}}
}
