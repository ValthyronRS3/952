package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.ItemDefinitions;
import com.rs.cache.loaders.ObjectDefinitions;
import com.rs.game.Region;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.content.HintIcon;
import com.rs.network.protocol.modern950.Native950Packets.Packet;
import com.rs.network.protocol.modern950.Native950Protocol.ServerPacket;

import io.netty.channel.embedded.EmbeddedChannel;

import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.Random;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import static com.rs.game.player.client.Native950QuestScript.*;

/**
 * quests100 protocol pass: byte-level and routed acceptance for {@link Native950QuestPresentation}.
 *
 * <p>Part 1 decodes every builder's bytes with an independent transcription of the 950 client's own
 * parser (the arithmetic in reports/quests100-protocol.md, not the encoder run backwards), against
 * literal vectors and 2,000 random round trips per packet. Part 2 drives one native player through the
 * real encrypted transport and router: a quest conversation reaches the item box, the box is answered
 * only by its own Continue (1189:20) - a wrong component, a stale answer after walking away and a replay
 * are refused - and every presentation call is read back from the decrypted server frames. Part 3 proves
 * the unverified 910 cosmetic senders remain silent. Verified sound facade routes are covered separately.
 */
public final class Native950QuestPresentationAcceptance {
    private static int checks;
    private static String locUsed = "?", playerUsed = "?";
    /** The second native player's world index: not adjacent to the viewer's 1, so the add follows a skip run. */
    private static final int OTHER_INDEX = 5;
    private static void check(boolean ok, String why) { checks++; if (!ok) throw new AssertionError(why); }
    private static int u(byte b) { return b & 255; }

    public static void main(String[] args) throws Exception {
        System.setProperty(Native950World.SPAWNS_PROPERTY, "false"); System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY, "false");
        Cache.initFlatReadOnly(Paths.get(args[0]));
        pinGroups();
        vectors();
        // The routed part runs before any pin group is verified, so the item box can prove it hashes
        // only its own group; the full 155-pin verification and the identity checks follow it.
        int[] inputs = new int[1];
        Native950World.getInstance().execute(() -> { inputs[0] = routed(); return null; }).get(600, TimeUnit.SECONDS);
        Native950QuestPresentation.verifyCacheBindings();
        bindings();
        System.out.println("PASS quest presentation: " + checks + " checks, " + inputs[0] + " encrypted inputs; "
                + "155 cache pins in 3 groups (item box 22 / audio 129 / samples 4; a tampered jingle pin fails only the audio "
                + "group, a tampered 1189 pin only the item box; opening the item box hashed only its own group); "
                + "HINT_ARROW/CAM_MOVETO/CAM_LOOKAT/CAM_RESET/MAP_ANIM/LOC_ANIM/VORBIS_SOUND/VORBIS_SPEECH_SOUND "
                + "decoded by the 950 parser arithmetic (literal vectors + 2,000 random round trips each); item box 1189 reached "
                + "from a quest script and answered only by 1189:20 (wrong component, stale-after-walk and replay refused); "
                + "hint arrow on an NPC in view / on a second player at the index this client's PLAYER_INFO added it at (" + playerUsed
                + ") / tile / clear, camera, tile graphic 86, loc animation (" + locUsed + "), sound, voice, pinned "
                + "jingle and music unlock read back from decrypted frames; graphic 9000 and a non-sequence refused with no viewer "
                + "in range too; 910 camera/hint/graphic senders still silent");
        System.exit(0);
    }

    // ------------------------------------------------------------------ pin groups
    /**
     * The pins are split by consumer: the item box (1189 + 3449), the jingle/music audio, and the
     * acceptance's samples. Each group matches the cache; a tampered pin fails its own group only.
     */
    private static void pinGroups() {
        Properties pins = Native950QuestPresentation.pins();
        check(pins.size() == Native950QuestPresentation.PIN_COUNT, "155 pins");
        int total = 0;
        for (Native950QuestPresentation.PinGroup group : Native950QuestPresentation.PinGroup.values()) {
            List<String> keys = Native950QuestPresentation.keys(pins, group);
            check(keys.size() == group.size, group + " holds " + group.size + " pins, found " + keys.size());
            check(Native950QuestPresentation.mismatches(pins, group).isEmpty(), group + " pins match the cache");
            total += keys.size();
        }
        check(total == Native950QuestPresentation.PIN_COUNT, "every pin is in exactly one group");
        List<String> itemBox = new ArrayList<>();
        for (int component = 0; component <= 20; component++) itemBox.add("3.1189." + component);
        itemBox.add("12.3449.0");
        Collections.sort(itemBox);
        check(itemBox.equals(Native950QuestPresentation.keys(pins, Native950QuestPresentation.PinGroup.ITEM_BOX)),
                "the item box group is exactly interface 1189's 21 components and script 3449");
        String broken = "0000000000000000000000000000000000000000000000000000000000000000";
        Properties jingle = Native950QuestPresentation.pins(); jingle.setProperty("jingle.8695", broken);
        check(Native950QuestPresentation.mismatches(jingle, Native950QuestPresentation.PinGroup.ITEM_BOX).isEmpty()
                && Native950QuestPresentation.mismatches(jingle, Native950QuestPresentation.PinGroup.AUDIO).equals(Collections.singletonList("jingle.8695")),
                "a changed jingle archive fails the audio group only, never the item box");
        Properties box = Native950QuestPresentation.pins(); box.setProperty("3.1189.7", broken);
        check(Native950QuestPresentation.mismatches(box, Native950QuestPresentation.PinGroup.ITEM_BOX).equals(Collections.singletonList("3.1189.7"))
                && Native950QuestPresentation.mismatches(box, Native950QuestPresentation.PinGroup.AUDIO).isEmpty(),
                "a changed 1189 component fails the item box group only");
        Properties sample = Native950QuestPresentation.pins(); sample.setProperty("20.3.95", broken);
        check(Native950QuestPresentation.mismatches(sample, Native950QuestPresentation.PinGroup.ITEM_BOX).isEmpty()
                && Native950QuestPresentation.mismatches(sample, Native950QuestPresentation.PinGroup.AUDIO).isEmpty()
                && Native950QuestPresentation.mismatches(sample, Native950QuestPresentation.PinGroup.SAMPLES).equals(Collections.singletonList("20.3.95")),
                "a changed acceptance sample fails the samples group only");
        check(Native950QuestPresentation.mismatches(Native950QuestPresentation.pins(), Native950QuestPresentation.PinGroup.ITEM_BOX).isEmpty(),
                "tampering a copy never touches the shipped pin table");
    }

    // ------------------------------------------------------------------ cache identities
    private static void bindings() {
        check(Native950QuestPresentation.PIN_COUNT == 155, "pin count");
        check("Spade".equals(ItemDefinitions.getItemDefinitions(952).getName()), "sample item 952 is the Spade");
        ObjectDefinitions cauldron = ObjectDefinitions.getObjectDefinitions(692);
        check("Cauldron".equals(cauldron.name) && cauldron.objectAnimation != null && cauldron.objectAnimation[0] == 479,
                "sample loc 692 is a Cauldron carrying sequence 479");
        check(Native950QuestPresentation.jingles().size() == 127, "127 quest jingles pinned");
        check("Quest Complete 1".equals(Native950QuestPresentation.jingleName(8695))
                && "Quest Complete 2".equals(Native950QuestPresentation.jingleName(13892))
                && "Quest Complete 3".equals(Native950QuestPresentation.jingleName(21096)), "Quest Complete 1/2/3 ids from their wiki File: pages");
        check(Native950QuestPresentation.jingleName(Native950QuestR6Pins.QUEST_COMPLETE_3) != null, "R6 completion jingle is among the pinned ones");
        // The music name enum resolves the same track the region catalogue plays in Lumbridge.
        Native950RegionMusicCatalog.Track lumbridge = new Native950RegionMusicCatalog().lookup(12850);
        check(lumbridge != null && Native950QuestPresentation.trackId(lumbridge.name) == lumbridge.trackId,
                "trackId(name) agrees with the regional catalogue for " + (lumbridge == null ? "?" : lumbridge.name));
        check(Native950QuestPresentation.trackId("No such track at all") == -1, "unknown track name");
        // The item box zoom is the client's own if_setobject zoom for a 64-wide component.
        check(Native950QuestPresentation.defaultItemZoom(952) == ItemDefinitions.getItemDefinitions(952).getModelZoom() / 2, "default zoom");
    }

    // ------------------------------------------------------------------ part 1: bytes vs the 950 parsers
    /** Parser 0x1400fa0a0 transcribed: returns {slot,type,sprite,a,b,c,d,e,model} or {slot,0} for a clear. */
    static int[] parseHint(byte[] b) {
        check(b.length == 14, "HINT_ARROW is 14 bytes");
        int type = u(b[0]) & 0x1f, slot = u(b[0]) >> 5;
        if (type == 0) return new int[] { slot, 0 };
        int sprite = u(b[1]);
        int model = (u(b[10]) << 24) | (u(b[11]) << 16) | (u(b[12]) << 8) | u(b[13]);
        if (type == 1 || type == 10) {
            int index = (u(b[2]) << 8) | u(b[3]), interval = (u(b[4]) << 8) | u(b[5]);
            return new int[] { slot, type, sprite, index, interval, 0, 0, 0, model };
        }
        check(type >= 2 && type <= 6, "tile arrow position 2..6");
        int plane = u(b[2]), x = (u(b[3]) << 8) | u(b[4]), y = (u(b[5]) << 8) | u(b[6]), height = u(b[7]), range = (u(b[8]) << 8) | u(b[9]);
        return new int[] { slot, type, sprite, plane, x, y, height, range, model };
    }
    /** 0x140109fd0: {x, y, z, speed, accel}. */
    static int[] parseMoveTo(byte[] b) {
        check(b.length == 6, "CAM_MOVETO is 6 bytes");
        int z = ((u(b[1]) * 4 - 0x1fd) & 0x3fc) + (u(b[0]) << 10);
        return new int[] { u(b[3]), u(b[2]), z, (0x80 - u(b[5])) & 255, (u(b[4]) + 0x80) & 255 };
    }
    /** 0x140109e80: {x, y, z, speed, accel}. */
    static int[] parseLookAt(byte[] b) {
        check(b.length == 6, "CAM_LOOKAT is 6 bytes");
        int z = ((u(b[0]) << 8) | u(b[1])) << 2;
        return new int[] { (0x80 - u(b[2])) & 255, (u(b[3]) + 0x80) & 255, z, u(b[5]), (-u(b[4])) & 255 };
    }
    /** 0x140114d40: {offX, offY, graphic(-1), height, delay, flag, angle}. */
    static int[] parseMapAnim(byte[] b) {
        check(b.length == 11, "MAP_ANIM is 11 bytes");
        int id = (u(b[1]) << 8) | u(b[2]); if (id == 0xffff) id = -1;
        int packed = (u(b[5]) << 8) | u(b[6]);
        return new int[] { (u(b[0]) >> 4) & 7, u(b[0]) & 7, id, (short) ((u(b[3]) << 8) | u(b[4])), packed & 0x7fff, packed >>> 15, u(b[7]) };
    }
    /** 0x140114450: {offX, offY, shape, rotation, flag, animation, extra}. */
    static int[] parseLocAnim(byte[] b) {
        check(b.length == 7, "LOC_ANIM is 7 bytes");
        int info = (-u(b[0])) & 255, anim = (u(b[3]) << 24) | (u(b[4]) << 16) | (u(b[1]) << 8) | u(b[2]);
        int off = (-u(b[6])) & 255;
        return new int[] { (off >> 4) & 7, off & 7, (info >> 2) & 0x1f, info & 3, info >> 7, anim, (-u(b[5])) & 255 };
    }
    /** 0x14010ac20 / 0x1400f0580: {id, loops, delay, volume, rate(-1 for speech)}. */
    static int[] parseSound(byte[] b) {
        check(b.length == 10 || b.length == 8, "sound is 10 (effect) or 8 (speech) bytes");
        int id = (u(b[0]) << 24) | (u(b[1]) << 16) | (u(b[2]) << 8) | u(b[3]);
        return new int[] { id, u(b[4]), (u(b[5]) << 8) | u(b[6]), u(b[7]), b.length == 10 ? (u(b[8]) << 8) | u(b[9]) : -1 };
    }

    private static byte[] body(Packet packet, ServerPacket kind) {
        check(packet.type() == kind, "builder emits " + kind);
        byte[] b = packet.payload();
        check(kind.size() < 0 || b.length == kind.size(), kind + " length equals the 950 descriptor size " + kind.size());
        return b;
    }

    private static void vectors() {
        // Literal vectors, worked by hand from the field walks.
        byte[] npc = body(Native950QuestPresentation.hintArrowEntityPacket(0, 1, 0x1234, 0, 2500, -1), ServerPacket.HINT_ARROW);
        check(hex(npc).equals("01001234 09c40000 0000ffff ffff".replace(" ", "")), "NPC arrow vector " + hex(npc));
        byte[] tile = body(Native950QuestPresentation.hintArrowTilePacket(3, 2, 0, 3222, 3218, 0, 0xffff, 0, -1), ServerPacket.HINT_ARROW);
        check(hex(tile).equals("6200000c960c9200ffffffffffff"), "tile arrow vector " + hex(tile));
        check(hex(body(Native950QuestPresentation.clearHintArrowPacket(7), ServerPacket.HINT_ARROW)).equals("e0000000000000000000000000000".substring(0, 28)), "clear slot 7");
        check(hex(body(Native950QuestPresentation.cameraMoveToPacket(52, 60, 5000, 4, 0), ServerPacket.CAM_MOVETO)).equals("04623c34807c"), "moveto literal 04623c34807c");
        check(hex(body(Native950QuestPresentation.cameraLookAtPacket(52, 60, 3000, 5, 0), ServerPacket.CAM_LOOKAT)).equals("02ee4cbc0005"), "lookat literal 02ee4cbc0005");
        check(body(Native950QuestPresentation.cameraResetPacket(), ServerPacket.CAM_RESET).length == 0, "CAM_RESET is empty");
        check(hex(body(Native950QuestPresentation.mapAnimPacket(3, 5, 86, 0, 0), ServerPacket.MAP_ANIM)).equals("3500560000000000000000"), "map anim literal");
        check(hex(body(Native950QuestPresentation.mapAnimPacket(3, 5, -1, 0, 0), ServerPacket.MAP_ANIM)).equals("35ffff0000000000000000"), "map anim clear literal");
        check(hex(body(Native950QuestPresentation.locAnimPacket(3, 5, 10, 1, 479), ServerPacket.LOC_ANIM)).equals("d701df000000cb"), "loc anim literal d701df000000cb");
        check(hex(body(Native950QuestPresentation.soundPacket(2986, 1, 0, 255, 256), ServerPacket.VORBIS_SOUND)).equals("00000baa010000ff0100"), "sound literal");
        check(hex(body(Native950QuestPresentation.voicePacket(2986, 1, 0, 255), ServerPacket.VORBIS_SPEECH_SOUND)).equals("00000baa010000ff"), "voice literal");
        // Random round trips through the transcribed parsers.
        Random r = new Random(950);
        for (int i = 0; i < 2000; i++) {
            int slot = r.nextInt(8), type = r.nextBoolean() ? 1 : 10, idx = r.nextInt(65536), sprite = r.nextInt(256), iv = r.nextInt(65536), model = r.nextInt();
            int[] e = parseHint(Native950QuestPresentation.hintArrowEntityPacket(slot, type, idx, sprite, iv, model).payload());
            check(e[0] == slot && e[1] == type && e[2] == sprite && e[3] == idx && e[4] == iv && e[8] == model, "entity arrow round trip");
            int pos = 2 + r.nextInt(5), plane = r.nextInt(4), x = r.nextInt(65536), y = r.nextInt(65536), h = r.nextInt(256), range = r.nextInt(65536);
            int[] t = parseHint(Native950QuestPresentation.hintArrowTilePacket(slot, pos, plane, x, y, h, range, sprite, model).payload());
            check(t[0] == slot && t[1] == pos && t[2] == sprite && t[3] == plane && t[4] == x && t[5] == y && t[6] == h && t[7] == range && t[8] == model, "tile arrow round trip");
            int[] c = parseHint(Native950QuestPresentation.clearHintArrowPacket(slot).payload());
            check(c.length == 2 && c[0] == slot, "clear round trip");
            int lx = r.nextInt(256), ly = r.nextInt(256), z = r.nextInt(65536) * 4, sp = r.nextInt(256), ac = r.nextInt(256);
            int[] m = parseMoveTo(Native950QuestPresentation.cameraMoveToPacket(lx, ly, z, sp, ac).payload());
            check(m[0] == lx && m[1] == ly && m[2] == z && m[3] == sp && m[4] == ac, "moveto round trip");
            int[] l = parseLookAt(Native950QuestPresentation.cameraLookAtPacket(lx, ly, z, sp, ac).payload());
            check(l[0] == lx && l[1] == ly && l[2] == z && l[3] == sp && l[4] == ac, "lookat round trip");
            int ox = r.nextInt(8), oy = r.nextInt(8), g = r.nextInt(50) == 0 ? -1 : r.nextInt(65535), gh = r.nextInt(65536) - 32768, d = r.nextInt(0x8000);
            int[] a = parseMapAnim(Native950QuestPresentation.mapAnimPacket(ox, oy, g, gh, d).payload());
            check(a[0] == ox && a[1] == oy && a[2] == g && a[3] == gh && a[4] == d && a[5] == 0 && a[6] == 0, "map anim round trip");
            int shape = r.nextInt(23), rot = r.nextInt(4), anim = r.nextInt(Integer.MAX_VALUE);
            int[] la = parseLocAnim(Native950QuestPresentation.locAnimPacket(ox, oy, shape, rot, anim).payload());
            check(la[0] == ox && la[1] == oy && la[2] == shape && la[3] == rot && la[4] == 0 && la[5] == anim && la[6] == 0, "loc anim round trip");
            int sid = r.nextInt(Integer.MAX_VALUE), loops = r.nextInt(256), delay = r.nextInt(65536), vol = r.nextInt(256), rate = r.nextInt(65536);
            int[] s = parseSound(Native950QuestPresentation.soundPacket(sid, loops, delay, vol, rate).payload());
            check(s[0] == sid && s[1] == loops && s[2] == delay && s[3] == vol && s[4] == rate, "sound round trip");
            int[] v = parseSound(Native950QuestPresentation.voicePacket(sid, loops, delay, vol).payload());
            check(v[0] == sid && v[1] == loops && v[2] == delay && v[3] == vol && v[4] == -1, "voice round trip");
        }
        // Out-of-range input is refused, never wrapped.
        refuses(() -> Native950QuestPresentation.hintArrowEntityPacket(8, 1, 1, 0, 0, -1), "slot 8");
        refuses(() -> Native950QuestPresentation.hintArrowEntityPacket(0, 2, 1, 0, 0, -1), "entity type 2");
        refuses(() -> Native950QuestPresentation.hintArrowTilePacket(0, 7, 0, 1, 1, 0, 0, 0, -1), "tile position 7");
        refuses(() -> Native950QuestPresentation.cameraMoveToPacket(256, 0, 0, 0, 0), "local x 256");
        refuses(() -> Native950QuestPresentation.cameraLookAtPacket(0, 0, -4, 0, 0), "negative height");
        refuses(() -> Native950QuestPresentation.mapAnimPacket(8, 0, 1, 0, 0), "zone offset 8");
        refuses(() -> Native950QuestPresentation.mapAnimPacket(0, 0, 0xffff, 0, 0), "0xFFFF graphic");
        refuses(() -> Native950QuestPresentation.mapAnimPacket(0, 0, 1, 0, 0x8000), "delay bit 15");
        refuses(() -> Native950QuestPresentation.locAnimPacket(0, 0, 23, 0, 1), "shape 23");
        refuses(() -> Native950QuestPresentation.soundPacket(-1, 1, 0, 255, 256), "negative sound");
    }

    private static void refuses(Runnable r, String what) {
        try { r.run(); } catch (IllegalArgumentException expected) { checks++; return; }
        throw new AssertionError("accepted " + what);
    }

    private static String hex(byte[] b) { StringBuilder s = new StringBuilder(); for (byte x : b) s.append(String.format("%02x", x & 255)); return s.toString(); }

    // ------------------------------------------------------------------ part 2: routed through the real transport
    private static int routed() throws Exception {
        Native950QuestTestFixture f = new Native950QuestTestFixture("presentation", new WorldTile(3243, 3205, 0));
        NPC aereck = null;
        try {
            Player p = f.player;
            f.move(3243, 3205, 0);
            itemBox(f);
            aereck = NPC.createNative950Diagnostic(Native950GravestoneShop.AERECK, new WorldTile(3244, 3205, 0));
            Native950World.getInstance().addAuthoredNpc(aereck, null, 0);
            f.sync();
            check(f.view.canInteract(p, aereck.getIndex()), "Father Aereck is in this client's NPC list");
            hintArrows(f, aereck);
            playerArrow(f);
            camera(f);
            world(f);
            audio(f);
            legacySilence(f);
            return f.inputs;
        } finally {
            if (aereck != null) { Native950World.getInstance().removeAuthoredNpc(aereck); World.removeNative950Npc(aereck); }
            f.close();
        }
    }

    private static void itemBox(Native950QuestTestFixture f) {
        Player p = f.player;
        AtomicInteger acted = new AtomicInteger();
        for (Native950QuestPresentation.PinGroup group : Native950QuestPresentation.PinGroup.values())
            check(!Native950QuestPresentation.verified(group), "no pin group is verified before the item box opens (" + group + ")");
        p.getDialogueManager().startDialogue(new Native950QuestScript(() -> steps(me("Let me see what is in here."),
                item(952, "You find a spade."), perform(acted::incrementAndGet)), () -> true));
        f.drain();
        check(f.dialogue() == 1191, "the player's line comes first");
        f.frames.clear();
        f.cont();
        check(f.dialogue() == Native950Dialogues.ITEM_BOX, "Continue leads to the item box 1189, got " + f.dialogue());
        check(Native950QuestPresentation.verified(Native950QuestPresentation.PinGroup.ITEM_BOX)
                && !Native950QuestPresentation.verified(Native950QuestPresentation.PinGroup.AUDIO)
                && !Native950QuestPresentation.verified(Native950QuestPresentation.PinGroup.SAMPLES),
                "opening the item box hashed its own 22 pins and none of the jingle, music or sample pins");
        check(f.opened(1477, 751, 1189), "IF_OPENSUB mounts 1189 in the dialogue slot 1477:751");
        check("You find a spade.".equals(f.text(1189, 3)), "IF_SETTEXT 1189:3");
        int[] script = lastScript(f, Native950QuestPresentation.ITEM_BOX_SCRIPT);
        check(script != null && script[0] == 952 && script[1] == Native950QuestPresentation.defaultItemZoom(952),
                "RUNCLIENTSCRIPT 3449(obj 952, zoom) - the if_setobject on 1189:7");
        check(!hidden(f, 1189, 16) && !hidden(f, 1189, 20), "Continue 1189:16/1189:20 shown");
        check(acted.get() == 0, "nothing ran before the box was answered");
        // Wrong component, wrong interface: refused, the box stays.
        f.response(1189, 15); check(f.dialogue() == 1189 && acted.get() == 0, "1189:15 is not this box's Continue");
        f.response(1184, 15); check(f.dialogue() == 1189 && acted.get() == 0, "a 1184 answer does not answer 1189");
        f.cont();
        check(acted.get() == 1, "1189:20 answers the item box and the script moves on");
        check(!p.getDialogueManager().hasDialogue() && f.dialogue() == -1, "conversation ends after the last step");
        f.response(1189, 20); check(acted.get() == 1, "a replayed 1189:20 does nothing");
        // Stale: walking away cancels the box; its answer is then refused.
        p.getDialogueManager().startDialogue(new Native950QuestScript(() -> steps(item(952, "Another spade."), perform(acted::incrementAndGet)), () -> true));
        f.drain();
        check(f.dialogue() == 1189, "a script may open on the item box");
        f.input.walking(); f.drain();
        check(f.dialogue() == -1, "walking closes the item box");
        f.response(1189, 20); check(acted.get() == 1, "a stale 1189:20 after walking away is refused");
        // The legacy raw bridge still refuses 1189: only Native950Dialogues.item mounts it.
        refuses(() -> p.getNative950Dialogues().open(1189), "legacy open(1189)");
    }

    private static int[] lastScript(Native950QuestTestFixture f, int id) {
        int[] found = null;
        for (Native950QuestTestFixture.Frame fr : f.frames) if (fr.kind == ServerPacket.RUNCLIENTSCRIPT) {
            byte[] b = fr.body; int n = b.length;
            int script = ((b[n - 4] & 255) << 24) | ((b[n - 3] & 255) << 16) | ((b[n - 2] & 255) << 8) | (b[n - 1] & 255);
            if (script != id) continue;
            check(b[0] == 'i' && b[1] == 'i' && b[2] == 0, "3449 descriptor is two ints");
            int second = Native950QuestTestFixture.be(b, 3), first = Native950QuestTestFixture.be(b, 7); // arguments reversed
            found = new int[] { first, second };
        }
        return found;
    }

    private static boolean hidden(Native950QuestTestFixture f, int iface, int component) {
        Boolean last = null; int hash = (iface << 16) | component;
        for (Native950QuestTestFixture.Frame fr : f.frames) if (fr.kind == ServerPacket.IF_SETHIDE) {
            byte[] b = fr.body; // 947-era intv1 hash then boolean (Native950Packets.hideInterface)
            int h = ((b[2] & 255) << 24) | ((b[3] & 255) << 16) | ((b[0] & 255) << 8) | (b[1] & 255);
            if (h == hash) last = b[4] != 0;
        }
        check(last != null, "IF_SETHIDE sent for " + iface + ":" + component);
        return last;
    }

    private static List<byte[]> bodies(Native950QuestTestFixture f, ServerPacket kind) {
        List<byte[]> out = new ArrayList<>(); for (Native950QuestTestFixture.Frame fr : f.frames) if (fr.kind == kind) out.add(fr.body); return out;
    }

    private static void hintArrows(Native950QuestTestFixture f, NPC npc) {
        Player p = f.player;
        f.frames.clear();
        check(Native950QuestPresentation.hintArrow(p, npc), "hint arrow on the NPC");
        f.drain();
        List<byte[]> hints = bodies(f, ServerPacket.HINT_ARROW);
        check(hints.size() == 1, "one HINT_ARROW frame");
        int[] a = parseHint(hints.get(0));
        check(a[1] == 1 && a[3] == npc.getIndex() && a[0] == Native950QuestPresentation.QUEST_HINT_SLOT, "type 1 on the index NPC_INFO gave this client");
        f.frames.clear();
        WorldTile tile = new WorldTile(3240, 3210, 0);
        check(Native950QuestPresentation.hintArrow(p, tile), "hint arrow on a tile"); f.drain();
        int[] t = parseHint(bodies(f, ServerPacket.HINT_ARROW).get(0));
        check(t[1] == 2 && t[3] == 0 && t[4] == 3240 && t[5] == 3210, "tile arrow at the absolute tile, centred");
        f.frames.clear();
        check(Native950QuestPresentation.clearHintArrow(p), "clear"); f.drain();
        check(parseHint(bodies(f, ServerPacket.HINT_ARROW).get(0)).length == 2, "type 0 clears the quest slot");
    }

    /**
     * The player arrow, routed: a second native player stands two tiles from the viewer; the live
     * PLAYER_INFO encoder ({@link Native950EntityFrames}, as the session uses it) admits the viewer on
     * its encrypted channel, the decrypted frame is walked the way the 950 GPI reader does
     * ({@link #admittedPlayers}), and HINT_ARROW type 10 must carry exactly the index that frame added
     * the second player at.
     */
    private static void playerArrow(Native950QuestTestFixture f) {
        Player p = f.player;
        EmbeddedChannel otherChannel = new EmbeddedChannel();
        Player other = Player.createNative950("arrowtarget", new WorldTile(p.getX() - 2, p.getY(), p.getPlane()), otherChannel);
        boolean inWorld = false;
        try {
            other.setActive(true); other.setRunning(true); Native950World.installVarpSink(other);
            World.addNative950Player(other, OTHER_INDEX); inWorld = true;
            World.updateEntityRegion(other); other.loadMapRegions(); other.setClientHasLoadedMapRegion();
            other.getAppearence().generateAppearenceData();
            check(p.getIndex() != OTHER_INDEX && other.getIndex() == OTHER_INDEX, "the second player holds world index " + OTHER_INDEX);
            Native950EntityFrames encoder = new Native950EntityFrames();
            f.frames.clear();
            for (Packet packet : encoder.admit(p, new Native950World.SceneConfig(p.getX(), p.getY(), p.getPlane(), p.getIndex(), 7, 0, 0, 0),
                    Arrays.asList(p, other))) f.channel.write(packet);
            f.drain();
            List<byte[]> info = bodies(f, ServerPacket.PLAYER_INFO);
            check(info.size() == 1, "one PLAYER_INFO frame on the viewer's encrypted channel");
            Map<Integer, int[]> added = admittedPlayers(info.get(0), p.getIndex());
            check(added.keySet().equals(Collections.singleton(other.getIndex())), "PLAYER_INFO adds exactly the second player, at " + added.keySet());
            int[] record = added.get(other.getIndex());
            check(record[0] == (other.getX() & 63) && record[1] == (other.getY() & 63), "the add record carries the second player's tile in its region");
            check(record[2] == 1, "the add record announces the second player's mask block (its appearance)");
            check(encoder.canInteract(p, other), "the player-interaction gate agrees the viewer's client holds the second player");
            f.frames.clear();
            check(Native950QuestPresentation.hintArrow(p, other), "hint arrow on the second player"); f.drain();
            List<byte[]> hints = bodies(f, ServerPacket.HINT_ARROW);
            check(hints.size() == 1, "one HINT_ARROW frame for the player arrow");
            int[] a = parseHint(hints.get(0));
            check(a[0] == Native950QuestPresentation.QUEST_HINT_SLOT && a[1] == Native950QuestPresentation.HINT_PLAYER && added.containsKey(a[3]),
                    "type 10 carries index " + a[3] + ", the index PLAYER_INFO added the second player at");
            f.frames.clear();
            check(Native950QuestPresentation.clearHintArrow(p), "clear the player arrow"); f.drain();
            check(parseHint(bodies(f, ServerPacket.HINT_ARROW).get(0)).length == 2, "type 0 clears it");
            playerUsed = "index " + a[3] + " @" + other.getX() + "," + other.getY();
        } finally {
            if (inWorld) World.removeNative950Player(other);
            otherChannel.finishAndReleaseAll();
        }
    }

    /**
     * A PLAYER_INFO admission frame (the one that follows the scene's init records) walked as the 950
     * GPI reader 0x140125b10 walks it: four passes, each padded to a byte. Every slot flag is clear
     * after the init records, so pass 1 is the local list (here only the viewer), passes 2 and 3
     * (flagged slots) are empty and pass 4 visits every other index 1..2047 in ascending order.
     * Returns each index pass 4 adds (external type 0) with its 6-bit x, 6-bit y and mask bit.
     * Bit forms: {@code notes/P6-playerinfo.md}, verified/PLAYER_INFO.md, the local forms at
     * 0x1401259E2/0x140125BA8/0x140125D57/0x140125E89 and the external add at 0x140125FE0.
     */
    static Map<Integer, int[]> admittedPlayers(byte[] body, int localIndex) {
        int[] at = { 0 };
        // Pass 1: the viewer's own slot.
        if (bits(body, at, 1) == 0) check(skipRun(body, at) == 0, "one local slot leaves nothing to skip");
        else {
            int mask = bits(body, at, 1), type = bits(body, at, 2);
            if (type == 0 && mask == 0) { if (bits(body, at, 1) == 1) regionDelta(body, at); }
            else if (type == 1) { bits(body, at, 3); check(bits(body, at, 1) == 0, "walk extra-step flag clear"); }
            else if (type == 2) bits(body, at, 4);
            else if (type == 3) { if (bits(body, at, 1) == 0) bits(body, at, 15); else { bits(body, at, 3); bits(body, at, 30); } }
        }
        at[0] = (at[0] + 7) & ~7;
        // Pass 4: every external index, ascending.
        Map<Integer, int[]> added = new LinkedHashMap<>();
        int skip = 0;
        for (int index = 1; index < 2048; index++) {
            if (index == localIndex) continue;
            if (skip > 0) { skip--; continue; }
            if (bits(body, at, 1) == 0) { skip = skipRun(body, at); continue; }
            check(bits(body, at, 2) == 0, "external record type 0 (add) at index " + index);
            if (bits(body, at, 1) == 1) regionDelta(body, at);
            int x = bits(body, at, 6), y = bits(body, at, 6), mask = bits(body, at, 1);
            added.put(index, new int[] { x, y, mask });
        }
        check(skip == 0, "the last skip run ends at index 2047");
        check(((at[0] + 7) >> 3) <= body.length, "the movement passes fit the frame");
        return added;
    }

    private static int bits(byte[] body, int[] at, int count) {
        int value = 0;
        for (int i = 0; i < count; i++, at[0]++) value = (value << 1) | ((body[at[0] >>> 3] >> (7 - (at[0] & 7))) & 1);
        return value;
    }
    /** The 2-bit skip selector then 0, 5, 8 or 11 count bits. */
    private static int skipRun(byte[] body, int[] at) {
        int selector = bits(body, at, 2);
        return selector == 0 ? 0 : bits(body, at, selector == 1 ? 5 : selector == 2 ? 8 : 11);
    }
    /** Region-hash update: selector 1, 2 or 3 then 2, 5 or 20 bits. */
    private static void regionDelta(byte[] body, int[] at) {
        int selector = bits(body, at, 2);
        check(selector != 0, "region-hash selector 1..3");
        bits(body, at, selector == 1 ? 2 : selector == 2 ? 5 : 20);
    }

    private static void camera(Native950QuestTestFixture f) {
        Player p = f.player;
        int[] origin = Native950QuestPresentation.origin(p);
        WorldTile loaded = p.getLastLoadedMapRegionTile();
        check(origin[0] == (loaded.getChunkX() - 16) << 3 && origin[1] == (loaded.getChunkY() - 16) << 3, "scene origin is the zone writers' origin");
        f.frames.clear();
        WorldTile eye = new WorldTile(3236, 3200, 0), target = new WorldTile(3243, 3206, 0);
        check(Native950QuestPresentation.cameraMoveTo(p, eye, 1200, 5, 0), "move camera");
        check(Native950QuestPresentation.cameraLookAt(p, target, 400, 5, Native950QuestPresentation.CAMERA_JUMP), "look at");
        check(Native950QuestPresentation.cameraReset(p), "reset");
        f.drain();
        int[] m = parseMoveTo(bodies(f, ServerPacket.CAM_MOVETO).get(0));
        check(m[0] == eye.getX() - origin[0] && m[1] == eye.getY() - origin[1] && m[2] == 1200 && m[3] == 5 && m[4] == 0, "CAM_MOVETO local tile, height, speed");
        int[] l = parseLookAt(bodies(f, ServerPacket.CAM_LOOKAT).get(0));
        check(l[0] == target.getX() - origin[0] && l[1] == target.getY() - origin[1] && l[2] == 400 && l[4] == 100, "CAM_LOOKAT local tile, jump");
        check(bodies(f, ServerPacket.CAM_RESET).size() == 1, "CAM_RESET");
        int before = f.frames.size();
        check(!Native950QuestPresentation.cameraMoveTo(p, new WorldTile(origin[0] + 300, origin[1], 0), 0, 1, 1), "a tile outside the scene is refused");
        f.drain(); check(f.frames.size() == before, "and writes nothing");
    }

    private static void world(Native950QuestTestFixture f) {
        Player p = f.player;
        int[] origin = Native950QuestPresentation.origin(p);
        f.frames.clear();
        WorldTile tile = new WorldTile(3245, 3203, 0);
        check(Native950QuestPresentation.tileGraphic(tile, 86) == 1, "tile graphic reaches the one native viewer");
        f.drain();
        List<Native950QuestTestFixture.Frame> seq = new ArrayList<>(f.frames);
        check(seq.size() == 2 && seq.get(0).kind == ServerPacket.UPDATE_ZONE_PARTIAL_FOLLOWS && seq.get(1).kind == ServerPacket.MAP_ANIM, "zone then MAP_ANIM");
        byte[] z = seq.get(0).body;
        check(z[0] == (byte) ((tile.getY() - origin[1]) >> 3) && z[1] == (byte) -((tile.getX() - origin[0]) >> 3) && u(z[2]) == 128, "zone deltas select the tile's zone");
        int[] a = parseMapAnim(seq.get(1).body);
        check(a[0] == (tile.getX() & 7) && a[1] == (tile.getY() & 7) && a[2] == 86, "MAP_ANIM offsets and verified graphic 86");
        refuses(() -> Native950QuestPresentation.tileGraphic(p, tile, 9000), "unverified graphic 9000");
        // A real map loc that carries its own sequence.
        WorldObject loc = animatedLocNear(p);
        check(loc != null, "an animated loc in the loaded scene");
        int anim = loc.getDefinitions().objectAnimation[0];
        f.frames.clear();
        check(Native950QuestPresentation.locAnim(p, loc, anim), "loc animation"); f.drain();
        int[] la = parseLocAnim(bodies(f, ServerPacket.LOC_ANIM).get(0));
        check(la[0] == (loc.getX() & 7) && la[1] == (loc.getY() & 7) && la[2] == loc.getType() && la[3] == loc.getRotation() && la[5] == anim,
                "LOC_ANIM on " + loc.getDefinitions().name + " " + loc.getId() + " shape " + loc.getType() + " with its own sequence " + anim);
        refuses(() -> Native950QuestPresentation.locAnim(p, loc, 999_999), "a non-sequence animation");
        locUsed = loc.getDefinitions().name + " " + loc.getId() + " @" + loc.getX() + "," + loc.getY() + " seq " + anim;
        // Nobody in range: the broadcast calls still check the id before looking for viewers.
        WorldTile nowhere = new WorldTile(origin[0] + 400, origin[1] + 400, 0);
        WorldObject farLoc = new WorldObject(loc.getId(), loc.getType(), loc.getRotation(), nowhere.getX(), nowhere.getY(), 0);
        f.frames.clear();
        check(Native950QuestPresentation.tileGraphic(nowhere, 86) == 0, "a verified graphic on a tile no native player sees reaches nobody");
        refuses(() -> Native950QuestPresentation.tileGraphic(nowhere, 9000), "unverified graphic 9000 with no viewer in range");
        check(Native950QuestPresentation.locAnim(farLoc, anim) == 0, "a real sequence on a loc no native player sees reaches nobody");
        refuses(() -> Native950QuestPresentation.locAnim(farLoc, 999_999), "a non-sequence animation with no viewer in range");
        refuses(() -> Native950QuestPresentation.locAnim(p, null, 999_999), "a non-sequence animation with no loc");
        f.drain();
        check(f.frames.isEmpty(), "and none of them wrote a frame");
    }

    private static WorldObject animatedLocNear(Player p) {
        for (int regionId : p.getMapRegionsIds()) {
            Region region = World.getRegion(regionId, true);
            if (region == null || region.getAllObjects() == null) continue;
            for (WorldObject o : region.getAllObjects()) {
                if (o == null || o.getPlane() != p.getPlane() || o.getType() > 22) continue;
                ObjectDefinitions d = o.getDefinitions();
                if (d != null && d.objectAnimation != null && d.objectAnimation.length == 1 && d.objectAnimation[0] > 0
                        && Native950QuestPresentation.origin(p) != null
                        && Math.abs(o.getX() - p.getX()) < 40 && Math.abs(o.getY() - p.getY()) < 40) return o;
            }
        }
        return null;
    }

    private static void audio(Native950QuestTestFixture f) {
        Player p = f.player;
        f.frames.clear();
        check(Native950QuestPresentation.sound(p, 2986), "sound effect"); check(Native950QuestPresentation.voice(p, 2986), "voice");
        f.drain();
        int[] s = parseSound(bodies(f, ServerPacket.VORBIS_SOUND).get(0));
        check(s[0] == 2986 && s[1] == 1 && s[2] == 0 && s[3] == 255 && s[4] == 256, "VORBIS_SOUND id/loops/delay/volume/rate");
        int[] v = parseSound(bodies(f, ServerPacket.VORBIS_SPEECH_SOUND).get(0));
        check(v[0] == 2986 && v[1] == 1 && v[3] == 255, "VORBIS_SPEECH_SOUND");
        refuses(() -> Native950QuestPresentation.sound(p, 99_999_999), "a sound that is no index-14 archive");
        f.frames.clear();
        check(Native950QuestPresentation.jingle(p, 8695), "Quest Complete 1"); f.drain();
        check(f.audio().contains(8695), "Quest Complete 1 (8695) on the verified MUSIC route");
        refuses(() -> Native950QuestPresentation.jingle(p, 21097), "an unpinned jingle");
        f.frames.clear();
        Native950RegionMusicCatalog.Track lumbridge = new Native950RegionMusicCatalog().lookup(12850);
        boolean was = Native950MusicPlayer.isUnlocked(p, lumbridge.trackId);
        boolean now = Native950QuestPresentation.unlockMusic(p, lumbridge.name); f.drain();
        check(Native950MusicPlayer.isUnlocked(p, lumbridge.trackId), "track unlocked by name");
        check(was || (now && f.said("You have unlocked the music track: " + lumbridge.name + ".")), "the unlock line on the wire");
        refuses(() -> Native950QuestPresentation.unlockMusic(p, "No such track at all"), "an unknown track name");
    }

    /** The 910 senders a quest used to reach for still write nothing to the 950 client. */
    private static void legacySilence(Native950QuestTestFixture f) {
        Player p = f.player;
        f.drain(); f.frames.clear();
        p.getPackets().sendCameraShake(3, 25, 50, 25, 50); p.getPackets().sendStopCameraShake();
        p.getPackets().sendCameraLook(10, 10, 1000); p.getPackets().sendCameraPos(10, 10, 1000); p.getPackets().sendResetCamera();
        p.getPackets().sendHintIcon(new HintIcon()); p.getPackets().sendMusicEffect(1);
        p.getPackets().sendMiniMapStatus(2); p.getPackets().sendBlackOut(2);
        f.drain();
        check(f.frames.isEmpty(), "910 camera/hint/minimap senders are still NO-OP on a native player: " + f.frames.size() + " frames");
    }
}
