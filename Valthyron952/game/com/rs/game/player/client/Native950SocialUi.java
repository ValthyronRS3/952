package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.player.Player;
import com.rs.network.protocol.modern950.Native950Actions;
import com.rs.network.protocol.modern950.Native950Packets;
import com.rs.network.protocol.modern950.Native950SocialActions;
import io.netty.channel.Channel;
import java.io.*;
import java.security.MessageDigest;
import java.util.*;
import java.util.function.BooleanSupplier;
import java.util.function.LongSupplier;

/** Current1441 buttons and native social input modes; list mutations remain world-owned. */
public final class Native950SocialUi {
    private static final int FACE=1441, FACE_PARENT=(1448<<16)|9, HUD_PARENT=(1477<<16)|502;
    private static final int FRAME=1418, INPUT=1469, FRAME_PARENT=(1477<<16)|750, INPUT_PARENT=(1418<<16)|2;
    private static Object verified;
    private Native950FriendsChatSettingsUi settings;
    private Native950ClansUi clans;
    void attachClans(Native950Clans hub,Native950Social.Endpoint endpoint){clans=new Native950ClansUi(player,channel,available,hub,endpoint);}
    void attachFriendsChat(Native950FriendsChat hub,Native950Social.Endpoint endpoint){settings=new Native950FriendsChatSettingsUi(player,channel,available,hub,endpoint);}
    public boolean handle(Native950Actions.StringDialogueAction action){checkOwner();return clans!=null&&clans.handle(action)||settings!=null&&settings.handle(action);}
    private final Thread owner=Thread.currentThread();
    private final Player player;private final Channel channel;private final BooleanSupplier available;private final Runnable verifier;
    private final LongSupplier clock;private Native950SocialActions.Kind pending;private long opened;
    public Native950SocialUi(Player player,Channel channel,BooleanSupplier available){this(player,channel,available,Native950SocialUi::verify);}
    Native950SocialUi(Player player,Channel channel,BooleanSupplier available,Runnable verifier){this(player,channel,available,verifier,System::nanoTime);}
    Native950SocialUi(Player player,Channel channel,BooleanSupplier available,Runnable verifier,LongSupplier clock){
        this.clock=Objects.requireNonNull(clock);this.player=Objects.requireNonNull(player);this.channel=Objects.requireNonNull(channel);
        this.available=Objects.requireNonNull(available);this.verifier=Objects.requireNonNull(verifier);
    }
    public boolean active(){checkOwner();return pending!=null||settings!=null&&settings.active()||clans!=null&&clans.active();}
    public boolean handle(Native950Actions.InterfaceAction action){
        checkOwner();if(clans!=null&&clans.handle(action))return true;if(settings!=null&&settings.handle(action))return true;Native950SocialActions.Kind kind=kind(action.componentId());
        if(action.interfaceId()!=FACE||kind==null)return false;
        if(action.option()!=1||action.slot()!=-1||action.itemId()!=-1
                ||!mounted()
                ||!available.getAsBoolean()||player.isDead()||player.isLocked()||player.closeInterfaceLocked
                ||player.isNative950ForceMovementActive()||player.getNextWorldTile()!=null)return true;
        // Do not acquire the shared input frame while another adapter owns it.
        if(pending==null&&(player.getInterfaceManager().getInterfaceParentId(FRAME)!=-1
                ||player.getInterfaceManager().getInterfaceParentId(INPUT)!=-1
                ||player.getNative950Dialogues()!=null&&player.getNative950Dialogues().isOpen()))return true;
        verifier.run();
        close();pending=kind;opened=clock.getAsLong();
        channel.write(Native950Packets.openSub(1477,750,FRAME,true));
        channel.write(Native950Packets.openSub(FRAME,2,INPUT,true));
        player.getInterfaceManager().registerNativeOpen(FRAME,1477,750);
        player.getInterfaceManager().registerNativeOpen(INPUT,FRAME,2);
        channel.write(Native950Packets.hideInterface(1477,748,false));
        channel.write(Native950Packets.runClientScript(script(kind)));
        return true;
    }
    /** Current1109 Join button uses mode10, which emits native client74 on Enter. */
    public boolean openFriendsChat(){return openFriendsChat(false);}
    public boolean openFriendsKick(){return openFriendsChat(true);}
    private boolean openFriendsChat(boolean kick){
        checkOwner();int parent=player.getInterfaceManager().getInterfaceParentId(1109);
        if((parent!=((1448<<16)|5)&&parent!=((1477<<16)|557))||!available.getAsBoolean()
                ||player.isDead()||player.isLocked()||player.closeInterfaceLocked)return false;
        if(pending==null&&(player.getInterfaceManager().getInterfaceParentId(FRAME)!=-1
                ||player.getInterfaceManager().getInterfaceParentId(INPUT)!=-1
                ||player.getNative950Dialogues()!=null&&player.getNative950Dialogues().isOpen()))return false;
        verifier.run();close();pending=kick?Native950SocialActions.Kind.KICK_FRIENDS_CHAT:Native950SocialActions.Kind.JOIN_FRIENDS_CHAT;opened=clock.getAsLong();
        channel.write(Native950Packets.openSub(1477,750,FRAME,true));
        channel.write(Native950Packets.openSub(FRAME,2,INPUT,true));
        player.getInterfaceManager().registerNativeOpen(FRAME,1477,750);
        player.getInterfaceManager().registerNativeOpen(INPUT,FRAME,2);
        channel.write(Native950Packets.hideInterface(1477,748,false));
        channel.write(Native950Packets.runClientScript(kick?2688:111));return true;
    }
    /** Native Enter sends the ordinary social opcode; it is never a count/name dialogue reply. */
    public void submitted(Native950SocialActions.Mutation mutation){checkOwner();if(pending!=null)close();}
    /** Rebuild rows after a committed native removal, including right-click removals without a prompt.
     * Current125 returns on zero friends before hiding recycled rows;4552 clears those child containers.
     * This is the redraw portion of the native mode-button path, without changing the selected mode.
     */
    public void refreshAfterMutation(Native950SocialActions.Mutation mutation){
        checkOwner();
        if(!mounted())return;
        if(mutation.kind()==Native950SocialActions.Kind.REMOVE_FRIEND){
            verifier.run();
            channel.write(Native950Packets.runClientScript(4552,(FACE<<16)|4));
            channel.write(Native950Packets.runClientScript(124,(FACE<<16)|4));
        }else if(mutation.kind()==Native950SocialActions.Kind.REMOVE_IGNORE){
            verifier.run();
            //129 already hides unused children before returning on zero ignores.
            channel.write(Native950Packets.runClientScript(128,(FACE<<16)|43));
        }
    }
    public boolean cancelInput(){checkOwner();if(!active())return false;close();return true;}
    /** Prompt scripts can invoke675/CLOSE_MODAL while opening; explicit Escape still cancels immediately. */
    public boolean closeModal(){checkOwner();if(pending==null)return clans!=null&&clans.closeModal()||settings!=null&&settings.closeModal();if(clock.getAsLong()-opened>=1500000000L)close();return true;}
    /** Caller retires this owner before opening any other shared input, on Escape, navigation or logout. */
    public void close(){
        checkOwner();if(clans!=null)clans.close();if(settings!=null)settings.close();if(pending==null)return;Native950SocialActions.Kind prior=pending;pending=null;
        // A different mounted frame must not be removed by delayed lifecycle cleanup.
        if(player.getInterfaceManager().getInterfaceParentId(FRAME)!=FRAME_PARENT
                ||player.getInterfaceManager().getInterfaceParentId(INPUT)!=INPUT_PARENT)return;
        channel.write(Native950Packets.runClientScript(1548,mode(prior)));
        // Script2018 owns client-local1476 at1477:881 for friend deletion. Accept/Cancel also close it.
        if(prior==Native950SocialActions.Kind.REMOVE_FRIEND)channel.write(Native950Packets.closeSub(1477,881));
        channel.write(Native950Packets.closeSub(FRAME,2));
        channel.write(Native950Packets.closeSub(1477,750));
        player.getInterfaceManager().unregisterNativeOpen(INPUT);
        player.getInterfaceManager().unregisterNativeOpen(FRAME);
        channel.write(Native950Packets.hideInterface(1477,748,true));
        channel.write(Native950Packets.runClientScript(1364));
    }
    private boolean mounted(){int parent=player.getInterfaceManager().getInterfaceParentId(FACE);return parent==FACE_PARENT||parent==HUD_PARENT;}
    static Native950SocialActions.Kind kind(int component){switch(component){
        case 20:return Native950SocialActions.Kind.ADD_FRIEND;case 28:return Native950SocialActions.Kind.REMOVE_FRIEND;
        case 55:return Native950SocialActions.Kind.ADD_IGNORE;case 63:return Native950SocialActions.Kind.REMOVE_IGNORE;default:return null;}}
    static int script(Native950SocialActions.Kind kind){switch(kind){case KICK_FRIENDS_CHAT:return 2688;case JOIN_FRIENDS_CHAT:return 111;case ADD_FRIEND:return 103;case REMOVE_FRIEND:return 104;case ADD_IGNORE:return 105;case REMOVE_IGNORE:return 1419;default:throw new AssertionError(kind);}}
    static int mode(Native950SocialActions.Kind kind){switch(kind){case KICK_FRIENDS_CHAT:return 15;case JOIN_FRIENDS_CHAT:return 10;case ADD_FRIEND:return 2;case REMOVE_FRIEND:return 3;case ADD_IGNORE:return 4;case REMOVE_IGNORE:return 5;default:throw new AssertionError(kind);}}
    private void checkOwner(){if(owner!=Thread.currentThread())throw new IllegalStateException("Social prompt belongs to the world thread");}
    public static synchronized void verify(){
        Native950PublicChatUi.verify();
        if(Cache.STORE!=null&&Cache.STORE==verified)return;
        if(Cache.STORE==null||!Cache.isFlatReadOnly())throw new IllegalStateException("Social input requires the current flat cache");
        Native950QuantityInput.verify();
        verifyFiles((index,group,file)->Cache.STORE.getIndexes()[index].getFile(group,file));verified=Cache.STORE;
    }
    @FunctionalInterface interface CacheFiles {byte[] read(int index,int group,int file);}
    static void verifyFiles(CacheFiles files){
        Properties pins=new Properties();
        try(InputStream in=Native950SocialUi.class.getResourceAsStream("/native950/social-ui-950.properties")){
            if(in==null)throw new IllegalStateException("Missing social UI cache bindings");pins.load(in);
        }catch(IOException e){throw new IllegalStateException(e);}
        if(pins.size()<100)throw new IllegalStateException("Incomplete social UI cache bindings");
        for(String key:pins.stringPropertyNames()){
            String[] parts=key.split("\\.");byte[] raw=files.read(Integer.parseInt(parts[0]),Integer.parseInt(parts[1]),Integer.parseInt(parts[2]));
            if(raw==null)throw new IllegalStateException("Missing social UI cache file "+key);
            try{StringBuilder digest=new StringBuilder();for(byte b:MessageDigest.getInstance("SHA-256").digest(raw))digest.append(String.format("%02x",b&255));
                NativeCacheVerification.requireBinding("Social UI",key,pins.getProperty(key),digest.toString());
            }catch(java.security.NoSuchAlgorithmException impossible){throw new AssertionError(impossible);}
        }
    }
}
