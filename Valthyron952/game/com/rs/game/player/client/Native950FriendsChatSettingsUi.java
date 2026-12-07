package com.rs.game.player.client;
import com.rs.game.player.Player;
import com.rs.network.protocol.modern950.*;
import io.netty.channel.Channel;
import java.util.function.BooleanSupplier;

/** Authored Friends Chat Setup1108 at current central slot1007. No legacy UI indices. */
final class Native950FriendsChatSettingsUi {
    private final Player player;private final Channel channel;private final BooleanSupplier available;private final Native950FriendsChat hub;private final Native950Social.Endpoint endpoint;
    private boolean open,prefix;private long opened,inputOpened;
    Native950FriendsChatSettingsUi(Player p,Channel c,BooleanSupplier a,Native950FriendsChat h,Native950Social.Endpoint e){player=p;channel=c;available=a;hub=h;endpoint=e;}
    boolean active(){return open;}
    private boolean ready(){return available.getAsBoolean()&&channel.isActive()&&player.getRealChannel()==channel&&!player.isDead()&&!player.isLocked()&&!player.closeInterfaceLocked;}
    boolean handle(Native950Actions.InterfaceAction a){
        if(a.interfaceId()==1109&&a.componentId()==7){
            if(a.option()!=1||a.slot()!=-1||a.itemId()!=-1||!ready())return true;
            int parent=player.getInterfaceManager().getInterfaceParentId(1109);if(parent!=((1448<<16)|5)&&parent!=((1477<<16)|557))return true;
            if(!open&&player.getInterfaceManager().containsInterfaceAtParent(1477,736)){player.sendMessage("Close your current central window before opening Friends Chat Setup.");return true;}
            Native950SocialUi.verify();open=true;opened=System.nanoTime();channel.write(Native950Packets.openSub(1477,736,1108,false));player.getInterfaceManager().registerNativeOpen(1108,1477,736);channel.write(Native950Packets.hideInterface(1477,733,false));publish();return true;
        }
        if(a.interfaceId()!=1108)return false;if(!open||!ready()||player.getInterfaceManager().getInterfaceParentId(1108)!=((1477<<16)|736)||a.slot()!=-1||a.itemId()!=-1)return true;
        int c=a.componentId();if(c==33){close();return true;}
        if(c==9&&a.option()==1){
            if(player.getInterfaceManager().getInterfaceParentId(1418)!=-1||player.getInterfaceManager().getInterfaceParentId(1469)!=-1)return true;
            prefix=true;inputOpened=System.nanoTime();channel.write(Native950Packets.openSub(1477,750,1418,true));channel.write(Native950Packets.openSub(1418,2,1469,true));player.getInterfaceManager().registerNativeOpen(1418,1477,750);player.getInterfaceManager().registerNativeOpen(1469,1418,2);channel.write(Native950Packets.hideInterface(1477,748,false));channel.write(Native950Packets.runClientScript(109,"Enter your Friends Chat prefix (1-12 letters/numbers/spaces):"));return true;
        }
        if(c==9||c==11||c==13||c==15){hub.configure(endpoint,c,a.option(),null);publish();return true;}
        if(c==17||c==20){player.sendMessage("LootShare and CoinShare are not available yet; channel access and ranks are saved.");return true;}
        return false;
    }
    boolean handle(Native950Actions.StringDialogueAction a){
        if(!prefix)return false;
        boolean valid=a.isNameDialogue()&&ready()&&open&&System.nanoTime()-inputOpened<120000000000L&&player.getInterfaceManager().getInterfaceParentId(1108)==((1477<<16)|736)&&inputOwned();
        closeInput();if(valid){hub.configure(endpoint,9,1,a.text());publish();}return true;
    }
    void publish(){Native950FriendsChatSettings s=hub.settings(endpoint);channel.write(Native950Packets.interfaceText(1108,9,s.enabled?s.title(player.getUsername()):"Chat disabled"));channel.write(Native950Packets.interfaceText(1108,11,label(s.enter)));channel.write(Native950Packets.interfaceText(1108,13,label(s.talk)));channel.write(Native950Packets.interfaceText(1108,15,label(s.kick)));channel.write(Native950Packets.interfaceText(1108,17,"No one"));}
    static String label(int rank){return new String[]{"Anyone","Any friends","Recruit+","Corporal+","Sergeant+","Lieutenant+","Captain+","General+","Only me"}[rank+1];}
    private boolean inputOwned(){return player.getInterfaceManager().getInterfaceParentId(1418)==((1477<<16)|750)&&player.getInterfaceManager().getInterfaceParentId(1469)==((1418<<16)|2);}
    private void closeInput(){if(!prefix)return;prefix=false;if(!inputOwned())return;channel.write(Native950Packets.runClientScript(1548,8));channel.write(Native950Packets.closeSub(1418,2));channel.write(Native950Packets.closeSub(1477,750));player.getInterfaceManager().unregisterNativeOpen(1469);player.getInterfaceManager().unregisterNativeOpen(1418);channel.write(Native950Packets.hideInterface(1477,748,true));channel.write(Native950Packets.runClientScript(1364));}
    boolean closeModal(){if(!open)return false;long at=prefix?inputOpened:opened;if(System.nanoTime()-at>=1500000000L)close();return true;}
    void close(){closeInput();if(!open)return;open=false;if(player.getInterfaceManager().getInterfaceParentId(1108)!=((1477<<16)|736))return;channel.write(Native950Packets.closeSub(1477,736));player.getInterfaceManager().unregisterNativeOpen(1108);channel.write(Native950Packets.hideInterface(1477,733,true));}
}
