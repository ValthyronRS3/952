package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.*;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.*;
import com.rs.game.tasks.WorldTasksManager;
import com.rs.network.modern.Native950GameTransport;
import com.rs.network.modern.Native950Isaac;
import com.rs.network.protocol.modern950.Native950Protocol.ServerPacket;
import io.netty.buffer.*;
import io.netty.channel.embedded.EmbeddedChannel;
import io.netty.util.ReferenceCountUtil;
import java.nio.file.Paths;
import java.util.*;
import java.util.concurrent.TimeUnit;

/**
 * Adversarial verifier probe (foundation-v-routing, never merged). Each scenario prints RESULT lines; it does not
 * assert the branch is right, it records what production code actually does.
 *  A. Familiar hits vs Native950QuestHooks.damage (quest immunity).
 *  B. A native player's death through the legacy lethal path (applyHit -> Player.sendDeath -> Native950Death.commit)
 *     vs Native950QuestHooks.onPlayerDeath and the scene end.
 *  C. A module whose npcIds() throws AssertionError vs the "every call isolated" claim (index build).
 */
public final class VerifyRoutingProbe {
    static final int KEY = 29; // a catalogue key with no landed module (Death Plateau)
    static final int GOBLIN = 12353;

    static final class Immune implements Native950QuestModule {
        int damageCalls, deaths;
        public int key() { return KEY; }
        public int status(Player p) { return 0; }
        public boolean start(Player p) { return false; }
        public int[] npcIds() { return new int[]{GOBLIN}; }
        public int damage(Player p, NPC n, int requested, Hit.HitLook look) { damageCalls++; return 0; }
        public void onPlayerDeath(Player p) { deaths++; }
    }
    static final class AssertingIds implements Native950QuestModule {
        public int key() { return 30; }
        public int status(Player p) { return 0; }
        public boolean start(Player p) { return false; }
        public int[] npcIds() { throw new AssertionError("npcIds assert"); }
    }

    public static void main(String[] args) throws Exception {
        System.setProperty(Native950World.SPAWNS_PROPERTY, "false"); System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY, "false");
        Cache.initFlatReadOnly(Paths.get(args[0]));
        com.rs.utils.data.parsers.npcs.NPCCombatDefinitionsDataParser.init(); com.rs.utils.data.parsers.npcs.NPCStatsDataParser.init();
        Native950World.getInstance().execute(() -> { run(); return null; }).get(300, TimeUnit.SECONDS);
        System.exit(0);
    }

    private static void run() throws Exception {
        Immune immune = new Immune();
        Native950QuestRegistry.registerTestModule(immune);
        try {
            familiar(immune);
            legacyDeath(immune);
        } finally { Native950QuestRegistry.unregisterTestModule(immune); }
        indexBuild();
    }

    // ---- A -------------------------------------------------------------------------------------------------
    private static void familiar(Immune immune) {
        try (Fixture f = new Fixture()) {
            NPC familiar = f.summon(12047); NPC target = f.target(GOBLIN);
            f.place(familiar, target, false); f.publish();
            f.attack(target);
            int hp = target.getHitpoints();
            for (int i = 0; i < 80 && target.getHitpoints() == hp; i++) f.step();
            System.out.println("RESULT A familiar: goblin hp " + hp + " -> " + target.getHitpoints() + ", module damage() calls " + immune.damageCalls
                    + " (the module returns 0 for every hit on " + GOBLIN + ")");
            for (int i = 0; i < 200 && !target.isDead(); i++) f.step();
            System.out.println("RESULT A familiar: goblin dead=" + target.isDead() + " after familiar hits although the quest module makes it immune; damage() calls " + immune.damageCalls);
            Native950Familiars.clear(f.p);
        }
    }

    // ---- B -------------------------------------------------------------------------------------------------
    private static void legacyDeath(Immune immune) throws Exception {
        try (Native950QuestTestFixture f = new Native950QuestTestFixture("vr-death", new WorldTile(3222, 3230, 0))) {
            Player p = f.player;
            Native950QuestScene.begin(p, 100);
            int before = immune.deaths;
            boolean sceneBefore = Native950QuestScene.active(p);
            p.applyHit(new Hit(p, p.getHitpoints(), Hit.HitLook.REGULAR_DAMAGE)); // the same call Native950Implings uses
            boolean died = false; int ticks = 0;
            for (; ticks < 12; ticks++) { f.run(1); if (p.isDead() || p.isLocked()) died = true; }
            System.out.println("RESULT B legacy lethal path: died=" + died + " hp=" + p.getHitpoints() + " tile=" + p.getX() + "," + p.getY()
                    + " onPlayerDeath calls " + (immune.deaths - before) + " (module overrides it); scene active before=" + sceneBefore
                    + " after death=" + Native950QuestScene.active(p));
            Native950QuestScene.end(p);
        }
    }

    // ---- C -------------------------------------------------------------------------------------------------
    private static void indexBuild() {
        AssertingIds bad = new AssertingIds();
        Native950QuestRegistry.registerTestModule(bad);
        try {
            try {
                boolean v = Native950QuestHooks.visible(null, null);
                NPC any = NPC.createNative950Diagnostic(0, new WorldTile(3222, 3222, 0));
                boolean visible = Native950QuestHooks.visible(null, any);
                System.out.println("RESULT C index build: visible() returned " + visible + " (isolated)");
            } catch (Throwable escaped) {
                System.out.println("RESULT C index build: a module's npcIds() AssertionError ESCAPED Native950QuestHooks.visible(): " + escaped);
            }
            try {
                Native950QuestHooks.worldTick();
                System.out.println("RESULT C worldTick isolated");
            } catch (Throwable escaped) {
                System.out.println("RESULT C index build: ESCAPED Native950QuestHooks.worldTick(): " + escaped);
            }
        } finally { Native950QuestRegistry.unregisterTestModule(bad); }
        try { Native950QuestHooks.worldTick(); System.out.println("RESULT C after unregister: hooks work again"); }
        catch (Throwable t) { System.out.println("RESULT C after unregister: still failing " + t); }
    }

    // ---- the familiar fixture (copied from Native950FamiliarCombatAcceptance) ------------------------------
    private static int frames;
    private static void check(boolean value, String why) { if (!value) throw new AssertionError(why); }
    private static final class Fixture implements AutoCloseable {
        final int[] in = {9, 5, 1, 7}, out = {59, 55, 51, 57};
        final Native950Isaac client = new Native950Isaac(in), server = new Native950Isaac(out);
        final Native950GameTransport transport = new Native950GameTransport(new Native950Isaac(in), new Native950Isaac(out), Thread.currentThread());
        final EmbeddedChannel channel = new EmbeddedChannel(transport);
        final Player p; final Native950Interactions input; final Native950NpcView view = new Native950NpcView(null, null);
        final Native950MeleeCombat combat; NPC target; int roll;
        Fixture() {
            p = Player.createNative950("vrfam", new WorldTile(3259, 3235, 0), channel);
            p.setActive(true); p.setRunning(false); Native950World.installVarpSink(p);
            World.addNative950Player(p, 1); World.updateEntityRegion(p); p.loadMapRegions(); p.setClientHasLoadedMapRegion();
            for (int skill : new int[]{Skills.SUMMONING, Skills.HITPOINTS}) { p.getSkills().setXpWithoutRefresh(skill, Skills.getXPForLevel(skill, 99)); p.getSkills().setLevelWithoutRefresh(skill, 99); }
            p.setHitpoints(p.getMaxHitpoints()); p.addFoodDelay(1000000);
            Native950ItemCatalog items = new Native950ItemCatalog(Collections.emptyList()).withLegacyDrops();
            Native950Content.BankUi bank = new Native950Content.BankUi(517, 201, 15, 317, 39, new int[11], new int[11], Collections.emptyList(), Collections.emptyList());
            input = new Native950Interactions(p, channel, new Native950Content(items, bank), null, view); input.bootstrap();
            combat = new Native950MeleeCombat(Thread.currentThread(), new Native950MeleeCombat.Rolls() {
                public boolean accurate(long a, long b) { return true; } public int damage(int max) { roll = -1; return 0; }
                public double unit() { return (roll++ & 1) == 0 ? 0 : 1; }
            }); combat.attach(p); drain(); clearMasks();
        }
        NPC summon(int pouch) {
            p.resetWalkSteps(); p.resetMasks(); p.getSkills().restoreSummoning(); p.getInventory().items.set(0, new Item(pouch));
            input.afterMovement(); drain(); input.beginTick();
            int hash = (1473 << 16) | 5; ByteBuf b = Unpooled.buffer(); b.writeByte((18 + client.getAsInt()) & 255).writeMedium(pouch);
            b.writeByte(hash >>> 16).writeByte(hash >>> 24).writeByte(hash).writeByte(hash >>> 8).writeShort(0); send(b);
            NPC familiar = Native950Familiars.current(p); check(familiar != null, "summon " + pouch); publish(); return familiar;
        }
        NPC target(int id) {
            retireTarget(); Native950NpcCombatProfile profile = Native950NpcCombatCatalog.fromRunningCache(id); check(profile != null, "profile " + id);
            WorldTile home = null;
            for (int radius = 0; radius <= 12 && home == null; radius++) for (int dx = -radius; dx <= radius && home == null; dx++) for (int dy = -radius; dy <= radius; dy++) {
                int x = 3258 + dx, y = 3235 + dy;
                if (Native950MeleeReach.clearFootprint(new WorldTile(x, y, 0), profile.size) && Native950MeleeReach.clearFootprint(new WorldTile(x + profile.size, y, 0), 1)) { home = new WorldTile(x, y, 0); break; }
            }
            check(home != null, "home"); p.setLocation(new WorldTile(home.getX() + profile.size, home.getY(), 0)); World.updateEntityRegion(p); p.resetMasks();
            target = NPC.createNative950(id, home, profile.size); World.addNative950Npc(target); World.updateEntityRegion(target); combat.register(target);
            publish(); return target;
        }
        void place(NPC familiar, NPC opponent, boolean adjacent) {
            for (int dx = -7; dx <= 7; dx++) for (int dy = -7; dy <= 7; dy++) {
                int x = opponent.getX() + dx, y = opponent.getY() + dy; if (!World.isFloorFree(0, x, y, familiar.getSize())) continue;
                if (x <= p.getX() && x + familiar.getSize() > p.getX() && y <= p.getY() && y + familiar.getSize() > p.getY()) continue;
                familiar.setLocation(new WorldTile(x, y, 0)); World.updateEntityRegion(familiar); familiar.resetMasks(); familiar.resetWalkSteps();
                if (adjacent ? Native950FamiliarCombat.reach(familiar, opponent, 0) : Math.max(Math.abs(dx), Math.abs(dy)) >= 4 && Native950FamiliarCombat.reach(familiar, opponent, 1)) return;
            }
            throw new AssertionError("No clear familiar position");
        }
        void attack(NPC npc) { input.beginTick(); ByteBuf b = Unpooled.buffer(); b.writeByte((92 + client.getAsInt()) & 255).writeByte(0).writeByte(npc.getIndex() >>> 8).writeByte(npc.getIndex() + 128); send(b); }
        void send(ByteBuf b) { channel.writeInbound(b); channel.runPendingTasks(); check(transport.drainActions(a -> input.handle(a)) == 1, "one action"); drain(); }
        void step() {
            clearMasks(); input.beginTick(); combat.beforeMovement(); p.processMovement(); Native950Familiars.tick(p);
            if (target != null) target.processNative950Movement(); NPC familiar = Native950Familiars.current(p); if (familiar != null) familiar.processNative950Movement();
            combat.afterMovement(); input.afterMovement(); publish();
        }
        void publish() { view.synchronize(p, channel, 15, false); drain(); }
        void clearMasks() { p.resetMasks(); if (target != null) target.resetMasks(); NPC familiar = Native950Familiars.current(p); if (familiar != null) familiar.resetMasks(); }
        void retireTarget() { combat.stop(p); if (target != null) { World.removeNative950Npc(target); target = null; } }
        void drain() {
            channel.flush(); channel.runPendingTasks(); Object message;
            while ((message = channel.readOutbound()) != null) try {
                ByteBuf b = (ByteBuf) message;
                while (b.isReadable()) {
                    int opcode = (b.readUnsignedByte() - server.getAsInt()) & 255; if (opcode >= 128) opcode = ((opcode - 128) << 8) | ((b.readUnsignedByte() - server.getAsInt()) & 255);
                    ServerPacket type = null; for (ServerPacket t : ServerPacket.values()) if (t.opcode() == opcode) { type = t; break; } check(type != null, "known frame");
                    int n = type.size(); if (n == -1) n = b.readUnsignedByte(); else if (n == -2) n = b.readUnsignedShort(); b.skipBytes(n); frames++;
                }
            } finally { ReferenceCountUtil.release(message); }
        }
        public void close() { p.getControlerManager().forceStop(); retireTarget(); Native950Familiars.clear(p); combat.clear(); input.close(); view.close(); World.removeNative950Player(p); channel.finishAndReleaseAll(); }
    }
}
