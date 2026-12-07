package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.World;
import com.rs.game.WorldTile;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.content.shops.ShopViewer;
import com.rs.network.modern.Native950GameTransport;
import com.rs.network.modern.Native950Isaac;
import com.rs.network.protocol.modern950.Native950Packets;
import com.rs.network.protocol.modern950.Native950Protocol.ServerPacket;
import com.rs.utils.data.parsers.misc.ShopsDataParser;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import io.netty.channel.embedded.EmbeddedChannel;
import io.netty.util.ReferenceCountUtil;
import java.io.OutputStream;
import java.io.PrintStream;
import java.lang.reflect.Field;
import java.nio.ByteBuffer;
import java.nio.charset.Charset;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.TimeUnit;

/**
 * Round 7 stream "uifix": the four live defects of 22 Sep 2026, each driven through real encrypted client
 * inputs and real engine ticks, with every server frame decoded independently of the code under test. Written
 * only against classes that exist on the 1d5f4a1 baseline, so the same source compiles there and names each
 * defect failing. Every block prints PASS or FAIL; the program exits non-zero if any block fails.
 *
 * <ul>
 * <li>U1 a skybox row the cache can show (enum 15005 row 5 "Menaphos (Desert)") sends ENVIRONMENT_OVERRIDE
 * with bit 15 = sky texture 13803 and bit 16 = skybox config 106 (+ the 8 bytes the client's reader skips),
 * decoded field by field in the order of the client's parser 0x1404025A0.</li>
 * <li>U2 row 3 "Midday" sends 148/13612; a skybox row and a filter row with no derived override answer that
 * they are not available and leave (or restore) the map's own sky.</li>
 * <li>U3 the ;;nxt sky lighting and the skybox share the one override instead of replacing each other.</li>
 * <li>U5 (repair) skybox rows 4 Throne (98/13813), 7 Goshima (93/13812), 11 Shattered Worlds (104, texture
 * unsent) and 12 Paterdomus (163/13810) each send their override.</li>
 * <li>U6 (repair) filter rows 15 Greyscale, 14 Colour Invert and 5 Goshima send bit 17, the first colour-remap
 * slot (u16 sprite + f32 weight: 16903/1.0, 16902/1.0, 28655/0.70) in the same override as the chosen skybox;
 * "Clear filter" drops bit 17 and keeps the skybox.</li>
 * <li>U4 the chosen skybox and filter are sent again after a full save and relogin, and after a map rebuild.</li>
 * <li>S1 opening Bob's Brilliant Axes (encrypted Trade on Bob) writes none of the 910 packets the live log
 * dropped (scripts 8862, 7808, 8178, 1364, 150, varcstr 2360) and titles the window through script 8420.</li>
 * <li>S2 the window's X (IF_BUTTON1 on 1265:217) closes the shop; S3 after a CloseModalAction it is consumed
 * quietly instead of printing "Unrouted interface action 1265:217".</li>
 * <li>S4 a specialist store refuses an item it does not list (an Attack potion at Bob's) with the refusal line,
 * and S5 still buys an item it lists.</li>
 * </ul>
 * No listener, no authentication; the relogin save goes to a temporary directory.
 */
public final class Native950UiFixAcceptance {
    static int checks, inputs, frames, failures;
    static final List<String> results = new ArrayList<String>();
    static final StringBuilder LOG = new StringBuilder();
    static final Charset CP1252 = Charset.forName("windows-1252");
    static final String NOT_BOUGHT = "You can't sell this item to this shop.";
    static final int BOB = 519, BOBS_STORE = 2019, ATTACK_POTION = 121, IRON_PICKAXE = 1267;
    static Native950NpcView view;

    interface Block<F> { void run(F f) throws Exception; }

    static void check(boolean ok, String why) { checks++; if (!ok) throw new AssertionError(why); }

    public static void main(String[] args) throws Exception {
        if (args.length != 1) throw new IllegalArgumentException("Usage: Native950UiFixAcceptance <950-cache>");
        System.setProperty(Native950World.SPAWNS_PROPERTY, "false");
        System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY, "false");
        final PrintStream console = System.out;
        System.setOut(new PrintStream(new OutputStream() {
            @Override public void write(int b) { console.write(b); synchronized (LOG) { LOG.append((char) (b & 255)); } }
        }, true));
        Cache.initFlatReadOnly(Paths.get(args[0]));
        Native950Shops.verifyCacheBindings();
        Native950World.getInstance().execute(() -> {
            ShopsDataParser.init();
            com.rs.Scanner.scan();
            sessionBlocks();
            shopBlocks();
            return null;
        }).get(600, TimeUnit.SECONDS);
        for (String line : results) System.out.println(line);
        System.out.println((failures == 0 ? "PASS" : "FAIL") + " uifix: " + (results.size() - failures) + " of " + results.size()
                + " blocks pass, " + checks + " checks, " + inputs + " encrypted inputs, " + frames + " decoded frames");
        System.out.println("LIMIT: proves the frames the client needs, not the drawing. Enum 15005 rows 3, 4, 5, 7, 11 and 12"
                + " and enum 15006 rows 5, 14 and 15 have a cache-derived override; skybox rows 1, 2, 6 and 13 and the other"
                + " twelve filters are answered, not shown.");
        System.exit(failures == 0 ? 0 : 1);
    }

    static <F> void block(F f, String name, Block<F> b) {
        try { b.run(f); results.add("PASS: " + name); }
        catch (Throwable failure) { failures++; results.add("FAIL: " + name + " -- " + failure); failure.printStackTrace(System.out); }
    }

    static String logSince(int mark) { synchronized (LOG) { return LOG.substring(Math.min(mark, LOG.length())); } }
    static int logMark() { synchronized (LOG) { return LOG.length(); } }

    // ============================================================================================ skybox

    static void sessionBlocks() throws Exception {
        Path directory = Files.createTempDirectory("950-uifix-acceptance-");
        try (SessionFixture f = new SessionFixture("uifix-sky", directory)) {
            f.player.getAppearence().setMale(true);
            block(f, "U1 skybox row 5 (Menaphos (Desert)) sends ENVIRONMENT_OVERRIDE sky texture 13803 + skybox 106", Native950UiFixAcceptance::skyRow);
            block(f, "U2 Midday sends 148/13612; an underived skybox row and an underived filter are answered and leave the map sky", Native950UiFixAcceptance::otherRows);
            block(f, "U3 the ;;nxt sky lighting and the chosen skybox travel in one override", Native950UiFixAcceptance::composed);
            block(f, "U5 skybox rows 4 Throne, 7 Goshima, 11 Shattered Worlds and 12 Paterdomus send their override", Native950UiFixAcceptance::moreRows);
            block(f, "U6 filters Greyscale, Colour Invert and Goshima send colour remap 16903/16902/28655 with the skybox", Native950UiFixAcceptance::filters);
            block(f, "U4a ticking \"apply saved data on login\" (623:67) sets 42885", Native950UiFixAcceptance::applyOnLogin);
        }
        try (SessionFixture f = new SessionFixture("uifix-sky", directory)) {
            block(f, "U4 the chosen skybox and filter are sent again after a save and relogin, and after a map rebuild", Native950UiFixAcceptance::relog);
            block(f, "U4b unticking \"apply saved data on login\" clears 42885", Native950UiFixAcceptance::applyOnLoginOff);
        }
        try (SessionFixture f = new SessionFixture("uifix-sky", directory)) {
            block(f, "U4c without \"apply saved data on login\" a relogin starts on the map sky (wiki: only saved data loads at login)", Native950UiFixAcceptance::relogWithoutApply);
        }
    }

    static void skyRow(SessionFixture f) {
        f.click(1465, 11, -1, -1, 4);
        check(f.opened(1477, 731, 623), "op 4 opens Skybox and filters");
        f.click(623, 43, -1, -1, 1);
        f.click(623, 37, 5, -1, 1);
        check(f.lastVarbit(28041) == 5, "row 5 is recorded in varbit 28041");
        Env e = f.lastEnvironmentSoon();
        check(e != null, "choosing skybox row 5 sends ENVIRONMENT_OVERRIDE (the client draws nothing from varbit 28041)");
        check(e.mask == ((1L << 15) | (1L << 16)), "the override selects bits 15 and 16 only, mask 0x" + Long.toHexString(e.mask));
        check(e.skyTexture == 13803 && e.skybox == 106, "sky texture 13803 and skybox 106 (Menaphos' own map environment), got "
                + e.skyTexture + "/" + e.skybox);
        System.out.println("PASS U1: row 5 -> ENVIRONMENT_OVERRIDE mask 0x18000, texture 13803, skybox 106, transition " + e.transition);
    }

    static void otherRows(SessionFixture f) {
        f.click(623, 37, 3, -1, 1);
        Env midday = f.lastEnvironmentSoon();
        check(midday != null && midday.skybox == 148 && midday.skyTexture == 13612, "row 3 Midday sends Taverley's skybox 148 / texture 13612");
        f.click(623, 37, 1, -1, 1);
        check(f.lastVarbit(28041) == 1, "row 1 (Dusk) is recorded");
        check(f.messages().contains("This skybox is not available on this server yet."), "row 1 answers that it cannot be shown, got " + f.messages());
        Env cleared = f.lastEnvironmentSoon();
        check(cleared != null && cleared.mask == 0, "leaving Midday for an underived row clears the override (map sky back)");
        f.click(623, 45, -1, -1, 1);
        f.click(623, 37, 3, -1, 1);
        check(f.lastVarbit(42883) == 3, "filter row 3 (Magic Toad) is recorded");
        check(f.messages().contains("This filter is not available on this server yet."), "an underived filter answers that it cannot be shown, got " + f.messages());
        check(f.lastEnvironment() == null, "an underived filter sends no override");
        f.click(623, 43, -1, -1, 1);
        f.click(623, 37, 5, -1, 1);
        Env back = f.lastEnvironmentSoon();
        check(back != null && back.skybox == 106 && back.remap == -1, "row 5 again sends skybox 106, no colour remap");
        System.out.println("PASS U2: Midday 148/13612; Dusk answered + cleared; Magic Toad answered, no override; Menaphos again");
    }

    static void moreRows(SessionFixture f) {
        if (!Native950SkyboxUi.isOpen(f.player)) f.click(1465, 11, -1, -1, 4);
        f.click(623, 43, -1, -1, 1);
        int[][] rows = {{4, 98, 13813}, {7, 93, 13812}, {11, 104, -1}, {12, 163, 13810}};
        String[] names = {"Throne", "Goshima", "Shattered Worlds", "Paterdomus"};
        StringBuilder seen = new StringBuilder();
        for (int i = 0; i < rows.length; i++) {
            int row = rows[i][0], skybox = rows[i][1], texture = rows[i][2];
            f.click(623, 37, row, -1, 1);
            check(f.lastVarbit(28041) == row, "row " + row + " (" + names[i] + ") is recorded");
            check(!f.messages().contains("This skybox is not available on this server yet."), "row " + row + " (" + names[i] + ") is not refused");
            Env e = f.lastEnvironmentSoon();
            check(e != null, "choosing skybox row " + row + " (" + names[i] + ") sends ENVIRONMENT_OVERRIDE");
            long mask = (1L << 16) | (texture >= 0 ? 1L << 15 : 0);
            check(e.mask == mask, names[i] + ": mask 0x" + Long.toHexString(mask) + ", got 0x" + Long.toHexString(e.mask));
            check(e.skybox == skybox && e.skyTexture == texture, names[i] + ": skybox " + skybox + " / texture " + texture
                    + ", got " + e.skybox + "/" + e.skyTexture);
            seen.append(i == 0 ? "" : ", ").append(names[i]).append(' ').append(e.skybox).append('/').append(e.skyTexture);
        }
        f.click(623, 37, 5, -1, 1);
        Env back = f.lastEnvironmentSoon();
        check(back != null && back.skybox == 106 && back.skyTexture == 13803, "Menaphos again");
        System.out.println("PASS U5: " + seen + " (-1 = texture not sent)");
    }

    static void filters(SessionFixture f) {
        if (!Native950SkyboxUi.isOpen(f.player)) f.click(1465, 11, -1, -1, 4);
        f.click(623, 45, -1, -1, 1);
        check(f.lastVarbit(42884) == 1, "the Filters tab is selected");
        int[][] rows = {{15, 16903, 1000}, {14, 16902, 1000}, {5, 28655, 700}};
        String[] names = {"Greyscale", "Colour Invert", "Goshima"};
        StringBuilder seen = new StringBuilder();
        for (int i = 0; i < rows.length; i++) {
            int row = rows[i][0], sprite = rows[i][1], weight = rows[i][2];
            f.click(623, 37, row, -1, 1);
            check(f.lastVarbit(42883) == row, "filter row " + row + " (" + names[i] + ") is recorded");
            check(!f.messages().contains("This filter is not available on this server yet."), names[i] + " is not refused");
            Env e = f.lastEnvironmentSoon();
            check(e != null, "choosing filter row " + row + " (" + names[i] + ") sends ENVIRONMENT_OVERRIDE (the client draws nothing from varbit 42883)");
            check(e.mask == ((1L << 15) | (1L << 16) | (1L << 17)), names[i] + ": the filter travels with the chosen skybox, mask 0x" + Long.toHexString(e.mask));
            check(e.skybox == 106 && e.skyTexture == 13803, names[i] + ": Menaphos' sky is kept");
            check(e.remap == sprite && Math.round(e.remapWeight * 1000) == weight, names[i] + ": bit 17 (first colour-remap slot) = sprite " + sprite
                    + " weight " + weight / 1000f + ", got " + e.remap + "/" + e.remapWeight);
            seen.append(i == 0 ? "" : ", ").append(names[i]).append(' ').append(e.remap).append('@').append(e.remapWeight);
        }
        f.click(623, 37, 0, -1, 1);
        Env cleared = f.lastEnvironmentSoon();
        check(cleared != null && cleared.mask == ((1L << 15) | (1L << 16)) && cleared.remap == -1 && cleared.skybox == 106,
                "Clear filter drops bit 17 and keeps the skybox");
        f.click(623, 37, 15, -1, 1);
        Env grey = f.lastEnvironmentSoon();
        check(grey != null && grey.remap == 16903, "Greyscale again (kept for the relogin block)");
        System.out.println("PASS U6: " + seen + "; Clear filter keeps skybox 106 without bit 17");
    }

    static void composed(SessionFixture f) {
        f.output.clear();
        String reply = Native950Environment.command(f.player, new String[] {"dusk"});
        f.drain();
        Env e = f.lastEnvironment();
        if (e == null) { f.tick(1); e = f.lastEnvironment(); }
        check(reply != null && e != null, "the ;;nxt sky dusk lighting is sent (" + reply + ")");
        check(e.mask == (0xc3L | (1L << 15) | (1L << 16)), "the lighting keeps the chosen skybox in the same override, mask 0x" + Long.toHexString(e.mask));
        check(e.skybox == 106 && e.skyTexture == 13803 && e.sun >= 0 && e.fog >= 0, "sun/fog and skybox 106 together");
        f.output.clear();
        Native950Environment.command(f.player, new String[] {"default"});
        f.drain();
        Env back = f.lastEnvironment();
        if (back == null) { f.tick(1); back = f.lastEnvironment(); }
        check(back != null && back.mask == ((1L << 15) | (1L << 16)) && back.skybox == 106, "map lighting restored, skybox kept");
        System.out.println("PASS U3: lighting + skybox mask 0x" + Long.toHexString(e.mask) + ", then skybox alone");
    }

    /** r7 integration: the wiki loads a saved skybox at login only when "apply saved data on login" is ticked. */
    static void applyOnLogin(SessionFixture f) {
        f.click(623, 67, -1, -1, 1);
        check(f.lastVarbit(42885) == 1, "623:67 ticks apply saved data on login (42885 = 1)");
        System.out.println("PASS U4a: apply saved data on login ticked");
    }

    static void applyOnLoginOff(SessionFixture f) {
        f.click(1465, 11, -1, -1, 4);
        check(f.opened(1477, 731, 623), "op 4 reopens Skybox and filters after the relogin");
        f.click(623, 67, -1, -1, 1);
        check(f.lastVarbit(42885) == 0, "623:67 unticks apply saved data on login (42885 = 0)");
        System.out.println("PASS U4b: apply saved data on login unticked");
    }

    static void relogWithoutApply(SessionFixture f) {
        List<Frame> seen = new ArrayList<Frame>(f.boot);
        Player p = f.player;
        World.updateEntityRegion(p); p.loadMapRegions(); p.setClientHasLoadedMapRegion();
        f.tick(1); seen.addAll(f.output);
        Env e = lastEnvironment(seen);
        check(e == null || (e.skybox != 106 && e.remap != 16903), "without apply-on-login the relogin sends no saved skybox or filter, got "
                + (e == null ? "none" : e.skybox + "/" + e.remap));
        check(Native950SkyboxUi.value(p, 28041) == 0 && Native950SkyboxUi.value(p, 42883) == 0, "the session starts on the map sky (28041 = 0, 42883 = 0)");
        System.out.println("PASS U4c: no apply-on-login -> the relogin starts on the map's own sky");
    }

    static void relog(SessionFixture f) {
        List<Frame> seen = new ArrayList<Frame>(f.boot);
        Player p = f.player;
        World.updateEntityRegion(p); p.loadMapRegions(); p.setClientHasLoadedMapRegion(); // the world thread's region, as live
        f.tick(1); seen.addAll(f.output);
        Env e = lastEnvironment(seen);
        check(e != null && e.skybox == 106 && e.skyTexture == 13803, "relogin sends the saved skybox row 5 again (skybox 106 / texture 13803)");
        check(e.remap == 16903 && e.remapWeight == 1f, "relogin sends the saved Greyscale filter again (colour remap 16903 / 1.0), got " + e.remap);
        f.player.setNextWorldTile(new WorldTile(2895, 3440, 0));
        f.tick(3);
        Env again = f.lastEnvironment();
        check(again != null && again.skybox == 106 && again.remap == 16903, "a map rebuild (teleport to Taverley) sends both again");
        System.out.println("PASS U4: relogin and rebuild resend skybox 106 and colour remap 16903");
    }

    // ============================================================================================== shop

    static void shopBlocks() throws Exception {
        try (RouterFixture f = new RouterFixture()) {
            view = new Native950NpcView(null, null);
            Field nf = Native950Interactions.class.getDeclaredField("npcView"); nf.setAccessible(true); nf.set(f.input, view);
            block(f, "S1 Bob's opens without the 910 script/varc writes and titles itself through script 8420", Native950UiFixAcceptance::shopOpen);
            block(f, "S2 the window X (IF_BUTTON1 1265:217) closes the shop", Native950UiFixAcceptance::shopX);
            block(f, "S3 1265:217 after a CloseModalAction is consumed, not reported unrouted", Native950UiFixAcceptance::shopXAfterClose);
            block(f, "S4 a specialist store refuses an unlisted item (Attack potion at Bob's)", Native950UiFixAcceptance::specialistRefusal);
            block(f, "S5 a specialist store still buys an item it lists (Iron pickaxe at Bob's)", Native950UiFixAcceptance::specialistBuys);
            view.close();
        }
    }

    static void reset(RouterFixture f) {
        Player p = f.player;
        p.getControlerManager().forceStop(); p.unlock(); p.closeInterfaces();
        f.clear(); p.setMoneyPouchValue(0); f.drain(); f.output.clear();
        Native950ShopStock.reset();
    }

    static ShopViewer openBobs(RouterFixture f) {
        check(ShopsDataParser.openShop(f.player, BOBS_STORE), "Bob's Brilliant Axes opens");
        f.drain();
        ShopViewer shop = Native950ShopUi.viewing(f.player);
        check(shop != null, "Bob's is on screen");
        return shop;
    }

    static void shopOpen(RouterFixture f) {
        reset(f);
        Player p = f.player;
        Native950PacketDispatcher dispatcher = (Native950PacketDispatcher) p.getPackets();
        long runs = dispatcher.counters().dropped("sendRunScript"), execs = dispatcher.counters().dropped("sendExecuteScript"),
                options = dispatcher.counters().dropped("sendInterSetItemsOptionsScript"), strings = dispatcher.counters().dropped("sendGlobalString");
        NPC bob = f.place(BOB);
        int mark = logMark();
        try {
            int option = Native950Shops.option(BOB);
            check(option >= 1, "Bob has a Trade slot");
            f.output.clear();
            f.npcClick(bob, option);
            check(Native950ShopUi.viewing(p) != null, "Trade on Bob opens his shop");
            String log = logSince(mark);
            for (String dropped : new String[] {"Dropped sendRunScript(8862", "Dropped sendExecuteScript(7808", "Dropped sendExecuteScript(8178",
                    "Dropped sendExecuteScript(1364", "Dropped sendInterSetItemsOptionsScript(150", "Dropped sendGlobalString(2360"})
                check(!log.contains(dropped), "opening the shop no longer writes (and has refused) " + dropped.substring(8) + "...)");
            check(dispatcher.counters().dropped("sendRunScript") == runs && dispatcher.counters().dropped("sendExecuteScript") == execs
                    && dispatcher.counters().dropped("sendInterSetItemsOptionsScript") == options
                    && dispatcher.counters().dropped("sendGlobalString") == strings, "no script or client-string write was dropped");
            for (Frame fr : f.output) if (fr.kind == ServerPacket.RUNCLIENTSCRIPT) {
                int script = script(fr.body);
                check(script != 8862 && script != 7808 && script != 8178 && script != 1364 && script != 150,
                        "script " + script + " reached the wire (7808 would open the RuneScape Wiki in the player's browser)");
            }
            boolean titled = false;
            for (Frame fr : f.output) if (fr.kind == ServerPacket.RUNCLIENTSCRIPT && script(fr.body) == 8420)
                titled |= scriptStrings(fr.body).contains("Bob's Brilliant Axes");
            check(titled, "the frame builder 8420 carries the title \"Bob's Brilliant Axes\"");
            System.out.println("PASS S1: no 8862/7808/8178/1364/150/2360 writes; 8420 titles the window \"Bob's Brilliant Axes\"");
        } finally {
            World.removeNative950Npc(bob);
            reset(f);
        }
    }

    static void shopX(RouterFixture f) {
        reset(f);
        openBobs(f);
        int mark = logMark();
        f.output.clear();
        f.button(1265, 217, 1, -1, -1);
        check(Native950ShopUi.viewing(f.player) == null, "the X closed the shop (it stayed open)");
        check(!f.player.getInterfaceManager().containsInterface(1265), "1265 is no longer registered");
        check(!logSince(mark).contains("Unrouted interface action 1265:217"), "1265:217 was claimed");
        check(!logSince(mark).contains("Dropped sendRunScript(8862"), "closing writes no 910 tab unlock");
        System.out.println("PASS S2: IF_BUTTON1 1265:217 closes Bob's");
    }

    static void shopXAfterClose(RouterFixture f) throws Exception {
        reset(f);
        openBobs(f);
        Thread.sleep(1600); // past the 1.5 s settle window the shop gives a CloseModalAction
        f.closeModal();
        check(Native950ShopUi.viewing(f.player) == null, "the CloseModalAction closed the shop");
        int mark = logMark();
        f.button(1265, 217, 1, -1, -1);
        check(!logSince(mark).contains("Unrouted interface action 1265:217"), "the X's own IF_BUTTON1 after the close is consumed quietly");
        System.out.println("PASS S3: CloseModalAction then 1265:217 - no unrouted line");
    }

    static void specialistRefusal(RouterFixture f) {
        reset(f);
        f.give(ATTACK_POTION, 1);
        openBobs(f);
        f.button(1265, 32, 1, -1, -1);                                   // Sell tab
        int slot = f.slot(ATTACK_POTION);
        f.output.clear();
        f.button(1265, 20, 3, slot, ATTACK_POTION);                      // Sell 5, as the live log
        check(f.amount(ATTACK_POTION) == 1 && f.money() == 0, "the Attack potion stays and no coins arrive");
        check(f.messages().contains(NOT_BOUGHT), "the refusal reads \"" + NOT_BOUGHT + "\", got " + f.messages());
        f.output.clear();
        f.button(1265, 20, 2, slot, ATTACK_POTION);                      // Sell 1
        check(f.amount(ATTACK_POTION) == 1 && f.messages().contains(NOT_BOUGHT), "Sell 1 is refused the same way");
        System.out.println("PASS S4: Bob's refuses the Attack potion: " + NOT_BOUGHT);
    }

    static void specialistBuys(RouterFixture f) {
        reset(f);
        f.give(IRON_PICKAXE, 1);
        openBobs(f);
        f.button(1265, 32, 1, -1, -1);
        f.button(1265, 20, 2, f.slot(IRON_PICKAXE), IRON_PICKAXE);
        check(f.amount(IRON_PICKAXE) == 0 && f.money() > 0, "the listed Iron pickaxe is bought (coins " + f.money() + ")");
        System.out.println("PASS S5: Bob's buys the Iron pickaxe it lists for " + f.money() + " coins");
    }

    // ============================================================================================ decoding

    static final class Frame {
        final ServerPacket kind; final byte[] body;
        Frame(ServerPacket kind, byte[] body) { this.kind = kind; this.body = body; }
    }

    /** ENVIRONMENT_OVERRIDE decoded in the order of the client's parser 0x1404025A0 (bits this server may send). */
    static final class Env { long mask; int sun = -1, fog = -1, fogDepth = -1, skyTexture = -1, skybox = -1, remap = -1, transition; float ambient, remapWeight; }

    static Env environment(byte[] body) {
        ByteBuffer b = ByteBuffer.wrap(body);
        Env e = new Env();
        e.mask = b.getLong();
        long known = 0xc3L | (1L << 15) | (1L << 16) | (1L << 17);
        check((e.mask & ~known) == 0, "override selects only decodable bits, mask 0x" + Long.toHexString(e.mask));
        if ((e.mask & 1) != 0) e.sun = b.getInt();
        if ((e.mask & 2) != 0) e.ambient = b.getFloat();
        if ((e.mask & 0x40) != 0) e.fog = b.getInt();
        if ((e.mask & 0x80) != 0) e.fogDepth = b.getShort() & 0xffff;
        if ((e.mask & (1L << 15)) != 0) e.skyTexture = b.getShort() & 0xffff;
        if ((e.mask & (1L << 16)) != 0) { e.skybox = b.getShort() & 0xffff; check(b.getLong() == 0, "the 8 bytes after the skybox (skipped by 0x140402B86) are zero"); }
        // Bits 17-19: loop 0x140402B90, u16 colour-remap id then big-endian f32 weight, one slot each.
        if ((e.mask & (1L << 17)) != 0) { e.remap = b.getShort() & 0xffff; e.remapWeight = b.getFloat(); }
        e.transition = b.getShort() & 0xffff;
        check(!b.hasRemaining(), "override consumed exactly (" + b.remaining() + " bytes left)");
        return e;
    }

    static Env lastEnvironment(List<Frame> list) {
        for (int i = list.size() - 1; i >= 0; i--) if (list.get(i).kind == ServerPacket.ENVIRONMENT_OVERRIDE) return environment(list.get(i).body);
        return null;
    }

    /** RUNCLIENTSCRIPT: type letters, 0, arguments last-first, then the script id. */
    static int script(byte[] b) { int n = b.length; return (b[n - 4] & 255) << 24 | (b[n - 3] & 255) << 16 | (b[n - 2] & 255) << 8 | (b[n - 1] & 255); }

    static List<String> scriptStrings(byte[] b) {
        List<String> out = new ArrayList<String>();
        int types = 0; while (b[types] != 0) types++;
        int at = types + 1;
        for (int i = types - 1; i >= 0; i--) {
            if (b[i] == 's') { int end = at; while (b[end] != 0) end++; out.add(new String(b, at, end - at, CP1252)); at = end + 1; }
            else at += 4;
        }
        return out;
    }

    abstract static class Wire {
        final List<Frame> output = new ArrayList<Frame>();
        abstract EmbeddedChannel channel();
        abstract Native950Isaac serverCipher();
        abstract Native950GameTransport transport();

        void drain() {
            EmbeddedChannel channel = channel();
            channel.flush(); channel.runPendingTasks(); Object message;
            while ((message = channel.readOutbound()) != null) try {
                ByteBuf b = (ByteBuf) message;
                while (b.isReadable()) {
                    int opcode = (b.readUnsignedByte() - serverCipher().getAsInt()) & 255;
                    if (opcode >= 128) opcode = ((opcode - 128) << 8) | ((b.readUnsignedByte() - serverCipher().getAsInt()) & 255);
                    ServerPacket kind = null;
                    for (ServerPacket row : ServerPacket.values()) if (row.opcode() == opcode) { kind = row; break; }
                    check(kind != null, "known 950 output opcode " + opcode);
                    int length = kind.size();
                    if (length == -1) length = b.readUnsignedByte(); else if (length == -2) length = b.readUnsignedShort();
                    check(length >= 0 && length <= b.readableBytes(), "exact frame boundary for " + kind);
                    byte[] body = new byte[length]; b.readBytes(body); output.add(new Frame(kind, body)); frames++;
                }
            } finally { ReferenceCountUtil.release(message); }
            channel.checkException();
            check(channel.isActive() && transport().terminalFailure() == null, "transport stays synchronised");
        }
        Env lastEnvironment() { return Native950UiFixAcceptance.lastEnvironment(output); }
        int lastVarbit(int id) {
            for (int i = output.size() - 1; i >= 0; i--) {
                Frame f = output.get(i); byte[] b = f.body;
                if (f.kind == ServerPacket.VARBIT_SMALL && b.length == 3 && ((b[1] & 255) | (b[2] & 255) << 8) == id) return (b[0] - 128) & 255;
                if (f.kind == ServerPacket.VARBIT_LARGE && b.length == 6 && ((b[4] & 255) | (b[5] & 255) << 8) == id)
                    return (b[0] & 255) << 24 | (b[1] & 255) << 16 | (b[2] & 255) << 8 | (b[3] & 255);
            }
            return -1;
        }
        List<String> messages() {
            List<String> out = new ArrayList<String>();
            for (Frame f : output) {
                if (f.kind != ServerPacket.MESSAGE_GAME || f.body.length < 7) continue;
                int at = (f.body[0] & 128) != 0 ? 2 : 1;
                at += 4; int flags = f.body[at++] & 255;
                if ((flags & 1) != 0) while (f.body[at++] != 0) { }
                if ((flags & 2) != 0) while (f.body[at++] != 0) { }
                int end = at; while (end < f.body.length && f.body[end] != 0) end++;
                out.add(new String(f.body, at, end - at, CP1252));
            }
            return out;
        }
        boolean opened(int parent, int component, int interfaceId) {
            int hash = (parent << 16) | component;
            for (Frame f : output) {
                if (f.kind != ServerPacket.IF_OPENSUB || f.body.length < 23) continue;
                int written = (f.body[0] & 255) << 24 | (f.body[1] & 255) << 16 | (f.body[2] & 255) << 8 | (f.body[3] & 255);
                int id = ((f.body[17] & 255) << 8) | ((f.body[16] - 128) & 255);
                if (written == hash && id == interfaceId) return true;
            }
            return false;
        }
    }

    /** A real native session (the Native950SystemsUiAcceptance pattern): login bootstrap, input, ticks, save and close. */
    static final class SessionFixture extends Wire implements AutoCloseable {
        final int[] seed = {41, 29, 17, 3};
        final Native950Isaac clientCipher = new Native950Isaac(seed), outCipher = new Native950Isaac(seed);
        final Native950GameTransport transport = new Native950GameTransport(new Native950Isaac(seed), new Native950Isaac(seed), Thread.currentThread(), 256, 128);
        final EmbeddedChannel channel = new EmbeddedChannel(transport);
        final Player player; final Native950Session session; final Native950EntityFrames encoder = new Native950EntityFrames();
        final List<Frame> boot;
        boolean closed;

        SessionFixture(String name, Path directory) throws Exception {
            Native950SaveStore store = new Native950SaveStore(directory);
            Native950Save saved = store.load(name);
            player = Player.createNative950(name, new WorldTile(3217, 3258, 0), channel);
            World.addNative950Player(player, 1); Native950World.installVarpSink(player);
            Native950ItemCatalog catalog = new Native950ItemCatalog(Collections.<Native950ItemCatalog.Entry>emptyList()).withLegacyDrops();
            Native950Content.BankUi bank = new Native950Content.BankUi(517, 201, 15, 317, 39, new int[11], new int[11], Collections.emptyList(), Collections.emptyList());
            Native950World.SceneConfig scene = new Native950World.SceneConfig(player.getX(), player.getY(), 0, 1, 5, 0, 0, 0);
            session = new Native950Session(player, channel, transport, scene, new Native950Content(catalog, bank), store, saved, null);
            session.initialAppearance(null);
            for (Native950Packets.Packet packet : encoder.admit(player, scene, Collections.singletonList(player))) channel.write(packet);
            List<Native950Packets.Packet> bootstrap = Arrays.asList(Native950Packets.openTop(1477),
                    Native950Packets.openSub(1477, 104, 1473, true), Native950Packets.openSub(1477, 115, 1462, true));
            Native950World.mirrorBootstrapInterfaces(player, bootstrap);
            for (Native950Packets.Packet packet : bootstrap) channel.write(packet);
            session.ready(encoder);
            drain();
            boot = new ArrayList<Frame>(output);
            output.clear();
        }
        @Override EmbeddedChannel channel() { return channel; }
        @Override Native950Isaac serverCipher() { return outCipher; }
        @Override Native950GameTransport transport() { return transport; }

        void click(int face, int component, int slot, int item, int option) {
            int[] opcodes = {18, 122, 89, 100, 81, 126, 49, 66, 31, 59};
            output.clear();
            int hash = (face << 16) | component;
            ByteBuf body = Unpooled.buffer(10);
            body.writeByte((opcodes[option - 1] + clientCipher.getAsInt()) & 255);
            body.writeMedium(item);
            body.writeByte(hash >>> 16); body.writeByte(hash >>> 24); body.writeByte(hash); body.writeByte(hash >>> 8);
            body.writeShort(slot);
            channel.writeInbound(body); channel.runPendingTasks();
            long before = session.snapshot().actionsDrained;
            session.tickInput(); inputs++;
            check(session.snapshot().actionsDrained == before + 1, "one encrypted session input decoded");
            drain();
        }
        /** The override the last click produced, now or on the next engine tick. */
        Env lastEnvironmentSoon() {
            Env now = lastEnvironment();
            if (now != null) return now;
            List<Frame> keep = new ArrayList<Frame>(output);
            tick(1);
            Env later = lastEnvironment();
            List<Frame> ticked = new ArrayList<Frame>(output);
            output.clear(); output.addAll(keep); output.addAll(ticked);
            return later;
        }
        void tick(int count) {
            output.clear();
            for (int i = 0; i < count; i++) { session.tickInput(); session.tickMove();
                List<Player> characters = Collections.singletonList(player);
                encoder.beginFrames(characters); session.tickFrame(encoder, Collections.<NPC>emptyList(), characters); session.tickEnd();
                player.resetMasks(); drain(); }
        }
        @Override public void close() { if (closed) return; closed = true; session.close(); encoder.release(player); channel.finishAndReleaseAll(); }
    }

    /** The router alone with an injected NPC view (the economy-regression pattern): shop screens and NPC clicks. */
    static final class RouterFixture extends Wire implements AutoCloseable {
        final int[] incoming = {9, 5, 0, 2}, outgoing = {59, 55, 50, 52};
        final Native950Isaac clientCipher = new Native950Isaac(incoming), cipher = new Native950Isaac(outgoing);
        final Native950GameTransport transport = new Native950GameTransport(new Native950Isaac(incoming), new Native950Isaac(outgoing), Thread.currentThread());
        final EmbeddedChannel channel = new EmbeddedChannel(transport);
        final Player player; final Native950Interactions input;

        RouterFixture() {
            player = Player.createNative950("uifix-shop", new WorldTile(3217, 3258, 0), channel);
            player.setActive(true); player.setRunning(true); Native950World.installVarpSink(player);
            World.addNative950Player(player, 1); World.updateEntityRegion(player); player.loadMapRegions(); player.setClientHasLoadedMapRegion();
            Native950ItemCatalog catalog = new Native950ItemCatalog(Collections.<Native950ItemCatalog.Entry>emptyList()).withLegacyDrops();
            Native950Content.BankUi bank = new Native950Content.BankUi(517, 201, 15, 317, 39, new int[11], new int[11], Collections.emptyList(), Collections.emptyList());
            input = new Native950Interactions(player, channel, new Native950Content(catalog, bank), null, null);
            for (int slot = 0; slot < 28; slot++) player.getInventory().items.set(slot, null);
            input.bootstrap(); drain(); output.clear();
        }
        @Override EmbeddedChannel channel() { return channel; }
        @Override Native950Isaac serverCipher() { return cipher; }
        @Override Native950GameTransport transport() { return transport; }

        void clear() { input.walking(); player.resetWalkSteps(); player.resetMasks(); for (int i = 0; i < 28; i++) player.getInventory().items.set(i, null); run(2); }
        void give(int id, int amount) { if (!Native950Skilling.giveItem(player, id, amount)) throw new AssertionError("cannot give " + id); }
        int amount(int id) { return player.getInventory().items.getNumberOf(id); }
        long money() { return (long) amount(995) + player.getMoneyPouchValue(); }
        int slot(int id) { int slot = player.getInventory().items.lookupSlot(id); if (slot < 0) throw new AssertionError("no " + id + " in the backpack"); return slot; }
        void run(int count) { for (int i = 0; i < count; i++) { input.beginTick(); player.processEntity(); player.processEntityUpdate(); input.afterMovement(); channel.write(Native950Packets.tickEnd()); drain(); player.resetMasks(); } }
        void send(ByteBuf bytes) { channel.writeInbound(bytes); channel.runPendingTasks(); if (transport.drainActions(input::handle) != 1) throw new AssertionError("encrypted input did not reach the router"); inputs++; drain(); }
        void button(int face, int component, int option, int slot, int item) {
            int[] codes = {18, 122, 89, 100, 81, 126, 49, 66, 31, 59}; int h = (face << 16) | component;
            ByteBuf b = Unpooled.buffer(10); b.writeByte((codes[option - 1] + clientCipher.getAsInt()) & 255); b.writeMedium(item);
            b.writeByte(h >>> 16); b.writeByte(h >>> 24); b.writeByte(h); b.writeByte(h >>> 8); b.writeShort(slot); send(b);
        }
        /** Client opcode 5, CloseModalAction. */
        void closeModal() { ByteBuf b = Unpooled.buffer(1); b.writeByte((5 + clientCipher.getAsInt()) & 255); send(b); }
        void npcClick(NPC n, int option) {
            int[] codes = {60, 92, 27, 107, 13}; ByteBuf b = Unpooled.buffer(4);
            b.writeByte((codes[option - 1] + clientCipher.getAsInt()) & 255); b.writeByte(0); b.writeByte(n.getIndex() >>> 8); b.writeByte(n.getIndex() + 128);
            send(b); run(3);
        }
        NPC place(int id) {
            NPC n = NPC.createNative950Diagnostic(id, new WorldTile(3218, 3258, 0));
            Native950World.getInstance().addAuthoredNpc(n, null, 0);
            player.setLocation(new WorldTile(3217, 3258, 0)); World.updateEntityRegion(player); player.resetMasks();
            view.synchronize(player, channel, 15, true); drain();
            return n;
        }
        public void close() { input.close(); World.removeNative950Player(player); channel.finishAndReleaseAll(); }
    }
}
