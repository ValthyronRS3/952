package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.game.player.actions.Action;
import com.rs.game.player.actions.Cooking;
import com.rs.network.modern.Native950GameTransport;
import com.rs.network.modern.Native950Isaac;
import com.rs.network.protocol.modern950.Native950Packets;
import com.rs.network.protocol.modern950.Native950Protocol.ServerPacket;
import io.netty.buffer.ByteBuf;
import io.netty.channel.embedded.EmbeddedChannel;
import io.netty.util.ReferenceCountUtil;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * VERIFY-stage instrument: establishes what an Action's returned delay actually means in engine ticks,
 * by driving the real Player.processEntity() loop (which is what calls ActionManager.process()).
 * Read-only: no gameplay is changed, nothing is saved.
 */
public final class Native950TickConventionProbe {
    private static int ticks;

    public static void main(String[] a) throws Exception {
        System.setProperty(Native950World.SPAWNS_PROPERTY, "false");
        System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY, "false");
        Cache.initFlatReadOnly(Paths.get(a[0]));
        Native950World.getInstance().execute(() -> {
            try (Fixture f = new Fixture()) {
                stubCadence(f);
                disassembleCadence(f);
                manufactureCadence(f);
                cookingCadence(f);
            }
            return null;
        }).get();
        System.out.println("PROBE DONE");
        System.exit(0);
    }

    /** A do-nothing Action that returns a constant delay and records the engine tick of each firing. */
    private static final class Stub extends Action {
        final int delay; final List<Integer> fired = new ArrayList<Integer>(); final boolean setDelayOnStart;
        Stub(int delay, boolean setDelayOnStart) { this.delay = delay; this.setDelayOnStart = setDelayOnStart; }
        public boolean start(Player p) { if (setDelayOnStart) setActionDelay(p, 1); return true; }
        public boolean process(Player p) { return fired.size() < 6; }
        public int processWithDelay(Player p) { if (!process(p)) return -1; fired.add(ticks); return delay; }
        public void stop(Player p) { }
    }

    private static void stubCadence(Fixture f) {
        System.out.println("=== 1. Stub action: what does 'return n' cost in engine ticks? ===");
        for (int onStart = 0; onStart <= 1; onStart++) {
            for (int n = 0; n <= 5; n++) {
                f.p.getActionManager().forceStop();
                f.p.getActionManager().setActionDelay(0);
                Stub s = new Stub(n, onStart == 1);
                int start = ticks;
                f.p.getActionManager().setAction(s);
                f.run(45);
                f.p.getActionManager().forceStop();
                StringBuilder gaps = new StringBuilder();
                for (int i = 1; i < s.fired.size(); i++) gaps.append(s.fired.get(i) - s.fired.get(i - 1)).append(' ');
                System.out.println("  setActionDelay(1) in start()=" + (onStart == 1)
                        + "  return " + n
                        + " -> first fire at +" + (s.fired.isEmpty() ? -1 : s.fired.get(0) - start)
                        + " ticks after setAction, repeat gaps = [" + gaps.toString().trim() + "]");
            }
        }
    }

    private static void disassembleCadence(Fixture f) {
        System.out.println("=== 2. Real Invention disassembly (constant DISASSEMBLE_TICKS=" + Native950Invention.DISASSEMBLE_TICKS
                + ", code returns " + (Native950Invention.DISASSEMBLE_TICKS - 1) + ") ===");
        f.clear();
        f.give(1513, 25);                         // magic logs, 1 per disassembly (unstackable: 28 slots)
        int before = f.amount(1513);
        int start = ticks;
        List<Integer> events = new ArrayList<Integer>();
        System.out.println("  carried=" + before + " table=" + (Native950Invention.disassembly(1513) != null)
                + " ready=" + Native950Invention.disassemblyReady(f.p)
                + " started=" + Native950Invention.startDisassemble(f.p, null, 1513, 20));
        for (int i = 0; i < 45; i++) {
            f.run(1);
            int now = f.amount(1513);
            if (now != before) { events.add(ticks); before = now; }
        }
        f.p.getActionManager().forceStop();
        print("  disassemble magic logs", start, events);
    }

    private static void manufactureCadence(Fixture f) {
        System.out.println("=== 3. Real Invention manufacture (code returns Recipe.ticks-1) ===");
        WorldObject bench = f.station(133384);
        Native950InventionDiscovery.discoverAll(f.p);
        List<Integer> done = new ArrayList<Integer>();
        for (Native950Invention.Recipe r : Native950Invention.recipes()) {
            if (r.inputs.length != 0 || r.alternatives.length != 0) continue;
            if (done.contains(r.ticks)) continue;
            f.clear();
            f.beside(bench);
            int[] stock = new int[Native950Invention.MATERIAL_SLOTS];
            for (int i = 0; i < stock.length; i++) stock[i] = 100000;
            Native950Invention.restoreMaterials(f.p, stock);
            if (!Native950Invention.startManufacture(f.p, bench, r, 6)) continue;
            done.add(r.ticks);
            int start = ticks; int before = f.amount(r.product);
            List<Integer> events = new ArrayList<Integer>();
            for (int i = 0; i < 45; i++) {
                f.run(1);
                int now = f.amount(r.product);
                if (now != before) { events.add(ticks); before = now; }
            }
            f.p.getActionManager().forceStop();
            print("  " + Native950Production.name(r.product) + " (param 5446 / TSV ticks=" + r.ticks + ")", start, events);
        }
    }

    private static void cookingCadence(Fixture f) {
        System.out.println("=== 4. Real third-pass Cooking (returns Native950Cooking.delay(...) directly) ===");
        WorldObject range = null;
        for (int id = 1; id < 140000 && range == null; id++) {
            try {
                com.rs.cache.loaders.ObjectDefinitions d = com.rs.cache.loaders.ObjectDefinitions.getObjectDefinitions(id);
                if (d == null || d.name == null) continue;
                String n = d.name.toLowerCase();
                if (!(n.equals("fire") || n.equals("range") || n.equals("cooking range") || n.equals("stove"))) continue;
                WorldObject o = f.tryStation(id);
                if (o == null) continue;
                if (Native950Cooking.isCookingObject(o)) { range = o; break; }
                World.removeObject(o);
            } catch (Throwable t) { /* try next */ }
        }
        if (range == null) { System.out.println("  (no cooking object placeable; skipped)"); return; }
        System.out.println("  using object " + range.getId() + " " + range.getDefinitions().name);
        f.clear();
        f.beside(range);
        f.level(Skills.COOKING, 99);
        f.give(317, 20);                                    // raw shrimps
        int declared = Native950Cooking.delay(Cooking.Cookables.forId(317), 99);
        int start = ticks; int before = f.amount(317);
        List<Integer> events = new ArrayList<Integer>();
        Native950Cooking.start(f.p, range, 317, 10);
        for (int i = 0; i < 45; i++) { f.run(1); int now = f.amount(317); if (now != before) { events.add(ticks); before = now; } }
        f.p.getActionManager().forceStop();
        print("  cook raw shrimps, Native950Cooking.delay returns " + declared, start, events);
    }

    private static void print(String label, int start, List<Integer> events) {
        StringBuilder gaps = new StringBuilder();
        for (int i = 1; i < events.size(); i++) gaps.append(events.get(i) - events.get(i - 1)).append(' ');
        System.out.println(label + " -> first at +" + (events.isEmpty() ? -1 : events.get(0) - start)
                + ", observed cadence = [" + gaps.toString().trim() + "]");
    }

    private static final class Fixture implements AutoCloseable {
        final int[] in = {9, 5, 0, 4}, out = {59, 55, 50, 54};
        final Native950Isaac cipher = new Native950Isaac(out);
        final Native950GameTransport transport = new Native950GameTransport(new Native950Isaac(in), new Native950Isaac(out), Thread.currentThread());
        final EmbeddedChannel channel = new EmbeddedChannel(transport);
        final Player p;
        final List<WorldObject> objects = new ArrayList<WorldObject>();
        Fixture() {
            p = Player.createNative950("tick-probe", new WorldTile(3217, 3258, 0), channel);
            p.setActive(true);
            Native950World.installVarpSink(p);
            World.addNative950Player(p, 1);
            World.updateEntityRegion(p);
            p.loadMapRegions();
            p.setClientHasLoadedMapRegion();
            Native950Skilling.attach(p, new Native950Containers(p,
                    new Native950ItemCatalog(Collections.<Native950ItemCatalog.Entry>emptyList()).withLegacyDrops()));
            clear();
            p.resetMasks();
            drain();
            level(Skills.CRAFTING, 99); level(Skills.SMITHING, 99); level(Skills.DIVINATION, 99);
            level(Skills.INVENTION, 120); level(Skills.COOKING, 99);
        }
        WorldObject station(int id) { WorldObject o = tryStation(id); if (o == null) throw new AssertionError("Cannot place " + id); beside(o); return o; }
        WorldObject tryStation(int id) {
            for (int y = 3255; y < 3290; y++) for (int x = 3205; x < 3250; x++) {
                WorldObject o = new WorldObject(id, 10, 0, x, y, 0);
                boolean free = true;
                for (int dx = -1; dx <= o.getDefinitions().sizeX; dx++) for (int dy = -1; dy <= o.getDefinitions().sizeY; dy++)
                    if (!World.isFloorFree(0, x + dx, y + dy, 1)) free = false;
                if (!free) continue;
                World.spawnObject(o); objects.add(o); return o;
            }
            return null;
        }
        void beside(WorldObject o) {
            p.resetWalkSteps();
            for (int dx = -1; dx <= o.getDefinitions().sizeX; dx++) for (int dy = -1; dy <= o.getDefinitions().sizeY; dy++) {
                if (!World.isFloorFree(0, o.getX() + dx, o.getY() + dy, 1)) continue;
                p.setLocation(new WorldTile(o.getX() + dx, o.getY() + dy, 0));
                World.updateEntityRegion(p); p.resetMasks();
                if (Native950Mining.current(o) && Native950Mining.inReach(p, o)) return;
            }
        }
        void level(int skill, int n) { p.getSkills().setXpWithoutRefresh(skill, Skills.getXPForLevel(skill, n)); p.getSkills().setLevelWithoutRefresh(skill, n); }
        void clear() { p.getActionManager().forceStop(); p.getActionManager().setActionDelay(0); p.resetWalkSteps(); p.resetMasks(); for (int i = 0; i < 28; i++) p.getInventory().items.set(i, null); }
        int amount(int id) { return p.getInventory().items.getNumberOf(id); }
        void give(int id, int n) { Native950Skilling.giveItem(p, id, n); }
        void run(int n) { for (int i = 0; i < n; i++) { ticks++; p.processEntity(); p.processEntityUpdate(); channel.write(Native950Packets.tickEnd()); drain(); p.resetMasks(); } }
        void drain() {
            channel.flush(); channel.runPendingTasks();
            Object message;
            while ((message = channel.readOutbound()) != null) try {
                ByteBuf b = (ByteBuf) message;
                while (b.isReadable()) {
                    int op = (b.readUnsignedByte() - cipher.getAsInt()) & 255;
                    if (op >= 128) op = ((op - 128) << 8) | ((b.readUnsignedByte() - cipher.getAsInt()) & 255);
                    ServerPacket kind = null;
                    for (ServerPacket k : ServerPacket.values()) if (k.opcode() == op) { kind = k; break; }
                    int len = kind.size();
                    if (len == -1) len = b.readUnsignedByte(); else if (len == -2) len = b.readUnsignedShort();
                    b.skipBytes(len);
                }
            } finally { ReferenceCountUtil.release(message); }
            channel.checkException();
        }
        public void close() { p.getActionManager().forceStop(); for (WorldObject o : objects) World.removeObject(o); Native950Skilling.detach(p); World.removeNative950Player(p); channel.finishAndReleaseAll(); }
    }
}
