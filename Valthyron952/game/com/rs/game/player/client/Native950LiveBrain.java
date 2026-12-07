package com.rs.game.player.client;

import com.rs.game.Animation;
import com.rs.game.Region;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.game.player.actions.firemaking.Firemaking;
import com.rs.game.player.actions.firemaking.defs.Log;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

/**
 * The mind of one simulated player. It keeps a personal schedule of ordinary RuneScape activities
 * (skilling with real banking, fighting, thieving, standing at a bank or the Grand Exchange, errands,
 * hanging around with other players, firemaking, lodestone trips), walks the city's network like a
 * player who knows the way (opening doors as it goes), and fills idle moments the way people do:
 * turning, the odd emote, a gear swap at the bank, and a little chat in its own typing style.
 *
 * <p>All game effects go through the same native entry points a client click reaches, so XP, level-up
 * fireworks, depleting trees, fires, opened doors and combat look exactly like another player's.
 */
final class Native950LiveBrain extends Native950BotScript {
    enum Mode { BANK, GE, HANGOUT, AFK }

    final Native950LiveBots population;
    final Native950LivePersona persona;
    final Random random;
    Native950LiveCity city;
    int[] outfit;
    int tick, sessionEnd;
    boolean leaving, logoutRequested;
    Activity activity;
    final Mover mover = new Mover();
    private final Deque<Speech> speech = new ArrayDeque<>();
    int lastSpoke = -10000, lastHumanReply = -10000, lastEmote = -10000, lastLevelUp = -10000, nextFidget, deathTick = -1;
    Native950LiveBots.Conversation conversation;
    /** Friends who logged in together: the follower mirrors its leader's activity or tags along. */
    Native950LiveBrain leader;
    private Activity mirroredFrom;
    /** Back from a world event away from the home town: the next activity is the trip home. */
    boolean homeBound;
    /** Tag-alongs in a row that never reached the leader; at three the friends have lost each other. */
    private int leaderMisses;
    // Diagnostics for status and the acceptance run.
    int actions, bankTrips, kills, fires, doorsOpened, teleports, replans, failedRoutes, chats, emotes, gearSwaps, steps;
    String lastFailure;
    private void routeFailed(Player p, String why) {
        mover.failed = true; failedRoutes++;
        lastFailure = why + " " + activityName() + " from " + p.getX() + "," + p.getY() + "," + p.getPlane() + " to " + (mover.target == null ? "?" : mover.target.getX() + "," + mover.target.getY());
    }
    final Map<String, Integer> activityCounts = new LinkedHashMap<>();
    private WorldTile lastTile;
    private int stillTicks;

    Native950LiveBrain(Native950LiveBots population, Native950LivePersona persona, Native950LiveCity city, int[] outfit, long seed) {
        this.population = population; this.persona = persona; this.city = city; this.outfit = outfit;
        this.random = new Random(seed);
    }
    @Override public String name() { return "live"; }
    @Override protected boolean canActWhileBusy() { return true; }
    Player me() { return api().player(); }
    static int dist(WorldTile a, WorldTile b) { return Math.max(Math.abs(a.getX() - b.getX()), Math.abs(a.getY() - b.getY())); }
    static int dist(int ax, int ay, int bx, int by) { return Math.max(Math.abs(ax - bx), Math.abs(ay - by)); }
    String activityName() { return activity == null ? "none" : activity.name; }
    boolean idleMode() { return activity instanceof Idle && ((Idle) activity).arrived && ((Idle) activity).mode != Mode.AFK && !leaving; }

    @Override protected void onStart() {
        Player p = me();
        lastTile = new WorldTile(p);
        nextFidget = 10 + random.nextInt(60);
        // Owned basics every account has in its toolbelt; bots keep them in the backpack instead.
        if (persona.level(Skills.FIREMAKING) > 1 || random.nextBoolean()) give(590, 1);
        summonFamiliar(p);
    }

    /** Plenty of players walk around with a familiar out: a beast of burden, a titan, a skilling helper. */
    private static final String[] FAMILIARS = {"Pack yak", "Pack mammoth", "War tortoise", "Spirit terrorbird", "Steel titan", "Iron titan",
            "Unicorn stallion", "Beaver", "Lava titan", "Granite lobster", "Hellhound", "Wolpertinger", "Abyssal titan", "Spirit kyatt",
            "Spirit graahk", "Spirit larupia", "Magpie", "Forge regent", "Phoenix", "Moss titan", "Fire titan", "Ice titan", "Geyser titan",
            "Talon beast", "Obsidian golem", "Hydra", "Bunyip", "Arctic bear", "Light creature", "Spirit wolf", "Granite crab", "Pyrelord",
            "Brawler demon", "Executioner demon", "Smoke devil", "Fruit bat", "Giant chinchompa", "Spirit kalphite", "Albino rat"};
    String familiar;
    private void summonFamiliar(Player p) {
        double chance;
        switch (persona.archetype) {
            case MAXED: case COMPLETIONIST: chance = 0.34; break;
            case VETERAN: chance = 0.24; break;
            case SKILLER: chance = 0.2; break;
            case ADVENTURER: chance = 0.12; break;
            default: chance = 0.04;
        }
        if (random.nextDouble() >= chance) return;
        int level = persona.level(Skills.SUMMONING);
        List<Native950Familiars.Profile> fit = new ArrayList<>();
        try {
            for (Native950Familiars.Profile profile : Native950Familiars.profiles())
                for (String name : FAMILIARS) if (name.equalsIgnoreCase(profile.name) && profile.level <= level && profile.level >= Math.min(level - 35, 40)) fit.add(profile);
        } catch (RuntimeException unavailable) { return; }
        if (fit.isEmpty()) return;
        Native950Familiars.Profile chosen = fit.get(random.nextInt(fit.size()));
        give(chosen.pouchId, 1);
        for (int slot = 0; slot < 28; slot++) {
            Item item = p.getInventory().getItem(slot);
            if (item == null || item.getId() != chosen.pouchId) continue;
            try { if (Native950Familiars.summon(p, slot, chosen) == null) familiar = chosen.name; }
            catch (RuntimeException refused) { /* stays without one */ }
            break;
        }
        if (familiar == null) for (int slot = 0; slot < 28; slot++) { Item item = p.getInventory().getItem(slot); if (item != null && item.getId() == chosen.pouchId) p.getInventory().getItems().set(slot, null); }
    }

    @Override protected void onTick() {
        tick++;
        Player p = me();
        flushSpeech();
        if (logoutRequested) return;
        if (p.isDead()) return;
        if (deathTick >= 0) { afterDeath(p); return; }
        if (p.isLocked() || p.getNextWorldTile() != null) return;
        if (!leaving && tick >= sessionEnd && conversation == null && !(activity instanceof Travel)) beginLeaving();
        if (leader != null) {
            if (!population.online(leader)) leader = null;
            else if (leader.leaving && !leaving) { beginLeaving(); if (persona.chatty > 0.3 && random.nextBoolean()) say(Native950LiveChat.line(Native950LiveChat.Topic.BYE, random), 2); }
            else if (mirroredFrom != null && leader.activity != mirroredFrom && activity != null && !(activity instanceof Travel) && !(activity instanceof Leave)) activity.done = true;
        }
        if (trapped) {
            trapped = false;
            if (!(activity instanceof Travel)) { if (activity != null) activity.stop(p); mover.reset(); activity = new Travel(city, false); activityCounts.merge("teleporting home", 1, Integer::sum); }
        }
        if (activity == null || activity.done) {
            if (activity != null) { activity.stop(p); p.setNextFaceEntity(null); }
            mover.reset();
            activity = leaving ? leave() : choose();
            if (activity == null) activity = new Idle(Mode.AFK, null, null, 100 + random.nextInt(300));
            activityCounts.merge(activity.name, 1, Integer::sum);
        }
        activity.run(p);
        if (!(activity instanceof Leave)) ambient(p);
    }

    @Override protected void afterMovement() {
        Player p = api().player();
        if (lastTile == null || !p.matches(lastTile)) { if (lastTile != null) steps++; stillTicks = 0; lastTile = new WorldTile(p); }
        else stillTicks++;
    }

    @Override protected void onDeath() {
        deathTick = tick; mover.reset();
        if (activity != null) activity.done = true;
        if (persona.chatty > 0.2) say(Native950LiveChat.line(Native950LiveChat.Topic.DEATH, random), 3);
    }

    private void afterDeath(Player p) {
        // Native death owns the respawn; afterwards the player logs off to sulk, or carries on near home.
        if (tick - deathTick < 12) return;
        deathTick = -1;
        if (!city.contains(p) || random.nextBoolean()) { leaving = true; activity = new Leave(Leave.NOW); }
    }

    /** Requested by the population (end of session, or the city is over target). */
    void beginLeaving() {
        if (leaving) return;
        leaving = true;
        if (activity != null && !(activity instanceof Leave)) { activity.stop(me()); activity = null; }
    }

    // ------------------------------------------------------------------ speech and emotes

    private static final class Speech { final int at; final String text; Speech(int at, String text) { this.at = at; this.text = text; } }

    void say(String raw) { say(raw, 0); }
    void say(String raw, int extraDelay) {
        if (raw == null || raw.trim().isEmpty()) return;
        String[] styled = Native950LiveChat.stylize(raw, persona.typing, random);
        int at = tick + extraDelay + 1 + styled[0].length() / 9 + random.nextInt(3);
        speech.add(new Speech(at, styled[0]));
        if (styled[1] != null) speech.add(new Speech(at + 2 + random.nextInt(3), styled[1]));
    }
    boolean speaking() { return !speech.isEmpty(); }
    private void flushSpeech() {
        if (speech.isEmpty() || speech.peek().at > tick) return;
        Speech next = speech.poll();
        if (tick - lastSpoke < 2) { speech.addFirst(new Speech(tick + 1, next.text)); return; }
        try { if (api().say(next.text, persona.typing.colour, persona.typing.effect)) { lastSpoke = tick; chats++; population.recordChat(this, next.text); } }
        catch (IllegalArgumentException | IllegalStateException refused) { /* filtered or rate limited, like a lost keystroke */ }
    }

    static final int YES = 0, NO = 1, BOW = 2, ANGRY = 3, THINK = 4, WAVE = 5, SHRUG = 6, CHEER = 7, BECKON = 8, LAUGH = 9,
            JUMP = 10, YAWN = 11, DANCE = 12, JIG = 13, TWIRL = 14, HEADBANG = 15, CRY = 16, PANIC = 18, RASPBERRY = 19, CLAP = 20, SALUTE = 21;

    boolean emote(int row) {
        Player p = me();
        if (p.hasWalkSteps() || p.getActionManager().getAction() != null || fighting(p) || p.isLocked() || tick - lastEmote < 6) return false;
        if (row < 0 || row >= Native950Emotes.SEQUENCES.length) return false;
        api().animate(Native950Emotes.SEQUENCES[row]);
        lastEmote = tick; emotes++;
        return true;
    }
    boolean fighting(Player p) { return population.world().nativeCombat().engagedTarget(p) != null; }

    /** Background chatter, turning, emotes. Rates are low on purpose: most real players are quiet. */
    private void ambient(Player p) {
        if (conversation != null || leaving) return;
        double rate = 1.0 / 2000;
        Native950LiveChat.Topic topic = Native950LiveChat.Topic.RANDOM;
        if (activity instanceof Idle) {
            Mode mode = ((Idle) activity).mode;
            if (mode == Mode.GE) { rate *= 1.8; topic = random.nextInt(3) == 0 ? Native950LiveChat.Topic.GE_IDLE : Native950LiveChat.Topic.GE_TRADE; }
            else if (mode == Mode.BANK) { rate *= 1.3; topic = Native950LiveChat.Topic.BANK_IDLE; }
            else if (mode == Mode.HANGOUT) { rate *= 1.5; topic = random.nextBoolean() ? Native950LiveChat.Topic.RANDOM : Native950LiveChat.Topic.BANK_IDLE; }
            else rate *= 0.3;
        } else if (activity != null && activity.topic != null) { topic = activity.topic; rate *= 0.8; }
        if (persona.archetype == Native950LivePersona.Archetype.NEWCOMER && city.id == Native950LiveCity.LUMBRIDGE && random.nextInt(3) == 0)
            topic = Native950LiveChat.Topic.NEWBIE;
        if (tick - lastSpoke > 60 && random.nextDouble() < rate * (0.15 + persona.chatty * 1.7)) {
            int skill = activity != null && activity.skill >= 0 ? activity.skill : random.nextInt(Native950LivePersona.SKILL_COUNT);
            say(Native950LiveChat.fill(Native950LiveChat.line(topic, random), random, skill, persona.level(skill)));
        }
        // Idle players turn around and occasionally emote.
        if (tick >= nextFidget && !p.hasWalkSteps() && p.getActionManager().getAction() == null && !fighting(p)) {
            nextFidget = tick + 25 + random.nextInt(140);
            int roll = random.nextInt(100);
            if (activity instanceof Idle && roll < 6 + persona.emotive * 30) {
                int[] casual = {WAVE, THINK, YAWN, SHRUG, LAUGH, CHEER, DANCE, JIG, CLAP, HEADBANG, BOW, YES, NO, TWIRL, JUMP, SALUTE};
                emote(casual[random.nextInt(casual.length)]);
            } else if (roll < 60) {
                Player other = population.nearestPlayer(p, 6, random);
                if (other != null && random.nextBoolean()) p.setNextFaceWorldTile(new WorldTile(other));
                else p.setNextFaceWorldTile(new WorldTile(p.getX() + random.nextInt(9) - 4, p.getY() + random.nextInt(9) - 4, p.getPlane()));
            }
        }
    }

    // ------------------------------------------------------------------ inventory helpers

    void give(int id, int amount) {
        if (id <= 0 || amount <= 0) return;
        try { api().containers().receiveItems(new Item[]{new Item(id, amount)}); } catch (RuntimeException full) { /* no room: skip */ }
    }
    int count(int id) { return me().getInventory().getAmountOf(id); }
    boolean full() { return me().getInventory().getFreeSlots() < 1; }
    /** Puts everything in the bank, then takes back the tools this activity keeps. */
    void depositKeeping(int... keep) {
        Native950Containers c = api().containers();
        Map<Integer, Integer> kept = new LinkedHashMap<>();
        for (int id : keep) if (id > 0) { int n = count(id); if (n > 0) kept.put(id, n); }
        c.depositAll();
        for (Map.Entry<Integer, Integer> e : kept.entrySet()) give(e.getKey(), e.getValue());
        bankTrips++;
    }
    int foodFor() {
        int cooking = persona.level(Skills.COOKING), hp = persona.level(Skills.HITPOINTS);
        int lvl = Math.max(cooking, hp);
        if (lvl >= 80) return 385;   // shark
        if (lvl >= 60) return 7946;  // monkfish
        if (lvl >= 40) return 379;   // lobster
        if (lvl >= 25) return 329;   // salmon
        if (lvl >= 15) return 333;   // trout
        return 315;                  // shrimps
    }
    boolean eatIfHurt(Player p, double below) {
        if (p.getHitpoints() >= p.getMaxHitpoints() * below) return false;
        for (int slot = 0; slot < 28; slot++) {
            Item item = p.getInventory().getItem(slot);
            if (item != null && Native950Food.supports(item.getId())) {
                try { if (Native950Food.eat(p, api().containers(), slot, item.getId()).accepted) return true; } catch (RuntimeException ignored) { }
                return false;
            }
        }
        return false;
    }
    boolean hasFood(Player p) {
        for (int slot = 0; slot < 28; slot++) { Item item = p.getInventory().getItem(slot); if (item != null && Native950Food.supports(item.getId())) return true; }
        return false;
    }

    // ------------------------------------------------------------------ walking

    /** Route state across a whole city: legs between network nodes, doors opened on the way. */
    static final class Mover {
        WorldTile target; int tolerance, leg, stuck, replans, doorAttempts, doorWait, escapeAttempts; boolean failed;
        WorldObject escape;
        final List<WorldTile> points = new ArrayList<>();
        final List<WorldObject> doors = new ArrayList<>();
        void reset() { target = null; points.clear(); doors.clear(); leg = 0; stuck = 0; replans = 0; doorAttempts = 0; doorWait = 0; failed = false; escape = null; escapeAttempts = 0; }
    }

    /** True once within tolerance of the target. False while walking; check {@link Mover#failed}. */
    boolean go(WorldTile target, int tolerance) {
        Player p = me();
        if (target == null) return true;
        if (p.getPlane() == target.getPlane() && dist(p, target) <= tolerance) { if (mover.target != null) mover.reset(); return true; }
        if (mover.target == null || !mover.target.matches(target) || mover.tolerance != tolerance) {
            mover.reset(); mover.target = new WorldTile(target); mover.tolerance = tolerance; plan(p);
        }
        if (mover.failed) return false;
        step(p);
        return false;
    }

    private Native950LiveCity.Nav navAt(WorldTile t) {
        if (city.nav != null && city.contains(t)) return city.nav;
        for (Native950LiveCity c : population.cities()) if (c.nav != null && c.contains(t)) return c.nav;
        return city.nav;
    }

    private void plan(Player p) {
        mover.points.clear(); mover.doors.clear(); mover.leg = 0; mover.failed = false; mover.doorAttempts = 0;
        WorldTile t = mover.target;
        if (p.getPlane() != t.getPlane()) { routeFailed(p, "plane"); return; }
        int cheb = dist(p, t);
        if (cheb <= 20) {
            int length = Native950LiveCity.Nav.pathLength(p.getPlane(), p.getX(), p.getY(), t.getX(), t.getY());
            if (length >= 0 && length <= cheb * 2 + 8) { mover.points.add(t); mover.doors.add(null); return; }
        }
        Native950LiveCity.Nav nav = navAt(p);
        if (nav == null || nav.plane != p.getPlane()) { routeFailed(p, "no-nav"); return; }
        int start = -1, goal = -1;
        for (int n : nav.nearestNodes(p.getX(), p.getY(), 6)) {
            int d = dist(p.getX(), p.getY(), nav.xs[n], nav.ys[n]);
            if (d == 0 || (d <= 20 && Native950LiveCity.Nav.pathLength(nav.plane, p.getX(), p.getY(), nav.xs[n], nav.ys[n]) >= 0)) { start = n; break; }
        }
        for (int n : nav.nearestNodes(t.getX(), t.getY(), 6)) {
            int d = dist(t.getX(), t.getY(), nav.xs[n], nav.ys[n]);
            if (d == 0 || (d <= 20 && Native950LiveCity.Nav.pathLength(nav.plane, nav.xs[n], nav.ys[n], t.getX(), t.getY()) >= 0)) { goal = n; break; }
        }
        if (start < 0) {
            // Shut in (a door closed behind us): open the nearest door, like anyone would.
            WorldObject door = mover.escapeAttempts++ < 4 ? nearestClosedDoor(p, 10) : null;
            if (door != null) { mover.escape = door; return; }
            routeFailed(p, "no-start-node"); trapped = true; return;
        }
        if (goal < 0) { routeFailed(p, "no-goal-node"); return; }
        List<Integer> path = nav.path(start, goal);
        if (path.isEmpty()) { routeFailed(p, "no-path"); return; }
        int previous = -1;
        for (int n : path) {
            mover.points.add(new WorldTile(nav.xs[n], nav.ys[n], nav.plane));
            mover.doors.add(previous < 0 ? null : nav.door(previous, n));
            previous = n;
        }
        mover.points.add(t); mover.doors.add(null);
    }

    private void step(Player p) {
        if (mover.doorWait > 0) { mover.doorWait--; return; }
        if (mover.escape != null) { escape(p); return; }
        int last = mover.points.size() - 1;
        // A reached point is passed; a door's far side only counts once actually standing on it,
        // because both sides of a door are neighbouring tiles.
        while (mover.leg < last) {
            WorldTile point = mover.points.get(mover.leg);
            boolean reached = mover.doors.get(mover.leg) != null ? p.matches(point) : dist(p, point) <= 1;
            if (!reached) break;
            mover.leg++;
        }
        WorldObject door = mover.doors.get(mover.leg);
        if (door != null && mover.leg > 0) { crossDoor(p, door); return; }
        if (stillTicks >= 7 && !p.hasWalkSteps()) {
            stillTicks = 0;
            if (++mover.stuck > 1) { if (++mover.replans > 3) { routeFailed(p, "stuck"); return; } replans++; plan(p); return; }
        }
        if (p.hasWalkSteps() && p.getWalkSteps().size() > 2) return;
        // String-pull: walk to the farthest upcoming point that needs no door and is in one route's reach.
        int farthest = mover.leg;
        for (int k = mover.leg + 1; k <= last && k <= mover.leg + 5; k++) { if (mover.doors.get(k) != null) break; farthest = k; }
        for (int k = farthest; k >= mover.leg; k--) {
            WorldTile point = mover.points.get(k);
            if (dist(p, point) > 24) continue;
            if (api().walkTo(point)) { mover.leg = k; return; }
        }
        if (!p.hasWalkSteps()) { mover.stuck++; if (mover.stuck > 3) { replans++; if (++mover.replans > 3) routeFailed(p, "no-leg"); else plan(p); } }
    }

    private void crossDoor(Player p, WorldObject door) {
        WorldTile near = mover.points.get(mover.leg - 1), far = mover.points.get(mover.leg);
        if (p.matches(far) || p.hasWalkSteps()) return;
        if (!p.matches(near)) {
            if (!api().walkTo(near)) { replans++; if (++mover.replans > 3) routeFailed(p, "door-approach"); else plan(p); }
            return;
        }
        int open = Native950LiveCity.Nav.pathLength(p.getPlane(), p.getX(), p.getY(), far.getX(), far.getY());
        if (open >= 0 && open <= 3) { api().walkTo(far); return; }
        WorldObject live = liveDoor(door);
        if (live == null || ++mover.doorAttempts > 4) { replans++; if (++mover.replans > 3) routeFailed(p, "door"); else plan(p); return; }
        int option = Native950LiveCity.Nav.openOption(live);
        if (option < 1) { routeFailed(p, "door-option"); return; }
        try {
            if (Native950ObjectNavigation.use(p, live, option) == null) { doorsOpened++; mover.doorWait = 1; }
            else mover.doorWait = 2;
        } catch (RuntimeException refused) { mover.doorWait = 3; }
    }

    boolean trapped;
    private WorldObject nearestClosedDoor(Player p, int radius) {
        WorldObject best = null;
        for (int x = p.getX() - radius; x <= p.getX() + radius; x++) for (int y = p.getY() - radius; y <= p.getY() + radius; y++) {
            WorldObject o = World.getRegion(((x >> 6) << 8) | (y >> 6), true).getObjectWithSlot(p.getPlane(), x & 63, y & 63, 0);
            if (o != null && Native950LiveCity.Nav.openOption(o) > 0 && (best == null || dist(p, o) < dist(p, best))) best = o;
        }
        return best;
    }
    private void escape(Player p) {
        WorldObject live = liveDoor(mover.escape);
        if (live == null) { mover.escape = null; plan(p); return; }
        if (p.hasWalkSteps()) return;
        if (dist(p, live) > 1) { if (!api().approach(live)) { mover.escape = null; routeFailed(p, "escape"); trapped = true; } return; }
        try { if (Native950ObjectNavigation.use(p, live, Native950LiveCity.Nav.openOption(live)) == null) doorsOpened++; } catch (RuntimeException refused) { }
        mover.escape = null;
        plan(p);
    }

    private static WorldObject liveDoor(WorldObject door) {
        Region region = World.getRegion(door.getRegionId(), true);
        WorldObject current = region.getObjectWithSlot(door.getPlane(), door.getX() & 63, door.getY() & 63, 0);
        return current != null && current.getId() == door.getId() && Native950LiveCity.Nav.openOption(current) > 0 ? current : null;
    }

    /** A reachable tile next to (or across a counter from) an NPC, nearest first. */
    WorldTile beside(NPC npc) {
        Native950LiveCity.Nav nav = navAt(npc);
        for (int r = 1; r <= 2; r++) {
            List<WorldTile> ring = new ArrayList<>();
            for (int dx = -r; dx <= r; dx++) for (int dy = -r; dy <= r; dy++) {
                if (Math.max(Math.abs(dx), Math.abs(dy)) != r) continue;
                int x = npc.getX() + dx, y = npc.getY() + dy;
                if (World.isFloorFree(npc.getPlane(), x, y)) ring.add(new WorldTile(x, y, npc.getPlane()));
            }
            java.util.Collections.shuffle(ring, random);
            for (WorldTile t : ring) if (nav == null || nav.reachable(t)) return t;
        }
        return null;
    }

    WorldTile spot(Native950LiveCity.Site site) {
        if (site == null) return null;
        if (!site.stands.isEmpty()) {
            for (int attempt = 0; attempt < 4; attempt++) {
                WorldTile t = site.stands.get(random.nextInt(site.stands.size()));
                if (!population.occupied(t, this)) return t;
            }
            return site.stands.get(random.nextInt(site.stands.size()));
        }
        return site.centre();
    }

    // ------------------------------------------------------------------ choosing what to do

    private static final class Option {
        final int weight; final java.util.function.Supplier<Activity> make;
        Option(int weight, java.util.function.Supplier<Activity> make) { this.weight = weight; this.make = make; }
    }

    Activity choose() {
        mirroredFrom = null;
        if (homeBound) { homeBound = false; Player me = me(); if (!city.contains(me) || me.getPlane() != city.plane) return new Travel(city, false); }
        if (leader != null && population.online(leader) && !leader.leaving) {
            if (activity instanceof Tagalong) leaderMisses = ((Tagalong) activity).joined ? 0 : leaderMisses + 1;
            Activity la = leader.activity;
            if (leaderMisses >= 3) { leader = null; leaderMisses = 0; } // lost each other: carry on alone
            else if (leader.city != city && !(la instanceof Travel)) {
                // The leader teleported elsewhere: follow when this account may go there, otherwise play solo.
                if (persona.mayVisit(leader.city.id)) return new Travel(leader.city, false);
                leader = null;
            } else {
                boolean travelling = la instanceof Travel;
                Activity copy = travelling || random.nextInt(100) < 80 ? mirror(la) : null;
                if (copy != null) { mirroredFrom = la; return copy; }
                if (travelling) leader = null; // somewhere this account cannot go
                else { mirroredFrom = la; return new Tagalong(leader, duration(80, 300)); }
            }
        }
        List<Option> options = new ArrayList<>();
        Native950LivePersona.Archetype a = persona.archetype;
        boolean newbie = a == Native950LivePersona.Archetype.NEWCOMER, elite = a == Native950LivePersona.Archetype.MAXED || a == Native950LivePersona.Archetype.COMPLETIONIST;
        boolean skiller = a == Native950LivePersona.Archetype.SKILLER;
        int focusTicks = (int) (persona.focus * 900) + 150;
        // Standing around: banks, the Grand Exchange, hangouts and AFK.
        if (!city.banks().isEmpty())
            options.add(new Option(8 + (int) (persona.afk * 12) + (elite ? 8 : 0), () -> new Idle(Mode.BANK, city.pickBank(random), null, duration(120, 700))));
        if (!city.sites(Native950LiveCity.Kind.GE).isEmpty())
            options.add(new Option(newbie ? 8 : elite ? 62 : a == Native950LivePersona.Archetype.VETERAN ? 46 : 30,
                    () -> new Idle(Mode.GE, city.pick(Native950LiveCity.Kind.GE, random), null, duration(300, 1500))));
        options.add(new Option(6 + (int) (persona.social * 12), () -> new Idle(Mode.HANGOUT, city.pick(Native950LiveCity.Kind.HANGOUT, random), null, duration(120, 600))));
        options.add(new Option(2 + (int) (persona.afk * 8), () -> new Idle(Mode.AFK, random.nextBoolean() ? city.pickBank(random) : city.pick(Native950LiveCity.Kind.HANGOUT, random), null, duration(200, 1200))));
        options.add(new Option(newbie ? 14 : 6, () -> new Errand(2 + random.nextInt(4))));
        // Gathering.
        for (Native950LiveCity.Site s : city.sites(Native950LiveCity.Kind.TREES)) addGather(options, s, skiller, elite, focusTicks);
        for (Native950LiveCity.Site s : city.sites(Native950LiveCity.Kind.ROCKS)) addGather(options, s, skiller, elite, focusTicks);
        for (Native950LiveCity.Site s : city.sites(Native950LiveCity.Kind.FISH)) addGather(options, s, skiller, elite, focusTicks);
        // Processing.
        Native950LiveCity.Site furnace = city.pick(Native950LiveCity.Kind.FURNACE, random);
        if (furnace != null && smeltRecipe() != null) options.add(new Option(scale(furnace.weight, skiller, elite) / 2 + 3, () -> new Produce(furnace, Produce.SMELT, focusTicks)));
        Native950LiveCity.Site anvil = city.pick(Native950LiveCity.Kind.ANVIL, random);
        if (anvil != null && smithRecipe() != null) options.add(new Option(scale(anvil.weight, skiller, elite) / 2 + 3, () -> new Produce(anvil, Produce.SMITH, focusTicks)));
        Native950LiveCity.Site range = city.pick(Native950LiveCity.Kind.RANGE, random);
        if (range != null) options.add(new Option(4, () -> new Produce(range, Produce.COOK, focusTicks)));
        if (!city.banks().isEmpty())
            options.add(new Option(skiller ? 14 : 7, () -> new BankCraft(focusTicks)));
        for (Native950LiveCity.Site s : city.sites(Native950LiveCity.Kind.FLAX))
            options.add(new Option(Math.max(1, s.weight * (skiller ? 2 : 1) / (elite ? 2 : 1)), () -> new Gather(s, focusTicks)));
        for (Native950LiveCity.Site s : city.sites(Native950LiveCity.Kind.PORTABLES))
            options.add(new Option(s.weight * (newbie ? 1 : 2) / 2, () -> new Portables(s, focusTicks)));
        // Combat and thieving.
        int fightWeight = newbie ? 18 : a == Native950LivePersona.Archetype.ADVENTURER ? 11 : a == Native950LivePersona.Archetype.VETERAN ? 4 : elite ? 1 : 0;
        for (Native950LiveCity.Site s : city.sites(Native950LiveCity.Kind.FIGHT)) if (fightWeight > 0) options.add(new Option(Math.max(1, fightWeight * s.weight / 10), () -> new Fight(s, focusTicks)));
        for (Native950LiveCity.Site s : city.sites(Native950LiveCity.Kind.PICKPOCKET))
            if (persona.level(Skills.THIEVING) >= s.level) options.add(new Option(Math.max(1, s.weight / 2 + (skiller ? 3 : 0)), () -> new Thieve(s, false, focusTicks)));
        for (Native950LiveCity.Site s : city.sites(Native950LiveCity.Kind.STALL))
            if (persona.level(Skills.THIEVING) >= s.level) options.add(new Option(Math.max(1, s.weight / 2 + (newbie ? 3 : 0)), () -> new Thieve(s, true, focusTicks)));
        if (!city.sites(Native950LiveCity.Kind.FIRE_LANE).isEmpty() && persona.level(Skills.FIREMAKING) >= 1)
            options.add(new Option(skiller ? 6 : 3, () -> new Firemake(city.pick(Native950LiveCity.Kind.FIRE_LANE, random), focusTicks)));
        // Travel to another populated city.
        options.add(new Option(2, () -> { Native950LiveCity dest = population.travelDestination(this); return dest == null ? null : new Travel(dest, false); }));
        int total = 0; for (Option o : options) total += Math.max(0, o.weight);
        for (int attempt = 0; attempt < 3; attempt++) {
            int roll = random.nextInt(Math.max(1, total));
            for (Option o : options) {
                roll -= Math.max(0, o.weight);
                if (roll < 0) { Activity chosen = o.make.get(); if (chosen != null) return chosen; break; }
            }
        }
        return new Idle(Mode.HANGOUT, city.pick(Native950LiveCity.Kind.HANGOUT, random), null, duration(100, 400));
    }

    private int scale(int weight, boolean skiller, boolean elite) { return weight * (skiller ? 2 : 1) / (elite ? 2 : 1); }
    private int duration(int lo, int hi) { return lo + random.nextInt(Math.max(1, hi - lo)); }

    private void addGather(List<Option> options, Native950LiveCity.Site s, boolean skiller, boolean elite, int focus) {
        if (s.skill < 0 || persona.level(s.skill) < s.level) return;
        int weight = s.weight;
        if (skiller) weight *= 2;
        if (elite && s.level < 60) weight = Math.max(1, weight / 4);
        if (persona.level(s.skill) >= 99) weight += 2;
        options.add(new Option(weight, () -> new Gather(s, focus)));
    }

    /** First activity of a session; also decides where the player appears. */
    WorldTile firstSpot() {
        activity = choose();
        activityCounts.merge(activity.name, 1, Integer::sum);
        WorldTile t = activity.startTile();
        return t != null ? t : spot(city.pick(Native950LiveCity.Kind.HANGOUT, random));
    }

    // ------------------------------------------------------------------ activities

    abstract class Activity {
        final String name; final int started; int until; boolean done; int skill = -1;
        Native950LiveChat.Topic topic;
        private boolean initialized;
        Activity(String name, int duration) { this.name = name; started = tick; until = tick + duration; }
        final void run(Player p) { if (!initialized) { initialized = true; init(p); } if (!done) tick(p); }
        /** Backpack set-up; runs on the first tick, never during planning. */
        void init(Player p) { }
        abstract void tick(Player p);
        void stop(Player p) { }
        boolean expired() { return tick >= until; }
        /** Where a player doing this would plausibly already be standing when they log in. */
        WorldTile startTile() { return null; }
    }

    /** Standing at a bank, the Grand Exchange, a hangout, or simply AFK somewhere. */
    final class Idle extends Activity {
        final Mode mode; final Native950LiveCity.Site site; WorldTile spot; boolean arrived; int nextBank, nextShift;
        Idle(Mode mode, Native950LiveCity.Site site, WorldTile spot, int duration) {
            super(mode == Mode.GE ? "grand exchange" : mode == Mode.BANK ? "bank" : mode == Mode.AFK ? "afk" : "hangout", duration);
            this.mode = mode; this.site = site; this.spot = spot != null ? spot : spot(site);
            nextBank = tick + 5 + random.nextInt(40); nextShift = tick + 150 + random.nextInt(500);
        }
        @Override WorldTile startTile() { return spot; }
        @Override void tick(Player p) {
            if (spot == null) { done = true; return; }
            if (!arrived) {
                if (go(spot, 0)) { arrived = true; if (mode != Mode.AFK && random.nextInt(4) == 0) faceService(p); }
                else if (mover.failed) done = true;
                return;
            }
            if (expired() && conversation == null && !speaking()) { done = true; return; }
            if ((mode == Mode.BANK || mode == Mode.GE) && tick >= nextBank && !p.hasWalkSteps()) {
                nextBank = tick + 40 + random.nextInt(260);
                faceService(p);
                if (random.nextInt(100) < 6 + persona.fashion * 10) swapGear();
            }
            if (mode != Mode.AFK && tick >= nextShift && conversation == null) {
                nextShift = tick + 200 + random.nextInt(600);
                WorldTile other = spot(site);
                if (other != null && dist(other, spot) <= 6) { spot = other; arrived = false; }
            }
            if (mode != Mode.AFK && conversation == null && persona.social > 0.25 && random.nextInt(3000) < 1 + persona.social * 4)
                population.startConversation(Native950LiveBrain.this);
            else if (mode != Mode.AFK && conversation == null && leader != null && random.nextInt(500) == 0)
                population.startConversation(Native950LiveBrain.this, leader);
        }
        private void faceService(Player p) {
            if (site == null) return;
            if (!site.objects.isEmpty()) {
                WorldObject nearest = null;
                for (WorldObject o : site.objects) if (nearest == null || dist(p, o) < dist(p, nearest)) nearest = o;
                if (nearest != null && dist(p, nearest) <= 2) p.setNextFaceWorldTile(new WorldTile(nearest));
            } else if (mode == Mode.GE || site.kind == Native950LiveCity.Kind.BANKER) {
                NPC clerk = null;
                for (NPC npc : population.siteNpcs(site)) if (clerk == null || dist(p, npc) < dist(p, clerk)) clerk = npc;
                if (clerk != null && dist(p, clerk) <= 4) p.setNextFaceEntity(clerk);
            }
        }
    }

    /** Changing outfit at the bank: another wearable layout for the same account. */
    void swapGear() {
        Player p = me();
        int[] next = Native950LiveGear.loadout(persona, random);
        boolean changed = false;
        for (int slot = 0; slot < next.length && slot < Native950LiveGear.SLOTS; slot++) {
            int current = p.getEquipment().getItems().get(slot) == null ? 0 : p.getEquipment().getItems().get(slot).getId();
            if (current == next[slot]) continue;
            p.getEquipment().getItems().set(slot, next[slot] > 0 ? new Item(next[slot], slot == Native950LiveGear.AMMO ? Native950LiveGear.AMMO_STACK : 1) : null);
            changed = true;
        }
        if (changed) { outfit = next; gearSwaps++; }
    }

    /** Visiting shops, townsfolk and landmarks, pausing at each like someone reading a dialogue. */
    final class Errand extends Activity {
        final List<Native950LiveCity.Site> stops = new ArrayList<>();
        int index, waitUntil = -1, resolvedFor = -1; NPC talking; WorldTile goalTile;
        Errand(int count) {
            super("errand", 3000);
            for (int i = 0; i < count; i++) {
                int roll = random.nextInt(10);
                Native950LiveCity.Site s = city.pick(roll < 4 ? Native950LiveCity.Kind.SHOP : roll < 7 ? Native950LiveCity.Kind.VISIT : Native950LiveCity.Kind.LANDMARK, random);
                if (s != null && !stops.contains(s)) stops.add(s);
            }
            topic = Native950LiveChat.Topic.SHOP;
        }
        @Override WorldTile startTile() { return stops.isEmpty() ? null : spot(stops.get(0)); }
        @Override void tick(Player p) {
            if (index >= stops.size()) { done = true; return; }
            Native950LiveCity.Site stop = stops.get(index);
            if (waitUntil >= 0) {
                if (tick < waitUntil) { if (talking != null && !talking.hasFinished()) p.setNextFaceEntity(talking); return; }
                waitUntil = -1; talking = null; index++; p.setNextFaceEntity(null);
                if (stop.kind == Native950LiveCity.Kind.SHOP && random.nextInt(8) == 0 && persona.chatty > 0.3) say(Native950LiveChat.line(Native950LiveChat.Topic.SHOP, random));
                return;
            }
            if (resolvedFor != index) {
                resolvedFor = index; talking = null;
                if (stop.kind == Native950LiveCity.Kind.SHOP || stop.kind == Native950LiveCity.Kind.VISIT)
                    for (NPC npc : population.siteNpcs(stop)) { talking = npc; break; }
                goalTile = talking != null ? beside(talking) : spot(stop);
                if (goalTile == null) goalTile = spot(stop);
            }
            if (talking != null && (talking.hasFinished() || talking.isDead())) talking = null;
            if (talking != null && dist(talking, goalTile) > 3) { WorldTile moved = beside(talking); if (moved != null) goalTile = moved; }
            WorldTile goal = goalTile;
            if (goal == null) { index++; return; }
            if (go(goal, talking != null ? 0 : 2)) {
                waitUntil = tick + (talking != null ? 8 + random.nextInt(30) : 3 + random.nextInt(12));
                if (talking != null) p.setNextFaceEntity(talking);
            } else if (mover.failed) { mover.reset(); index++; }
        }
    }

    /** Woodcutting, mining or fishing at a site, banking full backpacks at the city's bank. */
    final class Gather extends Activity {
        final Native950LiveCity.Site site; final Native950LiveCity.Kind kind;
        int phase, waitUntil, fails, tool, bait; boolean lastTrip; WorldTile workSpot; BankRun run;
        Gather(Native950LiveCity.Site site, int duration) {
            super(site.kind == Native950LiveCity.Kind.TREES ? "woodcutting" : site.kind == Native950LiveCity.Kind.ROCKS ? "mining"
                    : site.kind == Native950LiveCity.Kind.FLAX ? "picking flax" : "fishing", duration);
            this.site = site; this.kind = site.kind; skill = kind == Native950LiveCity.Kind.FLAX ? Skills.FARMING : site.skill;
            topic = kind == Native950LiveCity.Kind.TREES ? Native950LiveChat.Topic.WOODCUT : kind == Native950LiveCity.Kind.ROCKS ? Native950LiveChat.Topic.MINE
                    : kind == Native950LiveCity.Kind.FLAX ? Native950LiveChat.Topic.FLAX : Native950LiveChat.Topic.FISH;
            workSpot = spot(site);
        }
        @Override void init(Player p) { equipTools(); }
        private void equipTools() {
            if (kind == Native950LiveCity.Kind.TREES) tool = bestHatchet();
            else if (kind == Native950LiveCity.Kind.ROCKS) tool = bestPickaxe(); else if (kind == Native950LiveCity.Kind.FLAX) { tool = 0; return; }
            else { tool = 307; bait = 313; }
            if (count(tool) == 0) give(tool, 1);
            if (bait > 0 && count(bait) < 50) give(bait, 400);
        }
        @Override WorldTile startTile() { return workSpot; }
        @Override void tick(Player p) {
            if (phase == 2) {
                if (run == null) run = new BankRun();
                if (run.tick(p, () -> depositKeeping(tool, bait, 590, 307, 313, 303, 309, 314, 311, 301))) { run = null; phase = 0; if (lastTrip) done = true; }
                else if (run.failed) done = true;
                return;
            }
            if (phase == 0) {
                if (go(workSpot, 3)) phase = 1;
                else if (mover.failed) done = true;
                return;
            }
            if (p.getActionManager().getAction() != null) { actionsTick(); return; }
            if (p.hasWalkSteps() || tick < waitUntil) return;
            if (full()) { phase = 2; return; }
            if (expired()) { if (me().getInventory().getFreeSlots() < 24) { lastTrip = true; phase = 2; } else done = true; return; }
            if (random.nextInt(100) < 3 + (int) (persona.afk * 6)) { waitUntil = tick + 4 + random.nextInt(30); return; }
            if (kind == Native950LiveCity.Kind.FISH) { fish(p); return; }
            if (kind == Native950LiveCity.Kind.FLAX) { flax(p); return; }
            List<WorldObject> live = new ArrayList<>();
            for (WorldObject o : site.objects) if (kind == Native950LiveCity.Kind.TREES ? Native950Woodcutting.current(o) : Native950Mining.current(o)) live.add(o);
            if (live.isEmpty()) { waitUntil = tick + 10 + random.nextInt(20); if (++fails > 20) done = true; return; }
            live.sort((x, y) -> Integer.compare(dist(p, x), dist(p, y)));
            WorldObject target = live.get(random.nextInt(Math.min(3, live.size())));
            boolean reach = kind == Native950LiveCity.Kind.TREES ? Native950Woodcutting.inReach(p, target) : Native950Mining.inReach(p, target);
            if (!reach) { if (!api().approach(target)) { if (++fails > 25) done = true; waitUntil = tick + 3; } return; }
            boolean started = kind == Native950LiveCity.Kind.TREES ? Native950Woodcutting.start(p, target) : Native950Mining.start(p, target);
            if (started) { actions++; fails = 0; } else { if (++fails > 25) done = true; waitUntil = tick + 2 + random.nextInt(5); }
        }
        private int fishOption = -1;
        private NPC fishSpot;
        private void fish(Player p) {
            // Keep working one spot; pick another (and the matching tool) when it moves or refuses this level.
            if (fishSpot == null || fishSpot.hasFinished() || fishSpot.isDead() || !Native950Fishing.isFishingSpot(fishSpot, fishOption)) {
                fishSpot = null;
                List<NPC> spots = population.siteNpcs(site);
                java.util.Collections.shuffle(spots, random);
                for (NPC npc : spots) for (int o = 1; o <= 5 && fishSpot == null; o++) {
                    if (!Native950Fishing.isFishingSpot(npc, o)) continue;
                    String method = npc.getNative950MenuOption(o);
                    int need = fishingLevel(method);
                    if (persona.level(Skills.FISHING) < need) continue;
                    fishSpot = npc; fishOption = o;
                }
                if (fishSpot == null) { waitUntil = tick + 15; if (++fails > 20) done = true; return; }
                fishingTools(fishSpot.getNative950MenuOption(fishOption));
            }
            if (dist(p, fishSpot) > 1) { if (!api().approach(fishSpot)) { fishSpot = null; if (++fails > 25) done = true; } return; }
            if (Native950Fishing.start(p, fishSpot, fishOption)) { actions++; fails = 0; } else { fishSpot = null; if (++fails > 25) done = true; waitUntil = tick + 3; }
        }
        private int fishingLevel(String method) {
            if (method == null) return 99;
            switch (method.toLowerCase(java.util.Locale.ROOT)) { case "net": return 1; case "bait": return 5; case "lure": return 20; case "harpoon": return 35; case "cage": return 40; default: return 60; }
        }
        private void fishingTools(String method) {
            String m = method == null ? "" : method.toLowerCase(java.util.Locale.ROOT);
            int[] tools = m.equals("net") ? new int[]{303} : m.equals("lure") ? new int[]{309, 314} : m.equals("harpoon") ? new int[]{311} : m.equals("cage") ? new int[]{301} : new int[]{307, 313};
            for (int id : tools) if (count(id) == 0) give(id, id == 313 || id == 314 ? 400 : 1);
            tool = tools[0]; bait = tools.length > 1 ? tools[1] : 0;
        }
        private void flax(Player p) {
            List<WorldObject> live = new ArrayList<>();
            for (WorldObject o : site.objects) if (Native950Mining.current(o)) live.add(o);
            if (live.isEmpty()) { waitUntil = tick + 8 + random.nextInt(10); if (++fails > 20) done = true; return; }
            live.sort((x, y) -> Integer.compare(dist(p, x), dist(p, y)));
            WorldObject target = live.get(random.nextInt(Math.min(4, live.size())));
            if (!Native950Mining.inReach(p, target)) { if (!api().approach(target)) { if (++fails > 25) done = true; waitUntil = tick + 2; } return; }
            int option = -1;
            String[] options = target.getDefinitions().options;
            for (int i = 0; options != null && i < Math.min(5, options.length); i++) if ("Pick".equalsIgnoreCase(options[i])) option = i + 1;
            String refusal = option < 1 ? "no pick" : Native950Pickables.use(p, target, option);
            if (refusal == null) { actions++; fails = 0; } else { if (++fails > 25) done = true; waitUntil = tick + 2; }
        }
        private void actionsTick() { }
    }

    /** Walk to the nearest bank, "open" it for a moment, run the transaction, linger briefly. */
    final class BankRun {
        Native950LiveCity.Site bank; WorldTile stand; int phase, waitUntil; boolean failed;
        boolean tick(Player p, Runnable transaction) {
            if (bank == null) {
                bank = city.nearestBank(p);
                if (bank == null) bank = city.nearest(Native950LiveCity.Kind.GE, p);
                if (bank == null) { failed = true; return false; }
                stand = spot(bank);
            }
            if (phase == 0) {
                if (go(stand, 0)) { phase = 1; waitUntil = tick + 2 + random.nextInt(4); faceBank(p); }
                else if (mover.failed) { mover.reset(); stand = spot(bank); if (++attempts > 3) failed = true; }
                return false;
            }
            if (tick < waitUntil) return false;
            if (phase == 1) { transaction.run(); phase = 2; waitUntil = tick + 1 + random.nextInt(4); return false; }
            return true;
        }
        int attempts;
        private void faceBank(Player p) {
            WorldObject nearest = null;
            for (WorldObject o : bank.objects) if (nearest == null || dist(p, o) < dist(p, nearest)) nearest = o;
            if (nearest != null) p.setNextFaceWorldTile(new WorldTile(nearest));
            else for (NPC npc : population.siteNpcs(bank)) { if (dist(p, npc) <= 3) { p.setNextFaceEntity(npc); break; } }
        }
    }

    Native950Production.Recipe smeltRecipe() {
        int level = persona.level(Skills.SMITHING);
        int[][] bars = {{2363, 85}, {2361, 70}, {2359, 50}, {2357, 40}, {2353, 30}, {2355, 20}, {2351, 15}, {2349, 1}};
        List<Native950Production.Recipe> fit = new ArrayList<>();
        for (int[] bar : bars) if (level >= bar[1]) { Native950Production.Recipe r = recipeFor(Native950Smelting.recipes(), bar[0]); if (r != null && r.level <= level) fit.add(r); }
        return fit.isEmpty() ? null : fit.get(random.nextInt(Math.min(3, fit.size())));
    }
    Native950Production.Recipe smithRecipe() {
        int level = persona.level(Skills.SMITHING);
        List<Native950Production.Recipe> fit = new ArrayList<>();
        for (Native950Production.Recipe r : Native950Smithing.recipes()) {
            if (r.level > level || r.level < level - 30 || r.gated()) continue;
            boolean bars = true;
            for (Item in : r.consumed()) { String n = Native950Production.name(in.getId()); if (n == null || !n.toLowerCase().endsWith(" bar")) bars = false; }
            if (bars && r.consumed().length == 1 && r.consumed()[0].getAmount() <= 5) fit.add(r);
        }
        fit.sort((x, y) -> Integer.compare(y.level, x.level));
        return fit.isEmpty() ? null : fit.get(random.nextInt(Math.min(6, fit.size())));
    }
    static Native950Production.Recipe recipeFor(List<Native950Production.Recipe> rows, int output) {
        for (Native950Production.Recipe r : rows) for (Item i : r.produced()) if (i.getId() == output) return r;
        return null;
    }

    /** Smelting at a furnace, smithing at an anvil or cooking on a range, banking between batches. */
    final class Produce extends Activity {
        static final int SMELT = 0, SMITH = 1, COOK = 2;
        final Native950LiveCity.Site station; final int type;
        Native950Production.Recipe recipe; int rawId, phase, waitUntil, fails, batches;
        BankRun run; WorldTile workSpot; boolean working;
        Produce(Native950LiveCity.Site station, int type, int duration) {
            super(type == SMELT ? "smelting" : type == SMITH ? "smithing" : "cooking", duration);
            this.station = station; this.type = type;
            skill = type == COOK ? Skills.COOKING : Skills.SMITHING;
            topic = type == COOK ? Native950LiveChat.Topic.COOK : Native950LiveChat.Topic.SMITH;
            if (type == SMELT) recipe = smeltRecipe();
            else if (type == SMITH) recipe = smithRecipe();
            else { int level = persona.level(Skills.COOKING); rawId = level >= 80 ? 383 : level >= 62 ? 7944 : level >= 40 ? 377 : level >= 25 ? 331 : level >= 15 ? 335 : 317; }
            workSpot = spot(station);
        }
        @Override WorldTile startTile() { return workSpot; }
        @Override void init(Player p) { if (type == SMITH && count(2347) == 0) give(2347, 1); }
        @Override void tick(Player p) {
            if ((type != COOK && recipe == null) || station.objects.isEmpty()) { done = true; return; }
            if (phase == 0) { // bank: put away products, take the next batch
                if (run == null) run = new BankRun();
                if (run.tick(p, this::restock)) { run = null; phase = expired() ? 3 : 1; }
                else if (run.failed) done = true;
                return;
            }
            if (phase == 3) { done = true; return; }
            if (p.getActionManager().getAction() != null) { working = true; return; }
            if (p.hasWalkSteps() || tick < waitUntil) return;
            if (working) { working = false; batches++; }
            if (!hasInputs(p)) { phase = 0; return; }
            WorldObject best = null;
            for (WorldObject o : station.objects) if (Native950Mining.current(o) && (best == null || dist(p, o) < dist(p, best))) best = o;
            if (best == null) { done = true; return; }
            boolean reach = type == SMELT ? Native950Smelting.inReach(p, best) : type == SMITH ? Native950Smithing.inReach(p, best) : dist(p, best) <= 1;
            if (!reach) { if (!api().approach(best)) { if (++fails > 12) done = true; waitUntil = tick + 3; } return; }
            boolean started;
            try {
                started = type == SMELT ? Native950Smelting.start(p, best, recipe, 28) : type == SMITH ? Native950Smithing.startStation(p, best, recipe, 28)
                        : Native950Cooking.start(p, best, rawId, 28);
            } catch (RuntimeException refused) { started = false; }
            if (started) { actions++; fails = 0; } else if (++fails > 8) done = true; else waitUntil = tick + 2 + random.nextInt(4);
        }
        private boolean hasInputs(Player p) {
            if (type == COOK) return count(rawId) > 0;
            for (Item in : recipe.consumed()) if (count(in.getId()) < in.getAmount()) return false;
            return true;
        }
        private void restock() {
            depositKeeping(2347, 590);
            if (type == COOK) { give(rawId, 26); return; }
            int per = 0; for (Item in : recipe.consumed()) per += in.getAmount();
            int sets = Math.max(1, Math.min(27, 26 / Math.max(1, per)));
            for (Item in : recipe.consumed()) give(in.getId(), in.getAmount() * sets);
            for (int toolId : recipe.tools()) if (count(toolId) == 0) give(toolId, 1);
        }
    }

    /** Fletching or crafting while standing at a bank booth, the classic bank-skilling loop. */
    final class BankCraft extends Activity {
        Native950Production.Recipe recipe; boolean crafting; Native950LiveCity.Site bank; WorldTile stand; int phase, waitUntil, fails;
        BankCraft(int duration) {
            super("bank skilling", duration);
            bank = city.pickBank(random);
            stand = spot(bank);
            crafting = random.nextBoolean();
            recipe = crafting ? craftRecipe() : fletchRecipe();
            if (recipe == null) { crafting = !crafting; recipe = crafting ? craftRecipe() : fletchRecipe(); }
            skill = crafting ? Skills.CRAFTING : Skills.FLETCHING;
            topic = Native950LiveChat.Topic.CRAFT;
        }
        @Override WorldTile startTile() { return stand; }
        @Override void tick(Player p) {
            if (recipe == null || stand == null) { done = true; return; }
            if (phase == 0) { if (go(stand, 0)) { phase = 1; waitUntil = tick + 2 + random.nextInt(3); } else if (mover.failed) done = true; return; }
            if (p.getActionManager().getAction() != null || tick < waitUntil) return;
            if (phase == 1) { // bank
                if (expired()) { depositKeeping(590); done = true; return; }
                depositKeeping(590);
                int per = 0; for (Item in : recipe.consumed()) per += in.getAmount();
                int sets = Math.max(1, Math.min(27, (27 - recipe.tools().length) / Math.max(1, per)));
                for (Item in : recipe.consumed()) give(in.getId(), in.getAmount() * sets);
                for (int toolId : recipe.tools()) give(toolId, 1);
                phase = 2; waitUntil = tick + 1 + random.nextInt(3);
                return;
            }
            String refusal = recipe.refusal(p);
            if (refusal != null) { phase = 1; if (++fails > 6) done = true; return; }
            boolean started;
            try { started = p.getActionManager().setAction(crafting ? new Native950CraftingAction(recipe, 28) : new Native950ProductionAction(recipe, 28)); }
            catch (RuntimeException refused) { started = false; }
            if (started) { actions++; phase = 1; waitUntil = tick + 2; } else if (++fails > 6) done = true;
        }
    }
    Native950Production.Recipe fletchRecipe() {
        int level = persona.level(Skills.FLETCHING);
        int[][] products = {{70, 85}, {72, 80}, {66, 70}, {68, 65}, {62, 55}, {64, 50}, {58, 40}, {60, 35}, {56, 25}, {54, 20}, {48, 10}, {50, 5}, {52, 1}};
        for (int[] row : products) if (level >= row[1] && random.nextInt(3) != 0) { Native950Production.Recipe r = recipeFor(Native950FletchingRecipes.rows(), row[0]); if (r != null && r.level <= level) return r; }
        return recipeFor(Native950FletchingRecipes.rows(), 52);
    }
    Native950Production.Recipe craftRecipe() {
        int level = persona.level(Skills.CRAFTING);
        int[][] products = {{1615, 55}, {1601, 43}, {1603, 34}, {1605, 27}, {1607, 20}, {1129, 14}, {1061, 7}, {1059, 1}, {1919, 1}};
        for (int[] row : products) if (level >= row[1] && random.nextInt(3) != 0) { Native950Production.Recipe r = recipeFor(Native950Crafting.recipes(), row[0]); if (r != null && r.level <= level) return r; }
        return recipeFor(Native950Crafting.recipes(), 1059);
    }

    /** Training on the city's monsters with food in the backpack. */
    final class Fight extends Activity {
        final Native950LiveCity.Site site; int phase, waitUntil, fails, food; NPC target; WorldTile workSpot; BankRun run; boolean announced;
        Fight(Native950LiveCity.Site site, int duration) {
            super("combat", duration);
            this.site = site; food = foodFor(); workSpot = spot(site);
            topic = Native950LiveChat.Topic.COMBAT;
            skill = persona.style == Native950LivePersona.Style.MELEE ? Skills.STRENGTH : persona.style == Native950LivePersona.Style.RANGED ? Skills.RANGE
                    : persona.style == Native950LivePersona.Style.MAGIC ? Skills.MAGIC : 28;
        }
        @Override void init(Player p) {
            if (count(food) < 6) give(food, 10);
            // Wands, orbs and most staffs cast the default air spell from the backpack's runes.
            if (persona.style == Native950LivePersona.Style.MAGIC && count(556) < 500) { give(556, 5000); give(558, 2000); give(562, 2000); give(560, 1000); give(565, 1000); }
            population.combatReady(Native950LiveBrain.this);
        }
        @Override WorldTile startTile() { return workSpot; }
        @Override void tick(Player p) {
            if (phase == 2) {
                if (run == null) run = new BankRun();
                if (run.tick(p, () -> { depositKeeping(590); give(food, 12); })) { run = null; phase = expired() ? 3 : 0; }
                else if (run.failed) done = true;
                return;
            }
            if (phase == 3) { done = true; return; }
            if (phase == 0) { if (go(workSpot, 4)) phase = 1; else if (mover.failed) done = true; return; }
            eatIfHurt(p, 0.5);
            NPC engaged = population.world().nativeCombat().engagedTarget(p);
            if (engaged != null) { target = engaged; return; }
            if (target != null) { if (target.isDead() || target.hasFinished()) kills++; target = null; waitUntil = tick + 1 + random.nextInt(4); }
            if (p.hasWalkSteps() || tick < waitUntil) return;
            if (expired() || (!hasFood(p) && p.getHitpoints() < p.getMaxHitpoints() * 0.6)) { phase = hasFood(p) || expired() ? 3 : 2; if (phase == 3 && !expired()) phase = 2; return; }
            List<NPC> live = population.siteNpcs(site);
            live.sort((x, y) -> Integer.compare(dist(p, x), dist(p, y)));
            int tried = 0;
            for (NPC npc : live) {
                if (tried++ >= 4) break;
                String refusal;
                try { refusal = api().attack(npc); } catch (RuntimeException e) { refusal = "error"; }
                if (refusal == null) { target = npc; actions++; fails = 0; return; }
            }
            if (++fails > 30) done = true; else waitUntil = tick + 3 + random.nextInt(6);
        }
        @Override void stop(Player p) { try { api().cancelActions(); } catch (RuntimeException ignored) { } }
    }

    /** Pickpocketing townsfolk or stealing from market stalls. */
    final class Thieve extends Activity {
        final Native950LiveCity.Site site; final boolean stalls; int phase, waitUntil, fails, food; WorldTile workSpot; BankRun run;
        Thieve(Native950LiveCity.Site site, boolean stalls, int duration) {
            super(stalls ? "stall thieving" : "pickpocketing", duration);
            this.site = site; this.stalls = stalls; skill = Skills.THIEVING; topic = Native950LiveChat.Topic.THIEVE;
            food = foodFor(); workSpot = spot(site);
        }
        @Override void init(Player p) { if (!stalls && count(food) < 4) give(food, 8); }
        @Override WorldTile startTile() { return workSpot; }
        @Override void tick(Player p) {
            if (phase == 2) {
                if (run == null) run = new BankRun();
                if (run.tick(p, () -> { depositKeeping(590); if (!stalls) give(food, 8); })) { run = null; phase = expired() ? 3 : 0; }
                else if (run.failed) done = true;
                return;
            }
            if (phase == 3) { done = true; return; }
            if (phase == 0) { if (go(workSpot, 3)) phase = 1; else if (mover.failed) done = true; return; }
            if (p.isLocked() || p.getActionManager().getAction() != null || p.hasWalkSteps() || tick < waitUntil) return;
            if (!stalls) eatIfHurt(p, 0.5);
            if (full()) { phase = 2; return; }
            if (expired()) { phase = 3; return; }
            if (!stalls && !hasFood(p) && p.getHitpoints() < p.getMaxHitpoints() * 0.5) { phase = 2; return; }
            if (stalls) {
                WorldObject best = null;
                for (WorldObject o : site.objects) if (Native950Mining.current(o) && (best == null || dist(p, o) < dist(p, best))) best = o;
                if (best == null) { waitUntil = tick + 8; if (++fails > 15) done = true; return; }
                int option = Native950Thieving.isStall(best, 2) ? 2 : 1;
                if (dist(p, best) > 1 || !Native950Mining.inReach(p, best)) { if (!api().approach(best)) { if (++fails > 15) done = true; } return; }
                if (Native950Thieving.startStall(p, best, option)) { actions++; fails = 0; } else { if (++fails > 15) done = true; waitUntil = tick + 3 + random.nextInt(5); }
                return;
            }
            NPC best = null; int option = -1;
            for (NPC npc : population.siteNpcs(site)) for (int o = 1; o <= 5; o++)
                if (Native950Thieving.isPickpocket(npc, o) && (best == null || dist(p, npc) < dist(p, best))) { best = npc; option = o; }
            if (best == null) { waitUntil = tick + 10; if (++fails > 15) done = true; return; }
            if (dist(p, best) > 1) { if (!api().approach(best)) { if (++fails > 15) done = true; } return; }
            if (Native950Thieving.startPickpocket(p, best, option)) { actions++; fails = 0; } else { if (++fails > 15) done = true; waitUntil = tick + 2 + random.nextInt(4); }
        }
    }

    /**
     * Bank skilling at a portables hub (Fort Forinthry): cook on a portable range, cut gems beside a portable
     * crafter or fletch beside a portable fletcher, deploying a station when none is up, banking at the
     * hub's banker in between. Stations last five minutes and anyone may use them, exactly as deployed by players.
     */
    final class Portables extends Activity {
        static final int RANGE = 0, CRAFTER = 1, FLETCHER = 2;
        final Native950LiveCity.Site site; final int mode; int phase, waitUntil, fails, rawId;
        Native950Production.Recipe recipe; BankRun run; WorldObject station; WorldTile standing;
        Portables(Native950LiveCity.Site site, int duration) {
            super("portables", duration);
            this.site = site;
            int roll = random.nextInt(100), cooking = persona.level(Skills.COOKING);
            mode = roll < 50 ? RANGE : roll < 75 ? CRAFTER : FLETCHER;
            if (mode == RANGE) { skill = Skills.COOKING; topic = Native950LiveChat.Topic.PORTABLES; rawId = cooking >= 80 ? 383 : cooking >= 62 ? 7944 : cooking >= 40 ? 377 : cooking >= 25 ? 331 : 335; }
            else if (mode == CRAFTER) { skill = Skills.CRAFTING; topic = Native950LiveChat.Topic.PORTABLES; recipe = craftRecipe(); }
            else { skill = Skills.FLETCHING; topic = Native950LiveChat.Topic.PORTABLES; recipe = fletchRecipe(); }
            standing = deploySpot();
        }
        @Override WorldTile startTile() { return standing; }
        /** A stand of the site at least two tiles from every bank, so stations never wall off the chest. */
        private WorldTile deploySpot() {
            for (int attempt = 0; attempt < 8; attempt++) {
                WorldTile t = spot(site);
                if (t != null && clearOfBanks(t)) return t;
            }
            return spot(site);
        }
        private boolean clearOfBanks(WorldTile t) {
            for (Native950LiveCity.Site bank : city.banks()) for (WorldObject o : bank.objects)
                if (o.getPlane() == t.getPlane() && Math.max(Math.abs(o.getX() - t.getX()), Math.abs(o.getY() - t.getY())) < 2) return false;
            return true;
        }
        private int[] ids() { return mode == RANGE ? new int[]{89768} : mode == CRAFTER ? new int[]{106594, 106595, 106596, 106597} : new int[]{106598, 106599, 106600}; }
        private WorldObject liveStation(Player p) {
            WorldObject best = null;
            for (WorldObject o : Native950ProductionPortables.live()) {
                boolean match = false; for (int id : ids()) if (o.getId() == id) match = true;
                if (!match || o.getPlane() != p.getPlane() || Math.max(Math.abs(o.getX() - site.x), Math.abs(o.getY() - site.y)) > site.radius + 4) continue;
                if (Native950ProductionPortables.remaining(o) < 30) continue;
                if (best == null || dist(p, o) < dist(p, best)) best = o;
            }
            return best;
        }
        private boolean deploy(Player p) {
            if (World.getObjectWithType(new WorldTile(p), 10) != null || !clearOfBanks(new WorldTile(p))) return false;
            int item = mode == RANGE ? 31042 : mode == CRAFTER ? 35226 : 35227;
            give(item, 1);
            for (int slot = 0; slot < 28; slot++) {
                Item held = p.getInventory().getItem(slot);
                if (held == null || held.getId() != item) continue;
                WorldObject placed;
                try {
                    placed = mode == RANGE ? Native950CookingBoosts.deploy(p, slot, item) : mode == CRAFTER ? Native950PortableCrafter.deploy(p, slot, item) : Native950PortableFletcher.deploy(p, slot);
                } catch (RuntimeException refused) { placed = null; }
                if (placed != null) { population.portablesDeployed++; api().animate(827); return true; }
                p.getInventory().getItems().set(slot, null);
                return false;
            }
            return false;
        }
        @Override void tick(Player p) {
            if ((mode != RANGE && recipe == null) || site.stands.isEmpty()) { done = true; return; }
            if (phase == 0) { // bank: put away the batch, take the next
                if (run == null) run = new BankRun();
                if (run.tick(p, this::restock)) { run = null; phase = expired() ? 3 : 1; }
                else if (run.failed) done = true;
                return;
            }
            if (phase == 3) { done = true; return; }
            if (p.getActionManager().getAction() != null || p.hasWalkSteps() || tick < waitUntil) return;
            if (phase == 1) { // walk over to the stations
                if (go(standing, 2)) phase = 2; else if (mover.failed) done = true;
                return;
            }
            if (!hasInputs(p)) { phase = 0; return; }
            station = liveStation(p);
            if (station == null) {
                if (deploy(p)) { waitUntil = tick + 2; return; }
                standing = deploySpot(); phase = 1; if (++fails > 8) done = true; return;
            }
            if (mode == RANGE) {
                if (!Native950Mining.inReach(p, station)) { if (!api().approach(station)) { if (++fails > 10) done = true; } return; }
                boolean started;
                try { started = Native950Cooking.start(p, station, rawId, 28); } catch (RuntimeException refused) { started = false; }
                if (started) { actions++; fails = 0; } else if (++fails > 8) done = true; else waitUntil = tick + 3;
                return;
            }
            if (dist(p, station) > 2) { if (!api().approach(station)) { if (++fails > 10) done = true; } return; }
            p.setNextFaceWorldTile(new WorldTile(station));
            if (recipe.refusal(p) != null) { phase = 0; if (++fails > 6) done = true; return; }
            boolean started;
            try { started = p.getActionManager().setAction(mode == CRAFTER ? new Native950CraftingAction(recipe, 28) : new Native950ProductionAction(recipe, 28)); }
            catch (RuntimeException refused) { started = false; }
            if (started) { actions++; fails = 0; } else if (++fails > 6) done = true;
        }
        private boolean hasInputs(Player p) {
            if (mode == RANGE) return count(rawId) > 0;
            for (Item in : recipe.consumed()) if (count(in.getId()) < in.getAmount()) return false;
            return true;
        }
        /** Takes 27 slots of inputs: the last slot holds the portable a player withdraws with the batch when none is up. */
        private void restock() {
            depositKeeping();
            if (mode == RANGE) { give(rawId, 27); return; }
            int per = 0; for (Item in : recipe.consumed()) per += in.getAmount();
            int sets = Math.max(1, Math.min(27, (27 - recipe.tools().length) / Math.max(1, per)));
            for (Item in : recipe.consumed()) give(in.getId(), in.getAmount() * sets);
            for (int toolId : recipe.tools()) give(toolId, 1);
        }
    }

    /** Lighting a line of fires westwards from a lane start, restocking logs at the bank. */
    final class Firemake extends Activity {
        final Native950LiveCity.Site lane; final int logId; int phase, waitUntil, fails; BankRun run; WorldTile start;
        Firemake(Native950LiveCity.Site lane, int duration) {
            super("firemaking", duration);
            this.lane = lane; skill = Skills.FIREMAKING; topic = Native950LiveChat.Topic.FIREMAKE;
            int level = persona.level(Skills.FIREMAKING);
            logId = level >= 75 && random.nextBoolean() ? 1513 : level >= 60 ? 1515 : level >= 45 ? 1517 : level >= 30 ? 1519 : level >= 15 ? 1521 : 1511;
            start = spot(lane);
        }
        @Override WorldTile startTile() { return start; }
        @Override void tick(Player p) {
            if (phase == 0) {
                if (run == null) run = new BankRun();
                if (run.tick(p, () -> { depositKeeping(); give(590, 1); give(logId, 27); })) { run = null; phase = expired() ? 3 : 1; }
                else if (run.failed) done = true;
                return;
            }
            if (phase == 3) { done = true; return; }
            if (phase == 1) {
                WorldTile laneStart = new WorldTile(lane.x + random.nextInt(3) - 1, lane.y + random.nextInt(5) - 2, lane.plane);
                if (!World.isFloorFree(lane.plane, laneStart.getX(), laneStart.getY())) laneStart = start;
                if (go(laneStart, 1)) phase = 2; else if (mover.failed) done = true;
                return;
            }
            if (p.getActionManager().getAction() != null || p.hasWalkSteps() || tick < waitUntil) return;
            if (count(logId) == 0) { phase = 0; return; }
            if (dist(p, lane.centre()) > 22) { phase = 1; return; }
            boolean started;
            try { started = p.getActionManager().setAction(new Firemaking(Log.forId(logId))); } catch (RuntimeException e) { started = false; }
            if (started) { actions++; fires++; fails = 0; waitUntil = tick + 2; }
            else {
                waitUntil = tick + 2;
                if (++fails > 3) { WorldTile side = new WorldTile(p.getX() + random.nextInt(5) - 2, p.getY() + (random.nextBoolean() ? 2 : -2), p.getPlane()); api().walkTo(side); }
                if (fails > 10) done = true;
            }
        }
    }

    /** The same thing a friend is doing, at the same place, when this account can. */
    private Activity mirror(Activity a) {
        int focus = (int) (persona.focus * 900) + 150;
        if (a instanceof Gather) { Native950LiveCity.Site s = ((Gather) a).site; if (s.skill < 0 || persona.level(s.skill) >= s.level) return new Gather(s, focus); }
        if (a instanceof Fight) return new Fight(((Fight) a).site, focus);
        if (a instanceof Thieve) { Thieve t = (Thieve) a; if (persona.level(Skills.THIEVING) >= t.site.level) return new Thieve(t.site, t.stalls, focus); }
        if (a instanceof Firemake) return new Firemake(((Firemake) a).lane, focus);
        if (a instanceof Portables) return new Portables(((Portables) a).site, focus);
        if (a instanceof Produce) { Produce pr = (Produce) a, copy = new Produce(pr.station, pr.type, focus); if (copy.type == Produce.COOK || copy.recipe != null) return copy; }
        if (a instanceof BankCraft && ((BankCraft) a).bank != null) { BankCraft copy = new BankCraft(focus); if (copy.recipe != null) { copy.bank = ((BankCraft) a).bank; copy.stand = spot(copy.bank); return copy; } }
        if (a instanceof Idle) { Idle i = (Idle) a; if (i.mode != Mode.AFK && i.site != null) return new Idle(i.mode, i.site, near(i.spot), duration(200, 900)); }
        if (a instanceof Travel && !((Travel) a).away && persona.mayVisit(((Travel) a).dest.id)) return new Travel(((Travel) a).dest, false);
        if (a instanceof AtEvent) { AtEvent at = (AtEvent) a; if (at.event.live() && at.phase < AtEvent.WRAP && at.event.suits(this)) return new AtEvent(at.event, attention()); }
        return null;
    }
    // ------------------------------------------------------------------ world events (Native950LiveEvents)

    /** The best hatchet this persona can use (the woodcutting tables, at most the level-90 tier). */
    int bestHatchet() {
        Native950WoodcuttingTables.Hatchet best = null;
        for (Native950WoodcuttingTables.Hatchet h : Native950WoodcuttingTables.hatchets())
            if (h.level <= persona.level(Skills.WOODCUTTING) && Native950Woodcutting.itemEntry(h.itemId) != null && Native950Woodcutting.animation(h) >= 0 && h.level <= 90 && (best == null || h.level > best.level)) best = h;
        return best == null ? 1351 : best.itemId;
    }
    /** The best pickaxe this persona can use. */
    int bestPickaxe() {
        Native950Mining.PickaxeDef best = null;
        for (Native950Mining.PickaxeDef pick : Native950Mining.PICKAXES)
            if (pick.level <= persona.level(Skills.MINING) && pick.level <= 90 && Native950Mining.animation(pick) >= 0 && (best == null || pick.level > best.level)) best = pick;
        return best == null ? 1265 : best.itemId;
    }
    /** Food, runes for the default spell, and the Revolution bar, as for training. */
    void prepareFight(int foodCount) {
        int food = foodFor();
        if (me().getInventory().getFreeSlots() < foodCount && count(food) < foodCount / 2) depositKeeping(556, 558, 562, 560, 565, 590);
        if (count(food) < foodCount / 2) give(food, foodCount);
        if (persona.style == Native950LivePersona.Style.MAGIC && count(556) < 500) { give(556, 5000); give(558, 2000); give(562, 2000); give(560, 1000); give(565, 1000); }
        population.combatReady(this);
    }
    /** One combat decision at an event: eat, keep an engaged target, otherwise attack the nearest target that accepts it. */
    void fightAmong(Player p, AtEvent at, List<NPC> targets) {
        eatIfHurt(p, 0.5);
        NPC engaged = population.world().nativeCombat().engagedTarget(p);
        if (engaged != null && !engaged.isDead() && !engaged.hasFinished()) { at.idle = 0; return; }
        if (p.hasWalkSteps() || tick < at.waitUntil) return;
        if (!hasFood(p) && p.getHitpoints() < p.getMaxHitpoints() * 0.4) { at.leaveSoon(); return; }
        if (targets.isEmpty()) { at.waitUntil = tick + 5 + random.nextInt(6); if (++at.idle > 40) at.leaveSoon(); return; }
        targets.sort((x, y) -> Integer.compare(dist(p, x), dist(p, y)));
        int tried = 0;
        for (NPC npc : targets) {
            if (tried++ >= 5) break;
            String refusal;
            try { refusal = api().attack(npc); } catch (RuntimeException e) { refusal = "error"; }
            if (refusal == null) { actions++; at.fails = 0; at.idle = 0; return; }
        }
        at.waitUntil = tick + 3 + random.nextInt(5);
        if (++at.fails > 40) at.leaveSoon();
    }

    /** How long this persona stays at an event before drifting off (9-45 minutes). */
    int attention() { return 900 + (int) (persona.focus * 2400) + random.nextInt(900); }
    /** Free to answer a call: not leaving, travelling, at another event, talking, or mid-teleport. */
    boolean free() {
        Player p = me();
        return !leaving && !logoutRequested && deathTick < 0 && conversation == null && !homeBound && !(activity instanceof Travel)
                && !(activity instanceof Leave) && !(activity instanceof AtEvent) && !p.isDead() && !p.isLocked() && p.getNextWorldTile() == null;
    }
    boolean atEvent() { return activity instanceof AtEvent && ((AtEvent) activity).phase < AtEvent.HOME; }
    boolean attending(Native950LiveEvents.Event e) { return activity instanceof AtEvent && ((AtEvent) activity).event == e && ((AtEvent) activity).phase < AtEvent.WRAP; }
    boolean speechQuiet() { return speech.isEmpty(); }
    /** Drops what this player was doing and heads for the event. */
    boolean joinEvent(Native950LiveEvents.Event e) {
        if (!free()) return false;
        Player p = me();
        if (activity != null) activity.stop(p);
        mover.reset();
        try { api().cancelActions(); } catch (RuntimeException ignored) { }
        mirroredFrom = null;
        activity = new AtEvent(e, attention());
        activityCounts.merge(activity.name, 1, Integer::sum);
        return true;
    }

    /** Taking part in a world event: getting there (the town's paths, otherwise the D&D teleport), working it, rewards, home. */
    final class AtEvent extends Activity {
        static final int TRAVEL = 0, ARRIVING = 1, WORK = 2, WRAP = 3, HOME = 4;
        final Native950LiveEvents.Event event; final int leaveAt;
        int phase, waitUntil, fails, idle, arriveBy; WorldTile spot, arrival; boolean walking, counted, cancelPending;
        AtEvent(Native950LiveEvents.Event event, int attention) {
            super(event.name, attention + 2400);
            this.event = event; leaveAt = tick + attention; topic = event.topic; skill = event.skill;
            event.crowd.add(Native950LiveBrain.this);
        }
        @Override void init(Player p) { try { event.prepare(Native950LiveBrain.this); } catch (RuntimeException ignored) { } }
        /** The event ended: rewards, goodbyes. */
        void wrapUpSoon() { if (phase < WRAP) { phase = WRAP; waitUntil = tick + 1 + random.nextInt(8); fails = 0; } }
        /** This player has had enough (or cannot take part): stop what it is doing and go. */
        void leaveSoon() { if (phase < WRAP) { phase = WRAP; cancelPending = true; waitUntil = tick + 2 + random.nextInt(6); fails = 0; } }
        @Override void tick(Player p) {
            if (phase < WRAP && !event.live()) wrapUpSoon();
            if (phase < WRAP && tick >= leaveAt) leaveSoon();
            switch (phase) {
                case TRAVEL: travel(p); return;
                case ARRIVING:
                    if (p.isLocked() || p.getNextWorldTile() != null || p.getActionManager().getAction() != null) return; // the teleport is under way
                    if (arrival != null && p.getPlane() == arrival.getPlane() && dist(p, arrival) <= 3) arrived();
                    else if (tick > arriveBy) { if (++fails > 3) done = true; else phase = TRAVEL; }
                    return;
                case WORK: event.work(Native950LiveBrain.this, p, this); return;
                case WRAP:
                    if (cancelPending) { cancelPending = false; try { api().cancelActions(); } catch (RuntimeException ignored) { } return; }
                    if (tick < waitUntil || p.hasWalkSteps() || p.getActionManager().getAction() != null) return;
                    boolean finished;
                    try { finished = event.wrapUp(Native950LiveBrain.this, p, this); } catch (RuntimeException refused) { finished = true; }
                    if (!finished) { waitUntil = tick + 2; return; }
                    phase = HOME; waitUntil = tick + 3 + random.nextInt(12);
                    if (!event.live() && persona.chatty > 0.3 && random.nextInt(3) == 0) say(Native950LiveChat.line(Native950LiveChat.Topic.EVENT_DONE, random));
                    return;
                default:
                    if (tick < waitUntil) return;
                    done = true;
                    if (!city.contains(p)) homeBound = true;
            }
        }
        private void arrived() { phase = WORK; if (!counted) { counted = true; population.events().arrivals++; } }
        private void travel(Player p) {
            if (tick < waitUntil) return;
            WorldTile c = event.centre();
            if (c == null) { done = true; return; }
            if (p.getPlane() == c.getPlane() && dist(p, c) <= 10) { arrived(); return; }
            // Already in the event's town: walk over on the town's paths.
            if (!walking && fails == 0 && city.contains(p) && city.contains(c) && dist(p, c) <= 100) walking = true;
            if (walking) {
                WorldTile goal = event.reachTile();
                if (goal == null) { walking = false; fails++; return; }
                if (go(goal, 6)) { arrived(); return; }
                if (mover.failed) { mover.reset(); walking = false; fails++; }
                return;
            }
            List<WorldTile> tiles = population.events().arrivalTiles(event);
            if (tiles.isEmpty()) { done = true; return; }
            if (fighting(p) || p.isLocked() || p.getNextWorldTile() != null) { waitUntil = tick + 3; return; }
            arrival = tiles.get(random.nextInt(tiles.size()));
            boolean started;
            try { api().cancelActions(); started = Native950DndTeleport.start(p, arrival); } catch (RuntimeException refused) { started = false; }
            if (started) { teleports++; phase = ARRIVING; arriveBy = tick + 25; }
            else if (++fails > 4) done = true; else waitUntil = tick + 4 + random.nextInt(6);
        }
    }

    /** A free tile beside another, for standing with a friend. */
    WorldTile near(WorldTile t) {
        if (t == null) return null;
        for (int attempt = 0; attempt < 12; attempt++) {
            int x = t.getX() + random.nextInt(3) - 1, y = t.getY() + random.nextInt(3) - 1;
            if ((x != t.getX() || y != t.getY()) && World.isFloorFree(t.getPlane(), x, y)) return new WorldTile(x, y, t.getPlane());
        }
        return t;
    }
    /** Keeping a friend company: walking alongside, standing beside them, chatting now and then. */
    final class Tagalong extends Activity {
        final Native950LiveBrain friend; WorldTile spot; boolean joined; int misses;
        Tagalong(Native950LiveBrain friend, int duration) { super("with a friend", duration); this.friend = friend; }
        @Override void tick(Player p) {
            if (!population.online(friend) || expired()) { done = true; return; }
            Player f = friend.me();
            // Another city, floor or a teleport under way: choosing again follows them or plays solo.
            if (friend.city != city || f.getPlane() != p.getPlane() || friend.activity instanceof Travel) { done = true; return; }
            int gap = dist(p, f);
            if (spot == null || dist(spot, f) > (gap > 12 ? 6 : 2)) spot = near(new WorldTile(f));
            if (gap > 2) {
                if (!go(spot, 1) && mover.failed) { mover.reset(); spot = null; if (++misses > 3) done = true; }
                return;
            }
            joined = true;
            if (!p.hasWalkSteps() && random.nextInt(40) == 0) p.setNextFaceWorldTile(new WorldTile(f));
            if (conversation == null && friend.conversation == null && random.nextInt(600) == 0) population.startConversation(Native950LiveBrain.this, friend);
        }
    }

    /** Walking to one tile; used for diagnostics and short repositioning. */
    final class GoTo extends Activity {
        final WorldTile target; final int tolerance; boolean arrived;
        GoTo(WorldTile target, int tolerance, int duration) { super("walking", duration); this.target = target; this.tolerance = tolerance; }
        @Override void tick(Player p) {
            if (go(target, tolerance)) { arrived = true; done = true; }
            else if (mover.failed || expired()) done = true;
        }
    }
    String moverState() {
        Player p = me();
        StringBuilder out = new StringBuilder("@" + p.getX() + "," + p.getY() + " leg=" + mover.leg + "/" + mover.points.size() + " failed=" + mover.failed
                + " stuck=" + mover.stuck + " replans=" + mover.replans + " doorAttempts=" + mover.doorAttempts + " walk=" + p.getWalkSteps().size() + " still=" + stillTicks);
        StringBuilder all = new StringBuilder(" route=");
        for (int i = 0; i < mover.points.size(); i++) all.append(i == mover.leg ? "[" : "").append(mover.points.get(i).getX()).append(',').append(mover.points.get(i).getY())
                .append(mover.doors.get(i) != null ? "D" : "").append(i == mover.leg ? "]" : "").append(' ');
        out.append(all);
        if (mover.leg < mover.points.size()) out.append(" next=").append(mover.points.get(mover.leg).getX()).append(',').append(mover.points.get(mover.leg).getY())
                .append(mover.doors.get(mover.leg) != null ? " DOOR" : "");
        return out.toString();
    }

    /** Home-teleporting to another populated city (or away entirely when leaving). */
    final class Travel extends Activity {
        final Native950LiveCity dest; final WorldTile arrival; final boolean away; int phase, waitUntil;
        Travel(Native950LiveCity dest, boolean away) { this(dest, dest.lodestone, away); }
        Travel(Native950LiveCity dest, WorldTile arrival, boolean away) {
            super(away ? "teleporting away" : "travelling", 200);
            this.dest = dest; this.arrival = arrival; this.away = away;
            waitUntil = tick + 2 + random.nextInt(8);
        }
        @Override void tick(Player p) {
            if (tick < waitUntil) return;
            if (phase == 0) {
                if (fighting(p) || p.hasWalkSteps()) { if (p.hasWalkSteps()) api().cancelActions(); waitUntil = tick + 5; return; }
                if (persona.chatty > 0.5 && random.nextInt(4) == 0) say(Native950LiveChat.line(away ? Native950LiveChat.Topic.BYE : Native950LiveChat.Topic.RANDOM, random));
                boolean started;
                try { started = Native950LodestoneTeleport.start(p, arrival); } catch (RuntimeException e) { started = false; }
                if (!started) { done = true; return; }
                teleports++; phase = 1; return;
            }
            if (p.getActionManager().getAction() != null || p.isLocked()) return;
            if (phase == 1 && dist(p, arrival) <= 2) {
                if (away) { logoutRequested = true; done = true; return; }
                city = dest; phase = 2; waitUntil = tick + 2 + random.nextInt(6); return;
            }
            if (phase == 2 || expired()) done = true;
        }
    }

    /** Ending a session: log out on the spot, teleport somewhere else, or walk out of town. */
    final class Leave extends Activity {
        static final int NOW = 0, TELEPORT = 1, WALK = 2;
        final int how; int waitUntil; Native950LiveCity.Site exit; boolean farewell;
        Leave(int how) { super("leaving", 1500); this.how = how; waitUntil = tick + 2 + random.nextInt(8); if (how == WALK) exit = city.pick(Native950LiveCity.Kind.EXIT, random); }
        @Override void tick(Player p) {
            if (!farewell) {
                farewell = true;
                if (persona.chatty > 0.45 && population.nearestPlayer(p, 8, random) != null && random.nextInt(3) == 0) say(Native950LiveChat.line(Native950LiveChat.Topic.BYE, random));
            }
            if (tick < waitUntil || speaking()) return;
            if (fighting(p)) { api().cancelActions(); waitUntil = tick + 3; return; }
            if (how == WALK && exit != null) {
                if (go(exit.centre(), 2) || mover.failed || expired()) logoutRequested = true;
                return;
            }
            if (how == TELEPORT) { activity = new Travel(city, population.awayLodestone(random), true); return; }
            logoutRequested = true;
        }
    }

    Activity leave() {
        int roll = random.nextInt(100);
        if (roll < 55 || city.sites(Native950LiveCity.Kind.EXIT).isEmpty()) return new Leave(roll < 35 ? Leave.NOW : Leave.TELEPORT);
        return new Leave(Leave.WALK);
    }

    // ------------------------------------------------------------------ reactions

    @Override protected boolean onPlayerOption(Player viewer, int option) {
        if (option == 4) {
            viewer.getPackets().sendGameMessage("Sending trade offer...");
            population.tradeRequested(this, viewer);
            return true;
        }
        return true;
    }
    @Override protected void onPrivateMessage(String from, String text) { population.privateMessage(this, from, text); }
}
