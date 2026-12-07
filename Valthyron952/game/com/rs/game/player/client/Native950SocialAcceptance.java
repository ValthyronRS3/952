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

/** Actual session input and ISAAC transport, current Huffman/cache, three players and disposable saves. */
public final class Native950SocialAcceptance {
    private static int checks,inputs,frames;
    private static void require(boolean ok,String why){checks++;if(!ok)throw new AssertionError(why);}
    public static void main(String[] args)throws Exception {
        if(args.length!=1)throw new IllegalArgumentException("Usage: Native950SocialAcceptance <950-cache>");
        System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");
        Cache.initFlatReadOnly(Paths.get(args[0]));
        Native950World.getInstance().execute(()->{run();return null;}).get(180,TimeUnit.SECONDS);
        System.out.println("PASS native social: "+checks+" checks; "+inputs+" encrypted inputs; "+frames+" independently decoded frames; actual sessions and disposable saved profiles");
    }
    private static void run()throws Exception {
        Path dir=Files.createTempDirectory("950-social-acceptance-");AtomicLong clock=new AtomicLong(1000);
        Native950Social hub=new Native950Social(Thread.currentThread(),clock::get);
        try(Fixture a=new Fixture("social-a",1,hub,dir);Fixture b=new Fixture("social-b",2,hub,dir);Fixture c=new Fixture("social-c",3,hub,dir)) {
            require(a.last(3).length==0,"empty friends frame marks initial list ready");
            a.click(1431,0,4);require(a.player.getInterfaceManager().getInterfaceParentId(1441)==(1448<<16|9),"real Community ribbon opens current Social page");
            a.click(1441,20,-1);require(a.player.getInterfaceManager().getInterfaceParentId(1469)==(1418<<16|2),"Add friend owns native input frame");
            byte[] prompt=a.last(Native950Protocol.ServerPacket.RUNCLIENTSCRIPT.opcode());require(java.nio.ByteBuffer.wrap(prompt,prompt.length-4,4).getInt()==103,"actual add-friend script103");
            a.send(5,new byte[0]);require(a.player.getInterfaceManager().containsInterface(1469),"opening close-modal echo does not cancel prompt");
            a.mutate(4,"SOCIAL-B",false);require(a.friendWorld()==1,"live world1 friend status");
            require(!a.player.getInterfaceManager().containsInterface(1469)&&a.player.getInterfaceManager().containsInterface(1441),"submit retires only owned input and leaves social page open");
            b.filters(0,1,0);a.drain();require(a.friendWorld()==0,"private-friends hides non-mutual presence");
            a.pm("social-b","Blocked");b.drain();require(b.count(78)==0&&a.count(15)==0,"friends-only refuses sender not on recipient list");
            b.mutate(4,"social-a",false);a.drain();require(a.friendWorld()==1,"reciprocal friend restores presence");
            a.pm("social-b","Hello <img=1> euro \u20ac");b.drain();c.drain();
            require(a.pmText(15).equals("Hello <img=1> euro \u20ac"),"sender echo preserves text for proven native escaping and CP1252");
            require(b.pmText(78).equals(a.pmText(15)),"recipient received same decoded text");require(c.count(78)==0,"third player cannot see private messages");
            int received=b.count(78);a.pm("social-b","Burst");b.drain();require(b.count(78)==received,"message cadence bounded");
            b.mutate(50,"social-a",false);b.mutate(111,"social-a",true);b.filters(3,0,1);
            clock.addAndGet(600);a.pm("social-b","Ignored");b.drain();require(b.count(78)==received,"temporary ignore blocks incoming message");
            require(!Native950Social.allowsTrade(b.player,a.player),"temporary ignore/trade-friends admission");
            require((b.last(10)[0]&255)==2,"temporary-ignore wire flag");
            b.mutate(1,"social-a",false);b.mutate(4,"social-a",false);require(Native950Social.allowsTrade(b.player,a.player),"friend can request trade");
            a.pm("social-b","Allowed again");b.drain();require(b.count(78)==received+1,"ignore removal resumes delivery");
            a.mutate(4,"social-c",false);a.mutate(111,"offline",false);a.filters(2,1,2);
            int before=a.count(3);a.mutate(4,"SOCIAL-C",false);require(a.count(3)==before,"duplicate cannot append friend delta");
            a.click(1441,55,-1);a.mutate(111,"social-c",false);require(!Native950SocialState.decode(Native950FeatureState.stored(a.player).get(15)).ignores.contains("social-c"),"cross-list conflict refused");
            a.mutate(4,"../bad",false);a.mutate(4,"social-a",false);
            a.click(1441,20,-1);a.player.setMoneyPouchValue(50);a.click(1473,9,Native950MoneyPouchUi.slot(),3);
            require(a.player.getInterfaceManager().containsInterface(1469),"money pouch acquires numeric input after social prompt");
            a.mutate(4,"social-b",false);require(a.player.getInterfaceManager().containsInterface(1469),"late social mutation cannot close replacement numeric input");
            a.send(120,java.nio.ByteBuffer.allocate(8).putLong(5).array());require(a.player.getMoneyPouchValue()==45,"replacement numeric reply moves only requested five coins");
            a.player.getInventory().items.set(0,new Item(995,12345));a.player.getBank().bankTabs=new Item[][]{{new Item(1511,42)}};
            a.close();b.drain();require(b.friendWorld()==0,"real session close publishes offline");
            Native950Save saved=new Native950SaveStore(dir).load("social-a");require(saved.inventoryAmounts()[0]==12345&&saved.bankAmounts()[0]==42,"social checkpoint conserves carried and banked items");
            try(Fixture again=new Fixture("social-a",1,hub,dir)) {
                Native950SocialState restored=Native950SocialState.decode(Native950FeatureState.stored(again.player).get(15));
                require(restored.friends.equals(Arrays.asList("social-b","social-c")),"friend list saved through real session checkpoint");
                require(restored.ignores.equals(Arrays.asList("offline")),"permanent ignores restored");
                require(restored.publicChat==2&&restored.privacy==1&&restored.trade==2,"all filters persist");
                require(Arrays.equals(again.last(40),new byte[]{1}),"relogin publishes private filter");
                require(Arrays.equals(again.last(62),new byte[]{2,126}),"relogin publishes transformed public/trade bytes");
                require(again.player.getInventory().getItem(0).getAmount()==12345,"relogin retains economic snapshot");
                b.drain();require(b.friendWorld()==1,"same canonical identity back online");
                again.click(1431,0,4);again.click(1441,28,-1);again.mutate(50,"social-c",false);
                again.click(1441,63,-1);again.mutate(1,"offline",false);
                again.click(1441,20,-1);again.send(11,new byte[0]);require(!again.player.getInterfaceManager().containsInterface(1469),"Escape retires social prompt");
            }
            Native950SocialState state=Native950SocialState.decode(new Native950SaveStore(dir).load("social-a").skillProgress().features().get(15));
            require(state.friends.equals(Arrays.asList("social-b"))&&state.ignores.isEmpty(),"client-local row removals persist at server");
        }
        require(hub.size()==0,"closed sessions leave no social bindings");
    }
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
        void click(int face,int component,int slot,int option){int hash=face<<16|component;ByteBuf body=Unpooled.buffer(9);try{body.writeMedium(-1);body.writeByte(hash>>>16);body.writeByte(hash>>>24);body.writeByte(hash);body.writeByte(hash>>>8);body.writeShort(slot);byte[] bytes=new byte[9];body.readBytes(bytes);send(option==1?18:option==3?89:122,bytes);}finally{body.release();}}
        void filters(int publicChat,int privateChat,int trade){send(116,new byte[]{(byte)publicChat,(byte)privateChat,(byte)trade});}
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
