package com.rs.game.player.client;
import com.rs.cache.Cache;
import com.rs.game.*;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.network.modern.Native950GameTransport;
import com.rs.network.modern.Native950Isaac;
import com.rs.network.protocol.modern950.Native950Packets;
import com.rs.network.protocol.modern950.Native950Protocol.ServerPacket;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import io.netty.channel.embedded.EmbeddedChannel;
import java.net.*;
import java.nio.file.Paths;
import java.util.*;
import java.util.concurrent.TimeUnit;

/** Actual-cache Huffman command bytes -> native command route -> encrypted NPC_INFO animation. */
public final class Native950NpcAnimationPreviewAcceptance{
 public static void main(String[]args)throws Exception{
  System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");
  System.setProperty(Native950DevelopmentCommands.PROPERTY,"true");
  Cache.initFlatReadOnly(Paths.get(args[0]));com.rs.utils.huffman.Huffman.init();
  Native950World.getInstance().execute(()->{run();return null;}).get(90,TimeUnit.SECONDS);
  System.out.println("PASS: fragmented encrypted native npcanim command -> nearest matching live NPC -> exact raw sequence in encrypted NPC_INFO; malformed/range/absent/filter/disabled refusals and no repeated update.");
  System.out.println("LIMIT: packet correctness and raw sequence existence do not prove visual compatibility with an NPC model.");
 }
 private static void run(){
  int[] seed={9,5,0,3},outSeed={59,55,50,53};
  Native950Isaac client=new Native950Isaac(seed),server=new Native950Isaac(outSeed);
  Native950GameTransport transport=new Native950GameTransport(new Native950Isaac(seed),new Native950Isaac(outSeed),Thread.currentThread());
  EmbeddedChannel channel=new EmbeddedChannel(transport){@Override protected SocketAddress remoteAddress0(){return new InetSocketAddress("127.0.0.1",43650);}};
  Player p=Player.createNative950("npcanim-wire",new WorldTile(3217,3258,0),channel);p.setActive(true);
  World.addNative950Player(p,1);World.updateEntityRegion(p);p.loadMapRegions();p.setClientHasLoadedMapRegion();
  Native950Content content=new Native950Content(new Native950ItemCatalog(Collections.<Native950ItemCatalog.Entry>emptyList()).withLegacyDrops(),
    new Native950Content.BankUi(517,201,15,317,39,new int[11],new int[11],Collections.emptyList(),Collections.emptyList()));
  Native950Interactions input=new Native950Interactions(p,channel,content);
  Native950NpcViewport viewport=new Native950NpcViewport();
  NPC near=NPC.createNative950Diagnostic(12353,p.transform(2,0,0)),far=NPC.createNative950Diagnostic(12353,p.transform(6,0,0));
  try{
   World.addNative950Npc(near);World.updateEntityRegion(near);World.addNative950Npc(far);World.updateEntityRegion(far);
   List<NPC> candidates=Arrays.asList(near,far);channel.write(viewport.frame(p,15,true,candidates));drain(channel,server);
   near.resetMasks();far.resetMasks();
   require(Native950DevelopmentCommands.isCommand(";;npcanim 828 Goblin"),"Native command namespace still excludes npcanim");
   command(input,channel,transport,client,";;npcanim 828 Goblin");
   require(near.getNextAnimation()!=null&&near.getNextAnimation().getIds()[0]==828,"Nearest named NPC did not receive sequence");
   require(far.getNextAnimation()==null,"One preview changed multiple NPCs");
   channel.write(viewport.frame(p,15,false,candidates));
   byte[] body=lastNpc(drain(channel,server));
   byte[] tail={0,0,8,3,60,127,(byte)255,127,(byte)255,127,(byte)255,0};
   require(ends(body,tail),"NPC_INFO did not contain the independently derived 828 animation mask");
   near.resetMasks();far.resetMasks();channel.write(viewport.frame(p,15,false,candidates));
   require(!ends(lastNpc(drain(channel,server)),tail),"The preview repeated after normal mask reset");
   for(String text:new String[]{";;npcanim invalid",";;npcanim -2",";;npcanim 65536",";;npcanim 65535",";;npcanim 828 nonexistent-name"}){
    command(input,channel,transport,client,text);drain(channel,server);require(near.getNextAnimation()==null&&far.getNextAnimation()==null,"Refused command changed NPC: "+text);
   }
   System.setProperty(Native950DevelopmentCommands.PROPERTY,"false");command(input,channel,transport,client,";;npcanim 828");drain(channel,server);
   require(near.getNextAnimation()==null,"Disabled development command mutated an NPC");
   Native950Interactions.State state=input.snapshot();require(state.commandFailures==0&&state.unhandledActions==0,"Native command route failed or fell through");
   require(channel.isActive()&&transport.terminalFailure()==null,"Command transport failed");
  }finally{input.close();viewport.close();World.removeNative950Npc(near);World.removeNative950Npc(far);World.removeNative950Player(p);channel.finishAndReleaseAll();}
 }
 private static void command(Native950Interactions input,EmbeddedChannel channel,Native950GameTransport transport,Native950Isaac client,String text){
  com.rs.network.io.OutputStream encoded=new com.rs.network.io.OutputStream(256);encoded.writeByte(0);encoded.writeByte(0);
  require(com.rs.utils.huffman.Huffman.encodeString(encoded,text)>0,"Actual-cache Huffman encoding failed");
  ByteBuf wire=Unpooled.buffer();wire.writeByte((87+client.getAsInt())&255);wire.writeByte(encoded.getOffset());wire.writeBytes(encoded.getBuffer(),0,encoded.getOffset());
  while(wire.isReadable())channel.writeInbound(Unpooled.wrappedBuffer(new byte[]{wire.readByte()}));wire.release();channel.runPendingTasks();
  require(transport.drainActions(input::handle)==1,"Encrypted command did not decode once");
 }
 private static Map<ServerPacket,byte[]> drain(EmbeddedChannel channel,Native950Isaac cipher){
  channel.flush();Map<ServerPacket,byte[]> output=new HashMap<>();Object message;
  while((message=channel.readOutbound())!=null){ByteBuf bytes=(ByteBuf)message;try{while(bytes.isReadable()){
   int opcode=(bytes.readUnsignedByte()-cipher.getAsInt())&255;if(opcode>=128)opcode=((opcode-128)<<8)|((bytes.readUnsignedByte()-cipher.getAsInt())&255);
   ServerPacket type=null;for(ServerPacket row:ServerPacket.values())if(row.opcode()==opcode){type=row;break;}
   require(type!=null,"Unknown server packet");int size=type.size();if(size==-1)size=bytes.readUnsignedByte();else if(size==-2)size=bytes.readUnsignedShort();
   require(size>=0&&size<=bytes.readableBytes(),"Malformed server frame");byte[] payload=new byte[size];bytes.readBytes(payload);output.put(type,payload);
  }}finally{bytes.release();}}
  channel.checkException();return output;
 }
 private static byte[] lastNpc(Map<ServerPacket,byte[]> frames){byte[] body=frames.get(ServerPacket.NPC_INFO);require(body!=null,"NPC_INFO was not emitted");return body;}
 private static boolean ends(byte[] value,byte[] tail){if(value==null||value.length<tail.length)return false;for(int i=0;i<tail.length;i++)if(value[value.length-tail.length+i]!=tail[i])return false;return true;}
 private static void require(boolean b,String m){if(!b)throw new IllegalStateException(m);}
}