package com.rs.game.player.client;

import com.rs.game.Animation;
import com.rs.game.Graphics;
import com.rs.game.World;
import com.rs.game.WorldTile;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.TreeMap;

/**
 * The living-world population: simulated players in Lumbridge, Varrock (with the Grand Exchange),
 * Falador, Edgeville, Draynor Village and Al Kharid. It owns who is online (a deterministic pool of
 * regulars logging in and out over the day), where they appear (in place, or arriving by lodestone),
 * their conversations, and their reactions to the real players around them: greetings, questions,
 * "gz" for a level-up, private messages and trade requests.
 *
 * <p>Everything runs on the native world thread. The per-player behaviour lives in
 * {@link Native950LiveBrain}; the framework underneath ({@link Native950Bots}) still owns admission,
 * ticking, removal and failure isolation, so a misbehaving brain only costs that one player.
 */
public final class Native950LiveBots {
    public static final String STARTUP_PROPERTY = "valthyron952.bots.live";
    public static final String SCALE_PROPERTY = "valthyron952.bots.live.scale";
    private static volatile Native950LiveBots active;

    private final Native950World world;
    private List<Native950LiveCity> cities = Collections.emptyList();
    private final Map<Long, Native950LiveBrain> online = new LinkedHashMap<>();
    private final Map<Native950LiveBrain, Long> idOf = new IdentityHashMap<>();
    private final Map<Player, Native950LiveBrain> byPlayer = new IdentityHashMap<>();
    private final Set<Integer> onlinePersonas = new HashSet<>();
    private final Random random = new Random(950_3003L);
    private final List<Conversation> conversations = new ArrayList<>();
    private final List<Scheduled> scheduled = new ArrayList<>();
    private final Map<Native950LiveCity.Site, Object[]> npcCache = new IdentityHashMap<>();
    private final int[] nextLogin = new int[Native950LiveCity.COUNT];
    private boolean running, startupChecked;
    private int tick;
    private double scale = 1.0;
    long logins, logouts, spawnFailures, humanReplies, gzSent, pmReplies, conversationsStarted, travels, emoteReplies, portablesDeployed;

    Native950LiveBots(Native950World world) { this.world = world; events = new Native950LiveEvents(this, random); }

    /** Crowds at world events (stars, evil trees, goblin raids, demon flash mobs). */
    private final Native950LiveEvents events;
    Native950LiveEvents events() { return events; }
    int now() { return tick; }
    Native950World world() { return world; }
    List<Native950LiveCity> cities() { return cities; }
    boolean running() { return running; }
    private int present(Native950LiveCity c) { int n = 0; for (Native950LiveBrain b : online.values()) if (b.city == c && !b.leaving) n++; return n; }
    boolean online(Native950LiveBrain brain) { return brain != null && idOf.containsKey(brain) && !brain.logoutRequested; }
    static Native950LiveBots active() { return active; }

    void startup() {
        if (startupChecked) return;
        startupChecked = true;
        if (Boolean.getBoolean(STARTUP_PROPERTY)) {
            try { start(); }
            catch (RuntimeException failure) { System.err.println("[Live bots] Startup refused: " + failure); failure.printStackTrace(); }
        }
    }

    public int start() {
        world.bots().checkThread();
        prune();
        if (running) return online.size();
        long began = System.currentTimeMillis();
        try { scale = Math.max(0.05, Math.min(2.5, Double.parseDouble(System.getProperty(SCALE_PROPERTY, "1.0")))); }
        catch (NumberFormatException invalid) { scale = 1.0; }
        Native950LivePersona.pool();
        List<Native950LiveCity> built = Native950LiveCity.all();
        for (Native950LiveCity c : built) c.prepare();
        world.spawnLoadedRegionsNow();
        for (Native950LiveCity c : built) c.refreshBankStands();
        cities = built;
        running = true;
        active = this;
        int wanted = 0;
        for (Native950LiveCity c : cities) wanted += target(c);
        int capacity = Native950Bots.MAX_BOTS - world.bots().count();
        for (Native950LiveCity c : cities) {
            int want = Math.min(target(c), Math.max(0, capacity * target(c) / Math.max(1, wanted)));
            // Fill up to the target; a login can bring friends along, so count rather than loop a fixed number.
            for (int attempt = 0; attempt < want * 2 && present(c) < want; attempt++) login(c, true);
        }
        System.out.println("[Live bots] Started " + online.size() + " players in " + (System.currentTimeMillis() - began) + " ms. "
                + Native950LiveCity.describe(cities));
        return online.size();
    }

    public int stop() {
        world.bots().checkThread();
        prune();
        int n = online.size();
        for (long id : new ArrayList<>(online.keySet())) world.bots().despawn(id);
        online.clear(); idOf.clear(); byPlayer.clear(); onlinePersonas.clear(); conversations.clear(); scheduled.clear(); npcCache.clear();
        events.clear();
        running = false;
        if (active == this) active = null;
        return n;
    }

    /** Drops brains whose actor the framework removed (failure, shutdown, manual despawn). */
    private void prune() {
        if (online.isEmpty()) return;
        Set<Long> live = new HashSet<>();
        for (Native950Bots.Snapshot s : world.bots().snapshots()) live.add(s.id);
        for (Map.Entry<Long, Native950LiveBrain> e : new ArrayList<>(online.entrySet()))
            if (!live.contains(e.getKey())) forget(e.getValue());
    }
    private void forget(Native950LiveBrain brain) {
        Long id = idOf.remove(brain);
        if (id != null) online.remove(id);
        onlinePersonas.remove(brain.persona.index);
        byPlayer.values().remove(brain);
        if (brain.conversation != null) endConversation(brain.conversation);
    }

    // ------------------------------------------------------------------ population over time

    /** Base size times the configured scale, breathing slowly (+-15%) over a ~40 minute cycle. */
    int target(Native950LiveCity c) {
        double wave = 1 + 0.15 * Math.sin((tick + c.id * 777) * 2 * Math.PI / 4000.0);
        return Math.max(0, (int) Math.round(c.baseTarget * scale * wave));
    }

    void tick() {
        if (!running) return;
        tick++;
        if (tick % 50 == 0) prune();
        if (tick == 3 || tick % 600 == 0) for (Native950LiveCity c : cities) c.refreshBankStands();
        runScheduled();
        for (Native950LiveBrain brain : new ArrayList<>(online.values())) if (brain.logoutRequested) logout(brain);
        tickConversations();
        try { events.tick(); } catch (RuntimeException failure) { System.err.println("[Live bots] events: " + failure); }
        if (tick % 10 == 0) balance();
    }

    private void balance() {
        for (Native950LiveCity c : cities) {
            int want = target(c), have = 0;
            List<Native950LiveBrain> here = new ArrayList<>();
            for (Native950LiveBrain b : online.values()) if (b.city == c && !b.leaving) { have++; here.add(b); }
            if (have < want && tick >= nextLogin[c.id] && online.size() < Native950Bots.MAX_BOTS - 8) {
                login(c, false);
                nextLogin[c.id] = tick + 6 + random.nextInt(40);
            } else if (have > want + 3 && !here.isEmpty()) {
                Native950LiveBrain oldest = null;
                for (Native950LiveBrain b : here) if (b.conversation == null && !b.atEvent() && (oldest == null || b.tick > oldest.tick)) oldest = b;
                if (oldest != null) oldest.beginLeaving();
            }
        }
    }

    private Native950LivePersona choosePersona(Native950LiveCity c) {
        List<Native950LivePersona> pool = Native950LivePersona.pool();
        for (int attempt = 0; attempt < 60; attempt++) {
            Native950LivePersona p = pool.get(random.nextInt(pool.size()));
            if (onlinePersonas.contains(p.index)) continue;
            if (p.homeCity != c.id && random.nextInt(100) < 82) continue;
            if (!p.mayVisit(c.id) || world.isOnline(p.username)) continue;
            return p;
        }
        for (Native950LivePersona p : pool) if (!onlinePersonas.contains(p.index) && p.mayVisit(c.id) && !world.isOnline(p.username)) return p;
        return null;
    }

    private void login(Native950LiveCity c, boolean initial) { login(c, initial, null, null, false); }
    private void login(Native950LiveCity c, boolean initial, Native950LiveBrain companion, WorldTile companionTile, boolean companionArriving) {
        Native950LivePersona persona = choosePersona(c);
        if (persona == null) return;
        Random r = new Random(persona.seed ^ (tick * 31L + logins));
        int[] outfit = Native950LiveGear.loadout(persona, r);
        Native950LiveBrain brain = new Native950LiveBrain(this, persona, c, outfit, r.nextLong());
        boolean lodestone = companion != null ? companionArriving : !initial && random.nextInt(100) < 30;
        WorldTile tile;
        if (companion != null) { brain.leader = companion; tile = brain.near(companionTile); }
        else {
            try { tile = lodestone ? c.lodestone : brain.firstSpot(); }
            catch (RuntimeException planning) { tile = null; }
        }
        if (tile == null || !World.isFloorFree(tile.getPlane(), tile.getX(), tile.getY())) tile = c.lodestone;
        if (lodestone || companion != null) brain.activity = null;
        int median = 4500, session = (int) Math.round(median * Math.exp(r.nextGaussian() * 0.65));
        session = Math.max(600, Math.min(20000, session));
        brain.sessionEnd = companion != null ? companion.sessionEnd + 50 + r.nextInt(400) : initial ? 100 + r.nextInt(session) : session;
        final boolean arriving = lodestone;
        try {
            long id = world.bots().spawn(persona.key, tile, brain, p -> {
                persona.apply(p, outfit);
                if (arriving) { p.setNextAnimation(new Animation(16386)); p.setNextGraphics(new Graphics(3018)); }
            });
            online.put(id, brain); idOf.put(brain, id); onlinePersonas.add(persona.index);
            world.bots().withBot(id, api -> byPlayer.put(api.player(), brain));
            logins++;
            if (arriving) schedule(4, () -> { if (idOf.containsKey(brain)) world.bots().withBot(id, api -> api.animate(16393)); });
            // Some players come online together and play as a pair or a small group.
            if (companion == null && random.nextInt(100) < 12 && online.size() < Native950Bots.MAX_BOTS - 12) {
                int friends = random.nextInt(100) < 75 ? 1 : 2;
                for (int i = 0; i < friends; i++) login(c, initial, brain, tile, arriving);
            }
        } catch (RuntimeException failure) {
            spawnFailures++;
            System.err.println("[Live bots] Login " + persona.display + " failed: " + failure);
        }
    }

    private void logout(Native950LiveBrain brain) {
        Long id = idOf.get(brain);
        forget(brain);
        if (id != null) world.bots().despawn(id);
        logouts++;
    }

    Native950LiveCity travelDestination(Native950LiveBrain brain) {
        List<Native950LiveCity> options = new ArrayList<>();
        for (Native950LiveCity c : cities) if (c != brain.city && brain.persona.mayVisit(c.id)) for (int i = 0; i < Math.max(1, target(c) / 6); i++) options.add(c);
        if (options.isEmpty()) return null;
        travels++;
        return options.get(random.nextInt(options.size()));
    }

    /** Lodestones of places the population does not cover: teleporting there is leaving the area. */
    private static final int[][] AWAY = {{3214, 2955}, {2366, 3480}, {2712, 3678}, {2761, 3148}, {2532, 2872}, {2254, 3150},
            {3216, 2717}, {3143, 3636}};
    WorldTile awayLodestone(Random r) { int[] t = AWAY[r.nextInt(AWAY.length)]; return new WorldTile(t[0], t[1] - 1, 0); }

    // ------------------------------------------------------------------ shared queries for brains

    boolean occupied(WorldTile t, Native950LiveBrain except) {
        for (Map.Entry<Native950LiveBrain, Long> e : idOf.entrySet()) {
            Native950LiveBrain b = e.getKey();
            if (b == except || b.activity == null) continue;
            if (b.activity instanceof Native950LiveBrain.Idle && ((Native950LiveBrain.Idle) b.activity).spot != null && ((Native950LiveBrain.Idle) b.activity).spot.matches(t)) return true;
        }
        return false;
    }

    /** Another character (simulated or real) within radius, chosen at random. */
    Player nearestPlayer(Player p, int radius, Random r) {
        List<Player> near = new ArrayList<>();
        for (Player other : World.getPlayers()) {
            if (other == null || other == p || other.hasFinished() || other.getPlane() != p.getPlane()) continue;
            if (Math.max(Math.abs(other.getX() - p.getX()), Math.abs(other.getY() - p.getY())) <= radius) near.add(other);
        }
        return near.isEmpty() ? null : near.get(r.nextInt(near.size()));
    }

    /** Live NPCs at a site, refreshed every few ticks; the returned list is the caller's own copy. */
    List<NPC> siteNpcs(Native950LiveCity.Site site) {
        Object[] cached = npcCache.get(site);
        if (cached == null || tick - (Integer) cached[0] > 6) {
            cached = new Object[]{tick, Native950LiveCity.npcs(site, 4)};
            npcCache.put(site, cached);
        }
        @SuppressWarnings("unchecked") List<NPC> list = (List<NPC>) cached[1];
        List<NPC> out = new ArrayList<>(list.size());
        for (NPC npc : list) if (!npc.hasFinished() && !npc.isDead()) out.add(npc);
        return out;
    }

    void combatReady(Native950LiveBrain brain) {
        try { Native950ActionBar.botRevolution(brain.me()); } catch (RuntimeException unsupported) { /* auto-attacks only */ }
    }

    List<Native950LiveBrain> brainsNear(Player p, int radius) {
        List<Native950LiveBrain> out = new ArrayList<>();
        for (Map.Entry<Player, Native950LiveBrain> e : byPlayer.entrySet()) {
            Player other = e.getKey();
            if (other == p || other.hasFinished() || other.getPlane() != p.getPlane()) continue;
            if (Math.max(Math.abs(other.getX() - p.getX()), Math.abs(other.getY() - p.getY())) <= radius && !e.getValue().logoutRequested) out.add(e.getValue());
        }
        out.sort((a, b) -> Integer.compare(Native950LiveBrain.dist(a.me(), p), Native950LiveBrain.dist(b.me(), p)));
        return out;
    }

    // ------------------------------------------------------------------ delayed reactions

    private static final class Scheduled { final int at; final Runnable action; Scheduled(int at, Runnable action) { this.at = at; this.action = action; } }
    private void schedule(int delay, Runnable action) { scheduled.add(new Scheduled(tick + Math.max(1, delay), action)); }
    private void runScheduled() {
        if (scheduled.isEmpty()) return;
        List<Scheduled> due = new ArrayList<>();
        for (Scheduled s : scheduled) if (s.at <= tick) due.add(s);
        scheduled.removeAll(due);
        for (Scheduled s : due) {
            try { s.action.run(); } catch (RuntimeException failure) { System.err.println("[Live bots] Reaction failed: " + failure); }
        }
    }

    // ------------------------------------------------------------------ conversations between simulated players

    static final class Conversation {
        final Native950LiveBrain a, b; final Native950LiveChat.Exchange exchange; final int skill, level;
        int turn, nextAt;
        Conversation(Native950LiveBrain a, Native950LiveBrain b, Native950LiveChat.Exchange exchange, int skill, int level, int at) {
            this.a = a; this.b = b; this.exchange = exchange; this.skill = skill; this.level = level; nextAt = at;
        }
    }

    void startConversation(Native950LiveBrain initiator) { startConversation(initiator, null); }
    /** With a preferred partner (a friend), that partner only; otherwise any idle player close by. */
    void startConversation(Native950LiveBrain initiator, Native950LiveBrain preferred) {
        if (conversations.size() >= 14 || initiator.conversation != null) return;
        if (preferred == null && !initiator.idleMode()) return;
        Player p = initiator.me();
        List<Native950LiveBrain> partners = new ArrayList<>();
        if (preferred != null) {
            if (online(preferred) && preferred.conversation == null && !preferred.speaking() && !preferred.leaving
                    && Native950LiveBrain.dist(preferred.me(), p) <= 4) partners.add(preferred);
        } else for (Native950LiveBrain other : brainsNear(p, 4))
            if (other.conversation == null && other.idleMode() && other.persona.social > 0.2 && !other.speaking()) partners.add(other);
        if (partners.isEmpty()) return;
        Native950LiveBrain partner = partners.get(random.nextInt(partners.size()));
        Native950LiveChat.Exchange exchange = Native950LiveChat.EXCHANGES.get(random.nextInt(Native950LiveChat.EXCHANGES.size()));
        int skill = random.nextInt(Native950LivePersona.SKILL_COUNT);
        Conversation c = new Conversation(initiator, partner, exchange, skill, partner.persona.level(skill), tick + 1);
        initiator.conversation = c; partner.conversation = c;
        conversations.add(c); conversationsStarted++;
        initiator.me().setNextFaceEntity(partner.me());
        partner.me().setNextFaceEntity(initiator.me());
        if (random.nextDouble() < initiator.persona.emotive + 0.15) initiator.emote(Native950LiveBrain.WAVE);
    }

    private void tickConversations() {
        for (Conversation c : new ArrayList<>(conversations)) {
            boolean broken = !idOf.containsKey(c.a) || !idOf.containsKey(c.b) || c.a.leaving || c.b.leaving
                    || Native950LiveBrain.dist(c.a.me(), c.b.me()) > 8;
            if (broken) { endConversation(c); continue; }
            if (tick < c.nextAt || c.a.speaking() || c.b.speaking()) continue;
            if (c.turn >= c.exchange.turns.length) {
                Native950LiveBrain listener = c.turn % 2 == 0 ? c.b : c.a;
                if (random.nextInt(3) == 0) listener.emote(random.nextBoolean() ? Native950LiveBrain.LAUGH : Native950LiveBrain.YES);
                endConversation(c); continue;
            }
            Native950LiveBrain speaker = c.turn % 2 == 0 ? c.a : c.b;
            String[] pool = c.exchange.turns[c.turn];
            String line = Native950LiveChat.fillConversation(Native950LiveChat.pick(pool, random), random, c.skill, c.level);
            speaker.say(line);
            c.turn++;
            c.nextAt = tick + 3 + line.length() / 8 + random.nextInt(6);
        }
    }

    private void endConversation(Conversation c) {
        conversations.remove(c);
        for (Native950LiveBrain b : new Native950LiveBrain[]{c.a, c.b}) {
            if (b.conversation == c) b.conversation = null;
            if (idOf.containsKey(b)) try { b.me().setNextFaceEntity(null); } catch (RuntimeException gone) { }
        }
    }

    // ------------------------------------------------------------------ reacting to real players

    /** Public chat from a human, after the social service queued it. */
    static void humanChat(Player speaker, String text) {
        Native950LiveBots live = active;
        if (live == null || speaker == null || text == null || speaker.isBot()) return;
        try { live.heard(speaker, text); } catch (RuntimeException failure) { System.err.println("[Live bots] heard: " + failure); }
    }

    private void heard(Player human, String text) {
        List<Native950LiveBrain> near = brainsNear(human, 13);
        if (near.isEmpty()) return;
        String lower = text.toLowerCase(Locale.ROOT);
        int replies = 0;
        // Someone was named: they answer first.
        for (Native950LiveBrain b : near) {
            String name = b.persona.display.toLowerCase(Locale.ROOT);
            if (name.length() >= 3 && (lower.contains(name) || lower.contains(name.replace(" ", "")))) {
                Native950LiveChat.Heard kind = Native950LiveChat.classify(text);
                String reply = kind == Native950LiveChat.Heard.QUESTION ? answer(b, human, text)
                        : kind == Native950LiveChat.Heard.GREETING ? Native950LiveChat.line(Native950LiveChat.Topic.GREET_REPLY, random)
                        : kind == Native950LiveChat.Heard.BOT ? Native950LiveChat.line(Native950LiveChat.Topic.BOT_DENY, random)
                        : Native950LiveChat.pick(new String[]{"?", "yes?", "what", "yeah?", "hm?", "hi", "me?"}, random);
                reply(b, human, reply, 2 + random.nextInt(4));
                replies++;
                break;
            }
        }
        if (replies > 0) return;
        Native950LiveChat.Heard kind = Native950LiveChat.classify(text);
        int max; double chance;
        switch (kind) {
            case GREETING: max = 2; chance = 0.35; break;
            case BOT: max = 2; chance = 0.55; break;
            case QUESTION: max = 1; chance = Native950LiveChat.placeAsked(text) != null ? 0.85 : 0.45; break;
            case GZ: max = 1; chance = 0.9; break;
            case BYE: max = 1; chance = 0.25; break;
            case TRADE: max = 1; chance = 0.25; break;
            case LAUGH: max = 1; chance = 0.15; break;
            case THANKS: max = 1; chance = 0.25; break;
            default: max = 1; chance = 0.07;
        }
        for (Native950LiveBrain b : near) {
            if (replies >= max) break;
            if (b.tick - b.lastHumanReply < 25 || b.leaving || b.conversation != null) continue;
            double willing = chance * (0.35 + b.persona.social) * (kind == Native950LiveChat.Heard.QUESTION ? 1.3 : 1.0);
            if (kind == Native950LiveChat.Heard.GZ) { if (b.tick - b.lastLevelUp > 40) continue; willing = 0.9; }
            if (random.nextDouble() >= willing) continue;
            String reply;
            switch (kind) {
                case GREETING: reply = Native950LiveChat.line(Native950LiveChat.Topic.GREET_REPLY, random); break;
                case BOT: reply = Native950LiveChat.line(Native950LiveChat.Topic.BOT_DENY, random); break;
                case QUESTION: reply = answer(b, human, text); break;
                case GZ: reply = Native950LiveChat.line(Native950LiveChat.Topic.THANKS, random); break;
                case BYE: reply = Native950LiveChat.pick(new String[]{"cya", "bye", "later", "gn", "o/"}, random); break;
                case TRADE: reply = Native950LiveChat.pick(new String[]{"how much?", "no ty", "what price", "pm me", "got any more?", "ge is cheaper lol"}, random); break;
                case LAUGH: reply = Native950LiveChat.line(Native950LiveChat.Topic.LAUGH, random); break;
                case THANKS: reply = Native950LiveChat.pick(new String[]{"np", "no problem", "np :)", "anytime"}, random); break;
                default: reply = random.nextBoolean() ? Native950LiveChat.line(Native950LiveChat.Topic.LAUGH, random) : Native950LiveChat.line(Native950LiveChat.Topic.AGREE, random);
            }
            reply(b, human, reply, 2 + replies * 3 + random.nextInt(5));
            replies++;
        }
    }

    private void reply(Native950LiveBrain b, Player human, String text, int delay) {
        b.lastHumanReply = b.tick;
        humanReplies++;
        schedule(delay, () -> {
            if (!idOf.containsKey(b)) return;
            if (random.nextInt(3) == 0) b.me().setNextFaceWorldTile(new WorldTile(human));
            b.say(text);
        });
    }

    private String answer(Native950LiveBrain b, Player human, String question) {
        String place = Native950LiveChat.placeAsked(question);
        if (place != null) {
            Native950LiveCity.Site site = b.city.answer(place, b.me());
            if (site != null) return Native950LiveChat.direction(site.label, site.x - b.me().getX(), site.y - b.me().getY(), random);
            for (Native950LiveCity c : cities) if (c.key.equals(place) || (place.equals("rimmington") && c.id == Native950LiveCity.PORT_SARIM)) {
                if (c == b.city) return Native950LiveChat.pick(new String[]{"ur in " + c.name + " lol", "this is " + c.name, "u are here lol"}, random);
                return Native950LiveChat.pick(new String[]{"use the lodestone", "lodestone teleport", "just tele there",
                        Native950LiveChat.direction(c.name, c.lodestone.getX() - b.me().getX(), c.lodestone.getY() - b.me().getY(), random)}, random);
            }
        }
        Player p = b.me();
        return Native950LiveChat.generalAnswer(question, random, p.getSkills().getCombatLevelWithSummoning(), p.getSkills().getTotalLevel());
    }

    /** A real player's emote: someone nearby may wave back, laugh along or join the dance. */
    static void humanEmote(Player player, int row) {
        Native950LiveBots live = active;
        if (live == null || player == null || player.isBot()) return;
        try { live.onHumanEmote(player, row); } catch (RuntimeException failure) { System.err.println("[Live bots] emote: " + failure); }
    }
    private void onHumanEmote(Player human, int row) {
        int answer;
        switch (row) {
            case Native950LiveBrain.WAVE: case Native950LiveBrain.BOW: case Native950LiveBrain.SALUTE: case Native950LiveBrain.BECKON: answer = Native950LiveBrain.WAVE; break;
            case Native950LiveBrain.DANCE: case Native950LiveBrain.JIG: case Native950LiveBrain.HEADBANG: case Native950LiveBrain.TWIRL: answer = row; break;
            case Native950LiveBrain.LAUGH: case Native950LiveBrain.JUMP: case Native950LiveBrain.CHEER: case Native950LiveBrain.CLAP: answer = random.nextBoolean() ? Native950LiveBrain.LAUGH : Native950LiveBrain.CLAP; break;
            case Native950LiveBrain.ANGRY: case Native950LiveBrain.RASPBERRY: answer = random.nextBoolean() ? Native950LiveBrain.SHRUG : Native950LiveBrain.RASPBERRY; break;
            default: return;
        }
        boolean dance = answer == Native950LiveBrain.DANCE || answer == Native950LiveBrain.JIG || answer == Native950LiveBrain.HEADBANG || answer == Native950LiveBrain.TWIRL;
        int joined = 0, max = dance ? 3 : 1;
        for (Native950LiveBrain b : brainsNear(human, 7)) {
            if (joined >= max) break;
            if (!b.idleMode() || random.nextDouble() > 0.15 + b.persona.emotive * 0.6 + b.persona.social * 0.2) continue;
            joined++; emoteReplies++;
            final Native950LiveBrain who = b; final int emote = answer;
            schedule(2 + random.nextInt(5) + joined * 2, () -> {
                if (!idOf.containsKey(who)) return;
                who.me().setNextFaceWorldTile(new WorldTile(human));
                who.emote(emote);
                if (dance && random.nextInt(4) == 0) who.say(Native950LiveChat.line(Native950LiveChat.Topic.DANCE, random));
            });
        }
    }

    /** Fireworks for anyone near the population: simulated players react, and celebrate their own. */
    static void levelUp(Player player, int skill, int level) {
        Native950LiveBots live = active;
        if (live == null || player == null) return;
        try { live.onLevelUp(player, skill, level); } catch (RuntimeException failure) { System.err.println("[Live bots] levelUp: " + failure); }
    }

    private void onLevelUp(Player player, int skill, int level) {
        Native950LiveBrain self = byPlayer.get(player);
        boolean big = level >= 99, round = level % 10 == 0 || level >= 90;
        if (self != null) {
            self.lastLevelUp = self.tick;
            double announce = big ? 0.95 : round ? 0.2 + self.persona.chatty * 0.4 : 0.03 + self.persona.chatty * 0.1;
            if (level < 10) announce *= 0.2;
            Native950LiveChat.Topic topic = big ? Native950LiveChat.Topic.LEVEL_BIG : level < 40 ? Native950LiveChat.Topic.LEVEL_LOW : Native950LiveChat.Topic.LEVEL_SELF;
            if (random.nextDouble() < announce) self.say(Native950LiveChat.fill(Native950LiveChat.line(topic, random), random, skill, level), 1);
            if (big) self.emote(random.nextBoolean() ? Native950LiveBrain.CHEER : Native950LiveBrain.JUMP);
        }
        // Strangers mostly ignore each other's ordinary levels; a 99 (or a real player levelling beside them) gets a gz.
        int responders = 0, max = big ? 5 : self == null ? 3 : round ? 1 : 0;
        if (max == 0) return;
        for (Native950LiveBrain b : brainsNear(player, big ? 16 : 11)) {
            if (responders >= max) break;
            double chance = self == null ? 0.2 + b.persona.social * 0.4 + (big ? 0.4 : 0) : big ? 0.3 + b.persona.social * 0.5 : 0.04 + b.persona.social * 0.12;
            if (b.leaving || random.nextDouble() >= chance) continue;
            responders++;
            gzSent++;
            final Native950LiveBrain who = b;
            schedule(2 + random.nextInt(6) + responders * 2, () -> { if (idOf.containsKey(who)) who.say(Native950LiveChat.line(Native950LiveChat.Topic.GZ, random)); });
        }
    }

    void tradeRequested(Native950LiveBrain b, Player viewer) {
        int roll = random.nextInt(100);
        if (roll < 40) {
            String reply = b.persona.ironman && random.nextBoolean()
                    ? Native950LiveChat.pick(new String[]{"im an ironman", "ironman sorry", "cant trade, iron btw", "iron lol"}, random)
                    : Native950LiveChat.line(Native950LiveChat.Topic.TRADE_REPLY, random);
            reply(b, viewer, reply, 3 + random.nextInt(5));
        } else if (roll < 50) schedule(2 + random.nextInt(3), () -> { if (idOf.containsKey(b)) b.emote(random.nextBoolean() ? Native950LiveBrain.NO : Native950LiveBrain.SHRUG); });
    }

    void privateMessage(Native950LiveBrain b, String from, String text) {
        if (Native950LivePersona.usernameFor(from) != null) return;  // another simulated player: no PM ping-pong
        if (b.persona.afk > 0.8 && random.nextBoolean()) return; // AFK: never sees it
        if (random.nextInt(100) < 12) return;                   // or simply doesn't answer
        Native950LiveChat.Heard kind = Native950LiveChat.classify(text);
        String reply;
        switch (kind) {
            case BOT: reply = Native950LiveChat.line(Native950LiveChat.Topic.BOT_DENY, random); break;
            case QUESTION: reply = random.nextInt(4) == 0 ? Native950LiveChat.line(Native950LiveChat.Topic.PM_BUSY, random) : answer(b, null, text); break;
            case TRADE: reply = Native950LiveChat.pick(new String[]{"not selling sorry", "what price?", "no ty", "check the ge"}, random); break;
            case BYE: reply = Native950LiveChat.pick(new String[]{"cya", "bye", "later"}, random); break;
            default: reply = random.nextInt(5) == 0 ? Native950LiveChat.line(Native950LiveChat.Topic.PM_BUSY, random) : Native950LiveChat.line(Native950LiveChat.Topic.PM_REPLY, random);
        }
        String[] styled = Native950LiveChat.stylize(reply, b.persona.typing, random);
        int delay = 4 + styled[0].length() / 6 + random.nextInt(10);
        schedule(delay, () -> {
            Long id = idOf.get(b);
            if (id != null && world.bots().privateMessage(id, from, styled[0])) pmReplies++;
        });
    }

    // ------------------------------------------------------------------ reporting

    private final java.util.ArrayDeque<String> recentChat = new java.util.ArrayDeque<>();
    void recordChat(Native950LiveBrain b, String text) {
        recentChat.addLast(b.city.name + " | " + b.persona.display + " (" + b.activityName() + "): " + text);
        while (recentChat.size() > 300) recentChat.removeFirst();
    }
    List<String> recentChat() { return new ArrayList<>(recentChat); }

    List<Native950LiveBrain> brains() { return Collections.unmodifiableList(new ArrayList<>(online.values())); }
    int count() { return online.size(); }

    public String status() {
        world.bots().checkThread();
        prune();
        StringBuilder out = new StringBuilder("Live players: " + online.size() + (running ? "" : " (stopped)"));
        for (Native950LiveCity c : cities) {
            int n = 0; for (Native950LiveBrain b : online.values()) if (b.city == c) n++;
            out.append(" | ").append(c.name).append(' ').append(n).append('/').append(target(c));
        }
        Map<String, Integer> doing = new TreeMap<>();
        for (Native950LiveBrain b : online.values()) doing.merge(b.activityName(), 1, Integer::sum);
        out.append(" | doing ").append(doing);
        out.append(" | logins ").append(logins).append(" logouts ").append(logouts).append(" replies ").append(humanReplies)
           .append(" gz ").append(gzSent).append(" pms ").append(pmReplies).append(" chats ").append(conversationsStarted)
           .append(" portables ").append(portablesDeployed)
           .append(" failures ").append(world.bots().failures() + spawnFailures);
        out.append(" | events ").append(events.status()).append(" (seen ").append(events.seen).append(" calls ").append(events.calls)
           .append(" joins ").append(events.joins).append(" arrivals ").append(events.arrivals).append(')');
        return out.toString();
    }

    /** One line per online player, for the server log or a deeper status command. */
    String roster(int limit) {
        StringBuilder out = new StringBuilder();
        int n = 0;
        for (Native950LiveBrain b : online.values()) {
            if (n++ >= limit) break;
            Player p = b.me();
            out.append(b.persona.display).append(" [").append(b.persona.archetype.name().toLowerCase(Locale.ROOT)).append(" cb")
               .append(p.getSkills().getCombatLevelWithSummoning()).append("] ").append(b.city.name).append(' ').append(b.activityName())
               .append(" @").append(p.getX()).append(',').append(p.getY()).append('\n');
        }
        return out.toString();
    }

    static Map<String, String> displayNames() {
        Map<String, String> names = new HashMap<>();
        for (Native950LivePersona p : Native950LivePersona.pool()) names.put(p.username, p.display);
        return names;
    }
}
