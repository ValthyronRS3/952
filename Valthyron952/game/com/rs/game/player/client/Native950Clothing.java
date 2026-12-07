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

/** Thessalia's current clothing editor: cache-authored lists, detached preview, explicit commit. */
public final class Native950Clothing {
    public static final int INTERFACE=729,ROOT=1477,HOST=736,WRAPPER=733;
    private static final Object STATE=new Object();
    private static Object verifiedStore;
    private static Catalog catalog;
    private Native950Clothing() { }
    private static final class State {
        final NPC npc;final Channel channel;final Thread owner=Thread.currentThread();
        final Native950Save.Appearance original;final boolean male;final int[] kits,colours;
        final long opened=Utils.currentTimeMillis();int tab,revision;
        State(Player p,NPC n){npc=n;channel=p.getRealChannel();original=appearance(p);male=original.male;kits=original.bodyKits();colours=original.colours();}
    }
    private static Native950Save.Appearance appearance(Player p){return new Native950Save.Appearance(p.getAppearence().isMale(),p.getAppearence().getColoursCopy(),p.getAppearence().getBodyStyleCopy());}
    public static boolean handles(NPC n,int option){return n!=null&&n.getId()==548&&"Change-clothes".equals(n.getNative950MenuOption(option));}
    private static boolean available(Player p) {
        long now=Utils.currentTimeMillis();return p!=null&&p.isNative950()&&p.isActive()&&!p.hasFinished()&&!p.isDead()&&!p.isLocked()
                &&p.getRealChannel()!=null&&p.getRealChannel().isActive()&&!p.closeInterfaceLocked&&!p.isNative950ForceMovementActive()
                &&p.getNextForceMovement()==null&&p.getNextWorldTile()==null&&!p.hasTeleported()&&p.getLunarDelay()<now
                &&!p.getEmotesManager().isDoingEmote()&&!p.isUnderCombat(10)&&p.getAttackingDelay()+10000<=now;
    }
    private static boolean near(Player p,NPC n){return n!=null&&!n.hasFinished()&&!n.isDead()&&!n.isCantInteract()&&World.getNPCs().get(n.getIndex())==n&&p.getPlane()==n.getPlane()&&p.withinDistance(n,3);}
    private static boolean unequipped(Player p) {
        for(Item i:p.getEquipment().getItems().getItems())if(i!=null)return false;
        for(Item i:p.getEquipment().getCosmeticItems().getItems())if(i!=null)return false;
        return true;
    }
    private static final Object ENTERING=new Object();
    public static boolean interact(Player p,NPC npc,int option,Runnable cleanup) {return interact(p,npc,option,cleanup,()->true);}
    static boolean interact(Player p,NPC npc,int option,Runnable cleanup,java.util.function.BooleanSupplier permission) {
        if(!handles(npc,option)||!available(p)||!near(p,npc)||p.getTemporaryAttributtes().containsKey(ENTERING))return false;
        Native950AchievementClothing.Claim claim=new Native950AchievementClothing.Claim(p,npc);p.getTemporaryAttributtes().put(ENTERING,Boolean.TRUE);
        try {
        if(!permission.getAsBoolean()||!claim.current()||!available(p))return false;
        // r6 systemsui: Transcript:Thessalia, Change-clothes - worn weapons or armour get her own line,
        // worn overrides get the game message; otherwise the clothing interface opens.
        if(!unequipped(p)){refuse(p,npc,cleanup);return true;}
        verify();cleanup.run();p.stopAll(true,true,true);
        if(!available(p)||!near(p,npc)||!unequipped(p)||!claim.current())return true;
        State s=new State(p,npc);p.getTemporaryAttributtes().put(STATE,s);publish(p,s);
        p.getRealChannel().write(Native950Packets.runClientScript(11145,600,418,0,0,(ROOT<<16)|WRAPPER));
        p.getRealChannel().write(Native950Packets.runClientScript(11145,600,400,0,0,(ROOT<<16)|HOST));
        p.getRealChannel().write(Native950Packets.openSub(ROOT,HOST,INTERFACE,false));
        p.getInterfaceManager().registerNativeOpen(INTERFACE,ROOT,HOST);
        p.getRealChannel().write(Native950Packets.hideInterface(ROOT,WRAPPER,false));
        for(int component:new int[]{8,10,11,12,13,14})arm(p,component,-1,-1,2);
        arm(p,16,0,127,2);arm(p,19,0,429,2);
        p.getRealChannel().write(Native950Packets.runClientScript(1364));claim.opened();return true;
        }finally{p.getTemporaryAttributtes().remove(ENTERING);}
    }
    static final String ARMOUR_LINE="You can't try them on while wearing armour. Take it off and speak to me again.";
    static final String OVERRIDE_MESSAGE="You must deactivate any outfit overrides you have active before you can change your clothes.";
    private static void refuse(Player p,NPC npc,Runnable cleanup){
        boolean armour=false;for(Item i:p.getEquipment().getItems().getItems())if(i!=null)armour=true;
        if(!armour){p.sendMessage(OVERRIDE_MESSAGE);return;}
        cleanup.run();p.getDialogueManager().startDialogue(new ArmourLine(npc));
    }
    /** Thessalia's one refusal line in the NPC chatbox; Continue ends it. */
    private static final class ArmourLine extends com.rs.game.player.dialogue.Dialogue {
        private final NPC npc;
        ArmourLine(NPC npc){this.npc=npc;}
        @Override public void start(){sendNPCDialogue(npc.getId(),NORMAL,ARMOUR_LINE);}
        @Override public void run(int interfaceId,int componentId){end();}
        @Override public void finish(){}
    }
    private static void arm(Player p,int component,int from,int to,int mask){p.getRealChannel().write(Native950Packets.interfaceEvents(INTERFACE,component,from,to,mask));}
    public static boolean isOpen(Player p){return p!=null&&p.getTemporaryAttributtes().get(STATE) instanceof State&&p.getInterfaceManager().getInterfaceParentId(INTERFACE)==((ROOT<<16)|HOST);}
    private static boolean current(Player p,State s){return isOpen(p)&&p.getTemporaryAttributtes().get(STATE)==s&&s.owner==Thread.currentThread()&&p.getRealChannel()==s.channel&&available(p)&&near(p,s.npc)&&s.original.equals(appearance(p));}
    public static boolean handle(Player p,InterfaceAction a) {
        if(a.interfaceId()!=INTERFACE)return false;
        if(!isOpen(p)||a.option()!=1||a.itemId()!=-1)return true;
        State s=(State)p.getTemporaryAttributtes().get(STATE);
        if(s.owner!=Thread.currentThread())return true;
        if(!current(p,s)){close(p);return true;}
        int component=a.componentId();boolean fixed=component==8||component==10||component>=11&&component<=14;
        if((fixed&&a.slot()!=-1)||(!fixed&&component!=16&&component!=19))return true;
        if(!fixed&&(a.slot()<0||a.slot()>=(component==16?catalog.styles[s.male?0:1][s.tab].size()*2:430)))return true;
        int revision=s.revision;
        if(!p.getControlerManager().processButtonClick(INTERFACE,component,a.slot(),-1,PacketRepository.ACTION_BUTTON1_PACKET))return true;
        if(!current(p,s)||s.revision!=revision){if(p.getTemporaryAttributtes().get(STATE)==s)close(p);return true;}
        if(component==10){close(p);return true;}
        if(!unequipped(p)){p.sendMessage("Remove your worn equipment before confirming clothing changes.");return true;}
        if(component==8){commit(p,s);return true;}
        if(component>=11&&component<=14) {
            int tab=component-11;
            // Same script1512 guards: full-outfit tops own sleeves/wrists; mapped tops own wrists.
            if((tab==1||tab==2)&&catalog.set(s.male,2,s.kits[2])!=null)return true;
            if(tab==2&&catalog.wrists.containsKey(s.kits[2]))return true;
            s.tab=tab;
        } else if(component==16) {
            int kit=catalog.styles[s.male?0:1][s.tab].get(a.slot()/2);
            if(s.tab==0) {
                int[] set=catalog.set(s.male,2,kit);
                if(set!=null){s.kits[2]=set[0];s.kits[3]=set[1];s.kits[4]=set[2];}
                else {
                    s.kits[2]=kit;
                    if(s.kits[3]<0||catalog.set(s.male,3,s.kits[3])!=null)s.kits[3]=s.male?26:61;
                    if(s.kits[4]<0||catalog.set(s.male,4,s.kits[4])!=null)s.kits[4]=s.male?34:68;
                }
            } else {
                if((s.tab==1||s.tab==2)&&catalog.set(s.male,2,s.kits[2])!=null)return true;
                if(s.tab==2&&catalog.wrists.containsKey(s.kits[2]))return true;
                s.kits[s.tab+2]=kit;
            }
        } else {
            if(s.tab==2||(a.slot()&1)==0)return true;
            s.colours[s.tab==3?2:1]=catalog.colours[s.tab==3?1:0][a.slot()/2];
        }
        s.revision++;publish(p,s);return true;
    }
    private static void publish(Player p,State s) {
        p.getVarsManager().setVarBit(481,s.tab);p.getRealChannel().write(Native950Packets.varbitSmall(481,s.tab));
        p.getRealChannel().write(Native950Packets.varc(778,s.tab));p.getRealChannel().write(Native950Packets.varc(779,-1));
        for(int i=0;i<7;i++)p.getRealChannel().write(Native950Packets.varc(1008+i,s.kits[i]));
        for(int i=0;i<5;i++)p.getRealChannel().write(Native950Packets.varc(1015+i,s.colours[i]));
        p.getRealChannel().write(Native950Packets.appearancePreview(s.male,s.kits,s.colours));
    }
    private static void commit(Player p,State s) {
        Native950Save.Appearance next=new Native950Save.Appearance(s.male,s.colours,s.kits);GlobalPlayerUpdater look=p.getAppearence();long withheld=look.getNative950WithheldBodies();
        try{look.restoreLook(next.male,next.colours(),next.bodyKits());look.generateAppearenceData();}
        catch(RuntimeException failure){look.restoreLook(s.original.male,s.original.colours(),s.original.bodyKits());look.generateAppearenceData();throw failure;}
        if(look.getNative950WithheldBodies()!=withheld){look.restoreLook(s.original.male,s.original.colours(),s.original.bodyKits());look.generateAppearenceData();p.sendMessage("Those clothes could not be applied.");return;}
        close(p);
    }
    public static void closeModal(Player p){if(isOpen(p)){State s=(State)p.getTemporaryAttributtes().get(STATE);if(Utils.currentTimeMillis()-s.opened>=1500)close(p);}}
    public static void close(Player p) {
        if(p==null)return;Object value=p.getTemporaryAttributtes().get(STATE);if(!(value instanceof State))return;
        State s=(State)value;if(s.owner!=Thread.currentThread())return;boolean owned=isOpen(p);p.getTemporaryAttributtes().remove(STATE);
        if(!owned)return;p.getInterfaceManager().unregisterNativeOpen(INTERFACE);
        if(p.getRealChannel()!=s.channel||!s.channel.isActive())return;
        // Restore the actual saved look after the client's local preview mutations.
        if(unequipped(p)){Native950Save.Appearance a=appearance(p);s.channel.write(Native950Packets.appearancePreview(a.male,a.bodyKits(),a.colours()));}
        p.getAppearence().generateAppearenceData();
        s.channel.write(Native950Packets.closeSub(ROOT,HOST));s.channel.write(Native950Packets.hideInterface(ROOT,WRAPPER,true));
        s.channel.write(Native950Packets.runClientScript(8389));s.channel.write(Native950Packets.runClientScript(1364));
    }
    private static final class Catalog {
        final List<Integer>[][] styles;final List<int[]>[] sets;final int[][] colours={new int[215],new int[215]};final Map<Integer,Integer> wrists=new HashMap<>();
        @SuppressWarnings("unchecked") Catalog()throws IOException {
            styles=new List[2][4];sets=new List[]{new ArrayList<int[]>(),new ArrayList<int[]>()};for(List<Integer>[] g:styles)for(int t=0;t<4;t++)g[t]=new ArrayList<>();
            try(BufferedReader r=new BufferedReader(new InputStreamReader(Native950Clothing.class.getResourceAsStream("/native950/clothing-950.tsv"),StandardCharsets.UTF_8))) {
                String line;while((line=r.readLine())!=null){if(line.startsWith("#")||line.isEmpty())continue;String[] f=line.split("\t");
                    int a=Integer.parseInt(f[1]),b=Integer.parseInt(f[2]);
                    if(f[0].equals("style")){List<Integer> l=styles[a][b];if(l.size()!=Integer.parseInt(f[3]))throw new IOException("Noncontiguous clothing rows");l.add(Integer.parseInt(f[4]));}
                    else if(f[0].equals("colour"))colours[a==3?1:0][b]=Integer.parseInt(f[3]);
                    else if(f[0].equals("set"))sets[a].add(new int[]{Integer.parseInt(f[3]),Integer.parseInt(f[4]),Integer.parseInt(f[5]),Integer.parseInt(f[6])});
                    else if(f[0].equals("wrist"))wrists.put(a,b);else throw new IOException("Unknown clothing row");
                }
            }
        }
        int[] set(boolean male,int part,int kit){for(int[] set:sets[male?0:1])if(set[part-2]==kit)return set;return null;}
    }
    public static synchronized void verify() {
        if(verifiedStore==Cache.STORE&&verifiedStore!=null)return;if(!Cache.isFlatReadOnly())throw new IllegalStateException("Clothing requires paired950 cache");
        Properties pins=new Properties();try(InputStream in=Native950Clothing.class.getResourceAsStream("/native950/clothing-950.properties")) {
            if(in==null)throw new IllegalStateException("Missing clothing pins");pins.load(in);
            for(String key:pins.stringPropertyNames()) {String[] f=key.split("\\.");byte[] raw=Cache.STORE.getIndexes()[Integer.parseInt(f[0])].getFile(Integer.parseInt(f[1]),Integer.parseInt(f[2]));
                if(raw==null)throw new IllegalStateException("Missing clothing asset "+key);StringBuilder hash=new StringBuilder();for(byte b:MessageDigest.getInstance("SHA-256").digest(raw))hash.append(String.format("%02x",b&255));
                if(!pins.getProperty(key).equals(hash.toString()))throw new IllegalStateException("Changed clothing asset "+key);
            }
            catalog=new Catalog();
        }catch(Exception e){throw new IllegalStateException("Clothing cache verification failed",e);}
        NPCDefinitions thessalia=NPCDefinitions.getNPCDefinitions(548);
        if(!"Thessalia".equals(thessalia.name)||!"Change-clothes".equals(thessalia.menuOptions[3]))
            throw new IllegalStateException("Changed Thessalia identity or clothing menu slot");
        verifiedStore=Cache.STORE;
    }
}
