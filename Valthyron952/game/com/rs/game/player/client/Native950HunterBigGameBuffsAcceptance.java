package com.rs.game.player.client;
import com.rs.cache.Cache;
import com.rs.game.WorldTile;
import com.rs.game.player.Skills;
import com.rs.network.protocol.modern950.Native950Packets;
import io.netty.channel.*;
import java.nio.file.Paths;
import java.util.*;
import java.util.concurrent.TimeUnit;
public final class Native950HunterBigGameBuffsAcceptance {
 static int checks;static long now=1800000000000L;static void check(boolean b,String why){checks++;if(!b)throw new AssertionError(why);}
 public static void main(String[] a)throws Exception{System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");Cache.initFlatReadOnly(Paths.get(a[0]));Native950World.getInstance().execute(()->{run();return null;}).get(150,TimeUnit.SECONDS);System.out.println("PASS Big Game Hunter native hiding debuffs: "+checks+" checks; all nine original icons/timers, actual exhaustion, offline elapsed time, saved reconstruction, expiry, malformed state and HUD remount.");System.exit(0);}
 static List<Native950Packets.Packet> packets(Native950QuestTestFixture f){List<Native950Packets.Packet> out=new ArrayList<>();f.channel.pipeline().addLast("bgh-buff",new ChannelOutboundHandlerAdapter(){public void write(ChannelHandlerContext c,Object o,ChannelPromise p)throws Exception{if(o instanceof Native950Packets.Packet)out.add((Native950Packets.Packet)o);super.write(c,o,p);}});return out;}
 static boolean has(List<Native950Packets.Packet> packets,Native950Packets.Packet expected){for(Native950Packets.Packet p:packets)if(p.type()==expected.type()&&Arrays.equals(p.payload(),expected.payload()))return true;return false;}
 static void mount(Native950QuestTestFixture f){Native950BuffBar.attach(f.player);Native950BuffBar.bootstrap(f.player);check(Native950BuffBar.mounted(f.player),"Actual buff and debuff HUD mounted");f.drain();}
 static void run()throws Exception{Native950HunterBigGame.clock=()->now;Native950HunterBigGame.rolls=n->n==160?159:0;Native950QuestTestFixture f=new Native950QuestTestFixture("bgh-buff-a",new WorldTile(5333,2315,0));try{
  List<Native950Packets.Packet> ps=packets(f);mount(f);f.level(Skills.HUNTER,99);f.level(Skills.SLAYER,99);Native950HunterBigGame.Dino d=Native950HunterBigGame.dinos().get("Arcane apoterrasaur");f.give(d.bait,1);check(Native950HunterBigGame.start(f.player,d),"Actual bait-pad encounter started");Native950HunterBigGame.Session session=Native950HunterBigGame.session(f.player,d);session.huntsLeft=1;ps.clear();Native950HunterBigGame.onLogout(f.player);f.run(1);
  check(Native950HunterBigGameState.state(f.player).sessions.get(d.name).hidingUntil==now+3600000,"Actual last departure persists one-hour deadline");check(has(ps,Native950Packets.runClientScript(4252,30522,6000))&&has(ps,Native950Packets.runClientScript(10624,30522,1)),"Actual exhaustion publishes original arcane timer and icon");
  Map<String,Native950HunterBigGame.Session> sessions=new LinkedHashMap<>();for(int i=0;i<9;i++){Native950HunterBigGame.Session s=new Native950HunterBigGame.Session();s.huntsLeft=0;s.damage=new int[]{30000,15000,7500};s.hidingUntil=now+3600000-i*60000;sessions.put(Native950HunterBigGameBuffs.NAMES[i],s);}check(Native950HunterBigGameState.save(f.player,sessions),"Nine canonical cooldowns save");Native950BuffBar.reset(f.player);ps.clear();f.run(1);
  for(int i=0;i<9;i++){int id=Native950HunterBigGameBuffs.STRUCTS[i];check(Native950BuffBar.side(id)==1&&Native950BuffBar.route(id)==1,"Authored debuff/duration route "+id);check(has(ps,Native950Packets.runClientScript(4252,id,6000-i*100))&&has(ps,Native950Packets.runClientScript(10624,id,1)),"Independent native timer/icon "+id);}
  ps.clear();f.run(3);for(int id:Native950HunterBigGameBuffs.STRUCTS)check(!has(ps,Native950Packets.runClientScript(10624,id,1)),"Ordinary ticks do not repeatedly toggle "+id);
  now+=1800000;Native950HunterBigGame.onLogout(f.player);f=f.relog("bgh-buff-b");ps=packets(f);mount(f);for(int i=0;i<9;i++)check(has(ps,Native950Packets.runClientScript(4252,Native950HunterBigGameBuffs.STRUCTS[i],3000-i*100)),"Real saved relog retains offline elapsed time "+i);
  byte[] saved=Native950FeatureState.stored(f.player).get(193);ps.clear();Native950BuffBar.bootstrap(f.player);check(has(ps,Native950Packets.runClientScript(4252,30522,3000)),"HUD remount replays remaining deadline");check(Arrays.equals(saved,Native950FeatureState.stored(f.player).get(193)),"Rendering never rewrites authoritative herd state");
  now+=3600000;ps.clear();f.run(1);for(int id:Native950HunterBigGameBuffs.STRUCTS)check(has(ps,Native950Packets.runClientScript(10624,id,0))&&Native950BuffBar.shown(f.player,id)<0,"Expiry clears species debuff "+id);check(Arrays.equals(saved,Native950FeatureState.stored(f.player).get(193)),"Expired UI does not reroll hunts/poison");
  Native950FeatureState.put(f.player,193,new byte[]{9,1,2});f.run(1);check(Arrays.equals(new byte[]{9,1,2},Native950FeatureState.stored(f.player).get(193)),"Future payload preserved without invented timers");
 }finally{Native950HunterBigGame.onLogout(f.player);f.close();Native950HunterBigGame.clock=System::currentTimeMillis;Native950HunterBigGame.rolls=n->java.util.concurrent.ThreadLocalRandom.current().nextInt(n);}}
}
