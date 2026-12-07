package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.player.Player;
import com.rs.network.protocol.modern950.Native950Actions;
import com.rs.network.protocol.modern950.Native950Packets;
import com.rs.utils.Utils;
import io.netty.channel.Channel;
import java.io.InputStream;
import java.security.MessageDigest;
import java.util.Objects;
import java.util.Properties;

/** Paired950 quick-options exit surface; the native session alone saves and removes the player. */
public final class Native950ExitUi {
    public static final int ROOT=1477,INTERFACE=1433,WRAPPER=806,HOST=807,ENTRY=100;
    private static volatile boolean verified;
    private final Player player;
    private final Channel channel;
    private final Runnable verifier;
    private final LogoutTransport logoutTransport;
    private boolean open,cacheVerified,confirmation,signingOut,reshown;
    /** Set by {@link #open()} each time the screen (re)opens; see {@link #CLOSE_GRACE_MILLIS}. */
    static final String OPENED_AT = "ExitMenuOpenedAt";

    /** The world session owns persistence; implementations must never call legacy realFinish(). */
    interface LogoutTransport { void logout(boolean toLobby); }

    public Native950ExitUi(Player player,Channel channel){
        this(player,channel,Native950ExitUi::verify,toLobby->player.getPackets().sendLogout());
    }
    Native950ExitUi(Player player,Channel channel,Runnable verifier,LogoutTransport transport){
        this.player=Objects.requireNonNull(player,"player");
        this.channel=Objects.requireNonNull(channel,"channel");
        this.verifier=Objects.requireNonNull(verifier,"verifier");
        this.logoutTransport=Objects.requireNonNull(transport,"transport");
    }
    private long lastCentralClose;
    public boolean isOpen(){return open;}
    public boolean isSigningOut(){return signingOut;}
    public static boolean isOpenRequest(Native950Actions.InterfaceAction a){
        // enum7716[1004] ->21278 param3507 is the minimap frame's exit actor layer.
        return a.interfaceId()==ROOT&&a.componentId()==ENTRY&&a.slot()==1
                &&a.itemId()==-1&&a.option()==1;
    }
    public void verifyBeforeOpen(){if(!cacheVerified){verifier.run();cacheVerified=true;}}
    public void bootstrap(){
        if(Cache.STORE==null&&!NativeCacheVerification.isEnforced())return;
        verifyBeforeOpen();
        // The old frontend placed1433 in the Dialogue Box overlay. No conversation exists at bootstrap.
        channel.write(Native950Packets.closeSub(ROOT,752));
        if(player.getInterfaceManager().getInterfaceParentId(INTERFACE)==(ROOT<<16|752))
            player.getInterfaceManager().unregisterNativeOpen(INTERFACE);
        channel.write(Native950Packets.interfaceEvents(ROOT,ENTRY,1,1,2));
    }

    public boolean handle(Native950Actions.InterfaceAction a){
        if(signingOut)return isOpenRequest(a)||a.interfaceId()==INTERFACE;
        // 952: Escape arrives as 1477:9 (after 1477:718 slot 1 when it also closed a central window).
        // With nothing open it opens this menu, like the minimap's exit button.
        if(com.rs.network.protocol.modern950.Root952.active()&&a.interfaceId()==ROOT&&a.itemId()==-1&&a.option()==1){
            long now=System.currentTimeMillis();
            if(a.componentId()==718&&a.slot()==1)lastCentralClose=now;
            else if(a.componentId()==9&&a.slot()==-1&&!open&&now-lastCentralClose>800
                    &&player.getInterfaceManager().getInterfaceParentId(1448)==-1
                    &&player.isActive()&&!player.hasFinished()&&!player.isDead()&&!player.isLocked()){
                verifyBeforeOpen();open();return true;
            }
        }
        if(isOpenRequest(a)){
            verifyBeforeOpen();
            if(!player.isActive()||player.hasFinished()||player.isDead())return true;
            if(open)close();else open();
            return true;
        }
        if(!open)return false;
        if(a.itemId()!=-1||a.option()!=1||a.slot()!=-1)return false;
        if((a.interfaceId()==ROOT&&(a.componentId()==9||a.componentId()==810))
                ||(a.interfaceId()==INTERFACE&&a.componentId()==79)){
            close();return true;
        }
        if(a.interfaceId()!=INTERFACE)return false;
        switch(a.componentId()){
            case 22: close();player.sendMessage("Saved layout editing is not available yet on this local server.");return true;
            case 43: close();player.sendMessage("For local-server issues, describe what happened and the steps to reproduce it to the server developer.");return true;
            // Hop Worlds and Exit to Lobby both leave the game session for the login/lobby flow.
            // The client then shows the two-world list after a fresh lobby login - never a silent
            // reconnect into another account (handoff is cleared in sendLogout).
            case 66: requestLogout(true); return true;
            case 69: requestLogout(true); return true;
            case 72:
                confirmation=true;
                // Keep the native confirmation, but do not store an unimplemented "don't show again" preference.
                channel.write(Native950Packets.hideInterface(INTERFACE,62,false));
                channel.write(Native950Packets.hideInterface(INTERFACE,90,true));
                channel.write(Native950Packets.interfaceEvents(INTERFACE,86,-1,-1,2));
                channel.write(Native950Packets.interfaceEvents(INTERFACE,89,-1,-1,2));
                return true;
            case 86:
                if(confirmation)requestLogout(false);
                return true;
            case 89:
                confirmation=false;
                channel.write(Native950Packets.runClientScript(4166));
                return true;
            case 92:
                // Hidden server-owned preference; stale or forged clicks cannot skip confirmation.
                return true;
            default:return false; // management/settings/world-list owners claim their own entries
        }
    }

    private void open(){
        // Script 8177 is what draws this menu. Mounting it on the central frame instead made the
        // client close it at once, which is why the minimap button appeared to do nothing.
        reshown=false;
        channel.write(Native950Packets.openSub(ROOT,HOST,INTERFACE,true));
        player.getInterfaceManager().registerNativeOpen(INTERFACE,ROOT,HOST);
        open=true;confirmation=false;
        player.getTemporaryAttributtes().put(OPENED_AT, Utils.currentTimeMillis());
        show();
        System.out.println("[Valthyron952] Exit menu queued open for player "+player.getIndex()
                +"; parent="+player.getInterfaceManager().getInterfaceParentId(INTERFACE));
    }

    /** The packets that put the options window on screen. Safe to send again if the client hides it. */
    private void show(){
        channel.write(Native950Packets.runClientScript(8177));
        channel.write(Native950Packets.hideInterface(ROOT,WRAPPER,false));
        channel.write(Native950Packets.hideInterface(ROOT,HOST,false));
        channel.write(Native950Packets.hideInterface(INTERFACE,0,false));
        channel.write(Native950Packets.runClientScript(13831,1));
        channel.write(Native950Packets.hideInterface(INTERFACE,67,true));
        channel.write(Native950Packets.interfaceEvents(INTERFACE,6,0,6,2));
        for(int component:new int[]{15,22,35,36,43,66,72,79,86,89})
            channel.write(Native950Packets.interfaceEvents(INTERFACE,component,-1,-1,2));
        channel.write(Native950Packets.interfaceEvents(ROOT,810,-1,-1,2));
    }

    private void requestLogout(boolean toLobby){
        String refusal=logoutRefusal(player);
        if(refusal!=null){player.sendMessage(refusal);return;}
        // Invoke controller restrictions before stopping actions; a veto leaves the world unchanged.
        if(!player.getControlerManager().canLogout()){
            player.sendMessage("You cannot log out from this activity right now.");return;
        }
        if(signingOut)return;
        signingOut=true;
        player.getActionManager().forceStop();
        player.resetWalkSteps();player.setRouteEvent(null);
        close();
        // Socket closure runs on Netty's event loop. Inactivity also rejects input already queued
        //in this world tick, before closeFuture schedules the session's checkpoint and cleanup.
        player.setActive(false);
        // Opcode 202 resets the client onto the login screen (from there: credentials -> lobby ->
        // world picker). Handoff credentials are cleared inside sendLogout so a reconnect cannot
        // drop the player into another account on the other world.
        logoutTransport.logout(toLobby);
    }

    static String logoutRefusal(Player p){
        if(!p.isNative950()||!p.isActive()||p.hasFinished()||p.isDead())return "You cannot log out right now.";
        long now=Utils.currentTimeMillis();
        if(p.isLocked()||p.getLunarDelay()>=now||p.getNextWorldTile()!=null||p.isNative950ForceMovementActive())
            return "You cannot log out while performing an action.";
        if(inCombat(p,now))
            return "You cannot log out until 10 seconds after combat.";
        if(p.getEmotesManager().isDoingEmote())return "You cannot log out while performing an emote.";
        String boss=Native950BossHooks.logoutRequest(p);if(boss!=null)return boss; // BOSSES C0 H40: a boss module may refuse or defer (Fight Cave: end of the current wave)
        return null;
    }

    /** The one combat test behind both the logout refusal and the client's greyed exit buttons. */
    static boolean inCombat(Player p,long now){return p.isUnderCombat(10)||p.getAttackingDelay()+10000>now;}

    /**
     * Varbit 1899 (varp 689 bit 4) is the flag the quick-options builder, script 2935, reads to grey out
     * Hop Worlds, Exit to Lobby, Logout, Report Issue, Ribbon Setup and Edit Layout. This owner publishes it
     * from {@link #inCombat}, so the buttons are greyed exactly while {@link #logoutRefusal} would refuse.
     */
    static final int COMBAT_FLAG_VARBIT=1899;
    private static final String COMBAT_FLAG_SENT="ExitMenuCombatFlag";
    static void publishCombatFlag(Player p,boolean force){
        if(p==null||!p.isNative950()||p.getRealChannel()==null)return;
        int value=inCombat(p,Utils.currentTimeMillis())?1:0;
        Object sent=p.getTemporaryAttributtes().get(COMBAT_FLAG_SENT);
        if(!force&&sent instanceof Integer&&(Integer)sent==value)return;
        p.getTemporaryAttributtes().put(COMBAT_FLAG_SENT,value);
        p.getRealChannel().write(Native950Packets.varbitSmall(COMBAT_FLAG_VARBIT,value));
    }

    /**
     * How long after an {@link #open()} a {@code CloseModalAction} is still the client settling
     * the open rather than the player's own click on the exit button's own X.
     *
     * <p>Measured live: the exit screen's own script asks the server for the world list as part of
     * opening (see {@code Native950Packets#worldList}), and that reply was missing at first - the
     * client got nothing back, and the screen closed itself and told the server so. Answering that
     * request did not fix the symptom: the SAME immediate open-then-close still happens, now with
     * no world-list request even reaching the server before the close arrives. The remaining
     * explanation is the one {@code Native950ShopUi.closeModal()} was already written against for
     * the shop screen - the client echoes {@code CloseModalAction} on its own shortly after this
     * KIND of open, independent of anything the server does or does not answer - and this screen
     * never had that grace, so every open ended immediately. Same grace period, same reasoning.
     */
    static final long CLOSE_GRACE_MILLIS=1500L;

    /**
     * The client sends {@code CloseModalAction} on its own after this menu opens. That is not the
     * Logout or Hop Worlds button. Put the window back once, and do not send a close.
     *
     * @return false; this echo never closes the menu
     */
    public boolean closeModal(){
        if(!open)return false;
        if(!reshown){
            reshown=true;
            System.out.println("[Valthyron952] Exit menu shown again; the client sent CloseModalAction on its own");
            show();
        }
        return false;
    }

    public void close(){
        if(!open)return;
        open=false;confirmation=false;reshown=false;
        int parent=player.getInterfaceManager().getInterfaceParentId(INTERFACE);
        System.out.println("[Valthyron952] Exit menu queued close for player "+player.getIndex()
                +"; parent="+parent+"; owned="+(parent==(ROOT<<16|HOST)));
        if(parent!=(ROOT<<16|HOST))return;
        channel.write(Native950Packets.runClientScript(8179));
        channel.write(Native950Packets.runClientScript(8180,1,1));
        channel.write(Native950Packets.interfaceEvents(ROOT,9,-1,-1,254));
        channel.write(Native950Packets.closeSub(ROOT,HOST));
        player.getInterfaceManager().unregisterNativeOpen(INTERFACE);
    }

    public static synchronized void verify(){
        if(verified)return;
        if(!Cache.isFlatReadOnly())throw new IllegalStateException("Exit UI requires the paired950 cache");
        Properties pins=new Properties();
        try(InputStream in=Native950ExitUi.class.getResourceAsStream("/native950/exit-ui-950.properties")){
            if(in==null)throw new IllegalStateException("Missing950 exit UI cache bindings");
            pins.load(in);
            MessageDigest digest=MessageDigest.getInstance("SHA-256");
            for(String key:pins.stringPropertyNames()){
                String[] words=key.split("\\.");
                int index=Integer.parseInt(words[0]),group=Integer.parseInt(words[1]),file=Integer.parseInt(words[2]);
                byte[] data=Cache.STORE.getIndexes()[index].getFile(group,file);
                if(data==null)throw new IllegalStateException("Missing exit UI cache file "+key);
                StringBuilder hex=new StringBuilder();
                for(byte b:digest.digest(data))hex.append(String.format("%02x",b&255));
                if(!hex.toString().equals(pins.getProperty(key)))throw new IllegalStateException("Changed950 exit UI cache file "+key);
            }
        }catch(RuntimeException e){throw e;}catch(Exception e){throw new IllegalStateException("Cannot verify950 exit UI",e);}
        verified=true;
    }
}
