package com.rs.game.player.client;

import com.rs.game.WorldObject;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import java.io.BufferedReader;
import java.io.IOException;
import java.util.*;

/**
 * BIG8 PASS 2 Archaeology: research rows, study scenery and hireable researchers.
 *
 * <ul>
 * <li>Research: {@code archaeology/research-950.tsv} = the cache's table-90 rows (index, general/special, dig-site row,
 *     reward items) joined by name with the RS3 wiki bucket {@code infobox_research_details} (level, minutes,
 *     experience, chronotes). 9 general dig-site expeditions and 63 special research.</li>
 * <li>Study scenery: each special research is unlocked by studying one dig-site object ([[Research]], each research
 *     page's "Research notes"). In the 950 map these are multilocs (base id, varbit): value 0 shows the "Study" object,
 *     1 the studied one (varps 9297/9298/11740 bits, decoded 28 Sep 2026). Writings of the Walls need the master
 *     archaeologist's outfit (varbit 46701 = 1 shows the strange writing).</li>
 * <li>Researchers: DB table 91 rows (id, tier, speed %, cost %, perk) with the wiki's recruitment rules.</li>
 * </ul>
 */
public final class Native950ArchaeologyResearchData {
    private Native950ArchaeologyResearchData() { }

    // --------------------------------------------------------------------- research rows
    public static final class Research {
        public final int index, dbRow, siteRow, level, minutes, chronotes;
        public final boolean general;
        public final String name, unlock;
        public final double xp;
        public final int[][] rewards;
        public final int[] studyObjects;
        Research(String[] c) {
            index = Integer.parseInt(c[0]); dbRow = Integer.parseInt(c[1]); general = "G".equals(c[2]); name = c[3];
            siteRow = Integer.parseInt(c[4]); level = Integer.parseInt(c[5]); minutes = c[6].isEmpty() ? 40 : Integer.parseInt(c[6]);
            xp = Double.parseDouble(c[7]); chronotes = c[8].isEmpty() ? 0 : Integer.parseInt(c[8]);
            List<int[]> r = new ArrayList<>();
            if (c.length > 9 && !c[9].isEmpty()) for (String s : c[9].split(";")) { String[] kv = s.split(":"); r.add(new int[]{Integer.parseInt(kv[0]), Integer.parseInt(kv[1])}); }
            rewards = r.toArray(new int[0][]);
            unlock = c.length > 10 ? c[10] : "";
            List<Integer> o = new ArrayList<>();
            if (c.length > 11 && !c[11].isEmpty()) for (String s : c[11].split(";")) o.add(Integer.parseInt(s.trim()));
            studyObjects = new int[o.size()]; for (int i = 0; i < studyObjects.length; i++) studyObjects[i] = o.get(i);
        }
    }
    private static List<Research> rows;
    public static synchronized List<Research> all() {
        if (rows != null) return rows;
        List<Research> out = new ArrayList<>();
        try (BufferedReader in = new BufferedReader(Native950ArchaeologyAssets.reader("archaeology/research-950.tsv"))) {
            for (String line = in.readLine(); line != null; line = in.readLine()) {
                if (line.isEmpty() || line.charAt(0) == '#') continue;
                out.add(new Research(line.split("\t", -1)));
            }
        } catch (IOException e) { throw new IllegalStateException(e); }
        rows = Collections.unmodifiableList(out);
        return rows;
    }
    public static Research byIndex(int index) { for (Research r : all()) if (r.index == index) return r; return null; }
    public static Research byName(String name) { for (Research r : all()) if (r.name.equals(name)) return r; return null; }
    /** The special research unlocked by studying this object (Study-state id), or null. */
    public static Research byStudyObject(int id) { for (Research r : all()) for (int o : r.studyObjects) if (o == id) return r; return null; }
    /** The general expedition of a pass-1 site name ("Kharid-et" -> "Kharid-et Dig Site"). */
    public static Research general(String site) { return byName(site + " Dig Site"); }

    // --------------------------------------------------------------------- study scenery
    /** {studyId, baseId, varbit, studiedValue, researchIndex}; value 0 of the varbit shows the study object unless noted. */
    static final int[][] STUDY = {
            {116607, 116606, 46765, 1, 6}, {116610, 116609, 46766, 1, 7}, {116613, 116612, 46767, 1, 8}, {116616, 116615, 46768, 1, 9},
            {116619, 116618, 46769, 1, 10}, {116622, 116621, 46770, 1, 11}, {116625, 116624, 46771, 1, 12},
            {116781, 116780, 46772, 1, 13}, {116784, 116783, 46773, 1, 14}, {116787, 116786, 46774, 1, 15}, {116790, 116789, 46775, 1, 16},
            {116793, 116792, 46776, 1, 17}, {116795, 116794, 46777, 1, 18},
            {117047, 117046, 46778, 1, 19}, {117050, 117049, 46779, 1, 20}, {117053, 117052, 46780, 1, 21}, {117056, 117055, 46781, 1, 22},
            {117059, 117058, 46782, 1, 23}, {117062, 117061, 46783, 1, 24}, {117065, 117064, 46784, 1, 25},
            {117144, 117143, 46785, 1, 26}, {117147, 117146, 46786, 1, 27}, {117150, 117149, 46787, 1, 28}, {117153, 117152, 46788, 1, 29},
            {117156, 117155, 46789, 1, 30}, {117140, 117139, 47252, 4, 31},
            {117224, 117223, 46791, 1, 32}, {117227, 117226, 46792, 1, 33}, {117230, 117229, 46793, 1, 34}, {117233, 117232, 46794, 1, 35},
            {117236, 117235, 46795, 1, 36}, {117239, 117238, 47296, 1, 37},
            {119012, 119011, 48118, 1, 48}, {119015, 119014, 48119, 1, 49}, {119018, 119017, 48120, 1, 50}, {119021, 119020, 48160, 1, 51},
            {119026, 119025, 37067, 2, 52},
            {121107, 121106, 49863, 1, 57}, {121110, 121109, 49864, 1, 58}, {121113, 121112, 49866, 1, 60}, {121116, 121115, 49867, 1, 61},
            {121129, 121127, 49900, 2, 59},
            {130283, 130282, 55593, 1, 64}, {130286, 130285, 55594, 1, 65}, {130289, 130288, 55623, 1, 66}, {130294, 130293, 55596, 1, 67},
            {130297, 130296, 55624, 1, 68},
            {137391, 137390, 61048, 1, 70}, {137394, 137393, 61049, 1, 71}, {137397, 137396, 61050, 1, 72}};
    /** Writings of the Walls: strange writing base ids 116458-116462 -> research 42-46 (Kharid-et, Infernal Source,
     * Everlight, Stormguard, Warforge; wiki pins 116463-116467 in that order), all shown by varbit 46701. */
    static final int WRITING_BASE = 116458, WRITING_VARBIT = 46701, WRITING_RESEARCH = 42;
    /** The study row for a clicked object id (base or study id), or null. */
    static int[] study(int objectId) {
        for (int[] s : STUDY) if (s[0] == objectId || s[1] == objectId) return s;
        return null;
    }
    static int writing(int objectId) { int k = objectId - WRITING_BASE; if (k >= 0 && k < 5) return WRITING_RESEARCH + k; k = objectId - (WRITING_BASE + 5); return k >= 0 && k < 5 ? WRITING_RESEARCH + k : -1; }
    public static boolean isStudy(WorldObject o) { return o != null && (study(o.getId()) != null || writing(o.getId()) >= 0); }

    // --------------------------------------------------------------------- researchers
    public static final class Researcher {
        public final int id, tier, speed, cost, perk, minLevel, recruitItem, qualification;
        public final String name, requirement;
        Researcher(int id, String name, int tier, int speed, int cost, int perk, int qualification, int minLevel, int recruitItem, String requirement) {
            this.id = id; this.name = name; this.tier = tier; this.speed = speed; this.cost = cost; this.perk = perk;
            this.qualification = qualification; this.minLevel = minLevel; this.recruitItem = recruitItem; this.requirement = requirement;
        }
    }
    /** Perks (table 91 column 8): 1 Resourceful, 2 Extra Resourceful, 3 Third Age Expert, 4 artefact chance,
     * 5 Taskmistress, 6 Meticulous (+10% XP), 7 Zealous (free), 8 Treasure Hoarder (tetracompass). */
    public static final int RESOURCEFUL = 1, EXTRA_RESOURCEFUL = 2, THIRD_AGE_EXPERT = 3, ARTEFACT_CHANCE = 4, TASKMISTRESS = 5,
            METICULOUS = 6, ZEALOUS = 7, TREASURE_HOARDER = 8;
    static final int A = Native950ArchaeologyState.ASSISTANT, AS = Native950ArchaeologyState.ASSOCIATE, P = Native950ArchaeologyState.PROFESSOR,
            G = Native950ArchaeologyState.GUILDMASTER;
    /** Table 91 rows (speed/cost from columns 6/7; Vanescula's +12% speed from the wiki) and the wiki recruitment rules.
     * Quest, totem and achievement requirements stay ungated until those systems exist natively (standing rule). */
    public static final Researcher[] RESEARCHERS = {
            new Researcher(1, "Jimmy", 1, 0, 0, 0, A, 0, -1, ""),
            new Researcher(2, "Scarlet", 1, 1, 1, 0, A, 0, -1, ""),
            new Researcher(3, "Katarina", 1, 1, 0, 0, A, 0, 49934, "The Dig Site"),
            new Researcher(4, "Dorian", 1, 1, 0, 0, A, 0, 49828, "The Dig Site"),
            new Researcher(5, "Eduardo", 1, 1, 0, 0, A, 0, 49746, "The Dig Site"),
            new Researcher(6, "Alpheus", 2, 2, 3, 0, AS, 0, -1, "a completed totem on Anachronia"),
            new Researcher(7, "Eliza", 2, 2, 3, 0, AS, 0, -1, "a completed totem on Anachronia"),
            new Researcher(8, "Tali", 2, 2, 3, 0, AS, 0, -1, "Finding Tali"),
            new Researcher(9, "Drew", 3, 4, 6, 0, P, 0, -1, ""),
            new Researcher(10, "Helen", 3, 4, 6, 0, P, 0, -1, ""),
            new Researcher(11, "Easty", 3, 4, 6, 0, P, 0, -1, ""),
            new Researcher(12, "Simon Templeton", 4, 6, 9, 0, G, 0, -1, ""),
            new Researcher(13, "Anna Jones", 4, 6, 9, 0, G, 0, -1, "What Lies Below"),
            new Researcher(14, "Asgarnia Smith", 4, 6, 9, RESOURCEFUL, G, 0, 49721, "Desert Treasure"),
            new Researcher(15, "Elissa Giovanni", 4, 6, 9, ARTEFACT_CHANCE, G, 0, 49645, "The Golem"),
            new Researcher(16, "Dr Nabanik", 5, 8, 12, THIRD_AGE_EXPERT, A, 107, -1, "all Kharid-et mysteries"),
            new Researcher(17, "Vanescula", 5, 12, 12, TASKMISTRESS, A, 105, -1, "all Everlight mysteries"),
            new Researcher(18, "Movario", 5, 8, 12, EXTRA_RESOURCEFUL, A, 68, -1, "all Infernal Source mysteries"),
            new Researcher(19, "Gee'ka", 5, 6, 12, METICULOUS, A, 95, -1, "all Stormguard Citadel mysteries"),
            new Researcher(20, "Zanik", 5, 8, 0, ZEALOUS, A, 110, -1, "all Warforge mysteries"),
            new Researcher(21, "Mr Mordaut", 5, 8, 12, TREASURE_HOARDER, A, 120, -1, "all Orthen mysteries")};
    public static Researcher researcher(int id) { for (Researcher r : RESEARCHERS) if (r.id == id) return r; return null; }
    public static final int TEAM_SIZE = 5;
    /** [[Qualifications]]: the research team holds 2 at Assistant, "an increased research team size of 3" at Associate,
     * 4 at Professor and 5 at Guildmaster. */
    public static int teamSize(Player p) { return Math.max(0, Math.min(TEAM_SIZE, Native950ArchaeologyGuild.rank(p))); }

    /** True when the player meets the researcher's qualification and level (quest/totem/mystery gates ungated). */
    static boolean eligible(Player p, Researcher r) {
        return Native950ArchaeologyGuild.rank(p) >= r.qualification && p.getSkills().getLevelForXp(Skills.ARCHAEOLOGY) >= r.minLevel;
    }
    /** Unlocked: eligible and, for the artefact researchers, the artefact was handed over (bit in Progress.researchers). */
    public static boolean unlocked(Player p, Researcher r) {
        if (!eligible(p, r)) return false;
        return r.recruitItem < 0 || (Native950ArchaeologyState.progress(p).researchers & (1 << r.id)) != 0;
    }
}
