package com.rs.game.player.client;

import com.rs.network.protocol.modern950.Native950FriendsChatPackets;
import com.rs.network.protocol.modern950.Native950Packets;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.function.LongSupplier;

/** Local self-hosted Friends Chat. Membership binds exact sessions, never a reusable player index.
 * Every online local account owns a channel; members may keep it open while its owner is offline.
 * Tag29 stores local channel preferences, owner access settings and ranks; roster members remain actual sessions. */
final class Native950FriendsChat {
    static final int TAG=29;
    private final Native950Social social;private final Thread owner;private final LongSupplier clock;
    private final Map<String,Set<String>> ownerFriends=new LinkedHashMap<>();
    private final Map<String,Native950FriendsChatSettings> configs=new LinkedHashMap<>();
    private final Map<String,Native950Social.Endpoint> online=new LinkedHashMap<>();
    private final Map<Native950Social.Endpoint,String> joined=new IdentityHashMap<>();
    private final Map<String,LinkedHashSet<Native950Social.Endpoint>> rooms=new LinkedHashMap<>();
    private final Map<Native950Social.Endpoint,Long> lastMessage=new IdentityHashMap<>();
    private final Map<String,Map<String,Long>> banned=new LinkedHashMap<>();
    Native950FriendsChat(Native950Social social,Thread owner,LongSupplier clock){this.social=social;this.owner=owner;this.clock=clock;}
    private void check(){if(Thread.currentThread()!=owner)throw new IllegalStateException("Friends Chat belongs to the world thread");}
    private static String name(Native950Social.Endpoint e){return Native950SocialState.canonical(e.player().getUsername());}
    static String display(String name){StringBuilder b=new StringBuilder();boolean next=true;for(char c:name.toCharArray()){b.append(next?Character.toUpperCase(c):c);next=c==' ';}return b.toString();}
    void login(Native950Social.Endpoint e){
        check();online.put(name(e),e);ownerFriends.put(name(e),new LinkedHashSet<>(social.state(e).friends));configs.put(name(e),Native950FriendsChatSettings.decode(Native950FeatureState.stored(e.player()).get(TAG)));String wanted=settings(e).channel;
        if(wanted!=null&&hasRoom(wanted,e)&&!banned(wanted,name(e))&&(wanted.equals(name(e))||online.containsKey(wanted)||rooms.containsKey(wanted))&&allowed(e,wanted,false))enter(e,wanted);
        else e.publicMessage(Native950FriendsChatPackets.leave());
    }
    void logout(Native950Social.Endpoint e){check();if(online.get(name(e))!=e)return;remove(e);online.remove(name(e));lastMessage.remove(e);}
    boolean joined(Native950Social.Endpoint e){check();return joined.containsKey(e);}
    String channel(Native950Social.Endpoint e){check();return joined.get(e);}
    boolean request(Native950Social.Endpoint e,String raw){
        check();if(!social.channelReady(e))return false;
        if(raw==null)return false;
        if(raw.trim().isEmpty()){
            if(!save(e,null))return false;remove(e);e.publicMessage(Native950FriendsChatPackets.leave());return true;
        }
        String target=Native950SocialState.canonical(raw);
        if(target==null){e.error("Enter a valid local character name (1-12 letters, numbers or spaces).");return false;}
        if(!online.containsKey(target)&&!rooms.containsKey(target)){e.error("That local Friends Chat is unavailable. Its owner must sign in first.");return false;}
        if(!allowed(e,target,false)){e.error("You do not have permission to enter that Friends Chat.");return false;}
        if(banned(target,name(e))){e.error("You are temporarily banned from this Friends Chat.");return false;}
        Set<Native950Social.Endpoint> room=rooms.get(target);
        if(room!=null&&room.size()>=Native950FriendsChatPackets.CAPACITY&&!room.contains(e)){e.error("That Friends Chat is full.");return false;}
        if(target.equals(joined.get(e))){publish(target);return true;}
        if(!save(e,target))return false;remove(e);enter(e,target);return true;
    }
    boolean canKick(Native950Social.Endpoint e){check();String target=joined.get(e);return social.channelReady(e)&&target!=null&&rank(target,name(e))>=config(target).kick;}
    private boolean banned(String room,String target){Map<String,Long> map=banned.get(room);if(map==null)return false;map.entrySet().removeIf(x->x.getValue()<=clock.getAsLong());return map.containsKey(target);}
    boolean kick(Native950Social.Endpoint e,String raw){
        check();if(!canKick(e)){e.error("You do not have permission to kick members of this Friends Chat.");return false;}
        String target=Native950SocialState.canonical(raw),room=joined.get(e);Native950Social.Endpoint victim=target==null?null:online.get(target);
        if(victim==null||!room.equals(joined.get(victim))){e.error("That player is not in your Friends Chat.");return false;}
        if(victim==e||rank(room,target)>=rank(room,name(e))){e.error("You cannot kick yourself or a member with equal or higher rank.");return false;}
        // Match the legacy910 one-hour channel ban, scoped to this runtime room and exact canonical name.
        Map<String,Long> bans=banned.computeIfAbsent(room,k->new LinkedHashMap<>());bans.entrySet().removeIf(x->x.getValue()<=clock.getAsLong());
        if(bans.size()>=500){e.error("Too many recent channel bans; please wait before banning another player.");return false;}
        if(!save(victim,null))return false;
        bans.put(target,clock.getAsLong()+3600000L);remove(victim);victim.publicMessage(Native950FriendsChatPackets.leave());
        victim.error("You have been kicked from the Friends Chat for one hour.");e.error("You kicked "+display(target)+" from your Friends Chat.");return true;
    }
    Native950FriendsChatSettings settings(Native950Social.Endpoint e){check();return config(name(e)).copy();}
    private Native950FriendsChatSettings config(String who){Native950FriendsChatSettings s=configs.get(who);return s==null?new Native950FriendsChatSettings():s;}
    int rank(Native950Social.Endpoint viewer,String other){return rank(name(viewer),other);}
    private int rank(String room,String member){if(room.equals(member))return 7;Set<String> friends=ownerFriends.get(room);if(friends==null||!friends.contains(member))return -1;Integer explicit=config(room).ranks.get(member);return explicit==null?0:explicit;}
    private boolean allowed(Native950Social.Endpoint e,String room,boolean speaking){Native950FriendsChatSettings s=config(room);return s.enabled&&(name(e).equals(room)||rank(room,name(e))>=(speaking?s.talk:s.enter));}
    private boolean save(Native950Social.Endpoint e,String target){Native950FriendsChatSettings next=settings(e);next.channel=target;return commit(e,next);}
    private boolean commit(Native950Social.Endpoint e,Native950FriendsChatSettings next){
        try{byte[] bytes=next.encode();Native950FeatureState.capture(e.player()).with(TAG,bytes);Native950FeatureState.put(e.player(),TAG,bytes);configs.put(name(e),next);return true;}
        catch(IllegalArgumentException full){e.error("Your saved community settings cannot be changed right now.");return false;}
    }
    boolean configure(Native950Social.Endpoint e,int component,int option,String title){
        check();if(!social.channelReady(e))return false;Native950FriendsChatSettings next=settings(e);
        if(component==9){if(option==2)next.enabled=false;else{if(title==null||Native950SocialState.canonical(title)==null){e.error("Use 1-12 letters, numbers or spaces for the channel prefix.");return false;}next.title=title.trim();if(next.title.length()>12){e.error("The channel prefix may contain at most 12 characters.");return false;}next.enabled=true;}}
        else if((component==11||component==13)&&option>=1&&option<=9){if(component==11)next.enter=option-2;else next.talk=option-2;}
        else if(component==15&&option>=4&&option<=9)next.kick=option-2;else return false;
        if(!commit(e,next))return false;changedSettings(name(e));return true;
    }
    void friendListChanged(Native950Social.Endpoint e){check();Set<String> names=new LinkedHashSet<>(social.state(e).friends);ownerFriends.put(name(e),names);Native950FriendsChatSettings next=settings(e);if(next.ranks.keySet().retainAll(names))commit(e,next);changedSettings(name(e));}
    boolean setRank(Native950Social.Endpoint e,String raw,int rank){
        check();if(!social.channelReady(e)||rank<0||rank>6)return false;String member=Native950SocialState.canonical(raw);
        if(member==null||!social.state(e).friends.contains(member)){e.error("Add that player to your friends list before assigning a channel rank.");return false;}
        Native950FriendsChatSettings next=settings(e);if(rank==0)next.ranks.remove(member);else next.ranks.put(member,rank);
        if(!commit(e,next))return false;social.refreshFriends(e);changedSettings(name(e));return true;
    }
    private void changedSettings(String room){
        Set<Native950Social.Endpoint> members=rooms.get(room);if(members!=null)for(Native950Social.Endpoint member:new ArrayList<>(members))if(!allowed(member,room,false)){
            remove(member);member.publicMessage(Native950FriendsChatPackets.leave());member.error("This Friends Chat is disabled or its entry requirements changed.");
        }
        publish(room);
    }
    private boolean hasRoom(String target,Native950Social.Endpoint e){Set<Native950Social.Endpoint> room=rooms.get(target);return room==null||room.contains(e)||room.size()<Native950FriendsChatPackets.CAPACITY;}
    private void enter(Native950Social.Endpoint e,String target){joined.put(e,target);rooms.computeIfAbsent(target,k->new LinkedHashSet<>()).add(e);publish(target);}
    private void remove(Native950Social.Endpoint e){String target=joined.remove(e);if(target==null)return;Set<Native950Social.Endpoint> room=rooms.get(target);if(room==null)return;room.remove(e);if(room.isEmpty())rooms.remove(target);else publish(target);}
    // Packet29 compares member bytes with the current appearance name to set self-rank.
    private static String appearance(Native950Social.Endpoint e){return e.player().hasDisplayName()?e.player().getDisplayName():e.player().getUsername();}
    private String ownerAppearance(String canonical){Native950Social.Endpoint e=online.get(canonical);return e==null?canonical:appearance(e);}
    private void publish(String target){
        Set<Native950Social.Endpoint> room=rooms.get(target);if(room==null)return;
        List<Native950FriendsChatPackets.Member> rows=new ArrayList<>();
        for(Native950Social.Endpoint e:room)if(social.channelReady(e))rows.add(new Native950FriendsChatPackets.Member(appearance(e),1,rank(target,name(e))));
        rows.sort(Comparator.comparing(m->m.name));Native950Packets.Packet packet=Native950FriendsChatPackets.roster(ownerAppearance(target),config(target).title(target),config(target).kick,rows);
        for(Native950Social.Endpoint e:room)if(social.channelReady(e))e.publicMessage(packet);
    }
    boolean send(Native950Social.Endpoint e,String text){
        check();if(!social.channelReady(e))return false;String target=joined.get(e);
        if(target==null){e.error("Join a Friends Chat before speaking in that channel.");return false;}
        if(!allowed(e,target,true)){e.error("You do not have permission to speak in this Friends Chat.");return false;}
        if(text==null||text.trim().isEmpty()||text.length()>256)return false;
        for(char c:text.toCharArray())if(Character.isISOControl(c))return false;
        long now=clock.getAsLong();if(e.player().isPermMuted()||e.player().getMuted()>now){e.error("You are currently muted.");return false;}
        Long previous=lastMessage.get(e);if(previous!=null&&now-previous<600){e.error("Please wait a moment before sending another message.");return false;}
        Native950Packets.Packet packet;
        try{packet=Native950FriendsChatPackets.message(display(name(e)),config(target).title(target),social.nextChannelMessageId(),text,Native950ChatCrown.rights(e.player()));}
        catch(IllegalArgumentException invalid){e.error("That message is too long or contains unsupported characters.");return false;}
        lastMessage.put(e,now);
        for(Native950Social.Endpoint recipient:rooms.get(target))if(social.channelAllows(recipient,e,0))recipient.publicMessage(packet);
        return true;
    }
    static byte[] encode(String target){if(target==null)return null;if(!target.equals(Native950SocialState.canonical(target)))throw new IllegalArgumentException("Channel name");byte[] name=target.getBytes(StandardCharsets.US_ASCII);byte[] bytes=new byte[name.length+1];bytes[0]=1;System.arraycopy(name,0,bytes,1,name.length);return bytes;}
    static String decode(byte[] bytes){if(bytes!=null&&bytes.length>0&&bytes[0]==2)return Native950FriendsChatSettings.decode(bytes).channel;if(bytes==null||bytes.length<2||bytes.length>13||bytes[0]!=1)return null;String name=new String(bytes,1,bytes.length-1,StandardCharsets.US_ASCII);return name.equals(Native950SocialState.canonical(name))?name:null;}
}
