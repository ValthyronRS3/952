package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.IComponentDefinitions;
import com.rs.game.player.Player;
import com.rs.network.protocol.modern950.Native950Actions;
import com.rs.network.protocol.modern950.Native950Packets;
import io.netty.channel.Channel;
import java.io.InputStream;
import java.security.MessageDigest;
import java.util.Arrays;
import java.util.Objects;
import java.util.Properties;

/** The paired cache's quest-completion scroll. Displays rewards; never grants them. */
public final class Native950QuestCompletion {
    public static final int INTERFACE=859, ROOT=1477, HOST=736, WRAPPER=733;
    public static final int TITLE=11, REWARDS=20, CLOSE=39, CONTINUE=44;
    private static final Object OPEN=new Object();
    static final Object OPENED_AT=new Object();
    static final long CLOSE_GRACE_MILLIS=1500L;
    private static Object verifiedStore;
    private Native950QuestCompletion() { }

    /** The caller closes its other modal owners before opening this central panel. */
    public static void show(Player player,String questTitle,String rewardsMarkup) {
        Objects.requireNonNull(player,"player");
        if(!player.isNative950()) throw new IllegalArgumentException("Native quest scroll requires a 950 player");
        if(questTitle==null || questTitle.trim().isEmpty() || questTitle.length()>128
                || rewardsMarkup==null || rewardsMarkup.length()>4096)
            throw new IllegalArgumentException("Invalid quest-completion text");
        Channel channel=Objects.requireNonNull(player.getRealChannel(),"native channel");
        // Build text first so invalid encoding cannot leave a half-open screen.
        Native950Packets.Packet title=Native950Packets.interfaceText(INTERFACE,TITLE,questTitle);
        Native950Packets.Packet rewards=Native950Packets.interfaceText(INTERFACE,REWARDS,rewardsMarkup);
        verify();
        Native950FaceLock.release(player);
        // Vacate 1477:736 if something else (or a prior half-mount) still owns it, then size fresh.
        clearCentralHost(player,channel);
        channel.write(Native950Packets.runClientScript(11145,870,516,0,0,(ROOT<<16)|WRAPPER));
        channel.write(Native950Packets.runClientScript(11145,870,500,0,0,(ROOT<<16)|HOST));
        channel.write(Native950Packets.openSub(ROOT,HOST,INTERFACE,false));
        player.getInterfaceManager().registerNativeOpen(INTERFACE,ROOT,HOST);
        player.getTemporaryAttributtes().put(OPEN,Boolean.TRUE);
        player.getTemporaryAttributtes().put(OPENED_AT,com.rs.utils.Utils.currentTimeMillis());
        channel.write(Native950Packets.hideInterface(ROOT,WRAPPER,false));
        channel.write(title); channel.write(rewards);
        // 859 was authored with a Davendale-specific crest. The title/rewards are supplied by
        // the completed quest, so do not display that unrelated quest's crest.
        channel.write(Native950Packets.hideInterface(INTERFACE,9,true));
        channel.write(Native950Packets.interfaceEvents(INTERFACE,CLOSE,-1,-1,2));
        channel.write(Native950Packets.interfaceEvents(INTERFACE,CONTINUE,-1,-1,2));
        // Re-assert size after events: a competing 1364 from dialogue teardown can shrink the host.
        channel.write(Native950Packets.runClientScript(11145,870,516,0,0,(ROOT<<16)|WRAPPER));
        channel.write(Native950Packets.runClientScript(11145,870,500,0,0,(ROOT<<16)|HOST));
        channel.write(Native950Packets.runClientScript(1364));
    }
    /** Drop any face already parented at the central host so 859 mounts full-size with working Close. */
    private static void clearCentralHost(Player player,Channel channel){
        player.getTemporaryAttributtes().remove(OPEN);
        player.getTemporaryAttributtes().remove(OPENED_AT);
        int prior=player.getInterfaceManager().getInterfaceIdIn(
                com.rs.game.player.content.InterfaceManager.MainInterfaceComponents.CENTRAL_INTERFACE);
        if(prior>=0){
            player.getInterfaceManager().unregisterNativeOpen(prior);
            channel.write(Native950Packets.closeSub(ROOT,HOST));
        }
        channel.write(Native950Packets.hideInterface(ROOT,WRAPPER,true));
        channel.write(Native950Packets.runClientScript(8841,18,0));
        channel.write(Native950Packets.runClientScript(11145,512,352,0,0,(ROOT<<16)|WRAPPER));
        channel.write(Native950Packets.runClientScript(8389));
        channel.write(Native950Packets.runClientScript(1364));
    }
    public static boolean isOpen(Player player) {
        return player!=null && Boolean.TRUE.equals(player.getTemporaryAttributtes().get(OPEN))
                && player.getInterfaceManager().getInterfaceParentId(INTERFACE)==((ROOT<<16)|HOST);
    }
    public static boolean handle(Player player,Native950Actions.InterfaceAction action) {
        if(!isOpen(player) || action.interfaceId()!=INTERFACE || action.option()!=1
                || action.slot()!=-1 || action.itemId()!=-1
                || (action.componentId()!=CLOSE && action.componentId()!=CONTINUE)) return false;
        close(player); return true;
    }
    /**
     * A dialogue close can be echoed after its replacement scroll opens. Match the measured
     * native shop/exit grace; explicit Close/Continue and forced cleanup remain immediate.
     * This shared-client behavior still needs visual acceptance for interface859 itself.
     */
    public static boolean closeModal(Player player) {
        if(!isOpen(player)) return false;
        Object opened=player.getTemporaryAttributtes().get(OPENED_AT);
        long age=opened instanceof Long ? com.rs.utils.Utils.currentTimeMillis()-(Long)opened : Long.MAX_VALUE;
        if(age<CLOSE_GRACE_MILLIS) return false;
        close(player); return true;
    }
    /** A stale owner cannot close a newer interface mounted in the shared host. */
    public static void close(Player player) {
        if(player==null) return;
        boolean owned=isOpen(player);
        player.getTemporaryAttributtes().remove(OPEN);
        player.getTemporaryAttributtes().remove(OPENED_AT);
        if(!owned) return;
        player.getInterfaceManager().unregisterNativeOpen(INTERFACE);
        Channel channel=player.getRealChannel();
        if(channel==null) return;
        channel.write(Native950Packets.closeSub(ROOT,HOST));
        channel.write(Native950Packets.hideInterface(ROOT,WRAPPER,true));
        channel.write(Native950Packets.runClientScript(11145,512,352,0,0,(ROOT<<16)|WRAPPER));
        channel.write(Native950Packets.runClientScript(8389));
        channel.write(Native950Packets.runClientScript(1364));
    }
    public static synchronized void verify() {
        if(verifiedStore==Cache.STORE && verifiedStore!=null) return;
        if(!Cache.isFlatReadOnly()) throw new IllegalStateException("Quest scroll requires the paired cache");
        Properties pins=new Properties();
        try(InputStream in=Native950QuestCompletion.class.getResourceAsStream("/native950/quest-completion-950.properties")) {
            if(in==null) throw new IllegalStateException("Missing quest completion cache pins");
            pins.load(in);
            for(String key:pins.stringPropertyNames()) {
                String[] parts=key.split("\\.");
                byte[] bytes=Cache.STORE.getIndexes()[Integer.parseInt(parts[0])]
                        .getFile(Integer.parseInt(parts[1]),Integer.parseInt(parts[2]));
                if(bytes==null) throw new IllegalStateException("Missing quest scroll asset "+key);
                StringBuilder hash=new StringBuilder();
                for(byte b:MessageDigest.getInstance("SHA-256").digest(bytes)) hash.append(String.format("%02x",b&255));
                if(!pins.getProperty(key).equals(hash.toString())) throw new IllegalStateException("Quest scroll pin mismatch "+key);
            }
        } catch(Exception e) { throw new IllegalStateException("Quest completion cache verification failed",e); }
        IComponentDefinitions[] components=IComponentDefinitions.getInterface(INTERFACE);
        if(components==null || components.length!=45) throw new IllegalStateException("Quest scroll component count changed");
        for(IComponentDefinitions d:components)
            if(d==null || d.decodeIncomplete) throw new IllegalStateException("Quest scroll component cannot decode");
        if(components[2].baseWidth!=870 || components[2].baseHeight!=500
                || !"Quest Complete!".equals(components[32].text)
                || !Arrays.equals(new String[]{"Close"},components[CLOSE].ops)
                || !Arrays.equals(new String[]{"Continue"},components[CONTINUE].ops)
                || components[CLOSE].activeProperties.settings!=2
                || components[CONTINUE].activeProperties.settings!=2)
            throw new IllegalStateException("Quest scroll identity/controls changed");
        verifiedStore=Cache.STORE;
    }
}
