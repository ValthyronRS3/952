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
public final class Native950CapeEmotesAcceptance {
    private static int checks,frames,actions;
    private static void check(boolean ok,String why){checks++;if(!ok)throw new AssertionError(why);}
    public static void main(String[] args)throws Exception {
        if(args.length!=1)throw new IllegalArgumentException("Usage: Native950CapeEmotesAcceptance <950-cache>");
        System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");
        Cache.initFlatReadOnly(Paths.get(args[0]));Native950Emotes.verify();
        Native950World.getInstance().execute(()->{run();return null;}).get(90,TimeUnit.SECONDS);
        System.out.println("PASS Cape emotes: "+checks+" checks, "+actions+" encrypted inputs, "+frames+" decoded encrypted frames; 24skill families/96cape identities; unlock, masks, skill/cape gates and callback revalidation");
    }
    private static void run(){
        try(Fixture f=new Fixture()){
            Player p=f.player;Native950CapeEmotes.bootstrap(p);f.drain();
            check(Integer.valueOf(0).equals(f.bit(1179)),"unearned Cape row is locked by exact current varbit");
            Native950CapeEmotes.Entry first=Native950CapeEmotes.entries().iterator().next();
            p.getEquipment().getItems().set(1,new com.rs.game.item.Item(first.item));
            p.getSkills().setXp(first.skill,com.rs.game.player.Skills.getXPForLevel(first.skill,98));p.getSkills().set(first.skill,99);
            clear(p);f.click(590,11,37,-1,1);check(p.getNextAnimation()==null,"boosted99 without earned99 cannot play");
            for(Native950CapeEmotes.Entry row:Native950CapeEmotes.entries()){
                p.getEquipment().getItems().set(1,new com.rs.game.item.Item(row.item));
                p.getSkills().setXp(row.skill,com.rs.game.player.Skills.getXPForLevel(row.skill,99));p.getSkills().set(row.skill,99);
                Native950Emotes.refresh(p);f.drain();
                check(p.getVarsManager().getBitValue(1179)==1,"earned99 unlocks exact Cape state");
                clear(p);f.click(590,11,37,-1,1);
                check(p.getNextAnimation()!=null&&p.getNextAnimation().getIds()[0]==row.sequence,"authored Cape player sequence "+row.item);
                check(p.getNextGraphics1()!=null&&p.getNextGraphics1().getId()==row.effect,"authored Cape effect "+row.item);
                check(p.getEmotesManager().isDoingEmote(),"Cape duration blocks repeated input");
                long refused=Native950EntityMasks.refusals();
                byte[] body=com.rs.network.protocol.modern950.Native950PlayerMasks.encode(Native950EntityMasks.playerMasks(p).build());
                check(Native950EntityMasks.refusals()==refused&&body.length>12&&(body[0]&8)!=0,"full native Cape mask admitted "+row.item);
                // Effect blocks precede animation in the real950 player mask. Four BE sequence-smarts end it.
                int at=body.length-9;
                for(int i=0;i<4;i++)check(((u(body[at+i*2])<<8)|u(body[at+i*2+1]))==row.sequence,"encoded native Cape sequence slot "+row.item);
                com.rs.network.protocol.modern950.Native950PlayerMasks.Builder effects=com.rs.network.protocol.modern950.Native950PlayerMasks.builder();
                Native950PlayerEffects.Result graphics=Native950PlayerEffects.append(p,effects);
                check(graphics.graphicsCount()==1&&graphics.refusedCount()==0,"verified Cape effect crosses native graphics adapter");
                p.resetMasks();f.click(590,11,37,-1,1);check(p.getNextAnimation()==null,"duplicate click during Cape emote refused");
            }
            clear(p);p.getEquipment().getItems().set(1,null);f.click(590,11,37,-1,1);check(p.getNextAnimation()==null,"no worn cape cannot play");
            for(int id:new int[]{9789,18508,29999,49630,55487,20767}){
                clear(p);p.getEquipment().getItems().set(1,new com.rs.game.item.Item(id));f.click(590,11,37,-1,1);
                check(p.getNextAnimation()==null&&p.getNextGraphics1()==null,"unverified cape does not borrow another animation "+id);
            }
            p.getEquipment().getItems().set(1,new com.rs.game.item.Item(first.item));
            for(int[] bad:new int[][]{{590,11,37,995,1},{590,11,37,-1,2},{590,10,37,-1,1},{590,11,230,-1,1}}){clear(p);f.click(bad[0],bad[1],bad[2],bad[3],bad[4]);check(p.getNextAnimation()==null,"forged Cape operation refused");}
            for(int mutation=0;mutation<3;mutation++){
                final int mode=mutation;clear(p);p.getEquipment().getItems().set(1,new com.rs.game.item.Item(first.item));
                p.getControlerManager().startControler(new com.rs.game.player.controllers.Controller(){public void start(){}
                    public boolean processButtonClick(int face,int component,int slot,int item,int packet){
                        if(mode==0)player.lock();else if(mode==1)player.getEquipment().getItems().set(1,new com.rs.game.item.Item(first.item));else player.getInterfaceManager().registerNativeOpen(187,1477,410);
                        return true;
                    }
                });
                f.click(590,11,37,-1,1);check(p.getNextAnimation()==null,"controller mutation refused before animation");
                p.getControlerManager().forceStop();p.unlock();p.getInterfaceManager().registerNativeOpen(590,1477,410);
            }
            clear(p);p.getSkills().set(first.skill,1);f.click(590,11,37,-1,1);check(p.getNextAnimation()!=null,"temporary stat drain does not revoke earned Cape emote");
            clear(p);p.setActive(false);f.click(590,11,37,-1,1);check(p.getNextAnimation()==null,"inactive player refused");p.setActive(true);
            p.getInterfaceManager().registerNativeOpen(187,1477,410);clear(p);f.click(590,11,37,-1,1);check(p.getNextAnimation()==null,"stale emote window refused");p.getInterfaceManager().registerNativeOpen(590,1477,410);
            for(int skill=0;skill<29;skill++)p.getSkills().setXp(skill,0);
            f.output.clear();Native950Emotes.refresh(p);f.drain();check(Integer.valueOf(0).equals(f.bit(1179)),"all earned levels removed clears only Cape unlock bit");
            p.getSkills().setXp(first.skill,com.rs.game.player.Skills.getXPForLevel(first.skill,99));
            f.output.clear();Native950Emotes.refresh(p);f.drain();check(Integer.valueOf(1).equals(f.bit(1179)),"saved skill progression restores earned icon");
            f.output.clear();Native950Emotes.refresh(p);f.drain();check(f.bit(1179)==null,"unchanged refresh emits no duplicate unlock");
        }
    }
    private static void clear(Player p){p.resetMasks();p.getEmotesManager().setNextEmoteEnd(-1);p.setAttackedByDelay(0);p.setAttackingDelay(0);}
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
            player=Player.createNative950("capeprobe",new WorldTile(3217,3258,0),channel);
            player.setActive(true);player.setRunning(false);Native950World.installVarpSink(player);
            World.addNative950Player(player,1);World.updateEntityRegion(player);
            player.loadMapRegions();player.setClientHasLoadedMapRegion();
            Native950ItemCatalog catalog=new Native950ItemCatalog(Collections.<Native950ItemCatalog.Entry>emptyList()).withLegacyDrops();
            Native950Content.BankUi bank=new Native950Content.BankUi(517,201,15,317,39,new int[11],new int[11],Collections.emptyList(),Collections.emptyList());
            input=new Native950Interactions(player,channel,new Native950Content(catalog,bank),null,null);
            input.bootstrap();drain();output.clear();
        }
        void click(int face,int component,int slot,int item,int option){
            output.clear();int hash=(face<<16)|component;
            ByteBuf b=Unpooled.buffer(10);b.writeByte(((option==1?18:122)+client.getAsInt())&255);
            b.writeMedium(item);b.writeByte(hash>>>16);b.writeByte(hash>>>24);b.writeByte(hash);b.writeByte(hash>>>8);b.writeShort(slot);send(b);
        }
        void send(ByteBuf b){
            channel.writeInbound(b);channel.runPendingTasks();
            check(transport.drainActions(action->{actions++;
                input.handle(action);
            })==1,"one action crosses encrypted transport");drain();
        }
        Integer bit(int id){Integer value=null;for(Frame f:output)if(f.type==ServerPacket.VARBIT_SMALL&&((u(f.body[1]))|(u(f.body[2])<<8))==id)value=(u(f.body[0])-128)&255;return value;}
        Integer varp(int id) {
            Integer value=null;
            for(Frame f:output)if(f.type==ServerPacket.VARP_LARGE) {
                byte[] b=f.body;int actual=((u(b[0])-128)&255)|(u(b[1])<<8);
                if(actual==id)value=(u(b[2])<<8)|u(b[3])|(u(b[4])<<24)|(u(b[5])<<16);
            }
            return value;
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
