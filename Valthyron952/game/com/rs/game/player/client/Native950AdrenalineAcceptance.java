package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.GeneralRequirementMap;
import com.rs.game.World;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.game.player.client.Native950AbilityBook.Ability;
import com.rs.network.modern.Native950GameTransport;
import com.rs.network.modern.Native950Isaac;
import com.rs.network.protocol.modern950.Native950Packets;
import com.rs.network.protocol.modern950.Native950Protocol.ServerPacket;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import io.netty.channel.embedded.EmbeddedChannel;
import io.netty.util.ReferenceCountUtil;
import java.nio.charset.StandardCharsets;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.TimeUnit;

/**
 * r5: the whole adrenaline loop, from an ordinary swing to a threshold the player can afford.
 *
 * <p>The defect this program exists for: nothing in the engine moved the bar during ordinary
 * combat, so a correctly bound, correctly published meter sat at a flat 0% and no enhanced or
 * ultimate row could ever be paid for. The generation implemented here is the RS3 wiki's own
 * number for the 2026 basic attack - see {@link Native950AdrenalineMeter} for the citations and
 * for the cache evidence that this revision is the game that page describes.
 *
 * <p>Every check below that concerns generation <b>fails at baseline 0e1d522</b>: without the
 * {@code Native950MeleeCombat} hook the bar never leaves zero and
 * {@link Native950Abilities#basicAttacks} does not exist.
 *
 * <p>What this program cannot answer, stated rather than implied: no client renders here, so the
 * meter is proven only as a decoded {@code VARP_LARGE} frame carrying varp
 * {@value Native950AdrenalineMeter#VARP} - not as a bar the player sees move. Whether an
 * IF_BUTTON on a slot sprite reaches the server at all is the sibling abardrag stream's question;
 * this program drives the slot click itself, from inside the transport.
 */
public final class Native950AdrenalineAcceptance {
    private static int checks, frames, actions;
    private static void check(boolean ok, String why) { checks++; if (!ok) throw new AssertionError(why); }
    private static final int GOBLIN = 12353, BRONZE_2H = 1307;

    public static void main(String[] args) throws Exception {
        if (args.length != 1) throw new IllegalArgumentException("Usage: Native950AdrenalineAcceptance <950-cache>");
        System.setProperty(Native950World.SPAWNS_PROPERTY, "false");
        System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY, "false");
        Cache.initFlatReadOnly(Paths.get(args[0]));
        Native950Abilities.verify();
        contract();
        Native950World.getInstance().execute(() -> { loop(); return null; }).get(180, TimeUnit.SECONDS);
        System.out.println("PASS adrenaline: " + checks + " checks, " + actions + " encrypted inputs, "
                + frames + " decoded encrypted frames; the wiki's 9% per basic attack on the cache's own"
                + " 0..1000 scale, the 1.8 s cast cadence, varp 679 on the wire at every change, a basic"
                + " usable at 0%, an enhanced row reached by ordinary combat alone, an ability swing that"
                + " pays no basic-attack gain, the out-of-combat drain, and a click that is never refused"
                + " in silence");
        System.out.println("LIMIT: no client rendering - the meter is proven as a decoded varp 679 frame, not"
                + " as a bar seen to move; since r6 combatmath the swing is the fixed 1.8 s basic attack"
                + " (one cast per three ticks, the off-hand inside its ability damage, nothing paid in"
                + " Classic mode - see Native950CombatMathAcceptance); Invigorating, Fury of the Small,"
                + " Impatient, adrenaline potions, Divert/Siphon/Leech and weapon special attacks are not"
                + " modelled.");
    }

    /** The contract itself: the wiki's number, the cache's unit, and the row that still states neither. */
    private static void contract() {
        check(Native950AdrenalineMeter.VARP == 679 && Native950AdrenalineMeter.MAX == 1000,
                "the meter is varp 679 on a 0..1000 scale");
        // r5 verification: the client's own repaint path, so "the varp reached the wire" is not the
        // end of the chain. 1430:57 transmits on 679 and runs 8121, which calls 8125, which reads
        // varp 679 against 1000. verifyCacheBindings() refuses if any link moves.
        check(Native950AdrenalineMeter.METER_TRANSMIT == 8121 && Native950AdrenalineMeter.METER_SCRIPT == 8125,
                "the meter repaints through 1430:57 onVarpTransmit 8121 -> 8125");
        check(Native950AdrenalineMeter.BASIC_ATTACK_GAIN == 90,
                "a basic attack generates 9% = 90 units (RS3 wiki, Basic attacks / Adrenaline)");
        check(Native950AdrenalineMeter.BASIC_ATTACK_TICKS == 3,
                "a basic attack's fixed 1.8 second global cooldown is three game ticks");
        check(Native950AdrenalineMeter.afterBasicAttack(0) == 90
                && Native950AdrenalineMeter.afterBasicAttack(950) == 1000
                && Native950AdrenalineMeter.afterBasicAttack(1000) == 1000,
                "the gain is clamped to the published maximum");
        // The refusal three previous rounds made, restated as a live cache read: the row carries no
        // economics at all, so 9% is the wiki's number and never a cache value dressed up as one.
        for (int[] row : Native950AdrenalineMeter.BASIC_ATTACK_ROWS) {
            GeneralRequirementMap p = GeneralRequirementMap.getMap(row[2]);
            check(Native950AdrenalineMeter.BASIC_ATTACK_NAME.equals(p.getStringValue(Native950AdrenalineMeter.NAME_PARAM)),
                    "struct " + row[2] + " is the cache's Basic Attack row");
            check(p.getValue(Native950AdrenalineMeter.BASIC_GAIN_PARAM) == null
                    && p.getValue(Native950AdrenalineMeter.COOLDOWN_PARAM) == null
                    && p.getValue(Native950AdrenalineMeter.LEVEL_PARAM) == null,
                    "struct " + row[2] + " still publishes no gain, cooldown or level");
        }
        // ...while every ordinary basic row of the same cache does say 9% is 90.
        for (String name : new String[] {"punish", "fury", "rend", "backhand", "anticipation", "piercing shot", "impact"})
            check(Native950AbilityBook.byName(name).gain == Native950AdrenalineMeter.BASIC_ATTACK_GAIN,
                    name + "'s struct 2800 is the same 90 units the wiki calls 9%");
        check(Native950AbilityBook.byName("adaptive strike").gain == 120,
                "Adaptive Strike is the exception the Adrenaline page itself names");
    }

    private static void loop() {
        com.rs.utils.data.parsers.npcs.NPCCombatDefinitionsDataParser.init();
        com.rs.utils.data.parsers.npcs.NPCStatsDataParser.init();
        try (Fixture f = new Fixture()) {
            NPC npc = null;
            Native950MeleeCombat combat = new Native950MeleeCombat(Thread.currentThread(), new Native950MeleeCombat.Rolls() {
                public boolean accurate(long a, long d) { return false; }
                public int damage(int maximum) { return 0; }
                public double unit() { return 1; }
            });
            try {
                Player p = f.player;
                WorldTile home = new WorldTile(3258, 3235, 0);
                Native950NpcCombatProfile profile = Native950NpcCombatCatalog.fromRunningCache(GOBLIN);
                check(profile != null, "actual current-cache goblin profile");
                npc = NPC.createNative950(GOBLIN, home, profile.size);
                World.addNative950Npc(npc); World.updateEntityRegion(npc);
                boolean reached = false;
                for (int[] d : new int[][] {{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
                    WorldTile t = new WorldTile(home.getX() + d[0], home.getY() + d[1], 0);
                    if (!World.isFloorFree(0, t.getX(), t.getY(), 1)) continue;
                    p.setLocation(t); World.updateEntityRegion(p);
                    if (Native950MeleeReach.canReachAdjacent(p, npc)) { reached = true; break; }
                }
                check(reached, "authored collision allows adjacent combat");
                p.setNextWorldTile(null); p.resetMasks(); p.setHitpoints(1000);
                level(p, Skills.ATTACK, 60); level(p, Skills.STRENGTH, 60); level(p, Skills.DEFENCE, 99);
                for (int slot = 0; slot < p.getEquipment().getItems().getSize(); slot++) p.getEquipment().getItems().set(slot, null);
                p.getEquipment().getItems().set(3, new Item(BRONZE_2H));
                p.getPrayer().closeAllPrayers();
                f.initFrames();
                p.getInterfaceManager().registerNativeOpen(Native950ActionBar.FACE, 1477, 71);
                f.output.clear(); Native950Abilities.bootstrap(p); f.drain();
                check(Integer.valueOf(0).equals(f.varp(Native950AdrenalineMeter.VARP)),
                        "login publishes the meter at 0% on varp " + Native950AdrenalineMeter.VARP);

                // ---- the user's own route: right-click the cog, "Auto-setup Action Bar" ----------
                f.click(Native950ActionBar.FACE, Native950ActionBar.SETTINGS, -1, -1, Native950ActionBar.OP_AUTO_SETUP);
                check(f.message("Action bar set up with"), "the encrypted op-2 IF_BUTTON on 1430:256 filled the bar");
                int punish = slotOf(p, "punish"), hurricane = slotOf(p, "hurricane"), anticipation = slotOf(p, "anticipation");
                check(punish >= 0 && hurricane >= 0 && anticipation >= 0,
                        "auto-setup placed a basic, an enhanced row and the defensive row");

                combat.attach(p); combat.register(npc);
                check(combat.attack(p, npc) == null, "real encounter admitted");

                // ---- 1. ordinary combat generates, at the wiki's rate ---------------------------
                // FAILS AT BASELINE 0e1d522: nothing moved the bar for an ordinary swing.
                Native950Abilities.reset(p);
                int casts = Native950Abilities.basicAttacks(p), gains = 0;
                long lastGainTick = -Native950AdrenalineMeter.BASIC_ATTACK_TICKS, tick = 0;
                for (int i = 0; i < 24; i++) {
                    big(npc); int before = Native950Abilities.adrenaline(p);
                    int castsBefore = Native950Abilities.basicAttacks(p);
                    step(f, combat, npc); tick++;
                    boolean cast = Native950Abilities.basicAttacks(p) > castsBefore;
                    if (!cast) { check(Native950Abilities.adrenaline(p) == before, "a tick with no swing moves nothing"); continue; }
                    gains++;
                    check(Native950Abilities.basicAttacks(p) == castsBefore + 1, "one swing is one basic attack");
                    check(Native950Abilities.adrenaline(p) == Math.min(Native950AdrenalineMeter.MAX,
                            before + Native950AdrenalineMeter.BASIC_ATTACK_GAIN),
                            "the swing generated exactly 9%");
                    check(Integer.valueOf(Native950Abilities.adrenaline(p)).equals(f.varp(Native950AdrenalineMeter.VARP)),
                            "the same tick put the new value on the wire as varp " + Native950AdrenalineMeter.VARP);
                    check(tick - lastGainTick >= Native950AdrenalineMeter.BASIC_ATTACK_TICKS,
                            "no two basic attacks generate inside the 1.8 second global cooldown");
                    lastGainTick = tick;
                    check(Native950Abilities.basicAttackRemaining(p) == Native950AdrenalineMeter.BASIC_ATTACK_TICKS,
                            "the cadence gate is armed for three ticks");
                    check(!Native950Abilities.basicAttack(p)
                            && Native950Abilities.adrenaline(p) == Math.min(Native950AdrenalineMeter.MAX,
                                    before + Native950AdrenalineMeter.BASIC_ATTACK_GAIN),
                            "a second cast inside the gate generates nothing");
                }
                check(gains >= 4, "ordinary combat produced at least four basic attacks in 24 ticks, got " + gains);
                check(Native950Abilities.basicAttacks(p) - casts == gains, "every gain was one counted cast");
                check(Native950Abilities.adrenaline(p) == Math.min(Native950AdrenalineMeter.MAX,
                        Native950AdrenalineMeter.BASIC_ATTACK_GAIN * gains),
                        "the bar is exactly 9% per swing after 24 ticks of plain combat");

                // ---- 2. a threshold the player could never afford before is now affordable ------
                Ability enhanced = Native950ActionBar.ability(p, hurricane);
                check(enhanced.requirement() == 250, "Hurricane costs and requires 25% (struct 2798)");
                Native950Abilities.setAdrenaline(p, enhanced.requirement() - 10);
                f.click(Native950ActionBar.FACE, use(hurricane), -1, -1, 1);
                check(!Native950OffensiveAbilities.pending(p) && f.message("need 25% adrenaline"),
                        "one unit below the cost the enhanced row is refused, out loud");
                Native950Abilities.setAdrenaline(p, 0);
                int steps = 0;
                while (Native950Abilities.adrenaline(p) < enhanced.requirement() && steps++ < 40) { big(npc); step(f, combat, npc); }
                check(Native950Abilities.adrenaline(p) >= enhanced.requirement(),
                        "ordinary combat alone carried the bar to 25% in " + steps + " ticks");
                big(npc); f.click(Native950ActionBar.FACE, use(hurricane), -1, -1, 1);
                check(Native950OffensiveAbilities.pendingAbility(p) == enhanced,
                        "the enhanced row queues once ordinary combat has paid for it");
                int held = Native950Abilities.adrenaline(p);
                int castsBefore = Native950Abilities.basicAttacks(p);
                for (int i = 0; i < 12 && Native950OffensiveAbilities.pending(p); i++) { big(npc); step(f, combat, npc); }
                check(!Native950OffensiveAbilities.pending(p), "the queued enhanced row was consumed at a due swing");
                check(Native950Abilities.adrenaline(p) == Math.max(0, Math.min(Native950AdrenalineMeter.MAX,
                        held + Native950AdrenalineMeter.BASIC_ATTACK_GAIN
                                * (Native950Abilities.basicAttacks(p) - castsBefore)) - enhanced.cost),
                        "the cast spent its 25% on top of whatever the basic attacks before it generated");
                check(Integer.valueOf(Native950Abilities.adrenaline(p)).equals(f.varp(Native950AdrenalineMeter.VARP)),
                        "the spend reached the wire too");

                // ---- 3. the ability swing itself is not also a basic attack --------------------
                Native950Abilities.reset(p); idle(f, combat, npc, Native950AdrenalineMeter.BASIC_ATTACK_TICKS);
                big(npc); f.click(Native950ActionBar.FACE, use(punish), -1, -1, 1);
                check(Native950OffensiveAbilities.pendingAbility(p).name.equals("Punish"),
                        "a basic queues at 0% adrenaline - the way out of the deadlock");
                int before = -1, castsAt = -1;
                for (int i = 0; i < 12 && Native950OffensiveAbilities.pending(p); i++) {
                    big(npc); before = Native950Abilities.adrenaline(p); castsAt = Native950Abilities.basicAttacks(p);
                    step(f, combat, npc);
                }
                check(!Native950OffensiveAbilities.pending(p), "Punish was consumed at a due swing");
                check(Native950Abilities.basicAttacks(p) == castsAt,
                        "the tick the ability replaced the swing counted no basic attack");
                check(Native950Abilities.adrenaline(p) == before + Native950AbilityBook.byName("punish").gain,
                        "only the row's own 9% was added on the cast tick");

                // ---- 4. a player at 0% can use a basic with nothing else on the bar ------------
                Native950Abilities.reset(p);
                check(Native950Abilities.adrenaline(p) == 0
                        && Native950AbilityBook.adrenalineRefusal(Native950AbilityBook.byName("punish"), 0) == null
                        && Native950AbilityBook.adrenalineRefusal(Native950ActionBar.ability(p, anticipation), 0) == null,
                        "no basic has an adrenaline requirement, so 0% is never a dead end");
                idle(f, combat, npc, Native950AdrenalineMeter.BASIC_ATTACK_TICKS);
                f.output.clear(); f.click(Native950ActionBar.FACE, use(anticipation), -1, -1, 1);
                check(Native950Abilities.stunImmune(p),
                        "the defensive basic activated from the bar at 0% adrenaline");
                check(Integer.valueOf(Native950Abilities.adrenaline(p)).equals(f.varp(Native950AdrenalineMeter.VARP))
                        && Native950Abilities.adrenaline(p) >= Native950AdrenalineMeter.BASIC_ATTACK_GAIN,
                        "and put its own gain on the wire");

                // ---- 5. the out-of-combat drain is unchanged -----------------------------------
                combat.stop(p); Native950Abilities.reset(p); Native950Abilities.setAdrenaline(p, 300);
                int stoppedCasts = Native950Abilities.basicAttacks(p);
                long idleAt = Native950Abilities.idleTicks(p);
                idle(f, combat, npc, (int) (Native950AbilityBook.STANCE_TICKS - idleAt));
                check(Native950Abilities.adrenaline(p) == 300, "the stance holds 30% through the 17th idle tick");
                idle(f, combat, npc, 1);
                check(Native950Abilities.adrenaline(p) == 250, "the 18th idle tick drains 5%");
                idle(f, combat, npc, 10);
                check(Native950Abilities.adrenaline(p) == 0, "the bar drains to zero out of combat");
                // r5 verification fix: this compared basicAttacks(p) with itself, so it asserted
                // nothing while the PASS line claimed the drain window had been checked.
                check(Native950Abilities.basicAttacks(p) == stoppedCasts,
                        "a stopped encounter casts no basic attacks over the whole drain window, got "
                                + (Native950Abilities.basicAttacks(p) - stoppedCasts));

                // ---- 6. no click is refused in silence ----------------------------------------
                // FAILS AT BASELINE 0e1d522: every one of these paths returned without a word.
                check(combat.attack(p, npc) == null, "re-engage for the refusal cases");
                check(p.getInterfaceManager().unregisterNativeOpen(Native950ActionBar.FACE), "bar mount released");
                f.output.clear(); f.click(Native950ActionBar.FACE, use(punish), -1, -1, 1);
                check(!Native950OffensiveAbilities.pending(p), "an unmounted bar still cannot queue");
                check(f.message("action bar is not open"),
                        "and says so instead of looking exactly like a lost packet " + f.messages());
                p.getInterfaceManager().registerNativeOpen(Native950ActionBar.FACE, 1477, 71);
                p.setStunDelay(com.rs.utils.Utils.currentTimeMillis() + 10000);
                f.output.clear(); f.click(Native950ActionBar.FACE, use(punish), -1, -1, 1);
                check(!Native950OffensiveAbilities.pending(p) && f.message("You are stunned"),
                        "a stunned player is told why " + f.messages());
                f.output.clear(); f.click(Native950ActionBar.FACE, use(anticipation), -1, -1, 1);
                check(!Native950Abilities.stunImmune(p) && f.message("You are stunned"),
                        "the defensive row says why too " + f.messages());
                p.setStunDelay(0);
                f.drain();
            } finally {
                combat.detach(p(f)); combat.clear(); if (npc != null) World.removeNPC(npc);
            }
        }
    }

    private static Player p(Fixture f) { return f.player; }
    private static void big(NPC npc) { npc.setHitpoints(50000); }
    private static int use(int slot) { return Native950ActionBar.FIRST_USE + Native950ActionBar.STRIDE * slot; }
    private static int slotOf(Player p, String name) {
        for (int slot = 0; slot < Native950ActionBar.SLOTS; slot++) {
            Ability a = Native950ActionBar.ability(p, slot);
            if (a != null && a.name.equalsIgnoreCase(name)) return slot;
        }
        return -1;
    }
    private static void level(Player p, int skill, int level) {
        p.getSkills().setXp(skill, Skills.getXPForLevel(skill, level));
        p.getSkills().set(skill, level);
    }
    private static void idle(Fixture f, Native950MeleeCombat combat, NPC npc, int count) {
        for (int i = 0; i < count; i++) step(f, combat, npc);
    }
    /** One real world tick: the ability clock, then both combat phases, then the encrypted frames. */
    private static void step(Fixture f, Native950MeleeCombat combat, NPC npc) {
        f.player.resetMasks(); npc.resetMasks();
        Native950Abilities.tick(f.player);
        combat.beforeMovement(); combat.afterMovement();
        check(Native950Hits.from(npc).refusals() == 0, "real damage stays renderable through the native hitmark path");
        if (Native950EntityMasks.playerMasks(f.player) != null)
            com.rs.network.protocol.modern950.Native950PlayerMasks.encode(Native950EntityMasks.playerMasks(f.player).build());
        f.encoder.beginFrames(Collections.singletonList(f.player));
        f.encoder.encode(new Native950Frames.Frame(f.player, f.channel, Collections.singletonList(f.player),
                Collections.singletonList(npc), f.npcView, false, 5, f.player.getX(), f.player.getY(), f.player.getPlane()));
        f.drain();
    }

    private static final class Frame {
        final ServerPacket type; final byte[] body;
        Frame(ServerPacket t, byte[] b) { type = t; body = b; }
    }

    private static final class Fixture implements AutoCloseable {
        final int[] incoming = {3, 5, 7, 11}, outgoing = {53, 55, 57, 61};
        final Native950Isaac client = new Native950Isaac(incoming), server = new Native950Isaac(outgoing);
        final Native950GameTransport transport = new Native950GameTransport(new Native950Isaac(incoming), new Native950Isaac(outgoing), Thread.currentThread());
        final EmbeddedChannel channel = new EmbeddedChannel(transport);
        final List<Frame> output = new ArrayList<Frame>();
        final Native950EntityFrames encoder = new Native950EntityFrames();
        final Native950NpcView npcView = new Native950NpcView(null, null);
        final Player player;
        final Native950Interactions input;
        Fixture() {
            player = Player.createNative950("adrenalineprobe", new WorldTile(3217, 3258, 0), channel);
            player.setActive(true); player.setRunning(false); Native950World.installVarpSink(player);
            World.addNative950Player(player, 1); World.updateEntityRegion(player);
            player.loadMapRegions(); player.setClientHasLoadedMapRegion();
            Native950ItemCatalog catalog = new Native950ItemCatalog(Collections.<Native950ItemCatalog.Entry>emptyList()).withLegacyDrops();
            Native950Content.BankUi bank = new Native950Content.BankUi(517, 201, 15, 317, 39, new int[11], new int[11],
                    Collections.emptyList(), Collections.emptyList());
            input = new Native950Interactions(player, channel, new Native950Content(catalog, bank), null, null);
            Native950Abilities.attach(player); drain(); output.clear();
        }
        void initFrames() {
            for (Native950Packets.Packet packet : encoder.admit(player,
                    new Native950World.SceneConfig(player.getX(), player.getY(), player.getPlane(), player.getIndex(), 5, 0, 0, 0),
                    Collections.singletonList(player))) channel.write(packet);
            drain();
        }
        /** IF_BUTTON 1..10: the opcode table of network/.../Native950Actions.INTERFACE_OPCODES. */
        void click(int face, int component, int slot, int item, int option) {
            output.clear(); int hash = (face << 16) | component;
            int[] opcodes = {18, 122, 89, 100, 81, 126, 49, 66, 31, 59};
            check(option >= 1 && option <= opcodes.length, "IF_BUTTON option is 1..10");
            ByteBuf b = Unpooled.buffer(10); b.writeByte((opcodes[option - 1] + client.getAsInt()) & 255);
            b.writeMedium(item); b.writeByte(hash >>> 16); b.writeByte(hash >>> 24); b.writeByte(hash); b.writeByte(hash >>> 8);
            b.writeShort(slot); send(b);
        }
        void send(ByteBuf b) {
            channel.writeInbound(b); channel.runPendingTasks();
            check(transport.drainActions(action -> { actions++; input.handle(action); }) == 1,
                    "one action crosses the encrypted transport");
            drain();
        }
        boolean message(String part) {
            for (Frame f : output)
                if (f.type == ServerPacket.MESSAGE_GAME && new String(f.body, StandardCharsets.ISO_8859_1).contains(part)) return true;
            return false;
        }
        String messages() {
            StringBuilder out = new StringBuilder("[messages:");
            for (Frame f : output)
                if (f.type == ServerPacket.MESSAGE_GAME)
                    out.append(' ').append(new String(f.body, StandardCharsets.ISO_8859_1).replaceAll("[^ -~]", " ").trim());
            return out.append(']').toString();
        }
        Integer varp(int id) {
            Integer value = null;
            for (Frame f : output) if (f.type == ServerPacket.VARP_LARGE) {
                byte[] b = f.body; int actual = ((u(b[0]) - 128) & 255) | (u(b[1]) << 8);
                if (actual == id) value = (u(b[2]) << 8) | u(b[3]) | (u(b[4]) << 24) | (u(b[5]) << 16);
            }
            return value;
        }
        void drain() {
            channel.flush(); channel.runPendingTasks(); Object message;
            while ((message = channel.readOutbound()) != null) try {
                check(message instanceof ByteBuf, "transport encoded bytes"); ByteBuf b = (ByteBuf) message;
                while (b.isReadable()) {
                    int opcode = (b.readUnsignedByte() - server.getAsInt()) & 255;
                    if (opcode >= 128) opcode = ((opcode - 128) << 8) | ((b.readUnsignedByte() - server.getAsInt()) & 255);
                    ServerPacket type = null;
                    for (ServerPacket t : ServerPacket.values()) if (t.opcode() == opcode) { type = t; break; }
                    check(type != null, "known encrypted opcode");
                    int size = type.size();
                    if (size == -1) size = b.readUnsignedByte(); else if (size == -2) size = b.readUnsignedShort();
                    check(size >= 0 && size <= b.readableBytes(), "native frame boundary");
                    byte[] body = new byte[size]; b.readBytes(body); output.add(new Frame(type, body)); frames++;
                }
            } finally { ReferenceCountUtil.release(message); }
            channel.checkException();
            check(transport.terminalFailure() == null, "transport has no terminal failure");
        }
        public void close() {
            encoder.release(player); npcView.close(); Native950Abilities.close(player); input.close();
            World.removeNative950Player(player); channel.finishAndReleaseAll();
        }
    }

    private static int u(byte b) { return b & 255; }
}
