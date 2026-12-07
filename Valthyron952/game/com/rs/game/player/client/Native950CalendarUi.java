package com.rs.game.player.client;

import com.rs.game.player.Player;
import com.rs.network.protocol.modern950.Native950Packets;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import io.netty.channel.Channel;

/** Calendar's native date and empty local-event slots. No retail event rewards are implied. */
public final class Native950CalendarUi {
    private static final int[] EVENTS={7419,7454,7489,7524,7559,7594,7629,7664,7699,7734,7808,7843,7878,7913,7948,7983,8018,8053,8088,8123};
    private static final String UI="native950.calendar.ui";
    private static final class State {
        final Thread owner=Thread.currentThread(); final Channel channel; int settle=3;
        State(Player p){channel=p.getRealChannel();}
    }
    private Native950CalendarUi(){}
    static int runeDay(LocalDate utcDate){return Math.toIntExact(ChronoUnit.DAYS.between(LocalDate.of(2002,2,27),utcDate));}
    static int weekStart(LocalDate utcDate){return runeDay(utcDate)-utcDate.getDayOfWeek().getValue()+1;}
    private static boolean mounted(Player p){return p!=null&&p.isNative950()&&p.isActive()&&!p.hasFinished()&&p.getRealChannel()!=null&&p.getRealChannel().isActive()&&p.getInterfaceManager().getInterfaceParentId(1284)==((1448<<16)|3);}
    public static void opened(Player p,int menu,int page){
        if(p==null)return;
        p.getTemporaryAttributtes().remove(UI);
        if(menu!=3||page!=1||!mounted(p))return;
        verify();State s=new State(p);p.getTemporaryAttributtes().put(UI,s);
        publish(p);
    }
    /** One post-load refresh lets native queued VARP/VARC changes settle before calendar CS2 reads them.
     * Never continuously reset the displayed week: Previous/Next/Today remain native controls. */
    public static void tick(Player p){
        if(p==null)return;Object value=p.getTemporaryAttributtes().get(UI);if(!(value instanceof State))return;
        State s=(State)value;
        if(s.owner!=Thread.currentThread()||s.channel!=p.getRealChannel()||!mounted(p)){p.getTemporaryAttributtes().remove(UI);return;}
        if(s.settle>0&&--s.settle==0)refresh(p,true);
    }
    private static void publish(Player p){
        LocalDate date=LocalDate.now(ZoneOffset.UTC);int day=runeDay(date);
        //12477 selects3079 in game and6601 in lobby;15113 bounds the client's day against it.
        for(int id:new int[]{3079,6601}){p.getVarsManager().setVar(id,day);p.getRealChannel().write(Native950Packets.varp(id,day));}
        //18916's20 optional event-row identities must be -1; zero means a real DB row.
        for(int id:EVENTS)p.getRealChannel().write(Native950Packets.varc(id,-1));
        //18958 stores the Monday in VARC7418. Send it explicitly before the non-resetting18883
        //refresh; invoking18867(1) in the same batch as date VARPs can read their previous zero.
        p.getRealChannel().write(Native950Packets.varc(7418,weekStart(date)));
        refresh(p,false);
    }
    private static void refresh(Player p,boolean settled){
        //After the initial variables are committed,18958 can safely use15113 and perform the
        //same current-week initialization as the native Today button.
        p.getRealChannel().write(settled?Native950Packets.runClientScript(18867,1):Native950Packets.runClientScript(18883));
        //18908 creates event cards under29. Cached retail events are not local server events.
        //Hiding only this container preserves weekday headings, category rows and week navigation.
        p.getRealChannel().write(Native950Packets.hideInterface(1284,29,true));
        p.getRealChannel().write(Native950Packets.interfaceText(1284,34,"Local calendar. No server events are currently scheduled."));
    }
    private static Object verified;
    public static synchronized void verify(){
        if(verified==com.rs.cache.Cache.STORE&&verified!=null)return;
        if(!com.rs.cache.Cache.isFlatReadOnly())throw new IllegalStateException("Calendar requires paired950 cache");
        try(java.io.InputStream in=Native950CalendarUi.class.getResourceAsStream("/native950/calendar-950.properties")){
            java.util.Properties pins=new java.util.Properties();if(in==null)throw new java.io.IOException("Missing Calendar pins");pins.load(in);
            for(String key:pins.stringPropertyNames()){
                String[] parts=key.split("\\.");byte[] raw=com.rs.cache.Cache.STORE.getIndexes()[Integer.parseInt(parts[0])].getFile(Integer.parseInt(parts[1]),Integer.parseInt(parts[2]));
                if(raw==null)throw new java.io.IOException("Missing "+key);StringBuilder hash=new StringBuilder();
                for(byte b:java.security.MessageDigest.getInstance("SHA-256").digest(raw))hash.append(String.format("%02x",b&255));
                if(!pins.getProperty(key).equals(hash.toString()))throw new java.io.IOException("Changed "+key);
            }
        }catch(Exception e){throw new IllegalStateException("Calendar cache verification failed",e);}
        verified=com.rs.cache.Cache.STORE;
    }
}
