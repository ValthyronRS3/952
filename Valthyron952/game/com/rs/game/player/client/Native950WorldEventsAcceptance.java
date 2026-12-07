package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.WorldTile;
import com.rs.game.player.Player;
import java.nio.file.Paths;
import java.time.Instant;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.TimeUnit;

/** Actual event owners and encrypted browser/tracker inputs, including expiry, reset and failure recovery. */
public final class Native950WorldEventsAcceptance {
    static int checks;
    static long now;
    static void check(boolean ok, String why) { checks++; if (!ok) throw new AssertionError(why); }
    public static void main(String[] args) {
        try {
            System.setProperty(Native950World.SPAWNS_PROPERTY,"false");
            System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");
            Cache.initFlatReadOnly(Paths.get(args[0]));
            Native950World.getInstance().execute(() -> { run(); return null; }).get(180, TimeUnit.SECONDS);
            System.out.println("PASS Native950WorldEventsAcceptance: " + checks + " checks"); System.exit(0);
        } catch (Throwable t) { t.printStackTrace(); System.exit(1); }
    }
    static void run() throws Exception {
        now=Instant.parse("2026-09-29T23:59:59Z").toEpochMilli();
        Native950Dnd.clock=()->now;
        try(Native950QuestTestFixture f=new Native950QuestTestFixture("eventui",new WorldTile(3222,3222,0))) {
            Native950DndTrackerVars vars=new Native950DndTrackerVars();
            vars.verifyCacheBindings();vars.onLogin(f.player);f.drain();
            check(f.varbits.get(20736)==1,"The last second before reset must not display Ready/zero minutes");
            Native950Dnd.use(f.player,"bigchin",Native950Dnd.Period.DAILY);
            Native950Dnd.use(f.player,"tears",Native950Dnd.Period.WEEKLY);
            now+=1200;vars.playerTick(f.player);f.drain();
            check(f.varbits.get(20753)==0&&f.varbits.get(26630)==0,"Daily and Wednesday flags clear without relogging");
            check(f.varbits.get(20736)==1440&&f.varbits.get(20743)==6,"Reset countdown starts the new day and week");
            now=Instant.parse("2026-09-30T23:59:59Z").toEpochMilli();
            Native950Dnd.use(f.player,"troll",Native950Dnd.Period.MONTHLY);
            now+=1200;vars.playerTick(f.player);f.drain();
            check(f.varbits.get(20740)==0&&f.varbits.get(20737)==30,"October monthly reset clears completion and updates clock");
            now-=3600000;vars.playerTick(f.player);f.drain();
            check(f.varbits.get(20736)==60,"A backwards wall-clock correction does not freeze publication");
            Native950DndEvilTree trees=Native950DndEvilTree.live();
            trees.clear();trees.nextSprout=trees.tick()+100;
            f.button(1431,0,1,3,-1);f.button(1477,715,1,15,-1);
            f.button(1344,23,1,22,-1);f.drain();
            check("Evil Tree".equals(f.text(1344,13)),"Native Evil Tree list row selects live panel");
            check(f.text(1344,14).contains("Starts in 1m"),"The panel reads the actual pending tree schedule");
            f.button(1344,56,1,-1,-1);
            check(Native950ActivityTracker.of(f.player).isActivityTracked(23),"Encrypted Track pins Evil Tree as activity 23");
            trees.nextSprout=Long.MAX_VALUE;
            Native950DndEvilTree.Site site=null;
            for(Native950DndEvilTree.Site s:Native950DndEvilTree.SITES)if(s.pin.getX()==3092)site=s;
            Native950DndEvilTree.Tree tree=trees.plant(site,Native950DndEvilTree.TYPES[2]);
            check(tree!=null,"A real sapling can be placed on the paired map");
            publish(vars,f);
            check(f.varbits.get(20745)==1&&f.text(1344,14).contains("Growing 1/5"),"Spawn reaches both the pinned tracker and browser");
            for(int i=0;i<500;i++)trees.worldTick();
            publish(vars,f);
            check(tree.stage==Native950DndEvilTree.Stage.ALIVE&&f.text(1344,14).contains("Health:"),"Five timed growth stages update the same open UI");
            tree.share(f.player.getUsername()).points=30;
            publish(vars,f);
            check(f.text(1344,14).contains("Reward: 50%"),"Personal participation updates in the live status panel");
            f.button(1344,23,1,22,-1);
            check(f.messages().stream().anyMatch(s->s.contains(siteHint())&&s.contains("Your reward: 50%")),"Selecting the event reports its location and progress in the wrapping chat UI");
            for(int i=0;i<Native950DndEvilTree.MAX_ALIVE;i++)trees.worldTick();
            publish(vars,f);
            check(tree.stage==Native950DndEvilTree.Stage.FALLEN&&f.text(1344,14).contains("Rewards:"),"Natural expiry transitions to the reward countdown");
            for(int i=0;i<Native950DndEvilTree.FALLEN_TICKS;i++)trees.worldTick();
            trees.nextSprout=trees.tick()+200;
            publish(vars,f);
            check(trees.tree==null&&f.varbits.get(20745)==0&&f.text(1344,14).contains("Starts in"),"Reward expiry removes stale active status");
            List<Native950WorldEventStatus.Status> events=Native950WorldEventStatus.events(f.player);
            check(events.size()==12,"Eight scheduled events, personal Cache entry and three resets are presented");
            for(int i=1;i<=events.size();i++) {
                f.button(1344,9,1,-1,-1);
                check(events.get(i%events.size()).name.equals(f.text(1344,13)),"Live-event carousel reaches "+events.get(i%events.size()).name);
            }
            f.button(1477,718,1,1,-1);f.frames.clear();publish(vars,f);
            check(f.text(1344,13)==null,"Closed activity browser receives no stale panel writes");
            f.button(1431,0,1,3,-1);f.button(1344,23,1,22,-1);
            check(f.text(1344,14).contains("Starts in"),"Reopening renders current state");
            trees.worldCleared();check(trees.nextSprout==-1&&trees.tick()==0,"Tree world clear resets schedule");
            Native950DndShootingStar star=Native950DndShootingStar.live();star.nextFall=9000;star.worldCleared();check(star.nextFall==-1,"Star world clear resets schedule");
            Native950DndFamiliarisation fam=Native950DndFamiliarisation.live();fam.nextActive=100;fam.worldCleared();check(fam.nextActive==-1&&!fam.active(),"Familiarisation world clear resets active and future timers");
            Native950DndRunesphere sphere=Native950DndRunesphere.live();sphere.nextSpawn=100;sphere.worldCleared();check(sphere.nextSpawn==-1&&sphere.sphere==null,"Runesphere reset clears schedule");
            Native950DndSupplyRun supply=Native950DndSupplyRun.live();supply.active=true;supply.worldCleared();check(!supply.active&&supply.runIndex==Long.MIN_VALUE,"Supply run world clear cannot retain a phantom active event");
            Native950DndGoblinRaids raids=Native950BSysDistractions.activity(Native950DndGoblinRaids.class);raids.active=true;raids.nextRaid=200;raids.worldCleared();check(!raids.active&&raids.nextRaid==-1,"Goblin raid reset clears schedule");
            Native950DndBigChinchompa chin=Native950DndBigChinchompa.live();chin.active=true;chin.lastHour=100;chin.worldCleared();check(!chin.active&&chin.lastHour==-1,"Big Chinchompa can schedule again after world clear");
            check(Native950WorldEventStatus.nextHalfPast(Instant.parse("2026-10-01T12:29:59Z").toEpochMilli())==1000,"Chinchompa countdown respects seconds before half past");
            check(Native950DndSupplyRun.untilNext(Instant.parse("2026-10-01T12:04:59Z").toEpochMilli())==1000,"Supply countdown respects seconds before 12:05");
            check("1s".equals(Native950WorldEventStatus.countdown(1)),"Positive fractional seconds never render as expired");
            check(Math.abs(Native950DndRunesphere.CADENCE*600L-9_050_000L)<600,"Runesphere recurrence is 2h30m50s, not 1h30m50s");
            now=Instant.parse("2026-10-01T12:49:59Z").toEpochMilli();chin.worldTick();
            check(chin.active&&chin.endsAt-chin.tick==2,"A late-loaded Chinchompa game ends at hh:50");chin.end();
        } finally { Native950Dnd.clock=System::currentTimeMillis; }
        isolation();
    }
    static void publish(Native950DndTrackerVars vars,Native950QuestTestFixture f){now+=1200;vars.playerTick(f.player);f.drain();}
    static String siteHint(){return "close to a large collection of willow trees";}
    static void isolation() {
        final int[] good={0};
        Native950BossModule broken=new Native950BossModule(){public String key(){return "test:event-failure";}public void worldTick(){throw new IllegalStateException("intentional world-event acceptance failure");}public void playerTick(Player p){throw new IllegalStateException("intentional player-tick acceptance failure");}public void worldCleared(){throw new IllegalStateException("intentional clear acceptance failure");}};
        Native950BossModule healthy=new Native950BossModule(){public String key(){return "test:event-healthy";}public void worldTick(){good[0]++;}public void playerTick(Player p){good[0]++;}public void worldCleared(){good[0]++;}};
        Native950BSysDistractions system=new Native950BSysDistractions(Arrays.asList(broken,healthy));
        long failures=Native950BossHooks.failureCount();system.worldTick();system.playerTick(null);system.worldCleared();
        check(good[0]==3&&Native950BossHooks.failureCount()==failures+3,"One broken activity cannot stall later timers, UI ticks or world cleanup");
        Native950BossModule fatal=new Native950BossModule(){public String key(){return "test:event-fatal";}public void worldTick(){throw new OutOfMemoryError("intentional fatal acceptance failure");}};
        boolean propagated=false;try{new Native950BSysDistractions(Arrays.asList(fatal,healthy)).worldTick();}catch(OutOfMemoryError expected){propagated=true;}
        check(propagated&&good[0]==3,"Fatal VM errors retain the framework's propagation policy");
    }
}
