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

/** Actual sessions/ISAAC, current cache, real player frames and disposable saved profiles. */
public final class Native950PublicChatAcceptance {
    private static int checks,inputs,frames;
    private static final List<Fixture> clients=new ArrayList<>();
    private static Native950EntityFrames encoder;
    private static void require(boolean ok,String why){checks++;if(!ok)throw new AssertionError(why);}
    public static void main(String[] args)throws Exception {
        if(args.length!=1)throw new IllegalArgumentException("Usage: Native950PublicChatAcceptance <950-cache>");
        System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");
        Cache.initFlatReadOnly(Paths.get(args[0]));
        Native950World.getInstance().execute(()->{run();return null;}).get(180,TimeUnit.SECONDS);
        System.out.println("PASS native public chat: "+checks+" checks; "+inputs+" encrypted inputs; "+frames+" independently decoded frames; actual sessions and disposable saved profiles");
    }
    private static void run()throws Exception {
        Path dir=Files.createTempDirectory("950-public-acceptance-");AtomicLong clock=new AtomicLong(1000);
        Native950Social hub=new Native950Social(Thread.currentThread(),clock::get);encoder=new Native950EntityFrames();
        Native950PublicChatUi.verify();
        try(Fixture a=new Fixture("public-a",1,hub,dir);Fixture b=new Fixture("public-b",2,hub,dir);Fixture c=new Fixture("public-c",3,hub,dir)) {
            a.player.getInventory().items.set(0,new Item(995,12345));a.player.getBank().bankTabs=new Item[][]{{new Item(1511,42)}};a.player.setMoneyPouchValue(98765);
            for(int[] selection:new int[][]{{1,0},{2,0},{2,1},{3,0},{255,255},{0,1}}) {
                a.send(99,new byte[]{(byte)selection[0],(byte)selection[1]});a.publicChat(0,0,"must stay private to unsupported channel");frame();
                require(a.count(89)==0&&b.count(89)==0&&c.count(89)==0,"unsupported channel never leaks to public");
            }
            a.send(99,new byte[]{0,0});b.send(99,new byte[]{2,1});
            a.publicChat(11,5,"Hello <img=1> euro \u20ac");b.drain();c.drain();require(a.count(89)==0&&b.count(89)==0,"chat waits for player frame");
            frame();require(a.count(89)==1&&b.count(89)==1&&c.count(89)==1,"three exact sessions see local speech once");
            require(b.publicText().equals("Hello <img=1> euro \u20ac"),"native public original text for client escaping and CP1252");require(b.speaker()==1,"authoritative speaker index");
            require(b.last(89)[2]==11&&b.last(89)[3]==5&&b.last(89)[4]==0,"style bytes and ordinary rights");a.assertAfterFrame();b.assertAfterFrame();c.assertAfterFrame();
            frame();require(b.count(89)==1,"no duplicate next-frame replay");
            a.publicChat(0,0,"rate limited");frame();require(b.count(89)==1,"burst bounded");
            b.click(137,218,-1,3);require(Native950SocialState.decode(Native950FeatureState.stored(b.player).get(15)).publicChat==1,"actual Friends control saved");
            clock.addAndGet(600);a.publicChat(0,0,"friends only");frame();require(b.count(89)==1&&c.count(89)==2,"friends filter is recipient-local");
            b.mutate(4,"public-a",false);clock.addAndGet(600);a.publicChat(0,0,"friend allowed");frame();require(b.count(89)==2,"one-way recipient friendship allows public");
            b.click(137,218,-1,4);clock.addAndGet(600);a.publicChat(0,0,"off");frame();require(b.count(89)==2,"actual Off control suppresses public");
            b.click(137,218,-1,5);clock.addAndGet(600);a.publicChat(0,0,"overhead remains");frame();require(b.count(89)==3,"Hide retains native overhead delivery");
            b.click(137,218,-1,2);b.mutate(50,"public-a",false);b.mutate(111,"public-a",true);
            clock.addAndGet(600);a.publicChat(0,0,"ignored");frame();require(b.count(89)==3,"temporary ignore blocks public");
            b.mutate(1,"public-a",false);b.mutate(111,"public-a",false);clock.addAndGet(600);a.publicChat(0,0,"permanent ignored");frame();require(b.count(89)==3,"permanent ignore blocks public");b.mutate(1,"public-a",false);
            c.player.setLocation(new WorldTile(a.player.getX()+25,a.player.getY(),0));int far=c.count(89);clock.addAndGet(600);a.publicChat(0,0,"too far");frame();require(c.count(89)==far,"outside local viewport excluded");
            c.player.setLocation(new WorldTile(a.player.getX()+24,a.player.getY()+24,0));clock.addAndGet(600);a.publicChat(0,0,"edge");frame();require(c.count(89)==far+1,"Chebyshev24 edge included");
            c.player.setLocation(new WorldTile(a.player.getX(),a.player.getY(),1));far=c.count(89);clock.addAndGet(600);a.publicChat(0,0,"other plane");frame();require(c.count(89)==far,"different plane excluded");
            a.player.setPermMuted(true);clock.addAndGet(600);int before=b.count(89);a.publicChat(0,0,"muted");frame();require(b.count(89)==before,"permanent mute enforced");a.player.setPermMuted(false);
            a.player.setMuted(clock.get()+1000);a.publicChat(0,0,"timed mute");frame();require(b.count(89)==before,"timed mute enforced");clock.addAndGet(1200);
            a.publicChat(0,0,"::definitely-not-a-command");a.publicChat(0,0,";;definitely-not-a-command");frame();require(b.count(89)==before,"both command prefixes stay out of public delivery");
            a.publicChat(0,0,String.join("",Collections.nCopies(91,"\u20ac")));frame();require(b.count(89)==before,"public output too long fails without breaking ISAAC stream");
            a.publicChat(0,0,"normal after rejected");frame();require(b.count(89)==before+1,"valid message works after bounded rejection");
            clock.addAndGet(600);a.publicChat(0,0,"must not become a different speaker");a.close();
            try(Fixture replacement=new Fixture("public-new",1,hub,dir)) {
                frame();require(b.count(89)==before+1,"retired sender queue does not impersonate reused index");
                require(!encoder.canReceivePublicChat(b.player,replacement.player),"same tick reused slot removed before re-add");
                clock.addAndGet(600);replacement.publicChat(0,0,"replacement");frame();
                require(b.count(89)==before+2&&b.speaker()==1&&b.publicText().equals("replacement"),"replacement public follows its own fresh appearance");b.assertAfterFrame();
                int replay=replacement.count(89);frame();require(replacement.count(89)==replay,"new binding has no old public backlog");
            }
            Native950Save saved=new Native950SaveStore(dir).load("public-a");
            require(Arrays.equals(new byte[]{1,1,0,0},saved.skillProgress().features().get(12)),"public chat preserves saved optional tutorial state");
            require(saved.inventoryAmounts()[0]==12345&&saved.bankAmounts()[0]==42,"public chat preserves saved inventory and bank");
            try(Fixture restored=new Fixture("public-a",1,hub,dir)){require(restored.player.getMoneyPouchValue()==98765,"public chat preserves saved money pouch");}
        }
        require(hub.size()==0,"closed public sessions release bindings");
    }
    private static void frame() {
        List<Player> roster=new ArrayList<>();for(Fixture f:clients)if(!f.closed)roster.add(f.player);
        encoder.beginFrames(roster);
        for(Fixture f:clients)if(!f.closed){f.session.tickFrame(encoder,Collections.emptyList(),roster);f.session.tickEnd();f.drain();}
    }
    private static final class Fixture implements AutoCloseable {
        final int[] seed={41,29,17,3};final Native950Isaac clientCipher=new Native950Isaac(seed),outCipher=new Native950Isaac(seed);
        final Native950GameTransport transport=new Native950GameTransport(new Native950Isaac(seed),new Native950Isaac(seed),Thread.currentThread(),256,128);
        final EmbeddedChannel channel=new EmbeddedChannel(transport);final Player player;final Native950Session session;
        final Map<Integer,List<byte[]>> received=new HashMap<>();final List<Integer> order=new ArrayList<>();boolean closed;
        Fixture(String name,int index,Native950Social hub,Path directory)throws Exception {
            Native950SaveStore store=new Native950SaveStore(directory);Native950Save saved=store.load(name);
            player=Player.createNative950(name,new WorldTile(3217+index,3258,0),channel);World.addNative950Player(player,index);Native950World.installVarpSink(player);
            Native950ItemCatalog catalog=new Native950ItemCatalog(Collections.<Native950ItemCatalog.Entry>emptyList()).withLegacyDrops();
            Native950Content.BankUi bank=new Native950Content.BankUi(517,201,15,317,39,new int[11],new int[11],Collections.emptyList(),Collections.emptyList());
            session=new Native950Session(player,channel,transport,new Native950World.SceneConfig(player.getX(),player.getY(),0,index,5,0,0,0),new Native950Content(catalog,bank),store,saved,null);
            session.attachSocial(hub);session.initialAppearance(null);
            require(player.getAppearence().getAppeareanceData()!=null,"current appearance is available");
            List<Player> roster=new ArrayList<>();for(Fixture f:clients)if(!f.closed)roster.add(f.player);roster.add(player);
            for(Native950Packets.Packet packet:encoder.admit(player,new Native950World.SceneConfig(player.getX(),player.getY(),0,index,5,0,0,0),roster))channel.write(packet);
            List<Native950Packets.Packet> bootstrap=Arrays.asList(Native950Packets.openTop(1477),Native950Packets.openSub(1477,421,137,true));
            Native950World.mirrorBootstrapInterfaces(player,bootstrap);for(Native950Packets.Packet packet:bootstrap)channel.write(packet);
            byte[] tutorial={1,1,0,0};Native950FeatureState.put(player,12,tutorial);
            player.getVarsManager().setVar(1293,0x1357);
            session.ready(encoder);clients.add(this);drain();
            require(player.getVarsManager().getValue(1295)==1000,"login opens native chat tutorial gate authoritatively");
            require(player.getVarsManager().getValue(1293)==0x1257,"login clears only tutorial filter lock bit");
            require(Arrays.equals(tutorial,Native950FeatureState.stored(player).get(12)),"chat gate preserves optional tutorial progress");
            boolean gate=false,lock=false;List<byte[]> varps=received.get(4),bits=received.get(28);
            if(varps!=null)for(byte[] row:varps){int id=((row[0]-128)&255)|((row[1]&255)<<8);int value=(row[2]&255)<<8|(row[3]&255)|(row[4]&255)<<24|(row[5]&255)<<16;if(id==1295&&value==1000)gate=true;}
            if(bits!=null)for(byte[] row:bits){int id=(row[1]&255)|(row[2]&255)<<8;if(id==3617&&((row[0]-128)&255)==0)lock=true;}
            require(gate&&lock,"encrypted login sends cache-proven chat gate and filter lock frames");
        }
        void mutate(int opcode,String name,boolean temporary)throws Exception {
            ByteArrayOutputStream body=new ByteArrayOutputStream();body.write(name.getBytes(StandardCharsets.ISO_8859_1));body.write(0);if(opcode==111)body.write(temporary?1:0);send(opcode,body.toByteArray());
        }
        void click(int face,int component,int slot){click(face,component,slot,1);}
        void click(int face,int component,int slot,int option){int hash=face<<16|component;ByteBuf body=Unpooled.buffer(9);try{body.writeMedium(-1);body.writeByte(hash>>>16);body.writeByte(hash>>>24);body.writeByte(hash);body.writeByte(hash>>>8);body.writeShort(slot);byte[] bytes=new byte[9];body.readBytes(bytes);send(new int[]{-1,18,122,89,100,81}[option],bytes);}finally{body.release();}}
        void filters(int publicChat,int privateChat,int trade){send(116,new byte[]{(byte)publicChat,(byte)privateChat,(byte)trade});}
        void publicChat(int colour,int effect,String text)throws Exception {ByteArrayOutputStream body=new ByteArrayOutputStream();body.write(colour);body.write(effect);body.write(Native950Actions.encodeHuffman(text));send(87,body.toByteArray());}
        String publicText(){byte[] raw=last(89),input=new byte[raw.length-3];input[0]=raw[2];input[1]=raw[3];System.arraycopy(raw,5,input,2,raw.length-5);return ((Native950Actions.PublicChatAction)Native950Actions.decode(87,input)).text();}
        int speaker(){byte[] p=last(89);return (p[0]&255)<<8|(p[1]&255);}
        void assertAfterFrame(){int at=order.lastIndexOf(89),frame=order.lastIndexOf(36);require(at>frame&&frame>=0,"MESSAGE_PUBLIC follows PLAYER_INFO");}
        void pm(String recipient,String text)throws Exception {ByteArrayOutputStream body=new ByteArrayOutputStream();body.write(recipient.getBytes(StandardCharsets.ISO_8859_1));body.write(0);body.write(Native950Actions.encodeHuffman(text));send(72,body.toByteArray());}
        void send(int opcode,byte[] body){ByteBuf bytes=Unpooled.buffer();bytes.writeByte(opcode+clientCipher.getAsInt());int size=Native950Protocol.clientSize(opcode);if(size==-1){require(body.length<=255,"input fits native one-byte length");bytes.writeByte(body.length);}else if(size==-2)bytes.writeShort(body.length);bytes.writeBytes(body);channel.writeInbound(bytes);channel.runPendingTasks();session.tickInput();inputs++;drain();}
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
                int length=kind.size();if(length==-1)length=bytes.readUnsignedByte();else if(length==-2)length=bytes.readUnsignedShort();require(length>=0&&length<=bytes.readableBytes(),"exact frame boundary");byte[] body=new byte[length];bytes.readBytes(body);received.computeIfAbsent(opcode,k->new ArrayList<>()).add(body);order.add(opcode);frames++;
            }
        }finally{ReferenceCountUtil.release(message);}channel.checkException();require(transport.terminalFailure()==null,"session transport stays valid");}
        public void close(){if(closed)return;closed=true;session.close();encoder.release(player);channel.finishAndReleaseAll();}
    }
    private static String string(ByteBuf body){ByteArrayOutputStream bytes=new ByteArrayOutputStream();int c;while((c=body.readUnsignedByte())!=0)bytes.write(c);return new String(bytes.toByteArray(),StandardCharsets.ISO_8859_1);}
}
