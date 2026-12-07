package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.World;
import com.rs.game.WorldTile;
import com.rs.game.player.Player;
import com.rs.network.modern.Native950GameTransport;
import com.rs.network.modern.Native950Isaac;
import com.rs.network.protocol.modern950.*;
import com.rs.network.protocol.modern950.Native950Protocol.ServerPacket;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import io.netty.channel.embedded.EmbeddedChannel;
import io.netty.util.ReferenceCountUtil;
import java.nio.file.*;
import java.util.*;
import java.io.*;
import java.util.concurrent.TimeUnit;

/** Real ISAAC input, atomic profile checkpoint, relogin, editor ownership and failure paths.
 * Native script emission is verified; this fixture does not render the client. */
public final class Native950InterfaceLayoutsAcceptance {
    private static int checks,actions,frames;
    private static void check(boolean value,String message){checks++;if(!value)throw new AssertionError(message);}
    public static void main(String[] args)throws Exception {
        if(args.length!=1)throw new IllegalArgumentException("Usage: Native950InterfaceLayoutsAcceptance <cache>");
        System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");
        Cache.initFlatReadOnly(Paths.get(args[0]));Native950InterfaceLayouts.verifyCacheBindings();
        Native950World.getInstance().execute(()->{run();return null;}).get(180,TimeUnit.SECONDS);
        System.out.println("PASS Interface layouts: "+checks+" checks, "+actions+" encrypted inputs, "+frames+" decoded frames; all925words/fourpresets, partial/final/delta/zero/isolation/relogin, opaque/failure/freeze/editor paths.");
    }
    private static Map<Integer,Integer> one(int id,int value){Map<Integer,Integer> m=new LinkedHashMap<>();m.put(id,value);return m;}
    private static Map<Integer,Integer> masks()throws Exception {
        Map<Integer,Integer> m=new LinkedHashMap<>();try(BufferedReader in=new BufferedReader(new InputStreamReader(Native950InterfaceLayoutsAcceptance.class.getResourceAsStream("/native950/interface-layout-masks-950.tsv"),"UTF-8"))){
            for(String line;(line=in.readLine())!=null;)if(!line.startsWith("#")&&!line.isEmpty()){String[] f=line.split("\t");m.put(Integer.parseInt(f[0]),(int)Long.decode(f[1]).longValue());}}return m;
    }
    private static Native950LayoutActions.Upload input(int id,int value){return Native950LayoutActions.decode(java.nio.ByteBuffer.allocate(7).put((byte)1).putShort((short)id).putInt(value).array());}
    private static Map<Integer,Integer> saved(Path path,String name)throws Exception{return Native950InterfaceLayouts.savedVarcs(new Native950SaveStore(path).load(name));}
    private static void run()throws Exception {
        // Literal native writer bytes: final1, id2923 (0x0b6b), signed BEi32 value0x81234567.
        Native950LayoutActions.Upload wire=(Native950LayoutActions.Upload)Native950Actions.decode(14,new byte[]{1,11,107,(byte)129,35,69,103});
        check(wire.complete&&wire.values.get(2923)==0x81234567,"literal native integer codec");
        check(Native950Actions.decode(14,new byte[]{2})==null,"invalid final marker");
        check(Native950Actions.decode(14,new byte[]{1,11,107,0})==null,"truncated typed record");
        check(Native950Actions.decode(14,new byte[]{1,-1,-1,0,0,0,0})==null,"unknown codec refused");
        check(Native950Actions.decode(14,new byte[]{1,13,(byte)149,0,0,0,0})==null,"scratch3477 refused");
        Path directory=Files.createTempDirectory("950-layout-acceptance-");
        Map<Integer,Integer> expected=new TreeMap<>(),chunk=new LinkedHashMap<>(),schema=masks();
        try(Fixture f=new Fixture(directory)) {
            check(f.scriptArgs(8708,3,8)&&f.scriptArgs(8708,11,8)&&f.scriptArgs(8708,27,8)
                    &&f.scriptArgs(8708,32,8)&&f.scriptArgs(8708,1026,8),"first login retains initial owner geometry");
            int index=0;
            for(Map.Entry<Integer,Integer> e:schema.entrySet()) {
                int value=(++index*0x123457)^0x80000000;chunk.put(e.getKey(),value);expected.put(e.getKey(),value&e.getValue());
                if(chunk.size()==240){f.upload(false,chunk);check(!f.ack(),"no ACK for partial upload");check(saved(directory,"layout-test").isEmpty(),"partial never reaches disk");chunk.clear();}
            }
            f.upload(true,chunk);check(f.ack(),"final native ACK136");check(saved(directory,"layout-test").equals(expected),"all925packed words durable before ACK");
            f.upload(true,one(2923,0));expected.put(2923,0);check(f.ack()&&saved(directory,"layout-test").equals(expected),"delta merges and retains explicit zero");
            check(Boolean.FALSE.equals(Native950InterfaceLayouts.savedVisibility(expected,2)),"zero word hides backpack");
            check(Native950InterfaceLayouts.savedVisibility(Collections.emptyMap(),2)==null,"absent visibility uses baseline");
            Map<Integer,Integer> baseline=one(2912,0x12340000);Native950InterfaceLayouts.overlay(baseline,one(2912,0xffffffff));
            check(baseline.get(2912)==0x1234003f,"metadata partial mask preserves unrelated baseline bits");
            // Nonlayout server-permanent integer records must not poison an otherwise legal upload.
            int ignored=-1;try(BufferedReader in=new BufferedReader(new InputStreamReader(Native950InterfaceLayoutsAcceptance.class.getResourceAsStream("/native950/interface-layout-input-950.txt"),"UTF-8"))){for(String s;(s=in.readLine())!=null;)if(!s.startsWith("#")&&!s.isEmpty()&&!schema.containsKey(Integer.parseInt(s))){ignored=Integer.parseInt(s);break;}}
            check(ignored>=0,"nonlayout typed control exists");f.upload(true,one(ignored,123));check(f.ack()&&saved(directory,"layout-test").equals(expected),"nonlayout accepted but never persisted");
            // An incomplete batch at logout must not replace committed presets.
            f.upload(false,one(2923,-1));check(!f.ack(),"interrupted upload has no ACK");
        }
        try(Fixture f=new Fixture(directory)) {
            check(Native950InterfaceLayouts.decode(Native950FeatureState.stored(f.player).get(Native950InterfaceLayouts.TAG)).equals(expected),"full profile relogin restores committed snapshot");
            check(saved(directory,"layout-test").equals(expected),"logout discarded incomplete delta");
            int restored=0;
            for(int[] owner:Native950PersistentHudLayouts.OWNERS){
                Boolean visible=Native950InterfaceLayouts.savedVisibility(expected,owner[0]);
                check(visible!=null&&Native950PersistentHudLayouts.mounted(f.player,owner),"native owner mounted for saved slot "+owner[0]);
                check(Boolean.valueOf(!visible).equals(f.hidden(1477,owner[3])),"saved visibility restored for slot "+owner[0]);
                check(!f.scriptArgs(8708,owner[0],8),"login cannot overwrite saved geometry for slot "+owner[0]);restored++;
            }
            check(restored==45,"all45 existing permanent owners resumed, including Quests and Familiar");
            check(!f.scriptArgs(11145,224,360,0,0,(1477<<16)|113)
                    &&!f.scriptArgs(13268,232,80,2,2,(1477<<16)|113),"equipment position/size preserved");
            check(f.scriptArgs(8471,(1462<<16)|3,94),"equipment container initialization retained");
            f.gameplay();f.click(365,19,8201,-1,1);
            check(f.player.getInterfaceManager().getInterfaceParentId(1475)==((1477<<16)|693),"settings row mounts native Edit Mode");
            check(f.scriptArgs(8702,-1,9),"live layout copied to scratch before onLoad");
            f.click(1475,48,9,-1,1);check(!f.scriptArgs(8754,0,1),"scratch preset cannot be saved");
            f.click(1475,45,-1,-1,1);check(f.scriptArgs(8741,8),"reset reapplies active bank without exiting");
            f.click(1475,48,13,-1,1);check(f.scriptArgs(8754,0,1),"fourth custom preset uses verified save script");
            f.closedModal();check(f.player.getInterfaceManager().getInterfaceParentId(1475)==-1&&!f.scriptArgs(8754,0,0),"save close cannot revert saved layout");
            Native950InterfaceLayouts.openEditor(f.player);f.drain();f.click(1475,36,-1,-1,1);
            check(f.scriptArgs(8754,0,0)&&!f.player.getInterfaceManager().containsNative950Settings(),"Settings waits for editor close");
            f.closedModal();check(f.player.getInterfaceManager().containsNative950Settings(),"Settings opens after consuming old close");
            f.player.getInterfaceManager().closeSettings();Native950InterfaceLayouts.openEditor(f.player);f.drain();
            f.click(1475,20,-1,-1,1);check(f.scriptArgs(8754,0,0),"close button cancels edits");f.closedModal();
            f.click(1475,48,6,-1,1);check(!f.scriptArgs(8754,0,1),"stale save click rejected");
        }
        try(Fixture f=new Fixture(directory,"layout-other")) {
            check(Native950FeatureState.stored(f.player).get(Native950InterfaceLayouts.TAG)==null,"second player has no first-player layout");
            f.upload(true,one(2923,-1));check(saved(directory,"layout-test").equals(expected),"second player's save cannot alter first");
            byte[] future={99,1,2,3};Native950FeatureState.put(f.player,Native950InterfaceLayouts.TAG,future);
            f.upload(true,one(2923,5));check(!f.ack()&&Arrays.equals(future,Native950FeatureState.stored(f.player).get(Native950InterfaceLayouts.TAG)),"unknown version is opaque and never ACKed/overwritten");
            Map<Integer,Integer> withFuture=one(65530,7654321);Native950FeatureState.put(f.player,Native950InterfaceLayouts.TAG,Native950InterfaceLayouts.encode(withFuture));
            f.upload(true,one(2923,7));check(Native950InterfaceLayouts.decode(Native950FeatureState.stored(f.player).get(Native950InterfaceLayouts.TAG)).get(65530)==7654321,"unknown future words survive known edits");
            check(!saved(directory,"layout-other").containsKey(65530),"unknown words never sent to client");
            byte[] before=Native950FeatureState.stored(f.player).get(Native950InterfaceLayouts.TAG);int[] calls={0};f.output.clear();
            Native950InterfaceLayouts deferred=new Native950InterfaceLayouts(f.player,f.channel,()->calls[0]++);
            deferred.accept(input(2923,8),false);f.drain();check(calls[0]==0&&!f.ack()&&Arrays.equals(before,Native950FeatureState.stored(f.player).get(Native950InterfaceLayouts.TAG)),"frozen checkpoint defers mutation and ACK");
            deferred.commitPending();f.drain();check(calls[0]==1&&f.ack(),"unfrozen checkpoint finishes whole batch");
            before=Native950FeatureState.stored(f.player).get(Native950InterfaceLayouts.TAG);f.output.clear();
            Native950InterfaceLayouts failing=new Native950InterfaceLayouts(f.player,f.channel,()->{throw new java.io.UncheckedIOException(new IOException("injected disk failure"));});
            boolean failed=false;try{failing.accept(input(2923,99));}catch(java.io.UncheckedIOException expectedFailure){failed=true;}
            f.drain();check(failed&&!f.ack()&&!f.channel.isActive()&&Arrays.equals(before,Native950FeatureState.stored(f.player).get(Native950InterfaceLayouts.TAG)),"disk failure rolls back and closes without ACK");
        }
    }
    private static final class Frame {final ServerPacket type;final byte[] body;Frame(ServerPacket t,byte[] b){type=t;body=b;}}
    private static final class Fixture implements AutoCloseable {
        final int[] incoming={113,47,9,22},outgoing={163,97,59,72};
        final Native950Isaac client=new Native950Isaac(incoming),server=new Native950Isaac(outgoing);
        final Native950GameTransport transport=new Native950GameTransport(new Native950Isaac(incoming),new Native950Isaac(outgoing),Thread.currentThread());
        final EmbeddedChannel channel=new EmbeddedChannel(transport);
        final Native950EntityFrames encoder=new Native950EntityFrames();final List<Frame> output=new ArrayList<>();
        final Player player;final Native950Session session;
        Fixture(Path directory)throws Exception {this(directory,"layout-test");}
        Fixture(Path directory,String username)throws Exception {
            Native950SaveStore store=new Native950SaveStore(directory);Native950Save saved=store.load(username);
            player=Player.createNative950(username,new WorldTile(3217,3258,0),channel);
            World.addNative950Player(player,1);Native950World.installVarpSink(player);
            Native950ItemCatalog catalog=new Native950ItemCatalog(Collections.<Native950ItemCatalog.Entry>emptyList()).withLegacyDrops();
            Native950Content.BankUi bank=new Native950Content.BankUi(517,201,15,317,39,new int[11],new int[11],Collections.emptyList(),Collections.emptyList());
            Native950World.SceneConfig scene=new Native950World.SceneConfig(player.getX(),player.getY(),0,1,5,0,0,0);
            int wrapper=(1477<<16)|113;
            Native950Content.EquipmentUi equipment=new Native950Content.EquipmentUi(1462,31,94,Arrays.asList(
                    Native950Packets.runClientScript(11145,224,360,0,0,wrapper),
                    Native950Packets.runClientScript(13268,232,80,2,2,wrapper),Native950Packets.runClientScript(2330,wrapper),
                    Native950Packets.runClientScript(8471,(1462<<16)|3,94),Native950Packets.runClientScript(8707,3),
                    Native950Packets.runClientScript(8708,3,8),Native950Packets.interfaceEvents(1462,31,0,18,1026)));
            Native950Appearance appearance=new Native950Appearance(new int[]{0,0,0,0,0,0,0,0,0,0,0,0,1,1,0,0,0,1,0});
            session=new Native950Session(player,channel,transport,scene,new Native950Content(catalog,bank,null,equipment,appearance),store,saved,null);session.initialAppearance(null);
            for(Native950Packets.Packet packet:encoder.admit(player,scene,Collections.singletonList(player)))channel.write(packet);
            List<Native950Packets.Packet> bootstrap=Arrays.asList(Native950Packets.openTop(1477),
                    Native950Packets.openSub(1477,31,1482,true),Native950Packets.openSub(1477,65,1431,true),
                    Native950Packets.openSub(1477,95,1465,true),Native950Packets.openSub(1477,421,137,true),
                    Native950Packets.openSub(1477,104,1473,true),Native950Packets.openSub(1477,115,1462,true));
            Native950World.mirrorBootstrapInterfaces(player,bootstrap);for(Native950Packets.Packet packet:bootstrap)channel.write(packet);session.ready(encoder);drain();
        }
        void upload(boolean complete,Map<Integer,Integer> rows){
            output.clear();ByteBuf b=Unpooled.buffer();b.writeByte((14+client.getAsInt())&255);b.writeShort(1+rows.size()*6);b.writeByte(complete?1:0);
            for(Map.Entry<Integer,Integer> e:rows.entrySet()){b.writeShort(e.getKey());b.writeInt(e.getValue());}send(b);
        }
        void closedModal(){output.clear();send(Unpooled.buffer(1).writeByte((5+client.getAsInt())&255));}
        boolean ack(){for(Frame f:output)if(f.type==ServerPacket.STORE_SERVERPERM_VARCS_ACK)return true;return false;}
        boolean scriptArgs(int id,int...args){for(Frame f:output)if(f.type==ServerPacket.RUNCLIENTSCRIPT){byte[] b=f.body;int zero=0;while(zero<b.length&&b[zero]!=0)zero++;
            if(zero!=args.length||b.length!=zero+1+4*args.length+4||be32(b,b.length-4)!=id)continue;
            boolean same=true;for(int i=0;i<args.length;i++)if(be32(b,zero+1+4*(args.length-1-i))!=args[i])same=false;if(same)return true;}return false;}
        void gameplay(){if(!player.getInterfaceManager().containsNative950Settings())click(1477,9,-1,-1,1);click(1477,715,3,-1,1);}
        void click(int face,int component,int slot,int item,int option){
            output.clear();int hash=face<<16|component;int[] opcodes={18,122,89,100,81,126,49,66,31,59};
            ByteBuf b=Unpooled.buffer(10);b.writeByte((opcodes[option-1]+client.getAsInt())&255);b.writeMedium(item);b.writeByte(hash>>>16);b.writeByte(hash>>>24);b.writeByte(hash);b.writeByte(hash>>>8);b.writeShort(slot);send(b);
        }
        void selection(int face,int component,int slot,int value,boolean selected){
            output.clear();int hash=face<<16|component;ByteBuf b=Unpooled.buffer(12);b.writeByte((124+client.getAsInt())&255);
            b.writeByte(value>>>8);b.writeByte(value);b.writeByte(value>>>24);b.writeByte(value>>>16);b.writeShort(slot);b.writeIntLE(hash);b.writeByte(128-(selected?1:0));send(b);
        }
        void send(ByteBuf b){channel.writeInbound(b);channel.runPendingTasks();session.tickInput();actions++;drain();}
        void tick(){output.clear();session.tickInput();drain();}
        boolean script(int id,int value){for(Frame f:output)if(f.type==ServerPacket.RUNCLIENTSCRIPT&&f.body.length==10){byte[] b=f.body;if(b[0]=='i'&&b[1]==0&&be32(b,2)==value&&be32(b,6)==id)return true;}return false;}
        Boolean hidden(int face,int component){Boolean hidden=null;for(Frame f:output)if(f.type==ServerPacket.IF_SETHIDE&&f.body.length==5){byte[] b=f.body;int hash=u(b[2])<<24|u(b[3])<<16|u(b[0])<<8|u(b[1]);if(hash==(face<<16|component))hidden=b[4]!=0;}return hidden;}
        Integer varc(int id){Integer found=null;for(Frame f:output)if(f.type==ServerPacket.CLIENT_SETVARC_LARGE&&f.body.length==6){byte[] b=f.body;int actual=u(b[0])<<8|(u(b[1])-128)&255;if(actual==id)found=u(b[2])<<16|u(b[3])<<24|u(b[4])|u(b[5])<<8;}return found;}
        Integer varbit(int id){Integer found=null;for(Frame f:output)if(f.type==ServerPacket.VARBIT_LARGE&&f.body.length==6){byte[] b=f.body;int actual=u(b[4])|u(b[5])<<8;if(actual==id)found=u(b[0])<<24|u(b[1])<<16|u(b[2])<<8|u(b[3]);}return found;}
        boolean message(String text){for(Frame f:output)if(f.type==ServerPacket.MESSAGE_GAME&&new String(f.body,java.nio.charset.StandardCharsets.ISO_8859_1).contains(text))return true;return false;}
        Integer events(int row){Integer found=null;for(Frame f:output)if(f.type==ServerPacket.IF_SETEVENTS){byte[] b=f.body;int hash=u(b[8])|u(b[9])<<8|u(b[10])<<16|u(b[11])<<24;int first=(short)(u(b[6])<<8|(u(b[7])-128)&255),last=u(b[4])<<8|u(b[5]);if(hash==(365<<16|19)&&row>=first&&row<=last)found=u(b[0])<<8|u(b[1])|u(b[2])<<24|u(b[3])<<16;}return found;}
        void drain(){channel.flush();channel.runPendingTasks();Object message;while((message=channel.readOutbound())!=null)try {
            check(message instanceof ByteBuf,"encrypted output bytes");ByteBuf b=(ByteBuf)message;
            while(b.isReadable()){int opcode=(b.readUnsignedByte()-server.getAsInt())&255;if(opcode>=128)opcode=(opcode-128)<<8|((b.readUnsignedByte()-server.getAsInt())&255);ServerPacket kind=null;for(ServerPacket k:ServerPacket.values())if(k.opcode()==opcode){kind=k;break;}check(kind!=null,"known native packet");int size=kind.size();if(size==-1)size=b.readUnsignedByte();else if(size==-2)size=b.readUnsignedShort();check(size>=0&&size<=b.readableBytes(),"native frame boundary");byte[] body=new byte[size];b.readBytes(body);output.add(new Frame(kind,body));frames++;}
        }finally{ReferenceCountUtil.release(message);}channel.checkException();check(transport.terminalFailure()==null,"native transport remains synchronized");}
        public void close(){session.close();encoder.release(player);channel.finishAndReleaseAll();}
    }
    private static int u(byte b){return b&255;}
    private static int be32(byte[] b,int i){return u(b[i])<<24|u(b[i+1])<<16|u(b[i+2])<<8|u(b[i+3]);}
}

