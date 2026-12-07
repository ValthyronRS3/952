package com.rs.game.player.client;
import com.rs.cache.Cache;
import com.rs.cores.CoresManager;
import com.rs.network.protocol.modern950.Native950Actions.InterfaceAction;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import java.nio.file.Paths;
import java.io.*;
import java.util.Arrays;
import java.util.concurrent.TimeUnit;
/** Real950 encrypted control packets and isolated optional-state roundtrips; no live save writes. */
public final class Native950ActivityTrackerAcceptance {
 public static void main(String[] args)throws Exception{
  System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");
  Cache.initFlatReadOnly(Paths.get(args[0]));Native950ActivityTracker.verify();
  Native950World.getInstance().execute(()->{try(Native950ProductionThirdPassAcceptance.Fixture f=new Native950ProductionThirdPassAcceptance.Fixture()){check(f);}return null;}).get(120,TimeUnit.SECONDS);
  require(CoresManager.getNative950Scheduler().failed()==0,"Scheduler failed");
 }
 static void check(Native950ProductionThirdPassAcceptance.Fixture f)throws Exception{
  java.lang.reflect.Field field=Native950Interactions.class.getDeclaredField("skillGuide");field.setAccessible(true);Native950Navigation nav=((Native950SkillGuide)field.get(f.input)).navigation();
  java.lang.reflect.Method open=Native950Navigation.class.getDeclaredMethod("open",int.class,int.class);open.setAccessible(true);
  int[] jumped={-1};Native950ActivityTracker t=new Native950ActivityTracker(f.player,f.channel,id->jumped[0]=id);
  nav.setPageListener(new Native950Navigation.PageListener(){public void opened(int m,int p){t.opened(m,p);}public void closed(int m,int p){t.closed(m,p);}public void restored(int face){t.restored(face);}public boolean handle(InterfaceAction a){return t.handle(a);}});
  t.bootstrap();f.drain();require(f.player.getInterfaceManager().getInterfaceParentId(1855)==((1477<<16)|388),"Wrong950 Tracker host");
  open.invoke(nav,0,4);f.drain();require(f.player.getInterfaceManager().getInterfaceParentId(1855)==((1448<<16)|5),"Tracker not displaced intoHero");
  f.nativeButton(1895,6,-1,-1);f.nativeButton(1477,897,1,-1);f.drain();require(Native950ActivityTracker.read(f.player).category==1,"Native path category dropdown failed");
  f.nativeButton(1895,19,0,-1);f.drain();Native950ActivityTracker.State s=Native950ActivityTracker.read(f.player);
  require(s.selected==4157&&s.type[0]==3&&s.id[0]==4157,"Archaeology row0 did not track exact cache path");
  require(f.player.getVarsManager().getBitValue(44834)==3&&f.player.getVarsManager().getBitValue(44835)==4157,"Native path fields missing");
  f.nativeButton(1895,19,1000,-1);f.nativeButton(1895,19,1,995);f.drain();require(Native950ActivityTracker.read(f.player).selected==4157,"Malformed path row changed selection");
  f.nativeButton(1895,26,-1,-1);f.nativeButton(1895,19,1,-1);f.drain();require(Native950ActivityTracker.read(f.player).selected==4157&&f.player.getVarsManager().getBitValue(48342)==0,"Filtered path row guessed wrong item");
  int task=Native950BossRecords.BOSSES.get(28652).achievement;require(t.trackAchievement(task,false),"Valid cache achievement not trackable");require(t.favouriteAchievement(task,false),"Favourite failed");f.drain();
  f.nativeButton(1855,5,1,-1);f.drain();require(jumped[0]==task,"ShowInfo selected wrong tracker row");
  ByteArrayOutputStream bytes=new ByteArrayOutputStream();Native950FeatureState.capture(f.player).encode(new DataOutputStream(bytes));Native950FeatureState.EMPTY.commit(f.player);Native950FeatureState.decode(new DataInputStream(new ByteArrayInputStream(bytes.toByteArray()))).restore(f.player);
  s=Native950ActivityTracker.read(f.player);require(s.id[1]==task&&s.favourite[0]==task&&s.selected==4157,"Tracker state did not survive save envelope roundtrip");
  int hash=(1855<<16)|5;ByteBuf b=Unpooled.buffer(10);b.writeByte((126+f.clientCipher.getAsInt())&255);b.writeMedium(-1);b.writeByte(hash>>>16);b.writeByte(hash>>>24);b.writeByte(hash);b.writeByte(hash>>>8);b.writeShort(0);f.send(b);f.drain();
  require(Native950ActivityTracker.read(f.player).type[0]==0&&Native950ActivityTracker.read(f.player).id[1]==task,"Remove deleted wrong underlying slot");
  f.nativeButton(1855,5,0,-1);f.drain();require(jumped[0]==task,"Compacted native row did not preserve slot mapping");
  require(!t.trackAchievement(-1,false)&&!t.trackAchievement(65534,false),"Invalid achievement accepted");
  byte[] malformed=Native950ActivityTracker.encode(s);malformed=Arrays.copyOf(malformed,malformed.length+1);require(Native950ActivityTracker.decode(malformed).type[0]==0,"Trailing save bytes accepted");
  nav.close();f.drain();require(f.player.getInterfaceManager().getInterfaceParentId(1855)==((1477<<16)|388),"Tracker HUD not restored");
  System.out.println("ActivityTracker PASS: path controls, encrypted op6, real cache task validation, compact slot mapping, persistence, ownership");
 }
 static void require(boolean v,String m){if(!v)throw new AssertionError(m);}
}
