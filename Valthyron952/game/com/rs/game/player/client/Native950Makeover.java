package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.NPCDefinitions;
import com.rs.cache.loaders.VarBitDefinitions;
import com.rs.game.World;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.GlobalPlayerUpdater;
import com.rs.network.packet.PacketRepository;
import com.rs.network.protocol.modern950.Native950Actions.InterfaceAction;
import com.rs.network.protocol.modern950.Native950Packets;
import com.rs.utils.Utils;
import java.io.InputStream;
import java.security.MessageDigest;
import java.util.Properties;

/** Current Makeover Mage: temporary standard gender/skin choices, committed only by Confirm. */
public final class Native950Makeover {
    public static final int INTERFACE=900,ROOT=1477,HOST=736,WRAPPER=733;
    private static final int[] SKINS={9,8,7,0,1,2,3,4,5,6,10,11};
    private static final int[] MALE_KITS={3,14,18,26,34,38,42},FEMALE_KITS={48,-1,57,65,68,77,80};
    private static final Object STATE=new Object();
    private static Object verifiedStore;
    private Native950Makeover() { }
    private static final class State {
        final NPC mage;boolean male;int skin;long opened;
        State(Player p,NPC npc){mage=npc;male=p.getAppearence().isMale();skin=p.getAppearence().getSkinColor()&255;opened=Utils.currentTimeMillis();}
    }
    public static boolean handles(NPC npc,int option) {
        if(npc==null||(npc.getId()!=2676&&npc.getId()!=599))return false;
        return "Makeover".equals(npc.getNative950MenuOption(option));
    }
    private static boolean available(Player p) {
        long now=Utils.currentTimeMillis();
        return p!=null&&p.isNative950()&&p.isActive()&&!p.hasFinished()&&!p.isDead()&&!p.isLocked()
                &&!p.closeInterfaceLocked&&!p.isNative950ForceMovementActive()&&p.getNextForceMovement()==null
                &&p.getNextWorldTile()==null&&!p.hasTeleported()&&p.getLunarDelay()<now
                &&!p.getEmotesManager().isDoingEmote()&&!p.isUnderCombat(10)&&p.getAttackingDelay()+10000<=now;
    }
    private static boolean near(Player p,NPC npc) {
        return npc!=null&&!npc.hasFinished()&&!npc.isDead()&&!npc.isCantInteract()
                &&World.getNPCs().get(npc.getIndex())==npc&&p.getPlane()==npc.getPlane()&&p.withinDistance(npc,3);
    }
    public static boolean interact(Player p,NPC npc,int option,Runnable acceptedCleanup) {
        if(!handles(npc,option)||!available(p)||!near(p,npc))return false;
        // r6 systemsui: Transcript:Makeover Mage has no equipment condition ("Sure, do it." opens 900);
        // commit() still rolls back if worn gear would withhold a body part.
        verify();acceptedCleanup.run();p.stopAll(true,true,true);
        State state=new State(p,npc);p.getTemporaryAttributtes().put(STATE,state);
        publish(p,state.male,state.skin);
        p.getRealChannel().write(Native950Packets.runClientScript(11145,512,352,0,0,(ROOT<<16)|WRAPPER));
        p.getRealChannel().write(Native950Packets.runClientScript(11145,512,334,0,0,(ROOT<<16)|HOST));
        p.getRealChannel().write(Native950Packets.openSub(ROOT,HOST,INTERFACE,false));
        p.getInterfaceManager().registerNativeOpen(INTERFACE,ROOT,HOST);
        p.getRealChannel().write(Native950Packets.hideInterface(ROOT,WRAPPER,false));
        p.getRealChannel().write(Native950Packets.hideInterface(INTERFACE,33,true));
        p.getRealChannel().write(Native950Packets.hideInterface(INTERFACE,34,true));
        p.getRealChannel().write(Native950Packets.hideInterface(INTERFACE,49,true));
        for(int component:new int[]{8,10,13,16,45,73})arm(p,component,2);
        for(int component=20;component<=31;component++)arm(p,component,2);
        for(int component:new int[]{35,36,37,58,67})arm(p,component,0);
        p.getRealChannel().write(Native950Packets.runClientScript(1364));
        return true;
    }
    private static void arm(Player p,int component,int mask){p.getRealChannel().write(Native950Packets.interfaceEvents(INTERFACE,component,-1,-1,mask));}
    public static boolean isOpen(Player p) {
        return p!=null&&p.getTemporaryAttributtes().get(STATE) instanceof State
                &&p.getInterfaceManager().getInterfaceParentId(INTERFACE)==((ROOT<<16)|HOST);
    }
    public static boolean handle(Player p,InterfaceAction a) {
        if(a.interfaceId()!=INTERFACE)return false;
        if(!isOpen(p)||a.slot()!=-1||a.itemId()!=-1||a.option()!=1)return true;
        if(a.componentId()==73){close(p);return true;}
        State state=(State)p.getTemporaryAttributtes().get(STATE);
        if(!available(p)||!near(p,state.mage)){close(p);return true;}
        if(!p.getControlerManager().processButtonClick(INTERFACE,a.componentId(),-1,-1,PacketRepository.ACTION_BUTTON1_PACKET))return true;
        switch(a.componentId()) {
            case 8:case 10:state.male=false;break;
            case 13:case 16:state.male=true;break;
            case 45:
                if(state.skin<0||state.skin>11){p.sendMessage("Select a standard skin colour before confirming.");return true;}
                commit(p,state);return true;
            default:
                if(a.componentId()<20||a.componentId()>31)return true;
                state.skin=SKINS[a.componentId()-20];break;
        }
        publish(p,state.male,state.skin);return true;
    }
    private static void commit(Player p,State state) {
        GlobalPlayerUpdater look=p.getAppearence();boolean oldMale=look.isMale();
        int[] oldColours=look.getColoursCopy(),oldKits=look.getBodyStyleCopy();
        int[] colours=oldColours.clone();colours[4]=state.skin;
        int[] kits=oldMale==state.male?oldKits:(state.male?MALE_KITS:FEMALE_KITS);
        // Reuse the persisted appearance boundary before mutating live state.
        Native950Save.Appearance next=new Native950Save.Appearance(state.male,colours,kits);
        long withheld=look.getNative950WithheldBodies();
        try {
            look.restoreLook(next.male,next.colours(),next.bodyKits());look.generateAppearenceData();
        } catch(RuntimeException failure) {
            look.restoreLook(oldMale,oldColours,oldKits);look.generateAppearenceData();throw failure;
        }
        if(look.getNative950WithheldBodies()!=withheld) {
            look.restoreLook(oldMale,oldColours,oldKits);look.generateAppearenceData();
            p.sendMessage("That appearance could not be applied.");return;
        }
        close(p);
    }
    private static void publish(Player p,boolean male,int skin) {
        p.getVarsManager().setVarBit(485,male?0:1);p.getVarsManager().setVarBit(486,skin);
        p.getRealChannel().write(Native950Packets.varbitSmall(485,male?0:1));
        p.getRealChannel().write(Native950Packets.varbitSmall(486,skin));
    }
    public static void closeModal(Player p) {
        if(!isOpen(p))return;State state=(State)p.getTemporaryAttributtes().get(STATE);
        if(Utils.currentTimeMillis()-state.opened>=1500)close(p);
    }
    public static void close(Player p) {
        if(p==null)return;boolean owned=isOpen(p);p.getTemporaryAttributtes().remove(STATE);
        if(!owned)return;
        p.getInterfaceManager().unregisterNativeOpen(INTERFACE);
        if(p.getRealChannel()==null)return;
        publish(p,p.getAppearence().isMale(),p.getAppearence().getSkinColor()&255);
        p.getRealChannel().write(Native950Packets.closeSub(ROOT,HOST));
        p.getRealChannel().write(Native950Packets.hideInterface(ROOT,WRAPPER,true));
        p.getRealChannel().write(Native950Packets.runClientScript(8389));
        p.getRealChannel().write(Native950Packets.runClientScript(1364));
    }
    public static synchronized void verify() {
        if(verifiedStore==Cache.STORE&&verifiedStore!=null)return;
        if(!Cache.isFlatReadOnly())throw new IllegalStateException("Makeover requires paired950 cache");
        Properties pins=new Properties();
        try(InputStream in=Native950Makeover.class.getResourceAsStream("/native950/makeover-950.properties")) {
            if(in==null)throw new IllegalStateException("Missing makeover pins");pins.load(in);
            for(String key:pins.stringPropertyNames()) {
                String[] f=key.split("\\.");byte[] raw=Cache.STORE.getIndexes()[Integer.parseInt(f[0])].getFile(Integer.parseInt(f[1]),Integer.parseInt(f[2]));
                if(raw==null)throw new IllegalStateException("Missing makeover asset "+key);
                StringBuilder hash=new StringBuilder();for(byte b:MessageDigest.getInstance("SHA-256").digest(raw))hash.append(String.format("%02x",b&255));
                if(!pins.getProperty(key).equals(hash.toString()))throw new IllegalStateException("Changed makeover asset "+key);
            }
        }catch(Exception e){throw new IllegalStateException("Makeover cache verification failed",e);}
        for(int id:new int[]{599,2676})if(!"Makeover Mage".equals(NPCDefinitions.getNPCDefinitions(id).name))throw new IllegalStateException("Changed Makeover Mage");
        VarBitDefinitions gender=VarBitDefinitions.getClientVarpBitDefinitions(485),skin=VarBitDefinitions.getClientVarpBitDefinitions(486);
        if(gender.baseVar!=172||gender.startBit!=0||gender.endBit!=0||skin.baseVar!=172||skin.startBit!=1||skin.endBit!=6)throw new IllegalStateException("Changed makeover vars");
        verifiedStore=Cache.STORE;
    }
}
