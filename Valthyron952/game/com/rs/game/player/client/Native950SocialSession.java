package com.rs.game.player.client;

import com.rs.game.player.Player;
import com.rs.network.protocol.modern950.Native950Actions;
import com.rs.network.protocol.modern950.Native950Packets;
import com.rs.network.protocol.modern950.Native950SocialActions;
import com.rs.network.protocol.modern950.Native950SocialPackets;
import io.netty.channel.Channel;
import java.util.*;
import java.util.function.BooleanSupplier;

/** Per-session adapter between verified950 packets and world-owned social state. */
final class Native950SocialSession implements Native950Social.Endpoint {
    private final Native950Social service;private final Player player;private final Channel channel;
    private final BooleanSupplier active;private boolean joined;private Native950SocialUi ui;
    private int chatChannel,guestChannel;
    void attachUi(Native950SocialUi ui){this.ui=ui;ui.attachFriendsChat(service.friendsChat,this);ui.attachClans(service.clans,this);}
    Native950SocialSession(Native950Social service,Player player,Channel channel,BooleanSupplier active) {
        this.service=service;this.player=player;this.channel=channel;this.active=active;
    }
    void open(){if(joined)throw new IllegalStateException("Social session already joined");service.join(this);joined=true;}
    void close(){service.leave(this);joined=false;}
    boolean handle(Native950Actions.Action action) {
        if(action instanceof Native950SocialActions.Rank){Native950SocialActions.Rank r=(Native950SocialActions.Rank)action;service.friendsChat.setRank(this,r.name(),r.rank());return true;}
        if(action instanceof Native950Actions.StringDialogueAction&&ui!=null&&ui.handle((Native950Actions.StringDialogueAction)action))return true;
        if(action instanceof Native950SocialActions.ChatChannel) {
            Native950SocialActions.ChatChannel selected=(Native950SocialActions.ChatChannel)action;
            chatChannel=selected.channel();guestChannel=selected.guest();return true;
        }
        if(action instanceof Native950Actions.InterfaceAction){
            Native950Actions.InterfaceAction a=(Native950Actions.InterfaceAction)action;
            if(a.interfaceId()==1109&&(a.componentId()==13||a.componentId()==48)){
                int parent=player.getInterfaceManager().getInterfaceParentId(1109);
                if(a.option()==1&&a.slot()==-1&&a.itemId()==-1&&(parent==((1448<<16)|5)||parent==((1477<<16)|557))
                        &&ready()&&!player.isDead()&&!player.isLocked()){
                    if(a.componentId()==48){if(service.friendsChat.canKick(this)){if(ui!=null)ui.openFriendsKick();}else error("Your Friends Chat rank does not permit kicking members.");}
                    else if(service.friendsChat.joined(this))service.friendsChat.request(this,"");
                    else if(ui!=null)ui.openFriendsChat();
                }
                return true;
            }
        }
        if(action instanceof Native950Actions.InterfaceAction&&Native950PublicChatUi.matches((Native950Actions.InterfaceAction)action)) {
            int filter=Native950PublicChatUi.selection(player,(Native950Actions.InterfaceAction)action);
            Native950SocialState state=service.state(this);
            if(filter>=0&&state!=null){
                int component=((Native950Actions.InterfaceAction)action).componentId();
                service.filters(this,component==218?filter:state.publicChat,
                        component==223?filter:state.privacy,component==243?filter:state.trade);
            }
            return true;
        }
        if(action instanceof Native950Actions.InterfaceAction&&Native950ChannelFilters.matches((Native950Actions.InterfaceAction)action)){
            Native950Actions.InterfaceAction a=(Native950Actions.InterfaceAction)action;
            if(ready()&&Native950ChannelFilters.valid(player,a)){Native950ChannelFilters.verify();if(service.channelFilter(this,Native950ChannelFilters.index(a.componentId()),a.option()-2))Native950ChannelFilters.publish(player,channel,service.state(this));}return true;
        }
        if(action instanceof Native950SocialActions.Mutation) {
            Native950SocialActions.Mutation m=(Native950SocialActions.Mutation)action;
            if(ui!=null)ui.submitted(m);
            boolean changed=false;
            switch(m.kind()) {
                case KICK_FRIENDS_CHAT:service.friendsChat.kick(this,m.name());break;
                case JOIN_FRIENDS_CHAT:service.friendsChat.request(this,m.name());break;
                case ADD_FRIEND:changed=service.change(this,true,true,m.name());break;
                case REMOVE_FRIEND:changed=service.change(this,true,false,m.name());break;
                case ADD_IGNORE:changed=service.change(this,false,true,m.name(),m.temporary());break;
                case REMOVE_IGNORE:changed=service.change(this,false,false,m.name());break;
            }
            if(changed&&ui!=null)ui.refreshAfterMutation(m);
            return true;
        }
        if(action instanceof Native950SocialActions.Filters) {
            Native950SocialActions.Filters f=(Native950SocialActions.Filters)action;
            service.filters(this,f.publicChat(),f.privateChat(),f.trade());return true;
        }
        if(action instanceof Native950Actions.PublicChatAction) {
            Native950Actions.PublicChatAction m=(Native950Actions.PublicChatAction)action;
            String text=m.text()==null?"":m.text().trim();
            if(text.startsWith("::")||text.startsWith(";;"))return false;
            if(chatChannel==1&&guestChannel==0){service.friendsChat.send(this,m.text());return true;}
            if(chatChannel==2&&guestChannel<=1||chatChannel==3&&guestChannel==0){service.clans.send(this,chatChannel==3||guestChannel==1,m.text());return true;}
            if((chatChannel==4||chatChannel==5)&&guestChannel==0){Native950Grouping.send(player,m.text(),chatChannel==5,service::groupAllows);return true;}
            if(chatChannel!=0||guestChannel!=0){error("This chat channel is not available. Select Local Chat to speak nearby.");return true;}
            service.sendPublic(this,m.colour(),m.effect(),m.text());return true;
        }
        if(action instanceof Native950Actions.PrivateChatAction) {
            Native950Actions.PrivateChatAction m=(Native950Actions.PrivateChatAction)action;
            service.send(this,m.recipient(),m.text());return true;
        }
        return false;
    }
    void flushPublic(Native950Frames frames){service.flushPublic(this,frames);}
    public void publicMessage(Native950Packets.Packet packet){channel.write(packet);}
    public Player player(){return player;}
    public boolean ready(){return active.getAsBoolean()&&player.getRealChannel()==channel&&channel.isActive();}
    public void friends(List<Native950Social.Presence> rows) {
        List<Native950SocialPackets.Friend> friends=new ArrayList<>();
        for(Native950Social.Presence row:rows)friends.add(new Native950SocialPackets.Friend(row.display,row.world,Math.max(0,Math.min(6,service.friendsChat.rank(this,row.name)))));
        channel.write(Native950SocialPackets.friends(friends));
    }
    public void ignores(List<Native950Social.Ignored> rows) {
        List<String> permanent=new ArrayList<>();for(Native950Social.Ignored row:rows)if(!row.temporary)permanent.add(row.name);
        channel.write(Native950SocialPackets.ignores(permanent));
        for(Native950Social.Ignored row:rows)if(row.temporary)channel.write(Native950SocialPackets.ignore(row.name,true));
    }
    public void privacy(int value){channel.write(Native950SocialPackets.privateFilter(value));}
    public void filters(int publicChat,int trade){channel.write(Native950SocialPackets.chatFilters(publicChat,trade));}
    public void message(String sender,long id,String text){message(sender,id,text,0);}
    public void message(String sender,long id,String text,int rights){channel.write(Native950SocialPackets.privateReceived(sender,id,text,rights));}
    public void echo(String recipient,String text){channel.write(Native950SocialPackets.privateEcho(recipient,text));}
    public void error(String text){channel.write(Native950Packets.gameMessage(0,text));}
}
