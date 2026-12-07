package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cores.CoresManager;
import com.rs.game.World;
import com.rs.game.WorldTile;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.network.modern.Native950GameTransport;
import com.rs.network.modern.Native950Isaac;
import com.rs.network.protocol.modern950.Native950Packets;
import com.rs.network.protocol.modern950.Native950Protocol.ServerPacket;
import io.netty.buffer.ByteBuf;
import io.netty.channel.embedded.EmbeddedChannel;
import io.netty.util.ReferenceCountUtil;

import java.nio.charset.Charset;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.TimeUnit;

/**
 * Level-up celebration acceptance against the real paired 950 cache and the real encrypted
 * transport: every scenario grants experience through the ordinary {@code Skills.addXp} pipeline
 * on a temporary native player and then reads the frames that actually left the channel - the
 * MESSAGE_GAME chat line, the MUSIC jingle frame and the fireworks spotanim queued on the entity.
 * No account file, listener or authentication is involved.
 */
public final class Native950LevelUpAcceptance {
    private static int ticks, frames, checks;

    public static void main(String[] args) throws Exception {
        require(args.length == 1, "Usage: Native950LevelUpAcceptance <950-flat-cache>");
        require(NativeCacheVerification.isEnforced(), "Verification disabled");
        System.setProperty(Native950World.SPAWNS_PROPERTY, "false");
        System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY, "false");
        Cache.initFlatReadOnly(Paths.get(args[0]));
        Native950World.getInstance().execute(() -> {
            require(Native950LevelUp.verifyCacheBindings(), "Level-up bindings unverified");
            try (Fixture f = new Fixture()) {
                noGain(f);
                ordinary(f);
                band(f);
                multiple(f);
                mastery(f);
                trueMastery(f);
                unboundCombatSkill(f);
                exceptionBands(f);
            }
            return null;
        }).get(600, TimeUnit.SECONDS);
        require(CoresManager.getNative950Scheduler().failed() == 0, "Scheduler failed");
        System.out.println("PASS: level-up celebration, " + checks + " scenarios, " + ticks
                + " ticks, " + frames + " decoded encrypted 950 frames; no account write,"
                + " listener or authentication.");
    }

    // ------------------------------------------------------------------ scenarios

    /** Experience that does not complete a level must fire nothing at all. */
    private static void noGain(Fixture f) {
        f.at(Skills.COOKING, 50);
        f.begin();
        f.player.getSkills().addXp(Skills.COOKING, 1);
        f.run(1);
        require(f.player.getSkills().getLevelForXp(Skills.COOKING) == 50, "Fixture gained a level it should not");
        require(f.messages().isEmpty(), "A level-less grant printed " + f.messages());
        require(f.music().isEmpty(), "A level-less grant played " + f.music());
        require(f.player.getNextGraphics1() == null, "A level-less grant queued fireworks");
        done("no level gained: no chat line, no jingle, no fireworks");
    }

    /** One ordinary level: retail chat line, ordinary fireworks, the skill's own 1-49 jingle. */
    private static void ordinary(Fixture f) {
        int level = f.gainOne(Skills.COOKING, 30);
        require(level == 30, "Cooking did not reach 30, reached " + level);
        require(f.messages().size() == 1, "Ordinary level-up printed " + f.messages());
        require(f.messages().get(0).equals("You've just advanced a Cooking level! You have reached level 30."),
                "Wrong chat line: " + f.messages().get(0));
        require(f.graphic() == Native950LevelUp.ORDINARY_GRAPHIC,
                "Wrong fireworks " + f.graphic());
        require(Native950PlayerEffects.isVerifiedGraphic(f.graphic()), "Fireworks are not a verified 950 identity");
        require(f.music().equals(Collections.singletonList(16418)),
                "Wrong jingle for Cooking 30: " + f.music());
        done("ordinary level-up: retail chat line, spotanim 199, Cooking (1-49) jingle 16418");
    }

    /** The wiki's 1-49 / 50+ split has to switch the jingle at 50 and nowhere else. */
    private static void band(Fixture f) {
        int level = f.gainOne(Skills.COOKING, 49);
        require(level == 49, "Cooking did not reach 49");
        require(f.music().equals(Collections.singletonList(16418)), "Level 49 left the 1-49 band: " + f.music());
        level = f.gainOne(Skills.COOKING, 50);
        require(level == 50, "Cooking did not reach 50");
        require(f.music().equals(Collections.singletonList(16139)), "Level 50 did not enter the 50+ band: " + f.music());
        require(f.graphic() == Native950LevelUp.ORDINARY_GRAPHIC, "Level 50 is not a mastery level");
        done("band switch: 49 keeps 16418, 50 moves to 16139");
    }

    /** Several levels in one grant: exactly one celebration, at the final level. */
    private static void multiple(Fixture f) {
        f.at(Skills.WOODCUTTING, 20);
        f.begin();
        f.player.getSkills().addXp(Skills.WOODCUTTING, 40000);
        f.run(1);
        int level = f.player.getSkills().getLevelForXp(Skills.WOODCUTTING);
        require(level >= 22, "Fixture gained " + (level - 20) + " Woodcutting levels, expected at least two");
        require(f.messages().size() == 1, "A multi-level gain printed " + f.messages().size() + " lines");
        require(f.messages().get(0).equals("You've just advanced a Woodcutting level! You have reached level "
                + level + "."), "Multi-level chat line names the wrong level: " + f.messages().get(0));
        require(f.music().size() == 1, "A multi-level gain played " + f.music().size() + " jingles");
        require(f.music().get(0).intValue() == Native950LevelUp.bandJingle(Skills.WOODCUTTING, level),
                "Multi-level jingle does not match the final level's band");
        require(f.graphic() == Native950LevelUp.ORDINARY_GRAPHIC, "Multi-level gain used mastery fireworks");
        done("multiple levels at once: one celebration at level " + level + ", one jingle, one chat line");
    }

    /** Level 99 is skill mastery: the other fireworks, Level Mastery!, and the cap line for a 99 skill. */
    private static void mastery(Fixture f) {
        int level = f.gainOne(Skills.COOKING, 99);
        require(level == 99, "Cooking did not reach 99");
        require(f.graphic() == Native950LevelUp.MASTERY_GRAPHIC, "Level 99 did not use the mastery fireworks");
        require(f.music().equals(Collections.singletonList(Native950LevelUp.event("mastery"))),
                "Level 99 did not play Level Mastery!: " + f.music());
        require(f.messages().size() == 2, "Level 99 printed " + f.messages());
        require(f.messages().get(1).contains("highest possible level in this skill"),
                "Level 99 of a 99-capped skill printed no cap line: " + f.messages().get(1));
        require(!f.messages().get(1).contains("Master Cape"), "A 99-capped skill offered a master cape");

        // Crossing 99 inside a multi-level jump must still be a mastery celebration.
        f.at(Skills.FISHING, 97);
        f.begin();
        f.player.getSkills().addXp(Skills.FISHING, 5_000_000);
        f.run(1);
        int fishing = f.player.getSkills().getLevelForXp(Skills.FISHING);
        require(fishing >= 99 && fishing - 97 >= 2,
                "Fishing did not jump through 99 in one grant, reached " + fishing);
        require(f.graphic() == Native950LevelUp.MASTERY_GRAPHIC, "A jump through 99 lost the mastery fireworks");
        require(f.music().equals(Collections.singletonList(Native950LevelUp.event("mastery"))),
                "A jump through 99 lost Level Mastery!");
        done("level 99: spotanim 1765, Level Mastery! 22669, cap line; a jump through 99 behaves the same");
    }

    /** Level 120 is true skill mastery: the master cape line as well as the cap line. */
    private static void trueMastery(Fixture f) {
        int level = f.gainOne(Skills.HERBLORE, 120);
        require(level == 120, "Herblore did not reach 120, reached " + level);
        require(f.graphic() == Native950LevelUp.MASTERY_GRAPHIC, "Level 120 did not use the mastery fireworks");
        require(f.music().equals(Collections.singletonList(Native950LevelUp.event("mastery"))),
                "Level 120 did not play Level Mastery!: " + f.music());
        require(f.messages().size() == 2, "Level 120 printed " + f.messages());
        require(f.messages().get(1).contains("achieved level 120 Herblore")
                && f.messages().get(1).contains("Master Cape"), "Level 120 printed no master cape line: "
                + f.messages().get(1));
        require(f.messages().get(1).contains("highest possible level in this skill"),
                "Level 120 of a 120-capped skill printed no cap line");
        done("level 120: spotanim 1765, Level Mastery!, master cape and cap lines");
    }

    /**
     * The five combat skills have no published jingle id, so an ordinary level in one of them
     * plays nothing; when the same level-up also raises the combat level, retail's Combat Level Up!
     * jingle is played instead. The fireworks and the chat line are unaffected either way.
     */
    private static void unboundCombatSkill(Fixture f) {
        require(Native950LevelUp.bandJingle(Skills.ATTACK, 30) < 0, "Attack unexpectedly has a bound jingle");
        // The combat script divides the weighted melee total by four, so only some Attack levels
        // move the combat level. Walk a run of them and require both outcomes to appear.
        int silent = 0, combat = 0;
        for (int level = 31; level <= 42; level++) {
            f.at(Skills.ATTACK, level - 1);
            int before = f.player.getSkills().getCombatLevelWithSummoning();
            int gained = f.gainOne(Skills.ATTACK, level);
            require(gained == level, "Attack did not reach " + level + ", reached " + gained);
            int after = f.player.getSkills().getCombatLevelWithSummoning();
            require(f.messages().size() == 1, "Attack level-up printed " + f.messages());
            require(f.graphic() == Native950LevelUp.ORDINARY_GRAPHIC, "Attack level-up lost its fireworks");
            if (after > before) {
                require(f.music().equals(Collections.singletonList(Native950LevelUp.event("combat"))),
                        "A combat-level gain did not play Combat Level Up!: " + f.music());
                combat++;
            } else {
                require(f.music().isEmpty(), "An unbound skill jingle was invented: " + f.music());
                silent++;
            }
        }
        require(combat > 0 && silent > 0, "Attack run covered only one branch: "
                + combat + " combat-level gains, " + silent + " silent");
        done("Attack 31..42: fireworks and chat line every time, Combat Level Up! 8614 on the "
                + combat + " combat-level gains, no invented jingle on the other " + silent);
    }

    /** Archaeology and Necromancy do not use the 1-49/50+ split; their own bands must be honoured. */
    private static void exceptionBands(Fixture f) {
        require(Native950LevelUp.bandJingle(Skills.ARCHAEOLOGY, 40) == 66728, "Archaeology 1-49 band");
        require(Native950LevelUp.bandJingle(Skills.ARCHAEOLOGY, 98) == 66730, "Archaeology 50-98 band");
        require(Native950LevelUp.bandJingle(Skills.ARCHAEOLOGY, 110) == 59334, "Archaeology 99-120 band");
        require(Native950LevelUp.bandJingle(Skills.NECROMANCY, 98) == 81844, "Necromancy 1-98 band");
        require(Native950LevelUp.bandJingle(Skills.NECROMANCY, 119) == 81840, "Necromancy 99-120 band");
        int level = f.gainOne(Skills.ARCHAEOLOGY, 105);
        require(level == 105, "Archaeology did not reach 105, reached " + level);
        require(f.music().equals(Collections.singletonList(59334)),
                "Archaeology 105 did not use its 99-120 band: " + f.music());
        require(f.graphic() == Native950LevelUp.ORDINARY_GRAPHIC, "105 is not a mastery level");
        done("Archaeology/Necromancy exception bands, including a live Archaeology 105 level-up");
    }

    // ------------------------------------------------------------------ fixture

    private static final class Fixture implements AutoCloseable {
        final int[] incoming = {9, 5, 0, 2}, outgoing = {59, 55, 50, 52};
        final Native950Isaac cipher = new Native950Isaac(outgoing);
        final Native950GameTransport transport =
                new Native950GameTransport(new Native950Isaac(incoming), new Native950Isaac(outgoing),
                        Thread.currentThread());
        final EmbeddedChannel channel = new EmbeddedChannel(transport);
        final List<String> messages = new ArrayList<String>();
        final List<Integer> music = new ArrayList<Integer>();
        final Player player;
        final Native950Interactions input;

        Fixture() {
            player = Player.createNative950("level-up", new WorldTile(3217, 3258, 0), channel);
            player.setActive(true); player.setRunning(true); Native950World.installVarpSink(player);
            World.addNative950Player(player, 1); World.updateEntityRegion(player);
            player.loadMapRegions(); player.setClientHasLoadedMapRegion();
            Native950ItemCatalog catalog =
                    new Native950ItemCatalog(Collections.<Native950ItemCatalog.Entry>emptyList()).withLegacyDrops();
            Native950Content.BankUi bank = new Native950Content.BankUi(517, 201, 15, 317, 39, new int[11], new int[11],
                    Collections.emptyList(), Collections.emptyList());
            input = new Native950Interactions(player, channel, new Native950Content(catalog, bank), null, null);
            input.bootstrap(); drain(); begin();
        }

        /** Parks a stat one experience point below the threshold of {@code level}. */
        void at(int skill, int level) {
            player.getSkills().setXpWithoutRefresh(skill, Skills.getXPForLevel(skill, level));
            player.getSkills().setLevelWithoutRefresh(skill, level);
            player.resetMasks();
        }

        /**
         * Grants the smallest amount of experience that completes {@code level} and returns the
         * level actually reached, so an assertion sees the real outcome rather than the intent.
         */
        int gainOne(int skill, int level) {
            player.getSkills().setXpWithoutRefresh(skill, Skills.getXPForLevel(skill, level) - 1);
            player.getSkills().setLevelWithoutRefresh(skill, level - 1);
            player.resetMasks();
            begin();
            player.getSkills().addXp(skill, 1);
            run(1);
            return player.getSkills().getLevelForXp(skill);
        }

        /** Clears the collected output so one scenario cannot read another's frames. */
        void begin() {
            player.resetMasks();
            drain();
            messages.clear();
            music.clear();
        }

        List<String> messages() { return messages; }
        List<Integer> music() { return music; }
        int graphic() {
            return player.getNextGraphics1() == null ? -1 : player.getNextGraphics1().getId();
        }

        void run(int count) {
            for (int i = 0; i < count; i++) {
                ticks++;
                input.beginTick(); player.processEntity(); player.processEntityUpdate(); input.afterMovement();
                channel.write(Native950Packets.tickEnd()); drain();
                // resetMasks() is deliberately NOT called: the queued spotanim is what the
                // scenario asserts, and processEntityUpdate has already published it.
            }
        }

        void drain() {
            channel.flush(); channel.runPendingTasks();
            Object message;
            while ((message = channel.readOutbound()) != null) try {
                require(message instanceof ByteBuf, "Transport emitted non-bytes");
                ByteBuf bytes = (ByteBuf) message;
                while (bytes.isReadable()) {
                    int opcode = (bytes.readUnsignedByte() - cipher.getAsInt()) & 255;
                    if (opcode >= 128)
                        opcode = ((opcode - 128) << 8) | ((bytes.readUnsignedByte() - cipher.getAsInt()) & 255);
                    ServerPacket kind = null;
                    for (ServerPacket row : ServerPacket.values()) if (row.opcode() == opcode) { kind = row; break; }
                    require(kind != null, "Unrecognized 950 opcode " + opcode);
                    int length = kind.size();
                    if (length == -1) length = bytes.readUnsignedByte();
                    else if (length == -2) length = bytes.readUnsignedShort();
                    require(length >= 0 && length <= bytes.readableBytes(), "Bad 950 frame length " + kind);
                    int start = bytes.readerIndex();
                    if (kind == ServerPacket.MESSAGE_GAME) messages.add(chatText(bytes, start, length));
                    else if (kind == ServerPacket.MUSIC) music.add(Integer.valueOf(bytes.getInt(start)));
                    bytes.skipBytes(length);
                    frames++;
                }
            } finally { ReferenceCountUtil.release(message); }
            channel.checkException();
            require(channel.isActive() && transport.terminalFailure() == null,
                    "Level-up transport failed: " + transport.terminalFailure());
        }

        /** MESSAGE_GAME body: smart type, four unused bytes, a sender-name flag, then the strings. */
        private String chatText(ByteBuf bytes, int start, int length) {
            int at = start;
            int type = bytes.getUnsignedByte(at++);
            if (type >= 128) at++;
            at += 4;
            int flags = bytes.getUnsignedByte(at++);
            int strings = 1 + ((flags & 1) != 0 ? 1 : 0) + ((flags & 2) != 0 ? 1 : 0);
            String last = "";
            for (int i = 0; i < strings; i++) {
                int end = at;
                while (end < start + length && bytes.getByte(end) != 0) end++;
                byte[] raw = new byte[end - at];
                bytes.getBytes(at, raw);
                last = new String(raw, Charset.forName("windows-1252"));
                at = end + 1;
            }
            return last;
        }

        public void close() {
            input.close();
            World.removeNative950Player(player);
            channel.finishAndReleaseAll();
        }
    }

    private static void done(String what) { checks++; System.out.println("PASS: " + what); }

    private static void require(boolean value, String message) { if (!value) throw new AssertionError(message); }
}
