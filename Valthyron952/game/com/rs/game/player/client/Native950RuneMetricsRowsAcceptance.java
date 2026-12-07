package com.rs.game.player.client;
import com.rs.cache.Cache;
import com.rs.game.player.Skills;
import com.rs.network.protocol.modern950.Native950Protocol.ServerPacket;
import io.netty.buffer.ByteBuf;import io.netty.buffer.Unpooled;
import java.nio.file.Paths;import java.util.Arrays;import java.util.concurrent.TimeUnit;
/** Current-cache encrypted row operations through the real950 router; no saved account or listeners. */
public final class Native950RuneMetricsRowsAcceptance {
 private static int checks,clicks;
 public static void main(String[] args)throws Exception{System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");Cache.initFlatReadOnly(Paths.get(args[0]));Native950World.getInstance().execute(()->{run();return null;}).get(120,TimeUnit.SECONDS);System.out.println("PASS RuneMetrics row UI: "+checks+" checks / "+clicks+" encrypted950 operations");}
 private static void run(){try(Native950ProductionUiAcceptance.Fixture f=new Native950ProductionUiAcceptance.Fixture()){
  f.player.getSkills().setXpWithoutRefresh(Skills.WOODCUTTING,1000);Native950RuneMetrics.bootstrap(f.player);f.drain();Native950RuneMetrics.State s=Native950RuneMetrics.state(f.player);check(Arrays.equals(new int[]{0},Native950RuneMetrics.xpRows(s)),"compact default skill rows");
  click(f,1431,0,6,1);check(s.menu==8&&s.page==1,"actual RuneMetrics navigation");check(f.player.getInterfaceManager().getInterfaceParentId(1681)==((1448<<16)|3),"native management mount");
  f.player.getSkills().setXpWithoutRefresh(Skills.WOODCUTTING,1025);for(int i=0;i<10;i++)Native950RuneMetrics.tick(f.player);f.drain();check(s.xp[Skills.WOODCUTTING]==250,"actual observed XP delta");check(Arrays.equals(new int[]{0,18},Native950RuneMetrics.xpRows(s)),"newly trained skill auto-adds");
  f.output.clear();click(f,1681,30,1,9);check(s.xpReset[18]==250&&s.xpResetTime[18]==s.elapsed,"cache label resets selected row");check(Native950RuneMetrics.xpTotal(s,0)==250&&s.xp[Skills.WOODCUTTING]==250,"row reset retains total and cumulative graph counters");check(f.output.contains(ServerPacket.TELEMETRY_GRID_VALUES)&&!f.output.contains(ServerPacket.TELEMETRY_GRID_FULL),"ordinary counter reset uses130 deltas");
  f.output.clear();click(f,1681,30,1,6);check(!Native950RuneMetrics.shown(s,18),"Hide removes actual selected row");check(f.output.contains(ServerPacket.TELEMETRY_GRID_FULL),"layout change rebuilds185 first");f.player.getSkills().setXpWithoutRefresh(Skills.WOODCUTTING,1050);Native950RuneMetrics.tick(f.player);check(!Native950RuneMetrics.shown(s,18),"manual Hide survives further XP");
  click(f,1681,78,-1,1);click(f,1477,897,18,1);check(Native950RuneMetrics.shown(s,18),"native Add row dropdown restores hidden skill");check(s.xpReset[18]==250,"Add preserves row reset baseline");
  click(f,1681,30,1,7);check((s.selectedRows&(1L<<18))==0,"Remove clears tracked selection");click(f,1681,78,-1,1);click(f,1477,897,30,1);check(Native950RuneMetrics.shown(s,30),"All combat skills total selected via enum9734 key30");
  Native950RuneMetrics.damage(f.player,100);Native950RuneMetrics.kill(f.player);click(f,1681,24,0,9);check(s.damage==1000&&s.kills==1,"hidden graph key0 cannot act as visible combat summary");click(f,1681,24,1,9);check(s.damage==0&&s.kills==0,"Combat label clears combat row");check(s.xp[Skills.WOODCUTTING]==500,"Combat reset preserves XP");
  click(f,1681,18,1,7);check(!Native950RuneMetrics.shown(s,31),"Wealth label removes only Wealth group");click(f,1681,78,-1,1);click(f,1477,897,31,1);check(Native950RuneMetrics.shown(s,31),"Add Wealth restores group");
  click(f,1681,56,-1,2);check(s.paused,"native stopwatch option2 pauses");long elapsed=s.elapsed;Native950RuneMetrics.tick(f.player);check(s.elapsed==elapsed,"paused authoritative timer holds");click(f,1681,63,-1,1);check(!s.paused,"Start resumes timer");
  click(f,1681,30,0,10);check(s.elapsed==0&&s.xp[Skills.WOODCUTTING]==0,"Reset all rows resets counters and stopwatch");check(Native950RuneMetrics.shown(s,30),"Reset all retains chosen layout");
  Native950RuneMetrics.addRow(s,18);Native950RuneMetrics.opened(f.player,8,1);f.drain();f.output.clear();for(int i=0;i<50;i++)Native950RuneMetrics.tick(f.player);f.drain();check(f.output.contains(ServerPacket.TELEMETRY_GRID_VALUES)&&!f.output.contains(ServerPacket.TELEMETRY_GRID_FULL),"unchanged layout refreshes130 without grid replacement");
  long selected=s.selectedRows;Native950RuneMetrics.close(f.player);Native950RuneMetrics.bootstrap(f.player);s=Native950RuneMetrics.state(f.player);check(s.selectedRows==selected,"preference relog round trip");
  f.player.getInterfaceManager().unregisterNativeOpen(1681);long old=s.selectedRows;click(f,1681,30,0,7);check(s.selectedRows==old,"stale closed row cannot alter preferences");Native950RuneMetrics.close(f.player);
 }}
 private static void click(Native950ProductionUiAcceptance.Fixture f,int face,int component,int slot,int option){int hash=(face<<16)|component;int[] ops={18,122,89,100,81,126,49,66,31,59};ByteBuf b=Unpooled.buffer(10);b.writeByte((ops[option-1]+f.clientCipher.getAsInt())&255);b.writeMedium(-1);b.writeByte(hash>>>16);b.writeByte(hash>>>24);b.writeByte(hash);b.writeByte(hash>>>8);b.writeShort(slot);f.send(b);f.drain();clicks++;}
 private static void check(boolean ok,String why){checks++;if(!ok)throw new AssertionError(why);}
}
