package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cores.CoresManager;
import com.rs.game.World;
import com.rs.game.WorldTile;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.Prayer;
import com.rs.game.player.Skills;
import com.rs.game.tasks.WorldTasksManager;
import com.rs.network.modern.Native950GameTransport;
import com.rs.network.modern.Native950Isaac;
import com.rs.network.protocol.modern950.Native950Actions;
import com.rs.network.protocol.modern950.Native950Packets;
import com.rs.network.protocol.modern950.Native950Protocol.ServerPacket;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import io.netty.channel.embedded.EmbeddedChannel;
import io.netty.util.ReferenceCountUtil;

import java.nio.file.Paths;
import java.util.Collections;
import java.util.concurrent.TimeUnit;

/**
 * Actual-cache acceptance for Eclipsed Soul, the prayer round 2 had to leave with no effect.
 *
 * <p>The whole chain is driven from the wire: a real encrypted backpack "Read" on the Eclipsed
 * Soul prayer codex (57544) unlocks it through {@code Native950Interactions}, a real encrypted
 * IF_BUTTON on the prayer window's catalogue row 26 activates it through
 * {@code Native950PrayerBook}, and the effect is then measured over real native combat ticks
 * against a real creature from this cache.
 *
 * <p>This also closes the gap round 2's verifier recorded as unproved: "activating an unlocked
 * codex prayer from the prayer window is still not driven by a test". It is, here.
 *
 * <p><b>Why the crit is deterministic.</b> The fixture's {@code Rolls} returns a constant 0.12 for
 * every unit roll. {@code Native950OffensiveAbilities} crits when the roll is strictly below the
 * chance, which is 0.10 without Eclipsed Soul and 0.10 + {@value Native950EclipsedSoul#CRITICAL_BONUS}
 * with it - so 0.12 crits with the prayer and does not crit without it, and the +4% is what the
 * difference in damage measures rather than something asserted about a helper.
 *
 * <p>RS3 wiki ("Eclipsed Soul"): "+4% critical strike chance", "heals the player for 1% of their
 * max life points every 0.6 seconds for six seconds ... any time they critically strike", the heal
 * "does not stack, but its duration can be refreshed", the hitsplats "will not appear whenever the
 * player is at or above 100% life points, and the duration ... will continue to count down", and
 * "turning off the Eclipsed Soul prayer while its healing effect is active will not stop its
 * healing effect".
 */
public final class Native950EclipsedSoulAcceptance {

    private static int checks, inputs, ticks;

    /** Eclipsed Soul is catalogue row 26 of the normal book; the engine number is 26 as well. */
    private static final int ROW = 26;
    /** Punish: Powers face 1450, melee page component 3, book row 9, as the abilities acceptance drives it. */
    private static final int POWERS_FACE = 1450, POWERS_PAGE = 3, PUNISH_ROW = 9;
    /** Every unit roll. Below 0.14 and at or above 0.10: crits only while Eclipsed Soul is on. */
    private static final double ROLL = 0.12;
    /** A real creature of this cache, with a combat profile the native layer already drives. */
    private static final int GOBLIN = 12353;
    private static final com.rs.game.WorldTile HOME = new com.rs.game.WorldTile(3258, 3235, 0);

    public static void main(String[] args) throws Exception {
        require(args.length == 1, "Usage: Native950EclipsedSoulAcceptance <950-flat-cache-directory>");
        System.setProperty(Native950World.SPAWNS_PROPERTY, "false");
        System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY, "false");
        Cache.initFlatReadOnly(Paths.get(args[0]));
        Native950Abilities.verify();
        Native950World.getInstance().execute(() -> { run(); return null; }).get(180, TimeUnit.SECONDS);
        require(CoresManager.getNative950Scheduler().failed() == 0, "Scheduler recorded a failure");
        System.out.println("PASS: " + checks + " Eclipsed Soul checks, " + inputs + " encrypted inputs, "
                + ticks + " real combat ticks; an encrypted \"Read\" on codex 57544 unlocks the prayer, an"
                + " encrypted click on catalogue row 26 activates it, the same ability roll crits only while it"
                + " is on, and a critical strike heals 1% of the maximum life points on each of ten ticks -"
                + " exactly a tenth of the pool - refreshing rather than stacking, continuing after the prayer"
                + " is switched off, and paying nothing at full life points while still counting down.");
        System.out.println("LIMIT: no client rendering, and no buff-bar timer is published for the status - the"
                + " wiki describes one but no 950 binding for it has been verified and none is guessed. Only"
                + " abilities roll a critical strike in this tree, so an auto-attack never arms the heal. The"
                + " effect is deliberately transient and takes no feature tag: six seconds does not outlive a"
                + " logout. The +4% is proved by one roll either side of the boundary rather than by sampling.");
    }

    private static void run() {
        com.rs.utils.data.parsers.npcs.NPCCombatDefinitionsDataParser.init();
        com.rs.utils.data.parsers.npcs.NPCStatsDataParser.init();
        require(Native950PrayerPins.verify(), "Round-2 prayer pins failed: " + Native950PrayerPins.problem());
        require(Native950PrayerCodex.verifyCacheBindings(), "Codex bindings failed: " + Native950PrayerCodex.problem());
        try (Fixture f = new Fixture()) {
            Player p = f.player;
            Prayer prayer = p.getPrayer();

            // ---------------------------------------------------------- unlock and activate
            require(!prayer.hasCodexPrayer(Native950PrayerCodex.ECLIPSED_SOUL),
                    "A fresh character already knows Eclipsed Soul");
            f.clickPrayerRow(ROW);
            require(!prayer.usingPrayer(0, Prayer.ECLIPSED_SOUL),
                    "A locked Eclipsed Soul activated from the prayer window");
            check("with no codex read, an encrypted click on catalogue row 26 activates nothing");

            require(Native950Skilling.giveItem(p, Native950PrayerCodex.ECLIPSED_SOUL_CODEX, 1),
                    "Fixture cannot give the Eclipsed Soul prayer codex");
            f.readBackpack(Native950PrayerCodex.ECLIPSED_SOUL_CODEX);
            require(prayer.hasCodexPrayer(Native950PrayerCodex.ECLIPSED_SOUL),
                    "The encrypted \"Read\" did not unlock Eclipsed Soul");
            check("an encrypted backpack \"Read\" on codex 57544 unlocks Eclipsed Soul");

            f.clickPrayerRow(ROW);
            require(prayer.usingPrayer(0, Prayer.ECLIPSED_SOUL),
                    "An unlocked Eclipsed Soul did not activate from the prayer window");
            require(Native950EclipsedSoul.active(p), "Eclipsed Soul is on but not seen as active");
            check("once unlocked, the same encrypted click on row 26 activates it (round 2 left this unproved)");

            // ---------------------------------------------------------- the +4% critical chance
            f.clickPrayerRow(ROW);
            require(!prayer.usingPrayer(0, Prayer.ECLIPSED_SOUL), "The prayer did not switch off");
            int plain = f.strike();
            require(Native950EclipsedSoul.remaining(p) == 0,
                    "A roll of " + ROLL + " crit without Eclipsed Soul, so the boundary proves nothing");
            check("with the prayer off, a unit roll of 0.12 does not reach the 0.10 critical chance");

            f.clickPrayerRow(ROW);
            require(prayer.usingPrayer(0, Prayer.ECLIPSED_SOUL), "The prayer did not switch back on");
            int critical = f.strike();
            require(critical > plain, "The same roll with Eclipsed Soul dealt " + critical
                    + ", not more than the uncritical " + plain);
            require(Native950EclipsedSoul.remaining(p) == Native950EclipsedSoul.HEAL_TICKS,
                    "A critical strike did not arm the six-second heal; " + Native950EclipsedSoul.remaining(p)
                            + " ticks pending");
            check("the same roll crits with the prayer on (" + plain + " -> " + critical
                    + " damage) and arms the ten-tick heal");

            // ---------------------------------------------------------- the heal itself
            int max = p.getMaxHitpoints();
            p.setHitpoints(max / 2);
            int before = p.getHitpoints(), paid = 0;
            for (int tick = 0; tick < Native950EclipsedSoul.HEAL_TICKS; tick++) {
                int elapsed = tick;
                int expected = max * (elapsed + 1) / 100 - max * elapsed / 100;
                int was = p.getHitpoints();
                f.tick();
                require(p.getHitpoints() - was == expected, "Heal tick " + tick + " paid "
                        + (p.getHitpoints() - was) + " engine hitpoints, expected " + expected);
                paid += expected;
            }
            require(paid == max / 10, "Ten ticks paid " + paid + " of a " + max
                    + " pool; a tenth is " + max / 10);
            require(p.getHitpoints() - before == max / 10, "The character gained " + (p.getHitpoints() - before)
                    + ", not a tenth of the pool");
            require(Native950EclipsedSoul.remaining(p) == 0, "The heal did not end after ten ticks");
            check("a critical strike heals exactly a tenth of the maximum life points over ten ticks");

            f.tick();
            require(p.getHitpoints() - before == max / 10, "The heal kept paying after it ended");
            check("the heal stops on its own after six seconds");

            // ---------------------------------------------------------- refresh, not stack
            Native950EclipsedSoul.criticalStrike(p);
            f.tick(); f.tick();
            require(Native950EclipsedSoul.remaining(p) == Native950EclipsedSoul.HEAL_TICKS - 2,
                    "Two ticks did not take the timer to 8");
            Native950EclipsedSoul.criticalStrike(p);
            require(Native950EclipsedSoul.remaining(p) == Native950EclipsedSoul.HEAL_TICKS,
                    "A second critical strike did not refresh the duration to six seconds");
            check("a critical strike during the heal refreshes the duration instead of stacking a second one");

            // ---------------------------------------------------------- switching the prayer off
            f.clickPrayerRow(ROW);
            require(!prayer.usingPrayer(0, Prayer.ECLIPSED_SOUL), "The prayer did not switch off");
            int held = p.getHitpoints();
            f.tick();
            require(p.getHitpoints() > held, "Switching the prayer off stopped the running heal");
            require(Native950EclipsedSoul.remaining(p) > 0, "Switching the prayer off cleared the timer");
            check("switching the prayer off while the heal runs does not stop it, exactly as the wiki says");

            // ---------------------------------------------------------- full life points
            p.setHitpoints(max);
            int full = Native950EclipsedSoul.remaining(p);
            f.tick();
            require(p.getHitpoints() == max, "A heal payout was made at full life points");
            require(Native950EclipsedSoul.remaining(p) == full - 1,
                    "The duration did not count down while the character was at full life points");
            check("at full life points nothing is healed and the duration still counts down");

            // ---------------------------------------------------------- nothing without the prayer
            Native950EclipsedSoul.clear(p);
            Native950EclipsedSoul.criticalStrike(p);
            require(Native950EclipsedSoul.remaining(p) == 0,
                    "A critical strike armed the heal with the prayer switched off");
            check("a critical strike with the prayer off arms nothing");
        }
    }

    // ------------------------------------------------------------------ fixture

    private static final class Fixture implements AutoCloseable {
        final int[] incoming = {3, 5, 7, 11}, outgoing = {53, 55, 57, 61};
        final Native950Isaac client = new Native950Isaac(incoming), server = new Native950Isaac(outgoing);
        final Native950GameTransport transport = new Native950GameTransport(new Native950Isaac(incoming),
                new Native950Isaac(outgoing), Thread.currentThread());
        final EmbeddedChannel channel = new EmbeddedChannel(transport);
        final Native950EntityFrames encoder = new Native950EntityFrames();
        final Native950NpcView npcView = new Native950NpcView(null, null);
        final Player player;
        final Native950Interactions input;
        final Native950PrayerBook book;
        final Native950MeleeCombat combat;
        Native950NpcCombatProfile profile;
        NPC target;

        Fixture() {
            player = Player.createNative950("eclipsedsoul", new WorldTile(3217, 3258, 0), channel);
            player.setActive(true); player.setRunning(false); Native950World.installVarpSink(player);
            World.addNative950Player(player, 1); World.updateEntityRegion(player);
            player.loadMapRegions(); player.setClientHasLoadedMapRegion();
            for (int skill : new int[] {Skills.PRAYER, Skills.ATTACK, Skills.STRENGTH, Skills.DEFENCE,
                    Skills.RANGE, Skills.MAGIC, Skills.NECROMANCY, Skills.HITPOINTS}) {
                player.getSkills().setXp(skill, Skills.getXPForLevel(skill, 99));
                player.getSkills().set(skill, 99);
            }
            player.getPrayer().setPrayerpoints(990);
            player.getAppearence().generateAppearenceData();
            player.getAppearence().generateIconsData();
            Native950ItemCatalog catalog = new Native950ItemCatalog(
                    Collections.<Native950ItemCatalog.Entry>emptyList()).withLegacyDrops();
            Native950Content.BankUi bank = new Native950Content.BankUi(517, 201, 15, 317, 39,
                    new int[11], new int[11], Collections.emptyList(), Collections.emptyList());
            input = new Native950Interactions(player, channel, new Native950Content(catalog, bank), null, null);
            book = new Native950PrayerBook(player, channel);
            book.bootstrap();
            Native950Abilities.attach(player);
            combat = new Native950MeleeCombat(Thread.currentThread(), new Native950MeleeCombat.Rolls() {
                // Auto-attacks are silenced (a miss for zero) so the only damage the creature ever
                // takes is the ability's, which is what the critical-strike assertions measure.
                public boolean accurate(long attack, long defence) { return false; }
                public int damage(int maximum) { return 0; }
                public double unit() { return ROLL; }
            });
            drain();
            for (Native950Packets.Packet packet : encoder.admit(player,
                    new Native950World.SceneConfig(player.getX(), player.getY(), player.getPlane(),
                            player.getIndex(), 5, 0, 0, 0), Collections.singletonList(player)))
                channel.write(packet);
            drain();
            engage();
        }

        /** A real creature from this cache, reachable, with the Powers book mounted for Punish. */
        private void engage() {
            profile = Native950NpcCombatCatalog.fromRunningCache(GOBLIN);
            require(profile != null, "The current cache has no goblin " + GOBLIN + " combat profile");
            spawnTarget();
            boolean reached = false;
            for (int[] step : new int[][] {{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
                WorldTile tile = new WorldTile(HOME.getX() + step[0], HOME.getY() + step[1], 0);
                if (!World.isFloorFree(0, tile.getX(), tile.getY(), 1)) continue;
                player.setLocation(tile); World.updateEntityRegion(player);
                if (Native950MeleeReach.canReachAdjacent(player, target)) { reached = true; break; }
            }
            require(reached, "No reachable tile beside the goblin");
            player.setNextWorldTile(null); player.resetMasks();
            player.getEquipment().getItems().set(3, new com.rs.game.item.Item(1307));   // plain bronze 2h
            require(Native950OffensiveAbilities.equipmentAllowed(player), "The plain bronze 2h was not admitted");
            combat.attach(player);
            drain();
        }

        private void spawnTarget() {
            target = NPC.createNative950(GOBLIN, HOME, profile.size);
            World.addNative950Npc(target); World.updateEntityRegion(target);
            combat.register(target);
        }

        /**
         * A goblin has a small life-point pool and this fixture's rolls make an ordinary swing
         * hurt, so the creature is replaced whenever a measurement killed it. Nothing about the
         * prayer depends on which goblin is standing there.
         */
        void ensureTarget() {
            if (target != null && (target.isDead() || target.hasFinished())) {
                World.removeNPC(target); target = null;
            }
            if (target == null) spawnTarget();
            if (target.getHitpoints() < target.getMaxHitpoints()) target.setHitpoints(target.getMaxHitpoints());
        }

        /** One Punish through the real encrypted Powers click; returns the damage the creature took. */
        int strike() {
            // The creature is kept topped up so a low-health execute multiplier never enters.
            // Punish has a 40-tick cooldown and a shared 3-tick global gate; idle until both are
            // clear rather than resetting the ability state, so every strike goes through the same
            // production path the first one did.
            for (int spin = 0; spin < 80 && (Native950OffensiveAbilities.remaining(player) > 0
                    || Native950Abilities.globalBlocked(player)); spin++) step();
            ensureTarget();
            // The prayer window takes the open-interface registration while it is used, and the
            // ability book only admits a click while the Powers book is the open one.
            player.getInterfaceManager().registerNativeOpen(POWERS_FACE, 1448, POWERS_PAGE);
            Native950Abilities.opened(player, 2, 1);
            // The ability book refuses a row with no engaged creature, and a stretch of idle ticks
            // ends the encounter, so it is re-entered here rather than assumed to have survived.
            for (int spin = 0; spin < 5 && combat.offensiveTarget(player) != target; spin++) {
                ensureTarget();
                String refusal = combat.attack(player, target);
                require(refusal == null, "The encounter was refused: " + refusal
                        + " [npcDead=" + target.isDead() + " npcFinished=" + target.hasFinished()
                        + " npcHp=" + target.getHitpoints() + " cantInteract=" + target.isCantInteract()
                        + " locked=" + player.isLocked() + " dead=" + player.isDead()
                        + " active=" + player.isActive() + "]");
                step();
            }
            require(combat.offensiveTarget(player) == target, "The goblin is not the engaged target");
            drain();
            press(POWERS_FACE, POWERS_PAGE, PUNISH_ROW);
            require(Native950OffensiveAbilities.pending(player), "The encrypted Punish click did not queue");
            // The queued row commits on the next due swing, which is not necessarily this tick.
            // The damage is taken from exactly the tick the queue emptied on, so an ordinary swing
            // on an earlier tick cannot be mistaken for the ability's hit.
            int damage = 0;
            for (int spin = 0; spin < 8 && damage == 0; spin++) {
                boolean queued = Native950OffensiveAbilities.pending(player);
                step();
                if (queued && !Native950OffensiveAbilities.pending(player))
                    damage = target.getMaxHitpoints() - target.getHitpoints();
            }
            require(damage > 0, "The encrypted Punish click landed no damage (pending="
                    + Native950OffensiveAbilities.pending(player) + ", cooldown="
                    + Native950OffensiveAbilities.remaining(player) + ")");
            // Idle ticks must not keep swinging: the heal is measured over ticks with no combat.
            combat.stop(player);
            // A strike drains a prayer point or two; keep the pool full so "prayer points left"
            // never becomes the reason a later assertion fails.
            player.getPrayer().setPrayerpoints(990);
            return damage;
        }

        /** One world tick of the fixture: the player's own tick, the combat phases and one frame. */
        void step() {
            ticks++;
            // The creature is topped up before every tick, so a long fixture cannot kill it and a
            // measurement is always taken against a full pool. On the tick an ability fires the
            // creature takes exactly that one hit (the ability replaces the swing), which is what
            // makes "max - hitpoints" the ability's own damage.
            // The creature is topped up before every tick. A goblin's pool is small and this
            // fixture's rolls make an ordinary swing hurt, so without this a long run of ticks
            // would end the encounter; engine death is only hitpoints reaching zero, so restoring
            // the pool before the tick keeps the same creature standing throughout. On the tick an
            // ability fires the creature takes exactly that one hit - the ability replaces the
            // swing - which is what makes "max - hitpoints" the ability's own damage.
            if (target != null && !target.hasFinished() && target.getHitpoints() < target.getMaxHitpoints())
                target.setHitpoints(target.getMaxHitpoints());
            player.resetMasks(); target.resetMasks();
            input.beginTick();
            player.processEntity();
            // The prayer window answers a click by scheduling a world task, so the tick that
            // follows a click has to run them or the prayer never actually toggles.
            WorldTasksManager.processTasks();
            Native950Abilities.tick(player);
            combat.beforeMovement(); combat.afterMovement();
            input.afterMovement();
            encoder.beginFrames(Collections.singletonList(player));
            encoder.encode(new Native950Frames.Frame(player, channel, Collections.singletonList(player),
                    Collections.singletonList(target), npcView, false, 5,
                    player.getX(), player.getY(), player.getPlane()));
            channel.write(Native950Packets.tickEnd());
            drain();
            player.resetMasks();
        }

        /** A tick with no combat input, which is all the heal needs. */
        void tick() { step(); }

        /** A real encrypted IF_BUTTON option 1 on the prayer window's catalogue list. */
        void clickPrayerRow(int row) {
            int hash = (Native950PrayerBook.BOOK_FACE << 16) | Native950PrayerBook.BOOK_SLOTS;
            Native950Actions.InterfaceAction action = (Native950Actions.InterfaceAction) Native950Actions.decode(18,
                    new byte[] {(byte) 0xff, (byte) 0xff, (byte) 0xff,
                            (byte) (hash >> 16), (byte) (hash >> 24), (byte) hash, (byte) (hash >> 8),
                            (byte) (row >> 8), (byte) row});
            require(book.handle(action), "The prayer window did not claim a click on row " + row);
            inputs++;
            step(); step();
        }

        /** A real encrypted backpack option-1 click, exactly as the codex acceptance drives it. */
        void readBackpack(int itemId) {
            int hash = (1473 << 16) | 5, slot = player.getInventory().items.lookupSlot(itemId);
            require(slot >= 0, "The backpack does not hold item " + itemId);
            ByteBuf bytes = Unpooled.buffer(10);
            bytes.writeByte((18 + client.getAsInt()) & 255);
            bytes.writeMedium(itemId);
            bytes.writeByte(hash >>> 16); bytes.writeByte(hash >>> 24);
            bytes.writeByte(hash); bytes.writeByte(hash >>> 8);
            bytes.writeShort(slot);
            channel.writeInbound(bytes); channel.runPendingTasks();
            require(transport.drainActions(input::handle) == 1, "The encrypted click did not reach the router");
            inputs++;
            step(); step();
        }

        /** A real encrypted Powers click; the ability book decodes it exactly as in production. */
        void press(int face, int component, int row) {
            int hash = (face << 16) | component;
            ByteBuf bytes = Unpooled.buffer(10);
            bytes.writeByte((18 + client.getAsInt()) & 255);
            bytes.writeMedium(-1);
            bytes.writeByte(hash >>> 16); bytes.writeByte(hash >>> 24);
            bytes.writeByte(hash); bytes.writeByte(hash >>> 8);
            bytes.writeShort(row);
            channel.writeInbound(bytes); channel.runPendingTasks();
            require(transport.drainActions(input::handle) == 1, "The encrypted Powers click did not reach the router");
            inputs++;
            drain();
        }

        void drain() {
            channel.flush(); channel.runPendingTasks(); Object message;
            while ((message = channel.readOutbound()) != null) try {
                require(message instanceof ByteBuf, "Transport did not encode bytes");
                ByteBuf bytes = (ByteBuf) message;
                while (bytes.isReadable()) {
                    int opcode = (bytes.readUnsignedByte() - server.getAsInt()) & 255;
                    if (opcode >= 128) opcode = ((opcode - 128) << 8) | ((bytes.readUnsignedByte() - server.getAsInt()) & 255);
                    ServerPacket kind = null;
                    for (ServerPacket row : ServerPacket.values()) if (row.opcode() == opcode) { kind = row; break; }
                    require(kind != null, "Unknown encrypted opcode " + opcode);
                    int size = kind.size();
                    if (size == -1) size = bytes.readUnsignedByte(); else if (size == -2) size = bytes.readUnsignedShort();
                    require(size >= 0 && size <= bytes.readableBytes(), "Truncated native frame " + kind);
                    bytes.skipBytes(size);
                }
            } finally { ReferenceCountUtil.release(message); }
            channel.checkException();
            require(transport.terminalFailure() == null, "The transport failed");
        }

        public void close() {
            combat.detach(player); combat.clear();
            if (target != null) World.removeNPC(target);
            encoder.release(player); npcView.close();
            Native950Abilities.close(player); input.close();
            World.removeNative950Player(player); channel.finishAndReleaseAll();
        }
    }

    // ------------------------------------------------------------------ helpers

    private static void check(String what) { checks++; System.out.println("PASS: " + what); }

    private static void require(boolean condition, String why) { if (!condition) throw new AssertionError(why); }

    private Native950EclipsedSoulAcceptance() { }
}
