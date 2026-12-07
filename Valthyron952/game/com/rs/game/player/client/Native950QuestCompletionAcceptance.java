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

/** Real cache and encrypted client/server frames; no listener, account or save file. */
public final class Native950QuestCompletionAcceptance {
    private static int checks,frames,actions;
    private static void check(boolean ok,String why){checks++;if(!ok)throw new AssertionError(why);}
    public static void main(String[] args)throws Exception {
        if(args.length!=1)throw new IllegalArgumentException("Usage: Native950QuestCompletionAcceptance <950-cache>");
        System.setProperty(Native950World.SPAWNS_PROPERTY,"false");
        System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");
        Cache.initFlatReadOnly(Paths.get(args[0]));
        Native950QuestCompletion.verify();
        Native950World.getInstance().execute(()->{run();return null;}).get(90,TimeUnit.SECONDS);
        System.out.println("PASS quest completion: "+checks+" checks, "+actions+" encrypted inputs, "+frames+" encrypted frames");
    }
    private static void run(){
        try(Fixture f=new Fixture()){
            f.open();
            check(Native950QuestCompletion.isOpen(f.player),"scroll ownership");
            check("Cook's Assistant".equals(f.text(11)),"real title on wire");
            check("1 Quest Point<br>300 Cooking XP<br>500 coins".equals(f.text(20)),"real rewards on wire");
            check(f.hide(1477,733)==0,"wrapper made visible");
            check(f.hide(859,9)==1,"unrelated Davendale crest hidden");
            check(f.mask(39)==2 && f.mask(44)==2,"actual op1 masks, not pause masks");
            check(f.opened(),"native IF_OPENSUB body targets859 at1477:736");
            f.click(44,0,-1,1);
            check(Native950QuestCompletion.isOpen(f.player),"dynamic slot rejected");
            f.click(44,-1,995,1);
            check(Native950QuestCompletion.isOpen(f.player),"item-bearing click rejected");
            f.click(44,-1,-1,2);
            check(Native950QuestCompletion.isOpen(f.player),"wrong op rejected");
            f.click(20,-1,-1,1);
            check(Native950QuestCompletion.isOpen(f.player),"text component not a close button");
            f.click(44,-1,-1,1);
            check(!Native950QuestCompletion.isOpen(f.player),"Continue reaches real router");
            check(f.closed() && f.hide(1477,733)==1,"Continue closes actual mount");
            f.click(44,-1,-1,1);
            check(!Native950QuestCompletion.isOpen(f.player),"stale Continue cannot reopen");
            f.open();f.click(39,-1,-1,1);
            check(!Native950QuestCompletion.isOpen(f.player)&&f.closed(),"Close reaches real router");
            f.open();f.modalClose();
            check(Native950QuestCompletion.isOpen(f.player)&&!f.closed(),"opening close echo preserves scroll");
            f.player.getTemporaryAttributtes().put(Native950QuestCompletion.OPENED_AT,
                    com.rs.utils.Utils.currentTimeMillis()-Native950QuestCompletion.CLOSE_GRACE_MILLIS-1);
            f.modalClose();
            check(!Native950QuestCompletion.isOpen(f.player)&&f.closed(),"later modal close retires owner");
            f.open();f.walk();
            check(!Native950QuestCompletion.isOpen(f.player),"walking retires scroll");
            f.open();f.player.getInterfaceManager().registerNativeOpen(1092,1477,736);
            f.output.clear();Native950QuestCompletion.close(f.player);f.drain();
            check(!f.closed() && f.player.getInterfaceManager().containsInterface(1092),"stale scroll does not close a newer panel");
            f.output.clear();boolean rejected=false;
            try{Native950QuestCompletion.show(f.player,"Invalid\u0000title","rewards");}catch(IllegalArgumentException expected){rejected=true;}
            f.drain();check(rejected&&f.output.isEmpty(),"invalid text rejected before mount mutation");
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
        Fixture(){
            player=Player.createNative950("quest-scroll-probe",new WorldTile(3217,3258,0),channel);
            player.setActive(true);player.setRunning(false);Native950World.installVarpSink(player);
            World.addNative950Player(player,1);World.updateEntityRegion(player);
            player.loadMapRegions();player.setClientHasLoadedMapRegion();
            Native950ItemCatalog catalog=new Native950ItemCatalog(Collections.<Native950ItemCatalog.Entry>emptyList()).withLegacyDrops();
            Native950Content.BankUi bank=new Native950Content.BankUi(517,201,15,317,39,new int[11],new int[11],Collections.emptyList(),Collections.emptyList());
            input=new Native950Interactions(player,channel,new Native950Content(catalog,bank),null,null);
            drain();output.clear();
        }
        void open(){
            output.clear();Native950QuestCompletion.show(player,"Cook's Assistant","1 Quest Point<br>300 Cooking XP<br>500 coins");drain();
        }
        void click(int component,int slot,int item,int option){
            output.clear();int hash=(859<<16)|component;
            ByteBuf b=Unpooled.buffer(10);b.writeByte(((option==1?18:122)+client.getAsInt())&255);
            b.writeMedium(item);b.writeByte(hash>>>16);b.writeByte(hash>>>24);b.writeByte(hash);b.writeByte(hash>>>8);b.writeShort(slot);send(b);
        }
        void modalClose(){output.clear();ByteBuf b=Unpooled.buffer(1);b.writeByte((5+client.getAsInt())&255);send(b);}
        void walk(){
            output.clear();ByteBuf b=Unpooled.buffer(6);b.writeByte((88+client.getAsInt())&255);
            b.writeShort(player.getY());b.writeByte(128);b.writeByte(player.getX()+128);b.writeByte(player.getX()>>>8);send(b);
        }
        void send(ByteBuf b){
            channel.writeInbound(b);channel.runPendingTasks();
            check(transport.drainActions(action->{
                actions++;
                // Native950Session.route owns walking; all other controls go to Interactions.
                if(action instanceof Native950Actions.WalkRequest) input.walking();
                else input.handle(action);
            })==1,"one action crosses encrypted transport");drain();
        }
        String text(int component){
            int hash=(859<<16)|component;
            for(Frame f:output)if(f.type==ServerPacket.IF_SETTEXT&&be(f.body,0)==hash)
                return new String(f.body,4,f.body.length-5,Charset.forName("windows-1252"));
            return null;
        }
        int hide(int iface,int component){
            int hash=(iface<<16)|component;
            for(int i=output.size()-1;i>=0;i--){Frame f=output.get(i);byte[] b=f.body;
                if(f.type==ServerPacket.IF_SETHIDE&&((u(b[2])<<24)|(u(b[3])<<16)|(u(b[0])<<8)|u(b[1]))==hash)return u(b[4]);}
            return -1;
        }
        int mask(int component){
            int hash=(859<<16)|component;
            for(Frame f:output)if(f.type==ServerPacket.IF_SETEVENTS){byte[] b=f.body;
                if((u(b[8])|(u(b[9])<<8)|(u(b[10])<<16)|(u(b[11])<<24))==hash){
                    check(b[4]==-1&&b[5]==-1&&b[6]==-1&&b[7]==127,"static -1 event range");
                    return (u(b[0])<<8)|u(b[1])|(u(b[2])<<24)|(u(b[3])<<16);}}
            return -1;
        }
        boolean opened(){
            for(Frame f:output)if(f.type==ServerPacket.IF_OPENSUB){byte[] b=f.body;
                if(be(b,0)==((1477<<16)|736)&&(((u(b[16])-128)&255)|(u(b[17])<<8))==859&&u(b[18])==128)return true;}
            return false;
        }
        boolean closed(){
            for(Frame f:output)if(f.type==ServerPacket.IF_CLOSESUB){byte[] b=f.body;
                if(((u(b[0])<<16)|(u(b[1])<<24)|u(b[2])|(u(b[3])<<8))==((1477<<16)|736))return true;}
            return false;
        }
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
        public void close(){input.close();World.removeNative950Player(player);channel.finishAndReleaseAll();}
    }
    private static int u(byte b){return b&255;}
    private static int be(byte[] b,int o){return(u(b[o])<<24)|(u(b[o+1])<<16)|(u(b[o+2])<<8)|u(b[o+3]);}
}
