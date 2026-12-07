package com.rs.game.player.client;
import com.rs.cache.Cache;
import com.rs.game.player.*;
import com.rs.game.npc.NPC;
import com.rs.game.WorldTile;
import java.nio.file.Paths;
public final class PrayerLeechProbe {
 static class TracedPrayer extends Prayer {
  public void closePrayers(int id){if(id==13||id==41) {System.out.println("TRACE close "+id);new Exception("close "+id).printStackTrace(System.out);}super.closePrayers(id);}
  public void closeAllPrayers(boolean reset){System.out.println("TRACE ALL");new Exception("all").printStackTrace(System.out);super.closeAllPrayers(reset);}
 }
 public static void main(String[] a)throws Exception {
  System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");
  Cache.initFlatReadOnly(Paths.get(a[0]));
  Native950World.getInstance().execute(()->{try(Native950ProductionUiAcceptance.Fixture f=new Native950ProductionUiAcceptance.Fixture()){
   Player p=f.player;Native950Abilities.attach(p);for(int s=0;s<Skills.SKILL_COUNT;s++)f.level(s,99);f.level(Skills.NECROMANCY,120);
   Prayer q=new TracedPrayer();q.setPlayer(p);java.lang.reflect.Field pf=Player.class.getDeclaredField("prayer");pf.setAccessible(true);pf.set(p,q);q.setPrayerBook(true);q.setPrayerpoints(990);
   java.lang.reflect.Field groups=Prayer.class.getDeclaredField("closePrayers");groups.setAccessible(true);System.out.println("groups="+java.util.Arrays.deepToString((int[][][])groups.get(null)));
   java.lang.reflect.Method use=Prayer.class.getDeclaredMethod("usePrayer",int.class,boolean.class);use.setAccessible(true);
   java.lang.reflect.Method recalc=Prayer.class.getDeclaredMethod("recalculatePrayer");recalc.setAccessible(true);
   for(int i:new int[]{13,41,42}){p.setPrayerDelay(-1);use.invoke(q,i,false);System.out.println("precalc="+i+" count="+q.getOnPrayersCount()+" flags="+q.usingPrayer(1,13)+"/"+q.usingPrayer(1,41)+"/"+q.usingPrayer(1,42));recalc.invoke(q);System.out.println("toggle="+i+" count="+q.getOnPrayersCount()+" active="+q.usingPrayer(1,i));}
   NPC n=NPC.createNative950(12353,new WorldTile(p.getX()+1,p.getY(),p.getPlane()),1);
   for(int h=0;h<6;h++){Native950CombatPrayer.outgoing(p,n,10,3,1000);System.out.println("hit="+h+" count="+q.getOnPrayersCount()+" pts="+q.getPrayerpoints()+" flags="+q.usingPrayer(1,41)+"/"+q.usingPrayer(1,42)+" boost="+q.nativeLeechBoost(7)+"/"+q.nativeLeechBoost(8));}
  }return null;}).get();System.exit(0);
 }
}
