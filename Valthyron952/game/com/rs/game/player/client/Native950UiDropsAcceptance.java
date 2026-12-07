package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cores.CoresManager;
import com.rs.game.World;
import com.rs.game.WorldTile;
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
 * Round 4, stream uidrops: the writes the live session of 21 September 2026 silently dropped.
 *
 * <p>Every check here drives a route that produced a {@code Dropped } line in that log and asserts
 * the frame now leaves the transport <b>encrypted</b>, decoded back out of the wire bytes - and that
 * the ids this pass could NOT prove are still refused, because a wrong id on screen is worse than a
 * blank one.
 *
 * <p><b>RED before the fix.</b> Every assertion in {@link #prayerPanel}, {@link #equipmentPanel} and
 * {@link #presetWarning} fails on the pre-round table: those ids resolve to -1, so
 * {@code Native950PacketDispatcher.real} turns each write into a counted drop and no frame is
 * emitted at all. {@link #stillRefused} fails the other way if a later pass declares one of the
 * recorded refusals without recording why.
 *
 * <p><b>Round 2</b> flips two assertions this file used to carry the other way round, so each is RED
 * against its own previous statement: the native login bootstrap and a native Wear now publish all
 * fifteen Equipment Stats varps (round 1 asserted that neither did, which is why the player opened
 * the screen and read zeros), and {@link #managementShell} adds the Management Windows shell -
 * interface 1448 resolves, a write to 1448:1 reaches the wire, and the 910 menu state machine that
 * produced the capture's only 1448 write no longer touches it on a native session.
 *
 * <p><b>What this does NOT prove.</b> That the client DRAWS the prayer panel, the Equipment Stats
 * screen or the message box. It proves the bytes leave with the ids the 950 cache's own scripts read
 * (see reports/r4-uidrops-2026-09-21.md for the per-id evidence). The live steps that would confirm
 * the drawing are listed in that report.
 */
public final class Native950UiDropsAcceptance {

    private static int checks, frames;

    /** Ids this round proved and bound. */
    static final int[] PRAYER_VARPS = {1029, 1030, 1031, 1032, 1033, 1034, 1035, 11306, 11307};
    static final int PRAYER_DRAIN_VARBIT = 38915;
    static final int[] EQUIPMENT_VARPS = {715, 3561, 717, 716, 3562, 718, 1037, 1038, 1039,
            711, 3563, 3596, 712, 713, 714};
    static final int MESSAGE_SCRIPT = 1211, BUFF_BAR_SCRIPT = 10624;
    /** The Management Windows shell and the components the two owners address. */
    static final int SHELL = 1448, SHELL_CHROME = 1;
    static final int[] SHELL_WINDOWS = {3, 5, 7, 9, 11}, SHELL_ATTACHES = {4, 6, 8, 10, 12};
    /** Ids this round deliberately left refused; each reason is in the drop table. */
    static final int[] REFUSED_SCRIPTS = {150, 1364, 8862, 6992, 7808, 8178};
    static final int[] REFUSED_VARCS = {2360, 779, 2911, 5886, 5906};
    // r6 systemsui: varp 10348 (Het's Oasis masonry, varbits 50890-50893) is now declared and pinned - the
    // live capture of 22 Sep 2026 proved its loc-transform role (D10); Native950SystemsUiAcceptance covers it.
    static final int[] REFUSED_VARPS = {895};

    public static void main(String[] args) throws Exception {
        require(args.length == 1, "Usage: Native950UiDropsAcceptance <950-flat-cache-directory>");
        System.setProperty(Native950World.SPAWNS_PROPERTY, "false");
        System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY, "false");
        Cache.initFlatReadOnly(Paths.get(args[0]));
        Native950World world = Native950World.getInstance();
        world.execute(new java.util.concurrent.Callable<Void>() {
            @Override public Void call() {
                require(World.getPlayers().isEmpty(), "Fresh isolated JVM required");
                try (Fixture f = new Fixture()) {
                    // The allow-list resolver is installed by Native950ActionRouter's constructor,
                    // so the table can only be inspected once a session exists.
                    table();
                    presetWarning(f);
                    prayerPanel(f);
                    equipmentPanel(f);
                    managementShell(f);
                    stillRefused(f);
                }
                return null;
            }
        }).get(180, TimeUnit.SECONDS);
        require(CoresManager.getNative950Scheduler().failed() == 0, "Scheduler recorded a failure");
        System.out.println("PASS: " + checks + " uidrops checks, " + frames + " parsed encrypted 950 frames."
                + " The prayer stat-change panel (varps 1029-1035 plus the 950-only Necromancy pair"
                + " 11306/11307 and the drain varbit 38915), the fifteen Equipment Stats varps, the"
                + " centred message box (script 1211) and the buff-bar toggle (script 10624) now reach"
                + " the wire; round 2 adds the Management Windows shell (interface 1448 and its five"
                + " mini-window columns) and makes the Equipment Stats readout follow a native login"
                + " and every native equipment change; every id this round could not prove is still"
                + " refused.");
        System.out.println("LIMIT: this proves the FRAMES, not the drawing. Nothing here opens the"
                + " client. The live steps that would confirm each readout are in"
                + " reports/r4-uidrops-2026-09-21.md.");
    }

    // ----------------------------------------------------------------- the binding table itself

    private static void table() {
        Native950IdMap.Resolver r = Native950IdMap.current();
        for (int varp : PRAYER_VARPS)
            require(r.varp(varp) == varp, "prayer panel varp " + varp + " does not resolve");
        for (int varp : EQUIPMENT_VARPS)
            require(r.varp(varp) == varp, "equipment stats varp " + varp + " does not resolve");
        require(r.varbit(PRAYER_DRAIN_VARBIT) == PRAYER_DRAIN_VARBIT, "the prayer drain varbit does not resolve");
        require(r.script(MESSAGE_SCRIPT) == MESSAGE_SCRIPT, "the message-box script does not resolve");
        require(r.script(BUFF_BAR_SCRIPT) == BUFF_BAR_SCRIPT, "the buff-bar toggle script does not resolve");
        check("the table resolves all 25 ids this round derived from the 950 cache");

        for (int script : REFUSED_SCRIPTS)
            require(r.script(script) == -1, "script " + script + " is bound but this round did not prove it");
        for (int varc : REFUSED_VARCS)
            require(r.varc(varc) == -1, "varc " + varc + " is bound but this round did not prove it");
        for (int varp : REFUSED_VARPS)
            require(r.varp(varp) == -1, "varp " + varp + " is bound but this round did not prove it");
        require(r.interfaceId(620) == -1, "interface 620 is a 950 cutscene-skip overlay; it must stay refused");
        check("every id this round left unproven is still refused, with its reason in the drop table");

        // Round 2: the Management Windows shell. RED before this round - 1448 was the last
        // undeclared id in the capture, so interfaceId(1448) returned -1 and every write to it,
        // including the "Dropped sendHideIComponent(1448, 1, false)" line, was refused.
        require(r.interfaceId(SHELL) == SHELL, "the Management Windows shell 1448 does not resolve");
        require(r.componentId(SHELL, SHELL_CHROME) == SHELL_CHROME, "1448:1 does not resolve");
        for (int window : SHELL_WINDOWS)
            require(r.componentId(SHELL, window) == window, "mini-window column 1448:" + window + " does not resolve");
        for (int attach : SHELL_ATTACHES)
            require(r.componentId(SHELL, attach) == attach, "window attach point 1448:" + attach + " does not resolve");
        require(r.componentId(SHELL, 2) == -1, "1448:2 is not declared and must not resolve");
        require(r.componentId(SHELL, 13) == -1, "1448:13 is not declared and must not resolve");
        check("interface 1448 and its five mini-window columns 3/5/7/9/11 with attach points"
                + " 4/6/8/10/12 resolve; an undeclared component of the same interface does not");
    }

    // ----------------------------------------------------------------- the live defects

    /**
     * The exact line the live log dropped: the player pressed the action bar's prayer button
     * (1430:18 op 1) with no preset and was told nothing on screen. Driven as encrypted client
     * bytes through the transport and the router.
     */
    private static void presetWarning(Fixture f) {
        f.player.getSkills().setXp(Skills.PRAYER, Skills.getXPForLevel(Skills.PRAYER, 99));
        f.player.getSkills().set(Skills.PRAYER, 99);
        f.player.getPrayer().setPrayerpoints(990);
        require(f.player.getPrayer().getPrayerPresets().isEmpty(), "The probe character already has a preset");

        f.clearFrames();
        f.button(1430, 18, -1, 1);
        f.run(3);
        require(f.scripts.contains(MESSAGE_SCRIPT),
                "The quick-prayer preset warning did not reach the wire as script " + MESSAGE_SCRIPT
                        + "; scripts seen " + f.scripts);
        check("1430:18 op 1 with no preset emits the centred message box (script 1211), the exact"
                + " write the live session dropped");
    }

    /**
     * A real prayer-window row click lights the stat-change panel client script 5808 draws, and
     * turning it off publishes the drain varbit the same script prints as "Prayer Drain".
     */
    private static void prayerPanel(Fixture f) {
        Prayer prayer = f.player.getPrayer();
        f.clearFrames();
        f.button(Native950PrayerBook.BOOK_FACE, 40, 0, 1);     // row 0 = Thick Skin, engine prayer 0
        f.run(3);
        require(prayer.usingPrayer(0, 0), "The encrypted row-0 click did not activate Thick Skin");
        for (int varp : PRAYER_VARPS)
            require(f.varpSeen(varp), "prayer panel varp " + varp + " never reached the wire: " + f.details);
        require(f.varpValue(1035) > 0, "Thick Skin did not publish a Defence boost into varp 1035: " + f.details);
        require(f.scripts.contains(BUFF_BAR_SCRIPT),
                "The prayer's buff-bar entry did not reach the wire as script " + BUFF_BAR_SCRIPT
                        + "; scripts seen " + f.scripts);
        check("a prayer-window row click publishes all seven 910-era stat rows, both 950 Necromancy"
                + " rows and the buff-bar entry");

        f.clearFrames();
        f.button(Native950PrayerBook.BOOK_FACE, 40, 0, 1);
        f.run(3);
        require(!prayer.usingPrayer(0, 0), "The second row-0 click did not deactivate Thick Skin");
        require(f.varbitValue(PRAYER_DRAIN_VARBIT) == 0,
                "Turning the last prayer off did not clear the drain varbit: " + f.details);
        require(f.varpValue(1035) == 0, "The Defence row did not return to zero: " + f.details);
        check("turning the last prayer off clears the Defence row and the Prayer Drain varbit");
    }

    /** A native login and a real Wear, each publishing the fifteen Equipment Stats varps. */
    private static void equipmentPanel(Fixture f) {
        // ROUND 2, and the RED-before-fix check for it: round 1 asserted the OPPOSITE of this, that a
        // native login published none of the fifteen, because the legacy block that would
        // (LoginManager -> Equipment.init() -> refresh(null) -> refreshBonuses()) is not on the
        // native path. The capture agreed - the fifteen Dropped lines appear once, mid-session, at
        // line 808 of temp/top50/live-session-2026-09-21.log, and never in the login block at lines
        // 247-251 - so the player opened Equipment Stats and read zeros. Native950Interactions
        // .bootstrap now calls Native950EquipmentStats.publish, so they leave at login.
        for (int varp : EQUIPMENT_VARPS) {
            boolean seen = false;
            for (String row : f.loginDetails) if (row.startsWith("VARP " + varp + " ")) seen = true;
            require(seen, "The native login bootstrap did not publish equipment stats varp " + varp
                    + ": " + f.loginDetails);
        }
        check("a native LOGIN now publishes all fifteen Equipment Stats varps: the screen no longer"
                + " reads zero until some legacy path happens to recompute bonuses");

        // Bronze platebody: dumps/items.txt names 1117 "Bronze platebody" and its noted form 1118
        // records base=1117, so 1117 is the live 950 id (1127's noted form points at 45543 instead,
        // which is why the 910 "Rune platebody" id has no wear option on this cache).
        f.player.getSkills().setXp(Skills.DEFENCE, Skills.getXPForLevel(Skills.DEFENCE, 99));
        f.player.getSkills().set(Skills.DEFENCE, 99);
        f.give(1117, 1);
        // Two ticks: the first publishes the new backpack and marks the slot changed, the second
        // clears the router's same-tick changed-slot gate so a click on it is not a stale claim.
        f.run(2);
        f.clearFrames();
        // Which backpack operation is "Wear" comes from the item's own 950 option list, not from a
        // guess: Native950InventoryMenu.equipmentCacheOption answers 0 for every other operation.
        int wear = 0;
        for (int option = 1; option <= 5 && wear == 0; option++)
            if (Native950InventoryMenu.equipmentCacheOption(f.player, 1117, option) > 0) wear = option;
        require(wear > 0, "No backpack operation of the bronze platebody equips it on this cache");
        f.button(1473, 5, f.slot(1117), wear, 1117);
        f.run(3);
        require(f.player.getEquipment().getItem(Equipment.SLOT_CHEST) != null
                        && f.player.getEquipment().getItem(Equipment.SLOT_CHEST).getId() == 1117,
                "The encrypted Wear did not equip the platebody");

        // ROUND 2, and the second RED-before-fix check: round 1 asserted the OPPOSITE, that a native
        // gear swap published NONE of the fifteen, because Native950EquipmentActions.commit
        // deliberately skips the 910 recompute ("Native combat owns its own loadout"). The swap now
        // goes through Native950Interactions.observeEquipment -> Native950EquipmentStats.publish,
        // which borrows the engine's computation for the display and puts the table back.
        for (int varp : EQUIPMENT_VARPS)
            require(f.varpSeen(varp), "The native Wear did not publish equipment stats varp " + varp
                    + ": " + f.details);
        require(f.varpValue(711) > 0, "Worn armour stayed zero with a platebody equipped: " + f.details);
        check("a native Wear now publishes all fifteen varps scripts 8461/8463/8465 read for"
                + " interface 1463, and the armour figure is non-zero");

        // The native loadout keeps its own ownership. publish() borrows the engine's bonus
        // computation only for the display and puts the table back, so nothing downstream that reads
        // CombatDefinitions.bonuses behaves differently than it did before this round. The table is
        // all zeros for a native player because no native path ever fills it; the platebody the
        // Wear above equipped would have put a non-zero WORN_ARMOUR and LIFE_B in it, and the varp
        // 711 assertion above proves the recompute really ran.
        // (Equipment.refreshConfigs setting equipmentHpIncrease from the legacy LIFE_B, and so
        // clobbering Native950MeleeGear's life bonus on a native session, is a PRE-EXISTING defect
        // this round does not touch: it bites identically with the table left at zero, which is why
        // Native950LifeSigns re-calls refreshLifeBonus after every legacy refresh. Recorded in
        // reports/r4-uidrops-2026-09-21.md, not fixed here.)
        int[] bonuses = f.player.getCombatDefinitions().getBonuses();
        int nativeLife = f.player.getEquipment().getEquipmentHpIncrease();
        require(nativeLife > 0, "the fixture's platebody carries no native life bonus, so this check"
                + " cannot tell a restored table from an adopted one");
        for (int i = 0; i < bonuses.length; i++)
            require(bonuses[i] == 0, "publish() left the 910 bonus table populated at index " + i
                    + " = " + bonuses[i] + "; the native loadout no longer owns its own bonuses");
        Native950EquipmentStats.publish(f.player);
        f.run(1);
        require(f.player.getEquipment().getEquipmentHpIncrease() == nativeLife,
                "publishing the readout changed the native life bonus: " + nativeLife + " -> "
                        + f.player.getEquipment().getEquipmentHpIncrease());
        check("publishing the readout leaves the 910 bonus table at zero and the native life bonus"
                + " untouched: Native950MeleeGear still owns the loadout");

        // The recompute used to trail 23 refused writes: varc 779, script 6992 and the 21 rune-count
        // varcs 5886-5906, which the client's own script 12915 writes. All three are guarded off the
        // native path now, so a recompute drops nothing at all.
        Native950PacketDispatcher dispatcher = (Native950PacketDispatcher) f.player.getPackets();
        long varcDrops = dispatcher.counters().dropped("sendGlobalConfig");
        long scriptDrops = dispatcher.counters().dropped("sendExecuteScript");
        f.clearFrames();
        Native950EquipmentStats.publish(f.player);
        f.run(1);
        for (int varp : EQUIPMENT_VARPS)
            require(f.varpSeen(varp), "equipment stats varp " + varp + " never reached the wire: " + f.details);
        require(dispatcher.counters().dropped("sendGlobalConfig") == varcDrops,
                "the equipment recompute still drops varcs (779 and the 21 rune counts): "
                        + varcDrops + " -> " + dispatcher.counters().dropped("sendGlobalConfig"));
        require(dispatcher.counters().dropped("sendExecuteScript") == scriptDrops,
                "the equipment recompute still drops script 6992: " + scriptDrops + " -> "
                        + dispatcher.counters().dropped("sendExecuteScript"));
        check("an Equipment Stats recompute publishes the fifteen and drops nothing: varc 779,"
                + " script 6992 and the 21 client-owned rune varcs are no longer written at all");
    }

    /**
     * The Management Windows shell. Two halves, and both matter: the id is now bound, so a write to
     * it reaches the wire; and the 910 menu state machine, which owns 1448 on a legacy session and
     * produced the capture's only 1448 write, is guarded off it, because Native950Navigation owns
     * the shell on a native one.
     */
    private static void managementShell(Fixture f) {
        f.clearFrames();
        f.player.getPackets().sendHideIComponent(SHELL, SHELL_CHROME, false);
        f.run(1);
        require(f.hidden.contains(Integer.valueOf((SHELL << 16) | SHELL_CHROME)),
                "a write to the now-bound shell component 1448:1 still produced no frame: " + f.hidden);
        check("interface 1448 is bound: sendHideIComponent(1448, 1, false) - the exact line the live"
                + " session dropped - now reaches the wire");

        f.clearFrames();
        f.player.getInterfaceManager().closeMenu();
        f.player.getInterfaceManager().setMenuInterface(0, 1474);
        f.run(1);
        for (int component : new int[] {SHELL_CHROME, 3, 5, 7, 9, 11})
            require(!f.hidden.contains(Integer.valueOf((SHELL << 16) | component)),
                    "the 910 menu state machine wrote to the native shell at 1448:" + component
                            + "; Native950Navigation owns it: " + f.hidden);
        check("the 910 menu state machine writes nothing to 1448 on a native session, so it cannot"
                + " un-hide the shell chrome over an open native page");
    }

    /** The refused ids must still produce no bytes at all, from their own engine call sites. */
    private static void stillRefused(Fixture f) {
        f.clearFrames();
        f.player.getPackets().sendGlobalString(2360, "Varrock Sword Shop");
        f.player.getPackets().sendExecuteScript(6992);
        f.player.getPackets().sendIComponentSettings(620, 25, 0, 240, 1150);
        f.player.getPackets().sendConfig(895, 1);
        f.run(1);
        require(f.scripts.isEmpty() && f.details.isEmpty(),
                "A deliberately refused write reached the wire: " + f.details + " scripts " + f.scripts);
        check("the shop-title varcstr, script 6992, interface 620 and varp 895 still emit nothing");
    }

    // ----------------------------------------------------------------- fixture

    /**
     * A native session on an embedded channel: client bytes go in encrypted through the real
     * transport and the router, server frames come back out encrypted and are decoded here, so a
     * check can only pass on bytes that actually left.
     */
    static final class Fixture implements AutoCloseable {
        final int[] incoming = {9, 5, 0, 2}, outgoing = {59, 55, 50, 52};
        final Native950Isaac clientCipher = new Native950Isaac(incoming), cipher = new Native950Isaac(outgoing);
        final Native950GameTransport transport =
                new Native950GameTransport(new Native950Isaac(incoming), new Native950Isaac(outgoing), Thread.currentThread());
        final EmbeddedChannel channel = new EmbeddedChannel(transport);
        final List<String> details = new ArrayList<String>();
        /** Every var frame the native login bootstrap emitted, kept for {@link #equipmentPanel}. */
        final List<String> loginDetails = new ArrayList<String>();
        final List<Integer> scripts = new ArrayList<Integer>();
        /** Every IF_SETHIDE hash (interface &lt;&lt; 16 | component) the session emitted. */
        final List<Integer> hidden = new ArrayList<Integer>();
        final Player player;
        final Native950Interactions input;

        Fixture() {
            player = Player.createNative950("uidrops-probe", new WorldTile(3217, 3258, 0), channel);
            player.setActive(true); player.setRunning(true); Native950World.installVarpSink(player);
            World.addNative950Player(player, 1); World.updateEntityRegion(player);
            player.loadMapRegions(); player.setClientHasLoadedMapRegion();
            Native950ItemCatalog catalog =
                    new Native950ItemCatalog(Collections.<Native950ItemCatalog.Entry>emptyList()).withLegacyDrops();
            Native950Content.BankUi bank = new Native950Content.BankUi(517, 201, 15, 317, 39, new int[11], new int[11],
                    Collections.<Native950Packets.Packet>emptyList(), Collections.<Native950Packets.Packet>emptyList());
            Native950Content.EquipmentUi equipment = new Native950Content.EquipmentUi(1462, 31, 94,
                    Collections.<Native950Packets.Packet>emptyList());
            input = new Native950Interactions(player, channel,
                    new Native950Content(catalog, bank, null, equipment,
                            new Native950Appearance(new int[] {0,0,0,0,0,0,0,0,0,0,0,0,1,1,0,0,0,1,0})),
                    null, null);
            for (int slot = 0; slot < 28; slot++) player.getInventory().items.set(slot, null);
            input.bootstrap();
            run(1);
            loginDetails.addAll(details);
            clearFrames();
        }

        void clearFrames() { drain(); details.clear(); scripts.clear(); hidden.clear(); }

        void run(int count) {
            for (int i = 0; i < count; i++) {
                input.beginTick(); player.processEntity(); WorldTasksManager.processTasks();
                player.processEntityUpdate(); input.afterMovement();
                channel.write(Native950Packets.tickEnd()); drain(); player.resetMasks();
            }
        }

        void give(int id, int amount) {
            require(Native950Skilling.giveItem(player, id, amount), "Fixture cannot give 950 item " + id);
        }

        int slot(int id) {
            int slot = player.getInventory().items.lookupSlot(id);
            require(slot >= 0, "Missing inventory endpoint " + id);
            return slot;
        }

        void button(int face, int component, int actor, int option) { button(face, component, actor, option, -1); }

        /** One encrypted IF_BUTTON on interface:component, for option 1..5, carrying an item id. */
        void button(int face, int component, int actor, int option, int item) {
            int hash = (face << 16) | component;
            int[] opcodes = {18, 122, 89, 100, 81};
            ByteBuf b = Unpooled.buffer(10);
            b.writeByte((opcodes[option - 1] + clientCipher.getAsInt()) & 255);
            b.writeMedium(item);
            b.writeByte(hash >>> 16); b.writeByte(hash >>> 24); b.writeByte(hash); b.writeByte(hash >>> 8);
            b.writeShort(actor);
            channel.writeInbound(b); channel.runPendingTasks();
            require(transport.drainActions(input::handle) == 1, "Encrypted click failed to reach the router");
        }

        boolean varpSeen(int id) { return details.contains("VARP " + id) || detailPrefix("VARP " + id + " ") != null; }

        int varpValue(int id) {
            String row = detailPrefix("VARP " + id + " ");
            require(row != null, "No VARP frame for " + id + ": " + details);
            return Integer.parseInt(row.substring(("VARP " + id + " ").length()));
        }

        int varbitValue(int id) {
            String row = detailPrefix("VARBIT " + id + " ");
            require(row != null, "No VARBIT frame for " + id + ": " + details);
            return Integer.parseInt(row.substring(("VARBIT " + id + " ").length()));
        }

        /** The LAST frame for that id: a route may publish an id more than once in one tick. */
        private String detailPrefix(String prefix) {
            String found = null;
            for (String row : details) if (row.startsWith(prefix)) found = row;
            return found;
        }

        void drain() {
            channel.flush(); channel.runPendingTasks();
            Object message;
            while ((message = channel.readOutbound()) != null) try {
                require(message instanceof ByteBuf, "Transport did not encode bytes");
                ByteBuf bytes = (ByteBuf) message;
                while (bytes.isReadable()) {
                    int opcode = (bytes.readUnsignedByte() - cipher.getAsInt()) & 255;
                    if (opcode >= 128) opcode = ((opcode - 128) << 8) | ((bytes.readUnsignedByte() - cipher.getAsInt()) & 255);
                    ServerPacket kind = null;
                    for (ServerPacket row : ServerPacket.values()) if (row.opcode() == opcode) { kind = row; break; }
                    require(kind != null, "Unknown encrypted opcode " + opcode);
                    int size = kind.size();
                    if (size == -1) size = bytes.readUnsignedByte(); else if (size == -2) size = bytes.readUnsignedShort();
                    require(size >= 0 && size <= bytes.readableBytes(), "Truncated native frame " + kind);
                    byte[] body = new byte[size];
                    bytes.readBytes(body);
                    frames++;
                    record(kind, body);
                }
            } finally { ReferenceCountUtil.release(message); }
            channel.checkException();
            require(channel.isActive() && transport.terminalFailure() == null, "Transport failed");
        }

        /** The four families these checks read, per the 950 layouts in Native950Packets. */
        private void record(ServerPacket kind, byte[] b) {
            if (kind == ServerPacket.VARP_LARGE) {          // id ushortle128, value intv1
                details.add("VARP " + ((b[1] & 255) << 8 | ((b[0] & 255) - 128 & 255)) + " "
                        + ((b[4] & 255) << 24 | (b[5] & 255) << 16 | (b[2] & 255) << 8 | (b[3] & 255)));
            } else if (kind == ServerPacket.VARP_SMALL) {   // value signed byte, id>>>8, id+128
                details.add("VARP " + ((b[1] & 255) << 8 | ((b[2] & 255) - 128 & 255)) + " " + b[0]);
            } else if (kind == ServerPacket.VARBIT_LARGE) { // value big-endian, id little-endian
                details.add("VARBIT " + ((b[4] & 255) | (b[5] & 255) << 8) + " "
                        + ((b[0] & 255) << 24 | (b[1] & 255) << 16 | (b[2] & 255) << 8 | (b[3] & 255)));
            } else if (kind == ServerPacket.VARBIT_SMALL) { // value+128, id little-endian
                details.add("VARBIT " + ((b[1] & 255) | (b[2] & 255) << 8) + " " + ((b[0] & 255) - 128 & 255));
            } else if (kind == ServerPacket.IF_SETHIDE && b.length >= 5) {
                // Native950Packets.hideInterface: hash intv1 then the flag.
                hidden.add(Integer.valueOf((b[2] & 255) << 24 | (b[3] & 255) << 16
                        | (b[0] & 255) << 8 | (b[1] & 255)));
            } else if (kind == ServerPacket.RUNCLIENTSCRIPT && b.length >= 4) {
                int n = b.length;                            // the script id is the trailing i32
                scripts.add((b[n - 4] & 255) << 24 | (b[n - 3] & 255) << 16 | (b[n - 2] & 255) << 8 | (b[n - 1] & 255));
            }
        }

        @Override public void close() { World.removeNative950Player(player); channel.finishAndReleaseAll(); }
    }

    private static void check(String what) { checks++; System.out.println("PASS: " + what); }

    private static void require(boolean condition, String message) {
        if (!condition) throw new IllegalStateException(message);
    }
}
