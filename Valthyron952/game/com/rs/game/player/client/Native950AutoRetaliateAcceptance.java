package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.World;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Equipment;
import com.rs.game.player.Player;
import com.rs.network.modern.Native950GameTransport;
import com.rs.network.modern.Native950Isaac;
import com.rs.network.protocol.modern950.Native950Packets;
import com.rs.network.protocol.modern950.Native950Protocol.ServerPacket;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import io.netty.channel.embedded.EmbeddedChannel;
import io.netty.util.ReferenceCountUtil;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.TimeUnit;

/**
 * Round 5, stream {@code retaliate}: the auto-retaliate toggle, end to end.
 *
 * <p>Real ISAAC-encrypted IF_BUTTON1 frames on the cache's own control, the emitted VARP_SMALL on
 * varp 462, real {@code Native950MeleeCombat} ticks with a live creature attacking the player, and a
 * full-save relogin through {@code Native950Session}. Everything this program asserts is the
 * <b>server's</b> half of the contract; it cannot see the client's sprite, and says so at the end.
 */
public final class Native950AutoRetaliateAcceptance {
    private static int checks, frames, actions;
    private static void check(boolean ok, String why) { checks++; if (!ok) throw new AssertionError(why); }

    public static void main(String[] args) throws Exception {
        if (args.length != 1) throw new IllegalArgumentException("Usage: Native950AutoRetaliateAcceptance <950-cache>");
        System.setProperty(Native950World.SPAWNS_PROPERTY, "false");
        System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY, "false");
        Cache.initFlatReadOnly(Paths.get(args[0]));
        com.rs.utils.data.parsers.npcs.NPCCombatDefinitionsDataParser.init();
        com.rs.utils.data.parsers.npcs.NPCStatsDataParser.init();
        Native950World.getInstance().execute(() -> { bindings(); routing(); behaviour(); persistence(); return null; })
                .get(240, TimeUnit.SECONDS);
        System.out.println("PASS auto-retaliate: " + checks + " checks, " + actions + " encrypted inputs, " + frames
                + " decoded encrypted frames; the cache's own 1430:59 \"Toggle\" option mask and its 8129/8131 polarity,"
                + " every cache-authored retaliate op routed, the saved bit flipped, varp 462 echoed on the wire with"
                + " 0=on / 1=off, a creature's attack NOT making the player fight back while it is off and doing so"
                + " while it is on across real combat ticks, and the setting surviving a full-save relogin."
                + " The login publish of varp 462 it also checks is NOT this stream's work and is not proof of it:"
                + " Native950Session.sendNative950LoginState() has called CombatDefinitions.refreshAutoRelatie()"
                + " since before round 5, and these two checks pass unchanged with every round-5 hook removed."
                + " They are kept as a regression guard on that existing burst.");
        System.out.println("ROUND5: the live defect was routing, not binding - temp/top50/live-session-2026-09-22.log"
                + " line 959 already records 'Interface action 1430:59 option=1' reaching the server and falling through"
                + " every handler, because the cache authors the option mask on 1430:59 itself and needs no IF_SETEVENTS.");
        System.out.println("LIMIT: no client rendering. This program proves the click changes server state and that the"
                + " server publishes varp 462; it cannot prove the client redraws sprite 18617/18618, because 8131 runs"
                + " inside the client. The combat-experience selection that shares the same saved byte is NOT bound:"
                + " its only surface is the unmounted Legacy panel 1503:37/41/45, whose script 9880 reads a per-weapon-class"
                + " bitmask (varbits 1906/1907/1908/53220 over varp 627), and 1945 is the Revolution bar window."
                + " 1503, 1616 and 1923 are routed but unreachable until something mounts them.");
    }

    // ------------------------------------------------------------------ cache identity

    private static void bindings() {
        Native950AutoRetaliate.verifyCacheBindings();
        check(Native950AutoRetaliate.varpValue(true) == 0 && Native950AutoRetaliate.varpValue(false) == 1,
                "Script 8131 draws \"enabled\" when varp 462 is NOT 1, so on must publish 0");
        check(Native950AutoRetaliate.CONTROLS.length == 5, "five cache-authored retaliate options");
        check(Native950AutoRetaliate.CONTROLS[0][0] == 1430 && Native950AutoRetaliate.CONTROLS[0][1] == 59
                && Native950AutoRetaliate.CONTROLS[0][2] == 1, "the HUD button is 1430:59 option 1");
        System.out.println("  bindings: 1430:55/56/58/59 + 1503:50/51/52 + 1616:10 + 1923:12/74 and scripts"
                + " 8129/8130/8131/9876/9877/13896 re-hashed, option masks and op labels re-derived from the cache");
    }

    // ------------------------------------------------------------------ routing

    /** A real encrypted IF_BUTTON1 on 1430:59 flips the saved bit and echoes varp 462. */
    private static void routing() {
        try (Fixture f = new Fixture()) {
            Player p = f.player;
            check(Native950AutoRetaliate.enabled(p), "a fresh native player starts with auto-retaliate on");

            f.click(1430, 59, -1, -1, 1);
            check(!Native950AutoRetaliate.enabled(p), "the encrypted click turned auto-retaliate off");
            check(Integer.valueOf(Native950AutoRetaliate.OFF).equals(f.varp(Native950AutoRetaliate.VARP)),
                    "the server echoed varp 462 = 1 (off): " + f.varp(Native950AutoRetaliate.VARP));
            check(f.message("Auto-retaliate is now off"), "the click is acknowledged: " + f.messages());

            f.click(1430, 59, -1, -1, 1);
            check(Native950AutoRetaliate.enabled(p), "the second click turned it back on");
            check(Integer.valueOf(Native950AutoRetaliate.ON).equals(f.varp(Native950AutoRetaliate.VARP)),
                    "the server echoed varp 462 = 0 (on): " + f.varp(Native950AutoRetaliate.VARP));
            check(f.message("Auto-retaliate is now on"), "the second click is acknowledged: " + f.messages());

            // Every other cache-authored control drives the same state over the same transport.
            for (int[] control : Native950AutoRetaliate.CONTROLS) {
                boolean before = Native950AutoRetaliate.enabled(p);
                f.click(control[0], control[1], -1, -1, control[2]);
                check(Native950AutoRetaliate.enabled(p) != before,
                        "control " + control[0] + ":" + control[1] + " option " + control[2] + " did not toggle");
                check(Integer.valueOf(Native950AutoRetaliate.varpValue(!before)).equals(f.varp(Native950AutoRetaliate.VARP)),
                        "control " + control[0] + ":" + control[1] + " did not echo varp 462");
            }

            // Inputs the cache does NOT author for this state must not be eaten by this route, and
            // every one of these is a real encrypted frame through the same router.
            Native950AutoRetaliate.set(p, true);
            f.click(1430, 57, -1, -1, 1);
            check(Native950AutoRetaliate.enabled(p), "1430:57 is the special-attack button, not ours");
            f.click(1430, 59, -1, -1, 2);
            check(Native950AutoRetaliate.enabled(p), "only option 1 of 1430:59 is ours");
            f.click(1430, 66, -1, -1, 1);
            check(Native950AutoRetaliate.enabled(p), "1430:66 is action bar slot 1, not ours");
            f.click(1616, 10, -1, -1, 1);
            check(Native950AutoRetaliate.enabled(p), "1616:10 option 1 is Toggle Special Attack, not ours");
            f.click(1430, 59, 0, -1, 1);
            check(Native950AutoRetaliate.enabled(p), "a forged slot on the retaliate component is refused");
            f.click(1430, 59, -1, 995, 1);
            check(Native950AutoRetaliate.enabled(p), "a forged item on the retaliate component is refused");

            // The development command publishes through the same path, so the button cannot go stale.
            f.output.clear();
            Native950AutoRetaliate.set(p, false); f.drain();
            check(Integer.valueOf(Native950AutoRetaliate.OFF).equals(f.varp(Native950AutoRetaliate.VARP)),
                    ";;nxt retaliate off publishes varp 462 = 1");
            f.output.clear();
            Native950AutoRetaliate.set(p, true); f.drain();
            check(Integer.valueOf(Native950AutoRetaliate.ON).equals(f.varp(Native950AutoRetaliate.VARP)),
                    ";;nxt retaliate on publishes varp 462 = 0");
            System.out.println("  routing: five cache-authored options routed over the encrypted transport, each"
                    + " flipping the saved bit and echoing varp 462 with the cache's polarity");
        }
    }

    // ------------------------------------------------------------------ behaviour

    /**
     * The point of the whole stream: with the toggle off a creature that keeps attacking must NOT
     * make the player fight back, and with it on it must. Both across real combat ticks.
     */
    private static void behaviour() {
        WorldTile home = clearHome();
        try (CombatFixture f = new CombatFixture(12353, home)) {
            check(f.combat.attack(f.player, f.npc) == null, "the probe may open the fight");
            boolean engaged = false;
            for (int tick = 0; tick < 25 && !engaged; tick++) engaged = f.tick().playerHit;
            check(engaged, "the creature never attacked the probe: " + f.npc.getHitpoints());

            // --- off -------------------------------------------------------------------------
            Native950AutoRetaliate.set(f.player, false);
            f.combat.cancelAttack(f.player);
            int npcHp = f.npc.getHitpoints();
            int hitsTaken = 0, swings = 0;
            for (int tick = 0; tick < 40; tick++) {
                Tick state = f.tick();
                if (state.playerHit) hitsTaken++;
                if (state.npcHit) swings++;
                check(!f.player.isDead(), "the retaliate probe died before the measurement finished");
            }
            check(hitsTaken >= 2, "the creature stopped attacking, so 'no swings' would prove nothing: " + hitsTaken);
            check(swings == 0, "auto-retaliate OFF still made the player fight back: " + swings + " swings");
            check(f.npc.getHitpoints() == npcHp, "auto-retaliate OFF still damaged the creature");

            // --- on --------------------------------------------------------------------------
            Native950AutoRetaliate.set(f.player, true);
            boolean foughtBack = false;
            for (int tick = 0; tick < 40 && !foughtBack; tick++) foughtBack = f.tick().npcHit;
            check(foughtBack, "auto-retaliate ON did not make the player fight back");
            System.out.println("  behaviour: " + hitsTaken + " creature attacks with the toggle off produced no player"
                    + " swing; the same creature drew a swing within 40 ticks of turning it back on");
        }
    }

    // ------------------------------------------------------------------ login and relogin

    /**
     * The saved bit survives a full-save relogin. The varp-462 checks below cover the PRE-EXISTING
     * login burst {@code Native950Session.sendNative950LoginState()} ->
     * {@code CombatDefinitions.refreshAutoRelatie()}, not anything this stream added: they pass with
     * every round-5 hook removed, which is how the verify pass established it. They stay as a
     * regression guard, not as evidence for the round.
     */
    private static void persistence() {
        try {
            Path directory = Files.createTempDirectory("950-retaliate-acceptance-");
            try (SessionFixture f = new SessionFixture("retaliate", directory)) {
                check(Native950AutoRetaliate.enabled(f.player), "a fresh profile starts with auto-retaliate on");
                check(f.sawVarp(Native950AutoRetaliate.VARP, Native950AutoRetaliate.ON),
                        "login published varp 462 = 0 for the default 'on'");
                Native950AutoRetaliate.set(f.player, false);
            }
            Native950Save saved = new Native950SaveStore(directory).load("retaliate");
            check((saved.skillProgress().combatSettings & Native950CombatSettings.AUTO_RETALIATE) == 0,
                    "the session checkpoint stored auto-retaliate off in the combat settings byte");
            try (SessionFixture f = new SessionFixture("retaliate", directory)) {
                check(!Native950AutoRetaliate.enabled(f.player), "relogin restored auto-retaliate off");
                check(f.sawVarp(Native950AutoRetaliate.VARP, Native950AutoRetaliate.OFF),
                        "relogin published varp 462 = 1, so the button cannot draw the wrong state");
                check(!f.sawVarp(Native950AutoRetaliate.VARP, Native950AutoRetaliate.ON),
                        "relogin must not also publish the default");
                Native950AutoRetaliate.set(f.player, true);
            }
            saved = new Native950SaveStore(directory).load("retaliate");
            check((saved.skillProgress().combatSettings & Native950CombatSettings.AUTO_RETALIATE) != 0,
                    "turning it back on round-trips too");
            System.out.println("  persistence: the existing combat-settings byte (no new feature tag) carries the"
                    + " setting through a full-save relogin, and the pre-existing login var burst"
                    + " (Native950Session.sendNative950LoginState) republishes it on varp 462");
        } catch (Exception failure) { throw new AssertionError(failure); }
    }

    // ------------------------------------------------------------------ fixtures

    private static WorldTile clearHome() {
        World.getRegion(12850, true);
        for (int x = 3252; x <= 3260; x++) for (int y = 3234; y <= 3242; y++) {
            WorldTile tile = new WorldTile(x, y, 0);
            if (Native950MeleeReach.clearFootprint(tile, 1) && !Native950MeleeReach.contactTiles(tile, 1).isEmpty()) return tile;
        }
        throw new AssertionError("No clear 950 test footprint");
    }

    private static final class Frame {
        final ServerPacket type; final byte[] body;
        Frame(ServerPacket t, byte[] b) { type = t; body = b; }
    }

    private static final class Tick {
        final boolean npcHit, playerHit;
        Tick(boolean npcHit, boolean playerHit) { this.npcHit = npcHit; this.playerHit = playerHit; }
    }

    /** Player + encrypted transport + the real input router, for IF_BUTTON1 routing. */
    private static final class Fixture implements AutoCloseable {
        final int[] incoming = {3, 5, 7, 11}, outgoing = {53, 55, 57, 61};
        final Native950Isaac client = new Native950Isaac(incoming), server = new Native950Isaac(outgoing);
        final Native950GameTransport transport = new Native950GameTransport(new Native950Isaac(incoming), new Native950Isaac(outgoing), Thread.currentThread());
        final EmbeddedChannel channel = new EmbeddedChannel(transport) {
            @Override protected java.net.SocketAddress remoteAddress0() { return new java.net.InetSocketAddress("127.0.0.1", 43651); }
        };
        final List<Frame> output = new ArrayList<Frame>();
        final Player player;
        final Native950Interactions input;

        Fixture() {
            player = Player.createNative950("retalprobe", new WorldTile(3217, 3258, 0), channel);
            player.setActive(true); player.setRunning(false); Native950World.installVarpSink(player);
            World.addNative950Player(player, 1); World.updateEntityRegion(player);
            player.loadMapRegions(); player.setClientHasLoadedMapRegion();
            Native950ItemCatalog catalog = new Native950ItemCatalog(Collections.<Native950ItemCatalog.Entry>emptyList()).withLegacyDrops();
            Native950Content.BankUi bank = new Native950Content.BankUi(517, 201, 15, 317, 39, new int[11], new int[11],
                    Collections.emptyList(), Collections.emptyList());
            input = new Native950Interactions(player, channel, new Native950Content(catalog, bank), null, null);
            drain(); output.clear();
        }

        /** IF_BUTTON 1..10: the opcode table of network/.../Native950Actions.INTERFACE_OPCODES. */
        void click(int face, int component, int slot, int item, int option) {
            output.clear();
            int hash = (face << 16) | component;
            int[] opcodes = {18, 122, 89, 100, 81, 126, 49, 66, 31, 59};
            check(option >= 1 && option <= opcodes.length, "IF_BUTTON option is 1..10");
            ByteBuf b = Unpooled.buffer(10);
            b.writeByte((opcodes[option - 1] + client.getAsInt()) & 255);
            b.writeMedium(item); b.writeByte(hash >>> 16); b.writeByte(hash >>> 24); b.writeByte(hash);
            b.writeByte(hash >>> 8); b.writeShort(slot);
            channel.writeInbound(b); channel.runPendingTasks();
            check(transport.drainActions(a -> { actions++; input.handle(a); }) == 1, "one action crosses the encrypted transport");
            drain();
        }

        String messages() {
            StringBuilder out = new StringBuilder("[messages:");
            for (Frame f : output) if (f.type == ServerPacket.MESSAGE_GAME)
                out.append(' ').append(new String(f.body, StandardCharsets.ISO_8859_1).replaceAll("[^ -~]", " ").trim());
            return out.append(']').toString();
        }

        boolean message(String part) {
            for (Frame f : output)
                if (f.type == ServerPacket.MESSAGE_GAME && new String(f.body, StandardCharsets.ISO_8859_1).contains(part)) return true;
            return false;
        }

        /** The last varp value for an id, from either width. Small: value, id>>>8, id+128. */
        Integer varp(int id) {
            Integer value = null;
            for (Frame f : output) {
                if (f.type == ServerPacket.VARP_SMALL && f.body.length == 3) {
                    byte[] b = f.body;
                    if ((((u(b[2]) - 128) & 255) | (u(b[1]) << 8)) == id) value = Integer.valueOf(b[0]);
                } else if (f.type == ServerPacket.VARP_LARGE && f.body.length == 6) {
                    byte[] b = f.body;
                    if ((((u(b[0]) - 128) & 255) | (u(b[1]) << 8)) == id)
                        value = Integer.valueOf((u(b[2]) << 8) | u(b[3]) | (u(b[4]) << 24) | (u(b[5]) << 16));
                }
            }
            return value;
        }

        void drain() {
            channel.flush(); channel.runPendingTasks(); Object message;
            while ((message = channel.readOutbound()) != null) try {
                check(message instanceof ByteBuf, "transport encoded bytes");
                ByteBuf b = (ByteBuf) message;
                while (b.isReadable()) {
                    int opcode = (b.readUnsignedByte() - server.getAsInt()) & 255;
                    if (opcode >= 128) opcode = ((opcode - 128) << 8) | ((b.readUnsignedByte() - server.getAsInt()) & 255);
                    ServerPacket type = null;
                    for (ServerPacket t : ServerPacket.values()) if (t.opcode() == opcode) { type = t; break; }
                    check(type != null, "known encrypted opcode " + opcode);
                    int size = type.size();
                    if (size == -1) size = b.readUnsignedByte(); else if (size == -2) size = b.readUnsignedShort();
                    check(size >= 0 && size <= b.readableBytes(), "native frame boundary");
                    byte[] body = new byte[size]; b.readBytes(body); output.add(new Frame(type, body)); frames++;
                }
            } finally { ReferenceCountUtil.release(message); }
            channel.checkException();
            check(transport.terminalFailure() == null, "transport has no terminal failure");
        }

        public void close() { input.close(); World.removeNative950Player(player); channel.finishAndReleaseAll(); }
    }

    /** A live creature, the real melee loop and real ticks. */
    private static final class CombatFixture implements AutoCloseable {
        final Native950GameTransport transport = new Native950GameTransport(new Native950Isaac(new int[] {9, 5, 0, 1}),
                new Native950Isaac(new int[] {59, 55, 50, 51}), Thread.currentThread());
        final EmbeddedChannel channel = new EmbeddedChannel(transport);
        final Native950MeleeCombat combat = new Native950MeleeCombat(Thread.currentThread(), new Native950MeleeCombat.Rolls() {
            public boolean accurate(long attack, long defence) { return true; }
            // One life point a swing: the creature can keep hitting for forty ticks without killing
            // the probe, and a player swing is still a hit on the creature.
            public int damage(int maximum) { return maximum == 0 ? 0 : 1; }
        });
        final NPC npc; final Player player;

        CombatFixture(int id, WorldTile home) {
            World.getRegion(home.getRegionId(), true);
            Native950NpcCombatProfile profile = Native950NpcCombatCatalog.fromRunningCache(id);
            check(profile != null, "the fixture creature has a generic profile");
            npc = NPC.createNative950(id, home, profile.size);
            World.addNative950Npc(npc); World.updateEntityRegion(npc);
            combat.register(npc);
            check(combat.supports(npc), "the fixture creature is admitted by the loop");
            WorldTile start = Native950MeleeReach.contactTiles(home, npc.getSize()).get(0);
            player = Player.createNative950("retalcombat", start, channel);
            player.setActive(true); player.setRunning(true);
            Native950World.installVarpSink(player);
            World.addNative950Player(player, 1); World.updateEntityRegion(player); player.loadMapRegions();
            player.getEquipment().getItems().set(Equipment.SLOT_WEAPON, new Item(1277, 1));
            player.getAppearence().generateAppearenceData();
            player.setHitpoints(player.getMaxHitpoints());
            combat.attach(player);
            drain();
        }

        Tick tick() {
            combat.beforeMovement(); player.processMovement(); npc.processNative950Movement(); combat.afterMovement();
            Tick state = new Tick(!npc.getNextHits().isEmpty(), !player.getNextHits().isEmpty());
            player.resetMasks(); npc.resetMasks();
            drain();
            return state;
        }

        void drain() {
            channel.flush(); channel.runPendingTasks(); Object message;
            while ((message = channel.readOutbound()) != null) ReferenceCountUtil.release(message);
            channel.checkException();
        }

        public void close() {
            combat.detach(player); combat.clear();
            World.removeNative950Player(player); World.removeNative950Npc(npc); channel.finishAndReleaseAll();
        }
    }

    /** A real {@link Native950Session} over a disposable save store, for login and relogin. */
    private static final class SessionFixture implements AutoCloseable {
        final int[] seed = {41, 29, 17, 3};
        final Native950Isaac outCipher = new Native950Isaac(seed);
        final Native950GameTransport transport = new Native950GameTransport(new Native950Isaac(seed), new Native950Isaac(seed), Thread.currentThread(), 256, 128);
        final EmbeddedChannel channel = new EmbeddedChannel(transport);
        final Player player; final Native950Session session;
        final Native950EntityFrames encoder = new Native950EntityFrames();
        final List<int[]> varps = new ArrayList<int[]>();
        boolean closed;

        SessionFixture(String name, Path directory) throws Exception {
            Native950SaveStore store = new Native950SaveStore(directory);
            Native950Save saved = store.load(name);
            player = Player.createNative950(name, new WorldTile(3217, 3258, 0), channel);
            World.addNative950Player(player, 1); Native950World.installVarpSink(player);
            Native950ItemCatalog catalog = new Native950ItemCatalog(Collections.<Native950ItemCatalog.Entry>emptyList()).withLegacyDrops();
            Native950Content.BankUi bank = new Native950Content.BankUi(517, 201, 15, 317, 39, new int[11], new int[11],
                    Collections.emptyList(), Collections.emptyList());
            Native950World.SceneConfig scene = new Native950World.SceneConfig(player.getX(), player.getY(), 0, 1, 5, 0, 0, 0);
            session = new Native950Session(player, channel, transport, scene, new Native950Content(catalog, bank), store, saved, null);
            session.initialAppearance(null);
            for (Native950Packets.Packet packet : encoder.admit(player, scene, Collections.singletonList(player))) channel.write(packet);
            List<Native950Packets.Packet> bootstrap = Arrays.asList(Native950Packets.openTop(1477),
                    Native950Packets.openSub(1477, 104, 1473, true), Native950Packets.openSub(1477, 115, 1462, true));
            Native950World.mirrorBootstrapInterfaces(player, bootstrap);
            for (Native950Packets.Packet packet : bootstrap) channel.write(packet);
            session.ready(encoder); drain();
        }

        boolean sawVarp(int id, int value) {
            for (int[] row : varps) if (row[0] == id && row[1] == value) return true;
            return false;
        }

        void drain() {
            channel.flush(); channel.runPendingTasks(); Object message;
            while ((message = channel.readOutbound()) != null) try {
                check(message instanceof ByteBuf, "encrypted output bytes");
                ByteBuf b = (ByteBuf) message;
                while (b.isReadable()) {
                    int opcode = (b.readUnsignedByte() - outCipher.getAsInt()) & 255;
                    if (opcode >= 128) opcode = (opcode - 128) << 8 | ((b.readUnsignedByte() - outCipher.getAsInt()) & 255);
                    ServerPacket kind = null;
                    for (ServerPacket k : ServerPacket.values()) if (k.opcode() == opcode) { kind = k; break; }
                    check(kind != null, "known current output opcode " + opcode);
                    int length = kind.size();
                    if (length == -1) length = b.readUnsignedByte(); else if (length == -2) length = b.readUnsignedShort();
                    check(length >= 0 && length <= b.readableBytes(), "exact encrypted frame boundary");
                    byte[] body = new byte[length]; b.readBytes(body); frames++;
                    if (kind == ServerPacket.VARP_SMALL && length == 3)
                        varps.add(new int[] { ((u(body[2]) - 128) & 255) | (u(body[1]) << 8), body[0] });
                    else if (kind == ServerPacket.VARP_LARGE && length == 6)
                        varps.add(new int[] { ((u(body[0]) - 128) & 255) | (u(body[1]) << 8),
                                (u(body[2]) << 8) | u(body[3]) | (u(body[4]) << 24) | (u(body[5]) << 16) });
                }
            } finally { ReferenceCountUtil.release(message); }
            channel.checkException();
            check(transport.terminalFailure() == null, "transport remains synchronized");
        }

        public void close() {
            if (closed) return;
            closed = true;
            session.close(); encoder.release(player); channel.finishAndReleaseAll();
        }
    }

    private static int u(byte b) { return b & 255; }
}
