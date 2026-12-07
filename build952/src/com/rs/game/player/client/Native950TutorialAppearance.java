package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.WorldTile;
import com.rs.game.player.Player;
import com.rs.game.player.GlobalPlayerUpdater;
import com.rs.network.packet.PacketRepository;
import com.rs.network.protocol.modern950.Native950Actions.InterfaceAction;
import com.rs.network.protocol.modern950.Native950Packets;
import io.netty.channel.Channel;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.*;
import java.util.function.BooleanSupplier;

/** Original950 Design your hero (1420). Preview is detached until the authored Done control. */
public final class Native950TutorialAppearance {
    public static final int INTERFACE=1420;
    private static final Object KEY=new Object();
    private static Object verifiedStore;
    private static Catalog catalog;
    private Native950TutorialAppearance(){}
    static final class Style {
        final int gender,tab,ordinal,kit,arms,wrists;
        Style(String[] f){gender=n(f[1]);tab=n(f[2]);ordinal=n(f[3]);kit=n(f[4]);arms=n(f[5]);wrists=n(f[6]);}
    }
    static final class State {
        final Thread owner=Thread.currentThread();final Channel channel;final WorldTile origin;
        final Object controller;final BooleanSupplier eligible;final Runnable completed;
        final Native950Save.Appearance original;final int[] kits,colours;
        boolean male;int tab,revision;boolean committing,modeOpen;
        State(Player p,BooleanSupplier e,Runnable c){channel=p.getRealChannel();origin=new WorldTile(p);controller=p.getControlerManager().getControler();eligible=e;completed=c;original=appearance(p);male=original.male;kits=original.bodyKits();colours=original.colours();}
    }
    private static Native950Save.Appearance appearance(Player p){return new Native950Save.Appearance(p.getAppearence().isMale(),p.getAppearence().getColoursCopy(),p.getAppearence().getBodyStyleCopy());}
    private static boolean live(Player p){return p!=null&&p.isNative950()&&p.isActive()&&!p.hasFinished()&&!p.isDead()&&p.getRealChannel()!=null&&p.getRealChannel().isActive();}
    static State view(Player p){Object x=p==null?null:p.getTemporaryAttributtes().get(KEY);return x instanceof State?(State)x:null;}
    public static boolean isOpen(Player p){return view(p)!=null&&p.getInterfaceManager().getWindowsPane()==INTERFACE;}
    private static boolean current(Player p,State s){return s!=null&&!s.committing&&s.owner==Thread.currentThread()&&view(p)==s&&isOpen(p)&&live(p)&&p.getRealChannel()==s.channel&&p.getX()==s.origin.getX()&&p.getY()==s.origin.getY()&&p.getPlane()==s.origin.getPlane()&&p.getNextWorldTile()==null&&p.getControlerManager().getControler()==s.controller&&s.original.equals(appearance(p))&&s.eligible.getAsBoolean();}
    /** Completion must re-bootstrap the ordinary1477 game root, then advance durable tutorial state. */
    public static boolean open(Player p,BooleanSupplier eligible,Runnable completed){
        if(!live(p)||eligible==null||completed==null||!eligible.getAsBoolean())return false;
        verify();p.stopAll(true,true,true);
        if(!live(p)||!eligible.getAsBoolean())return false;
        State s=new State(p,eligible,completed);p.getTemporaryAttributtes().put(KEY,s);defaults(s,s.male);
        //1420 is authored as a full-window interface. Legacy1477:848 now belongs to an unrelated actionbar.
        p.getInterfaceManager().setWindowsPane(INTERFACE);s.channel.write(Native950Packets.openTop(INTERFACE));
        publish(p,s);s.channel.write(Native950Packets.runClientScript(7936,1));
        for(int id:new int[]{50,51,58,71,75,79,83,87,91,105,113,122,132})arm(s,id,-1,-1,2);
        // Client7869 creates direct ordinal style children and even palette children.
        arm(s,98,0,32,2);arm(s,130,0,47,2);
        // No account-name service, website, logout or unimplemented Ironman restrictions are implied.
        for(int id:new int[]{3,150,163,179,180,181,194})arm(s,id,-1,-1,0);
        s.channel.write(Native950Packets.hideInterface(INTERFACE,56,false));
        s.channel.write(Native950Packets.hideInterface(INTERFACE,147,true));
        s.channel.flush();return true;
    }
    private static void arm(State s,int component,int from,int to,int mask){s.channel.write(Native950Packets.interfaceEvents(INTERFACE,component,from,to,mask));}
    public static boolean handle(Player p,InterfaceAction a){
        if(a.interfaceId()==798)return modeHandle(p,a);
        if(a.interfaceId()!=INTERFACE)return false;
        State s=view(p);boolean valid=current(p,s);
        if(a.componentId()==50||a.componentId()==51||a.componentId()==58)trace(p,a,valid,s);
        if(!valid||a.option()!=1||a.itemId()!=-1)return true;
        if(s.modeOpen)return true;
        int component=a.componentId(),slot=a.slot();Style style=null;Integer colour=null;int tab=tab(component);
        boolean fixed=component==58||component==50||component==51||component==105||component==113||component==122||component==132||tab>=0;
        if(fixed&&slot!=-1)return true;
        if(component==98){style=catalog.style(s.male,s.tab,slot);if(style==null)return true;}
        else if(component==130){if(slot<0||(slot&1)!=0)return true;colour=catalog.colour(s.tab,slot/2);if(colour==null)return true;}
        else if(!fixed)return true;
        if(tab==5&&!s.male)return true;
        int revision=s.revision;
        if(!p.getControlerManager().processButtonClick(INTERFACE,component,slot,-1,PacketRepository.ACTION_BUTTON1_PACKET))return true;
        if(!current(p,s)||s.revision!=revision)return true;
        if(component==58){modeOpen(p,s);return true;}
        if(component==50||component==51){commit(p,s);return true;}
        if(component==105||component==113){boolean male=component==113;if(s.male!=male){defaults(s,male);if(!male&&s.tab==5)s.tab=1;}}
        else if(component==132)randomise(s);
        else if(tab>=0)s.tab=tab;
        else if(component==122)s.tab=0;
        else if(style!=null)apply(s,style);
        else if(colour!=null)s.colours[colourIndex(s.tab)]=colour;
        s.revision++;publish(p,s);return true;
    }
    /** Keep the final controls observable even though creation bypasses the ordinary interface logger. */
    private static void trace(Player p,InterfaceAction a,boolean valid,State s){
        System.out.println("[Valthyron952] Tutorial appearance control "+a.interfaceId()+":"+a.componentId()
                +" option="+a.option()+" slot="+a.slot()+" item="+a.itemId()+" current="+valid
                +" modeOpen="+(s!=null&&s.modeOpen)+" root="+(p==null?-1:p.getInterfaceManager().getWindowsPane()));
    }
    private static int tab(int component){switch(component){case 91:return 0;case 87:return 1;case 83:return 2;case 79:return 3;case 75:return 4;case 71:return 5;default:return -1;}}
    private static int colourIndex(int tab){return tab==0?4:tab==1||tab==5?0:tab-1;}
    private static void apply(State s,Style style){int part=style.tab==1?0:style.tab==2?2:style.tab==3?5:style.tab==4?6:1;s.kits[part]=style.kit;if(style.tab==2){s.kits[3]=style.arms;s.kits[4]=style.wrists;}}
    private static void defaults(State s,boolean male){s.male=male;Arrays.fill(s.kits,-1);for(int tab=1;tab<=5;tab++){Style style=catalog.style(male,tab,0);if(style!=null)apply(s,style);}for(int tab=0;tab<5;tab++)s.colours[colourIndex(tab)]=catalog.colour(tab,0);}
    private static void randomise(State s){for(int tab=1;tab<=5;tab++){List<Style> rows=catalog.styles[s.male?0:1][tab];if(!rows.isEmpty())apply(s,rows.get(com.rs.utils.Utils.random(rows.size())));}for(int tab=0;tab<5;tab++){List<Integer> rows=catalog.colours[tab];s.colours[colourIndex(tab)]=rows.get(com.rs.utils.Utils.random(rows.size()));}}
    private static void publish(Player p,State s){
        for(int i=0;i<7;i++)s.channel.write(Native950Packets.varc(1008+i,s.kits[i]));
        for(int i=0;i<5;i++)s.channel.write(Native950Packets.varc(1015+i,s.colours[i]));
        s.channel.write(Native950Packets.varc(6883,s.colours[0]));
        s.channel.write(Native950Packets.varc(3687,s.male?0:1));
        s.channel.write(Native950Packets.appearancePreview(s.male,s.kits,s.colours));
        // Force a different previous tab so7894 rebuilds selected rows after a server-authoritative preview.
        s.channel.write(Native950Packets.varc(3482,-1));s.channel.write(Native950Packets.runClientScript(7894,s.tab,0));
    }
    /** Original798 account-type child. Standard is the only supported server ruleset. */
    private static void modeOpen(Player p,State s){
        Native950QuestPinFile.verify("/native950/tutorial-game-mode-950.properties");
        s.modeOpen=true;modeVars(p,s);
        s.channel.write(Native950Packets.openSub(INTERFACE,186,798,true));p.getInterfaceManager().registerNativeOpen(798,INTERFACE,186);
        s.channel.write(Native950Packets.hideInterface(INTERFACE,186,false));s.channel.write(Native950Packets.runClientScript(15585));
        for(int id:new int[]{6,7,12,51})s.channel.write(Native950Packets.interfaceEvents(798,id,-1,-1,2));
        for(int id:new int[]{22,32,33})s.channel.write(Native950Packets.interfaceEvents(798,id,-1,-1,0));
        s.channel.write(Native950Packets.interfaceText(798,25,"Ironman (unavailable)"));
        s.channel.write(Native950Packets.interfaceText(798,37,"Hardcore Ironman (unavailable)"));
        s.channel.write(Native950Packets.interfaceText(798,80,"Group Ironman (unavailable)"));
        s.channel.write(Native950Packets.interfaceText(798,27,"This server currently supports Standard accounts."));
        s.channel.write(Native950Packets.interfaceText(798,39,"This server currently supports Standard accounts."));
        s.channel.write(Native950Packets.interfaceText(798,82,"This server currently supports Standard accounts."));s.channel.flush();
    }
    private static void modeVars(Player p,State s){for(int id:new int[]{25406,49039,56619}){p.getVarsManager().setVarBit(id,0);s.channel.write(Native950Packets.varbitLarge(id,0));}}
    private static boolean modeHandle(Player p,InterfaceAction a){
        State s=view(p);boolean valid=current(p,s);trace(p,a,valid,s);
        if(!valid||!s.modeOpen||p.getInterfaceManager().getInterfaceParentId(798)!=((INTERFACE<<16)|186)||a.option()!=1||a.slot()!=-1||a.itemId()!=-1)return true;
        int id=a.componentId();if(id!=6&&id!=7&&id!=12&&id!=51)return true;
        if(!p.getControlerManager().processButtonClick(798,id,-1,-1,PacketRepository.ACTION_BUTTON1_PACKET)||!current(p,s)||!s.modeOpen||p.getInterfaceManager().getInterfaceParentId(798)!=((INTERFACE<<16)|186))return true;
        modeVars(p,s);if(id==12){s.channel.write(Native950Packets.runClientScript(15585));s.channel.flush();}else modeClose(p,s);return true;
    }
    private static void modeClose(Player p,State s){
        if(!s.modeOpen)return;s.modeOpen=false;
        if(p.getInterfaceManager().getInterfaceParentId(798)==((INTERFACE<<16)|186)){p.getInterfaceManager().unregisterNativeOpen(798);if(p.getRealChannel()==s.channel&&s.channel.isActive()){s.channel.write(Native950Packets.closeSub(INTERFACE,186));s.channel.write(Native950Packets.hideInterface(INTERFACE,186,true));s.channel.flush();}}
    }
    private static void commit(Player p,State s){
        if(!current(p,s))return;s.committing=true;GlobalPlayerUpdater look=p.getAppearence();long withheld=look.getNative950WithheldBodies();
        try{
            Native950Save.Appearance next=new Native950Save.Appearance(s.male,s.colours,s.kits);look.restoreLook(next.male,next.colours(),next.bodyKits());look.generateAppearenceData();
            if(look.getNative950WithheldBodies()!=withheld)throw new IllegalStateException("Unrenderable creation appearance");
            p.getTemporaryAttributtes().remove(KEY);s.completed.run();
        }catch(RuntimeException failure){look.restoreLook(s.original.male,s.original.colours(),s.original.bodyKits());look.generateAppearenceData();if(p.getInterfaceManager().getWindowsPane()==INTERFACE){s.committing=false;p.getTemporaryAttributtes().put(KEY,s);}throw failure;}
    }
    /** Logout or admission retirement. Does not mark creation complete or overwrite a replacement root. */
    public static void close(Player p){State s=view(p);if(s==null||s.owner!=Thread.currentThread())return;modeClose(p,s);p.getTemporaryAttributtes().remove(KEY);}
    public static void tick(Player p){State s=view(p);if(s!=null&&!current(p,s))close(p);}
    private static int n(String x){return Integer.parseInt(x);}
    private static final class Catalog {
        final List<Style>[][] styles=new List[2][6];final List<Integer>[] colours=new List[6];
        Catalog()throws IOException{for(int g=0;g<2;g++)for(int t=0;t<6;t++)styles[g][t]=new ArrayList<>();for(int t=0;t<6;t++)colours[t]=new ArrayList<>();
            try(BufferedReader r=new BufferedReader(new InputStreamReader(Native950TutorialAppearance.class.getResourceAsStream("/native950/tutorial-appearance-950.tsv"),StandardCharsets.UTF_8))){String l;int count=0;while((l=r.readLine())!=null){if(l.isEmpty()||l.startsWith("#"))continue;String[] f=l.split("\t");if(f[0].equals("style")){Style s=new Style(f);List<Style> rows=styles[s.gender][s.tab];if(s.ordinal!=rows.size())throw new IOException("Creation ordinal");rows.add(s);}else{List<Integer> rows=colours[n(f[1])];if(n(f[2])!=rows.size())throw new IOException("Creation palette");rows.add(n(f[3]));}count++;}if(count!=306)throw new IOException("Incomplete creation catalogue");}}
        Style style(boolean male,int tab,int ordinal){if(tab<0||tab>=6||ordinal<0)return null;List<Style> x=styles[male?0:1][tab];return ordinal<x.size()?x.get(ordinal):null;}
        Integer colour(int tab,int row){if(tab<0||tab>=6||row<0)return null;List<Integer>x=colours[tab];return row<x.size()?x.get(row):null;}
    }
    public static synchronized void verify(){if(verifiedStore==Cache.STORE&&verifiedStore!=null)return;if(!Cache.isFlatReadOnly())throw new IllegalStateException("Creation requires paired950 cache");
        Properties pins=new Properties();int changed952=0;try(InputStream in=Native950TutorialAppearance.class.getResourceAsStream("/native950/tutorial-appearance-950.properties")){if(in==null)throw new IOException("Missing creation pins");pins.load(in);for(String k:pins.stringPropertyNames()){String[] f=k.split("\\.");byte[] raw;try{raw=Cache.STORE.getIndexes()[n(f[0])].getFile(n(f[1]),n(f[2]));}catch(RuntimeException unreadable){if(!Lenient952.lenient())throw unreadable;raw=null;}if(raw==null){if(!Lenient952.lenient())throw new IOException("Missing "+k);changed952++;continue;}StringBuilder hash=new StringBuilder();for(byte b:MessageDigest.getInstance("SHA-256").digest(raw))hash.append(String.format("%02x",b&255));if(!pins.getProperty(k).equals(hash.toString())){if(!Lenient952.lenient())throw new IOException("Changed "+k);changed952++;}}if(changed952>0)System.out.println("[Valthyron952] character creator: "+changed952+" of "+pins.size()+" pinned files differ from 950; opening it with the 950 catalogue and the 952 component ids (Root952.creator952).");catalog=new Catalog();verifiedStore=Cache.STORE;}catch(Exception e){System.out.println("[Valthyron952] character creator unavailable: "+e);e.printStackTrace(System.out);throw new IllegalStateException("Creation cache validation failed",e);}}
}

