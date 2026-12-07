package com.rs.game.player.client;

import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Random;
import java.util.Set;

/**
 * World events draw crowds, as in the live game. When a Distraction &amp; Diversion starts somewhere - a crashed star
 * ({@link Native950DndShootingStar}), an evil tree ({@link Native950DndEvilTree}), a goblin raid
 * ({@link Native950DndGoblinRaids}) or a demon flash mob ({@link Native950BDemonFlashMob}) - one simulated player calls it
 * in public chat, preferably where a real player can read it ("s7 star varrock se"), and suitable players turn up in
 * waves over the next minutes: those already in the town walk over, the rest teleport in with the standard D&amp;D teleport
 * ({@link Native950DndTeleport}) and walk the last stretch. They work the event through the module's own routes (mine
 * the star and claim from the sprite; nurture, chop and burn the tree and take its rewards; fight the raiders, Hollowtoof
 * and the demon's minions in their order), chat about it, and drift home on their own schedule. A town gives at most a
 * quarter of its players to events. Events in the Wilderness are left to real players.
 */
final class Native950LiveEvents {
    final Native950LiveBots population;
    private final Random random;
    final List<Event> events = new ArrayList<>();
    long seen, calls, joins, arrivals;

    Native950LiveEvents(Native950LiveBots population, Random random) { this.population = population; this.random = random; }

    // ------------------------------------------------------------------ one event and its crowd

    abstract class Event {
        final String name; final Object identity; final Native950LiveChat.Topic topic; final int skill, began;
        final Set<Native950LiveBrain> crowd = new LinkedHashSet<>();
        final List<WorldTile> arrivals = new ArrayList<>();
        final int drawn;
        boolean arrivalsSearched, called;
        int nextWave, waves;
        Native950LiveBrain caller;
        Event(String name, Object identity, Native950LiveChat.Topic topic, int skill, int drawn) {
            this.name = name; this.identity = identity; this.topic = topic; this.skill = skill; this.drawn = drawn;
            began = population.now(); nextWave = began + 4;
        }
        /** The occurrence still exists (members keep working or wrapping up). */
        abstract boolean live();
        /** Still worth joining. */
        abstract boolean attractive();
        /** Where it is now. */
        abstract WorldTile centre();
        /** How players name the place. */
        abstract String place();
        /** The call in public chat. */
        abstract String call(Random r);
        abstract boolean suits(Native950LiveBrain b);
        /** Backpack set-up when a member joins: tools, food, space. */
        void prepare(Native950LiveBrain b) { }
        /** One tick of an arrived member. */
        abstract void work(Native950LiveBrain b, Player p, Native950LiveBrain.AtEvent at);
        /** After the event: rewards and goodbyes. True when the member is finished. */
        boolean wrapUp(Native950LiveBrain b, Player p, Native950LiveBrain.AtEvent at) { return true; }
        /** A free tile beside the event that arrivals must be able to walk to. */
        abstract WorldTile reachTile();
        int attending() { int n = 0; for (Native950LiveBrain b : crowd) if (b.attending(this)) n++; return n; }
        boolean wilderness() { return Native950Wilderness.contains(centre()); }
        public String toString() { return name + " " + place() + " (" + attending() + " there)"; }
    }

    // ------------------------------------------------------------------ Shooting Star

    final class StarEvent extends Event {
        final Native950DndShootingStar module; final Native950DndShootingStar.Star star;
        StarEvent(Native950DndShootingStar module, Native950DndShootingStar.Star star) {
            super("shooting star", star, Native950LiveChat.Topic.STAR, Skills.MINING, Math.min(28, 4 + 2 * star.initialSize + random.nextInt(5)));
            this.module = module; this.star = star;
        }
        boolean live() { return module.star == star && (!star.released() || (star.sprite != null && !star.sprite.hasFinished())); }
        boolean attractive() { return module.star == star && !star.released() && star.object != null; }
        WorldTile centre() { return star.tile; }
        String place() { return placeName(star.tile, star.site.region); }
        String call(Random r) {
            String place = place(); int size = star.size;
            String[] forms = {"star " + place + " s" + size, "s" + size + " star " + place, place + " star size " + size,
                    "star at " + place + "! size " + size, "anyone want a star? " + place + " s" + size, "size " + size + " star landed " + place};
            return forms[r.nextInt(forms.length)];
        }
        /** Miners who can work this layer or will within two (a few wait for theirs, as players do). */
        boolean suits(Native950LiveBrain b) { return b.persona.level(Skills.MINING) >= Math.max(10, (star.size - 2) * 10); }
        void prepare(Native950LiveBrain b) {
            Player p = b.me();
            if (Native950Mining.bestPickaxe(p) == null) b.give(b.bestPickaxe(), 1);
            if (p.getInventory().getFreeSlots() < 2 && b.count(Native950DndShootingStar.STARDUST) == 0) b.depositKeeping(b.bestPickaxe());
        }
        WorldTile reachTile() { return beside(star.tile, 2); }
        void work(Native950LiveBrain b, Player p, Native950LiveBrain.AtEvent at) {
            if (star.released() || star.object == null) { at.wrapUpSoon(); return; }
            if (p.getActionManager().getAction() != null || p.hasWalkSteps() || b.tick < at.waitUntil) return;
            if (p.getSkills().getLevel(Skills.MINING) < star.size * 10) { // waits for the layer it can mine, as players do
                if (at.idle == 0 && b.persona.chatty > 0.4 && random.nextInt(3) == 0) b.say("waiting for s" + Math.max(1, p.getSkills().getLevel(Skills.MINING) / 10));
                if (Native950LiveBrain.dist(p, star.tile) > 4) { WorldTile wait = ring(star.tile, 2, 2, 3); if (wait != null) b.api().walkTo(wait); }
                at.waitUntil = b.tick + 25 + random.nextInt(40);
                if (++at.idle > 30) at.leaveSoon();
                return;
            }
            if (!Native950Mining.inReach(p, star.object)) {
                if (at.spot != null && p.matches(at.spot)) at.spot = null; // that side does not reach it: ask the route finder
                else if (at.spot == null && at.fails < 3) at.spot = ring(star.tile, 2, 1, 1);
                boolean moving = at.spot != null ? b.api().walkTo(at.spot) : b.api().approach(star.object);
                if (!moving) { at.spot = null; if (++at.fails > 12) at.leaveSoon(); }
                at.waitUntil = b.tick + 2;
                return;
            }
            boolean started;
            try { started = module.mine(p, star); } catch (RuntimeException refused) { started = false; }
            if (started) { b.actions++; at.fails = 0; }
            else { at.waitUntil = b.tick + 8 + random.nextInt(12); if (++at.fails > 40) at.leaveSoon(); }
        }
        boolean wrapUp(Native950LiveBrain b, Player p, Native950LiveBrain.AtEvent at) {
            NPC sprite = star.sprite;
            String name = p.getUsername();
            if (sprite == null || sprite.hasFinished() || !star.dust.containsKey(name) || star.claimed.contains(name)) return true;
            if (Native950LiveBrain.dist(p, sprite) > 2) { if (!b.api().approach(sprite) && ++at.fails > 10) return true; return false; }
            p.setNextFaceEntity(sprite);
            try { module.claimReward(p, star, sprite); } catch (RuntimeException refused) { return true; }
            if (b.persona.chatty > 0.35 && random.nextInt(3) == 0) b.say(random.nextBoolean() ? "ty sprite" : "sprite!");
            return true;
        }
    }

    // ------------------------------------------------------------------ Evil Tree

    final class TreeEvent extends Event {
        final Native950DndEvilTree module; final Native950DndEvilTree.Tree tree; final int typeIndex;
        TreeEvent(Native950DndEvilTree module, Native950DndEvilTree.Tree tree) {
            super("evil tree", tree, Native950LiveChat.Topic.EVIL_TREE, Skills.WOODCUTTING, Math.min(24, 6 + 2 * typeIndex(tree) + random.nextInt(5)));
            this.module = module; this.tree = tree; typeIndex = typeIndex(tree);
        }
        boolean live() { return module.tree == tree; }
        boolean attractive() { return module.tree == tree && tree.stage != Native950DndEvilTree.Stage.FALLEN; }
        WorldTile centre() { return tree.centre(); }
        String place() { return placeName(tree.centre(), null); }
        String kind() { return tree.type.name.toLowerCase(Locale.ROOT).replace("evil ", "").replace(" tree", "").replace("tree", "normal"); }
        String call(Random r) {
            String place = place(), type = kind();
            String[] forms = {"evil tree " + place + " (" + type + ")", "evil " + type + " tree " + place, "evil tree at " + place + ", " + type,
                    "anyone doing the evil tree? " + place, type + " evil tree " + place + " gogo"};
            return forms[r.nextInt(forms.length)];
        }
        boolean suits(Native950LiveBrain b) { return b.persona.level(Skills.WOODCUTTING) >= tree.type.wc; }
        void prepare(Native950LiveBrain b) {
            Player p = b.me();
            if (Native950Woodcutting.bestHatchet(p) == null) b.give(b.bestHatchet(), 1);
            if (!Native950DndEvilTree.hasTinderbox(p)) b.give(Native950DndEvilTree.TINDERBOX, 1);
            if (p.getInventory().getFreeSlots() < 2) b.depositKeeping(b.bestHatchet(), Native950DndEvilTree.TINDERBOX, Native950DndEvilTree.KINDLING);
        }
        WorldTile reachTile() { return beside(tree.corner, 3); }
        void work(Native950LiveBrain b, Player p, Native950LiveBrain.AtEvent at) {
            if (tree.stage == Native950DndEvilTree.Stage.FALLEN) { at.wrapUpSoon(); return; }
            if (p.getActionManager().getAction() != null || p.hasWalkSteps() || b.tick < at.waitUntil) return;
            Native950DndEvilTree.Work w;
            if (tree.stage == Native950DndEvilTree.Stage.GROWING) {
                if (p.getSkills().getLevel(Skills.FARMING) < tree.type.farm || tree.object == null) {
                    if (Native950LiveBrain.dist(p, tree.centre()) > 5) { WorldTile wait = ring(tree.corner, 3, 2, 3); if (wait != null) b.api().walkTo(wait); }
                    at.waitUntil = b.tick + 20 + random.nextInt(20); return;
                }
                w = new Native950DndEvilTree.Work(module, tree, Native950DndEvilTree.Work.NURTURE, -1);
            } else {
                int kindling = b.count(Native950DndEvilTree.KINDLING);
                Native950DndEvilTree.Share share = tree.shares.get(p.getUsername());
                if (kindling > 0 && tree.anyRootDown() && (share == null || share.fires < Native950DndEvilTree.MAX_FIRES)
                        && p.getSkills().getLevel(Skills.FIREMAKING) >= tree.type.fm && Native950Mining.inReach(p, tree.object) && random.nextInt(3) == 0) {
                    try { module.light(p, tree); } catch (RuntimeException refused) { }
                    at.waitUntil = b.tick + 3; return;
                }
                int root = -1, best = Integer.MAX_VALUE;
                for (int i = 0; i < 4; i++) if (tree.roots[i] != null) { int d = Native950LiveBrain.dist(p, tree.roots[i]); if (d < best) { best = d; root = i; } }
                boolean chopRoot = root >= 0 && (!tree.anyRootDown() || (kindling < 4 && random.nextInt(3) == 0));
                w = chopRoot ? new Native950DndEvilTree.Work(module, tree, Native950DndEvilTree.Work.ROOT, root)
                        : new Native950DndEvilTree.Work(module, tree, Native950DndEvilTree.Work.CHOP, -1);
            }
            WorldObject target = w.target();
            if (target == null) { at.waitUntil = b.tick + 4; return; }
            if (!Native950Mining.inReach(p, target)) {
                if (!b.api().approach(target) && ++at.fails > 15) at.leaveSoon();
                at.waitUntil = b.tick + 2; return;
            }
            if (w.refusal(p) != null) { at.waitUntil = b.tick + 10; if (++at.fails > 30) at.leaveSoon(); return; }
            boolean started;
            try { started = p.getActionManager().setAction(w); } catch (RuntimeException refused) { started = false; }
            if (started) { b.actions++; at.fails = 0; } else at.waitUntil = b.tick + 5;
        }
        boolean wrapUp(Native950LiveBrain b, Player p, Native950LiveBrain.AtEvent at) {
            if (tree.stage != Native950DndEvilTree.Stage.FALLEN || module.tree != tree || tree.object == null) return true;
            Native950DndEvilTree.Share share = tree.shares.get(p.getUsername());
            if (share == null || share.points <= 0 || share.claimed) return true;
            if (!Native950Mining.inReach(p, tree.object)) { if (!b.api().approach(tree.object) && ++at.fails > 10) return true; return false; }
            try { module.claim(p, tree); } catch (RuntimeException refused) { return true; }
            return true;
        }
    }

    // ------------------------------------------------------------------ Goblin Raids

    final class RaidEvent extends Event {
        final Native950DndGoblinRaids module; final int site;
        RaidEvent(Native950DndGoblinRaids module, Object identity) {
            super("goblin raid", identity, Native950LiveChat.Topic.RAID, -1, 5 + random.nextInt(6));
            this.module = module; this.site = module.site;
        }
        boolean live() { return module.active && module.site == site && identity == marker(module); }
        boolean attractive() { return live() && (module.raidersLeft() > 1 || hollowtoofUp()); }
        boolean hollowtoofUp() { NPC h = module.hollowtoof; return h != null && !h.hasFinished() && !h.isDead() && h.getId() == Native950DndGoblinRaids.HOLLOWTOOF; }
        WorldTile centre() { return module.siteTile(site); }
        String place() {
            String text = ((String) Native950DndGoblinRaids.SITES[site][0]).toLowerCase(Locale.ROOT);
            for (String prefix : new String[]{"in the ", "at the ", "to the ", "in "}) if (text.startsWith(prefix)) { text = text.substring(prefix.length()); break; }
            return text.replace("lumbridge", "lumby");
        }
        String call(Random r) {
            String place = place();
            String[] forms = {"goblin raid " + place, "goblins raiding " + place + " lol", "raid at " + place + "!", "goblin raid at " + place + " gogo"};
            return forms[r.nextInt(forms.length)];
        }
        boolean suits(Native950LiveBrain b) { int cb = b.me().getSkills().getCombatLevelWithSummoning(); return cb >= 15 && cb <= 140; }
        void prepare(Native950LiveBrain b) { b.prepareFight(10); }
        WorldTile reachTile() { return Native950DndEvilTree.freeNear(centre(), 4); }
        void work(Native950LiveBrain b, Player p, Native950LiveBrain.AtEvent at) {
            if (!live()) { at.wrapUpSoon(); return; }
            List<NPC> targets = new ArrayList<>();
            for (NPC n : module.raiders) if (!n.hasFinished() && !n.isDead()) targets.add(n);
            if (targets.isEmpty() && hollowtoofUp()) targets.add(module.hollowtoof);
            b.fightAmong(p, at, targets);
        }
    }

    // ------------------------------------------------------------------ Demon Flash Mobs

    final class DemonEvent extends Event {
        final Native950BDemonFlashMob module; final Native950BDemonFlashMobEncounter encounter;
        DemonEvent(Native950BDemonFlashMob module, Native950BDemonFlashMobEncounter encounter) {
            super("demon flash mob", encounter, Native950LiveChat.Topic.DEMON, -1, 10 + random.nextInt(11));
            this.module = module; this.encounter = encounter;
        }
        boolean live() { return module.event == encounter && !encounter.dead; }
        boolean attractive() { return live(); }
        WorldTile centre() { return encounter.centre; }
        String place() {
            String text = Native950BDemonFlashMob.PLACES[encounter.location].toLowerCase(Locale.ROOT);
            return text.replace("southwest of ", "sw of ").replace("northeast of ", "ne of ").replace("northwest of ", "nw of ").replace("southeast of ", "se of ")
                    .replace("the city you call ", "");
        }
        String call(Random r) {
            String place = place();
            String[] forms = {"demon flash mob " + place, "dfm " + place, "demon at " + place + " gogo", "flash mob " + place + "!", "demons " + place};
            return forms[r.nextInt(forms.length)];
        }
        boolean suits(Native950LiveBrain b) { return b.me().getSkills().getCombatLevelWithSummoning() >= 115; }
        void prepare(Native950LiveBrain b) { b.prepareFight(16); }
        WorldTile reachTile() { return Native950DndEvilTree.freeNear(centre(), 6); }
        void work(Native950LiveBrain b, Player p, Native950LiveBrain.AtEvent at) {
            if (!live()) { at.wrapUpSoon(); return; }
            // Imps, then lesser demons, then black demons, then the demon itself (the encounter's gates refuse the rest).
            List<NPC> targets = new ArrayList<>();
            for (int[] tier : new int[][]{{16726}, {16728, 16727}, {16730, 16729}, {16732, 16731}}) {
                for (NPC n : encounter.b.npcs()) for (int id : tier) if (n.getId() == id && !n.isDead() && !n.hasFinished()) targets.add(n);
                if (!targets.isEmpty()) break;
            }
            b.fightAmong(p, at, targets);
        }
    }

    // ------------------------------------------------------------------ the director

    void tick() {
        int now = population.now();
        if (now % 5 == 0) detect();
        for (Event e : new ArrayList<>(events)) {
            if (!e.live()) { events.remove(e); continue; }
            if (!e.called && now >= e.began + 3) announce(e);
            if (e.called && e.attractive() && now >= e.nextWave) recruit(e);
        }
    }

    void clear() { events.clear(); }

    private boolean known(Object identity) { for (Event e : events) if (e.identity == identity) return true; return false; }

    private void detect() {
        Native950DndShootingStar stars = Native950DndShootingStar.live();
        if (stars != null) { Native950DndShootingStar.Star s = stars.star; if (s != null && !s.released() && s.object != null && !known(s)) add(new StarEvent(stars, s)); }
        Native950DndEvilTree trees = Native950DndEvilTree.live();
        if (trees != null) { Native950DndEvilTree.Tree t = trees.tree; if (t != null && t.stage != Native950DndEvilTree.Stage.FALLEN && !known(t)) add(new TreeEvent(trees, t)); }
        Native950DndGoblinRaids raids = Native950DndGoblinRaids.live();
        if (raids != null && raids.active && raids.site >= 0) {
            Object marker = marker(raids);
            if (marker != null && !known(marker) && fightable(raids.raiders)) add(new RaidEvent(raids, marker));
        }
        Native950BossModule m = Native950BossRegistry.module(Native950BDemonFlashMob.KEY);
        if (m instanceof Native950BDemonFlashMob) {
            Native950BDemonFlashMob demons = (Native950BDemonFlashMob) m; Native950BDemonFlashMobEncounter e = demons.event;
            if (e != null && !e.dead && !e.wilderness() && !known(e)) add(new DemonEvent(demons, e));
        }
    }

    /** Native combat has a profile for at least one of them (goblin raiders have none yet, so nobody can fight a raid). */
    private boolean fightable(List<NPC> npcs) {
        for (NPC n : npcs) if (n != null && !n.hasFinished() && population.world().nativeCombat().supports(n)) return true;
        return false;
    }

    /** A raid is told apart by the raider list's first NPC (each raid spawns new ones). */
    static Object marker(Native950DndGoblinRaids raids) { return raids.hollowtoof != null ? raids.hollowtoof : raids.raiders.isEmpty() ? null : raids.raiders.get(0); }

    private void add(Event e) {
        if (e.wilderness()) return;
        events.add(e); seen++;
    }

    /** One simulated player calls the event where a real player can read it if possible, and a neighbour or two answers. */
    private void announce(Event e) {
        e.called = true;
        Native950LiveBrain caller = null;
        for (Player human : World.getPlayers()) {
            if (human == null || human.hasFinished() || human.isBot()) continue;
            for (Native950LiveBrain b : population.brainsNear(human, 16)) if (available(b) && b.persona.chatty > 0.2) { caller = b; break; }
            if (caller != null) break;
        }
        if (caller == null) {
            List<Native950LiveBrain> all = new ArrayList<>(population.brains());
            for (int i = 0; i < 20 && caller == null && !all.isEmpty(); i++) { Native950LiveBrain b = all.get(random.nextInt(all.size())); if (available(b)) caller = b; }
        }
        if (caller == null) return;
        e.caller = caller;
        caller.say(e.call(random));
        calls++;
        int replies = 0;
        for (Native950LiveBrain b : population.brainsNear(caller.me(), 10))
            if (replies < 2 && b != caller && b.speechQuiet() && random.nextInt(100) < 30) { b.say(Native950LiveChat.line(Native950LiveChat.Topic.EVENT_REPLY, random), 3 + random.nextInt(6)); replies++; }
        if (e.suits(caller) && random.nextInt(100) < 75 && caller.joinEvent(e)) joins++;
    }

    /** Waves of suitable players, nearest first with some randomness, until the event's draw is met. */
    private void recruit(Event e) {
        int now = population.now();
        e.nextWave = now + 40 + random.nextInt(70);
        int want = e.drawn, have = e.attending();
        if (have >= want) return;
        int batch = Math.min(want - have, (e.waves++ == 0 ? 2 : 1) + random.nextInt(3));
        WorldTile c = e.centre();
        // At most a quarter of a town's players are away at events.
        java.util.Map<Native950LiveCity, int[]> towns = new java.util.HashMap<>();
        List<Native950LiveBrain> everyone = population.brains();
        for (Native950LiveBrain b : everyone) if (!b.leaving) { int[] n = towns.computeIfAbsent(b.city, k -> new int[2]); n[0]++; if (b.atEvent()) n[1]++; }
        List<Native950LiveBrain> pool = new ArrayList<>();
        for (Native950LiveBrain b : everyone) {
            int[] n = towns.get(b.city);
            if (n != null && n[1] + 1 <= Math.max(1, n[0] / 4) && !e.crowd.contains(b) && available(b) && e.suits(b)) pool.add(b);
        }
        if (pool.isEmpty()) return;
        final java.util.Map<Native950LiveBrain, Integer> score = new java.util.HashMap<>();
        for (Native950LiveBrain b : pool) {
            Player p = b.me();
            int d = p.getPlane() == c.getPlane() ? Native950LiveBrain.dist(p, c) : 400;
            score.put(b, Math.min(d, 400) + random.nextInt(250) - (int) (b.persona.chatty * 40));
        }
        pool.sort((x, y) -> Integer.compare(score.get(x), score.get(y)));
        for (Native950LiveBrain b : pool) {
            if (batch <= 0) break;
            int[] n = towns.get(b.city);
            if (n[1] + 1 > Math.max(1, n[0] / 4)) continue;
            if (b.joinEvent(e)) { joins++; batch--; n[1]++; }
        }
    }

    private boolean available(Native950LiveBrain b) {
        return population.online(b) && b.leader == null && b.free();
    }

    /** Teleport arrivals: free tiles 3-10 tiles out from the event with a short walk to it. */
    List<WorldTile> arrivalTiles(Event e) {
        if (e.arrivalsSearched) return e.arrivals;
        e.arrivalsSearched = true;
        WorldTile c = e.centre(), reach = e.reachTile();
        if (c == null || reach == null) return e.arrivals;
        for (int dx = -1; dx <= 1; dx++) for (int dy = -1; dy <= 1; dy++) {
            try { World.getRegion((((c.getX() >> 6) + dx) << 8) | ((c.getY() >> 6) + dy), true); } catch (RuntimeException outside) { }
        }
        for (int r = 3; r <= 10 && e.arrivals.size() < 16; r++)
            for (int dx = -r; dx <= r; dx++) for (int dy = -r; dy <= r; dy++) {
                if (Math.max(Math.abs(dx), Math.abs(dy)) != r || e.arrivals.size() >= 16) continue;
                int x = c.getX() + dx, y = c.getY() + dy;
                if (!World.isFloorFree(c.getPlane(), x, y)) continue;
                int length = Native950LiveCity.Nav.pathLength(c.getPlane(), x, y, reach.getX(), reach.getY());
                if (length >= 0 && length <= 24) e.arrivals.add(new WorldTile(x, y, c.getPlane()));
            }
        return e.arrivals;
    }

    // ------------------------------------------------------------------ places and tiles

    private static final String[] TOWN_SLANG = {"lumby", "varrock", "fally", "edge", "draynor", "al kharid", "yanille", "ardy", "seers",
            "catherby", "prif", "tav", "burthorpe", "canifis", "port sarim", "fort"};

    /** "varrock se", "lumby", or the region ("anachronia", "the desert") when no town is near. */
    String placeName(WorldTile t, String region) {
        Native950LiveCity best = null; int bestDistance = Integer.MAX_VALUE;
        for (Native950LiveCity c : population.cities()) {
            int dx = Math.max(Math.max(c.x0 - t.getX(), 0), t.getX() - c.x1), dy = Math.max(Math.max(c.y0 - t.getY(), 0), t.getY() - c.y1);
            int d = Math.max(dx, dy);
            if (d < bestDistance) { bestDistance = d; best = c; }
        }
        if (best != null && bestDistance <= 40) {
            String town = best.id >= 0 && best.id < TOWN_SLANG.length ? TOWN_SLANG[best.id] : best.name.toLowerCase(Locale.ROOT);
            int cx = (best.x0 + best.x1) / 2, cy = (best.y0 + best.y1) / 2, dx = t.getX() - cx, dy = t.getY() - cy;
            if (Math.max(Math.abs(dx), Math.abs(dy)) < 20) return town;
            String ns = dy > Math.abs(dx) / 2 ? "n" : dy < -Math.abs(dx) / 2 ? "s" : "", ew = dx > Math.abs(dy) / 2 ? "e" : dx < -Math.abs(dy) / 2 ? "w" : "";
            return town + " " + ns + ew;
        }
        if (region == null) return best == null ? "somewhere" : "near " + best.name.toLowerCase(Locale.ROOT);
        String r = region.toLowerCase(Locale.ROOT);
        for (String prefix : new String[]{"in the ", "in ", "on the ", "on "}) if (r.startsWith(prefix)) { r = r.substring(prefix.length()); break; }
        if (r.contains("karamja")) return "karamja";
        if (r.contains("fremennik")) return "fremennik";
        if (r.contains("morytania")) return "morytania";
        if (r.contains("piscatoris")) return "piscatoris";
        if (r.contains("kharidian")) return "the desert";
        if (r.contains("daemonheim")) return "daemonheim";
        return r;
    }

    /**
     * A random free tile {@code min..max} tiles out from a {@code size}-square footprint (south-west corner given). At
     * distance 1 the four diagonal corners are skipped: they touch the footprint but do not face it.
     */
    WorldTile ring(WorldTile corner, int size, int min, int max) {
        for (int attempt = 0; attempt < 32; attempt++) {
            int x = corner.getX() - max + random.nextInt(size + 2 * max), y = corner.getY() - max + random.nextInt(size + 2 * max);
            int ox = x < corner.getX() ? corner.getX() - x : x >= corner.getX() + size ? x - (corner.getX() + size - 1) : 0;
            int oy = y < corner.getY() ? corner.getY() - y : y >= corner.getY() + size ? y - (corner.getY() + size - 1) : 0;
            int d = Math.max(ox, oy);
            if (d < min || d > max || (d == 1 && ox == 1 && oy == 1)) continue;
            if (World.isFloorFree(corner.getPlane(), x, y)) return new WorldTile(x, y, corner.getPlane());
        }
        return null;
    }

    /** A free tile touching a {@code size}-square footprint. */
    static WorldTile beside(WorldTile corner, int size) {
        for (int dx = -1; dx <= size; dx++) for (int dy = -1; dy <= size; dy++) {
            if (dx >= 0 && dx < size && dy >= 0 && dy < size) continue;
            if (World.isFloorFree(corner.getPlane(), corner.getX() + dx, corner.getY() + dy)) return corner.transform(dx, dy, 0);
        }
        return null;
    }

    static int typeIndex(Native950DndEvilTree.Tree t) {
        for (int i = 0; i < Native950DndEvilTree.TYPES.length; i++) if (Native950DndEvilTree.TYPES[i] == t.type) return i;
        return 0;
    }

    String status() {
        if (events.isEmpty()) return "none";
        StringBuilder sb = new StringBuilder();
        for (Event e : events) sb.append(sb.length() == 0 ? "" : ", ").append(e);
        return sb.toString();
    }
}
