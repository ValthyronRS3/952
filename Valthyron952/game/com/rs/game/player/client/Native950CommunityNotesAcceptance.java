package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.World;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.player.Player;
import com.rs.network.modern.Native950GameTransport;
import com.rs.network.modern.Native950Isaac;
import com.rs.network.protocol.modern950.*;
import io.netty.buffer.*;
import io.netty.channel.embedded.EmbeddedChannel;
import io.netty.util.ReferenceCountUtil;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicLong;

/** Actual950 cache, encrypted client packets and disposable saved character profiles. */
public final class Native950CommunityNotesAcceptance {
    private static int checks,inputs,frames;
    private static void require(boolean ok,String why){checks++;if(!ok)throw new AssertionError(why);}
    public static void main(String[] args)throws Exception{
        if(args.length!=1)throw new IllegalArgumentException("Usage: Native950CommunityNotesAcceptance <950-cache>");
        System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");
        Cache.initFlatReadOnly(Paths.get(args[0]));
        Native950World.getInstance().execute(()->{run();return null;}).get(180,TimeUnit.SECONDS);
        System.out.println("PASS native community/notes: "+checks+" checks; "+inputs+" encrypted inputs; "+frames+" decoded frames; actual cache and disposable saved profiles");
    }
    private static void run()throws Exception{
        Path dir=Files.createTempDirectory("950-community-notes-");AtomicLong clock=new AtomicLong(1000);
        Native950Social hub=new Native950Social(Thread.currentThread(),clock::get);
        Native950SocialUi.verify();Native950NotesUi.verify();Native950ClansUi.verify();Native950ChannelFilters.verify();
        try(Fixture a=new Fixture("r8alice",1,hub,dir);Fixture b=new Fixture("r8bob",2,hub,dir);Fixture c=new Fixture("r8charlie",3,hub,dir)){
            a.player.getInterfaceManager().registerNativeOpen(1109,1477,557);
            a.click(1109,13,-1);require(a.player.getInterfaceManager().containsInterface(1469),"join uses native input frame");
            byte[] script=a.last(35);require(java.nio.ByteBuffer.wrap(script,script.length-4,4).getInt()==111,"current join script111");
            a.mutate(74,"r8alice",false);require(!a.player.getInterfaceManager().containsInterface(1469),"native74 releases input frame");
            require(Native950FriendsChat.decode(Native950FeatureState.stored(a.player).get(29)).equals("r8alice"),"own local channel selected");
            b.mutate(74,"r8alice",false);a.drain();require(a.last(29).length>0&&b.last(29).length>0,"native rosters reach both real members");
            a.send(99,new byte[]{1,0});a.speak("Hello friends <img=1>");b.drain();c.drain();
            require(a.count(60)==1&&b.count(60)==1&&c.count(60)==0,"Friends channel uses native60 for members only");require(a.count(89)==0&&b.count(89)==0,"never leaks Friends Chat into local public");
            require(friendText(b.last(60)).equals("Hello friends <img=1>"),"actual-cache Huffman preserved for single native escaping");
            b.mutate(111,"r8alice",true);clock.addAndGet(600);a.speak("ignored");b.drain();require(b.count(60)==1,"temporary ignore applies to channel messages");
            b.mutate(1,"r8alice",false);clock.addAndGet(600);a.speak("visible again");b.drain();require(b.count(60)==2,"ignore removal resumes current chat");
            a.click(1109,48,-1);require(a.player.getInterfaceManager().containsInterface(1469),"owner kick acquires native prompt");
            a.mutate(55,"r8bob",false);b.drain();require(b.last(29).length==0,"native55 kicks actual target");
            b.mutate(74,"r8alice",false);require(b.last(29).length==0,"banned target cannot rejoin");clock.addAndGet(3600000);b.mutate(74,"r8alice",false);require(b.last(29).length>0,"legacy one-hour ban expires");
            b.player.getInterfaceManager().registerNativeOpen(137,1477,421);b.click(137,223,-1,3);b.click(137,243,-1,4);
            Native950SocialState filters=Native950SocialState.decode(Native950FeatureState.stored(b.player).get(15));require(filters.privacy==1&&filters.trade==2,"Private and Requests filters are saved through real interface actions");
            a.mutate(4,"r8bob",false);a.send(105,new byte[]{'r','8','b','o','b',0,6});
            a.click(1109,7,-1);require(a.player.getInterfaceManager().getInterfaceParentId(1108)==((1477<<16)|736),"Friends Setup uses authored slot1007");
            a.click(1108,9,-1);a.send(53,"Our team\0".getBytes(StandardCharsets.ISO_8859_1));require(Native950FriendsChatSettings.decode(Native950FeatureState.stored(a.player).get(29)).title.equals("Our team"),"native Name input saves channel prefix");
            a.click(1108,11,-1,3);a.click(1108,13,-1,3);a.click(1108,15,-1,8);
            Native950FriendsChatSettings prefs=Native950FriendsChatSettings.decode(Native950FeatureState.stored(a.player).get(29));require(prefs.enter==1&&prefs.talk==1&&prefs.kick==6&&prefs.ranks.get("r8bob")==6,"current setup menu order and native105 rank persisted");
            a.click(1108,33,-1);require(!a.player.getInterfaceManager().containsInterface(1108),"setup Close retires owned central window");
            a.player.getInterfaceManager().registerNativeOpen(1440,1477,513);a.click(1440,100,-1);require(a.player.getInterfaceManager().containsInterface(1469),"native Clan create prompt");a.send(17,"Local team\0".getBytes(StandardCharsets.ISO_8859_1));require(clan(hub,a.player,false).title.equals("Local team"),"explicit clan create committed");
            a.click(1440,124,-1);require(a.player.getInterfaceManager().getInterfaceParentId(1096)==((1477<<16)|736),"native Clan Settings mounted");a.click(1096,80,-1);require(!clan(hub,a.player,false).guestEnter,"guest permission disabled");a.click(1096,80,-1);a.click(1096,121,-1);a.send(17,"A real local clan\0".getBytes(StandardCharsets.ISO_8859_1));a.click(1096,608,-1);
            c.player.getInterfaceManager().registerNativeOpen(1440,1477,513);c.click(1440,157,-1);c.send(17,"Local team\0".getBytes(StandardCharsets.ISO_8859_1));require(c.last(64).length>1&&c.last(64)[0]==-1,"native Guest Join committed");
            a.send(99,new byte[]{2,0});a.speak("Hello clan");c.drain();require(a.count(22)==1&&c.count(22)==1&&b.count(22)==0,"own and guest receive native clan packet22 only");require(a.last(22)[0]==0&&c.last(22)[0]==-1,"own0 and guest-1 selectors");
            c.player.getInterfaceManager().registerNativeOpen(137,1477,421);c.click(137,238,-1,4);clock.addAndGet(600);a.speak("hidden guest channel");c.drain();require(c.count(22)==1,"native Guest Off stops delivery");c.click(137,238,-1,2);c.send(99,new byte[]{3,0});c.speak("Guest reply");a.drain();require(a.count(22)==3,"guest selector3 routes correctly");
            a.click(1440,132,-1);a.send(17,"r8bob\0".getBytes(StandardCharsets.ISO_8859_1));b.player.getInterfaceManager().registerNativeOpen(1440,1477,513);b.click(1440,100,-1);require(clan(hub,b.player,false)!=null,"native invitation accepted by actual local character");
            a.click(1440,124,-1);a.click(1096,26,1);a.click(1096,61,-1);a.send(17,"100\0".getBytes(StandardCharsets.ISO_8859_1));require(clan(hub,b.player,false).rank("r8bob")==100,"native selected member rank saved");a.click(1096,608,-1);
            a.player.getInterfaceManager().registerNativeOpen(34,1477,546);Native950NotesUi notes=new Native950NotesUi(a.player,a.channel,()->true);
            notes.opened(34);require(notes.handle(clickAction(34,16,1,1)),"native Notes Add grouped child1 handled");
            require(notes.handle((Native950Actions.StringDialogueAction)Native950Actions.decode(17,"Meet at the bank\0".getBytes(StandardCharsets.ISO_8859_1))),"native notes text accepted");a.drain();
            require(Native950NotesUi.decode(Native950FeatureState.stored(a.player).get(25)).get(0).text.equals("Meet at the bank"),"new note stored in feature25");
            notes.handle(clickAction(34,12,0,3));notes.handle(clickAction(975,9,-1,1));a.drain();require(Native950NotesUi.decode(Native950FeatureState.stored(a.player).get(25)).get(0).colour==3,"red native colour saved");
            a.player.getInventory().items.set(0,new Item(995,12345));notes.close();a.close();b.drain();
            try(Fixture restored=new Fixture("r8alice",1,hub,dir)){
                List<Native950NotesUi.Note> saved=Native950NotesUi.decode(Native950FeatureState.stored(restored.player).get(25));
                require(saved.size()==1&&saved.get(0).text.equals("Meet at the bank")&&saved.get(0).colour==3,"note and colour survive actual character save/relogin");
                require(Native950FriendsChat.decode(Native950FeatureState.stored(restored.player).get(29)).equals("r8alice")&&restored.last(29).length>0,"saved Friends channel rejoined");
                require(Native950FriendsChatSettings.decode(Native950FeatureState.stored(restored.player).get(29)).title.equals("Our team"),"prefix and access settings survive save/relogin");
                require(restored.player.getInventory().getItem(0).getAmount()==12345,"community progress preserves economic snapshot");
                restored.player.getInterfaceManager().registerNativeOpen(1109,1477,557);restored.click(1109,13,-1);require(restored.last(29).length==0,"native Leave Chat clears roster");
            }
        }
        require(hub.size()==0,"all exact session bindings retired");
    }
    private static Native950ClansStore.Clan clan(Native950Social hub,Player player,boolean ignored){return hub.clans.own(new Native950Social.Endpoint(){public Player player(){return player;}public boolean ready(){return false;}public void friends(List<Native950Social.Presence> x){}public void ignores(List<Native950Social.Ignored>x){}public void privacy(int x){}public void filters(int x,int y){}public void message(String x,long y,String z){}public void echo(String x,String y){}public void error(String x){}});}
    private static Native950Actions.InterfaceAction clickAction(int face,int component,int slot,int option){int hash=face<<16|component;int[] opcodes={18,122,89,100};return (Native950Actions.InterfaceAction)Native950Actions.decode(opcodes[option-1],new byte[]{-1,-1,-1,(byte)(hash>>>16),(byte)(hash>>>24),(byte)hash,(byte)(hash>>>8),(byte)(slot>>>8),(byte)slot});}
    private static String friendText(byte[] raw)throws Exception{ByteBuf body=Unpooled.wrappedBuffer(raw);try{require(body.readUnsignedByte()==0,"FC current name flag");String sender=string(body);require(string(body).equals("R8alice"),"actual channel title");require(body.readUnsignedShort()>=0,"message high id");body.readUnsignedMedium();require(body.readUnsignedByte()==0,"ordinary FC rights");byte[] rest=new byte[body.readableBytes()];body.readBytes(rest);ByteArrayOutputStream wrapped=new ByteArrayOutputStream();wrapped.write(sender.getBytes(StandardCharsets.ISO_8859_1));wrapped.write(0);wrapped.write(rest);return ((Native950Actions.PrivateChatAction)Native950Actions.decode(72,wrapped.toByteArray())).text();}finally{body.release();}}
    private static final class Fixture implements AutoCloseable {
        final int[] seed={41,29,17,3};final Native950Isaac clientCipher=new Native950Isaac(seed),outCipher=new Native950Isaac(seed);
        final Native950GameTransport transport=new Native950GameTransport(new Native950Isaac(seed),new Native950Isaac(seed),Thread.currentThread(),256,128);
        final EmbeddedChannel channel=new EmbeddedChannel(transport);final Player player;final Native950Session session;
        final Map<Integer,List<byte[]>> received=new HashMap<>();boolean closed;
        Fixture(String name,int index,Native950Social hub,Path directory)throws Exception {
            Native950SaveStore store=new Native950SaveStore(directory);Native950Save saved=store.load(name);
            player=Player.createNative950(name,new WorldTile(3217+index,3258,0),channel);World.addNative950Player(player,index);Native950World.installVarpSink(player);
            Native950ItemCatalog catalog=new Native950ItemCatalog(Collections.<Native950ItemCatalog.Entry>emptyList()).withLegacyDrops();
            Native950Content.BankUi bank=new Native950Content.BankUi(517,201,15,317,39,new int[11],new int[11],Collections.emptyList(),Collections.emptyList());
            session=new Native950Session(player,channel,transport,new Native950World.SceneConfig(player.getX(),player.getY(),0,index,5,0,0,0),new Native950Content(catalog,bank),store,saved,null);
            session.attachSocial(hub);session.ready(Native950World.getInstance().frames());drain();
        }
        void mutate(int opcode,String name,boolean temporary)throws Exception {
            ByteArrayOutputStream body=new ByteArrayOutputStream();body.write(name.getBytes(StandardCharsets.ISO_8859_1));body.write(0);if(opcode==111)body.write(temporary?1:0);send(opcode,body.toByteArray());
        }
        void click(int face,int component,int slot){click(face,component,slot,1);}
        void click(int face,int component,int slot,int option){int hash=face<<16|component;ByteBuf body=Unpooled.buffer(9);try{body.writeMedium(-1);body.writeByte(hash>>>16);body.writeByte(hash>>>24);body.writeByte(hash);body.writeByte(hash>>>8);body.writeShort(slot);byte[] bytes=new byte[9];body.readBytes(bytes);send(new int[]{18,122,89,100,81,126,49,66,31,59}[option-1],bytes);}finally{body.release();}}
        void filters(int publicChat,int privateChat,int trade){send(116,new byte[]{(byte)publicChat,(byte)privateChat,(byte)trade});}
        void speak(String text)throws Exception{ByteArrayOutputStream b=new ByteArrayOutputStream();b.write(0);b.write(0);b.write(Native950Actions.encodeHuffman(text));send(87,b.toByteArray());}
        void pm(String recipient,String text)throws Exception {ByteArrayOutputStream body=new ByteArrayOutputStream();body.write(recipient.getBytes(StandardCharsets.ISO_8859_1));body.write(0);body.write(Native950Actions.encodeHuffman(text));send(72,body.toByteArray());}
        void send(int opcode,byte[] body){ByteBuf bytes=Unpooled.buffer();bytes.writeByte(opcode+clientCipher.getAsInt());int size=Native950Protocol.clientSize(opcode);if(size==-1)bytes.writeByte(body.length);else if(size==-2)bytes.writeShort(body.length);bytes.writeBytes(body);channel.writeInbound(bytes);channel.runPendingTasks();session.tickInput();inputs++;drain();}
        int count(int opcode){List<byte[]> list=received.get(opcode);return list==null?0:list.size();}
        byte[] last(int opcode){List<byte[]> list=received.get(opcode);require(list!=null&&!list.isEmpty(),"expected output opcode"+opcode);return list.get(list.size()-1);}
        int friendWorld(){ByteBuf body=Unpooled.wrappedBuffer(last(3));try{body.readUnsignedByte();string(body);string(body);return body.readUnsignedShort();}finally{body.release();}}
        String pmText(int opcode)throws Exception {
            byte[] raw=last(opcode);if(opcode==15)return ((Native950Actions.PrivateChatAction)Native950Actions.decode(72,raw)).text();
            ByteBuf body=Unpooled.wrappedBuffer(raw);try{require(body.readUnsignedByte()==0,"ordinary current-name private frame");String sender=string(body);long id=((long)body.readUnsignedShort()<<24)|body.readUnsignedMedium();require(id>0,"nonzero40bit message identity");require(body.readUnsignedByte()==0,"ordinary rights field");byte[] compressed=new byte[body.readableBytes()];body.readBytes(compressed);ByteArrayOutputStream input=new ByteArrayOutputStream();input.write(sender.getBytes(StandardCharsets.ISO_8859_1));input.write(0);input.write(compressed);return ((Native950Actions.PrivateChatAction)Native950Actions.decode(72,input.toByteArray())).text();}finally{body.release();}
        }
        void drain(){channel.flush();channel.runPendingTasks();Object message;while((message=channel.readOutbound())!=null)try {
            require(message instanceof ByteBuf,"encrypted outgoing frame");ByteBuf bytes=(ByteBuf)message;
            while(bytes.isReadable()){int opcode=(bytes.readUnsignedByte()-outCipher.getAsInt())&255;if(opcode>=128)opcode=(opcode-128)<<8|((bytes.readUnsignedByte()-outCipher.getAsInt())&255);
                Native950Protocol.ServerPacket kind=null;for(Native950Protocol.ServerPacket k:Native950Protocol.ServerPacket.values())if(k.opcode()==opcode){kind=k;break;}require(kind!=null,"known outgoing opcode"+opcode);
                int length=kind.size();if(length==-1)length=bytes.readUnsignedByte();else if(length==-2)length=bytes.readUnsignedShort();require(length>=0&&length<=bytes.readableBytes(),"exact frame boundary");byte[] body=new byte[length];bytes.readBytes(body);received.computeIfAbsent(opcode,k->new ArrayList<>()).add(body);frames++;
            }
        }finally{ReferenceCountUtil.release(message);}channel.checkException();require(transport.terminalFailure()==null,"session transport stays valid");}
        public void close(){if(closed)return;closed=true;session.close();channel.finishAndReleaseAll();}
    }
    private static String string(ByteBuf body){ByteArrayOutputStream bytes=new ByteArrayOutputStream();int c;while((c=body.readUnsignedByte())!=0)bytes.write(c);return new String(bytes.toByteArray(),StandardCharsets.ISO_8859_1);}
}
