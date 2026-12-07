package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.World;
import com.rs.game.WorldTile;
import com.rs.game.player.Player;
import io.netty.channel.embedded.EmbeddedChannel;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.function.Consumer;
import java.util.function.Supplier;

/**
 * World-owned clientless native players. Call through Native950World.execute from other threads.
 * Identity handles never repeat during this process, unlike protocol player slots. No saves,
 * login handlers, viewport encoders, legacy scheduler tasks or startup populations are installed.
 */
public final class Native950Bots {
    public enum StopReason { DESPAWNED, REPLACED, FAILED, SHUTDOWN }
    public enum State { RUNNING, PAUSED }
    public static final String NAME_PREFIX = "bot-";
    /**
     * Ceiling independent of the protocol's shared 2047 slots. The living-world population runs about
     * 450 actors by default across sixteen cities; the remainder is headroom for development spawns.
     */
    public static final int MAX_BOTS = 800;
    private final Native950World world;
    private final Native950Social social;
    private final Thread thread;
    private final Map<Long, Bot> bots = new LinkedHashMap<>();
    private final Map<String, Supplier<? extends Native950BotScript>> scripts = new LinkedHashMap<>();
    private long sequence, failures;
    private boolean clearing;
    private Native950ItemCatalog catalog;

    Native950Bots(Native950World world, Thread thread, Native950Social social) {
        this.world = world; this.thread = thread; this.social = social;
        scripts.put("idle", Native950BotScript::idle);
    }
    void checkThread() {
        if (Thread.currentThread() != thread) throw new IllegalStateException("Bots belong to the native world thread; use world.execute");
    }
    Native950World world() { return world; }
    Native950Social social() { return social; }
    boolean contains(Bot bot) { checkThread(); return bots.get(bot.id) == bot && !bot.closing; }
    boolean owns(Bot bot) { checkThread(); return bots.get(bot.id) == bot; }
    /** Register an application behavior once. The supplier must return a fresh script per bot. */
    public void registerScript(String name, Supplier<? extends Native950BotScript> factory) {
        checkThread(); Objects.requireNonNull(factory, "factory");
        if (name == null || !name.matches("[a-z][a-z0-9_-]{0,31}")) throw new IllegalArgumentException("Invalid script name");
        if (scripts.containsKey(name)) throw new IllegalArgumentException("Script already registered: " + name);
        scripts.put(name, factory);
    }
    public List<String> scripts() { checkThread(); return Collections.unmodifiableList(new ArrayList<>(scripts.keySet())); }
    public Native950BotScript createScript(String name) {
        checkThread(); Supplier<? extends Native950BotScript> factory = scripts.get(name);
        if (factory == null) throw new IllegalArgumentException("Unknown bot script: " + name);
        return Objects.requireNonNull(factory.get(), "Script factory returned null");
    }
    public int count() { checkThread(); return bots.size(); }
    public long failures() { checkThread(); return failures; }
    static boolean reservedName(String username) {
        return username != null && username.trim().toLowerCase(Locale.ROOT).startsWith(NAME_PREFIX);
    }
    public static String username(String key) {
        if (key == null || !key.toLowerCase(Locale.ROOT).matches("[a-z0-9]{1,8}"))
            throw new IllegalArgumentException("Bot key must be 1-8 letters or digits");
        return NAME_PREFIX + key.toLowerCase(Locale.ROOT);
    }

    public long spawn(String key, WorldTile tile, Native950BotScript script) {
        return spawn(key, tile, script, p -> { });
    }
    /** Initializer sets native stats, equipment and appearance before onStart and first publication. */
    public long spawn(String key, WorldTile tile, Native950BotScript script, Consumer<Player> initializer) {
        checkThread(); Objects.requireNonNull(script, "script"); Objects.requireNonNull(initializer, "initializer");
        String name = username(key);
        if (clearing || bots.size() >= MAX_BOTS) throw new IllegalStateException("Bot population limit reached or clearing");
        if (!Cache.isFlatReadOnly()) throw new IllegalStateException("Bots require the native read-only cache");
        if (tile == null || tile.getX() < 0 || tile.getX() > 16383 || tile.getY() < 0 || tile.getY() > 16383
                || tile.getPlane() < 0 || tile.getPlane() > 3) throw new IllegalArgumentException("Invalid bot spawn tile");
        World.getRegion(tile.getRegionId(), true);
        if (!World.isFloorFree(tile.getPlane(), tile.getX(), tile.getY()))
            throw new IllegalArgumentException("Bot spawn tile is blocked or collision has not loaded");
        int slot = world.reserveBot(name);
        if (slot == 0) throw new IllegalStateException("Bot name is occupied or the native world is full");
        EmbeddedChannel channel = new EmbeddedChannel(new Native950BotChannel());
        Bot bot = null;
        Player player = null;
        try {
            player = Player.createNative950Bot(name, new WorldTile(tile), channel);
            player.setDisplayName(Character.toUpperCase(key.charAt(0)) + key.substring(1).toLowerCase(Locale.ROOT));
            player.setActive(true);
            player.setRunning(true);
            player.setCompleted();
            Native950Interactions.ensureLegacyFields(player);
            Native950World.installVarpSink(player);
            World.addNative950Player(player, slot);
            world.claimBot(slot, name, player);
            World.updateEntityRegion(player);
            player.loadMapRegions();
            player.setClientHasLoadedMapRegion();
            if (catalog == null) catalog = new Native950ItemCatalog(Collections.emptyList()).withLegacyDrops();
            Native950Containers containers = new Native950Containers(player, catalog);
            Native950Skilling.attach(player, containers);
            Native950Abilities.attach(player);
            world.nativeCombat().attach(player);
            bot = new Bot(++sequence, player, channel, containers);
            bot.owner = this;
            bot.api = new Native950BotApi(this, bot);
            script.bind(bot.api); // a reused instance must not stop another bot's script
            bot.script = script;
            bot.scriptName = Objects.requireNonNull(script.name(), "script name");
            bots.put(bot.id, bot);
            social.join(bot.endpoint);
            initializer.accept(player);
            if (!contains(bot)) throw new IllegalStateException("Bot was removed during initialization");
            if (!name.equals(player.getUsername()) || player.getIndex() != slot || !player.isActive() || player.hasFinished())
                throw new IllegalStateException("Initializer changed the bot's lifecycle identity");
            player.getAppearence().generateAppearenceData();
            if (player.getAppearence().getAppeareanceData() == null)
                throw new IllegalArgumentException("Bot appearance cannot be encoded by revision 950");
            script.start();
            if (!contains(bot)) throw new IllegalStateException("Bot was removed during onStart");
            return bot.id;
        } catch (Throwable failure) {
            failures++;
            System.err.println("[Valthyron952 Bots] Spawn " + name + ": " + failure);
            if (bot != null && bots.get(bot.id) == bot) remove(bot, StopReason.FAILED);
            else if (bot == null || !bot.closing) {
                if (player != null) {
                    cleanup(player);
                    if (World.getPlayers().get(slot) == player) World.removeNative950Player(player);
                    world.freeBot(slot, player);
                }
                world.release(slot, name);
                channel.finishAndReleaseAll();
            }
            throw propagate(failure);
        }
    }

    public boolean despawn(long id) {
        checkThread(); Bot bot = bots.get(id);
        if (bot == null) return false;
        remove(bot, StopReason.DESPAWNED); return true;
    }
    public int clear() { return clear(StopReason.DESPAWNED); }
    int clear(StopReason reason) {
        checkThread(); if (clearing) return 0;
        clearing = true;
        int count = bots.size();
        try { for (Bot bot : new ArrayList<>(bots.values())) remove(bot, reason); }
        finally { clearing = false; }
        return count;
    }
    public boolean pause(long id, boolean paused) {
        checkThread(); Bot bot = bots.get(id); if (bot == null) return false;
        if (paused) bot.api.cancelActions();
        bot.state = paused ? State.PAUSED : State.RUNNING;
        return true;
    }
    public boolean replaceScript(long id, Native950BotScript script) {
        checkThread(); Objects.requireNonNull(script, "script");
        Bot bot = bots.get(id); if (bot == null) return false;
        String scriptName = Objects.requireNonNull(script.name(), "script name");
        script.bind(bot.api);
        try {
            bot.script.stop(StopReason.REPLACED);
            if (!contains(bot)) return false;
            bot.api.cancelActions();
            bot.script = script;
            bot.scriptName = scriptName;
            script.start();
            return contains(bot);
        } catch (Throwable failure) { failed(bot, "replace", failure); return false; }
    }
    /** Executes a native operation on a live identity; useful for tools and content adapters. */
    public boolean withBot(long id, Consumer<Native950BotApi> operation) {
        checkThread(); Objects.requireNonNull(operation, "operation");
        Bot bot = bots.get(id); if (bot == null) return false;
        try { operation.accept(bot.api); return true; }
        catch (Throwable failure) { failed(bot, "operation", failure); throw propagate(failure); }
    }
    public List<Snapshot> snapshots() {
        checkThread(); List<Snapshot> result = new ArrayList<>();
        for (Bot bot : bots.values()) result.add(new Snapshot(bot));
        return Collections.unmodifiableList(result);
    }
    void tickInput() {
        phase("input", bot -> {
            if (!bot.channel.isActive() || !bot.player.isActive() || bot.player.hasFinished()) {
                remove(bot, StopReason.DESPAWNED); return;
            }
            Native950ChargePack.tick(bot.player);
            Native950Abilities.tick(bot.player);
            Native950Vitals.tick(bot.player);
            if (bot.player.isDead() && !bot.dead) { bot.dead = true; bot.script.onDeath(); }
            else if (!bot.player.isDead()) bot.dead = false;
            if (contains(bot) && bot.state == State.RUNNING) bot.script.pulse();
        });
    }
    void tickMove() {
        phase("move", bot -> {
            Player p = bot.player;
            Native950Dungeoneering.tick(p);
            p.processEntity();
            if (Native950BossHooks.walkRefused(p)) p.resetWalkSteps();
            p.processEntityUpdate();
            Native950Familiars.tick(p);
            Native950Necromancy.tick(p);
            Native950WeaponPoison.tick(p);
            Native950Instances.sweep(p);
            p.consumeNative950MapRefresh();
            p.setClientHasLoadedMapRegion();
            if (bot.state == State.RUNNING) bot.script.afterMovement();
            if (!contains(bot)) return;
            Native950Containers.Snapshot worn = bot.containers.equipmentSnapshot();
            if (!worn.same(bot.worn)) { p.getAppearence().generateAppearenceData(); bot.worn = worn; }
        });
    }
    void tickEnd() { phase("end", bot -> bot.player.resetMasks()); }
    private void phase(String phase, Consumer<Bot> action) {
        for (Bot bot : new ArrayList<>(bots.values())) {
            if (!contains(bot)) continue;
            try { action.accept(bot); }
            catch (Throwable failure) { failed(bot, phase, failure); }
        }
    }
    private void failed(Bot bot, String phase, Throwable failure) {
        failures++;
        System.err.println("[Valthyron952 Bots] " + bot.player.getUsername() + " " + phase + ": " + failure);
        remove(bot, StopReason.FAILED);
    }
    private void remove(Bot bot, StopReason reason) {
        if (bot.closing || bots.get(bot.id) != bot) return;
        bot.closing = true;
        // onStop may release script resources, but cannot schedule new bot actions through its API.
        attempt(() -> bot.script.stop(reason));
        attempt(() -> social.leave(bot.endpoint));
        cleanup(bot.player);
        attempt(() -> world.frames().release(bot.player));
        attempt(() -> World.removeNative950Player(bot.player));
        world.freeBot(bot.slot, bot.player);
        bots.remove(bot.id);
        attempt(() -> bot.channel.finishAndReleaseAll());
        world.clearNpcsIfUnoccupied();
    }
    /** Every cleanup is independent: one content failure must never leak the actor or its slot. */
    private void cleanup(Player p) {
        attempt(() -> p.getActionManager().forceStop());
        attempt(() -> p.setRouteEvent(null));
        attempt(() -> world.nativeCombat().detach(p));
        attempt(() -> Native950GrandExchange.onLogout(p));
        attempt(() -> Native950Dungeoneering.onLogout(p));
        attempt(() -> Native950HunterBigGame.onLogout(p));
        attempt(() -> Native950DivinationEchoes.onLogout(p));
        attempt(() -> Native950AgilitySerenity.onLogout(p));
        attempt(() -> Native950Housing.onLogout(p));
        attempt(() -> Native950QuestHooks.onLogout(p));
        attempt(() -> Native950BossHooks.onLogout(p));
        attempt(() -> Native950Instances.onLogout(p));
        attempt(() -> Native950Gravestones.onLogout(p));
        attempt(() -> Native950WarriorsGuild.onLogout(p));
        attempt(() -> Native950Familiars.onLogout(p));
        attempt(() -> Native950Necromancy.onLogout(p));
        attempt(() -> Native950QuestNpcs.onLogout(p));
        attempt(() -> Native950RestlessGhost.onLogout(p));
        attempt(() -> Native950Abilities.close(p));
        attempt(() -> Native950ChargePack.close(p));
        attempt(() -> Native950Skilling.detach(p));
        attempt(() -> Native950RuneMetrics.close(p));
        attempt(() -> Native950CombatPreferences.close(p));
        attempt(() -> Native950Grouping.close(p));
        attempt(() -> Native950FireSpirit.forget(p));
        attempt(() -> Native950FaceLock.release(p));
    }
    private void attempt(Runnable cleanup) {
        try { cleanup.run(); }
        catch (Throwable failure) { failures++; System.err.println("[Valthyron952 Bots] Cleanup: " + failure); }
    }
    private static RuntimeException propagate(Throwable failure) {
        if (failure instanceof Error) throw (Error) failure;
        return failure instanceof RuntimeException ? (RuntimeException) failure : new IllegalStateException(failure);
    }
    boolean playerOption(Player viewer, int index, int option) {
        checkThread();
        for (Bot bot : new ArrayList<>(bots.values())) {
            if (bot.slot != index) continue;
            if (!world.frames().canInteract(viewer, bot.player) || viewer.getPlane() != bot.player.getPlane()
                    || !viewer.withinDistance(bot.player, 2)) {
                // The same answer a human trade target gives (Native950Trade.request).
                if (option == 4) viewer.getPackets().sendGameMessage("Stand next to an available player to trade.");
                return true;
            }
            try {
                if (bot.state == State.RUNNING && bot.script.onPlayerOption(viewer, option)) return true;
            } catch (Throwable failure) { failed(bot, "player-option", failure); }
            if (option == 4) viewer.getPackets().sendGameMessage("Sending trade offer...");
            return true;
        }
        return false;
    }
    /** Sends a private message from a live actor through the ordinary social rules (privacy, ignores, rate). */
    public boolean privateMessage(long id, String recipient, String text) {
        checkThread();
        Bot bot = bots.get(id);
        if (bot == null || bot.closing) return false;
        try { return social.send(bot.endpoint, recipient, text); }
        catch (RuntimeException refused) { return false; }
    }
    private void delivered(Bot bot, String sender, String text) {
        if (!contains(bot) || bot.state != State.RUNNING) return;
        try { bot.script.onPrivateMessage(sender, text); }
        catch (Throwable failure) { failures++; System.err.println("[Valthyron952 Bots] " + bot.player.getUsername() + " private message: " + failure); }
    }

    static final class Bot {
        final long id;
        final int slot;
        final Player player;
        final EmbeddedChannel channel;
        final Native950Containers containers;
        final Native950Social.Endpoint endpoint;
        Native950Containers.Snapshot worn;
        Native950BotApi api;
        Native950BotScript script;
        String scriptName;
        State state = State.RUNNING;
        boolean dead, closing;
        Bot(long id, Player player, EmbeddedChannel channel, Native950Containers containers) {
            this.id = id; this.player = player; this.slot = player.getIndex(); this.channel = channel; this.containers = containers;
            final Bot self = this;
            endpoint = new Native950Social.Endpoint() {
                public Player player() { return player; }
                public boolean ready() { return !closing && player.isActive() && !player.hasFinished(); }
                public void friends(List<Native950Social.Presence> rows) { }
                public void ignores(List<Native950Social.Ignored> names) { }
                public void privacy(int value) { }
                public void filters(int publicChat, int trade) { }
                public void message(String sender, long id, String text) { if (owner != null) owner.delivered(self, sender, text); }
                public void echo(String recipient, String text) { }
                public void error(String text) { }
            };
        }
        Native950Bots owner;
    }
    /** Safe to retain or inspect on another thread; contains no mutable gameplay objects. */
    public static final class Snapshot {
        public final long id;
        public final int slot, x, y, plane;
        public final String username, script;
        public final State state;
        Snapshot(Bot bot) {
            id = bot.id; slot = bot.slot; x = bot.player.getX(); y = bot.player.getY(); plane = bot.player.getPlane();
            username = bot.player.getUsername(); script = bot.scriptName; state = bot.state;
        }
        @Override public String toString() { return id + ": " + username + " [" + script + ", " + state + "] slot=" + slot + " @ " + x + "," + y + "," + plane; }
    }
}
