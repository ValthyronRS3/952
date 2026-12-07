package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.rs3.RS3ClientScriptMap;
import com.rs.game.player.Player;
import io.netty.channel.Channel;
import com.rs.network.protocol.modern950.Native950Actions.InterfaceAction;
import com.rs.network.protocol.modern950.Native950Packets;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.*;

/** Authored music grid and unlock bitmaps; the session owner remains the only audio writer. */
public final class Native950MusicUi {
    public static final int INTERFACE=187,ROOT=1477,HOST=312,GRID=4;
    private static final Object KEY=new Object();
    private static final int[] BITMAPS={37,38,39,40,41,42,43,44,45,46,47,48,49,50,51,52,53,54,55,56,57,58,59,60,61,62,63,-1,64,65,66,67,68,69,70,71,3551,3691,4263,5019,5868,6221,6448,6920,7035,7923,8282,8661,9681,10620,11995};
    private static final Map<Integer,Row> ROWS=load();
    private static Object verifiedStore;
    private static final Map<Integer,Boolean> AVAILABLE=new HashMap<>();
    private Native950MusicUi() { }
    static final class Row {
        final int id,archive,varp,bit;final String name;
        Row(String[] f){id=Integer.parseInt(f[0]);archive=Integer.parseInt(f[1]);varp=Integer.parseInt(f[2]);bit=Integer.parseInt(f[3]);name=f[4];}
        boolean free(){return varp==-1;}
    }
    private static final class State {
        final Native950RegionMusic music;
        final Native950MusicPlaylist playlist;
        final Channel channel;final Thread owner=Thread.currentThread();
        final Map<Integer,Integer> sent=new HashMap<>();
        int count=-1,track=Integer.MIN_VALUE,loop=Integer.MIN_VALUE;
        State(Player p,Native950RegionMusic music){this.music=Objects.requireNonNull(music);channel=p.getRealChannel();playlist=new Native950MusicPlaylist(p,music);}
    }
    private static Map<Integer,Row> load() {
        Map<Integer,Row> rows=new TreeMap<>();
        try(InputStream raw=Native950MusicUi.class.getResourceAsStream("/native950/music-ui-950.tsv")) {
            if(raw==null)throw new IOException("Missing music UI catalog");
            BufferedReader in=new BufferedReader(new InputStreamReader(raw,StandardCharsets.UTF_8));String line;
            while((line=in.readLine())!=null) {
                if(line.isEmpty()||line.startsWith("#"))continue;String[] f=line.split("\t",-1);
                if(f.length!=5)throw new IOException("Invalid music row");Row r=new Row(f);
                if(r.id<0||r.id>1624||r.archive<0||r.bit!=(r.id&31)||r.varp!=BITMAPS[r.id/32]||r.free()!=(r.id/32==27)||rows.put(r.id,r)!=null)
                    throw new IOException("Invalid music identity "+r.id);
            }
            if(rows.size()!=1400)throw new IOException("Incomplete music UI catalog");
        }catch(IOException e){throw new IllegalStateException(e);}
        return Collections.unmodifiableMap(rows);
    }
    public static void attach(Player p,Native950RegionMusic owner){p.getTemporaryAttributtes().put(KEY,new State(p,owner));}
    public static void close(Player p){if(p!=null)p.getTemporaryAttributtes().remove(KEY);}
    private static State state(Player p){if(p==null)return null;Object s=p.getTemporaryAttributtes().get(KEY);return s instanceof State?(State)s:null;}
    public static void bootstrap(Player p) {
        State s=state(p);if(s==null||p.getRealChannel()==null)return;verify();
        // Page selection remains an authored client-local control.
        p.getRealChannel().write(Native950Packets.varc(1077,0));
        p.getRealChannel().write(Native950Packets.openSub(ROOT,HOST,INTERFACE,true));
        p.getInterfaceManager().registerNativeOpen(INTERFACE,ROOT,HOST);
        p.getRealChannel().write(Native950Packets.interfaceEvents(INTERFACE,GRID,0,3249,58));
        p.getRealChannel().write(Native950Packets.interfaceEvents(INTERFACE,12,0,99,38));
        p.getRealChannel().write(Native950Packets.interfaceEvents(INTERFACE,12,100,199,4));
        for(int component:new int[]{7,14,15,17,21,23})
            p.getRealChannel().write(Native950Packets.interfaceEvents(INTERFACE,component,-1,-1,2));
        for(int component:new int[]{16,20})
            p.getRealChannel().write(Native950Packets.interfaceEvents(INTERFACE,component,-1,-1,0));
        for(int component:new int[]{16,21,23})p.getRealChannel().write(Native950Packets.hideInterface(INTERFACE,component,false));
        // The distinct shuffle-all catalog control has no authored server state binding yet.
        p.getRealChannel().write(Native950Packets.hideInterface(INTERFACE,20,true));
        s.count=-1;s.track=Integer.MIN_VALUE;s.loop=Integer.MIN_VALUE;s.sent.clear();refresh(p);
    }
    static Map<Integer,Integer> bitmapValues(Player p) {
        Map<Integer,Integer> values=new TreeMap<>();
        for(Row row:ROWS.values())if(!row.free())values.put(row.varp,0);
        for(int id:Native950MusicPlayer.snapshot(p)) {
            Row row=ROWS.get(id);if(row!=null&&!row.free())values.put(row.varp,values.get(row.varp)|(1<<row.bit));
        }
        return values;
    }
    public static void refresh(Player p) {
        State s=state(p);if(s==null||p.getRealChannel()==null||p.getInterfaceManager().getInterfaceParentId(INTERFACE)!=((ROOT<<16)|HOST))return;
        int count=Native950MusicPlayer.count(p);
        if(s.count!=count) {
            for(Map.Entry<Integer,Integer> e:bitmapValues(p).entrySet())if(!e.getValue().equals(s.sent.get(e.getKey()))) {
                p.getVarsManager().setVar(e.getKey(),e.getValue());
                p.getRealChannel().write(Native950Packets.varp(e.getKey(),e.getValue()));s.sent.put(e.getKey(),e.getValue());
            }
            s.count=count;
        }
        for(Map.Entry<Integer,Integer> e:s.playlist.values().entrySet())if(!e.getValue().equals(s.sent.get(e.getKey()))) {
            p.getVarsManager().setVar(e.getKey(),e.getValue());
            p.getRealChannel().write(Native950Packets.varp(e.getKey(),e.getValue()));s.sent.put(e.getKey(),e.getValue());
        }
        if(s.loop!=s.playlist.loopId()) {
            s.loop=s.playlist.loopId();p.getRealChannel().write(Native950Packets.varc(6348,s.loop>=0?1:0));
        }
        if(s.track!=s.music.trackId()) {
            p.getRealChannel().write(Native950Packets.interfaceText(INTERFACE,7,s.music.trackName()));
            s.track=s.music.trackId();
        }
    }
    private static boolean ready(Player p,State s) {
        return s!=null&&p!=null&&p.isNative950()&&p.isActive()&&!p.hasFinished()&&!p.isLocked()
                &&s.owner==Thread.currentThread()&&p.getRealChannel()==s.channel&&s.channel!=null&&s.channel.isActive()
                &&!s.music.isClosed()&&state(p)==s&&p.getInterfaceManager().getInterfaceParentId(INTERFACE)==((ROOT<<16)|HOST);
    }
    static Row row(int id){return ROWS.get(id);}
    static List<Integer> playlist(Player p){State s=state(p);return s==null?Collections.emptyList():s.playlist.snapshot();}
    public static boolean handle(Player p,InterfaceAction a) {
        if(a.interfaceId()!=INTERFACE)return false;State s=state(p);
        if(!ready(p,s)||a.itemId()!=-1)return true;
        int component=a.componentId(),slot=a.slot(),op=a.option(),id=-1;
        if(component==GRID) {
            if(slot<0||slot>3249||!(op==3||op==4||((slot&1)==0&&(op==1||op==5))))return true;
            id=slot/2;
        } else if(component==12) {
            if(slot<0||slot>=200||!(op==2||(slot<100&&(op==1||op==5))))return true;
            id=s.playlist.at(slot%100);if(id<0)return true;
        } else {
            if(slot!=-1||op!=1||!(component==7||component==14||component==15||component==17||component==21||component==23))return true;
            if(component==7||component==23)id=s.music.trackId();
        }
        Row row=id<0?null:ROWS.get(id);if(id>=0&&row==null)return true;
        if(row!=null&&(!row.free()&&!Native950MusicPlayer.isUnlocked(p,id))) {p.sendMessage("You have not unlocked that music track.");return true;}
        if(row!=null&&!available(row)){p.sendMessage("That music track is unavailable.");return true;}
        if(!p.getControlerManager().processButtonClick(INTERFACE,component,slot,-1,Native950ActionRouter.packetIdFor(op))||!ready(p,s))return true;
        if(row!=null&&!row.free()&&!Native950MusicPlayer.isUnlocked(p,id))return true;
        if((component==7||component==23)&&id!=s.music.trackId())return true;
        if(component==GRID) {
            if(op==1)s.playlist.play(id,false);else if(op==3)s.playlist.add(id);else if(op==4)s.playlist.remove(id);else s.playlist.loop(id);
        } else if(component==12) {
            // A controller may have changed the playlist while processing the input.
            if(s.playlist.at(slot%100)!=id)return true;
            if(op==1)s.playlist.play(id,true);else if(op==2)s.playlist.remove(id);else s.playlist.loop(id);
        } else switch(component) {
            case 7:s.playlist.add(id);break;case 14:s.playlist.toggle();break;
            case 15:s.playlist.clear();break;case 17:s.playlist.shuffle();break;
            case 21:s.playlist.skip();break;case 23:s.playlist.loop(id);break;default:break;
        }
        refresh(p);return true;
    }
    static boolean available(Row row) {
        Boolean known=AVAILABLE.get(row.archive);if(known!=null)return known;
        boolean exists=false;
        try {
            if(Cache.STORE.getIndexes()[40].archiveExists(row.archive)) {
                byte[] bytes=Cache.STORE.getIndexes()[40].getMainFile().getArchiveData(row.archive);
                exists=bytes!=null&&bytes.length>5;
            }
        }catch(RuntimeException missing){exists=false;}
        AVAILABLE.put(row.archive,exists);return exists;
    }
    public static synchronized void verify() {
        if(verifiedStore==Cache.STORE&&verifiedStore!=null)return;
        if(!Cache.isFlatReadOnly())throw new IllegalStateException("Music UI requires paired950 cache");
        Properties pins=new Properties();
        try {
            for(String resource:new String[]{"music-ui-950.properties","music-playlist-950.properties"})try(InputStream in=Native950MusicUi.class.getResourceAsStream("/native950/"+resource)) {
                if(in==null)throw new IOException("Missing music pins "+resource);pins.load(in);
            }
            for(String key:pins.stringPropertyNames()) {
                String[] f=key.split("\\.");byte[] raw=Cache.STORE.getIndexes()[Integer.parseInt(f[0])].getFile(Integer.parseInt(f[1]),Integer.parseInt(f[2]));
                if(raw==null)throw new IOException("Missing music UI asset "+key);
                StringBuilder hash=new StringBuilder();for(byte b:MessageDigest.getInstance("SHA-256").digest(raw))hash.append(String.format("%02x",b&255));
                if(!pins.getProperty(key).equals(hash.toString()))throw new IOException("Changed music UI asset "+key);
            }
        }catch(Exception e){throw new IllegalStateException("Music UI cache verification failed",e);}
        RS3ClientScriptMap names=RS3ClientScriptMap.getMap(1345),archives=RS3ClientScriptMap.getMap(1351),hidden=RS3ClientScriptMap.getMap(1350);
        for(Row row:ROWS.values())if(!row.name.equals(names.getStringValue(row.id))||row.archive!=archives.getIntValue(row.id)||hidden.getIntValue(row.id)!=0)
            throw new IllegalStateException("Music catalog drift "+row.id);
        AVAILABLE.clear();verifiedStore=Cache.STORE;
    }
}
