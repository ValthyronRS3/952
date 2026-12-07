package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.World;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.route.RouteFinder;
import com.rs.game.route.strategy.EntityStrategy;
import com.rs.network.modern.Native950GameTransport;
import com.rs.network.modern.Native950Isaac;
import com.rs.network.protocol.modern950.Native950Packets;
import com.rs.network.protocol.modern950.Native950Protocol.ServerPacket;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import io.netty.channel.embedded.EmbeddedChannel;
import io.netty.util.ReferenceCountUtil;
import java.io.OutputStream;
import java.io.PrintStream;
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
 * Round-6 stream "systemsui": every fix driven through the real encrypted 950 wire and real engine ticks, with
 * the emitted frames decoded independently. Deliberately written against identifiers that also exist on the
 * 029136b baseline (no reference to the classes this stream adds), so the same program compiles there and
 * shows each defect failing.
 *
 * <p>Covers: the world-map button's World Select / Skybox and filters / High Contrast ops, every route of
 * interface 623 and its persistence across a full disposable save and relogin (feature tag 22), Curtsy on
 * both ops for both genders, the Friends Chat / Clan replies, the D11 single full stop, the distinct unrouted
 * log line, the D14 hex preview, D10 (varp 10348 published at login, varbit 1899 following combat), and the
 * Makeover Mage, Hairdresser and Thessalia equipment rules from their transcripts. It creates no listener and
 * no account; saves go to a temporary directory.
 */
public final class Native950SystemsUiAcceptance {
    private static int checks, inputs, frames;
    private static final StringBuilder LOG = new StringBuilder();
    private static final Charset CP1252 = Charset.forName("windows-1252");

    private Native950SystemsUiAcceptance() { }

    private static void require(boolean ok, String why) { checks++; if (!ok) throw new AssertionError(why); }

    public static void main(String[] args) throws Exception {
        if (args.length != 1) throw new IllegalArgumentException("Usage: Native950SystemsUiAcceptance <950-cache>");
        require(NativeCacheVerification.isEnforced(), "Cache verification must stay enabled");
        System.setProperty(Native950World.SPAWNS_PROPERTY, "false");
        System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY, "false");
        final PrintStream console = System.out;
        System.setOut(new PrintStream(new OutputStream() {
            @Override public void write(int b) { console.write(b); synchronized (LOG) { LOG.append((char) (b & 255)); } }
        }, true));
        Cache.initFlatReadOnly(Paths.get(args[0]));
        Native950World.getInstance().execute(() -> { run(); return null; }).get(300, TimeUnit.SECONDS);
        System.out.println("PASS systemsui: " + checks + " checks, " + inputs + " encrypted inputs, " + frames
                + " decoded encrypted frames. World Select / Skybox and filters (623 on 1477:731) / High Contrast,"
                + " tabs, skybox and filter rows, locked rows, apply-on-login, movement and X close, tag-22 persistence"
                + " through a real save and relogin; Curtsy answered on both ops for both genders; Friends Chat and"
                + " Clan replies; one full stop on rejections; unrouted-action and 32-byte hex diagnostics; varp 10348"
                + " at login and varbit 1899 following combat; Makeover Mage and Hairdresser open with gear worn,"
                + " Thessalia speaks her transcript line.");
        System.out.println("LIMIT: proves frames and state, not drawing. Whether the client renders the chosen skybox,"
                + " filter or high contrast from the varbits needs the live client. Curtsy has no verified sequence and"
                + " is answered, not animated. The Social faces are mounted here by registration, not by the ribbon.");
    }

    /** -Dsystemsui.sections=a,b runs only the named sections (used to show each defect failing on the baseline). */
    private static boolean on(String section) {
        String only = System.getProperty("systemsui.sections");
        return only == null || Arrays.asList(only.split(",")).contains(section);
    }
    private static String log() { synchronized (LOG) { return LOG.toString(); } }
    private static int logMark() { synchronized (LOG) { return LOG.length(); } }
    private static String logSince(int mark) { synchronized (LOG) { return LOG.substring(mark); } }

    private static void run() throws Exception {
        Path directory = Files.createTempDirectory("950-systemsui-acceptance-");
        int loginMark = logMark();
        try (SessionFixture f = new SessionFixture("sysui-sky", directory)) {
            Player p = f.player;
            p.getAppearence().setMale(true);
            if (on("login")) loginVars(f, loginMark);
            if (on("combat")) combatFlag(f);
            if (on("fullstop")) fullStop(f);
            if (on("unrouted")) unrouted(f);
            if (on("map") || on("relog")) mapButton(f);
            if (on("skybox") || on("relog")) skyboxWindow(f);
            if (on("curtsy")) curtsy(f);
            if (on("social")) social(f);
            if (on("hex")) hexPreview(f);
        }
        if (!on("relog")) { makeovers(); return; }
        Native950Save saved = new Native950SaveStore(directory).load("sysui-sky");
        byte[] tag = saved == null ? null : saved.skillProgress().features().get(22);
        require(tag != null && tag.length == 69 && tag[0] == 1, "session close persisted the skybox settings in feature tag 22");
        try (SessionFixture f = new SessionFixture("sysui-sky", directory)) {
            require(f.bootVarbit(28041) == 5 && f.bootVarbit(42883) == 3 && f.bootVarbit(42885) == 1
                    && f.bootVarbit(55460) == 1, "relogin republishes skybox 5, filter 3, apply-on-login and high contrast");
            require(f.bootVarbit(42884) == -1, "the tab left at Skybox (0) is not rewritten at login");
            System.out.println("PASS: a full save and relogin republished skybox 5 (enum 15005 row 5 \"Menaphos (Desert)\"),"
                    + " filter 3 (enum 15006 row 3 \"Magic Toad\"), apply-on-login and high contrast");
        }
        makeovers();
    }

    // ---------------------------------------------------------------------------------------------------- login

    private static void loginVars(SessionFixture f, int loginMark) {
        String boot = logSince(loginMark);
        require(!boot.contains("Dropped sendConfig(10348"), "D10: login still drops varp 10348");
        require(f.bootVarp(10348) == 15, "D10: Het's Oasis masonry varp 10348 reaches the wire as 15 (varbits 50890-50893 cleared)");
        require(f.bootVarbit(1899) == 0, "D10: login publishes the exit menu's combat flag 1899 = 0");
        System.out.println("PASS: login publishes varp 10348 = 15 and varbit 1899 = 0; no 'Dropped sendConfig(10348' line");
    }

    private static void combatFlag(SessionFixture f) {
        Player p = f.player;
        int mark = logMark();
        p.setAttackedByDelay(com.rs.utils.Utils.currentTimeMillis());
        f.tick(1);
        require(f.lastVarbit(1899) == 1, "D10: varbit 1899 follows the 10-second combat window (script 2935 greys the exit menu)");
        require(Native950ExitUi.logoutRefusal(p) != null, "the logout refusal agrees with the greyed buttons");
        p.setAttackedByDelay(0); p.setAttackingDelay(0);
        f.tick(1);
        require(f.lastVarbit(1899) == 0, "D10: varbit 1899 clears when the combat window ends");
        require(!logSince(mark).contains("Dropped sendConfigByFile(1899"), "the legacy 1899 writer is no longer a dropped second owner");
        System.out.println("PASS: varbit 1899 is 1 inside the combat window and 0 after it, exactly when logout is refused");
    }

    // ---------------------------------------------------------------------------------------------- diagnostics

    private static void fullStop(SessionFixture f) {
        int slot = Native950MoneyPouchUi.slot();
        require(slot >= 0, "money pouch actor slot resolves from the cache");
        f.player.setMoneyPouchValue(0);
        f.click(1473, 9, slot, -1, 3);
        require(f.messages().contains("Your money pouch is empty."), "D11: the rejection reads exactly 'Your money pouch is empty.' (got "
                + f.messages() + ")");
        require(!f.messages().contains("Your money pouch is empty.."), "D11: no doubled full stop");
        System.out.println("PASS: D11 - an empty-pouch Withdraw reads 'Your money pouch is empty.' with one full stop");
    }

    private static void unrouted(SessionFixture f) {
        int mark = logMark();
        f.click(1850, 12, -1, -1, 1); // Hero > Achievements tab: still unported, so still unrouted
        require(logSince(mark).contains("Unrouted interface action 1850:12 option=1"),
                "a click no adapter claims prints a distinct 'Unrouted interface action' line");
        System.out.println("PASS: an unclaimed click prints 'Unrouted interface action 1850:12 option=1 ...'");
    }

    private static void hexPreview(SessionFixture f) {
        int mark = logMark();
        ByteBuf frame = Unpooled.buffer(5);
        frame.writeByte((35 + f.clientCipher.getAsInt()) & 255);
        frame.writeByte(0x0b); frame.writeByte(0xad); frame.writeByte(0xf0); frame.writeByte(0x0d);
        f.channel.writeInbound(frame); f.channel.runPendingTasks(); inputs++;
        f.drain();
        require(logSince(mark).contains("Unhandled native input opcode=35 bytes=4 hex=0badf00d"),
                "D14: an unhandled opcode is logged with a hex preview of its payload");
        System.out.println("PASS: D14 - unhandled opcode 35 logged as 'bytes=4 hex=0badf00d'");
    }

    // --------------------------------------------------------------------------------------- world-map button

    private static void mapButton(SessionFixture f) {
        f.click(1465, 11, -1, -1, 3);
        require(f.messages().contains("World 1 is the only local world currently available."), "op 3 World Select answers");
        f.click(1465, 11, -1, -1, 5);
        require(f.lastVarbit(55460) == 1, "op 5 Toggle High Contrast Mode sets varbit 55460");
        f.click(1465, 11, -1, -1, 5);
        require(f.lastVarbit(55460) == 0, "op 5 again clears varbit 55460");
        f.click(1465, 11, -1, -1, 5);
        require(f.lastVarbit(55460) == 1, "op 5 sets it again");
        System.out.println("PASS: 1465:11 op 3 answers World Select; op 5 toggles High Contrast varbit 55460");
    }

    private static void skyboxWindow(SessionFixture f) throws Exception {
        Player p = f.player;
        f.click(1465, 11, -1, -1, 4);
        require(f.opened(1477, 731, 623), "op 4 opens Skybox and filters (623) on the overlay slot 1477:731");
        require(f.hidden(1477, 729) == Boolean.FALSE, "the overlay wrapper 1477:729 is shown");
        require(p.getInterfaceManager().getInterfaceParentId(623) == ((1477 << 16) | 731), "623 is registered on 1477:731");
        f.click(623, 45, -1, -1, 1);
        require(f.lastVarbit(42884) == 1, "the Filters tab (623:45) selects tab 1");
        f.click(623, 37, 3, -1, 1);
        require(f.lastVarbit(42883) == 3, "filter row 3 (enum 15006 'Magic Toad') is chosen");
        f.click(623, 43, -1, -1, 1);
        require(f.lastVarbit(42884) == 0, "the Skybox tab (623:43) selects tab 0");
        f.click(623, 37, 5, -1, 1);
        require(f.lastVarbit(28041) == 5, "skybox row 5 is chosen");
        f.click(623, 37, 8, -1, 1);
        require(f.lastVarbit(28041) == -1 && f.messages().contains("You have not unlocked that skybox."),
                "script 2873's locked row 8 (Nightstone) is refused");
        f.click(623, 37, 20, -1, 1);
        require(f.lastVarbit(28041) == -1, "a row past enum 15005 is ignored");
        f.click(623, 67, -1, -1, 1);
        require(f.lastVarbit(42885) == 1, "the apply-on-login checkbox (623:67) sets 42885");
        f.click(623, 57, -1, -1, 1);
        require(f.messages().contains("Advanced skybox settings are not available on this server yet."),
                "an Advanced value button answers instead of failing silently");
        // Walking away closes the window and changes nothing.
        p.setNextWorldTile(null);
        WorldTile next = free(p);
        p.addWalkSteps(next.getX(), next.getY(), 1, true);
        f.tick(2);
        require(f.closed(1477, 731), "moving closes the window");
        require(p.getInterfaceManager().getInterfaceParentId(623) == -1, "623 is unregistered after the move");
        // Reopen, then the window's own X (CLOSE_MODAL) after the open has settled.
        f.click(1465, 11, -1, -1, 4);
        require(f.opened(1477, 731, 623), "the window reopens");
        f.closeModal();
        require(p.getInterfaceManager().getInterfaceParentId(623) == ((1477 << 16) | 731), "a CLOSE_MODAL echo right after opening is ignored");
        Thread.sleep(1600);
        f.closeModal();
        require(f.closed(1477, 731) && p.getInterfaceManager().getInterfaceParentId(623) == -1, "the X closes the window");
        f.click(623, 37, 2, -1, 1);
        require(f.lastVarbit(28041) == -1, "a stale row click after close changes nothing");
        System.out.println("PASS: 623 opens on 1477:731; tabs, filter row 3, skybox row 5, locked row 8 refused, apply-on-login,"
                + " Advanced answered; moving and the X close it; stale clicks are inert");
    }

    private static WorldTile free(Player p) {
        World.updateEntityRegion(p); p.loadMapRegions(); p.setClientHasLoadedMapRegion();
        for (int dx = -1; dx <= 1; dx++) for (int dy = -1; dy <= 1; dy++) {
            if (dx == 0 && dy == 0) continue;
            if (World.isFloorFree(p.getPlane(), p.getX() + dx, p.getY() + dy)) return new WorldTile(p.getX() + dx, p.getY() + dy, p.getPlane());
        }
        throw new AssertionError("No free neighbouring tile");
    }

    // ------------------------------------------------------------------------------------------------ emotes

    private static void curtsy(SessionFixture f) {
        Player p = f.player;
        for (boolean male : new boolean[] {true, false}) {
            p.getAppearence().setMale(male);
            int curtsyOp = male ? 2 : 1, bowOp = male ? 1 : 2;
            clearEmote(p);
            f.click(590, 11, 2, -1, curtsyOp);
            require(p.getNextAnimation() == null && f.messages().contains("Curtsy is not available yet."),
                    (male ? "male op 2" : "female op 1") + " Curtsy is answered, not silently dropped");
            clearEmote(p);
            f.click(590, 11, 2, -1, bowOp);
            require(p.getNextAnimation() != null && p.getNextAnimation().getIds()[0] == 858,
                    (male ? "male op 1" : "female op 2") + " still performs Bow 858");
            clearEmote(p);
        }
        p.getAppearence().setMale(true);
        System.out.println("PASS: row 2's Curtsy op (male op 2, female op 1) answers; the Bow op still plays 858");
    }

    private static void clearEmote(Player p) { p.resetMasks(); p.getEmotesManager().setNextEmoteEnd(-1); }

    // ------------------------------------------------------------------------------------------------ social

    private static void social(SessionFixture f) {
        Player p = f.player;
        // The Social page (navigation-950.properties page.4.3) mounts 1440 at 1448:3 and 1109 at 1448:5.
        p.getInterfaceManager().registerNativeOpen(1440, 1448, 3);
        p.getInterfaceManager().registerNativeOpen(1109, 1448, 5);
        f.click(1109, 13, -1, -1, 1);
        require(f.messages().contains("Friends Chat is not available on this server."), "Join Chat (1109:13) answers");
        f.click(1440, 100, -1, -1, 1);
        require(f.messages().contains("Clans are not available on this server."), "Join Clan Channel (1440:100) answers");
        f.click(1440, 145, -1, -1, 1);
        require(f.messages().isEmpty(), "the client-only 'Show clan' view toggle stays client-owned");
        p.getInterfaceManager().unregisterNativeOpen(1109);
        p.getInterfaceManager().unregisterNativeOpen(1440);
        f.click(1109, 13, -1, -1, 1);
        require(f.messages().isEmpty(), "a stale click on an unmounted face is not answered");
        System.out.println("PASS: Friends Chat and Clan buttons answer 'not available on this server'; view toggles stay client-owned");
    }

    // --------------------------------------------------------------------------------------------- makeovers

    private static void makeovers() throws Exception {
        List<NPC> spawned = new ArrayList<NPC>();
        try (NpcFixture f = new NpcFixture()) {
            Player p = f.player;
            for (int i = 0; i < p.getEquipment().getItems().getSize(); i++) {
                p.getEquipment().getItems().set(i, null); p.getEquipment().getCosmeticItems().set(i, null);
            }
            p.getEquipment().getItems().set(4, new Item(1117, 1)); // Bronze platebody worn
            // Makeover Mage: the transcript has no equipment condition.
            if (on("makeover") || on("mage")) {
            NPC mage = spawn(f, 2676, spawned);
            f.npcOption(mage, option(mage, "Makeover"));
            require(f.opened(1477, 736, 900), "the Makeover Mage opens interface 900 while armour is worn");
            require(Native950Makeover.isOpen(p), "the Makeover transaction is open");
            Native950Makeover.close(p); f.drain();
            World.removeNPC(mage); spawned.remove(mage);
            }
            if (on("makeover") || on("hair")) {
            // Hairdresser: the transcript has no equipment condition.
            NPC hairdresser = spawn(f, 598, spawned);
            f.npcOption(hairdresser, option(hairdresser, "Hair-cut"));
            require(Native950Hairdresser.isOpen(p), "the Hairdresser opens Customisations > Appearance while armour is worn");
            Native950Hairdresser.close(p); f.drain();
            World.removeNPC(hairdresser); spawned.remove(hairdresser);
            }
            if (on("makeover") || on("thessalia")) {
            // Thessalia: armour gets her own chatbox line; overrides get the game message.
            NPC thessalia = spawn(f, 548, spawned);
            f.npcOption(thessalia, option(thessalia, "Change-clothes"));
            require(!Native950Clothing.isOpen(p), "Thessalia does not open the editor over worn armour");
            require(f.text(1184, 10) != null && f.text(1184, 10).contains("You can't try them on while wearing armour. Take it off and speak to me again."),
                    "Thessalia speaks her transcript line in the NPC chatbox (got " + f.text(1184, 10) + ")");
            f.response(1184, 15);
            p.getEquipment().getItems().set(4, null);
            p.getEquipment().getCosmeticItems().set(4, new Item(1117, 1));
            f.npcOption(thessalia, option(thessalia, "Change-clothes"));
            require(!Native950Clothing.isOpen(p) && f.messages().contains("You must deactivate any outfit overrides you have active before you can change your clothes."),
                    "a worn override gets the transcript's game message");
            p.getEquipment().getCosmeticItems().set(4, null);
            f.npcOption(thessalia, option(thessalia, "Change-clothes"));
            require(Native950Clothing.isOpen(p), "with nothing worn Thessalia opens the clothing editor");
            Native950Clothing.close(p); f.drain();
            }
            System.out.println("PASS: Makeover Mage and Hairdresser open over worn armour; Thessalia says her armour line and the override"
                    + " message, and opens when nothing is worn");
        } finally {
            for (NPC n : spawned) if (n.getIndex() >= 0) World.removeNPC(n);
        }
    }

    private static NPC spawn(NpcFixture f, int id, List<NPC> spawned) {
        Player p = f.player;
        for (int dx = -1; dx <= 1; dx++) for (int dy = -1; dy <= 1; dy++) {
            if (Math.abs(dx) + Math.abs(dy) != 1) continue;
            WorldTile t = p.transform(dx, dy, 0);
            if (!World.isFloorFree(t.getPlane(), t.getX(), t.getY())) continue;
            NPC n = NPC.createNative950(id, t, 1);
            World.addNative950Npc(n); World.updateEntityRegion(n); spawned.add(n);
            if (RouteFinder.findRoute(0, p.getX(), p.getY(), p.getPlane(), 1, new EntityStrategy(n), false) == 0) return n;
            World.removeNPC(n); spawned.remove(n);
        }
        throw new AssertionError("No adjacent tile for NPC " + id);
    }

    private static int option(NPC n, String caption) {
        for (int o = 1; o <= 5; o++) if (caption.equals(n.getNative950MenuOption(o))) return o;
        throw new AssertionError("NPC " + n.getId() + " has no '" + caption + "' option");
    }

    // ------------------------------------------------------------------------------------------ frame decoding

    static final class Frame {
        final ServerPacket kind; final byte[] body;
        Frame(ServerPacket kind, byte[] body) { this.kind = kind; this.body = body; }
    }

    /** Decodes the encrypted server stream into (kind, body) frames. */
    abstract static class Wire {
        final List<Frame> output = new ArrayList<Frame>();
        abstract EmbeddedChannel channel();
        abstract Native950Isaac serverCipher();
        abstract Native950GameTransport transport();

        void drain() {
            EmbeddedChannel channel = channel();
            channel.flush(); channel.runPendingTasks(); Object message;
            while ((message = channel.readOutbound()) != null) try {
                require(message instanceof ByteBuf, "950 transport produced bytes");
                ByteBuf b = (ByteBuf) message;
                while (b.isReadable()) {
                    int opcode = (b.readUnsignedByte() - serverCipher().getAsInt()) & 255;
                    if (opcode >= 128) opcode = ((opcode - 128) << 8) | ((b.readUnsignedByte() - serverCipher().getAsInt()) & 255);
                    ServerPacket kind = null;
                    for (ServerPacket row : ServerPacket.values()) if (row.opcode() == opcode) { kind = row; break; }
                    require(kind != null, "known 950 output opcode " + opcode);
                    int length = kind.size();
                    if (length == -1) length = b.readUnsignedByte(); else if (length == -2) length = b.readUnsignedShort();
                    require(length >= 0 && length <= b.readableBytes(), "exact frame boundary for " + kind);
                    byte[] body = new byte[length]; b.readBytes(body); output.add(new Frame(kind, body)); frames++;
                }
            } finally { ReferenceCountUtil.release(message); }
            channel.checkException();
            require(channel.isActive() && transport().terminalFailure() == null, "transport stays synchronised");
        }

        /** The last value written to a varbit by either varbit packet, or -1. */
        int lastVarbit(int id) {
            for (int i = output.size() - 1; i >= 0; i--) {
                Frame f = output.get(i); byte[] b = f.body;
                if (f.kind == ServerPacket.VARBIT_SMALL && b.length == 3 && ((b[1] & 255) | (b[2] & 255) << 8) == id) return (b[0] - 128) & 255;
                if (f.kind == ServerPacket.VARBIT_LARGE && b.length == 6 && ((b[4] & 255) | (b[5] & 255) << 8) == id)
                    return (b[0] & 255) << 24 | (b[1] & 255) << 16 | (b[2] & 255) << 8 | (b[3] & 255);
            }
            return -1;
        }
        /** The last value written to a varp by either varp packet, or -1. */
        int lastVarp(int id) {
            for (int i = output.size() - 1; i >= 0; i--) {
                Frame f = output.get(i); byte[] b = f.body;
                if (f.kind == ServerPacket.VARP_SMALL && b.length == 3 && ((b[1] & 255) << 8 | ((b[2] - 128) & 255)) == id) return b[0];
                if (f.kind == ServerPacket.VARP_LARGE && b.length == 6 && (((b[0] - 128) & 255) | (b[1] & 255) << 8) == id)
                    return (b[2] & 255) << 8 | (b[3] & 255) | (b[4] & 255) << 24 | (b[5] & 255) << 16;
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
        boolean closed(int parent, int component) {
            int hash = (parent << 16) | component;
            for (Frame f : output) {
                if (f.kind != ServerPacket.IF_CLOSESUB || f.body.length != 4) continue;
                byte[] b = f.body;
                if (((b[1] & 255) << 24 | (b[0] & 255) << 16 | (b[3] & 255) << 8 | (b[2] & 255)) == hash) return true;
            }
            return false;
        }
        Boolean hidden(int parent, int component) {
            int hash = (parent << 16) | component;
            for (int i = output.size() - 1; i >= 0; i--) {
                Frame f = output.get(i);
                if (f.kind != ServerPacket.IF_SETHIDE || f.body.length != 5) continue;
                byte[] b = f.body;
                if (((b[2] & 255) << 24 | (b[3] & 255) << 16 | (b[0] & 255) << 8 | (b[1] & 255)) == hash) return b[4] != 0;
            }
            return null;
        }
        String text(int interfaceId, int component) {
            int hash = (interfaceId << 16) | component;
            for (int i = output.size() - 1; i >= 0; i--) {
                Frame f = output.get(i);
                if (f.kind != ServerPacket.IF_SETTEXT || f.body.length < 5) continue;
                byte[] b = f.body;
                if (((b[0] & 255) << 24 | (b[1] & 255) << 16 | (b[2] & 255) << 8 | (b[3] & 255)) != hash) continue;
                int end = 4; while (end < b.length && b[end] != 0) end++;
                return new String(b, 4, end - 4, CP1252);
            }
            return null;
        }
    }

    /** A real native session with a disposable save store: login bootstrap, input, movement and close. */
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

        int bootVarbit(int id) { List<Frame> keep = new ArrayList<Frame>(output); output.clear(); output.addAll(boot);
            try { return lastVarbit(id); } finally { output.clear(); output.addAll(keep); } }
        int bootVarp(int id) { List<Frame> keep = new ArrayList<Frame>(output); output.clear(); output.addAll(boot);
            try { return lastVarp(id); } finally { output.clear(); output.addAll(keep); } }

        /** One IF_BUTTON through the encrypted transport and the session's own input phase. */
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
            require(session.snapshot().actionsDrained == before + 1, "one encrypted session input decoded");
            drain();
        }
        /** Client opcode 5: the player's own close of the open modal. */
        void closeModal() {
            output.clear();
            ByteBuf body = Unpooled.buffer(1);
            body.writeByte((5 + clientCipher.getAsInt()) & 255);
            channel.writeInbound(body); channel.runPendingTasks();
            session.tickInput(); inputs++;
            drain();
        }
        /** Real engine ticks: input, the owner's movement phase (which runs the router's afterMovement), masks reset. */
        void tick(int count) {
            output.clear();
            for (int i = 0; i < count; i++) { session.tickInput(); session.tickMove(); player.resetMasks(); drain(); }
        }
        @Override public void close() { if (closed) return; closed = true; session.close(); encoder.release(player); channel.finishAndReleaseAll(); }
    }

    /** The router alone with an injected NPC view, for encrypted NPC option clicks (the Clues acceptance pattern). */
    static final class NpcFixture extends Wire implements AutoCloseable {
        final int[] incoming = {9, 5, 0, 2}, outgoing = {59, 55, 50, 52};
        final Native950Isaac clientCipher = new Native950Isaac(incoming), cipher = new Native950Isaac(outgoing);
        final Native950GameTransport transport = new Native950GameTransport(new Native950Isaac(incoming), new Native950Isaac(outgoing), Thread.currentThread());
        final EmbeddedChannel channel = new EmbeddedChannel(transport);
        final Player player; final Native950Interactions input; final Native950NpcView view = new Native950NpcView(null, null);

        NpcFixture() throws Exception {
            player = Player.createNative950("sysui-npc", new WorldTile(3217, 3258, 0), channel);
            player.setActive(true); player.setRunning(false); Native950World.installVarpSink(player);
            World.addNative950Player(player, 1); World.updateEntityRegion(player); player.loadMapRegions(); player.setClientHasLoadedMapRegion();
            Native950ItemCatalog catalog = new Native950ItemCatalog(Collections.<Native950ItemCatalog.Entry>emptyList()).withLegacyDrops();
            Native950Content.BankUi bank = new Native950Content.BankUi(517, 201, 15, 317, 39, new int[11], new int[11], Collections.emptyList(), Collections.emptyList());
            input = new Native950Interactions(player, channel, new Native950Content(catalog, bank), null, null);
            java.lang.reflect.Field field = Native950Interactions.class.getDeclaredField("npcView");
            field.setAccessible(true); field.set(input, view);
            for (int slot = 0; slot < 28; slot++) player.getInventory().items.set(slot, null);
            input.bootstrap(); drain(); output.clear();
        }
        @Override EmbeddedChannel channel() { return channel; }
        @Override Native950Isaac serverCipher() { return cipher; }
        @Override Native950GameTransport transport() { return transport; }

        void npcOption(NPC npc, int option) {
            int[] opcodes = {60, 92, 27, 107, 13, 36};
            view.synchronize(player, channel, 15, true); drain();
            output.clear();
            ByteBuf b = Unpooled.buffer(4);
            b.writeByte((opcodes[option - 1] + clientCipher.getAsInt()) & 255);
            b.writeByte(0); b.writeByte(npc.getIndex() >>> 8); b.writeByte(npc.getIndex() + 128);
            channel.writeInbound(b); channel.runPendingTasks();
            require(transport.drainActions(input::handle) == 1, "encrypted NPC option reached the router"); inputs++;
            drain();
            List<Frame> seen = new ArrayList<Frame>(output);
            for (int i = 0; i < 4; i++) { input.beginTick(); player.processEntity(); player.processEntityUpdate(); input.afterMovement(); player.resetMasks(); drain(); seen.addAll(output); output.clear(); }
            output.addAll(seen);
        }
        /** The dialogue transport (opcode 101): a Continue on a chatbox page. */
        void response(int face, int component) {
            output.clear();
            ByteBuf b = Unpooled.buffer(7);
            b.writeByte((101 + clientCipher.getAsInt()) & 255); b.writeInt((face << 16) | component); b.writeByte(255); b.writeByte(127);
            channel.writeInbound(b); channel.runPendingTasks();
            transport.drainActions(input::handle); inputs++;
            drain();
        }
        @Override public void close() { input.close(); World.removeNative950Player(player); channel.finishAndReleaseAll(); }
    }
}
