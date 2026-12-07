package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.NPCDefinitions;
import com.rs.game.World;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.GlobalPlayerUpdater;
import com.rs.network.packet.PacketRepository;
import com.rs.network.protocol.modern950.Native950Actions.InterfaceAction;
import com.rs.network.protocol.modern950.Native950Packets;
import com.rs.utils.Utils;
import io.netty.channel.Channel;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.*;

/** Hairdresser's current Appearance page; only independently proved ordinary styles. */
public final class Native950Hairdresser {
    public static final int INTERFACE=1311;
    private static final int PARENT=(1448<<16)|3;
    private static final int[] OWNED_BITS={673,674,678,687,688,40127};
    private static final Object STATE=new Object();
    private static Object verifiedStore;
    private static Catalog catalog;
    private Native950Hairdresser() { }
    private static final class Style {
        final int gender,category,ordinal,kit;
        Style(String[] f){gender=Integer.parseInt(f[1]);category=Integer.parseInt(f[2]);ordinal=Integer.parseInt(f[3]);kit=Integer.parseInt(f[4]);}
        int parent(){return category==1?173:category==2?174:175;}
    }
    private static int category(int component) {
        switch(component){case 148:return 1;case 149:return 2;case 150:return 3;case 151:return 4;case 169:return 22;default:return -1;}
    }
    private static final class State {
        final NPC npc;final Channel channel;final Thread owner=Thread.currentThread();final Native950Navigation navigation;
        final Native950Save.Appearance original;final boolean male;final int[] kits,colours;final int[] originalBits=new int[OWNED_BITS.length];
        final long opened=Utils.currentTimeMillis();int selected=-1,revision;
        State(Player p,NPC n,Native950Navigation nav){npc=n;channel=p.getRealChannel();navigation=nav;original=appearance(p);male=original.male;kits=original.bodyKits();colours=original.colours();for(int i=0;i<OWNED_BITS.length;i++)originalBits[i]=p.getVarsManager().getBitValue(OWNED_BITS[i]);}
    }
    private static Native950Save.Appearance appearance(Player p){return new Native950Save.Appearance(p.getAppearence().isMale(),p.getAppearence().getColoursCopy(),p.getAppearence().getBodyStyleCopy());}
    public static boolean handles(NPC npc,int option){return npc!=null&&npc.getId()==598&&"Hair-cut".equals(npc.getNative950MenuOption(option));}
    private static boolean available(Player p) {
        long now=Utils.currentTimeMillis();return p!=null&&p.isNative950()&&p.isActive()&&!p.hasFinished()&&!p.isDead()&&!p.isLocked()
                &&p.getRealChannel()!=null&&p.getRealChannel().isActive()&&!p.closeInterfaceLocked&&!p.isNative950ForceMovementActive()
                &&p.getNextForceMovement()==null&&p.getNextWorldTile()==null&&!p.hasTeleported()&&p.getLunarDelay()<now
                &&!p.getEmotesManager().isDoingEmote()&&!p.isUnderCombat(10)&&p.getAttackingDelay()+10000<=now;
    }
    private static boolean near(Player p,NPC n){return n!=null&&!n.hasFinished()&&!n.isDead()&&!n.isCantInteract()&&World.getNPCs().get(n.getIndex())==n&&p.getPlane()==n.getPlane()&&p.withinDistance(n,3);}
    public static boolean interact(Player p,NPC npc,int option,Native950Navigation navigation,Runnable cleanup) {
        if(!handles(npc,option)||!available(p)||!near(p,npc))return false;
        // r6 systemsui: Transcript:Hairdresser has no equipment condition ("Yes, please." opens Appearance).
        verify();cleanup.run();p.stopAll(true,true,true);
        if(!available(p)||!near(p,npc))return true;
        State s=new State(p,npc,navigation);
        bit(p,673,1);bit(p,678,0);bit(p,687,0);bit(p,688,0);bit(p,40127,0);
        p.getTemporaryAttributtes().put(STATE,s);
        navigation.openHairdresser();
        if(!navigation.isPage(1,4)||p.getInterfaceManager().getInterfaceParentId(INTERFACE)!=PARENT){retire(p);return true;}
        initialize(p,s);return true;
    }
    /** Ribbon Appearance uses the same detached preview and checked Apply as the NPC. */
    public static void opened(Player p,Native950Navigation navigation,int menu,int page){
        if(menu!=1||page!=4||p.getTemporaryAttributtes().get(STATE) instanceof State||!available(p))return;
        verify();State s=new State(p,null,navigation);p.getTemporaryAttributtes().put(STATE,s);
        bit(p,673,1);bit(p,678,0);bit(p,687,0);bit(p,688,0);bit(p,40127,0);
        p.getRealChannel().write(Native950Packets.runClientScript(6455,1));initialize(p,s);
    }
    private static void initialize(Player p,State s){
        for(Style style:catalog.styles)if(style.gender==(s.male?0:1)){
            // Script6466 pads3 children but creates2 per row; filtering changes the offset.
            int first=style.ordinal*3;
            arm(p,style.parent(),first,first+2,2);arm(p,195,first,first+2,2);
            if(style.category<3&&style.kit==s.kits[0])s.selected=style.ordinal;
        }
        for(int component:new int[]{148,149,150,151,169})if(s.male||(component!=150&&component!=151))arm(p,component,-1,0,2);
        arm(p,504,0,49,0);for(int i=0;i<25;i++)arm(p,504,i*2,i*2,2);
        arm(p,478,-1,-1,2);arm(p,487,-1,-1,2);
        p.getRealChannel().write(Native950Packets.hideInterface(INTERFACE,509,true));
        p.getRealChannel().write(Native950Packets.hideInterface(INTERFACE,510,true));
        publish(p,s);
    }
    private static void bit(Player p,int id,int value){p.getVarsManager().setVarBit(id,value);p.getRealChannel().write(value>=0&&value<=255?Native950Packets.varbitSmall(id,value):Native950Packets.varbitLarge(id,value));}
    private static void arm(Player p,int component,int from,int to,int mask){p.getRealChannel().write(Native950Packets.interfaceEvents(INTERFACE,component,from,to,mask));}
    public static boolean isOpen(Player p){return p!=null&&p.getTemporaryAttributtes().get(STATE) instanceof State&&p.getInterfaceManager().getInterfaceParentId(INTERFACE)==PARENT&&((State)p.getTemporaryAttributtes().get(STATE)).navigation.isPage(1,4);}
    private static boolean current(Player p,State s){return isOpen(p)&&p.getTemporaryAttributtes().get(STATE)==s&&s.owner==Thread.currentThread()&&p.getRealChannel()==s.channel&&available(p)&&(s.npc==null||near(p,s.npc))&&s.original.equals(appearance(p));}
    public static boolean handle(Player p,InterfaceAction a) {
        // The shared face also serves Animations/Titles/Pets; claim it only while
        // this NPC-owned Appearance transaction exists.
        if(a.interfaceId()!=INTERFACE||!(p.getTemporaryAttributtes().get(STATE) instanceof State))return false;
        if(a.option()!=1||a.itemId()!=-1)return true;
        State s=(State)p.getTemporaryAttributtes().get(STATE);if(s.owner!=Thread.currentThread())return true;
        if(!current(p,s)){close(p);return true;}
        int component=a.componentId(),category=category(component);Style style=null;
        boolean fixed=component==478||component==487;
        if(category>=0){if((a.slot()!=-1&&a.slot()!=0)||(!s.male&&(category==3||category==4)))return true;}
        else if(fixed){if(a.slot()!=-1)return true;}
        else if(component==504){if(a.slot()<0||a.slot()>48||(a.slot()&1)!=0)return true;}
        else {
            if(a.slot()<0)return true;
            for(Style candidate:catalog.styles)if(candidate.gender==(s.male?0:1)&&candidate.ordinal==a.slot()/3&&(component==candidate.parent()||component==195)){style=candidate;break;}
            if(style==null)return true;
        }
        int revision=s.revision;
        if(!p.getControlerManager().processButtonClick(INTERFACE,component,a.slot(),-1,PacketRepository.ACTION_BUTTON1_PACKET))return true;
        if(!current(p,s)||s.revision!=revision){if(p.getTemporaryAttributtes().get(STATE)==s)close(p);return true;}
        if(category>=0){
            //6465 installs7492 on the static header; its dynamic Select child needs this response.
            //10993 preserves the preview and returns immediately for the already-selected category.
            s.revision++;p.getRealChannel().write(Native950Packets.runClientScript(7492,category));return true;
        }
        if(component==478){commit(p,s);return true;}
        if(component==487){
            System.arraycopy(s.original.bodyKits(),0,s.kits,0,s.kits.length);System.arraycopy(s.original.colours(),0,s.colours,0,s.colours.length);s.selected=-1;
            // Native6481 owns the yellow overlay through these three varcs;
            //7488 resets them to -1 when resetting the Appearance page.
            for(int id:new int[]{1964,1965,1966})p.getRealChannel().write(Native950Packets.varc(id,-1));
            p.getRealChannel().write(Native950Packets.hideInterface(INTERFACE,196,true));
        }
        else if(component==504)s.colours[0]=catalog.colours[a.slot()/2];
        else {s.kits[style.category==3?1:0]=style.kit;s.selected=style.ordinal;}
        s.revision++;publish(p,s);
        if(style!=null){
            //6481 retains a raw child, which can become another row after client-only filtering.
            //Keep the current outline, but let the next7491 rebuild hide its nonportable anchor.
            //Native CC_FIND returns false for child-1 without looking up an actor.
            p.getRealChannel().write(Native950Packets.varc(1965,-1));
        }
        return true;
    }
    private static void publish(Player p,State s) {
        // Current6455/3503 uses varc1968 for head view;674 gates palette state.
        bit(p,674,s.selected<0?0:s.selected);bit(p,687,0);bit(p,688,0);
        p.getRealChannel().write(Native950Packets.varc(1968,1));
        p.getRealChannel().write(Native950Packets.varc(2017,s.colours[0]));
        p.getRealChannel().write(Native950Packets.varc(2018,s.colours[0]));
        for(int i=0;i<7;i++)p.getRealChannel().write(Native950Packets.varc(1008+i,s.kits[i]));
        for(int i=0;i<5;i++)p.getRealChannel().write(Native950Packets.varc(1015+i,s.colours[i]));
        p.getRealChannel().write(Native950Packets.appearancePreview(s.male,s.kits,s.colours));
        p.getRealChannel().write(Native950Packets.runClientScript(6443,0,0,10,200,1,1));
        p.getRealChannel().write(Native950Packets.runClientScript(6875));
        boolean clean=Arrays.equals(s.kits,s.original.bodyKits())&&Arrays.equals(s.colours,s.original.colours());
        p.getRealChannel().write(Native950Packets.hideInterface(INTERFACE,472,clean));
    }
    private static void commit(Player p,State s) {
        Native950Save.Appearance next=new Native950Save.Appearance(s.male,s.colours,s.kits);GlobalPlayerUpdater look=p.getAppearence();long withheld=look.getNative950WithheldBodies();
        try{look.restoreLook(next.male,next.colours(),next.bodyKits());look.generateAppearenceData();}
        catch(RuntimeException failure){look.restoreLook(s.original.male,s.original.colours(),s.original.bodyKits());look.generateAppearenceData();throw failure;}
        if(look.getNative950WithheldBodies()!=withheld){look.restoreLook(s.original.male,s.original.colours(),s.original.bodyKits());look.generateAppearenceData();p.sendMessage("That hairstyle could not be applied.");return;}
        close(p);
    }
    public static void closed(Player p,int menu,int page){if(menu==1&&page==4)retire(p);}
    public static boolean closeModal(Player p){if(!isOpen(p))return false;if(Utils.currentTimeMillis()-((State)p.getTemporaryAttributtes().get(STATE)).opened>=1500)close(p);return true;}
    public static void close(Player p){State s=retire(p);if(s!=null&&s.navigation.isPage(1,4)&&p.getInterfaceManager().getInterfaceParentId(INTERFACE)==PARENT)s.navigation.close();}
    private static State retire(Player p) {
        if(p==null)return null;Object value=p.getTemporaryAttributtes().get(STATE);if(!(value instanceof State))return null;
        State s=(State)value;if(s.owner!=Thread.currentThread())return null;boolean owned=isOpen(p);p.getTemporaryAttributtes().remove(STATE);
        if(!owned||p.getRealChannel()!=s.channel||!s.channel.isActive())return null;
        for(int i=0;i<OWNED_BITS.length;i++)bit(p,OWNED_BITS[i],s.originalBits[i]);
        {Native950Save.Appearance a=appearance(p);s.channel.write(Native950Packets.appearancePreview(a.male,a.bodyKits(),a.colours()));}
        p.getAppearence().generateAppearenceData();s.channel.write(Native950Packets.runClientScript(8389));return s;
    }
    private static final class Catalog {
        final List<Style> styles=new ArrayList<>();final int[] colours=new int[25];
        Catalog()throws IOException {
            int palette=0;try(BufferedReader r=new BufferedReader(new InputStreamReader(Native950Hairdresser.class.getResourceAsStream("/native950/hairdresser-950.tsv"),StandardCharsets.UTF_8))) {
                String line;while((line=r.readLine())!=null){if(line.startsWith("#")||line.isEmpty())continue;String[] f=line.split("\t");
                    if(f[0].equals("style"))styles.add(new Style(f));
                    else if(f[0].equals("colour")){int row=Integer.parseInt(f[1]);if(row!=palette++)throw new IOException("Noncontiguous hair palette");colours[row]=Integer.parseInt(f[2]);}
                    else throw new IOException("Unknown hair row");
                }
            }
            if(styles.size()!=95||palette!=25)throw new IOException("Incomplete hair catalogue");
        }
    }
    public static synchronized void verify() {
        if(verifiedStore==Cache.STORE&&verifiedStore!=null)return;if(!Cache.isFlatReadOnly())throw new IllegalStateException("Hairdresser requires paired950 cache");
        Properties pins=new Properties();try(InputStream in=Native950Hairdresser.class.getResourceAsStream("/native950/hairdresser-950.properties")) {
            if(in==null)throw new IllegalStateException("Missing hairdresser pins");pins.load(in);
            for(String key:pins.stringPropertyNames()){String[] f=key.split("\\.");byte[] raw=Cache.STORE.getIndexes()[Integer.parseInt(f[0])].getFile(Integer.parseInt(f[1]),Integer.parseInt(f[2]));
                if(raw==null)throw new IllegalStateException("Missing hairdresser asset "+key);StringBuilder hash=new StringBuilder();for(byte b:MessageDigest.getInstance("SHA-256").digest(raw))hash.append(String.format("%02x",b&255));
                if(!pins.getProperty(key).equals(hash.toString()))throw new IllegalStateException("Changed hairdresser asset "+key);
            }
            catalog=new Catalog();
        }catch(Exception e){throw new IllegalStateException("Hairdresser cache verification failed",e);}
        NPCDefinitions npc=NPCDefinitions.getNPCDefinitions(598);if(!"Hairdresser".equals(npc.name)||!"Hair-cut".equals(npc.menuOptions[2]))throw new IllegalStateException("Changed Hairdresser identity/menu");
        verifiedStore=Cache.STORE;
    }
}
