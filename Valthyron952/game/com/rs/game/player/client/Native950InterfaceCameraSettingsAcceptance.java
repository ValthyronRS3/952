package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.World;
import com.rs.game.WorldTile;
import com.rs.game.player.Player;
import com.rs.network.modern.Native950GameTransport;
import com.rs.network.modern.Native950Isaac;
import com.rs.network.protocol.modern950.Native950Packets;
import com.rs.network.protocol.modern950.Native950Protocol.ServerPacket;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import io.netty.channel.embedded.EmbeddedChannel;
import io.netty.util.ReferenceCountUtil;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.TimeUnit;

/** Cache/native-script-derived inputs through ISAAC transport, mounted UI365 ownership,
 * and a disposable real session checkpoint/relogin. Does not claim client rendering. */
public final class Native950InterfaceCameraSettingsAcceptance {
    private static int checks,actions,frames;
    private static void check(boolean value,String message){checks++;if(!value)throw new AssertionError(message);}
    public static void main(String[] args)throws Exception {
        if(args.length!=1)throw new IllegalArgumentException("Usage: Native950InterfaceCameraSettingsAcceptance <cache>");
        System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");
        Cache.initFlatReadOnly(Paths.get(args[0]));Native950InterfaceCameraSettings.verifyCacheBindings();
        Native950World.getInstance().execute(()->{run();return null;}).get(180,TimeUnit.SECONDS);
        System.out.println("PASS Interfaces/Camera settings: "+checks+" checks, "+actions+" encrypted inputs, "+frames+" decoded frames; 8 camera controls, interface toggles, native slider offsets/dropdowns, stale-page rejection and full-save relogin.");
    }
    private static void run()throws Exception {
        Path directory=Files.createTempDirectory("950-interface-camera-settings-");
        try(Fixture f=new Fixture(directory)) {
            Player p=f.player;
            for(int[] s:Native950InterfaceCameraSettings.SLIDERS) {
                check(!Native950GameSettings.has(p,s[0]),"unsaved camera preference "+s[0]);
                check(f.varc(s[2])==null,"bootstrap preserves client-local camera value "+s[2]);
                check(Native950GameSettings.get(p,s[0])==s[5],"native midpoint fallback "+s[0]);
            }
            f.gameplay();
            for(int[] s:Native950InterfaceCameraSettings.SLIDERS) {
                check(Integer.valueOf(2).equals(f.events(s[1])),"native slider notification enabled "+s[0]);
            }
            check((f.events(7168)&(1<<24))!=0,"camera dropdown value notification enabled");
            for(int[] s:Native950InterfaceCameraSettings.SLIDERS) {
                f.click(365,19,s[1],-1,1);f.click(365,20,0,-1,1);
                check(Native950GameSettings.get(p,s[0])==s[3],"slider0 means exact minimum "+s[0]);
                check(Integer.valueOf(s[3]).equals(f.varc(s[2])),"minimum republished on VARC "+s[2]);
                f.click(365,19,s[1],-1,1);f.click(365,20,s[4]-s[3],-1,1);
                check(Native950GameSettings.get(p,s[0])==s[4],"slider last row means exact maximum "+s[0]);
                f.click(365,19,s[1],-1,1);f.click(365,20,s[4]-s[3]+1,-1,1);
                check(Native950GameSettings.get(p,s[0])==s[4],"reject value beyond actual authored maximum "+s[0]);
                f.click(365,20,0,-1,1);
                check(Native950GameSettings.get(p,s[0])==s[4],"value callback single-use "+s[0]);
                f.click(365,19,s[1],-1,1);f.click(365,20,s[5]-s[3],-1,1);
            }
            for(int mode=0;mode<4;mode++){f.selection(365,19,7168,mode,true);check(Native950GameSettings.get(p,41773)==mode,"native enum camera mode "+mode);check(p.getVarsManager().getBitValue(19949)==mode,"mode variable "+mode);}
            f.selection(365,19,7168,4,true);check(Native950GameSettings.get(p,41773)==3,"reject nonexistent camera mode");
            f.selection(365,19,7168,0,false);check(Native950GameSettings.get(p,41773)==3,"deselect does not change camera mode");
            for(int[] toggle:new int[][]{{7170,41772,19926},{7171,1449,34078},{8192,41660,19925},{8193,41659,19924},{8194,41661,19928},{6920,21160,55452},{6914,41665,42094}}) {
                int before=Native950GameSettings.get(p,toggle[1]);f.click(365,19,toggle[0],-1,1);
                check(Native950GameSettings.get(p,toggle[1])==1-before,"toggle raw value "+toggle[1]);
                check(p.getVarsManager().getBitValue(toggle[2])==1-before,"publish toggle variable "+toggle[2]);
            }
            check(!Native950GameSettings.enabled(p,1449),"camera shake inversion: raw1 disables shake");
            f.click(365,19,8704,-1,1);
            check(Native950GameSettings.get(p,41739)==1&&!Native950GameSettings.enabled(p,41739),"guidance raw1 is disabled by inverted native getter");
            f.click(365,19,8704,-1,1);
            check(Native950GameSettings.get(p,41739)==0&&Native950GameSettings.enabled(p,41739),"guidance raw0 is enabled");
            Map<String,Integer> task=new HashMap<>();
            int category=Native950SlayerAssets.assignments(8461).get(0).categoryId;
            task.put(Native950Slayer.TASK,category);task.put(Native950Slayer.MASTER,8461);task.put(Native950Slayer.REMAINING,2);
            task.put(Native950Slayer.COMPLETED,7);task.put(Native950Slayer.STREAK,7);task.put(Native950Slayer.POINTS,123);
            p.getNative950Slayer().restore(task);
            for(int corner=1;corner<=4;corner++) {
                f.selection(365,19,8710,corner,true);
                check(Native950GameSettings.get(p,41734)==corner,"save actual counter dropdown ordinal "+corner);
                check(p.getInterfaceManager().getInterfaceParentId(1639)==(1477<<16|673),"counter mounted on verified wrapper");
                check(Boolean.FALSE.equals(f.hidden(1477,673)),"counter clears login-hidden wrapper "+corner);
                check(p.getVarsManager().getBitValue(28385)==1&&f.script(13686,corner),"enabled bit and native corner script "+corner);
                check(p.getVarsManager().getValue(185)==category&&p.getVarsManager().getValue(183)==2,"native task category and amount published");
                check(p.getVarsManager().getBitValue(9071)==123&&p.getVarsManager().getValue(10077)==7,"current points and streak bindings");
            }
            p.getNative950Slayer().killed(category,0);f.tick();
            check(p.getVarsManager().getValue(183)==1,"live kill decrements visible native task count");
            p.getNative950Slayer().killed(category,0);f.tick();
            check(p.getVarsManager().getValue(183)==0&&p.getVarsManager().getValue(185)==0,"completed task clears native counter");
            f.selection(365,19,8710,0,true);
            check(p.getVarsManager().getBitValue(28385)==0&&!p.getInterfaceManager().containsInterface(1639),"Off closes only counter and clears enabled bit");
            check(Boolean.TRUE.equals(f.hidden(1477,673)),"Off hides the counter wrapper");
            p.getNative950Slayer().set(category,8461,17);f.selection(365,19,8710,3,true);
            byte[] counterSaved=Native950GameSettings.raw(p);f.selection(365,19,8710,5,true);f.selection(365,19,8710,0,false);
            check(Arrays.equals(counterSaved,Native950GameSettings.raw(p)),"counter rejects absent enum entry and deselection");
            f.click(365,19,8199,-1,1);f.click(365,20,207,-1,1);
            check(Native950GameSettings.get(p,41663)==207&&p.getVarsManager().getValue(7624)==207,"interface opacity value uses current varp7624");
            f.click(365,19,8202,-1,1);
            check(f.varbit(42102)==7&&f.varbit(42101)==47,"Legacy Options button focuses its native category and section");
            f.click(365,19,8201,-1,1);check(p.getInterfaceManager().getInterfaceParentId(1475)==((1477<<16)|693),"Edit Mode opens the native layout service");
            Native950InterfaceLayouts.closeEditor(p);f.gameplay();
            for(int row=9216;row<=9218;row++){byte[] before=Native950GameSettings.raw(p);f.click(365,19,row,-1,1);check(Arrays.equals(before,Native950GameSettings.raw(p))&&f.message("not available yet"),"sharing control does not pretend to provide unavailable service "+row);}
            // Setting edits revoke any previously armed slider callback.
            f.click(365,19,7424,-1,1);f.selection(365,19,7168,2,true);f.click(365,20,0,-1,1);
            check(Native950GameSettings.get(p,41766)==175,"intervening edit revokes slider callback");
            f.click(365,19,7424,-1,1);f.click(1477,715,7,-1,1);f.click(365,20,0,-1,1);
            check(Native950GameSettings.get(p,41766)==175,"page change revokes slider callback");
            f.selection(365,19,7168,0,true);check(Native950GameSettings.get(p,41773)==2,"closed gameplay dropdown cannot mutate");
            f.gameplay();
            f.click(365,19,7424,4151,1);f.click(365,20,0,-1,1);check(Native950GameSettings.get(p,41766)==175,"forged item-bearing row cannot arm slider");
            f.click(365,19,7424,-1,2);f.click(365,20,0,-1,1);check(Native950GameSettings.get(p,41766)==175,"wrong operation cannot arm slider");
        }
        Native950Save saved=new Native950SaveStore(directory).load("camera-test");
        check(saved.skillProgress().features().get(Native950GameSettings.TAG)!=null,"real session close persists preference feature");
        try(Fixture f=new Fixture(directory)) {
            Player p=f.player;
            for(int[] s:Native950InterfaceCameraSettings.SLIDERS) {
                check(Native950GameSettings.has(p,s[0])&&Native950GameSettings.get(p,s[0])==s[5],"saved local camera value restored "+s[0]);
                check(Integer.valueOf(s[5]).equals(f.varc(s[2])),"bootstrap republishes saved VARC "+s[2]);
            }
            check(Native950GameSettings.get(p,41773)==2&&p.getVarsManager().getBitValue(19949)==2,"camera mode restored on login");
            check(Native950GameSettings.get(p,41663)==207&&p.getVarsManager().getValue(7624)==207,"interface opacity restored on login");
            check(Native950GameSettings.get(p,41734)==3&&p.getInterfaceManager().getInterfaceParentId(1639)==(1477<<16|673),"saved Slayer counter remounts at login");
            check(Boolean.FALSE.equals(f.hidden(1477,673)),"saved counter unhides its bootstrap wrapper at login");
            check(f.script(13686,3)&&p.getVarsManager().getValue(183)==17&&p.getVarsManager().getBitValue(9071)==123,"saved corner and actual saved native Slayer task republished");
            byte[] malformed={99,1,2,3};Native950FeatureState.put(p,Native950GameSettings.TAG,malformed);
            check(!Native950GameSettings.set(p,41773,1),"unknown preference version refuses edit");
            check(Arrays.equals(malformed,Native950GameSettings.raw(p)),"unknown preference bytes preserved");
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
        Fixture(Path directory)throws Exception {
            Native950SaveStore store=new Native950SaveStore(directory);Native950Save saved=store.load("camera-test");
            player=Player.createNative950("camera-test",new WorldTile(3217,3258,0),channel);
            World.addNative950Player(player,1);Native950World.installVarpSink(player);
            Native950ItemCatalog catalog=new Native950ItemCatalog(Collections.<Native950ItemCatalog.Entry>emptyList()).withLegacyDrops();
            Native950Content.BankUi bank=new Native950Content.BankUi(517,201,15,317,39,new int[11],new int[11],Collections.emptyList(),Collections.emptyList());
            Native950World.SceneConfig scene=new Native950World.SceneConfig(player.getX(),player.getY(),0,1,5,0,0,0);
            session=new Native950Session(player,channel,transport,scene,new Native950Content(catalog,bank),store,saved,null);session.initialAppearance(null);
            for(Native950Packets.Packet packet:encoder.admit(player,scene,Collections.singletonList(player)))channel.write(packet);
            List<Native950Packets.Packet> bootstrap=Arrays.asList(Native950Packets.openTop(1477),Native950Packets.openSub(1477,104,1473,true),Native950Packets.openSub(1477,115,1462,true));
            Native950World.mirrorBootstrapInterfaces(player,bootstrap);for(Native950Packets.Packet packet:bootstrap)channel.write(packet);session.ready(encoder);drain();
        }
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

