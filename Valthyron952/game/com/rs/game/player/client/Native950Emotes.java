package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.ClientScriptMap;
import com.rs.cache.loaders.GeneralRequirementMap;
import com.rs.cache.loaders.AnimationDefinitions;
import com.rs.game.Animation;
import com.rs.game.Graphics;
import com.rs.game.player.Player;
import com.rs.network.packet.PacketRepository;
import com.rs.network.protocol.modern950.Native950Actions.InterfaceAction;
import com.rs.network.protocol.modern950.Native950Packets;
import com.rs.utils.Utils;
import java.io.InputStream;
import java.security.MessageDigest;
import java.util.Properties;

/** Current emote menu with verified base animations and earned skill-cape variants. */
public final class Native950Emotes {
    public static final int INTERFACE=590, GRID=11, ROOT=1477, HOST=410, TOTAL=230;
    static final int[] SEQUENCES={855,856,858,859,857,14001,2113,862,864,861,2109,2111,866,2106,2107,2108,860,1374,2105,2110,865,2112};
    private static final String[] NAMES={"Yes","No","Bow","Angry","Think","Wave","Shrug","Cheer","Beckon","Laugh","Jump For Joy","Yawn","Dance","Jig","Twirl","Headbang","Cry","Blow Kiss","Panic","Raspberry","Clap","Salute"};
    static final String CURTSY_UNAVAILABLE="Curtsy is not available yet.";
    private static final Object READY=new Object();
    private static Object verifiedStore;
    private Native950Emotes() { }

    public static void bootstrap(Player p) {
        if(Cache.STORE==null && !NativeCacheVerification.isEnforced()) return;
        verify();
        p.getRealChannel().write(Native950Packets.openSub(ROOT,HOST,INTERFACE,true));
        p.getInterfaceManager().registerNativeOpen(INTERFACE,ROOT,HOST);
        p.getRealChannel().write(Native950Packets.interfaceEvents(INTERFACE,GRID,0,TOTAL-1,0));
        p.getRealChannel().write(Native950Packets.interfaceEvents(INTERFACE,GRID,0,SEQUENCES.length-1,2));
        // The authored gender branch swaps Bow/Curtsy op labels. Only Bow is proven here.
        p.getRealChannel().write(Native950Packets.interfaceEvents(INTERFACE,GRID,2,2,6));
        p.getTemporaryAttributtes().put(READY,Boolean.TRUE);
        Native950CapeEmotes.bootstrap(p);
    }

    /** Consumes this face's unsupported controls; cleanup runs only after a fully admitted emote. */
    public static boolean handle(Player p,InterfaceAction a,Runnable acceptedCleanup) {
        if(a.interfaceId()!=INTERFACE) return false;
        if(!Boolean.TRUE.equals(p.getTemporaryAttributtes().get(READY))
                || p.getInterfaceManager().getInterfaceParentId(INTERFACE)!=((ROOT<<16)|HOST)
                || a.componentId()!=GRID || a.itemId()!=-1 || a.slot()<0 || a.slot()>=TOTAL) return true;
        int row=a.slot();
        if(row>=SEQUENCES.length&&row!=Native950CapeEmotes.ROW) {p.sendMessage("That emote is not available yet.");return true;}
        int op=row==2&&!p.getAppearence().isMale()?2:1;
        // r6 systemsui: script 4717 labels row 2's other op "Curtsy" (struct 1789; male op2, female op1).
        // No cache table names a Curtsy sequence and none may be guessed, so it is answered, not dropped.
        if(row==2&&a.option()==(op==1?2:1)){if(mayAct(p))p.sendMessage(CURTSY_UNAVAILABLE);return true;}
        if(a.option()!=op) return true;
        if(!mayAct(p))return true;
        Native950CapeEmotes.Selection cape=row==Native950CapeEmotes.ROW?Native950CapeEmotes.select(p):null;
        if(row==Native950CapeEmotes.ROW&&cape==null)return true;
        int legacyPacket=op==1?PacketRepository.ACTION_BUTTON1_PACKET:PacketRepository.ACTION_BUTTON2_PACKET;
        if(!p.getControlerManager().processButtonClick(INTERFACE,GRID,row,-1,legacyPacket)) return true;
        verify();
        if(!mayAct(p)||p.getInterfaceManager().getInterfaceParentId(INTERFACE)!=((ROOT<<16)|HOST)
                ||!Boolean.TRUE.equals(p.getTemporaryAttributtes().get(READY))
                ||(row==2&&!p.getAppearence().isMale()?2:1)!=op||(cape!=null&&!cape.current(p)))return true;
        acceptedCleanup.run();
        p.stopAll(true,true,true);
        if(cape!=null){
            if(!mayAct(p)||!cape.current(p))return true;
            cape.play(p);return true;
        }
        p.setNextAnimation(new Animation(SEQUENCES[row]));
        if(row==12) Native950LeaguesGlobal.partyDance(p);
        if(row==17) p.setNextGraphics(new Graphics(1702));
        Native950MediumClues.emote(p, row);
        Native950HardClues.emote(p, row);
        Native950LiveBots.humanEmote(p,row);
        p.getEmotesManager().setNextEmoteEnd(Math.max(600,AnimationDefinitions.getAnimationDefinitions(SEQUENCES[row]).getEmoteTime()));
        return true;
    }

    public static void refresh(Player p){if(p!=null&&Boolean.TRUE.equals(p.getTemporaryAttributtes().get(READY)))Native950CapeEmotes.refresh(p);}
    private static boolean mayAct(Player p){
        long now=Utils.currentTimeMillis();
        if(!p.isNative950()||!p.isActive()||p.hasFinished()||p.isDead()||p.isLocked()||p.closeInterfaceLocked
                ||p.getRealChannel()==null||!p.getRealChannel().isActive()
                ||p.isNative950ForceMovementActive()||p.getNextForceMovement()!=null||p.getNextWorldTile()!=null
                ||p.hasTeleported()||p.getLunarDelay()>=now||p.getEmotesManager().isDoingEmote())return false;
        if(p.isUnderCombat(10)||p.getAttackingDelay()+10000>now){p.sendMessage("You cannot perform an emote until 10 seconds after combat.");return false;}
        return true;
    }

    public static synchronized void verify() {
        if(verifiedStore==Cache.STORE && verifiedStore!=null) return;
        if(!Cache.isFlatReadOnly()) throw new IllegalStateException("Emotes require paired950 cache");
        Properties pins=new Properties();
        try(InputStream in=Native950Emotes.class.getResourceAsStream("/native950/emotes-950.properties")) {
            if(in==null) throw new IllegalStateException("Missing emote pins");pins.load(in);
            for(String key:pins.stringPropertyNames()) {
                String[] fields=key.split("\\.");byte[] raw=Cache.STORE.getIndexes()[Integer.parseInt(fields[0])]
                        .getFile(Integer.parseInt(fields[1]),Integer.parseInt(fields[2]));
                if(raw==null)throw new IllegalStateException("Missing emote asset "+key);
                StringBuilder hash=new StringBuilder();
                for(byte b:MessageDigest.getInstance("SHA-256").digest(raw))hash.append(String.format("%02x",b&255));
                if(!pins.getProperty(key).equals(hash.toString()))throw new IllegalStateException("Changed emote asset "+key);
            }
        }catch(Exception e){throw new IllegalStateException("Emote cache verification failed",e);}
        if(ClientScriptMap.getMap(7716).getIntValue(9)!=21284
                || GeneralRequirementMap.getMap(21284).getIntValue(3505)!=((ROOT<<16)|HOST)
                || ClientScriptMap.getMap(3874).getSize()!=TOTAL)throw new IllegalStateException("Changed emote UI binding");
        for(int row=0;row<SEQUENCES.length;row++) {
            int id=ClientScriptMap.getMap(3874).getIntValue(row);
            if(!NAMES[row].equals(GeneralRequirementMap.getMap(id).getStringValue(1419)))throw new IllegalStateException("Changed emote row"+row);
        }
        Native950CapeEmotes.verify();
        verifiedStore=Cache.STORE;
    }
}
