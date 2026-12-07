package com.rs.game.player.client;

import com.rs.game.player.Player;
import com.rs.game.tasks.WorldTask;
import com.rs.game.tasks.WorldTasksManager;
import com.rs.network.protocol.modern950.Native950Packets;
import io.netty.channel.Channel;
import java.io.*;
import java.util.*;

/** Current-cache Gameplay controls and a versioned character preference block.
 * Values use the native getter's raw domain (before checkbox inversion). */
public final class Native950GameSettings {
    public static final int TAG=240, VERSION=1;
    private static final Map<Integer,Control> ROWS=new LinkedHashMap<>(), STRUCTS=new LinkedHashMap<>();
    private static final Map<Integer,Map<Integer,Integer>> COLOURS=new HashMap<>();
    private static final Object PENDING=new Object(), PAGE_REFRESH=new Object();
    static {
        try(BufferedReader in=new BufferedReader(new InputStreamReader(
                Native950GameSettings.class.getResourceAsStream("/native950/game-settings-950.tsv"),"UTF-8"))) {
            for(String line;(line=in.readLine())!=null;) {
                if(line.isEmpty()||line.startsWith("#"))continue;
                Control c=new Control(line.split("\t",-1));
                if(ROWS.put(c.row,c)!=null)throw new IOException("Duplicate settings row "+c.row);
                STRUCTS.put(c.struct,c);
            }
        } catch(IOException|RuntimeException failure) {throw new ExceptionInInitializerError(failure);}
        try(BufferedReader in=new BufferedReader(new InputStreamReader(
                Native950GameSettings.class.getResourceAsStream("/native950/game-settings-colours-950.tsv"),"UTF-8"))) {
            for(String line;(line=in.readLine())!=null;) {
                if(line.isEmpty()||line.startsWith("#"))continue;String[] f=line.split("\t");
                COLOURS.computeIfAbsent(Integer.parseInt(f[0]),k->new HashMap<>()).put(Integer.parseInt(f[1]),Integer.parseInt(f[2]));
            }
        } catch(IOException|RuntimeException failure){throw new ExceptionInInitializerError(failure);}
    }
    private Native950GameSettings() { }
    static final class Control {
        final int row,struct,type,id,min,max,inverted;final String binding;final Set<Integer> choices=new HashSet<>();
        Control(String[] f) {
            if(f.length!=9)throw new IllegalArgumentException("Bad settings row");
            row=Integer.parseInt(f[0]);struct=Integer.parseInt(f[1]);type=Integer.parseInt(f[2]);binding=f[3];
            id=Integer.parseInt(f[4]);min=Integer.parseInt(f[5]);max=Integer.parseInt(f[6]);inverted=Integer.parseInt(f[7]);
            if(!"-".equals(f[8]))for(String v:f[8].split(","))choices.add(Integer.parseInt(v));
        }
        boolean supported() {return ("bit".equals(binding)||"varp".equals(binding)||"varc".equals(binding)||"slayer".equals(binding)||"compound".equals(binding))
                &&(type>=3&&type<=9||type>=1000&&type<=1002)&&struct!=6371&&struct!=41598&&struct!=41599;}
        boolean accepts(int value) {return (type==4||type==5||type==9)?choices.contains(value):value>=min&&value<=max;}
        boolean alias(Control other) {return id==other.id&&binding.equals(other.binding);}
    }
    private static final class Pending {
        final int row;final Channel owner;final byte[] expected;final long created=System.nanoTime();
        Pending(Player p,int row){this.row=row;owner=p.getRealChannel();expected=raw(p);}
    }
    static byte[] raw(Player p){return p==null?null:Native950FeatureState.stored(p).get(TAG);}
    static Map<Integer,Integer> decode(byte[] raw) {
        Map<Integer,Integer> values=new LinkedHashMap<>();if(raw==null)return values;
        try(DataInputStream in=new DataInputStream(new ByteArrayInputStream(raw))) {
            if(in.readUnsignedByte()!=VERSION)throw new IOException("Unknown gameplay preference version");
            int size=in.readUnsignedShort();if(size>1024||in.available()!=size*8)throw new IOException("Bad gameplay preference length");
            for(int i=0;i<size;i++) {
                int id=in.readInt(),value=in.readInt();Control c=STRUCTS.get(id);
                if(id<0||values.put(id,value)!=null||(c!=null&&!c.accepts(value)))throw new IOException("Invalid gameplay preference");
            }
            return values;
        } catch(IOException invalid) {throw new IllegalArgumentException("Saved gameplay preferences preserved",invalid);}
    }
    static byte[] encode(Map<Integer,Integer> values) {
        if(values.size()>1024)throw new IllegalArgumentException("Too many gameplay preferences");
        try(ByteArrayOutputStream bytes=new ByteArrayOutputStream();DataOutputStream out=new DataOutputStream(bytes)) {
            out.writeByte(VERSION);out.writeShort(values.size());
            for(Map.Entry<Integer,Integer> value:values.entrySet()){out.writeInt(value.getKey());out.writeInt(value.getValue());}
            return bytes.toByteArray();
        } catch(IOException impossible){throw new AssertionError(impossible);}
    }
    public static boolean has(Player p,int struct) {
        try{return saved(decode(raw(p)),struct)!=null;}catch(IllegalArgumentException invalid){return false;}
    }
    public static Integer savedValue(Player p,int struct) {
        try{return saved(decode(raw(p)),struct);}catch(IllegalArgumentException invalid){return null;}
    }
    private static Integer saved(Map<Integer,Integer> values,int struct) {
        Integer direct=values.get(struct);if(direct!=null)return direct;Control c=STRUCTS.get(struct);if(c==null)return null;
        for(Map.Entry<Integer,Integer> e:values.entrySet()){Control other=STRUCTS.get(e.getKey());if(other!=null&&c.alias(other))return e.getValue();}
        return null;
    }
    public static int get(Player p,int struct) {
        Control c=STRUCTS.get(struct);if(c==null)return 0;
        Integer owned=Native950CombatGameplaySettings.current(p,struct);if(owned!=null)return owned;
        Integer skill=Native950SkillSettings.current(p,struct);if(skill!=null)return skill;
        try{Integer value=saved(decode(raw(p)),struct);if(value!=null)return value;}catch(IllegalArgumentException ignored){/* Do not replace opaque saved bytes. */}
        Integer old=Native950DropSocialSettings.current(p,struct);if(old!=null)return old;
        Integer fallback=Native950DropSocialSettings.defaultValue(struct);if(fallback!=null)return fallback;
        if(struct==42836)return 1; // Preserve the existing visible stamina gauge for migrated characters.
        if(struct==48020)return 1; // Migrated ritual sites previously repaired partially used components too.
        int combatDefault=Native950CombatGameplaySettings.defaultValue(struct);
        if(combatDefault!=0)return combatDefault;
        Integer compound=Native950CompoundGameSettings.current(p,struct);if(compound!=null)return compound;
        if(p!=null&&p.getVarsManager()!=null&&com.rs.cache.Cache.STORE!=null) {
            if("bit".equals(c.binding))return p.getVarsManager().getBitValue(c.id);
            if("varp".equals(c.binding))return Math.max(c.min,p.getVarsManager().getValue(c.id));
        }
        return Native950InterfaceCameraSettings.nativeDefault(struct,Math.max(0,c.min));
    }
    public static boolean enabled(Player p,int struct) {Control c=STRUCTS.get(struct);return c!=null&&get(p,struct)!=c.inverted;}
    public static boolean set(Player p,int struct,int value) {
        return setValues(p,Collections.singletonMap(struct,value));
    }
    /** Commit related controls as one character-state update (for example, Turn Off loot beams). */
    public static boolean setAll(Player p,int[] structs,int value) {
        Map<Integer,Integer> values=new LinkedHashMap<>();
        for(int struct:structs)values.put(struct,value);
        return setValues(p,values);
    }
    private static boolean setValues(Player p,Map<Integer,Integer> values) {
        if(p==null||!p.isNative950()||p.getRealChannel()==null||!p.getRealChannel().isActive()
                ||values.isEmpty())return false;
        for(Map.Entry<Integer,Integer> e:values.entrySet()) {
            int struct=e.getKey(),value=e.getValue();Control c=STRUCTS.get(struct);
            if(c==null||!c.supported()||!c.accepts(value)||!Native950InterfaceCameraSettings.validate(struct,value))return false;
            if(!Native950CombatGameplaySettings.validate(p,struct,value)||!Native950DropSocialSettings.validate(p,struct,value)
                    ||!Native950SkillSettings.validate(p,struct,value)) {
                publish(p,c,get(p,struct));p.getRealChannel().write(Native950Packets.runClientScript(2929));return false;
            }
        }
        Map<Integer,Integer> oldValues=new LinkedHashMap<>();
        try {
            verify();
            Map<Integer,Integer> state=decode(raw(p));
            for(Map.Entry<Integer,Integer> e:values.entrySet()) {
                int struct=e.getKey(),value=e.getValue();Control c=STRUCTS.get(struct);
                if("bit".equals(c.binding)) {
                    com.rs.cache.loaders.VarBitDefinitions bit=com.rs.cache.loaders.VarBitDefinitions.getClientVarpBitDefinitions(c.id);
                    int mask=com.rs.game.player.VarsManager.masklookup[bit.endBit-bit.startBit];
                    if(mask>=0&&value>mask)return false;
                }
                oldValues.put(struct,get(p,struct));
                for(Iterator<Integer> it=state.keySet().iterator();it.hasNext();) {Control other=STRUCTS.get(it.next());if(other!=null&&c.alias(other))it.remove();}
                state.put(struct,value);
            }
            Native950FeatureState.put(p,TAG,encode(state));
        } catch(IllegalArgumentException|IllegalStateException invalid) {
            p.sendMessage("This setting could not be saved. Your existing preferences have been preserved.");return false;
        }
        close(p);
        for(Map.Entry<Integer,Integer> e:values.entrySet()) {
            int struct=e.getKey(),value=e.getValue(),old=oldValues.get(struct);
            publish(p,STRUCTS.get(struct),value);
            Native950CombatGameplaySettings.changed(p,struct,old,value);
            Native950DropSocialSettings.changed(p,struct,old,value);
            Native950SkillSettings.changed(p,struct,old,value);
        }
        // Script 2929 rebuilds every settings tickbox from the client's varbits. Those writes
        // are not visible to a script in this same batch, so an immediate rebuild paints the
        // previous tick and the box snaps back until the next click. Refresh on the next tick.
        refreshPage(p);
        for(Map.Entry<Integer,Integer> e:values.entrySet()) {
            Control c=STRUCTS.get(e.getKey());
            if(!e.getValue().equals(oldValues.get(e.getKey()))&&rebuildsHudFrames(c)) {
                Native950HudFrames.refreshAfterLayout(p);break;
            }
        }
        return true;
    }
    private static boolean rebuildsHudFrames(Control c) {
        // CS8418/8411: interface mode, theme, slim headers/borders and edit mode.
        return "bit".equals(c.binding)&&(c.id==27169||c.id==38842||c.id==22874||c.id==22875
                ||c.id==19924||c.id==19925||c.id==19928||c.id==20188||c.id==60446||c.id==60441)
                ||"varp".equals(c.binding)&&c.id==7624;
    }
    /** Caller authenticates the live mounted Gameplay page before admitting a row. */
    public static boolean select(Player p,int row) {
        close(p);Control c=ROWS.get(row);if(c==null||!c.supported()||c.type>=1000)return false;
        if(c.type==3){set(p,c.struct,get(p,c.struct)==0?1:0);return true;}
        p.getTemporaryAttributtes().put(PENDING,new Pending(p,row));return true;
    }
    public static boolean selection(Player p,int row,int value,boolean selected) {
        Control c=ROWS.get(row);if(c==null||!c.supported())return false;
        if(selected&&(c.type==4||c.type==5))set(p,c.struct,value);
        return true;
    }
    public static boolean value(Player p,int value) {
        Object pending=p.getTemporaryAttributtes().remove(PENDING);if(!(pending instanceof Pending))return false;
        Pending s=(Pending)pending;Control c=ROWS.get(s.row);
        if(c==null||c.type<4||c.type>8||s.owner!=p.getRealChannel()||System.nanoTime()-s.created>30000000000L||!Arrays.equals(s.expected,raw(p)))return false;
        // Native slider choices enumerate value-min, unlike enum dropdowns.
        if(c.type>=6&&c.type<=8)value+=c.min;
        return set(p,c.struct,value);
    }
    public static boolean colour(Player p,int index) {
        Object pending=p.getTemporaryAttributtes().remove(PENDING);if(!(pending instanceof Pending))return false;
        Pending s=(Pending)pending;Control c=ROWS.get(s.row);
        if(c==null||c.type!=9||s.owner!=p.getRealChannel()||System.nanoTime()-s.created>30000000000L||!Arrays.equals(s.expected,raw(p)))return false;
        Map<Integer,Integer> palette=COLOURS.get(c.struct);Integer colour=palette==null?null:palette.get(index);
        // CS18948/10403 stores the palette index; the client resolves its RGB.
        return colour!=null&&set(p,c.struct,index);
    }
    public static boolean number(Player p,int component) {
        int struct=component==29?41749:component==35?41750:component==41?41696:-1;
        if(struct<0)return false;
        Object before=p.getTemporaryAttributtes().get(PENDING);
        if(before instanceof Pending&&ROWS.get(((Pending)before).row).type>=1000)return true;
        Native950QuantityInput.verify();close(p);Control c=STRUCTS.get(struct);
        p.getTemporaryAttributtes().put(PENDING,new Pending(p,c.row));
        Channel channel=p.getRealChannel();channel.write(Native950Packets.openSub(1477,750,1418,true));
        channel.write(Native950Packets.openSub(1418,2,1469,true));channel.write(Native950Packets.hideInterface(1477,748,false));
        channel.write(Native950Packets.runClientScript(17396,struct==41696?"Minimum loot-beam value (1,000 to 1,000,000):"
                :struct==41749?"Buy warning value (at least 100,000):":"Sell warning value (at least 30,000):"));return true;
    }
    public static boolean count(Player p,long value) {
        Object before=p.getTemporaryAttributtes().get(PENDING);if(!(before instanceof Pending))return false;
        Pending s=(Pending)before;Control c=ROWS.get(s.row);if(c==null||c.type<1000)return false;
        close(p);
        if(s.owner==p.getRealChannel()&&System.nanoTime()-s.created<=30000000000L&&Arrays.equals(s.expected,raw(p))
                &&value>=c.min&&value<=c.max)set(p,c.struct,(int)value);
        return true;
    }
    /**
     * Rebuilds the open settings page once the varbits published in this click are visible.
     * Repeated clicks before that tick share one rebuild.
     */
    public static void refreshPage(Player p) {
        if(p==null||p.getRealChannel()==null||!p.getRealChannel().isActive())return;
        if(p.getTemporaryAttributtes().put(PAGE_REFRESH,Boolean.TRUE)!=null)return;
        final Channel owner=p.getRealChannel();
        WorldTasksManager.schedule(new WorldTask() {
            @Override public void run() {
                stop();
                p.getTemporaryAttributtes().remove(PAGE_REFRESH);
                if(p.getRealChannel()!=owner||!owner.isActive()||!p.isActive()||p.hasFinished())return;
                owner.write(Native950Packets.runClientScript(2929));
                owner.flush();
            }
        });
    }
    public static void close(Player p){
        if(p==null)return;Object old=p.getTemporaryAttributtes().remove(PENDING);
        if(old instanceof Pending) {
            Pending s=(Pending)old;Control c=ROWS.get(s.row);
            if(c!=null&&c.type>=1000&&s.owner==p.getRealChannel()&&s.owner.isActive()) {
                s.owner.write(Native950Packets.runClientScript(1548,Native950QuantityInput.MODE));
                s.owner.write(Native950Packets.closeSub(1418,2));s.owner.write(Native950Packets.closeSub(1477,750));
                s.owner.write(Native950Packets.hideInterface(1477,748,true));
            }
        }
    }
    public static void events(Channel channel,int mask) {
        for(Control c:ROWS.values())if(c.supported())channel.write(Native950Packets.interfaceEvents(365,19,c.row,c.row,
                mask==0?0:(c.type==4||c.type==5?2|(1<<24):2)));
        channel.write(Native950Packets.interfaceEvents(365,20,0,1000,mask));
        int largest=0;for(Map<Integer,Integer> palette:COLOURS.values())for(int index:palette.keySet())largest=Math.max(largest,index+1);
        channel.write(Native950Packets.interfaceEvents(365,0,0,largest-1,mask));
        for(int actor:new int[]{29,35,41})channel.write(Native950Packets.interfaceEvents(365,actor,-1,-1,mask));
    }
    private static void publish(Player p,Control c,int value) {
        if("bit".equals(c.binding)){p.getVarsManager().setVarBit(c.id,value);p.getRealChannel().write(Native950Packets.varbitLarge(c.id,value));}
        else if("varp".equals(c.binding)){p.getVarsManager().setVar(c.id,value);p.getRealChannel().write(Native950Packets.varp(c.id,value));}
        else if("varc".equals(c.binding))p.getRealChannel().write(Native950Packets.varcLarge(c.id,value));
        else if("slayer".equals(c.binding))Native950InterfaceCameraSettings.publishSlayer(p,value);
        else if("compound".equals(c.binding))Native950CompoundGameSettings.publish(p,c.struct,value);
    }
    public static void bootstrap(Player p) {
        if(p==null||p.getRealChannel()==null)return;
        try{
            verify();Map<Integer,Integer> state=decode(raw(p));
            Native950SkillSettings.bootstrap(p);Native950CombatGameplaySettings.bootstrap(p);
            for(int struct:new int[]{41545,41546,44944,41698,41696,41749,41750,42836,48020,1450,41544}) {
                Control c=STRUCTS.get(struct);publish(p,c,get(p,struct));
            }
            for(Map.Entry<Integer,Integer> e:state.entrySet()){Control c=STRUCTS.get(e.getKey());if(c!=null&&c.supported())publish(p,c,get(p,c.struct));}
        }
        catch(IllegalArgumentException|IllegalStateException invalid){p.sendMessage("Saved gameplay preferences are unavailable and have been preserved.");}
    }
    public static void verify(){Native950QuestPinFile.verify("/native950/game-settings-950-pins.properties");Native950InterfaceCameraSettings.verifyCacheBindings();Native950CompoundGameSettings.verify();}
}
