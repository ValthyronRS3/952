package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.World;
import com.rs.game.WorldTile;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import io.netty.channel.embedded.EmbeddedChannel;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.concurrent.TimeUnit;

/**
 * Real-cache, real-world acceptance for the living-world population: every city populated with
 * believable, distinct players who move, skill, fight, bank, chat, come and go, react to a human and
 * survive a long run of native world processing without a single callback failure or withheld body.
 * Usage: Native950LiveBotsAcceptance <950-cache> [ticks]
 */
public final class Native950LiveBotsAcceptance {
    private static int checks;
    /** Simulated players within {@code r} tiles of a tile. */
    static int near(Native950LiveBots live, WorldTile t, int r) {
        int n = 0;
        for (Native950LiveBrain b : live.brains()) { Player p = b.me(); if (p.getPlane() == t.getPlane() && Native950LiveBrain.dist(p, t) <= r) n++; }
        return n;
    }

    private static void check(boolean condition, String message) {
        checks++;
        if (!condition) throw new AssertionError(message);
        System.out.println("ok " + message);
    }

    public static void main(String[] args) throws Exception {
        for (String p : new String[]{"valthyron952.npcSpawns", "valthyron952.lumbridgeOverlay", "valthyron952.havenhythe", "valthyron952.varrock",
                "valthyron952.falador", "valthyron952.edgeville", "valthyron952.alkharid", "valthyron952.ardougne", "valthyron952.yanille",
                "valthyron952.rellekka", "valthyron952.taverley", "valthyron952.cities"}) System.setProperty(p, "true");
        System.clearProperty(Native950LiveBots.STARTUP_PROPERTY);
        System.clearProperty(Native950LumbridgeBots.STARTUP_PROPERTY);
        System.clearProperty(Native950CityBots.STARTUP_PROPERTY);
        if (System.getProperty("valthyron952.data") == null) System.setProperty("valthyron952.data", Paths.get("data").toAbsolutePath().toString());
        final int ticks = args.length > 1 ? Integer.parseInt(args[1]) : 3000;
        Cache.initFlatReadOnly(Paths.get(args[0]));
        Native950World world = Native950World.getInstance();
        world.execute(() -> { world.manualTicksForTest(true); return null; }).get(30, TimeUnit.SECONDS);
        world.execute(() -> { run(world, ticks); return null; }).get(1800, TimeUnit.SECONDS);
        System.out.println("PASS Native950LiveBotsAcceptance: " + checks + " checks");
        System.exit(0);
    }

    private static void run(Native950World world, int ticks) {
        Native950LiveBots live = world.liveBots();
        long began = System.currentTimeMillis();
        int started = live.start();
        System.out.println("START " + started + " players in " + (System.currentTimeMillis() - began) + " ms");
        check(started >= 330, "a world-scale population is admitted across sixteen cities (" + started + ")");
        check(live.cities().size() == Native950LiveCity.COUNT, "every city is prepared");
        check(live.start() == started, "start is idempotent");
        // Identity: clean, unique, persona-named, wearing valid bodies.
        Set<String> names = new HashSet<>(), outfits = new HashSet<>();
        Map<Native950LivePersona.Archetype, Integer> archetypes = new TreeMap<>();
        Set<Integer> combatLevels = new HashSet<>();
        for (Native950LiveBrain b : live.brains()) {
            Player p = b.me();
            check(!p.getDisplayName().toLowerCase().contains("bot"), "clean display name " + p.getDisplayName()) ;
            check(names.add(p.getDisplayName().toLowerCase()), "unique display name " + p.getDisplayName());
            check(p.getDisplayName().length() <= 12, "fits the 950 name limit " + p.getDisplayName());
            outfits.add(Native950LiveGear.describe(b.outfit));
            archetypes.merge(b.persona.archetype, 1, Integer::sum);
            combatLevels.add(p.getSkills().getCombatLevelWithSummoning());
        }
        System.out.println("IDENTITY outfits=" + outfits.size() + " archetypes=" + archetypes + " combatLevels=" + combatLevels.size());
        check(outfits.size() >= started * 2 / 3, "wardrobes are individual (" + outfits.size() + " distinct)");
        check(archetypes.size() >= 5, "new, mid, veteran, maxed and skiller accounts all present");
        check(combatLevels.size() >= 40, "a wide spread of combat levels (" + combatLevels.size() + ")");
        for (Native950LiveCity c : live.cities()) {
            int n = 0; for (Native950LiveBrain b : live.brains()) if (b.city == c) n++;
            System.out.println("CITY " + c.name + " players=" + n + " target=" + live.target(c) + " nav=" + c.nav.size() + "/" + c.nav.edgeCount());
            check(n >= live.target(c) * 2 / 3, c.name + " is populated");
            int usable = 0; for (Native950LiveCity.Site s : c.sites) if (s.usable) usable++;
            check(usable >= c.sites.size() * 3 / 4, c.name + " has most sites reachable (" + usable + "/" + c.sites.size() + ")");
        }
        // A human stand-in: a native character with a social endpoint, standing at the Grand Exchange.
        int slot = world.reserve("tester");
        Player human = Player.createNative950("tester", new WorldTile(3165, 3478, 0), new EmbeddedChannel());
        Native950World.installVarpSink(human);
        World.addNative950Player(human, slot);
        World.updateEntityRegion(human);
        human.loadMapRegions(); human.setClientHasLoadedMapRegion();
        List<String> inbox = new ArrayList<>();
        List<Native950Social.Presence> presence = new ArrayList<>();
        Native950Social.Endpoint endpoint = new Native950Social.Endpoint() {
            public Player player() { return human; }
            public boolean ready() { return true; }
            public void friends(List<Native950Social.Presence> rows) { presence.addAll(rows); }
            public void ignores(List<Native950Social.Ignored> rows) { }
            public void privacy(int value) { }
            public void filters(int publicChat, int trade) { }
            public void message(String sender, long id, String text) { inbox.add(sender + ": " + text); }
            public void echo(String recipient, String text) { }
            public void error(String text) { System.out.println("SOCIAL error: " + text); }
        };
        world.bots().social().join(endpoint);
        Thread worldThread = Thread.currentThread();
        Map<String, Integer> samples = new java.util.concurrent.ConcurrentHashMap<>();
        Thread sampler = new Thread(() -> {
            while (!Thread.currentThread().isInterrupted()) {
                StackTraceElement[] stack = worldThread.getStackTrace();
                boolean cache = false;
                for (StackTraceElement f : stack) if (f.getClassName().contains("FlatCacheRepository") || f.getClassName().contains("BZip2") || f.getClassName().contains("WindowsChannelFactory") || f.getClassName().contains("WindowsFileAttributes")) { cache = true; break; }
                if (cache) {
                    StringBuilder path = new StringBuilder("CACHE<- ");
                    int shown = 0;
                    for (StackTraceElement f : stack) {
                        if (!f.getClassName().startsWith("com.rs.game.player.client") && !f.getClassName().startsWith("com.rs.game.player.Skills")
                                && !f.getClassName().startsWith("com.rs.cache.loaders")) continue;
                        path.append(f.getClassName().replace("com.rs.game.player.client.", "")).append('.').append(f.getMethodName()).append(" < ");
                        if (++shown >= 4) break;
                    }
                    samples.merge(path.toString(), 1, Integer::sum);
                }
                for (int i = 0, n = 0; i < stack.length && n < 3; i++) {
                    String frame = stack[i].getClassName().replace("com.rs.game.player.client.", "") + "." + stack[i].getMethodName();
                    if (frame.startsWith("java.") || frame.startsWith("jdk.")) continue;
                    samples.merge((n == 0 ? "self " : "in   ") + frame, 1, Integer::sum); n++;
                }
                try { Thread.sleep(3); } catch (InterruptedException stop) { return; }
            }
        }, "live-sampler");
        sampler.setDaemon(true);
        if (Boolean.getBoolean("live.profile")) sampler.start();
        long tickNanos = 0, worstNanos = 0; int worstTick = 0;
        Map<Native950LiveBrain, Integer> stepsAt300 = new HashMap<>();
        int humanSaid = 0;
        Native950LiveBrain pmTarget = null;
        // World events: the scenarios below own the star and evil tree timing (the demon flash mob keeps its own hour).
        Native950DndShootingStar stars = Native950DndShootingStar.live();
        Native950DndEvilTree trees = Native950DndEvilTree.live();
        Native950BDemonFlashMob demons = (Native950BDemonFlashMob) Native950BossRegistry.module(Native950BDemonFlashMob.KEY);
        check(stars != null && trees != null && demons != null, "the star, evil tree and demon flash mob modules run in the world");
        stars.nextFall = Long.MAX_VALUE; trees.nextSprout = Long.MAX_VALUE;
        Native950DndShootingStar.Star remoteStar = null; WorldTile remoteTile = null;
        Native950DndEvilTree.Tree evilTree = null;
        Native950BDemonFlashMobEncounter demon = null;
        int starCrowd = 0, starDust = 0, starLeftBehind = -1, treeCrowd = 0, treePoints = 0, treeShares = 0, demonEngaged = 0;
        boolean demonCalled = false;
        long arrivalsBefore = 0;
        for (int t = 1; t <= ticks; t++) {
            long s = System.nanoTime();
            world.tickForTest();
            long e = System.nanoTime() - s;
            tickNanos += e; if (e > worstNanos) { worstNanos = e; worstTick = t; }
            if (t == 300) for (Native950LiveBrain b : live.brains()) stepsAt300.put(b, b.steps);
            if (t == 400 || t == 900 || t == 1500 || t == 2100) {
                String[] lines = {"hi everyone", "where is the bank?", "are you guys bots?", "anyone know a good money maker?"};
                world.bots().social().sendPublic(endpoint, 0, 0, lines[humanSaid++ % lines.length]);
            }
            if (t == 600) Native950LiveBots.levelUp(human, Skills.WOODCUTTING, 70);
            if (t % 150 == 75 && t < 1400) Native950LiveBots.humanEmote(human, t % 300 == 75 ? Native950LiveBrain.WAVE : Native950LiveBrain.DANCE);
            if (t == 700) {
                for (Native950LiveBrain b : live.brains()) if (b.persona.afk < 0.6 && Native950LiveBrain.dist(b.me(), human) < 30) { pmTarget = b; break; }
                if (pmTarget == null) pmTarget = live.brains().get(0);
                check(world.bots().social().change(endpoint, true, true, pmTarget.persona.display), "a simulated player can be added as a friend by name");
                world.bots().social().send(endpoint, pmTarget.persona.display, "hey whats up");
            }
            if (t % 500 == 0) System.out.println("T" + t + " " + live.status());
            if (ticks >= 2000) {
                // A star lands far from every town (Menaphos): the crowd teleports in, mines, and goes home when it is gone.
                if (t == 150) {
                    for (Native950DndShootingStar.Site site : Native950DndShootingStar.SITES) if (site.pin.getX() == 3162 && site.pin.getY() == 2798) remoteStar = stars.land(site, 6);
                    check(remoteStar != null, "a star lands at the Menaphos site");
                    remoteTile = remoteStar.tile; arrivalsBefore = live.events().arrivals;
                }
                if (t > 150 && t <= 750 && remoteStar != null && t % 25 == 0) {
                    starCrowd = Math.max(starCrowd, near(live, remoteTile, 10));
                    int dust = 0; for (Native950LiveBrain b : live.brains()) { Integer d = remoteStar.dust.get(b.me().getUsername()); if (d != null) dust += d; }
                    starDust = Math.max(starDust, dust);
                }
                if (t == 750 && remoteStar != null) { System.out.println("EVENT star crowd=" + starCrowd + " dust=" + starDust + " " + live.events().status()); stars.clear(); }
                if (t == 1050 && remoteTile != null) starLeftBehind = near(live, remoteTile, 15);
                // An evil willow sprouts in Draynor: nurture, roots, the tree, rewards.
                if (t == 1050) {
                    for (Native950DndEvilTree.Site site : Native950DndEvilTree.SITES) if (site.pin.getX() == 3092 && site.pin.getY() == 3232) evilTree = trees.plant(site, Native950DndEvilTree.TYPES[2]);
                    check(evilTree != null, "an evil willow sprouts in Draynor");
                }
                if (t > 1050 && t <= 1650 && evilTree != null && t % 25 == 0) {
                    treeCrowd = Math.max(treeCrowd, near(live, evilTree.centre(), 8));
                    int points = 0, shares = 0; for (Map.Entry<String, Native950DndEvilTree.Share> share : evilTree.shares.entrySet()) if (Native950Bots.reservedName(share.getKey())) { shares++; points += share.getValue().points; }
                    treePoints = Math.max(treePoints, points); treeShares = Math.max(treeShares, shares);
                }
                if (t == 1650 && evilTree != null) { System.out.println("EVENT tree crowd=" + treeCrowd + " shares=" + treeShares + " points=" + treePoints + " stage=" + evilTree.stage); trees.clear(); }
                // A demon flash mob south-west of Edgeville: high levels fight the minions, then the demon.
                if (t == 1700) { demon = demons.start(3, 0, 0, "Castellan Acidius the Blazing", Native950BossRandom.live()); demons.event = demon; }
                if (t > 1700 && t <= 2000 && demon != null && t % 10 == 0) {
                    int engaged = 0;
                    for (Native950LiveBrain b : live.brains()) { com.rs.game.npc.NPC n = world.nativeCombat().engagedTarget(b.me()); if (n != null && demon.b.npcs().contains(n)) engaged++; }
                    demonEngaged = Math.max(demonEngaged, engaged);
                    if (t % 50 == 0) for (String line : live.recentChat()) { String l = line.toLowerCase(java.util.Locale.ROOT); if (l.contains("demon") || l.contains("dfm") || l.contains("flash mob")) demonCalled = true; }
                }
                if (t == 2000 && demon != null) System.out.println("EVENT demon engaged=" + demonEngaged + " dead=" + demon.dead + " " + live.events().status());
            }
        }
        System.out.printf("TIMING avg=%.2fms worst=%.2fms (tick %d) over %d ticks%n", tickNanos / 1e6 / ticks, worstNanos / 1e6, worstTick, ticks);
        sampler.interrupt();
        if (!samples.isEmpty()) {
            List<Map.Entry<String, Integer>> top = new ArrayList<>(samples.entrySet());
            top.sort((x, y) -> y.getValue() - x.getValue());
            for (int i = 0; i < Math.min(45, top.size()); i++) System.out.println("PROFILE " + top.get(i).getValue() + " " + top.get(i).getKey());
        }
        check(world.bots().failures() == 0, "no actor callback failed during " + ticks + " ticks (failures=" + world.bots().failures() + ")");
        check(tickNanos / 1e6 / ticks < 120, "the population costs a bounded share of each 600 ms tick");
        // Activity.
        int moved = 0, considered = 0, actions = 0, fights = 0, banks = 0, chats = 0, fires = 0, doors = 0, swaps = 0, emotes = 0, teleports = 0, failedRoutes = 0;
        Map<String, Integer> doing = new TreeMap<>();
        double xp = 0;
        for (Native950LiveBrain b : live.brains()) {
            if (stepsAt300.containsKey(b)) { considered++; if (b.steps > stepsAt300.get(b) || b.steps > 0) moved++; }
            actions += b.actions; fights += b.kills; banks += b.bankTrips; chats += b.chats; fires += b.fires; doors += b.doorsOpened;
            swaps += b.gearSwaps; emotes += b.emotes; teleports += b.teleports; failedRoutes += b.failedRoutes;
            for (Map.Entry<String, Integer> e : b.activityCounts.entrySet()) doing.merge(e.getKey(), e.getValue(), Integer::sum);
            check(b.me().getAppearence().getNative950WithheldBodies() == 0, b.persona.display + " keeps a valid 950 body");
        }
        int familiars = 0, revolution = 0;
        for (Native950LiveBrain b : live.brains()) { if (b.familiar != null && Native950Familiars.activeNpc(b.me()) != null) familiars++; if (Native950ActionBar.revolution(b.me())) revolution++; }
        int grouped = 0; for (Native950LiveBrain b : live.brains()) if (b.leader != null) grouped++;
        System.out.println("FOLLOWERS familiars=" + familiars + " revolution=" + revolution + " playingWithFriends=" + grouped);
        check(grouped >= 5, "some players came online together and play as a group (" + grouped + ")");
        check(familiars >= 10, "a share of players walk around with a familiar (" + familiars + ")");
        System.out.println("ACTIVITY actions=" + actions + " kills=" + fights + " bankTrips=" + banks + " chats=" + chats + " fires=" + fires
                + " doors=" + doors + " gearSwaps=" + swaps + " emotes=" + emotes + " teleports=" + teleports + " failedRoutes=" + failedRoutes);
        System.out.println("ACTIVITIES " + doing);
        System.out.println("COUNTERS " + live.status());
        check(considered == 0 || moved * 100 / considered >= 75, "most players move around (" + moved + "/" + considered + ")");
        check(actions >= 100, "players start real native skilling/combat/thieving actions (" + actions + ")");
        check(banks >= 20, "players bank their produce (" + banks + ")");
        check(chats >= 20, "public chat happens (" + chats + ")");
        check(live.conversationsStarted >= 3, "players talk to each other (" + live.conversationsStarted + ")");
        check(live.logins > 0 && live.logouts > 0, "players log in and out over time (" + live.logins + "/" + live.logouts + ")");
        check(live.humanReplies >= 1, "simulated players answer a nearby human (" + live.humanReplies + ")");
        check(live.gzSent >= 1, "a level-up nearby draws a gz (" + live.gzSent + ")");
        check(live.emoteReplies >= 1, "a human's wave or dance gets an answering emote (" + live.emoteReplies + ")");
        check(live.portablesDeployed >= 1, "Fort Forinthry skillers deploy portables (" + live.portablesDeployed + ")");
        if (ticks >= 2000) {
            check(live.events().calls >= 3, "each world event is called in public chat (" + live.events().calls + ")");
            check(starCrowd >= 5, "a crowd teleports to a remote star (" + starCrowd + ")");
            check(live.events().arrivals - arrivalsBefore >= 5, "event-goers arrive (" + (live.events().arrivals - arrivalsBefore) + ")");
            check(starDust >= 20, "the crowd mines the star natively (stardust " + starDust + ")");
            check(starLeftBehind >= 0 && starLeftBehind <= 2, "the crowd goes home once the star is gone (" + starLeftBehind + " left)");
            check(treeShares >= 3 && treePoints >= 10, "players work the evil tree (" + treeShares + " shares, " + treePoints + " points)");
            check(demonEngaged >= 3, "high levels fight the demon flash mob (" + demonEngaged + ")");
            check(demonCalled, "the demon flash mob is called in chat");
        }
        check(doing.getOrDefault("picking flax", 0) >= 1, "someone picks flax (" + doing.getOrDefault("picking flax", 0) + ")");
        String expected = pmTarget.persona.display;
        boolean replied = false; for (String line : inbox) if (line.startsWith(expected + ":")) replied = true;
        System.out.println("PM inbox " + inbox);
        check(replied || !live.brains().contains(pmTarget), "a private message is answered under the persona's own name");
        boolean presented = false; for (Native950Social.Presence row : presence) if (row.display.equals(expected)) presented = true;
        check(presented, "the friends list shows the persona name, never the bot- username");
        Map<String, Integer> reasons = new TreeMap<>();
        int shown = 0;
        for (Native950LiveBrain b : live.brains()) if (b.lastFailure != null) {
            reasons.merge(b.lastFailure.split(" ")[0] + " " + b.lastFailure.split(" ")[1], 1, Integer::sum);
            if (shown++ < 40) System.out.println("ROUTEFAIL " + b.persona.display + " " + b.city.name + " " + b.lastFailure);
        }
        System.out.println("ROUTEFAIL reasons " + reasons);
        System.out.println("CHAT SAMPLE");
        List<String> recent = live.recentChat();
        for (int i = Math.max(0, recent.size() - 60); i < recent.size(); i++) System.out.println("  " + recent.get(i));
        System.out.println("ROSTER SAMPLE\n" + live.roster(25));
        world.bots().social().leave(endpoint);
        World.removeNative950Player(human);
        world.release(slot, "tester");
        int removed = live.stop();
        check(removed > 0 && live.count() == 0 && world.bots().count() == 0, "stop removes the whole population");
        check(live.start() >= 330 && live.stop() > 0, "the population restarts cleanly");
        check(world.reservedSlots() == 0, "every admission slot is released");
    }
}
