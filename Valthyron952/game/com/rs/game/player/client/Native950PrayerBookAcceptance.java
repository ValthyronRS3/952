package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cores.CoresManager;
import com.rs.game.World;
import com.rs.game.WorldTile;
import com.rs.game.player.Player;
import com.rs.game.player.Prayer;
import com.rs.game.player.Skills;
import com.rs.game.tasks.WorldTasksManager;
import com.rs.network.modern.Native950GameTransport;
import com.rs.network.modern.Native950Isaac;
import com.rs.network.protocol.modern950.Native950Actions.InterfaceAction;
import com.rs.network.protocol.modern950.Native950Protocol.ServerPacket;
import io.netty.buffer.ByteBuf;
import io.netty.channel.embedded.EmbeddedChannel;
import io.netty.util.ReferenceCountUtil;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;

/**
 * Actual-cache acceptance for the prayer lists: the Powers -> Prayers page (1457) and the prayer
 * window (1458). Verifies the window is mounted into the slot the cache names "Prayers", that both
 * lists unlock with the current operation1 event mask, that a clicked catalogue row activates the SAME
 * prayer in the existing Prayer implementation - including the rows where the 950 catalogue and
 * the 910 engine's numbering diverge - and that everything else is refused rather than guessed at.
 */
public final class Native950PrayerBookAcceptance {
    private static int frames, checks;

    public static void main(String[] args) throws Exception {
        require(args.length == 1,"Usage: Native950PrayerBookAcceptance <950-flat-cache-directory>");
        System.setProperty(Native950World.SPAWNS_PROPERTY,"false");
        System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");
        Cache.initFlatReadOnly(Paths.get(args[0]));
        Native950World world = Native950World.getInstance();
        world.execute(() -> {
            require(World.getPlayers().isEmpty(),"Fresh isolated JVM required");
            require(Native950PrayerBook.verifyCacheBindings(),"Prayer face 1457 failed its cache pin");
            check("prayer face 1457 pinned (56 components)");
            drain();
            catalogue();
            state();
            Native950FeatureState carried;
            try (Fixture f = new Fixture()) {
                window(f); unlock(f); lookups(f); activate(f); refusals(f); closing(f);
                Native950Interactions input = wiring(f);
                quick(f, input);
                carried = envelope(f);
            }
            try (Fixture g = new Fixture()) { relogin(g, carried); }
            return null;
        }).get(180,TimeUnit.SECONDS);
        require(CoresManager.getNative950Scheduler().failed() == 0,"Scheduler recorded a failure");
        System.out.println("PASS: " + checks + " prayer checks, " + frames
                + " parsed encrypted 950 frames; prayer window mounted into its named slot, both lists"
                + " unlocked with the exact operation1 mask, catalogue rows activate the prayer they name;"
                + " quick prayers: the action-bar button (ops 1, 2, 3..10), the window's Activate/Select"
                + " controls, the 1890 editor (create, grid toggles, type, left-click, select, delete, close),"
                + " activation of every selected prayer with drain, and the feature-tag-17 preset that"
                + " survives a save envelope round trip and a relogin.");
        System.out.println("LIMIT: rendering and click delivery are NOT verified here. That the client"
                + " draws the window, the list and the 1890 editor, and that a real click arrives as the"
                + " catalogue row, needs a live signed-in check - every click logs its row and the prayer it"
                + " resolved to for exactly that. The editor's name drop-down (1890:23/:99, client script"
                + " 10423) has no verified 950 pick packet: a created preset takes name slot 1 of enum 8657."
                + " Overhead prayer icons ARE sent now (mask 0x800); Native950PrayerIconAcceptance proves"
                + " that block from independently decoded frames.");
    }

    /**
     * The drain interval must be the wiki's, using its own worked example.
     *
     * <p>RS3 wiki "Prayer": Protect from Melee drains 1 point every 0.4 seconds at a Prayer bonus of
     * 0, and at +20 the rate slows to 100-20 = 80%, so the interval becomes 0.4 x 100 / 80 = 0.5
     * seconds. Prayer LEVEL does not affect drain. The per-prayer base table already carried 0.4 for
     * the protection prayers; the world modifier defaulted to 1.50, which stretched every interval by
     * half and is what this pins to retail.
     */
    private static void drain() {
        require(Prayer.prayerDrainRateMod == 1.0,
                "prayerDrainRateMod is " + Prayer.prayerDrainRateMod + ", retail is 1.0");
        require(Prayer.drainInterval(0.4, 0) == 400,
                "Protect from Melee at bonus 0 is " + Prayer.drainInterval(0.4, 0) + "ms, wiki says 400ms");
        require(Prayer.drainInterval(0.4, 20) == 500,
                "Protect from Melee at bonus +20 is " + Prayer.drainInterval(0.4, 20) + "ms, wiki says 500ms");
        check("drain interval matches the wiki: 0.4s at bonus 0, 0.5s at +20");

        // The divisor guard: at bonus 100 the unguarded formula divided by zero and prayers never
        // drained; above 100 it went negative and they drained every tick.
        require(Prayer.drainInterval(0.4, 100) > 0 && Prayer.drainInterval(0.4, 100) == 6000,
                "Bonus 100 gives " + Prayer.drainInterval(0.4, 100) + "ms, expected the retail 6000ms maximum");
        require(Prayer.drainInterval(0.4, 250) == 6000,
                "Bonus above 100 gives " + Prayer.drainInterval(0.4, 250) + "ms, expected the same clamp");
        check("prayer bonus at and above 100 clamps instead of dividing by zero or going negative");
    }

    /**
     * The row translation, against the cache. verify() re-reads every one of the 73 names; the
     * spot checks below pin the rows where the two numberings diverge, which are the ones a wrong
     * table would get wrong.
     */
    private static void catalogue() {
        require(Native950PrayerSlots.verify(),"Prayer catalogue refused: " + Native950PrayerSlots.problem());
        check("all 28 normal and 45 curse catalogue rows carry the names the translation was built from");

        require(Native950PrayerSlots.engineIndex(false,11) == 9,"Protect Item is not engine prayer 9");
        require(Native950PrayerSlots.engineIndex(false,13) == 11 && Native950PrayerSlots.engineIndex(false,14) == 12
                && Native950PrayerSlots.engineIndex(false,15) == 13,"The protection rows do not reach engine 11/12/13");
        require(Native950PrayerSlots.engineIndex(false,19) == 16,"Smite is not engine prayer 16");
        require(Native950PrayerSlots.engineIndex(false,24) == 21,"Augury is not engine prayer 21");
        // Round 2: the six 950-only normal rows now have engine numbers of their own, appended
        // after the 910 numbering (Decay 22, Hand of Judgement 23, Protect from Necromancy 24,
        // Sanctity 25, Eclipsed Soul 26, Divine Rage 27). They must not collide with a 910 number.
        require(Native950PrayerSlots.engineIndex(false,7) == 22 && Native950PrayerSlots.engineIndex(false,8) == 23
                && Native950PrayerSlots.engineIndex(false,16) == 24 && Native950PrayerSlots.engineIndex(false,25) == 25
                && Native950PrayerSlots.engineIndex(false,26) == 26 && Native950PrayerSlots.engineIndex(false,27) == 27,
                "A Necromancy normal row does not reach its appended engine prayer");
        check("normal rows diverging from the engine numbering map by name (Protect Item 11->9, Melee 15->13, Smite 19->16, Protect from Necromancy 16->24)");

        require(Native950PrayerSlots.engineIndex(true,0) == 0 && Native950PrayerSlots.engineIndex(true,15) == 13
                && Native950PrayerSlots.engineIndex(true,35) == 30 && Native950PrayerSlots.engineIndex(true,43) == 37,
                "Curse rows Protect Item/Deflect Melee/Soul Split/Affliction do not reach engine 0/13/30/37");
        require(Native950PrayerSlots.engineIndex(true,10) == 38 && Native950PrayerSlots.engineIndex(true,11) == 39
                && Native950PrayerSlots.engineIndex(true,16) == 40 && Native950PrayerSlots.engineIndex(true,26) == 41
                && Native950PrayerSlots.engineIndex(true,28) == 42 && Native950PrayerSlots.engineIndex(true,40) == 43
                && Native950PrayerSlots.engineIndex(true,44) == 44,
                "A Necromancy curse row does not reach its appended engine curse");
        check("curse rows map by name (Deflect Melee 15->13, Soul Split 35->30, Affliction 43->37, Sorrow 40->43, Ruination 44->44)");

        // Every engine prayer is reachable exactly once, and the two directions agree.
        for (boolean curses : new boolean[] {false, true}) {
            int engines = curses ? com.rs.game.player.Prayer.CURSE_PRAYERS_SIZE : com.rs.game.player.Prayer.NORMAL_PRAYERS_SIZE;
            for (int engine = 0; engine < engines; engine++) {
                int row = Native950PrayerSlots.catalogueRow(curses, engine);
                require(row >= 0 && Native950PrayerSlots.engineIndex(curses, row) == engine,
                        (curses ? "curse" : "prayer") + " " + engine + " has no single catalogue row");
            }
        }
        check("every one of the 28 prayers and 45 curses the engine now knows has exactly one catalogue row");
    }

    /**
     * The client scripts the state translation was read from, pinned by the SHA-256 of their raw
     * index-12 file: 7083 maps a prayer struct to its state varbit, 12004 hooks each row to the four
     * state varps, and 12233 creates each row as the child whose index is its catalogue row.
     */
    private static final String[][] SCRIPT_PINS = {
        {"7083", "84edab8171cf068a09e424d3fdc83b535dba92ee887675733f8cc4f30699fb7a"},
        {"12004", "f035cab75cc729d984c394acdcadf69ffdc6efacf7fb52d5b7a8fc0b346f48a4"},
        {"12233", "985f471038232fa29ccea400dc2215e0764f81c2598ec5c13ec7be5b7a63efce"},
    };

    /**
     * Prayer state must reach the client in the bits it reads.
     *
     * <p>A live session toggled Thick Skin on the server and nothing lit up: the engine's writes to
     * varps 3272 and 5859 were dropped because no 950 binding declared them. Declaring them is not
     * enough on its own - the engine's bit table has normal prayers 3..6 in 910 order, and the 950
     * client reads Unstoppable Force from bit 14, Sharp Eye 12, Charge 15 and Mystic Will 13.
     */
    private static void state() {
        for (String[] pin : SCRIPT_PINS) {
            byte[] raw = Cache.STORE.getIndexes()[12].getFile(Integer.parseInt(pin[0]), 0);
            require(raw != null && pin[1].equals(sha256(raw)), "Client script " + pin[0] + " changed; re-read the prayer state layout");
        }
        check("client scripts 7083, 12004 and 12233 are the versions the prayer state table was read from");

        com.rs.game.player.client.ui.Native950Bindings bindings = com.rs.game.player.client.ui.Native950Bindings.tryLoad();
        require(bindings != null, "UI binding table failed to load");
        for (int varp : Native950PrayerSlots.STATE_VARPS)
            require(bindings.allowListResolver().varp(varp) == varp, "Prayer state varp " + varp + " is not on the allow list; its writes are dropped");
        check("prayer state varps 3272, 3273, 3275 and 5859 are on the allow list");

        for (boolean curses : new boolean[] {false, true}) {
            int engines = curses ? 38 : 22;
            int[][] table = curses ? Native950PrayerSlots.CURSE_STATE : Native950PrayerSlots.NORMAL_STATE;
            for (int engine = 0; engine < engines; engine++) {
                boolean[] on = new boolean[engines];
                on[engine] = true;
                int[] values = Native950PrayerSlots.stateVarps(curses, on);
                int row = Native950PrayerSlots.catalogueRow(curses, engine);
                com.rs.cache.loaders.VarBitDefinitions bit = com.rs.cache.loaders.VarBitDefinitions.getClientVarpBitDefinitions(table[row][0]);
                int set = 0;
                for (int i = 0; i < values.length; i++) {
                    set += Integer.bitCount(values[i]);
                    int expected = Native950PrayerSlots.STATE_VARPS[i] == bit.baseVar ? 1 << bit.startBit : 0;
                    require(values[i] == expected, (curses ? "Curse " : "Prayer ") + Native950PrayerSlots.name(curses, row)
                            + " sets varp " + Native950PrayerSlots.STATE_VARPS[i] + " to " + values[i] + ", the cache varbit "
                            + table[row][0] + " is varp " + bit.baseVar + " bit " + bit.startBit);
                }
                require(set == 1, (curses ? "Curse " : "Prayer ") + engine + " sets " + set + " state bits");
            }
        }
        check("each of the 22 prayers and 38 curses sets exactly its own cache-decoded state bit and nothing else");

        boolean[] normal = new boolean[22];
        normal[3] = normal[4] = normal[5] = normal[6] = true;
        require(Native950PrayerSlots.stateVarps(false, normal)[0] == (1 << 12 | 1 << 13 | 1 << 14 | 1 << 15),
                "The ranged and magic prayers do not cover bits 12..15");
        boolean[] force = new boolean[22];
        force[3] = true;
        require(Native950PrayerSlots.stateVarps(false, force)[0] == 1 << 14, "Unstoppable Force (engine 3) is not varp 3272 bit 14");
        boolean[] soulLink = new boolean[38];
        soulLink[26] = true;
        require(Native950PrayerSlots.stateVarps(true, soulLink)[2] == Integer.MIN_VALUE, "Soul Link is not varp 3275 bit 31");
        check("Unstoppable Force lights bit 14, not the engine table's 12; Soul Link sets 3275 bit 31 (a negative int)");
    }

    private static String sha256(byte[] data) {
        try {
            StringBuilder out = new StringBuilder();
            for (byte value : java.security.MessageDigest.getInstance("SHA-256").digest(data)) out.append(String.format("%02x", value & 255));
            return out.toString();
        } catch (java.security.NoSuchAlgorithmException impossible) {
            throw new IllegalStateException(impossible);
        }
    }

    /** The prayer window is mounted once, into the slot the cache names "Prayers". */
    private static void window(Fixture f) {
        require(Native950PrayerBook.verifyBookBindings(),"Prayer window 1458 or its slot failed verification");
        int attach = Native950PrayerBook.windowAttach();
        require(attach == (1477 << 16 | 137),"Prayers slot attach is " + (attach >>> 16) + ":" + (attach & 65535)
                + ", the cache derivation gave 1477:137");
        check("enum 7716 key 4 is named \"Prayers\" and attaches at 1477:137; 1458 pinned (54 components)");

        f.drain(); f.packets.clear(); f.details.clear();
        f.book.bootstrap();
        f.drain();
        require(f.count(ServerPacket.IF_OPENSUB) == 1,"Prayer window mount count " + f.count(ServerPacket.IF_OPENSUB));
        require(f.details.contains("IF_OPENSUB 1477:137 1458 walkable"),"Prayer window mount wrong: " + f.details);
        require(f.count(ServerPacket.IF_SETEVENTS) == Native950PrayerBook.BOOK_LISTS.length,
                "Expected row events on all " + Native950PrayerBook.BOOK_COMPONENTS + " components of 1458, got "
                        + f.count(ServerPacket.IF_SETEVENTS));
        for (int list : Native950PrayerBook.BOOK_LISTS)
            require(f.details.contains("IF_SETEVENTS 1458:" + list + " 0..44 mask " + Native950PrayerBook.SLOT_EVENTS),
                    "Prayer window list component " + list + " not unlocked with the exact operation1 mask: " + f.details);
        check("bootstrap mounts 1458 at 1477:137 and unlocks rows 0..44 on the action parent40 with mask2");

        f.packets.clear(); f.details.clear();
        f.book.bootstrap();
        f.drain();
        require(f.packets.isEmpty(),"A second bootstrap re-sent the prayer window: " + f.details);
        check("the window is mounted once per session");
    }

    /** Opening the Prayers page unlocks the prayer rows; any other page does nothing. */
    private static void unlock(Fixture f) {
        f.book.opened(0,1);
        require(!f.book.isOpen(),"A non-Powers page opened the prayer adapter");
        f.book.opened(2,5);
        require(!f.book.isOpen(),"The wrong Powers page opened the prayer adapter");
        f.drain(); f.packets.clear(); f.details.clear();

        f.player.getInterfaceManager().registerNativeOpen(1457,1448,3);
        f.book.opened(2,6);
        require(f.book.isOpen(),"Powers/Prayers did not open the adapter");
        f.drain();
        require(f.count(ServerPacket.IF_SETEVENTS) == Native950PrayerBook.FACE_LISTS.length,
                "Expected row events on all " + Native950PrayerBook.FACE_COMPONENTS + " components of 1457, got "
                        + f.count(ServerPacket.IF_SETEVENTS));
        for (int list : Native950PrayerBook.FACE_LISTS)
            require(f.details.contains("IF_SETEVENTS 1457:" + list + " 0..44 mask " + Native950PrayerBook.SLOT_EVENTS),
                    "Powers list component " + list + " not unlocked with the exact operation1 mask: " + f.details);
        check("Powers/Prayers unlocks rows 0..44 on the action parent16 with mask2");
    }

    /** The engine's own catalogue lookups read the row of the prayer they name. */
    private static void lookups(Fixture f) {
        Prayer prayer = f.player.getPrayer();
        require(prayer.getPrayerMap(13,false).getIntValue(2807) == 43,
                "Engine prayer 13 (Protect from Melee) reads level " + prayer.getPrayerMap(13,false).getIntValue(2807) + ", wiki 43");
        require("Protect from Melee".equals(prayer.getPrayerMap(13,false).getStringValue(2794)),
                "Engine prayer 13 reads \"" + prayer.getPrayerMap(13,false).getStringValue(2794) + "\"");
        require("Protect Item".equals(prayer.getPrayerMap(9,false).getStringValue(2794)),"Engine prayer 9 is not Protect Item");
        require("Soul Split".equals(prayer.getPrayerMap(30,true).getStringValue(2794)),"Engine curse 30 is not Soul Split");
        check("getPrayerMap reads the prayer's own row: 13 is Protect from Melee (level 43), 9 Protect Item, curse 30 Soul Split");
    }

    /** A click on a row reaches the existing Prayer implementation as the prayer the row names. */
    private static void activate(Fixture f) {
        f.player.getSkills().setXp(Skills.PRAYER,Skills.getXPForLevel(Skills.PRAYER,99));
        f.player.getSkills().set(Skills.PRAYER,99);
        f.player.getPrayer().setPrayerpoints(990);
        Prayer prayer = f.player.getPrayer();
        require(!prayer.isAncientCurses(),"A fresh character is not on the normal prayer book");

        // Row 0 is Thick Skin, engine 0 - the one row where both numberings always agreed.
        toggle(f, Native950PrayerBook.FACE, Native950PrayerBook.SLOTS, 0, 0, "Thick Skin");

        // A row click from a sibling list component routes the same way: which member of the trio
        // carries the rows in the 950 layout is exactly what the live log will name.
        toggle(f, Native950PrayerBook.FACE, 16, 0, 0, "Thick Skin (via 1457:16)");
        toggle(f, Native950PrayerBook.BOOK_FACE, 40, 0, 0, "Thick Skin (via 1458:40)");

        // Row 15 is Protect from Melee, engine 13. Passing the row straight through - the first
        // adapter's behaviour - would have activated engine 15, Redemption.
        click(f, Native950PrayerBook.FACE, Native950PrayerBook.SLOTS, 15);
        require(prayer.usingPrayer(0,13) && prayer.isMeleeProtecting(),"Row 15 did not activate Protect from Melee");
        require(!prayer.usingPrayer(0,15),"Row 15 activated engine prayer 15 (Redemption)");
        require(Native950CombatPrayer.incoming(f.player,Native950CombatStyles.MELEE,200)==100,
                "The real prayer click did not halve incoming native melee damage");
        require(Native950CombatPrayer.incoming(f.player,Native950CombatStyles.MAGIC,200)==200,
                "Protect from Melee incorrectly protected against magic");
        click(f, Native950PrayerBook.FACE, Native950PrayerBook.SLOTS, 15);
        require(!prayer.usingPrayer(0,13),"A second click on row 15 did not deactivate Protect from Melee");
        check("row 15 activates and deactivates Protect from Melee (engine 13), not Redemption (engine 15)");

        // Row 3 is Unstoppable Force, engine 3. Prayer.usePrayer swaps 3 with 4 on the way in, so
        // this proves the adapter's compensating swap: without it the click would land on engine 4.
        // It must also light the bit the client reads for it, 14, where the engine's table said 12.
        f.details.clear();
        click(f, Native950PrayerBook.FACE, Native950PrayerBook.SLOTS, 3);
        require(f.details.contains("VARP 3272 " + (1 << 14)), "Activating Unstoppable Force did not send varp 3272 bit 14: " + f.details);
        f.details.clear();
        click(f, Native950PrayerBook.FACE, Native950PrayerBook.SLOTS, 3);
        require(f.details.contains("VARP 3272 0"), "Deactivating Unstoppable Force did not clear varp 3272: " + f.details);
        check("Unstoppable Force goes out as varp 3272 bit 14 and back to 0");
        toggle(f, Native950PrayerBook.FACE, Native950PrayerBook.SLOTS, 3, 3, "Unstoppable Force");

        // The prayer window's own list routes the same way.
        click(f, Native950PrayerBook.BOOK_FACE, Native950PrayerBook.BOOK_SLOTS, 11);
        require(prayer.isProtectingItem(),"Row 11 on the prayer window did not activate Protect Item");
        click(f, Native950PrayerBook.BOOK_FACE, Native950PrayerBook.BOOK_SLOTS, 11);
        require(!prayer.isProtectingItem(),"A second click on the window's row 11 did not deactivate Protect Item");
        check("the prayer window's row 11 activates and deactivates Protect Item (engine 9)");
    }

    private static void toggle(Fixture f, int face, int component, int row, int engine, String name) {
        Prayer prayer = f.player.getPrayer();
        require(!prayer.usingPrayer(0,engine),name + " was already active");
        click(f, face, component, row);
        require(prayer.usingPrayer(0,engine),"Row " + row + " did not activate " + name + " (engine " + engine + ")");
        if(engine==0)require(Native950CombatPrayer.level(f.player,Skills.DEFENCE)
                ==f.player.getSkills().getLevel(Skills.DEFENCE)+6,"Thick Skin did not supply its native defence-level bonus");
        if(engine==3)require(Math.abs(Native950CombatPrayer.damageMultiplier(f.player,Native950CombatStyles.RANGED)-1.06)<0.00001,
                "Unstoppable Force did not supply its native damage boost");
        for (int other = 0; other < com.rs.game.player.Prayer.NORMAL_PRAYERS_SIZE; other++)
            require(other == engine || !prayer.usingPrayer(0,other),"Row " + row + " also activated engine prayer " + other);
        click(f, face, component, row);
        require(!prayer.usingPrayer(0,engine),"A second click on row " + row + " did not deactivate " + name);
        check("row " + row + " activates and deactivates " + name + " (engine " + engine + ") and nothing else");
    }

    private static void click(Fixture f, int face, int component, int row) {
        require(f.book.handle(action(face,component,row,1)),"The adapter did not claim a click on row " + row);
        f.ticks(3);
    }

    /** Everything that must not reach the prayer transaction. */
    private static void refusals(Fixture f) {
        Prayer prayer = f.player.getPrayer();

        // Round 2: row 16 (Protect from Necromancy) now has an engine number, so it activates
        // instead of being refused, and it activates nothing else. The rows that are still
        // refused are the codex-gated ones, which say so.
        f.drain(); f.packets.clear();
        require(f.book.handle(action(Native950PrayerBook.FACE,Native950PrayerBook.SLOTS,16,1)),
                "The Protect from Necromancy row was not claimed");
        f.ticks(3);
        require(prayer.usingPrayer(0,com.rs.game.player.Prayer.PROTECT_FROM_NECROMANCY),
                "Row 16 did not activate Protect from Necromancy (engine 24)");
        for (int engine = 0; engine < com.rs.game.player.Prayer.NORMAL_PRAYERS_SIZE; engine++)
            require(engine == com.rs.game.player.Prayer.PROTECT_FROM_NECROMANCY || !prayer.usingPrayer(0,engine),
                    "Row 16 also activated engine prayer " + engine);
        require(f.book.handle(action(Native950PrayerBook.FACE,Native950PrayerBook.SLOTS,16,1)),
                "The second Protect from Necromancy click was not claimed");
        f.ticks(3);
        require(!prayer.usingPrayer(0,com.rs.game.player.Prayer.PROTECT_FROM_NECROMANCY),
                "A second click on row 16 did not deactivate Protect from Necromancy");
        check("row 16 (Protect from Necromancy) activates and deactivates engine prayer 24 and nothing else");

        // Eclipsed Soul (row 26) and Divine Rage (row 27) have engine numbers but need a codex.
        f.drain(); f.packets.clear();
        require(f.book.handle(action(Native950PrayerBook.FACE,Native950PrayerBook.SLOTS,26,1)),
                "The Eclipsed Soul row was not claimed");
        f.ticks(2);
        require(f.count(ServerPacket.MESSAGE_GAME) >= 1,"A locked codex prayer sent no explanation");
        for (int engine = 0; engine < com.rs.game.player.Prayer.NORMAL_PRAYERS_SIZE; engine++)
            require(!prayer.usingPrayer(0,engine),"A locked codex prayer activated engine prayer " + engine);
        check("row 26 (Eclipsed Soul, codex-locked) is refused with a message and activates nothing");

        // Rows past the catalogue but inside the unlocked 0..44 range used to reach Prayer.usePrayer,
        // whose enum bound (28) is larger than the engine's normal-book array.
        f.packets.clear();
        for (int row : new int[] {28, 30, 44}) {
            require(f.book.handle(action(Native950PrayerBook.FACE,Native950PrayerBook.SLOTS,row,1)),
                    "Row " + row + " was not claimed");
            f.ticks(2);
        }
        require(f.count(ServerPacket.MESSAGE_GAME) >= 3,"Rows past the engine's prayers were not refused with a message");
        for (int engine = 0; engine < com.rs.game.player.Prayer.NORMAL_PRAYERS_SIZE; engine++)
            require(!prayer.usingPrayer(0,engine),"A row past the engine's prayers activated engine prayer " + engine);
        require(f.book.handle(action(Native950PrayerBook.FACE,Native950PrayerBook.SLOTS,Native950PrayerBook.LAST_SLOT + 1,1)),
                "Out-of-range row was not claimed");
        f.ticks(2);
        for (int engine = 0; engine < com.rs.game.player.Prayer.NORMAL_PRAYERS_SIZE; engine++)
            require(!prayer.usingPrayer(0,engine),"An out-of-range row activated engine prayer " + engine);
        check("rows 28, 30 and 44 (past the 28-row normal book) and 45 (outside the unlock) activate nothing");

        for (int face : new int[]{1457,1458}) for (int component : (face==1457?new int[]{15,17}:new int[]{39,41})) {
            require(f.book.handle(action(face,component,0,1)),"Decorative sibling click was not claimed");
            f.ticks(2);require(!prayer.usingPrayer(0,0),"Decorative sibling toggled Thick Skin");
        }
        f.player.setActive(false);f.book.handle(action(1458,40,0,1));f.ticks(2);
        require(!prayer.usingPrayer(0,0),"Inactive player toggled prayer");f.player.setActive(true);
        f.player.getInterfaceManager().registerNativeOpen(590,1477,137);
        f.book.handle(action(1458,40,0,1));f.ticks(2);
        require(!prayer.usingPrayer(0,0),"Replaced prayer window accepted stale click");
        f.player.getInterfaceManager().registerNativeOpen(1458,1477,137);
        // A non-list component is refused before the prayer transaction.
        f.drain(); f.packets.clear();
        require(f.book.handle(action(Native950PrayerBook.BOOK_FACE,28,0,1)),"A row click on 1458:28 was not claimed");
        f.ticks(2);
        require(f.count(ServerPacket.MESSAGE_GAME) >= 1,"A row click on a non-list component sent no explanation");
        for (int engine = 0; engine < com.rs.game.player.Prayer.NORMAL_PRAYERS_SIZE; engine++)
            require(!prayer.usingPrayer(0,engine),"A row click on 1458:28 activated engine prayer " + engine);
        check("a row click on a component outside the actual action parent activates nothing");

        // Another interface on the same page is not this adapter's to claim.
        require(!f.book.handle(action(1454,0,0,1)),"The adapter claimed a click on another face");
        check("a click on a sibling face is left to its own adapter");

        // A control on this face that is not the prayer list is refused with a message, not guessed.
        f.drain(); f.packets.clear();
        require(f.book.handle(action(Native950PrayerBook.FACE,53,-1,1)),"Quick-prayer control was not claimed");
        f.drain();
        require(f.count(ServerPacket.MESSAGE_GAME) >= 1,"Unrouted prayer control sent no explanation");
        check("unrouted control on this face refused with a message");
    }

    /** Closing the page re-locks the Powers list; the prayer window keeps its own rows. */
    private static void closing(Fixture f) {
        f.drain(); f.packets.clear(); f.details.clear();
        f.book.closed(2,6);
        require(!f.book.isOpen(),"Closing Powers/Prayers left the adapter open");
        f.drain();
        require(f.count(ServerPacket.IF_SETEVENTS) == 1
                        && f.details.contains("IF_SETEVENTS 1457:16 0..44 mask 0"),
                "Closing did not re-lock the Powers prayer rows: " + f.details);
        require(!f.book.handle(action(Native950PrayerBook.FACE,Native950PrayerBook.SLOTS,0,1)),
                "A closed Powers page still claimed a prayer click");
        require(f.book.handle(action(Native950PrayerBook.BOOK_FACE,Native950PrayerBook.BOOK_SLOTS,0,1)),
                "Closing the Powers page stopped the prayer window's own list");
        f.ticks(3);
        f.book.handle(action(Native950PrayerBook.BOOK_FACE,Native950PrayerBook.BOOK_SLOTS,0,1));
        f.ticks(3);
        check("closing re-locks 1457:16 with mask 0; the prayer window's list keeps working");
    }

    /**
     * The prayer window as the live server wires it: a click on 1458 goes through
     * Native950Interactions, whose router installs the allow list. A live session logged 1458:40
     * clicks that nothing claimed, because only the Powers page listener called the adapter.
     */
    private static Native950Content content() {
        Native950ItemCatalog catalog = new Native950ItemCatalog(
                java.util.Collections.<Native950ItemCatalog.Entry>emptyList()).withLegacyDrops();
        Native950Content.BankUi bank = new Native950Content.BankUi(517, 201, 15, 317, 39, new int[11], new int[11],
                java.util.Collections.emptyList(), java.util.Collections.emptyList());
        return new Native950Content(catalog, bank);
    }

    private static Native950Interactions wiring(Fixture f) {
        Native950Interactions input = new Native950Interactions(f.player, f.channel, content());
        input.bootstrap();
        f.drain(); f.details.clear();
        Prayer prayer = f.player.getPrayer();
        require(!prayer.isProtectingItem(), "Protect Item was already on before the wired click");

        input.handle(action(Native950PrayerBook.BOOK_FACE, 40, 11, 1));
        f.ticks(3);
        require(prayer.isProtectingItem(), "A click on the prayer window's row 11 did not reach the prayer adapter");
        require(f.details.contains("VARP 3272 " + (1 << 5)), "Protect Item's state did not reach the wire under the allow list: " + f.details);
        f.details.clear();
        input.handle(action(Native950PrayerBook.BOOK_FACE, 40, 11, 1));
        f.ticks(3);
        require(!prayer.isProtectingItem() && f.details.contains("VARP 3272 0"), "The second wired click did not clear Protect Item: " + f.details);
        check("a prayer window click routes through Native950Interactions and lights varp 3272 bit 5 under the allow list");
        return input;
    }

    /**
     * Quick prayers, end to end through the router with decoded wire bytes: the action-bar button
     * 1430:18 (ops 1, 2 and the preset ops 3..10 that script 8051 names), the prayer window's own
     * "Activate Quick Prayers" (1458:19) and "Select quick-prayers" (1458:27), the 1890 editor,
     * activation of every selected prayer with its drain, and the feature-tag-17 field.
     */
    private static void quick(Fixture f, Native950Interactions input) {
        Prayer prayer = f.player.getPrayer();
        require(Native950QuickPrayers.verifyCacheBindings(), "Quick prayers refused: " + Native950QuickPrayers.problem());
        require(Native950QuickPrayers.attach() == 731 && Native950QuickPrayers.wrapper() == 729,
                "Overlay slot is " + Native950QuickPrayers.attach() + "/" + Native950QuickPrayers.wrapper() + ", the cache derivation gave 1477:731/729");
        com.rs.game.player.client.ui.Native950Bindings bindings = com.rs.game.player.client.ui.Native950Bindings.tryLoad();
        for (int varbit : new int[] {5941, 16789, 45115, 45116, 36829, 36830, 36842, 36851, 34890, 2369, 11319})
            require(bindings.allowListResolver().varbit(varbit) == varbit, "Quick-prayer varbit " + varbit + " is not on the allow list");
        for (int varp : new int[] {7054, 7055, 7056, 7058, 7059, 7076, 7077})
            require(bindings.allowListResolver().varp(varp) == varp, "Quick-prayer varp " + varp + " is not on the allow list");
        require(bindings.allowListResolver().script(1023) == 1023, "Client script 1023 (left-click highlight) is not bound");
        check("enum 7716 key 1040 'Central Interface (Overlay)' attaches 1890 at 1477:731 (wrapper 728); the quick-prayer varbits, varps and script 1023 are on the allow list");

        // No presets: the button refuses with a message and nothing lights up.
        f.drain(); f.packets.clear(); f.details.clear();
        input.handle(action(1430, 18, -1, 1)); f.ticks(2);
        require(!prayer.hasPrayersOn() && !prayer.isQuickPrayerOn(), "The action-bar button activated prayers with no preset");
        require(f.count(ServerPacket.MESSAGE_GAME) >= 1, "No explanation for the missing preset");
        check("1430:18 op 1 with no preset activates nothing and explains");

        // Open the editor from the prayer window's control.
        f.packets.clear(); f.details.clear();
        input.handle(action(1458, 27, -1, 2)); f.drain();
        require(f.details.contains("IF_OPENSUB 1477:731 1890 walkable"), "Editor not mounted into the overlay slot: " + f.details);
        require(f.details.contains("IF_SETHIDE 1477:729 shown"), "Overlay wrapper not shown: " + f.details);
        require(f.details.contains("IF_SETEVENTS 1890:38 0..44 mask 2"), "Grid rows not unlocked with op 1: " + f.details);
        for (int list : new int[] {4, 6, 7, 10})
            require(f.details.contains("IF_SETEVENTS 1890:" + list + " 0..9 mask 2"), "Preset rows on 1890:" + list + " not unlocked: " + f.details);
        require(f.details.contains("VARBIT 36829 0") && f.details.contains("VARBIT 36830 0"), "Count/selection not published on open: " + f.details);
        check("1458:27 'Select quick-prayers' mounts 1890 at 1477:731, shows the wrapper, unlocks grid rows 0..44 and preset rows 0..9 with mask 2, publishes count 0");

        // Create a normal-book preset: type 'Prayers' then 'Create'.
        f.details.clear();
        input.handle(action(1890, 53, -1, 1)); input.handle(action(1890, 48, -1, 1)); f.drain();
        require(prayer.getPrayerPresets().size() == 1 && !prayer.getPrayerPresets().get(0).isAncientcurses()
                && prayer.getPrayerPresets().get(0).getNameSlot() == 1 && prayer.getSelectedPresetIndex() == 0, "Create did not add a normal preset");
        require(f.details.contains("VARBIT 36829 1") && f.details.contains("VARP 7054 1") && f.details.contains("VARBIT 36842 0"),
                "Created preset not published (count 36829, name varp 7054, book 36842): " + f.details);
        check("1890:53 + 1890:48 create preset 1 on the normal book: varbit 36829 = 1, name varp 7054 = 1 (enum 8657 slot 1), book varbit 36842 = 0");

        // Grid toggles select prayers INTO the preset without activating them.
        f.details.clear();
        input.handle(action(1890, 38, 15, 1)); f.ticks(2);
        input.handle(action(1890, 38, 0, 1)); f.ticks(2);
        Prayer.QuickPrayerPrest preset = prayer.getPrayerPresets().get(0);
        require(preset.getOnPrayers()[13] && preset.getOnPrayers()[0] && !preset.getOnPrayers()[15], "Grid rows 15 and 0 did not select Protect from Melee and Thick Skin");
        require(!prayer.hasPrayersOn(), "A grid toggle activated a prayer");
        require(f.details.contains("VARP 7058 " + (1 | 1 << 12)), "Preset bits not published as varp 7058 = 4097: " + f.details);
        check("grid rows 15 and 0 select Protect from Melee (engine 13, bit 12) and Thick Skin (bit 0) without activating them: varp 7058 = 4097");

        f.details.clear();
        input.handle(action(1890, 38, 3, 1)); f.ticks(2);
        require(preset.getOnPrayers()[3] && !preset.getOnPrayers()[4], "Row 3 did not store Unstoppable Force as engine 3");
        require(f.details.contains("VARP 7058 " + (1 | 1 << 3 | 1 << 12)), "Unstoppable Force is not preset bit 3: " + f.details);
        input.handle(action(1890, 38, 3, 1)); f.ticks(2);
        require(!preset.getOnPrayers()[3], "A second row-3 toggle did not deselect Unstoppable Force");
        check("grid row 3 stores Unstoppable Force as engine 3 (bit 3), not Sharp Eye, and toggles back off");

        input.handle(action(1890, 38, 14, 1)); f.ticks(2);
        require(preset.getOnPrayers()[12] && !preset.getOnPrayers()[13], "Protect from Ranged did not replace Protect from Melee in the preset");
        input.handle(action(1890, 38, 15, 1)); f.ticks(2);
        require(preset.getOnPrayers()[13] && !preset.getOnPrayers()[12], "Protect from Melee did not replace Protect from Ranged back");
        check("a conflicting protection prayer replaces the other inside the preset, as the live book does");

        // Round 2: grid row 16 stores Protect from Necromancy at its own preset bit 25 (struct
        // 48369 param 6670) and closes Protect from Melee, exactly as the live book does.
        f.packets.clear();
        input.handle(action(1890, 38, 16, 1)); f.ticks(2);
        require(preset.getOnPrayers()[com.rs.game.player.Prayer.PROTECT_FROM_NECROMANCY] && !preset.getOnPrayers()[13],
                "Protect from Necromancy did not replace Protect from Melee in the preset");
        require(Native950QuickPrayers.presetVarps(preset)[0] == (1 | 1 << 25) && Native950QuickPrayers.presetVarps(preset)[1] == 0,
                "Protect from Necromancy is not preset bit 25: " + java.util.Arrays.toString(Native950QuickPrayers.presetVarps(preset)));
        input.handle(action(1890, 38, 15, 1)); f.ticks(2);
        require(preset.getOnPrayers()[13] && !preset.getOnPrayers()[com.rs.game.player.Prayer.PROTECT_FROM_NECROMANCY],
                "Protect from Melee did not replace Protect from Necromancy back");
        check("grid row 16 stores Protect from Necromancy at preset bit 25 and shares the protection group with row 15");

        // A codex-locked row is still refused with a message and leaves the preset alone.
        f.packets.clear();
        input.handle(action(1890, 38, 26, 1)); f.ticks(2);
        require(f.count(ServerPacket.MESSAGE_GAME) >= 1, "Refusing the codex-locked Eclipsed Soul row sent no explanation");
        require(Native950QuickPrayers.presetVarps(preset)[0] == (1 | 1 << 12) && Native950QuickPrayers.presetVarps(preset)[1] == 0, "A codex-locked row changed the preset");
        input.handle(action(1890, 38, 45, 1)); f.ticks(2);
        require(Native950QuickPrayers.presetVarps(preset)[0] == (1 | 1 << 12), "An out-of-range grid row changed the preset");
        check("grid row 26 (Eclipsed Soul, codex-locked) is refused with a message and row 45 is ignored; the preset is unchanged");

        // Left-click option.
        f.packets.clear();
        input.handle(action(1890, 90, -1, 1)); f.ticks(2);
        require(prayer.getLeftClickOption() == Native950QuickPrayers.LEFT_CLICK_LAST_USED, "1890:90 did not select 'Last used'");
        input.handle(action(1890, 81, -1, 1)); f.ticks(2);
        require(prayer.getLeftClickOption() == 0, "1890:81 did not select 'This preset'");
        require(f.count(ServerPacket.RUNCLIENTSCRIPT) >= 2, "Script 1023 (left-click highlight) did not reach the wire");
        check("1890:90 / 1890:81 set the left-click option to 'Last used' / 'This preset' and script 1023 goes out under the allow list");

        // Close, then a stale editor click is ignored.
        f.details.clear();
        input.handle(action(1890, 21, -1, 1)); f.drain();
        require(f.details.contains("IF_CLOSESUB 1477:731") && f.details.contains("IF_SETHIDE 1477:729 hidden"), "Close did not unmount the editor: " + f.details);
        input.handle(action(1890, 38, 0, 1)); f.ticks(2);
        require(preset.getOnPrayers()[0], "A grid click after Close changed the preset");
        check("1890:21 closes the editor (IF_CLOSESUB 1477:731, wrapper hidden); a later grid click is ignored");

        // Activate through the action bar: both prayers on together, drain accounted.
        f.details.clear();
        int pointsBefore = prayer.getPrayerpoints();
        input.handle(action(1430, 18, -1, 1)); f.ticks(2);
        require(prayer.isQuickPrayerOn() && prayer.usingPrayer(0, 13) && prayer.usingPrayer(0, 0) && prayer.getOnPrayersCount() == 2,
                "Action-bar op 1 did not activate exactly the two selected prayers");
        require(f.details.contains("VARBIT 5941 1"), "Quick-prayer flag 5941 not sent: " + f.details);
        require(f.details.contains("VARP 3272 " + (1 | 1 << 8)), "State varp 3272 did not light bits 0 and 8: " + f.details);
        require(Native950CombatPrayer.incoming(f.player, Native950CombatStyles.MELEE, 200) == 100, "Protect from Melee from a quick prayer did not halve native melee damage");
        require(Native950CombatPrayer.level(f.player, Skills.DEFENCE) == f.player.getSkills().getLevel(Skills.DEFENCE) + 6, "Thick Skin from a quick prayer supplied no defence bonus");
        check("1430:18 op 1 activates both selected prayers together: varbit 5941 = 1, varp 3272 bits 0 and 8, effects live in native combat");

        prayer.processPrayerDrain(com.rs.utils.Utils.currentTimeMillis() + 6000);
        int drained = pointsBefore - prayer.getPrayerpoints();
        require(drained >= 2 && drained <= 40, "Two active quick prayers drained " + drained + " points over six seconds of timers");
        require(prayer.hasPrayersOn(), "Drain closed the prayers with points left");
        check("both activated prayers drain through their own timers (" + drained + " points over six seconds)");

        f.details.clear();
        input.handle(action(1458, 19, -1, 1)); f.ticks(2);
        require(!prayer.isQuickPrayerOn() && !prayer.hasPrayersOn(), "1458:19 did not turn the quick prayers off");
        require(f.details.contains("VARBIT 5941 0") && f.details.contains("VARP 3272 0"), "Off state not published: " + f.details);
        check("the window's 'Activate Quick Prayers' control (1458:19) turns them off: 5941 = 0, 3272 = 0");

        input.handle(action(1430, 18, -1, 3)); f.ticks(2);
        require(prayer.isQuickPrayerOn() && prayer.usingPrayer(0, 13) && prayer.usingPrayer(0, 0), "Action-bar op 3 did not activate preset 1");
        input.handle(action(1430, 18, -1, 3)); f.ticks(2);
        require(!prayer.isQuickPrayerOn() && !prayer.hasPrayersOn(), "A second op 3 did not turn preset 1 off");
        f.packets.clear();
        input.handle(action(1430, 18, -1, 4)); f.ticks(2);
        require(!prayer.hasPrayersOn() && f.count(ServerPacket.MESSAGE_GAME) >= 1, "Op 4 (no second preset) activated something or gave no message");
        check("1430:18 op 3 (script 8051's 'Preset - Melee') toggles preset 1 on and off; op 4 names no preset and is refused with a message");

        // A curses preset on the normal book.
        input.handle(action(1458, 27, -1, 2)); f.drain(); f.details.clear();
        input.handle(action(1890, 54, -1, 1)); input.handle(action(1890, 48, -1, 1)); f.drain();
        require(prayer.getPrayerPresets().size() == 2 && prayer.getPrayerPresets().get(1).isAncientcurses() && prayer.getSelectedPresetIndex() == 1,
                "Type 'Curses' + Create did not add a curses preset");
        require(f.details.contains("VARBIT 36843 1") && f.details.contains("VARBIT 36829 2"), "Curses preset not published: " + f.details);
        f.details.clear();
        input.handle(action(1890, 38, 35, 1)); f.ticks(2);
        require(prayer.getPrayerPresets().get(1).getOnPrayers()[30], "Grid row 35 did not select Soul Split (engine 30) in the curses preset");
        require(f.details.contains("VARP 7060 " + (1 << 18)), "Soul Split is not preset bit 18 of varp 7060: " + f.details);
        input.handle(action(1890, 21, -1, 1)); f.drain(); f.packets.clear();
        input.handle(action(1430, 18, -1, 4)); f.ticks(2);
        require(!prayer.hasPrayersOn() && !prayer.isQuickPrayerOn() && f.count(ServerPacket.MESSAGE_GAME) >= 1, "A curses preset activated on the normal book");
        check("1890:54 + Create makes preset 2 a curses preset (varbit 36843 = 1); Soul Split row 35 is bit 18 of varp 7060; op 4 refuses it on the normal book with a message");

        input.handle(action(1458, 27, -1, 2)); f.drain(); f.details.clear();
        input.handle(action(1890, 4, 0, 1)); f.drain();
        require(prayer.getSelectedPresetIndex() == 0 && f.details.contains("VARBIT 36830 0"), "1890:4 row 0 did not select preset 1");
        f.details.clear();
        input.handle(action(1890, 6, 1, 1)); f.drain();
        require(prayer.getPrayerPresets().size() == 1 && !prayer.getPrayerPresets().get(0).isAncientcurses(), "1890:6 row 1 did not remove preset 2");
        require(f.details.contains("VARBIT 36829 1") && f.details.contains("VARP 7060 0") && f.details.contains("VARBIT 36843 0"), "Removed preset's slot not zeroed: " + f.details);
        input.handle(action(1890, 6, 5, 1)); f.drain();
        require(prayer.getPrayerPresets().size() == 1, "Removing a preset that does not exist changed the list");
        input.handle(action(1890, 21, -1, 1)); f.drain();
        check("1890:4 row 0 selects preset 1; 1890:6 row 1 removes preset 2 and zeroes its varps; a row past the list is ignored");

        byte[] saved = Native950FeatureState.stored(f.player).get(Native950QuickPrayers.TAG);
        // Layout version 2: 5 header bytes + one preset (name, book, six prayer bytes) + the codex byte.
        require(saved != null && saved.length == 14, "Feature tag 17 holds " + (saved == null ? "nothing" : saved.length + " bytes") + ", expected the 14-byte single preset");
        require((saved[0] & 255) == Native950QuickPrayers.VERSION, "Tag 17 was not written at the current layout version");
        require((saved[13] & 255) == 0, "Tag 17's codex byte is not clear for a character that has read no codex");
        Native950QuickPrayers.Restored restored = Native950QuickPrayers.decode(saved);
        require(restored.presets.size() == 1 && restored.presets.get(0).getOnPrayers()[0] && restored.presets.get(0).getOnPrayers()[13]
                && restored.presets.get(0).getNameSlot() == 1 && !restored.presets.get(0).isAncientcurses()
                && restored.leftClick == 0 && restored.lastUsed == 0 && restored.selected == 0, "Tag 17 does not hold the preset as edited");
        check("feature tag 17 holds the 14-byte layout-2 preset: name 1, normal book, Thick Skin + Protect from Melee, left click 'this preset', no codex unlocks");
    }

    /** The character's feature state through the save envelope, as a logout/login would carry it. */
    private static Native950FeatureState envelope(Fixture f) throws Exception {
        java.io.ByteArrayOutputStream bytes = new java.io.ByteArrayOutputStream();
        Native950FeatureState.capture(f.player).encode(new java.io.DataOutputStream(bytes));
        Native950FeatureState decoded = Native950FeatureState.decode(new java.io.DataInputStream(new java.io.ByteArrayInputStream(bytes.toByteArray())));
        require(java.util.Arrays.equals(decoded.get(Native950QuickPrayers.TAG), Native950FeatureState.stored(f.player).get(Native950QuickPrayers.TAG)),
                "The save envelope did not carry tag 17");
        check("the save envelope carries tag 17 unchanged");
        return decoded;
    }

    /** A fresh session for the same character: the preset comes back and the button uses it. */
    private static void relogin(Fixture g, Native950FeatureState carried) {
        carried.restore(g.player);
        g.player.getSkills().setXp(Skills.PRAYER, Skills.getXPForLevel(Skills.PRAYER, 99));
        g.player.getSkills().set(Skills.PRAYER, 99);
        g.player.getPrayer().setPrayerpoints(990);
        Native950Interactions input = new Native950Interactions(g.player, g.channel, content());
        g.drain(); g.packets.clear(); g.details.clear();
        input.bootstrap(); g.drain();
        Prayer prayer = g.player.getPrayer();
        require(prayer.getPrayerPresets().size() == 1 && prayer.getPrayerPresets().get(0).getOnPrayers()[13] && prayer.getPrayerPresets().get(0).getOnPrayers()[0]
                && prayer.getLeftClickOption() == 0, "Relogin lost the preset");
        for (String frame : new String[] {"VARBIT 16789 0", "VARBIT 5941 0", "VARBIT 36829 1", "VARBIT 36830 0", "VARBIT 36842 0",
                "VARP 7054 1", "VARP 7058 " + (1 | 1 << 12), "VARP 7059 0", "VARBIT 45115 0", "VARBIT 45116 0", "VARBIT 2369 1", "VARBIT 11319 8"})
            require(g.details.contains(frame), "Bootstrap did not publish " + frame + ": " + g.details);
        require(!g.details.contains("VARBIT 34890 1"), "A codex prayer was unlocked for a character without the codex");
        check("relogin: bootstrap restores the preset from tag 17 and publishes the book, quick-prayer flag, count 1, name varp 7054 = 1, bits varp 7058 = 4097, filters and unlock flags");

        g.details.clear();
        input.handle(action(1430, 18, -1, 1)); g.ticks(2);
        require(prayer.isQuickPrayerOn() && prayer.usingPrayer(0, 13) && prayer.usingPrayer(0, 0) && g.details.contains("VARBIT 5941 1"),
                "After relogin the action-bar button did not activate the restored preset");
        input.handle(action(1430, 18, -1, 1)); g.ticks(2);
        require(!prayer.hasPrayersOn(), "After relogin the second click did not turn the preset off");
        check("after relogin the action-bar button activates and deactivates the restored preset");
    }

    /**
     * Builds the action by decoding real wire bytes, the same way Native950ExitUiAcceptance does,
     * so the probe exercises the actual decode path rather than a hand-built object.
     */
    /** IF_BUTTON 1..10 opcodes in option order, as Native950Actions decodes them (950 writer 0x1401a9980). */
    private static final int[] BUTTON_OPCODES = {18, 122, 89, 100, 81, 126, 49, 66, 31, 59};

    private static InterfaceAction action(int interfaceId, int component, int slot, int option) {
        int hash = interfaceId << 16 | component, item = -1;
        return (InterfaceAction) com.rs.network.protocol.modern950.Native950Actions.decode(BUTTON_OPCODES[option - 1],
                new byte[]{(byte)(item>>16),(byte)(item>>8),(byte)item,(byte)(hash>>16),
                        (byte)(hash>>24),(byte)hash,(byte)(hash>>8),(byte)(slot>>8),(byte)slot});
    }

    private static void check(String what) { checks++; System.out.println("PASS: " + what); }

    private static final class Fixture implements AutoCloseable {
        final Native950Isaac cipher = new Native950Isaac(new int[]{59,55,50,52});
        final Native950GameTransport transport = new Native950GameTransport(new Native950Isaac(new int[]{9,5,0,2}),
                new Native950Isaac(new int[]{59,55,50,52}),Thread.currentThread());
        final EmbeddedChannel channel = new EmbeddedChannel(transport);
        final List<ServerPacket> packets = new ArrayList<ServerPacket>();
        final List<String> details = new ArrayList<String>();
        final Player player;
        final Native950PrayerBook book;
        Fixture() {
            player = Player.createNative950("prayer-probe",new WorldTile(3217,3258,0),channel);
            player.setActive(true); player.setRunning(true); Native950World.installVarpSink(player);
            World.addNative950Player(player,1); World.updateEntityRegion(player);
            player.loadMapRegions(); player.setClientHasLoadedMapRegion();
            book = new Native950PrayerBook(player,channel);
            drain(); packets.clear(); details.clear();
        }
        void ticks(int n) {
            for (int i = 0; i < n; i++) {
                player.processEntity(); WorldTasksManager.processTasks(); player.resetMasks(); drain();
            }
        }
        int count(ServerPacket kind) { int c=0; for(ServerPacket p:packets) if(p==kind) c++; return c; }
        void drain() {
            channel.flush(); channel.runPendingTasks(); Object message;
            while ((message=channel.readOutbound()) != null) try {
                require(message instanceof ByteBuf,"Transport did not encode bytes"); ByteBuf bytes=(ByteBuf)message;
                while(bytes.isReadable()) {
                    int opcode=(bytes.readUnsignedByte()-cipher.getAsInt())&255;
                    if(opcode>=128) opcode=((opcode-128)<<8)|((bytes.readUnsignedByte()-cipher.getAsInt())&255);
                    ServerPacket kind=null; for(ServerPacket row:ServerPacket.values()) if(row.opcode()==opcode){kind=row;break;}
                    require(kind!=null,"Unknown encrypted opcode "+opcode);
                    int size=kind.size(); if(size==-1)size=bytes.readUnsignedByte();else if(size==-2)size=bytes.readUnsignedShort();
                    require(size>=0 && size<=bytes.readableBytes(),"Truncated native frame "+kind);
                    byte[] body=new byte[size]; bytes.readBytes(body); packets.add(kind); frames++;
                    String detail=describe(kind,body); if(detail!=null) details.add(detail);
                }
            } finally {ReferenceCountUtil.release(message);}
            channel.checkException(); require(channel.isActive()&&transport.terminalFailure()==null,"Transport failed");
        }
        /** Decodes the two packets these checks read, per the 950 layouts in Native950Packets. */
        private static String describe(ServerPacket kind, byte[] b) {
            if (kind == ServerPacket.IF_OPENSUB) {
                int parent=(b[0]&255)<<24|(b[1]&255)<<16|(b[2]&255)<<8|(b[3]&255);
                int id=((b[16]&255)-128&255)|(b[17]&255)<<8;
                return "IF_OPENSUB "+(parent>>>16)+":"+(parent&65535)+" "+id+((b[18]&255)==127?" walkable":" modal");
            }
            if (kind == ServerPacket.IF_SETEVENTS) {
                int mask=(b[2]&255)<<24|(b[3]&255)<<16|(b[0]&255)<<8|(b[1]&255);
                int to=(b[4]&255)<<8|(b[5]&255), from=((b[6]&255)<<8|((b[7]&255)-128&255));
                int hash=(b[8]&255)|(b[9]&255)<<8|(b[10]&255)<<16|(b[11]&255)<<24;
                return "IF_SETEVENTS "+(hash>>>16)+":"+(hash&65535)+" "+(short)from+".."+to+" mask "+mask;
            }
            if (kind == ServerPacket.VARP_LARGE) {    // id ushortle128, value intv1
                int id=(b[1]&255)<<8|((b[0]&255)-128&255);
                return "VARP "+id+" "+((b[4]&255)<<24|(b[5]&255)<<16|(b[2]&255)<<8|(b[3]&255));
            }
            if (kind == ServerPacket.VARP_SMALL) {    // value signed byte, id>>>8, id+128
                return "VARP "+((b[1]&255)<<8|((b[2]&255)-128&255))+" "+b[0];
            }
            if (kind == ServerPacket.VARBIT_SMALL) {  // value+128, id little-endian
                return "VARBIT "+((b[1]&255)|(b[2]&255)<<8)+" "+((b[0]&255)-128&255);
            }
            if (kind == ServerPacket.VARBIT_LARGE) {  // value big-endian, id little-endian
                return "VARBIT "+((b[4]&255)|(b[5]&255)<<8)+" "+((b[0]&255)<<24|(b[1]&255)<<16|(b[2]&255)<<8|(b[3]&255));
            }
            if (kind == ServerPacket.IF_CLOSESUB) {   // hash intv2
                int hash=(b[0]&255)<<16|(b[1]&255)<<24|(b[2]&255)|(b[3]&255)<<8;
                return "IF_CLOSESUB "+(hash>>>16)+":"+(hash&65535);
            }
            if (kind == ServerPacket.IF_SETHIDE) {    // hash intv1, flag plain
                int hash=(b[0]&255)<<8|(b[1]&255)|(b[2]&255)<<24|(b[3]&255)<<16;
                return "IF_SETHIDE "+(hash>>>16)+":"+(hash&65535)+(b[4]==0?" shown":" hidden");
            }
            return null;
        }
        public void close() { World.removeNative950Player(player); channel.finishAndReleaseAll(); }
    }

    private static void require(boolean condition,String message){if(!condition)throw new IllegalStateException(message);}
}
