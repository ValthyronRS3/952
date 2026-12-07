package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cores.CoresManager;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Equipment;
import com.rs.game.player.Player;
import com.rs.game.player.Prayer;
import com.rs.game.player.Skills;
import com.rs.game.tasks.WorldTasksManager;
import com.rs.network.modern.Native950GameTransport;
import com.rs.network.modern.Native950Isaac;
import com.rs.network.protocol.modern950.Native950Packets;
import com.rs.network.protocol.modern950.Native950Protocol.ServerPacket;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import io.netty.channel.embedded.EmbeddedChannel;
import io.netty.util.ReferenceCountUtil;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.TimeUnit;

/**
 * SKILLS11 prayer pass acceptance: the real paired 950 cache (2721), encrypted client input through
 * {@code Native950Interactions}, the ordinary ActionManager, WorldTasksManager and Skills pipeline.
 *
 * <ol>
 * <li>Tiered prayers (RS3 wiki "Prayers" / infobox_prayer): Burst of Strength clicked in the prayer window at
 *     Prayer 12 gives +2% melee damage (the 910 thresholds gave +4%) and drains 10 points a minute (6 s per
 *     point; the 910 thresholds drained 40); Protect from Melee over one minute at two Prayer bonuses drains
 *     exactly what the wiki's interval formula gives.</li>
 * <li>Rapid Restore (wiki): a boosted Attack falls two levels in one restore cycle, a drained Mining recovers
 *     two, drained Prayer only one.</li>
 * <li>Cleansing crystal (wiki): the Corrupted Seren Stone's "Cleanse" option pays 2,100 + 19 x 275 + 2,475 =
 *     9,800 Prayer XP; an interrupted crystal is lost with the rest of its experience; 74 Prayer is refused.</li>
 * <li>Bone necklaces and the Dragon Rider amulet on a real Bury click and through the bonecrusher.</li>
 * <li>Ectoplasmator: a Ghost kill 4.5 XP, an Aberrant spectre 15 XP.</li>
 * </ol>
 */
public final class Native950PrayerSkills11Acceptance {
    private static int frames, ticks, checks;

    public static void main(String[] args) throws Exception {
        require(args.length == 1, "Usage: Native950PrayerSkills11Acceptance <950-flat-cache>");
        System.setProperty(Native950World.SPAWNS_PROPERTY, "false");
        System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY, "false");
        Cache.initFlatReadOnly(Paths.get(args[0]));
        Native950World.getInstance().execute(() -> {
            Native950Prayer.verifyCacheBindings();
            require(Native950PrayerSlots.verify(), "Prayer catalogue refused: " + Native950PrayerSlots.problem());
            try (Fixture f = new Fixture()) {
                tiers(f); protectionDrain(f); rapidRestore(f); cleansing(f); burials(f); bonecrusher(f); ectoplasmator(f);
            }
            return null;
        }).get(600, TimeUnit.SECONDS);
        require(CoresManager.getNative950Scheduler().failed() == 0, "Scheduler failed");
        System.out.println("PASS: " + checks + " SKILLS11 prayer checks, " + ticks + " ticks, " + frames
                + " decoded encrypted 950 frames.");
    }

    private static void check(String what) { checks++; System.out.println("PASS: " + what); }

    // ------------------------------------------------------------------ tiers and drain

    private static void tiers(Fixture f) {
        f.clear(); f.level(Skills.PRAYER, 12);
        Prayer prayer = f.player.getPrayer();
        prayer.closeAllPrayers(); prayer.setPrayerpoints(120);
        f.row(1); // catalogue row 1 = Burst of Strength (engine 1)
        require(prayer.usingPrayer(0, 1), "Row 1 did not activate Burst of Strength");
        long after = System.currentTimeMillis();
        double multiplier = Native950CombatPrayer.damageMultiplier(f.player, Native950CombatStyles.MELEE);
        require(Math.abs(multiplier - 1.02) < 1e-9, "Burst of Strength at Prayer 12 must be +2% (wiki), was " + multiplier);
        check("Burst of Strength at Prayer 12 gives +2% melee damage (Superhuman Strength needs 13)");
        prayer.processPrayerDrain(after + 60000);
        require(prayer.getPrayerpoints() == 110, "Burst of Strength must drain 10 points a minute (wiki), left "
                + prayer.getPrayerpoints() + " of 120");
        check("Burst of Strength drains 10 prayer points over one minute (6 s a point)");
        prayer.closeAllPrayers();

        f.level(Skills.PRAYER, 13); prayer.setPrayerpoints(130);
        f.row(1);
        require(Math.abs(Native950CombatPrayer.damageMultiplier(f.player, Native950CombatStyles.MELEE) - 1.04) < 1e-9,
                "Superhuman Strength at 13 must be +4%");
        after = System.currentTimeMillis();
        prayer.processPrayerDrain(after + 60000);
        require(prayer.getPrayerpoints() == 90, "Superhuman Strength must drain 40 a minute, left " + prayer.getPrayerpoints());
        check("Superhuman Strength at Prayer 13: +4% and 40 points a minute (1.5 s a point)");
        prayer.closeAllPrayers();

        f.level(Skills.PRAYER, 27); prayer.setPrayerpoints(270);
        f.row(5); // Charge row -> Super Charge at 27
        require(prayer.usingPrayer(0, 5), "Row 5 did not activate Charge");
        after = System.currentTimeMillis();
        prayer.processPrayerDrain(after + 60000);
        require(prayer.getPrayerpoints() == 220, "Super Charge must drain 50 a minute (wiki 1.2 s), left " + prayer.getPrayerpoints());
        check("Super Charge at Prayer 27 drains 50 points a minute (1.2 s a point)");
        prayer.closeAllPrayers();
    }

    /** Prayer points#Prayer drain: interval = 0.4 s x 100 / (100 - bonus), measured over one minute at two bonuses. */
    private static void protectionDrain(Fixture f) {
        f.clear(); f.level(Skills.PRAYER, 99);
        Prayer prayer = f.player.getPrayer();
        for (int pass = 0; pass < 2; pass++) {
            if (pass == 1) f.player.getEquipment().getItems().set(Equipment.SLOT_AMULET, new Item(Native950PrayerEquipment.DEMON_HORN_NECKLACE));
            int bonus = Native950CombatPrayer.equipmentBonus(f.player);
            require(pass == 0 ? bonus == 0 : bonus > 0, "Unexpected prayer bonus " + bonus + " on pass " + pass);
            prayer.closeAllPrayers(); prayer.setPrayerpoints(990);
            f.row(15); // Protect from Melee
            require(prayer.usingPrayer(0, 13), "Row 15 did not activate Protect from Melee");
            long after = System.currentTimeMillis();
            prayer.processPrayerDrain(after + 60000);
            int interval = (int) Math.min(6000, 400.0 * 100 / (100 - bonus));
            int expected = 1 + (60000 - interval) / interval;
            require(990 - prayer.getPrayerpoints() == expected, "Protect from Melee at bonus " + bonus + " drained "
                    + (990 - prayer.getPrayerpoints()) + ", the wiki formula gives " + expected);
            check("Protect from Melee at Prayer bonus " + bonus + " drains " + expected + " points a minute (interval " + interval + " ms)");
        }
        prayer.closeAllPrayers();
        f.player.getEquipment().getItems().set(Equipment.SLOT_AMULET, null);
    }

    // ------------------------------------------------------------------ Rapid Restore

    private static void rapidRestore(Fixture f) {
        f.clear(); f.level(Skills.PRAYER, 99);
        f.level(Skills.ATTACK, 50); f.level(Skills.MINING, 50);
        Prayer prayer = f.player.getPrayer();
        prayer.closeAllPrayers(); prayer.setPrayerpoints(990);
        f.row(9); // Rapid Restore
        require(prayer.usingPrayer(0, 7), "Row 9 did not activate Rapid Restore");
        f.player.getSkills().set(Skills.ATTACK, 55);
        f.player.getSkills().set(Skills.MINING, 45);
        f.player.getSkills().set(Skills.PRAYER, 90);
        World.queueRestoreSkillsTask();
        for (int i = 0; i < 4; i++) { WorldTasksManager.processTasks(); ticks++; }
        int attack = f.player.getSkills().getLevel(Skills.ATTACK), mining = f.player.getSkills().getLevel(Skills.MINING),
                prayerLevel = f.player.getSkills().getLevel(Skills.PRAYER);
        require(attack == 53, "Boosted Attack must fall 2 under Rapid Restore (wiki), is " + attack);
        require(mining == 47, "Drained Mining must recover 2 under Rapid Restore, is " + mining);
        require(prayerLevel == 91, "Rapid Restore does not affect Prayer (wiki), Prayer is " + prayerLevel);
        check("Rapid Restore: boosted Attack 55 -> 53, drained Mining 45 -> 47, drained Prayer 90 -> 91 in one cycle");
        prayer.closeAllPrayers();
        f.level(Skills.ATTACK, 50); f.level(Skills.MINING, 50); f.level(Skills.PRAYER, 99);
    }

    // ------------------------------------------------------------------ cleansing crystals

    private static void cleansing(Fixture f) {
        f.clear();
        WorldObject stone = f.station(Native950PrayerCleansing.STONE);
        require("Corrupted Seren Stone".equals(stone.getDefinitions().name), "Object 94048 is not the Corrupted Seren Stone");
        f.level(Skills.PRAYER, 74);
        f.give(Native950PrayerCleansing.CRYSTAL, 3);
        double before = f.xp(Skills.PRAYER);
        f.object(stone, 1); f.run(6);
        require(f.xp(Skills.PRAYER) == before && f.amount(Native950PrayerCleansing.CRYSTAL) == 3, "74 Prayer must be refused");
        check("Cleanse refused at 74 Prayer (needs 75)");

        f.level(Skills.PRAYER, 75); f.player.unlock();
        before = f.xp(Skills.PRAYER);
        f.object(stone, 1);
        int started = -1;
        for (int t = 0; t < 12 && started < 0; t++) { f.run(1); if (f.xp(Skills.PRAYER) > before) started = t; }
        require(started >= 0, "Cleanse did not start");
        require(Math.abs(f.xp(Skills.PRAYER) - before - 2100) < 1e-6, "The first phase must be 2,100 XP, was " + (f.xp(Skills.PRAYER) - before));
        require(f.amount(Native950PrayerCleansing.CRYSTAL) == 2, "The crystal was not consumed at the start");
        f.run(4);
        require(Math.abs(f.xp(Skills.PRAYER) - before - 2100) < 1e-6, "A chunk arrived before 3 seconds");
        f.run(1);
        require(Math.abs(f.xp(Skills.PRAYER) - before - 2375) < 1e-6, "The first 275 chunk must land 5 ticks after the start");
        for (int t = 0; t < 200 && f.player.getActionManager().getAction() != null; t++) f.run(1);
        double gained = f.xp(Skills.PRAYER) - before;
        require(Math.abs(gained - 9800) < 1e-6, "A full crystal must give 9,800 XP (wiki), gave " + gained);
        check("A full cleansing crystal gives 2,100 + 19 x 275 + 2,475 = 9,800 Prayer XP");

        before = f.xp(Skills.PRAYER);
        f.object(stone, 1);
        for (int t = 0; t < 12 && f.xp(Skills.PRAYER) == before; t++) f.run(1);
        f.run(16); // two chunks (ticks 5 and 15)
        f.clear(); // another action: the crystal vanishes with the rest of its experience
        f.run(30);
        gained = f.xp(Skills.PRAYER) - before;
        require(Math.abs(gained - (2100 + 2 * 275)) < 1e-6, "An interrupted crystal must keep only what it paid, gave " + gained);
        require(f.amount(Native950PrayerCleansing.CRYSTAL) == 0, "The interrupted crystal must be gone");
        check("An interrupted crystal is consumed and pays nothing further (2,650 XP after two chunks)");
    }

    // ------------------------------------------------------------------ burials

    private static void burials(Fixture f) {
        f.clear(); f.level(Skills.PRAYER, 99);
        Prayer prayer = f.player.getPrayer();
        f.player.getEquipment().getItems().set(Equipment.SLOT_AMULET, new Item(Native950PrayerEquipment.DEMON_HORN_NECKLACE));
        prayer.setPrayerpoints(0);
        f.give(536, 1); f.run(2);
        double before = f.xp(Skills.PRAYER);
        f.button(536, 1); f.run(3);
        require(f.amount(536) == 0, "Bury did not consume the dragon bones");
        require(Math.abs(f.xp(Skills.PRAYER) - before - 72) < 1e-6, "Dragon bones bury 72 XP");
        require(prayer.getPrayerpoints() == 150, "Demon horn necklace + dragon bones must restore 150 points, has " + prayer.getPrayerpoints());
        check("Burying dragon bones with a demon horn necklace restores 150 prayer points");

        f.clear(); prayer.setPrayerpoints(0);
        f.give(Native950PrayerEquipment.HOLY_WRENCH, 1); f.give(532, 1); f.run(2);
        f.button(532, 1); f.run(3);
        require(prayer.getPrayerpoints() == 110, "Big bones + demon horn + holy wrench must restore 110, has " + prayer.getPrayerpoints());
        check("Big bones with the demon horn necklace and a holy wrench restore 100 + 10% = 110 points");

        f.clear(); prayer.setPrayerpoints(0);
        f.player.getEquipment().getItems().set(Equipment.SLOT_AMULET, new Item(Native950PrayerEquipment.DRAGON_RIDER_AMULET));
        Native950PrayerState.addPowder(f.player, Native950Prayer.POWDER_DURATION_MILLIS);
        f.give(536, 1); f.give(526, 1); f.run(2);
        before = f.xp(Skills.PRAYER);
        f.button(536, 1); f.run(3); f.player.unlock();
        require(Math.abs(f.xp(Skills.PRAYER) - before - 144) < 1e-6, "Dragon Rider amulet doubles dragon bones (144), and takes priority over"
                + " powder of burials; gave " + (f.xp(Skills.PRAYER) - before));
        before = f.xp(Skills.PRAYER);
        f.button(526, 1); f.run(3);
        require(Math.abs(f.xp(Skills.PRAYER) - before - 4.5 * 3.5) < 1e-6, "Ordinary bones keep the powder's 350%");
        require(prayer.getPrayerpoints() == 0, "The Dragon Rider amulet restores no prayer");
        check("Dragon Rider amulet: dragon bones 144 XP (2x, over powder of burials), ordinary bones 15.75 with powder");
        f.player.getEquipment().getItems().set(Equipment.SLOT_AMULET, null);
        Native950PrayerState.restore(f.player, new int[Native950PrayerState.FIELDS]);
    }

    private static void bonecrusher(Fixture f) {
        f.clear(); f.level(Skills.PRAYER, 99);
        Prayer prayer = f.player.getPrayer(); prayer.setPrayerpoints(0);
        f.give(Native950DropCleaners.BONECRUSHER, 1);
        Native950DropCleaners.selectAll(f.player, Native950DropCleaners.Kind.BONE, true);
        f.player.getEquipment().getItems().set(Equipment.SLOT_AMULET, new Item(Native950PrayerEquipment.SPLIT_DRAGONTOOTH_NECKLACE));
        double before = f.xp(Skills.PRAYER);
        require(Native950DropCleaners.consume(f.player, new Item(536, 1)), "The bonecrusher refused dragon bones");
        require(Math.abs(f.xp(Skills.PRAYER) - before - 72) < 1e-6, "Bonecrusher dragon bones 72 XP");
        require(prayer.getPrayerpoints() == 100, "Split dragontooth + bonecrusher must restore 100, has " + prayer.getPrayerpoints());
        f.player.getEquipment().getItems().set(Equipment.SLOT_AMULET, new Item(Native950PrayerEquipment.DRAGON_RIDER_AMULET));
        before = f.xp(Skills.PRAYER);
        require(Native950DropCleaners.consume(f.player, new Item(35010, 1)), "The bonecrusher refused reinforced dragon bones");
        require(Math.abs(f.xp(Skills.PRAYER) - before - 380) < 1e-6, "Dragon Rider + bonecrusher reinforced dragon bones 2 x 190");
        check("Bonecrusher: split dragontooth restores 100 per dragon bone; Dragon Rider doubles crushed reinforced dragon bones (380)");
        f.player.getEquipment().getItems().set(Equipment.SLOT_AMULET, null);
    }

    private static void ectoplasmator(Fixture f) {
        f.clear(); f.level(Skills.PRAYER, 99);
        WorldTile tile = new WorldTile(3236, 3295, 0);
        NPC ghost = NPC.createNative950Diagnostic(103, tile), spectre = NPC.createNative950Diagnostic(1604, tile);
        try {
            require("Ghost".equals(ghost.getName()) && "Aberrant spectre".equals(spectre.getName()),
                    "Fixture NPC names changed");
            double before = f.xp(Skills.PRAYER);
            Native950Loot.createDeathDrops(ghost, f.player);
            require(f.xp(Skills.PRAYER) == before, "No ectoplasmator, no experience");
            f.give(Native950PrayerEquipment.ECTOPLASMATOR, 1);
            before = f.xp(Skills.PRAYER);
            Native950Loot.createDeathDrops(ghost, f.player);
            require(Math.abs(f.xp(Skills.PRAYER) - before - 4.5) < 1e-6, "Ghost + ectoplasmator must be 4.5 XP");
            before = f.xp(Skills.PRAYER);
            Native950Loot.createDeathDrops(spectre, f.player);
            require(Math.abs(f.xp(Skills.PRAYER) - before - 15) < 1e-6, "Aberrant spectre + ectoplasmator must be 15 XP");
            check("Ectoplasmator: Ghost 4.5 XP, Aberrant spectre 15 XP");
        } finally { ghost.finish(); spectre.finish(); }
    }

    // ------------------------------------------------------------------ fixture (from Native950PrayerFourthPassAcceptance)

    private static final class Fixture implements AutoCloseable {
        final int[] incoming = {9, 5, 0, 7}, outgoing = {59, 55, 50, 57};
        final Native950Isaac clientCipher = new Native950Isaac(incoming), cipher = new Native950Isaac(outgoing);
        final Native950GameTransport transport =
                new Native950GameTransport(new Native950Isaac(incoming), new Native950Isaac(outgoing), Thread.currentThread());
        final EmbeddedChannel channel = new EmbeddedChannel(transport);
        final List<WorldObject> stations = new ArrayList<>();
        final Player player;
        final Native950Interactions input;

        Fixture() {
            player = Player.createNative950("prayer-skills11", new WorldTile(3217, 3258, 0), channel);
            player.setActive(true); player.setRunning(true); Native950World.installVarpSink(player);
            World.addNative950Player(player, 1); World.updateEntityRegion(player);
            player.loadMapRegions(); player.setClientHasLoadedMapRegion();
            Native950ItemCatalog catalog =
                    new Native950ItemCatalog(Collections.<Native950ItemCatalog.Entry>emptyList()).withLegacyDrops();
            Native950Content.BankUi bank = new Native950Content.BankUi(517, 201, 15, 317, 39, new int[11], new int[11],
                    Collections.emptyList(), Collections.emptyList());
            input = new Native950Interactions(player, channel, new Native950Content(catalog, bank), null, null);
            for (int slot = 0; slot < 28; slot++) player.getInventory().items.set(slot, null);
            input.bootstrap(); drain();
        }

        void clear() {
            input.walking(); player.resetWalkSteps(); player.resetMasks();
            player.getActionManager().forceStop();
            for (int i = 0; i < 28; i++) player.getInventory().items.set(i, null);
            run(2);
            player.unlock();
        }

        WorldObject station(int id) {
            for (int y = 3255; y < 3295; y++) for (int x = 3205; x < 3250; x++) {
                WorldObject o = new WorldObject(id, 10, 0, x, y, 0);
                boolean clear = true;
                for (int dx = -1; dx <= o.getDefinitions().sizeX; dx++)
                    for (int dy = -1; dy <= o.getDefinitions().sizeY; dy++)
                        if (!World.isFloorFree(0, x + dx, y + dy, 1)) clear = false;
                if (!clear) continue;
                World.spawnObject(o); stations.add(o);
                for (int dx = -1; dx <= o.getDefinitions().sizeX; dx++)
                    for (int dy = -1; dy <= o.getDefinitions().sizeY; dy++) {
                        if (!World.isFloorFree(0, x + dx, y + dy, 1)) continue;
                        player.setLocation(new WorldTile(x + dx, y + dy, 0));
                        World.updateEntityRegion(player); player.resetMasks();
                        if (Native950Mining.current(o) && Native950Mining.inReach(player, o)) { run(2); return o; }
                    }
            }
            throw new AssertionError("Cannot place station " + id);
        }

        void object(WorldObject o, int option) {
            int[] opcodes = {34, 48, 24, 41, 73};
            ByteBuf b = Unpooled.buffer(10);
            b.writeByte((opcodes[option - 1] + clientCipher.getAsInt()) & 255);
            b.writeByte(o.getY() + 128); b.writeByte(o.getY() >>> 8); b.writeInt(o.getId());
            b.writeByte(o.getX() >>> 8); b.writeByte(o.getX() + 128); b.writeByte(0);
            send(b);
        }

        void button(int id, int option) {
            int hash = (1473 << 16) | 5, slot = slot(id);
            int[] opcodes = {18, 122, 89, 100, 81};
            ByteBuf b = Unpooled.buffer(10);
            b.writeByte((opcodes[option - 1] + clientCipher.getAsInt()) & 255);
            b.writeMedium(id);
            b.writeByte(hash >>> 16); b.writeByte(hash >>> 24); b.writeByte(hash); b.writeByte(hash >>> 8);
            b.writeShort(slot);
            send(b);
        }

        /** A prayer-window row click (interface 1458 component 40, option 1), encrypted, then the ticks that apply it. */
        void row(int row) {
            int hash = (Native950PrayerBook.BOOK_FACE << 16) | Native950PrayerBook.BOOK_SLOTS;
            ByteBuf b = Unpooled.buffer(10);
            b.writeByte((18 + clientCipher.getAsInt()) & 255);
            b.writeMedium(-1);
            b.writeByte(hash >>> 16); b.writeByte(hash >>> 24); b.writeByte(hash); b.writeByte(hash >>> 8);
            b.writeShort(row);
            send(b);
            run(3);
        }

        void give(int id, int amount) {
            require(Native950Skilling.giveItem(player, id, amount), "Fixture cannot give actual950 item " + id);
        }
        void level(int skill, int level) {
            player.getSkills().setXpWithoutRefresh(skill, Skills.getXPForLevel(skill, level));
            player.getSkills().setLevelWithoutRefresh(skill, level);
        }
        double xp(int skill) { return player.getSkills().getXp(skill); }
        int amount(int id) { return player.getInventory().items.getNumberOf(id); }
        int slot(int id) {
            int slot = player.getInventory().items.lookupSlot(id);
            require(slot >= 0, "Missing inventory endpoint " + id);
            return slot;
        }
        void run(int count) {
            for (int i = 0; i < count; i++) {
                ticks++;
                input.beginTick(); player.processEntity(); WorldTasksManager.processTasks(); player.processEntityUpdate(); input.afterMovement();
                channel.write(Native950Packets.tickEnd()); drain(); player.resetMasks();
            }
        }
        void send(ByteBuf bytes) {
            channel.writeInbound(bytes); channel.runPendingTasks();
            require(transport.drainActions(input::handle) == 1, "Encrypted click failed to reach the router");
        }
        void drain() {
            channel.flush(); channel.runPendingTasks();
            Object message;
            while ((message = channel.readOutbound()) != null) try {
                require(message instanceof ByteBuf, "Transport emitted nonbytes");
                ByteBuf bytes = (ByteBuf) message;
                while (bytes.isReadable()) {
                    int opcode = (bytes.readUnsignedByte() - cipher.getAsInt()) & 255;
                    if (opcode >= 128) opcode = ((opcode - 128) << 8) | ((bytes.readUnsignedByte() - cipher.getAsInt()) & 255);
                    ServerPacket kind = null;
                    for (ServerPacket row : ServerPacket.values()) if (row.opcode() == opcode) { kind = row; break; }
                    require(kind != null, "Unrecognized950 opcode " + opcode);
                    int length = kind.size();
                    if (length == -1) length = bytes.readUnsignedByte();
                    else if (length == -2) length = bytes.readUnsignedShort();
                    require(length >= 0 && length <= bytes.readableBytes(), "Bad950 frame length " + kind);
                    bytes.skipBytes(length); frames++;
                }
            } finally { ReferenceCountUtil.release(message); }
            channel.checkException();
            require(channel.isActive() && transport.terminalFailure() == null, "Transport failed: " + transport.terminalFailure());
        }
        public void close() {
            input.close();
            for (WorldObject o : stations) World.removeObject(o);
            World.removeNative950Player(player);
            channel.finishAndReleaseAll();
        }
    }

    private static void require(boolean value, String message) { if (!value) throw new AssertionError(message); }
}
