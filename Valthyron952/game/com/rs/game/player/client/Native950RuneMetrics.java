package com.rs.game.player.client;

import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.cache.loaders.ItemDefinitions;
import com.rs.network.protocol.modern950.Native950Packets;
import com.rs.network.protocol.modern950.Native950TelemetryPackets;
import com.rs.network.protocol.modern950.Native950Actions.InterfaceAction;
import java.io.*;
import java.util.*;

/** Local RuneMetrics: authoritative XP/combat/loot observations, never fabricated historical records. */
public final class Native950RuneMetrics {
    public static final int TAG=28;
    private static final Map<Player,State> STATES=new WeakHashMap<>();
    // enum9734 row names, in native RuneMetrics order (not Skills numeric order).
    static final int[] SKILLS={0,2,4,6,1,3,5,16,15,17,12,20,14,13,10,7,11,8,9,18,19,22,21,23,24,25,26,27,28};
    static final int LIMIT=32;
    static final long VALID_ROWS=(1L<<33)-1, DEFAULT_ROWS=1L|(1L<<31)|(1L<<32);
    static final class State {
        final double[] baseline=new double[29];final long[] xp=new long[29];
        long elapsed,damage,kills,deaths,maxHit,dropsValue;boolean paused;
        long selectedRows=DEFAULT_ROWS,hiddenRows,suppressedRows,combatStart,wealthStart;
        final long[] xpReset=new long[31],xpResetTime=new long[31];boolean layoutDirty=true;int popupFace;
        final LinkedHashMap<Integer,Integer> drops=new LinkedHashMap<>();int ticks;boolean dirty=true, saveWarning, lootMode, sent;int menu,page,popup;
        final LinkedHashMap<Integer,Integer> looted=new LinkedHashMap<>();
    }
    private Native950RuneMetrics(){}
    static State state(Player p){return p==null?null:STATES.get(p);}
    public static void bootstrap(Player p){
        if(com.rs.cache.Cache.isFlatReadOnly())verify();
        State s=decode(Native950FeatureState.stored(p).get(TAG));
        for(int i=0;i<s.baseline.length;i++)s.baseline[i]=p.getSkills().getXp(i);
        STATES.put(p,s);
        // Enable local metrics; rates below are calculated by the authoritative session clock.
        p.getRealChannel().write(Native950Packets.varp(5883,1));
        // Interval0 carries server-computed rates; interval1 asks CS2 to compute them again.
        p.getRealChannel().write(Native950Packets.varp(5884,0));
        p.getRealChannel().write(Native950Packets.varbitSmall(30615,1));
        p.getRealChannel().write(Native950Packets.varbitSmall(29537,s.lootMode?0:1));
        p.getRealChannel().write(Native950Packets.varc(5153,1));
        publish(p,s);
        p.getRealChannel().write(Native950Packets.runClientScript(12305,0));
    }
    public static void close(Player p){State s=state(p);if(s!=null){observe(p,s);save(p,s);}STATES.remove(p);}
    public static void tick(Player p){
        State s=state(p);if(s==null)return;
        observe(p,s);
        if(!s.paused)s.elapsed=add(s.elapsed,600);
        if(++s.ticks%10==0){save(p,s);if(s.dirty||s.ticks%50==0){publish(p,s);s.dirty=false;}}
    }
    private static void observe(Player p,State s){
        for(int skill=0;skill<29;skill++){
            double now=p.getSkills().getXp(skill),delta=now-s.baseline[skill];s.baseline[skill]=now;
            if(!s.paused&&delta>0&&Double.isFinite(delta)){s.xp[skill]=add(s.xp[skill],Math.round(delta*10));s.dirty=true;int key=skillKey(skill);long bit=1L<<key;
                if((s.selectedRows&bit)==0&&(s.suppressedRows&bit)==0&&Long.bitCount(s.selectedRows&~s.hiddenRows&0x7fffffffL)<6){s.selectedRows|=bit;s.layoutDirty=true;}}
        }
    }
    public static void damage(Player p,int engineHp){State s=state(p);if(s==null||s.paused||engineHp<0)return;long lp=(long)engineHp*10;s.damage=add(s.damage,lp);s.maxHit=Math.max(s.maxHit,lp);s.dirty=true;}
    public static void kill(Player p){State s=state(p);if(s!=null&&!s.paused){s.kills=add(s.kills,1);s.dirty=true;}}
    public static void death(Player p){State s=state(p);if(s!=null&&!s.paused){s.deaths=add(s.deaths,1);s.dirty=true;}}
    /** Called only after the floor item was created successfully, not while merely rolling a table. */
    public static void drop(Player p,int id,int amount){
        State s=state(p);if(s==null||s.paused||id<0||amount<=0)return;
        Integer before=s.drops.remove(id);s.drops.put(id,clamp((before==null?0L:before.longValue())+amount));
        while(s.drops.size()>LIMIT)s.drops.remove(s.drops.keySet().iterator().next());
        int value=Math.max(0,ItemDefinitions.getItemDefinitions(id).getValue());s.dropsValue=add(s.dropsValue,(long)value*amount);s.dirty=true;
    }
    public static void opened(Player p,int menu,int page){State s=state(p);if(s==null)return;s.menu=menu;s.page=page;s.popup=0;if(menu!=8)return;publish(p,s);
        if(page==3)p.getRealChannel().write(Native950Packets.interfaceEvents(1735,3,-1,-1,2));
        if(page==1)arm(p,1681);
    }
    public static void closed(Player p,int menu,int page){State s=state(p);if(s!=null&&s.menu==menu&&s.page==page){s.menu=-1;s.page=-1;s.popup=0;}}
    public static void pickup(Player p,int id,int amount){State s=state(p);if(s==null||s.paused||id<0||amount<=0)return;Integer before=s.looted.remove(id);s.looted.put(id,clamp((before==null?0L:before)+amount));while(s.looted.size()>LIMIT)s.looted.remove(s.looted.keySet().iterator().next());s.dirty=true;}
    private static boolean mounted(Player p,int face){return (face==1681||face==1588)&&p.getInterfaceManager().getInterfaceParentId(face)!=-1;}
    private static boolean ready(Player p,State s){return s!=null&&p.isNative950()&&p.isActive()&&!p.hasFinished()&&!p.isDead()&&!p.isLocked()&&!p.closeInterfaceLocked&&p.getRealChannel()!=null&&p.getRealChannel().isActive();}
    private static boolean allowed(Player p,int face,int component,int slot){return p.getControlerManager().processButtonClick(face,component,slot,-1,com.rs.network.packet.PacketRepository.ACTION_BUTTON1_PACKET);}
    private static void arm(Player p,int face){
        int[] labels=face==1681?new int[]{30,24,18}:new int[]{27,21,15};
        for(int label:labels)p.getRealChannel().write(Native950Packets.interfaceEvents(face,label,0,30,2|64|128|512|1024));
        if(face==1681){for(int c:new int[]{49,56,63})p.getRealChannel().write(Native950Packets.interfaceEvents(face,c,-1,-1,6));for(int c:new int[]{71,78})p.getRealChannel().write(Native950Packets.interfaceEvents(face,c,-1,-1,2));}
    }
    /** Script11495 supplies label parents;11497 creates exactly one child per stored display row,
     * even when hidden. These are telemetry column ordinals in packet185 terminology. */
    static int rowGroup(int face,int component){int offset=face==1681?3:face==1588?0:-100;return component==27+offset?1:component==21+offset?2:component==15+offset?3:0;}
    static int[] xpRows(State s){int n=Long.bitCount(s.selectedRows&~s.hiddenRows&0x7fffffffL);int[] keys=new int[n];int at=0;for(int key=0;key<=30;key++)if(shown(s,key))keys[at++]=key;return keys;}
    static boolean shown(State s,int key){return key>=0&&key<=32&&(s.selectedRows&~s.hiddenRows&(1L<<key))!=0;}
    static boolean addRow(State s,int key){if(key<0||key>32)return false;long bit=1L<<key;boolean change=!shown(s,key);s.selectedRows|=bit;s.hiddenRows&=~bit;s.suppressedRows&=~bit;s.layoutDirty|=change;return true;}
    static boolean rowAction(State s,int key,int option){if(!shown(s,key))return false;long bit=1L<<key;
        if(option==6){s.hiddenRows|=bit;s.suppressedRows|=bit;s.layoutDirty=true;return true;}
        if(option==7){s.selectedRows&=~bit;s.hiddenRows&=~bit;s.suppressedRows|=bit;s.layoutDirty=true;return true;}
        if(option==9){if(key<=30){s.xpReset[key]=xpTotal(s,key);s.xpResetTime[key]=s.elapsed;}else if(key==32){s.damage=s.kills=s.deaths=s.maxHit=0;s.combatStart=s.elapsed;}else {s.dropsValue=0;s.wealthStart=s.elapsed;}s.dirty=true;return true;}
        return false;
    }
    static int keyForRow(State s,int group,int ordinal){if(ordinal<0)return -1;if(group==1){int[] keys=xpRows(s);return ordinal<keys.length?keys[ordinal]:-1;}return ordinal==1&&shown(s,group==2?32:31)?(group==2?32:31):-1;}
    public static boolean handle(Player p,InterfaceAction a){
        State s=state(p);if(s==null||a.itemId()!=-1)return false;
        if(a.interfaceId()==1477&&a.componentId()==897&&s.popup!=0){
            int popup=s.popup,owner=s.popupFace;s.popup=0;
            if(a.option()!=1||!ready(p,s))return true;
            if(popup==1&&s.menu==8&&s.page==3){if(a.slot()<0||a.slot()>1)return true;s.lootMode=a.slot()==0;p.getRealChannel().write(Native950Packets.varbitSmall(29537,a.slot()));save(p,s);publish(p,s);return true;}
            if(popup==2&&mounted(p,owner)&&allowed(p,owner,78,a.slot())&&ready(p,s)){if(addRow(s,a.slot())){save(p,s);publish(p,s);}return true;}return true;
        }
        if(s.menu==8&&s.page==3&&a.interfaceId()==1735&&a.componentId()==3&&a.option()==1&&a.slot()==-1){if(ready(p,s)){s.popup=1;s.popupFace=1735;p.getRealChannel().write(Native950Packets.interfaceEvents(1477,897,0,1,2));}return true;}
        int face=a.interfaceId();if(face!=1681&&face!=1588)return false;
        if(!ready(p,s)||!mounted(p,face))return true;
        int group=rowGroup(face,a.componentId());
        if(group!=0){int key=keyForRow(s,group,a.slot());if(key<0)return true;
            // Pin/unpin is authored client-local in12598; do not reset that state with a grid resend.
            if(a.option()==1)return true;
            if(!allowed(p,face,a.componentId(),a.slot())||!ready(p,s)||!mounted(p,face))return true;
            observe(p,s);if(a.option()==10)reset(p,s);else if(!rowAction(s,key,a.option()))return true;save(p,s);publish(p,s);return true;
        }
        if(face!=1681||a.slot()!=-1||(a.option()!=1&&a.option()!=2))return false;
        if(!allowed(p,face,a.componentId(),-1)||!ready(p,s)||!mounted(p,face))return true;
        switch(a.componentId()){
            case 78:if(a.option()!=1)return true;s.popup=2;s.popupFace=face;p.getRealChannel().write(Native950Packets.interfaceEvents(1477,897,0,32,2));return true;
            case 49:case 71:reset(p,s);break;
            case 56:observe(p,s);s.paused=true;break;
            case 63:observe(p,s);s.paused=false;break;
            default:return false;
        }
        save(p,s);publish(p,s);return true;
    }
    private static void reset(Player p,State s){
        observe(p,s);Arrays.fill(s.xp,0);s.elapsed=s.damage=s.kills=s.deaths=s.maxHit=s.dropsValue=0;s.drops.clear();s.looted.clear();Arrays.fill(s.xpReset,0);Arrays.fill(s.xpResetTime,0);s.combatStart=s.wealthStart=0;
        p.getRealChannel().write(Native950Packets.runClientScript(12305,0));
    }
    private static void publish(Player p,State s){
        int[] columns=xpRows(s);int[][] cells=new int[columns.length][3];
        for(int i=0;i<columns.length;i++){int key=columns[i];long earned=Math.max(0,xpTotal(s,key)-s.xpReset[key]);cells[i][0]=clamp(earned);cells[i][1]=rate(earned,Math.max(0,s.elapsed-s.xpResetTime[key]),3600000);cells[i][2]=Integer.MIN_VALUE;}
        // ETA is absent: this server has no authoritative XP target. Negative seconds render '<1m'.
        Native950TelemetryPackets.Grid xp=new Native950TelemetryPackets.Grid(1,columns,new int[]{1,2,4},cells);
        //12280 hides group2/3 key0: it is the native graph source.12285 maps visible key1
        //to Combat/Wealth. Retain key0 even when the summary is hidden or removed.
        int[] combatColumns=shown(s,32)?new int[]{0,1}:new int[]{0},wealthColumns=shown(s,31)?new int[]{0,1}:new int[]{0};
        int[] combatValues={clamp(s.damage),clamp(s.damage),rate(s.damage,Math.max(0,s.elapsed-s.combatStart),60000),clamp(s.maxHit),clamp(s.kills),clamp(s.deaths)};
        int[] wealthValues={clamp(s.dropsValue),clamp(s.dropsValue),clamp(s.dropsValue),rate(s.dropsValue,Math.max(0,s.elapsed-s.wealthStart),3600000)};
        int[][] combatCells=new int[combatColumns.length][],wealthCells=new int[wealthColumns.length][];
        Arrays.fill(combatCells,combatValues);Arrays.fill(wealthCells,wealthValues);
        Native950TelemetryPackets.Grid combat=new Native950TelemetryPackets.Grid(2,combatColumns,new int[]{22,15,17,11,13,21},combatCells);
        Native950TelemetryPackets.Grid wealth=new Native950TelemetryPackets.Grid(3,wealthColumns,new int[]{36,31,33,35},wealthCells);
        // The graph's cumulative XP feed remains complete even when a skill row is hidden or reset.
        int[] graphColumns=new int[31];int[][] graphCells=new int[31][1];for(int key=0;key<=30;key++){graphColumns[key]=key;graphCells[key][0]=clamp(xpTotal(s,key));}
        Native950TelemetryPackets.Grid[] grids={xp,combat,wealth,new Native950TelemetryPackets.Grid(4,graphColumns,new int[]{1},graphCells)};
        p.getRealChannel().write(s.sent&&!s.layoutDirty?Native950TelemetryPackets.values(grids):Native950TelemetryPackets.full(grids));s.sent=true;s.layoutDirty=false;
        Map<Integer,Integer> shown=s.lootMode?s.looted:s.drops;
        int[] ids=new int[shown.size()],amounts=new int[ids.length];int at=0;
        for(Map.Entry<Integer,Integer> e:shown.entrySet()){ids[at]=e.getKey();amounts[at++]=e.getValue();}
        p.getRealChannel().write(Native950Packets.inventoryFull(787,false,ids,amounts));
        p.getRealChannel().write(Native950Packets.varc(5078,clamp(s.elapsed/20)));
        p.getRealChannel().write(Native950Packets.varp(5883,s.paused?0:1));
        if(p.getInterfaceManager().getInterfaceParentId(1588)!=-1)arm(p,1588);
        if(p.getInterfaceManager().getInterfaceParentId(1681)!=-1){arm(p,1681);p.getRealChannel().write(Native950Packets.runClientScript(11026,2));
            long seconds=s.elapsed/1000;p.getRealChannel().write(Native950Packets.interfaceText(1681,65,String.format("%02d:%02d:%02d",seconds/3600,seconds/60%60,seconds%60)));}
    }
    private static int skillKey(int skill){for(int i=0;i<SKILLS.length;i++)if(SKILLS[i]==skill)return i+1;return 0;}
    static long xpTotal(State s,int key){if(key>0&&key<30)return s.xp[SKILLS[key-1]];long n=0;for(int skill=0;skill<29;skill++)if(key==0||key==30&&(skill<=6||skill==Skills.SUMMONING||skill==Skills.NECROMANCY))n=add(n,s.xp[skill]);return n;}
    static int rate(long value,long milliseconds,int interval){if(milliseconds<=0||value<=0)return 0;double rate=(double)value*interval/milliseconds;return rate>=Integer.MAX_VALUE?Integer.MAX_VALUE:(int)rate;}
    static int clamp(long value){return (int)Math.max(0,Math.min(Integer.MAX_VALUE,value));}
    static long add(long a,long b){return b<=0?a:Long.MAX_VALUE-a<b?Long.MAX_VALUE:a+b;}
    private static void save(Player p,State s){
        try{byte[] data=encode(s);Native950FeatureState.capture(p).with(TAG,data);Native950FeatureState.put(p,TAG,data);s.saveWarning=false;}
        catch(IllegalArgumentException full){if(!s.saveWarning)System.err.println("[Valthyron952] RuneMetrics state cannot fit character feature envelope; live counters retained.");s.saveWarning=true;}
    }
    static byte[] encode(State s){try{ByteArrayOutputStream b=new ByteArrayOutputStream();DataOutputStream o=new DataOutputStream(b);o.writeByte(3);o.writeBoolean(s.paused);
        o.writeLong(s.elapsed);o.writeLong(s.damage);o.writeLong(s.kills);o.writeLong(s.deaths);o.writeLong(s.maxHit);o.writeLong(s.dropsValue);
        for(long x:s.xp)o.writeLong(x);o.writeByte(s.drops.size());for(Map.Entry<Integer,Integer> e:s.drops.entrySet()){o.writeInt(e.getKey());o.writeInt(e.getValue());}o.writeBoolean(s.lootMode);o.writeByte(s.looted.size());for(Map.Entry<Integer,Integer> e:s.looted.entrySet()){o.writeInt(e.getKey());o.writeInt(e.getValue());}
        o.writeLong(s.selectedRows);o.writeLong(s.hiddenRows);o.writeLong(s.suppressedRows);o.writeLong(s.combatStart);o.writeLong(s.wealthStart);int resets=0;for(int key=0;key<=30;key++)if(s.xpReset[key]!=0||s.xpResetTime[key]!=0)resets++;o.writeByte(resets);for(int key=0;key<=30;key++)if(s.xpReset[key]!=0||s.xpResetTime[key]!=0){o.writeByte(key);o.writeLong(s.xpReset[key]);o.writeLong(s.xpResetTime[key]);}return b.toByteArray();
    }catch(IOException impossible){throw new AssertionError(impossible);}}
    static State decode(byte[] data){State s=new State();if(data==null)return s;try{DataInputStream in=new DataInputStream(new ByteArrayInputStream(data));int version=in.readUnsignedByte();if(version<1||version>3)throw new IOException();s.paused=in.readBoolean();
        s.elapsed=nonnegative(in.readLong());s.damage=nonnegative(in.readLong());s.kills=nonnegative(in.readLong());s.deaths=nonnegative(in.readLong());s.maxHit=nonnegative(in.readLong());s.dropsValue=nonnegative(in.readLong());
        for(int i=0;i<29;i++)s.xp[i]=nonnegative(in.readLong());int n=in.readUnsignedByte();if(n>LIMIT)throw new IOException();for(int i=0;i<n;i++){int id=in.readInt(),amount=in.readInt();if(id<0||amount<=0||s.drops.put(id,amount)!=null)throw new IOException();}if(version>=2){s.lootMode=in.readBoolean();int count=in.readUnsignedByte();if(count>LIMIT)throw new IOException();for(int i=0;i<count;i++){int id=in.readInt(),amount=in.readInt();if(id<0||amount<=0||s.looted.put(id,amount)!=null)throw new IOException();}}if(version>=3){s.selectedRows=in.readLong();s.hiddenRows=in.readLong();s.suppressedRows=in.readLong();if(((s.selectedRows|s.hiddenRows|s.suppressedRows)&~VALID_ROWS)!=0||(s.hiddenRows&~s.selectedRows)!=0)throw new IOException();s.combatStart=nonnegative(in.readLong());s.wealthStart=nonnegative(in.readLong());if(s.combatStart>s.elapsed||s.wealthStart>s.elapsed)throw new IOException();int count=in.readUnsignedByte();if(count>31)throw new IOException();boolean[] seen=new boolean[31];for(int i=0;i<count;i++){int key=in.readUnsignedByte();if(key>30||seen[key])throw new IOException();seen[key]=true;s.xpReset[key]=nonnegative(in.readLong());s.xpResetTime[key]=nonnegative(in.readLong());if(s.xpReset[key]>xpTotal(s,key)||s.xpResetTime[key]>s.elapsed)throw new IOException();}}if(in.available()!=0)throw new IOException();return s;
    }catch(IOException|RuntimeException invalid){return new State();}}
    private static long nonnegative(long value)throws IOException{if(value<0)throw new IOException();return value;}
    private static Object verified;
    public static synchronized void verify(){
        if(verified==com.rs.cache.Cache.STORE&&verified!=null)return;
        if(!com.rs.cache.Cache.isFlatReadOnly())throw new IllegalStateException("RuneMetrics requires paired950 cache");
        try(InputStream in=Native950RuneMetrics.class.getResourceAsStream("/native950/runemetrics-950.properties")){
            Properties pins=new Properties();if(in==null)throw new IOException("Missing RuneMetrics pins");pins.load(in);
            for(String key:pins.stringPropertyNames()){
                String[] parts=key.split("\\.");byte[] raw=com.rs.cache.Cache.STORE.getIndexes()[Integer.parseInt(parts[0])].getFile(Integer.parseInt(parts[1]),Integer.parseInt(parts[2]));
                if(raw==null)throw new IOException("Missing "+key);
                StringBuilder hash=new StringBuilder();for(byte b:java.security.MessageDigest.getInstance("SHA-256").digest(raw))hash.append(String.format("%02x",b&255));
                if(!pins.getProperty(key).equals(hash.toString()))throw new IOException("Changed "+key);
            }
        }catch(Exception ex){throw new IllegalStateException("RuneMetrics cache verification failed",ex);}
        verified=com.rs.cache.Cache.STORE;
    }
}
