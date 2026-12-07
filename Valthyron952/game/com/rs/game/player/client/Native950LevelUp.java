package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.filestore.store.Index;
import com.rs.game.Graphics;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.network.packet.PacketDispatcher;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.TreeMap;

/**
 * The native 950 level-up celebration: the fireworks over the character, the skill's jingle and
 * the chat line, in place of the bare {@code MESSAGE_GAME} the native branch used to send.
 *
 * <p><b>What retail does</b> (RS3 wiki, <a href="https://runescape.wiki/w/Skills">Skills</a>,
 * <a href="https://runescape.wiki/w/Jingles">Jingles</a>,
 * <a href="https://runescape.wiki/w/Skill_mastery">Skill mastery</a>,
 * <a href="https://runescape.wiki/w/Transcript:Skills">Transcript:Skills</a>): a level-up plays
 * fireworks over the player, prints a chat line, opens a level-up display, and plays that skill's
 * own jingle - each skill has a distinct jingle for levels 1-49 and another for 50 and above.
 * Level 99 has "a different fireworks animation that can be heard by everyone nearby" and the
 * shared <i>Level Mastery!</i> jingle, which the wiki says is played "at levels 99, 120, 150, and
 * any 10m XP intervals past level 99".
 *
 * <p><b>What this class drives</b>: the fireworks (index-21 spotanim, through the already proven
 * {@link Native950PlayerEffects} bridge) and the jingle (an index-40 audio resource through the
 * verified {@code MUSIC} packet), plus the chat line. The level-up <i>interface</i> is NOT bound:
 * see {@code reports/level-up.md}. Nothing here is a guessed id - every spotanim and every audio
 * archive is pinned by SHA-256 in {@code resources/native950/level-up-950.properties} and
 * re-checked against the running cache by {@link #verifyCacheBindings()}.
 *
 * <p><b>Known gap</b>: the RS3 wiki publishes no cache id for the Attack, Strength, Defence,
 * Magic or Ranged level-up jingles, nor for Slayer 50+, so those bands play no skill jingle
 * rather than an invented archive. A level-up in one of them that also raises the combat level
 * still plays the verified <i>Combat Level Up!</i> jingle, which is what retail plays then.
 */
public final class Native950LevelUp {

    /** Ordinary level-up fireworks; index-21 definition 199, byte-identical in the 910 and 950 caches. */
    public static final int ORDINARY_GRAPHIC = 199;
    /** Skill-mastery fireworks; index-21 definition 1765, byte-identical in the 910 and 950 caches. */
    public static final int MASTERY_GRAPHIC = 1765;

    /** Skill mastery (skillcape). */
    public static final int MASTERY_LEVEL = 99;
    /** True skill mastery (master skillcape). */
    public static final int TRUE_MASTERY_LEVEL = 120;
    /** The highest combat level this cache's stat caps allow; see Skills.clientCombatLevel. */
    public static final int MAX_COMBAT_LEVEL = 152;

    static final String PINS = "/native950/level-up-950.properties";
    static final String TABLE = "/native950/level-up-jingles-950.tsv";

    /** skill -&gt; ascending band start level -&gt; index-40 audio archive. */
    private static final Map<Integer, TreeMap<Integer, Integer>> BANDS;
    /** Event jingles keyed by the TSV's {@code event.*} key, without the prefix. */
    private static final Map<String, Integer> EVENTS;
    /** Every archive the table names, for the startup pin sweep. */
    private static final List<Integer> ARCHIVES;
    private static final Properties PROPERTIES = new Properties();

    private static Object verifiedStore;
    private static Object jingleStore;
    private static final java.util.concurrent.ConcurrentMap<Integer, Boolean> JINGLES_CHECKED =
            new java.util.concurrent.ConcurrentHashMap<Integer, Boolean>();

    static {
        try (InputStream in = Native950LevelUp.class.getResourceAsStream(PINS)) {
            if (in == null) throw new IllegalStateException("Missing 950 level-up bindings " + PINS);
            PROPERTIES.load(in);
        } catch (IOException error) {
            throw new ExceptionInInitializerError(error);
        }
        if (!"1".equals(PROPERTIES.getProperty("format")) || !"950".equals(PROPERTIES.getProperty("revision")))
            throw new ExceptionInInitializerError("Unexpected 950 level-up binding format");

        Map<Integer, TreeMap<Integer, Integer>> bands = new LinkedHashMap<Integer, TreeMap<Integer, Integer>>();
        Map<String, Integer> events = new LinkedHashMap<String, Integer>();
        List<Integer> archives = new ArrayList<Integer>();
        for (String[] row : rows()) {
            if (row.length < 4) throw new ExceptionInInitializerError("Short 950 level-up jingle row");
            String key = row[0].trim();
            int skill = Integer.parseInt(row[1].trim());
            int minLevel = Integer.parseInt(row[2].trim());
            int archive = Integer.parseInt(row[3].trim());
            if (archive < 0) throw new ExceptionInInitializerError("Negative 950 jingle archive");
            if (PROPERTIES.getProperty("jingle." + archive) == null)
                throw new ExceptionInInitializerError("Unpinned 950 jingle archive " + archive);
            archives.add(Integer.valueOf(archive));
            if ("band".equals(key)) {
                if (skill < 0 || skill >= Skills.SKILL_COUNT || minLevel < 1 || minLevel > 120)
                    throw new ExceptionInInitializerError("Invalid 950 jingle band " + skill + "/" + minLevel);
                TreeMap<Integer, Integer> perSkill = bands.get(Integer.valueOf(skill));
                if (perSkill == null) bands.put(Integer.valueOf(skill), perSkill = new TreeMap<Integer, Integer>());
                if (perSkill.put(Integer.valueOf(minLevel), Integer.valueOf(archive)) != null)
                    throw new ExceptionInInitializerError("Duplicate 950 jingle band " + skill + "/" + minLevel);
            } else if (key.startsWith("event.")) {
                if (events.put(key.substring("event.".length()), Integer.valueOf(archive)) != null)
                    throw new ExceptionInInitializerError("Duplicate 950 jingle event " + key);
            } else {
                throw new ExceptionInInitializerError("Unknown 950 jingle row key " + key);
            }
        }
        for (String required : new String[] {"mastery", "combat", "maxcombat", "maxlevel"})
            if (!events.containsKey(required))
                throw new ExceptionInInitializerError("Missing 950 jingle event " + required);
        BANDS = Collections.unmodifiableMap(bands);
        EVENTS = Collections.unmodifiableMap(events);
        ARCHIVES = Collections.unmodifiableList(archives);
    }

    private Native950LevelUp() { }

    private static List<String[]> rows() {
        List<String[]> rows = new ArrayList<String[]>();
        try (InputStream in = Native950LevelUp.class.getResourceAsStream(TABLE)) {
            if (in == null) throw new IllegalStateException("Missing 950 level-up jingle table " + TABLE);
            BufferedReader reader = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8));
            String line;
            while ((line = reader.readLine()) != null) {
                String trimmed = line.trim();
                if (trimmed.isEmpty() || trimmed.startsWith("#")) continue;
                rows.add(line.split("\t"));
            }
        } catch (IOException error) {
            throw new IllegalStateException(error);
        }
        return rows;
    }

    // ------------------------------------------------------------------ pure planning

    /** What one level-up should show, play and print. Nothing here reads the world or the cache. */
    public static final class Celebration {
        public final int skill, level, graphic, jingle;
        public final boolean mastery;
        public final String message, milestone;

        Celebration(int skill, int level, int graphic, int jingle, boolean mastery,
                    String message, String milestone) {
            this.skill = skill; this.level = level; this.graphic = graphic; this.jingle = jingle;
            this.mastery = mastery; this.message = message; this.milestone = milestone;
        }
        /** -1 when this cache publishes no jingle for the band, so nothing is played. */
        public boolean hasJingle() { return jingle >= 0; }
        @Override public String toString() {
            return "Celebration[skill=" + skill + ",level=" + level + ",graphic=" + graphic
                    + ",jingle=" + jingle + ",mastery=" + mastery + "]";
        }
    }

    /**
     * Plans the celebration for a gain from {@code oldLevel} to {@code newLevel}.
     *
     * @param combatBefore  members combat level before this level-up
     * @param combatAfter   members combat level after it
     * @param maxTotalLevel whether every stat is now at its own cache cap
     * @return the plan, or null when no level was gained (so nothing fires)
     */
    public static Celebration plan(int skill, int oldLevel, int newLevel,
                                   int combatBefore, int combatAfter, boolean maxTotalLevel) {
        if (skill < 0 || skill >= Skills.SKILL_COUNT) return null;
        if (newLevel <= oldLevel) return null;
        boolean crossedMastery = crossed(oldLevel, newLevel, MASTERY_LEVEL)
                || crossed(oldLevel, newLevel, TRUE_MASTERY_LEVEL);
        int graphic = crossedMastery ? MASTERY_GRAPHIC : ORDINARY_GRAPHIC;

        // One audio channel, so exactly one jingle is chosen. Retail can layer the shared
        // celebration sounds over the skill jingle; this order plays the rarer achievement.
        int jingle;
        if (maxTotalLevel) jingle = event("maxlevel");
        else if (crossedMastery) jingle = event("mastery");
        else if (combatAfter >= MAX_COMBAT_LEVEL && combatBefore < MAX_COMBAT_LEVEL) jingle = event("maxcombat");
        else {
            int band = bandJingle(skill, newLevel);
            jingle = band >= 0 ? band : (combatAfter > combatBefore ? event("combat") : -1);
        }

        String name = Skills.SKILL_NAME[skill];
        String message = "You've just advanced a" + (startsWithVowel(name) ? "n" : "") + " " + name
                + " level! You have reached level " + newLevel + ".";
        String milestone = milestone(skill, oldLevel, newLevel, maxTotalLevel);
        return new Celebration(skill, newLevel, graphic, jingle, crossedMastery, message, milestone);
    }

    /**
     * The red milestone line retail adds at a cap or at level 120, exactly as
     * <a href="https://runescape.wiki/w/Transcript:Skills">Transcript:Skills</a> records it.
     * Null when this level-up hits none of them.
     */
    private static String milestone(int skill, int oldLevel, int newLevel, boolean maxTotalLevel) {
        int cap = Skills.getLevelCap(skill);
        StringBuilder out = new StringBuilder();
        if (crossed(oldLevel, newLevel, TRUE_MASTERY_LEVEL) && cap >= TRUE_MASTERY_LEVEL)
            out.append("Well done! You've achieved level 120 ").append(Skills.SKILL_NAME[skill])
               .append("! You can now purchase a Master Cape from the respective skill master.");
        if (crossed(oldLevel, newLevel, cap)) {
            if (out.length() != 0) out.append(' ');
            out.append("Well done! You've achieved the highest possible level in this skill!");
        }
        if (maxTotalLevel) {
            if (out.length() != 0) out.append(' ');
            out.append("Well done! You've achieved the highest possible total level!");
        }
        return out.length() == 0 ? null : out.toString();
    }

    /** True when a gain from {@code oldLevel} to {@code newLevel} passes through {@code level}. */
    static boolean crossed(int oldLevel, int newLevel, int level) {
        return oldLevel < level && newLevel >= level;
    }

    private static boolean startsWithVowel(String name) {
        char first = name.isEmpty() ? 'x' : Character.toUpperCase(name.charAt(0));
        return first == 'A' || first == 'E' || first == 'I' || first == 'O' || first == 'U';
    }

    /** The index-40 archive for this skill's level band, or -1 when the wiki publishes none. */
    public static int bandJingle(int skill, int level) {
        TreeMap<Integer, Integer> perSkill = BANDS.get(Integer.valueOf(skill));
        if (perSkill == null) return -1;
        Map.Entry<Integer, Integer> entry = perSkill.floorEntry(Integer.valueOf(level));
        return entry == null ? -1 : entry.getValue().intValue();
    }

    /** One of the shared celebration jingles: mastery, combat, maxcombat, maxlevel. */
    public static int event(String key) {
        Integer archive = EVENTS.get(key);
        if (archive == null) throw new IllegalArgumentException("Unknown 950 jingle event " + key);
        return archive.intValue();
    }

    /** Every audio archive this feature can play, ascending, for tests and the pin sweep. */
    public static List<Integer> archives() { return ARCHIVES; }

    /**
     * Cache script 1432's members branch, restated over explicit base levels so the celebration can
     * ask what the combat level was BEFORE this level-up without mutating anything. It must agree
     * with {@code Skills.getCombatLevelWithSummoning()}; {@code Native950LevelUpTest} asserts that
     * against a real {@code Skills} instance rather than trusting the copy.
     */
    public static int combatLevel(int attack, int strength, int ranged, int magic, int necromancy,
                                  int defence, int constitution, int prayer, int summoning) {
        int highest = attack + strength;
        if (ranged * 2 > highest) highest = ranged * 2;
        if (magic * 2 > highest) highest = magic * 2;
        if (necromancy * 2 > highest) highest = necromancy * 2;
        return ((highest * 13) / 10 + defence + constitution + prayer / 2 + summoning / 2) / 4;
    }

    /** The same script over a live stat set, with one stat forced to {@code overrideLevel}. */
    public static int combatLevel(Skills skills, int overrideSkill, int overrideLevel) {
        return combatLevel(
                base(skills, Skills.ATTACK, overrideSkill, overrideLevel),
                base(skills, Skills.STRENGTH, overrideSkill, overrideLevel),
                base(skills, Skills.RANGE, overrideSkill, overrideLevel),
                base(skills, Skills.MAGIC, overrideSkill, overrideLevel),
                base(skills, Skills.NECROMANCY, overrideSkill, overrideLevel),
                base(skills, Skills.DEFENCE, overrideSkill, overrideLevel),
                base(skills, Skills.HITPOINTS, overrideSkill, overrideLevel),
                base(skills, Skills.PRAYER, overrideSkill, overrideLevel),
                base(skills, Skills.SUMMONING, overrideSkill, overrideLevel));
    }

    private static int base(Skills skills, int skill, int overrideSkill, int overrideLevel) {
        return skill == overrideSkill ? overrideLevel : skills.getLevelForXp(skill);
    }

    /** True when every stat sits at its own cache cap, the rule SkillsListener's news uses. */
    public static boolean maxTotalLevel(Skills skills) {
        for (int skill = 0; skill < Skills.SKILL_COUNT; skill++)
            if (skills.getLevelForXp(skill) < Skills.getLevelCap(skill)) return false;
        return true;
    }

    // ------------------------------------------------------------------ live celebration

    /**
     * Fires the celebration for a native 950 player whose {@code skill} just moved from
     * {@code oldLevel} to its current level. Safe to call for any player: a legacy client,
     * a missing cache or an unverified asset simply loses that part of the celebration, and
     * the chat line is always printed.
     *
     * @return the plan that was applied, or null when no level was gained
     */
    public static Celebration celebrate(Player player, int skill, int oldLevel) {
        if (player == null) return null;
        Skills skills = player.getSkills();
        int newLevel = skills.getLevelForXp(skill);
        Celebration plan = plan(skill, oldLevel, newLevel,
                combatLevel(skills, skill, oldLevel), skills.getCombatLevelWithSummoning(),
                maxTotalLevel(skills));
        if (plan == null) return null;
        Native950Discord.levels(player, skill, oldLevel, newLevel);
        apply(player, plan);
        Native950SkillcapeTrim.afterLevelUp(player, skill, oldLevel, newLevel);
        Native950LiveBots.levelUp(player, skill, newLevel);
        return plan;
    }

    /** Emits one planned celebration. Split out so the acceptance can drive a plan directly. */
    public static void apply(Player player, Celebration plan) {
        if (player == null || plan == null) return;
        player.getPackets().sendGameMessage(plan.message);
        if (plan.milestone != null) player.sendMessage("<col=ff0000>" + plan.milestone + "</col>");
        if (!player.isNative950()) return;
        if (Native950PlayerEffects.isVerifiedGraphic(plan.graphic))
            player.setNextGraphics(new Graphics(plan.graphic));
        if (plan.hasJingle()) jingle(player, plan.jingle);
    }

    /**
     * Plays one index-40 audio resource. The 950 client has exactly one verified audio frame -
     * {@code MUSIC} (native opcode 107), which REPLACES the streamed track - so a jingle is sent
     * through the session's regional-music owner, which restores the region's track when the
     * client reports the jingle finished. With no session attached (acceptance fixtures) the
     * frame still goes out directly.
     */
    private static void jingle(Player player, int archive) {
        if (!pinnedJingle(archive)) return;
        PacketDispatcher packets = player.getPackets();
        if (packets instanceof Native950PacketDispatcher)
            ((Native950PacketDispatcher) packets).sendNative950Jingle(archive);
    }

    // ------------------------------------------------------------------ cache identity

    /** Re-checks every pinned identity against the running cache. Wired into Native950CachePreflight. */
    public static synchronized boolean verifyCacheBindings() {
        if (Cache.STORE == null || !Cache.isFlatReadOnly())
            throw new IllegalStateException("The 950 level-up celebration requires the paired flat cache");
        if (verifiedStore == Cache.STORE) return true;
        boolean valid = true;
        Index spotanims = index(21);
        for (int id : new int[] {ORDINARY_GRAPHIC, MASTERY_GRAPHIC}) {
            byte[] definition = spotanims == null ? null : spotanims.getFile(id >>> 8, id & 255);
            valid &= NativeCacheVerification.requireBinding("950 level-up", "21/" + (id >>> 8) + "/" + (id & 255),
                    PROPERTIES.getProperty("spotanim." + id), sha256(definition));
            // The fireworks only reach the wire through the player-effect identity table.
            if (!Native950PlayerEffects.isVerifiedGraphic(id))
                throw new IllegalStateException("950 level-up fireworks " + id
                        + " is not in the player-effect identity table");
        }
        for (Integer archive : ARCHIVES)
            valid &= NativeCacheVerification.requireBinding("950 level-up", "40/" + archive,
                    PROPERTIES.getProperty("jingle." + archive), sha256(container(archive.intValue())));
        if (valid) verifiedStore = Cache.STORE;
        return valid;
    }

    /**
     * True when this archive is in the table and still matches its pin on the running cache.
     * Memoised per store: the preflight is a separate program, so the first level-up of a session
     * is what checks the pin, and a 50 KB container must not be re-hashed on every level after it.
     */
    static boolean pinnedJingle(int archive) {
        if (Cache.STORE == null || !Cache.isFlatReadOnly()) return false;
        synchronized (Native950LevelUp.class) {
            if (jingleStore != Cache.STORE) { jingleStore = Cache.STORE; JINGLES_CHECKED.clear(); }
        }
        Boolean cached = JINGLES_CHECKED.get(Integer.valueOf(archive));
        if (cached != null) return cached.booleanValue();
        String expected = PROPERTIES.getProperty("jingle." + archive);
        boolean valid = expected != null && expected.equals(sha256(container(archive)));
        JINGLES_CHECKED.put(Integer.valueOf(archive), Boolean.valueOf(valid));
        return valid;
    }

    private static byte[] container(int archive) {
        Index audio = index(40);
        if (audio == null || !audio.archiveExists(archive)) return null;
        // The raw container, not the decompressed audio: the audio itself is megabytes per sweep.
        return audio.getMainFile().getArchiveData(archive);
    }

    private static Index index(int id) {
        if (Cache.STORE == null || Cache.STORE.getIndexes() == null) return null;
        Index[] indexes = Cache.STORE.getIndexes();
        return id >= 0 && id < indexes.length ? indexes[id] : null;
    }

    private static String sha256(byte[] bytes) {
        if (bytes == null) return "missing";
        try {
            StringBuilder hex = new StringBuilder();
            for (byte value : MessageDigest.getInstance("SHA-256").digest(bytes))
                hex.append(String.format("%02x", value & 255));
            return hex.toString();
        } catch (NoSuchAlgorithmException impossible) {
            throw new AssertionError("SHA-256 required by Java", impossible);
        }
    }
}
