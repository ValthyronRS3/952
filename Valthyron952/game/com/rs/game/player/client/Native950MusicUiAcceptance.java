package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.World;
import com.rs.game.WorldTile;
import com.rs.game.player.Player;
import com.rs.network.modern.Native950GameTransport;
import com.rs.network.modern.Native950Isaac;
import com.rs.network.protocol.modern950.Native950Actions;
import com.rs.network.protocol.modern950.Native950Protocol.ServerPacket;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import io.netty.channel.embedded.EmbeddedChannel;
import io.netty.util.ReferenceCountUtil;
import java.nio.charset.Charset;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.TimeUnit;

/** Current cache, real encrypted grid inputs, bit31 payloads and session-owned playback. */
public final class Native950MusicUiAcceptance {
    private static int checks,frames,actions;
    private static void check(boolean ok,String why){checks++;if(!ok)throw new AssertionError(why);}
    public static void main(String[] args)throws Exception {
        if(args.length!=1)throw new IllegalArgumentException("Usage: Native950MusicUiAcceptance <950-cache>");
        System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");
        Cache.initFlatReadOnly(Paths.get(args[0]));Native950MusicUi.verify();
        Native950World.getInstance().execute(()->{run();playlists();return null;}).get(90,TimeUnit.SECONDS);
        System.out.println("PASS music UI: "+checks+" checks, "+actions+" encrypted inputs, "+frames+" decoded encrypted frames; bitmap31/63,100-slot playlists,relog,loop/shuffle and native jingle overlay");
    }
    private static void run()throws Exception {
        try(Fixture f=new Fixture()) {
            Native950MusicPlayer.restore(f.player,new int[]{31,63});Native950MusicUi.bootstrap(f.player);f.drain();
            check(f.player.getInterfaceManager().getInterfaceParentId(187)==((1477<<16)|312),"authored music sidebar mount");
            check(Integer.valueOf(Integer.MIN_VALUE).equals(f.varp(37)),"track31 publishes bit31 in varp37");
            check(Integer.valueOf(Integer.MIN_VALUE).equals(f.varp(38)),"track63 publishes bit31 in varp38");
            check(Integer.valueOf(0).equals(f.varp(39)),"track63 cannot spill into varp39");
            check("Harmony".equals(f.title()),"playing text uses current187:7");
            boolean events=false,mount=false;
            for(Frame frame:f.output){byte[] b=frame.body;
                if(frame.type==ServerPacket.IF_OPENSUB&&be(b,0)==((1477<<16)|312)&&(((u(b[16])-128)&255)|(u(b[17])<<8))==187)mount=true;
                if(frame.type==ServerPacket.IF_SETEVENTS&&(u(b[8])|(u(b[9])<<8)|(u(b[10])<<16)|(u(b[11])<<24))==((187<<16)|4)) {
                    check(((u(b[0])<<8)|u(b[1])|(u(b[2])<<24)|(u(b[3])<<16))==58,"current Play/Add/Remove/Loop operation mask");
                    check(((u(b[4])<<8)|u(b[5]))==3249,"full current dynamic grid range");events=true;
                }
            }
            check(events&&mount,"authored mount and event packets cross actual transport");
            f.click(4,62,-1,1);check(f.lastAudio()==34266&&f.music.trackId()==31&&f.music.isManual(),"Dark via child62 plays current archive");
            check("Dark".equals(f.title()),"manual title follows audio");
            f.output.clear();for(int i=0;i<100;i++)f.music.update(1);f.drain();check(f.audioCount()==0&&f.music.trackId()==31,"regional tick preserves manual selection");
            f.ended(36067);f.music.update(1);f.drain();check(f.audioCount()==0,"stale regional completion cannot replace manual track");
            f.ended(34266);f.music.update(1);f.drain();check(f.audioCount()==1&&f.lastAudio()==34266,"manual completion uses verified replay path");
            f.click(4,126,-1,1);check(f.lastAudio()==26555&&f.music.trackId()==63,"Inspiration child126 has exact catalog archive");
            f.output.clear();f.music.playJingle(148);f.drain();check(f.audioCount()==0&&f.lastJingle()==148,"jingle uses independent native overlay");
            f.ended(148);check(f.audioCount()==0&&f.music.trackId()==63,"client-local jingle completion keeps the same manual song");
            for(int[] forged:new int[][]{{4,127,-1,1},{4,126,995,1},{4,126,-1,2},{4,-1,-1,1},{4,4000,-1,1},{7,126,-1,1},{4,116,-1,1}}) {
                f.click(forged[0],forged[1],forged[2],forged[3]);check(f.audioCount()==0&&f.music.trackId()==63,"invalid/locked music route cannot play");
            }
            f.output.clear();Native950MusicPlayer.unlock(f.player,58,"Harmony");Native950MusicUi.refresh(f.player);f.drain();
            check(Integer.valueOf(Integer.MIN_VALUE|(1<<26)).equals(f.varp(38)),"new unlock retains existing bit31");
            f.click(4,116,-1,1);check(f.lastAudio()==36067,"newly unlocked track is playable");
            f.ended(36067);f.music.update(2);Native950MusicUi.refresh(f.player);f.drain();
            check(f.lastAudio()==37990&&f.music.trackId()==17&&!f.music.isManual(),"final region transition replaces pending manual replay");
            f.ended(36067);f.music.update(2);f.drain();check(f.audioCount()==0,"late manual completion cannot override new region");
            f.player.setActive(false);f.click(4,62,-1,1);check(f.audioCount()==0,"inactive owner cannot play");f.player.setActive(true);
            f.player.getInterfaceManager().registerNativeOpen(590,1477,312);f.click(4,62,-1,1);check(f.audioCount()==0,"replaced mount cannot dispatch stale grid");
            Native950MusicUi.bootstrap(f.player);f.drain();f.music.close();f.click(4,62,-1,1);check(f.audioCount()==0,"retired audio owner cannot write");
        }
    }
    private static void playlists()throws Exception {
        byte[] saved;
        try(Fixture f=new Fixture()) {
            Native950MusicPlayer.restore(f.player,new int[]{31,63,58});
            f.player.getVarsManager().setVar(77,1<<30);f.player.getVarsManager().setVar(33,1<<25);
            Native950MusicUi.bootstrap(f.player);f.drain();
            check(f.player.getVarsManager().getValue(76)==0x3fffffff,"empty slot sentinel is32767 in both15bit slots");
            check(f.player.getVarsManager().getValue(77)==0x7fffffff,"playlist initializes empty slots preserving unrelatedbit30");
            f.click(4,62,-1,3);f.click(4,127,-1,3);
            check(Native950MusicUi.playlist(f.player).equals(java.util.Arrays.asList(31,63)),"catalog text and icon add actual tracks in order");
            check(f.player.getVarsManager().getValue(76)==(31|(63<<15)),"two distinct trackids pack into low/high15bits");
            f.click(4,62,-1,3);check(Native950MusicUi.playlist(f.player).size()==2,"duplicate Add cannot duplicate playlist entries");
            f.click(14,-1,-1,1);check(f.lastAudio()==34266&&f.music.playlistEnabled(),"authored toggle starts first playlist track");
            f.output.clear();f.music.update(2);Native950MusicUi.refresh(f.player);f.drain();
            check(f.audioCount()==0&&f.music.trackId()==31&&f.music.regionalTrackId()==17,"playlist survives movement while regional unlock remains discoverable");
            f.ended(34266);f.music.update(2);Native950MusicUi.refresh(f.player);f.drain();
            check(f.lastAudio()==26555&&f.music.trackId()==63,"encrypted completion advances exactly one playlist row");
            f.click(12,0,-1,5);check(f.music.trackId()==31,"playlist row Loop selects requested track");
            check((f.player.getVarsManager().getValue(33)&0xffff)==63&&(f.player.getVarsManager().getValue(33)&(1<<25))!=0,"loop varbits preserve neighbouring state");
            f.ended(34266);f.music.update(1);f.drain();check(f.lastAudio()==34266,"loop dominates playlist advancement and region transition");
            f.click(21,-1,-1,1);check(f.music.trackId()==63&&(f.player.getVarsManager().getValue(33)&1)==0,"Skip leaves loop and advances playlist");
            f.click(17,-1,-1,1);check(f.player.getVarsManager().getValue(76)==(31|(63<<15)|(1<<30)|(1<<31)),"playlist shuffle uses actual signedbit31 alongside enabledbit30");
            f.click(12,100,-1,2);check(Native950MusicUi.playlist(f.player).equals(java.util.Arrays.asList(63)),"remove iconchild100 addresses row0");
            f.click(4,116,-1,3);f.click(12,1,-1,1);check(f.music.trackId()==58,"playlist dynamic row Play resolves its current track");
            f.click(23,-1,-1,1);check((f.player.getVarsManager().getValue(33)&0xffff)==117,"static Loop control targets currently playing track");
            Native950FeatureState.put(f.player,99,new byte[]{9,5,0});saved=Native950SkillProgress.capture(f.player).encode();
        }
        try(Fixture f=new Fixture(saved)) {
            Native950MusicUi.bootstrap(f.player);f.drain();
            check(Native950MusicUi.playlist(f.player).equals(java.util.Arrays.asList(63,58)),"ordered playlist survives complete character progress codec");
            check(f.music.trackId()==58&&f.music.playlistEnabled(),"enabled shuffled playlist and loop restore before first region playback");
            check((f.player.getVarsManager().getValue(76)&0xc0000000)==0xc0000000,"both preferences restore signed upperbits");
            check(java.util.Arrays.equals(Native950FeatureState.stored(f.player).get(99),new byte[]{9,5,0}),"playlist save preserves unknown feature fields");
            f.click(15,-1,-1,1);check(Native950MusicUi.playlist(f.player).isEmpty()&&!f.music.playlistEnabled(),"clear playlist removes all entries and disables program");
            f.click(23,-1,-1,1);f.click(14,-1,-1,1);check(!f.music.playlistEnabled(),"empty playlist cannot be enabled");
            java.util.List<Integer> ids=new ArrayList<>();for(int id=0;id<=1624&&ids.size()<101;id++) {
                Native950MusicUi.Row row=Native950MusicUi.row(id);if(row!=null&&Native950MusicUi.available(row))ids.add(id);
            }
            check(ids.size()==101,"101 real cached audio resources available for limit proof");
            int[] unlocks=new int[ids.size()];for(int i=0;i<unlocks.length;i++)unlocks[i]=ids.get(i);
            Native950MusicPlayer.restore(f.player,unlocks);Native950MusicUi.refresh(f.player);f.drain();
            for(int i=0;i<100;i++)f.click(4,ids.get(i)*2,-1,3);
            check(Native950MusicUi.playlist(f.player).equals(ids.subList(0,100)),"all100 authored slots accept real encrypted additions");
            check((f.player.getVarsManager().getValue(5872)&32767)==ids.get(12),"slot12 enters current second varp family");
            check((f.player.getVarsManager().getValue(9801)&32767)==ids.get(30),"slot30 enters current third varp family");
            check((f.player.getVarsManager().getValue(9835)&32767)==ids.get(98)&&(f.player.getVarsManager().getValue(9835)>>>15&32767)==ids.get(99),"last two slots have exact paired definition");
            f.click(4,ids.get(100)*2,-1,3);check(Native950MusicUi.playlist(f.player).size()==100,"101st distinct track is refused");
            f.click(12,199,-1,2);check(Native950MusicUi.playlist(f.player).size()==99,"last remove icon addresses slot99");
            f.click(4,ids.get(100)*2+1,-1,3);check(Native950MusicUi.playlist(f.player).get(99).equals(ids.get(100)),"freed final slot can be reused from catalog icon");
            f.player.getControlerManager().startControler(new com.rs.game.player.controllers.Controller(){public void start(){}public boolean processButtonClick(int a,int b,int c,int d,int e){Native950MusicUi.close(player);return true;}});
            f.click(15,-1,-1,1);check(Native950FeatureState.stored(f.player).get(11)[4]==100,"controller replacement retires the old UI owner before mutation");
            f.player.getControlerManager().forceStop();
            Native950FeatureState.put(f.player,11,new byte[]{1,7,0,31,(byte)101});Native950MusicUi.attach(f.player,f.music);Native950MusicUi.bootstrap(f.player);f.drain();
            check(Native950MusicUi.playlist(f.player).isEmpty()&&!f.music.playlistEnabled(),"malformed bounded playlist restores empty without corrupting character");
        }
    }
    private static final class Frame {
        final ServerPacket type;final byte[] body;
        Frame(ServerPacket t,byte[] b){type=t;body=b;}
    }
    private static final class Fixture implements AutoCloseable {
        final int[] incoming={3,5,7,11},outgoing={53,55,57,61};
        final Native950Isaac client=new Native950Isaac(incoming),server=new Native950Isaac(outgoing);
        final Native950GameTransport transport=new Native950GameTransport(new Native950Isaac(incoming),new Native950Isaac(outgoing),Thread.currentThread());
        final EmbeddedChannel channel=new EmbeddedChannel(transport);
        final List<Frame> output=new ArrayList<Frame>();
        final Player player;
        final Native950Interactions input;
        final Native950RegionMusic music;
        Fixture(){this(null);}
        Fixture(byte[] saved){
            player=Player.createNative950("quest-scroll-probe",new WorldTile(3217,3258,0),channel);
            player.setActive(true);player.setRunning(false);Native950World.installVarpSink(player);
            if(saved!=null)try{Native950SkillProgress.decode(new java.io.DataInputStream(new java.io.ByteArrayInputStream(saved))).restore(player);}catch(java.io.IOException e){throw new IllegalStateException(e);}
            World.addNative950Player(player,1);World.updateEntityRegion(player);
            player.loadMapRegions();player.setClientHasLoadedMapRegion();
            Native950ItemCatalog catalog=new Native950ItemCatalog(Collections.<Native950ItemCatalog.Entry>emptyList()).withLegacyDrops();
            Native950Content.BankUi bank=new Native950Content.BankUi(517,201,15,317,39,new int[11],new int[11],Collections.emptyList(),Collections.emptyList());
            input=new Native950Interactions(player,channel,new Native950Content(catalog,bank),null,null);
            music=new Native950RegionMusic(region->region==1?new Native950RegionMusicCatalog.Track("Harmony",58,36067):
                    region==2?new Native950RegionMusicCatalog.Track("Autumn Voyage",17,37990):null,
                    archive->channel.write(com.rs.network.protocol.modern950.Native950Packets.music(archive,255)),
                    archive->channel.write(com.rs.network.protocol.modern950.Native950Packets.musicJingle(archive,255)));
            Native950MusicUi.attach(player,music);music.start(1);drain();output.clear();
        }
        void click(int component,int slot,int item,int option){
            output.clear();int hash=(187<<16)|component;
            ByteBuf b=Unpooled.buffer(10);b.writeByte((new int[]{18,122,89,100,81,126,49,66,31,59}[option-1]+client.getAsInt())&255);
            b.writeMedium(item);b.writeByte(hash>>>16);b.writeByte(hash>>>24);b.writeByte(hash);b.writeByte(hash>>>8);b.writeShort(slot);send(b);
        }
        void ended(int archive) {
            output.clear();ByteBuf b=Unpooled.buffer(5);b.writeByte((110+client.getAsInt())&255);b.writeInt(archive);send(b);
        }
        void send(ByteBuf b){
            channel.writeInbound(b);channel.runPendingTasks();
            check(transport.drainActions(action->{actions++;
                if(action instanceof Native950Actions.MusicEndedAction)music.requestReplay(((Native950Actions.MusicEndedAction)action).archiveId());
                else input.handle(action);
            })==1,"one action crosses encrypted transport");drain();
        }
        Integer varp(int id) {
            Integer value=null;
            for(Frame f:output)if(f.type==ServerPacket.VARP_LARGE) {
                byte[] b=f.body;int actual=((u(b[0])-128)&255)|(u(b[1])<<8);
                if(actual==id)value=(u(b[2])<<8)|u(b[3])|(u(b[4])<<24)|(u(b[5])<<16);
            }
            return value;
        }
        int audioCount(){int n=0;for(Frame f:output)if(f.type==ServerPacket.MUSIC)n++;return n;}
        int lastAudio(){for(int i=output.size()-1;i>=0;i--)if(output.get(i).type==ServerPacket.MUSIC) {
            byte[] b=output.get(i).body;check(u(b[4])==129,"verified255 volume transform");return be(b,0);
        }return Integer.MIN_VALUE;}
        int lastJingle(){for(int i=output.size()-1;i>=0;i--)if(output.get(i).type==ServerPacket.MUSIC_JINGLE) {
            byte[] b=output.get(i).body;check(u(b[4])==127,"jingle volume is add-biased, distinct from music");return(u(b[2])<<24)|(u(b[3])<<16)|(u(b[0])<<8)|u(b[1]);
        }return -1;}
        String title(){for(Frame f:output)if(f.type==ServerPacket.IF_SETTEXT&&be(f.body,0)==((187<<16)|7))
            return new String(f.body,4,f.body.length-5,Charset.forName("windows-1252"));return null;}
        void drain(){
            channel.flush();channel.runPendingTasks();Object message;
            while((message=channel.readOutbound())!=null)try{
                check(message instanceof ByteBuf,"transport encoded bytes");ByteBuf b=(ByteBuf)message;
                while(b.isReadable()){
                    int opcode=(b.readUnsignedByte()-server.getAsInt())&255;
                    if(opcode>=128)opcode=((opcode-128)<<8)|((b.readUnsignedByte()-server.getAsInt())&255);
                    ServerPacket type=null;for(ServerPacket t:ServerPacket.values())if(t.opcode()==opcode){type=t;break;}
                    check(type!=null,"known encrypted opcode");int size=type.size();if(size==-1)size=b.readUnsignedByte();else if(size==-2)size=b.readUnsignedShort();
                    check(size>=0&&size<=b.readableBytes(),"native frame boundary");byte[] body=new byte[size];b.readBytes(body);output.add(new Frame(type,body));frames++;
                }
            }finally{ReferenceCountUtil.release(message);}
            channel.checkException();check(transport.terminalFailure()==null,"transport has no terminal failure");
        }
        public void close(){Native950MusicUi.close(player);music.close();input.close();World.removeNative950Player(player);channel.finishAndReleaseAll();}
    }
    private static int u(byte b){return b&255;}
    private static int be(byte[] b,int o){return(u(b[o])<<24)|(u(b[o+1])<<16)|(u(b[o+2])<<8)|u(b[o+3]);}
}
