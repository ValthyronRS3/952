package com.rs.game.player.client;
import com.rs.cache.Cache;
import com.rs.game.player.Player;
import com.rs.network.protocol.modern950.Native950Protocol.ServerPacket;
import java.nio.file.Paths;
import java.util.Arrays;
import java.util.concurrent.TimeUnit;
public final class Native950TutorialIslandTrackerAcceptance {
 private static int checks;
 private static void ok(boolean v,String message){checks++;if(!v)throw new AssertionError(message);}
 public static void main(String[] args)throws Exception{System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");Cache.initFlatReadOnly(Paths.get(args[0]));Native950World.getInstance().execute(()->{run();return null;}).get(120,TimeUnit.SECONDS);System.out.println("PASS Tutorial Island tracker: "+checks+" checks; all41 lesson phases and exact native counter projections");}
 private static void run()throws Exception{try(Native950ProductionUiAcceptance.Fixture f=new Native950ProductionUiAcceptance.Fixture()){
  final boolean[] visible={false};f.channel.pipeline().addLast("tutorial-tracker-visibility",new io.netty.channel.ChannelOutboundHandlerAdapter(){public void write(io.netty.channel.ChannelHandlerContext c,Object msg,io.netty.channel.ChannelPromise promise)throws Exception{if(msg instanceof com.rs.network.protocol.modern950.Native950Packets.Packet){com.rs.network.protocol.modern950.Native950Packets.Packet packet=(com.rs.network.protocol.modern950.Native950Packets.Packet)msg;byte[] v=packet.payload();if(packet.type()==ServerPacket.IF_SETHIDE&&v.length==5){int hash=((v[2]&255)<<24)|((v[3]&255)<<16)|((v[0]&255)<<8)|(v[1]&255);if(hash==((1477<<16)|386))visible[0]=v[4]==0;}}c.write(msg,promise);}});
  Player p=f.player;p.getInterfaceManager().setWindowsPane(1477);Native950ActivityTracker.State preferences=new Native950ActivityTracker.State();preferences.type[1]=3;preferences.id[1]=3898;preferences.book=1;preferences.category=1;preferences.selected=3898;byte[] original=Native950ActivityTracker.encode(preferences);Native950FeatureState.put(p,30,original);
  new Native950ActivityTracker(p,f.channel,null);
  int[] paths={0,3898,3899,3900,3902,3904,3906,3908,3909,3909,3910,3911,3912,3916,3917,3918,3919,3921,3922,3923,3925,3926,3927,3929,3930,3931,3932,3933,3935,3936,3937,3938,3940,3941,3942,3943,3944,3945,3947,3948,3949,3950};
  for(int phase=1;phase<=41;phase++){Native950FeatureState.put(p,221,new byte[]{1,(byte)phase,0,0,0});f.output.clear();Native950TutorialIslandTracker.publish(p);f.drain();ok(visible[0],"original tracker wrapper explicitly visible");ok(p.getInterfaceManager().getInterfaceParentId(1855)==((1477<<16)|388),"original1855 mounted");ok(p.getVarsManager().getBitValue(44834)==3&&p.getVarsManager().getBitValue(44835)==paths[phase],"phase projects exact authored path "+phase);ok(p.getVarsManager().getValue(8729)==1&&p.getVarsManager().getValue(7123)==1,"original Tutorial Island header category");ok(f.output.contains(ServerPacket.RUNCLIENTSCRIPT),"native tracker renderer invoked");ok(Arrays.equals(original,Native950FeatureState.stored(p).get(30)),"saved tracker preferences untouched");}
  for(int n=0;n<=2;n++){Native950FeatureState.put(p,221,new byte[]{1,21,(byte)n,(byte)(2-n),(byte)n});Native950TutorialIslandTracker.publish(p);f.drain();ok(p.getVarsManager().getBitValue(44768)==n&&p.getVarsManager().getBitValue(44769)==2-n&&p.getVarsManager().getBitValue(44770)==n,"exact intermediate mined/smelted counts");}
  Native950FeatureState.put(p,221,new byte[]{1,42,2,2,2});Native950TutorialIslandTracker.clear(p);f.drain();ok(p.getVarsManager().getBitValue(60098)==1&&p.getVarsManager().getBitValue(39917)==100,"earned completion marks actual authored final step");ok(p.getVarsManager().getBitValue(44834)==0&&p.getVarsManager().getBitValue(44836)==3&&p.getVarsManager().getBitValue(44837)==3898,"normal preferences restored");ok(Arrays.equals(original,Native950FeatureState.stored(p).get(30)),"completion preserves serialized preferences");
  Native950FeatureState.put(p,221,new byte[]{2,1,0,0,0});f.output.clear();Native950TutorialIslandTracker.publish(p);f.drain();ok(f.output.isEmpty(),"future state does not invent progress");
  Native950FeatureState.put(p,221,new byte[]{1,1,0,0,0});p.getInterfaceManager().setWindowsPane(1420);Native950TutorialIslandTracker.publish(p);f.drain();ok(f.output.isEmpty(),"creator root never overwritten");
 }}
}

