package com.rs.game.player.client;

import com.rs.game.player.Player;
import com.rs.network.protocol.modern950.Native950Packets;
import com.rs.network.protocol.modern950.Native950PublicChatPackets;
import java.util.*;
import java.util.function.LongSupplier;

/** World-thread social service. A binding is an exact live session, never just a reused player index. */
final class Native950Social {
    private static final Object BINDING_KEY=new Object();
    interface Endpoint {
        Player player(); boolean ready();
        void friends(List<Presence> rows); void ignores(List<Ignored> names);
        void privacy(int value); void filters(int publicChat,int trade); void message(String sender,long id,String text);
        default void message(String sender,long id,String text,int rights){message(sender,id,text);}
        void echo(String recipient,String text); void error(String text);
        default void publicMessage(Native950Packets.Packet packet) {}
    }
    static final class Presence {
        final String name,display;final int world;
        Presence(String name,String display,int world){this.name=name;this.display=display;this.world=world;}
    }
    static final class Ignored {
        final String name;final boolean temporary;
        Ignored(String name,boolean temporary){this.name=name;this.temporary=temporary;}
    }
    private static final class Binding {
        final Native950Social service;
        final Endpoint endpoint;final String name;
        Native950SocialState state;long lastMessage=Long.MIN_VALUE,lastPublic=Long.MIN_VALUE,publicCursor;
        final Set<String> temporaryIgnores=new LinkedHashSet<>();
        Binding(Native950Social service,Endpoint endpoint,String name,Native950SocialState state){this.service=service;this.endpoint=endpoint;this.name=name;this.state=state;}
    }
    private final Thread owner;private final LongSupplier clock;
    final Native950FriendsChat friendsChat;
    final Native950Clans clans;
    private final Map<String,Binding> online=new LinkedHashMap<>();
    private long nextMessageId,publicSequence;
    private static final int MAX_PUBLIC_PENDING=64, PUBLIC_RADIUS=24;
    private static final long PUBLIC_LIFETIME_MS=1200;
    private final Deque<PublicMessage> publicMessages=new ArrayDeque<>();
    private static final class PublicMessage {
        final Binding sender;final long sequence,time;final int index;final Native950Packets.Packet packet;
        PublicMessage(Binding sender,long sequence,long time,Native950Packets.Packet packet) {
            this.sender=sender;this.sequence=sequence;this.time=time;this.packet=packet;this.index=sender.endpoint.player().getIndex();
        }
    }
    Native950Social(Thread owner){this(owner,System::currentTimeMillis);}
    Native950Social(Thread owner,LongSupplier clock){this(owner,clock,new Native950ClansStore(null));}
    Native950Social(Thread owner,Native950ClansStore store){this(owner,System::currentTimeMillis,store);}
    Native950Social(Thread owner,LongSupplier clock,Native950ClansStore store){this.owner=Objects.requireNonNull(owner);this.clock=Objects.requireNonNull(clock);nextMessageId=clock.getAsLong()&0xffffffffffL;friendsChat=new Native950FriendsChat(this,owner,clock);clans=new Native950Clans(this,owner,clock,Objects.requireNonNull(store));}
    private void checkThread(){if(Thread.currentThread()!=owner)throw new IllegalStateException("Social state belongs to the world thread");}
    void join(Endpoint endpoint) {
        checkThread();Objects.requireNonNull(endpoint);
        String name=Native950SocialState.canonical(endpoint.player().getUsername());
        if(name==null||!endpoint.ready())throw new IllegalStateException("Social session is not ready");
        if(online.containsKey(name))throw new IllegalStateException("Social username already attached");
        Native950SocialState state=Native950SocialState.decode(Native950FeatureState.stored(endpoint.player()).get(Native950SocialState.TAG)).withoutSelf(name);
        Binding binding=new Binding(this,endpoint,name,state);binding.publicCursor=publicSequence;online.put(name,binding);endpoint.player().getTemporaryAttributtes().put(BINDING_KEY,binding);
        friendsChat.login(endpoint);clans.login(endpoint);endpoint.privacy(state.privacy);endpoint.filters(state.publicChat,state.trade);publishFriends(binding);
        List<Ignored> ignores=new ArrayList<>();for(String ignored:state.ignores)ignores.add(new Ignored(ignored,false));
        endpoint.ignores(ignores);changedPresence(name);
    }
    void leave(Endpoint endpoint) {
        checkThread();Binding binding=find(endpoint);
        if(binding==null)return;friendsChat.logout(endpoint);clans.logout(endpoint);online.remove(binding.name);endpoint.player().getTemporaryAttributtes().remove(BINDING_KEY,binding);changedPresence(binding.name);
    }
    private Binding find(Endpoint endpoint) {
        if(endpoint==null||endpoint.player()==null)return null;
        Binding found=online.get(Native950SocialState.canonical(endpoint.player().getUsername()));
        return found!=null&&found.endpoint==endpoint?found:null;
    }
    private Binding active(Endpoint endpoint){Binding binding=find(endpoint);return binding!=null&&endpoint.ready()?binding:null;}
    private static String display(String name) {
        // A living-world player is known everywhere by its persona name, never by the reserved bot- username.
        String persona=Native950LivePersona.displayFor(name);
        if(persona!=null)return persona;
        StringBuilder result=new StringBuilder(name.length());boolean capital=true;
        for(char c:name.toCharArray()){result.append(capital?Character.toUpperCase(c):c);capital=c==' ';}return result.toString();
    }
    private String resolve(String raw) {
        String name=Native950SocialState.canonical(raw);if(name==null)return null;
        if(online.containsKey(name))return name;
        String found=null;
        for(Binding row:online.values())if(row.endpoint.ready()&&name.equals(Native950SocialState.canonical(row.endpoint.player().getDisplayName()))) {
            if(found!=null&&!found.equals(row.name))return null;found=row.name;
        }
        if(found==null){String persona=Native950LivePersona.usernameFor(raw);if(persona!=null)return persona;}
        return found==null?name:found;
    }
    private boolean visible(Binding target,Binding viewer) {
        return target!=null&&target.endpoint.ready()&&target.state.privacy!=Native950SocialState.OFF
                &&(target.state.privacy==Native950SocialState.ON||target.state.friends.contains(viewer.name));
    }
    private Presence presence(String name,Binding viewer) {
        Binding target=online.get(name);boolean visible=visible(target,viewer);
        return new Presence(name,display(name),visible?1:0);
    }
    void refreshFriends(Endpoint e){checkThread();Binding b=active(e);if(b!=null)publishFriends(b);}
    private void publishFriends(Binding binding) {
        List<Presence> rows=new ArrayList<>();for(String friend:binding.state.friends)rows.add(presence(friend,binding));
        binding.endpoint.friends(rows);
    }
    private void changedPresence(String name) {
        for(Binding viewer:online.values())if(viewer.endpoint.ready()&&viewer.state.friends.contains(name))
            viewer.endpoint.friends(Collections.singletonList(presence(name,viewer)));
    }
    private boolean commit(Binding binding,Native950SocialState state) {
        try{byte[] encoded=state.encode();Native950FeatureState.capture(binding.endpoint.player()).with(Native950SocialState.TAG,encoded);Native950FeatureState.put(binding.endpoint.player(),Native950SocialState.TAG,encoded);}
        catch(IllegalArgumentException full){binding.endpoint.error("Your saved social list cannot be expanded right now.");return false;}
        binding.state=state;return true;
    }
    boolean change(Endpoint endpoint,boolean friend,boolean add,String raw) {return change(endpoint,friend,add,raw,false);}
    boolean change(Endpoint endpoint,boolean friend,boolean add,String raw,boolean temporary) {
        checkThread();Binding binding=active(endpoint);if(binding==null)return false;
        String name=resolve(raw);
        if(name==null){endpoint.error("Enter a valid character name (1-12 letters, numbers or spaces).");return false;}
        if(name.equals(binding.name)){endpoint.error("You cannot add yourself to a social list.");return false;}
        List<String> list=new ArrayList<>(friend?binding.state.friends:binding.state.ignores);
        if(!friend)list.addAll(binding.temporaryIgnores);
        List<String> other=friend?binding.state.ignores:binding.state.friends;
        if(add&&list.contains(name)){endpoint.error("That player is already on your "+(friend?"friends":"ignore")+" list.");return false;}
        if(!add&&!list.contains(name))return false;
        if(add&&(other.contains(name)||(friend&&binding.temporaryIgnores.contains(name)))){endpoint.error("Remove that player from your "+(friend?"ignore":"friends")+" list first.");return false;}
        if(add&&list.size()>=Native950SocialState.CAPACITY){endpoint.error("Your "+(friend?"friends":"ignore")+" list is full.");return false;}
        if(!friend&&add&&temporary)binding.temporaryIgnores.add(name);
        else if(!friend&&!add&&binding.temporaryIgnores.contains(name))binding.temporaryIgnores.remove(name);
        else if(!commit(binding,binding.state.change(friend,add,name)))return false;
        // The native remove sender removes the selected row locally. Updates are merge packets.
        if(friend){friendsChat.friendListChanged(endpoint);if(add)endpoint.friends(Collections.singletonList(presence(name,binding)));changedPresence(binding.name);}
        else if(add)endpoint.ignores(Collections.singletonList(new Ignored(name,temporary)));
        return true;
    }
    boolean privacy(Endpoint endpoint,int value) {
        checkThread();Binding binding=active(endpoint);if(binding==null||value<0||value>2)return false;
        if(value!=binding.state.privacy&&!commit(binding,binding.state.privacy(value)))return false;
        endpoint.privacy(value);changedPresence(binding.name);return true;
    }
    boolean filters(Endpoint endpoint,int publicChat,int privateChat,int trade) {
        checkThread();Binding binding=active(endpoint);if(binding==null||publicChat<0||publicChat>3||privateChat<0||privateChat>2||trade<0||trade>2)return false;
        if(!commit(binding,binding.state.filters(publicChat,privateChat,trade)))return false;
        endpoint.privacy(privateChat);endpoint.filters(publicChat,trade);changedPresence(binding.name);return true;
    }
    static boolean allowsTrade(Player recipient,Player sender) {
        if(recipient==null||sender==null)return false;
        String name=Native950SocialState.canonical(sender.getUsername());if(name==null)return false;
        Object value=recipient.getTemporaryAttributtes().get(BINDING_KEY);
        Binding binding=value instanceof Binding?(Binding)value:null;
        Native950SocialState state=binding==null?Native950SocialState.decode(Native950FeatureState.stored(recipient).get(Native950SocialState.TAG)):binding.state;
        return state.trade!=2&&!state.ignores.contains(name)&&(binding==null||!binding.temporaryIgnores.contains(name))
                &&(state.trade==0||state.friends.contains(name));
    }
    boolean channelFilter(Endpoint endpoint,int index,int value){checkThread();Binding b=active(endpoint);return b!=null&&index>=0&&index<4&&value>=0&&value<=2&&commit(b,b.state.channelFilter(index,value));}
    boolean channelAllows(Endpoint recipient,Endpoint sender,int index){if(!channelAllows(recipient,sender))return false;Binding r=active(recipient),s=active(sender);int mode=r.state.channelFilters[index];return r==s||mode!=2&&(index==3||mode!=1||r.state.friends.contains(s.name));}
    static boolean allowsLocalInvite(Player recipient,Player sender){if(recipient==null||sender==null)return false;Object rv=recipient.getTemporaryAttributtes().get(BINDING_KEY),sv=sender.getTemporaryAttributtes().get(BINDING_KEY);if(!(rv instanceof Binding)||!(sv instanceof Binding))return false;Binding r=(Binding)rv,s=(Binding)sv;return r.endpoint.player()==recipient&&s.endpoint.player()==sender&&r.endpoint.ready()&&s.endpoint.ready()&&!r.state.ignores.contains(s.name)&&!r.temporaryIgnores.contains(s.name);}
    boolean groupAllows(Player recipient,Player sender){checkThread();Binding r=online.get(Native950SocialState.canonical(recipient.getUsername())),s=online.get(Native950SocialState.canonical(sender.getUsername()));return r!=null&&s!=null&&r.endpoint.player()==recipient&&s.endpoint.player()==sender&&channelAllows(r.endpoint,s.endpoint,3);}
    long nextChannelMessageId(){checkThread();nextMessageId=(nextMessageId+1)&0xffffffffffL;return nextMessageId;}
    boolean channelReady(Endpoint endpoint){checkThread();return active(endpoint)!=null;}
    boolean channelAllows(Endpoint recipient,Endpoint sender){
        checkThread();Binding r=active(recipient),s=active(sender);
        return r!=null&&s!=null&&!r.state.ignores.contains(s.name)&&!r.temporaryIgnores.contains(s.name);
    }
    boolean send(Endpoint endpoint,String raw,String text) {
        checkThread();Binding sender=active(endpoint);if(sender==null)return false;
        if(text==null||text.trim().isEmpty()||text.length()>256||text.indexOf('\0')>=0)return false;
        for(char c:text.toCharArray())if(Character.isISOControl(c))return false;
        if(endpoint.player().isPermMuted()||endpoint.player().getMuted()>clock.getAsLong()){endpoint.error("You are currently muted.");return false;}
        String name=resolve(raw);Binding target=name==null?null:online.get(name);
        if(target==sender){endpoint.error("You cannot message yourself.");return false;}
        if(name!=null&&(sender.state.ignores.contains(name)||sender.temporaryIgnores.contains(name))){endpoint.error("Remove that player from your ignore list first.");return false;}
        if(!visible(target,sender)||(target.state.ignores.contains(sender.name)||target.temporaryIgnores.contains(sender.name))){endpoint.error("That player is unavailable.");return false;}
        if(sender.state.privacy==Native950SocialState.OFF){endpoint.error("Turn Private Chat on before sending a message.");return false;}
        long now=clock.getAsLong();if(sender.lastMessage!=Long.MIN_VALUE&&now-sender.lastMessage<600){endpoint.error("Please wait a moment before sending another message.");return false;}
        // Current ordinary PM receive/echo readers escape brackets via0x140100920 before rendering.
        // Keep original wire text so that literal tags are escaped exactly once by the client.
        if(!endpoint.ready()||!target.endpoint.ready())return false;
        sender.lastMessage=now;nextMessageId=(nextMessageId+1)&0xffffffffffL;
        target.endpoint.message(display(sender.name),nextMessageId,text,Native950ChatCrown.rights(sender.endpoint.player()));
        endpoint.echo(display(target.name),text);return true;
    }
    /** Admission uses input-time mute/text limits; output waits for each recipient's PLAYER_INFO. */
    boolean sendPublic(Endpoint endpoint,int colour,int effect,String text) {
        checkThread();Binding sender=active(endpoint);if(sender==null)return false;
        if(text==null||text.trim().isEmpty()||text.length()>256)return false;
        for(char c:text.toCharArray())if(Character.isISOControl(c))return false;
        long now=clock.getAsLong();
        if(endpoint.player().isPermMuted()||endpoint.player().getMuted()>now){endpoint.error("You are currently muted.");return false;}
        if(sender.lastPublic!=Long.MIN_VALUE&&now-sender.lastPublic<600){endpoint.error("Please wait a moment before sending another message.");return false;}
        // Reader0x1400f15fc escapes brackets before both overhead and chatbox rendering.
        Native950Packets.Packet packet;
        try{packet=Native950PublicChatPackets.message(endpoint.player().getIndex(),colour,effect,text,Native950ChatCrown.rights(endpoint.player()));}
        catch(IllegalArgumentException invalid){endpoint.error("That message is too long or contains unsupported characters.");return false;}
        sender.lastPublic=now;
        while(publicMessages.size()>=MAX_PUBLIC_PENDING)publicMessages.removeFirst();
        publicMessages.addLast(new PublicMessage(sender,++publicSequence,now,packet));
        if(!endpoint.player().isBot())Native950LiveBots.humanChat(endpoint.player(),text);
        return true;
    }
    /** Called immediately after this viewer's frame. No backlog is replayed on join or later visibility. */
    void flushPublic(Endpoint endpoint,Native950Frames frames) {
        checkThread();Binding viewer=active(endpoint);if(viewer==null||frames==null)return;
        long now=clock.getAsLong();
        for(PublicMessage message:publicMessages) {
            if(message.sequence<=viewer.publicCursor)continue;
            Binding sender=message.sender;Player speaker=sender.endpoint.player(),recipient=endpoint.player();
            if(active(sender.endpoint)!=sender||speaker.getIndex()!=message.index||!speaker.isRunning()||speaker.hasFinished()
                    ||speaker.isPermMuted()||speaker.getMuted()>now||now-message.time>PUBLIC_LIFETIME_MS||now<message.time)continue;
            if(!recipient.isRunning()||recipient.hasFinished()||recipient.getPlane()!=speaker.getPlane()
                    ||Math.abs(recipient.getX()-speaker.getX())>PUBLIC_RADIUS||Math.abs(recipient.getY()-speaker.getY())>PUBLIC_RADIUS)continue;
            if(viewer!=sender&&(viewer.state.publicChat==2||(viewer.state.publicChat==1&&!viewer.state.friends.contains(sender.name))
                    ||viewer.state.ignores.contains(sender.name)||viewer.temporaryIgnores.contains(sender.name)))continue;
            // Mode3 hides chatbox text in the client but keeps overheads; self echo also stays client-owned.
            if(frames.canReceivePublicChat(recipient,speaker)&&endpoint.ready())endpoint.publicMessage(message.packet);
        }
        viewer.publicCursor=publicSequence;
    }
    Native950SocialState state(Endpoint endpoint){checkThread();Binding b=find(endpoint);return b==null?null:b.state;}
    /** DIALOGUE-UI (boss instance protection, "Friends only"): true when {@code other} is on {@code owner}'s Friends List. */
    static boolean hasFriend(Player owner,Player other){
        if(owner==null||other==null)return false;
        String name=Native950SocialState.canonical(other.getUsername());if(name==null)return false;
        Object value=owner.getTemporaryAttributtes().get(BINDING_KEY);
        Native950SocialState state=value instanceof Binding?((Binding)value).state:Native950SocialState.decode(Native950FeatureState.stored(owner).get(Native950SocialState.TAG));
        return state.friends.contains(name);
    }
    /** DIALOGUE-UI (boss instance protection, "Friends Chat only"): the Friends Chat channel {@code p} is in, or null. */
    static String friendsChannel(Player p){
        Object value=p==null?null:p.getTemporaryAttributtes().get(BINDING_KEY);
        if(!(value instanceof Binding))return null;
        Binding binding=(Binding)value;
        if(binding.endpoint.player()!=p)return null;
        try{return binding.service.friendsChat.channel(binding.endpoint);}catch(RuntimeException otherThread){return null;}
    }
    static boolean friendOrClan(Player recipient,Player sender){
        if(recipient==null||sender==null)return false;
        Object value=recipient.getTemporaryAttributtes().get(BINDING_KEY);String name=Native950SocialState.canonical(sender.getUsername());
        if(!(value instanceof Binding))return Native950SocialState.decode(Native950FeatureState.stored(recipient).get(Native950SocialState.TAG)).friends.contains(name);
        Binding binding=(Binding)value;
        if(binding.state.friends.contains(name))return true;
        Native950ClansStore.Clan clan=binding.service.clans.own(binding.endpoint);
        return clan!=null&&clan.members.containsKey(name);
    }
    int size(){checkThread();return online.size();}
}
