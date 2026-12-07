package com.rs.game.player.client;

import com.rs.cache.loaders.ItemDefinitions;
import com.rs.cache.loaders.NPCDefinitions;
import com.rs.cache.loaders.ObjectDefinitions;
import com.rs.cache.loaders.VarBitDefinitions;
import com.rs.game.ForceTalk;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.game.player.actions.Action;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/**
 * Necromancy! (catalogue key 332, definition 493): RS3 wiki <a href="https://runescape.wiki/w/Necromancy!">Necromancy!</a>,
 * its Quick guide and <a href="https://runescape.wiki/w/Transcript:Necromancy!">Transcript:Necromancy!</a>, read 3 Oct 2026.
 *
 * <p><b>Stages</b> are values of varbit 53549 (varp 10982 bits 0-6): the cache fixes started 5 and completed 70. Its
 * morphs pin one more value: multi-NPC 30250 draws Angurvadal (30251) only at 10, the sword that strikes the player down
 * at the portal. Multiloc 127139 (the Underworld portal) draws 127140 at 0 and 127141 from then on; multiloc 127302 is
 * an invisible loc at 70. Every other value is chosen monotonic inside [5, 70]: 5 accepted, 10 the sword, 15 Death's
 * office, 20 arrived at the Um ritual site, 25 clearing the dust, 30 the focus, 35 the candles, 40 the glyphs, 45 the
 * depleted glyph, 50 the ritual, 55 the Well of Souls, 57 the talent tree seen (the death guard next), 60 the ghost
 * trolls, 65 the talent point earned, 67 the talent unlocked (the skull lantern and Death's last word), 70 complete.
 *
 * <p><b>Flags</b>: at 25 the four mounds of dust cleared (bits 0-3), at 35 the four candles placed (bits 4-7), from 40
 * the light-source... glyph spots that carry Commune I (bits 8-11, exactly two from 45 on), at 60 the two trolls killed
 * (bits 12-13), at 67 the skull lantern handed over (bit 14) and the 25 ectoplasm handed over (bit 15). The completion
 * reward (200 Necromancy XP) is the framework's give-or-pend reward.
 *
 * <p><b>Ownership.</b> The Necromancy skill around the quest is already native and in use: the ritual site
 * ({@link Native950Rituals}), the Well of Souls talents ({@link Native950NecromancyAbilityExpansion}), the City of Um
 * people ({@link Native950Necromancy}, {@link Native950ModernAreas}). The quest uses its own cache NPCs for the tutorial
 * (Death 30252/30253, Lupe 30256, Sostratus 30257, Malignius 30258, the glyph/light spots and mounds of dust, the ghost
 * trolls), claims the ritual-site scenery only while its tutorial runs, learns the talent through the talent owner and
 * hands the ritual's soul and ectoplasm to the ritual owner. <b>Characters who already train Necromancy keep it</b>
 * ({@link #veteran}): any Necromancy experience before the quest was started, Sostratus's kit already claimed, or a
 * talent already learned counts as having passed every gate the quest adds.
 */
final class Native950QNecromancy extends Native950QuestBase {
    static final int QUEST_KEY = 332, DEFINITION = 493;
    static final String NAME = "Necromancy!";
    static final int STARTED = 5, SWORD = 10, OFFICE = 15, ARRIVED = 20, DUST = 25, FOCUS = 30, LIGHTS = 35, GLYPHS = 40,
            REPAIR = 45, RITUAL = 50, WELL = 55, WELL_SEEN = 57, TROLLS = 60, TALENT = 65, LANTERN = 67, COMPLETE = 70;
    /** Flags (see the class note). */
    static final int MOUNDS = 0xF, CANDLES = 0xF0, COMMUNES = 0xF00, BRUTE_KILLED = 1 << 12, LOUT_KILLED = 1 << 13,
            LANTERN_GIVEN = 1 << 14, ECTO_GIVEN = 1 << 15;
    static final int QUEST_VARBIT = 53549, QUEST_VARP = 10982, PEDESTAL_VARBIT = 53898;

    // ---- NPCs (dumps/npcs.txt; pinned) ----
    static final int ANGURVADAL_MULTI = 30250, ANGURVADAL = 30251, DEATH_OFFICE = 30252, DEATH = 30253, RASIAL = 30254, HERMOD = 30255,
            LUPE = 30256, SOSTRATUS = 30257, MALIGNIUS = 30258, TED = 30259, BRUTE = 30260, LOUT = 30261, MALIGNIUS_CITY = 30289;
    static final int MOUND_SQUARE = 30429, MOUND_PENTAGON = 30431, GLYPH_SPOT = 30432, LIGHT_SPOT = 30433, ELEMENTAL = 30434,
            ELEMENTAL_DEPLETED = 30435, COMMUNE = 30446, CANDLE = 30482;
    // ---- items ----
    static final int GRUBBY_BONES = 55243, INK = 55244, CANDLE_ITEM = 55245, CANDLE_RECORD = 55246, ELEMENTAL_RECORD = 55247,
            COMMUNE_RECORD = 55248, DEATH_GUARD = 55502, SKULL_LANTERN = 55503, ECTOPLASM = 55336;
    /** Ink per Commune I (record 55248 param 2665) and per Elemental I repair (record 55247): 4 + 4 + 3 = the wiki's eleven. */
    static final int COMMUNE_INK = 4, ELEMENTAL_INK = 3;
    /** Experience: records 2697/10 (candle 1, glyphs 10), the makeshift communion 100 (Makeshift communion), the reward 200. */
    static final double CANDLE_XP = 1.0D, GLYPH_XP = 10.0D, RITUAL_XP = 100.0D, REWARD_XP = 200.0D;
    static final int RITUAL_ECTOPLASM = 3, REWARD_ECTOPLASM = 25;
    /** Makeshift communion: 40 game ticks (Infobox Ritual), one progress tick every two game ticks (Rituals). */
    static final int RITUAL_TICKS = 40;
    static final String[] INCANTATIONS = {"Hux-Ya", "Pok-La", "Zeb-Wa", "Qix-Ra"};
    // ---- objects (950 map; pinned) ----
    static final int PORTAL = 127139, PORTAL_FIRST = 127140, PORTAL_LATER = 127141, PEDESTAL = Native950Necromancy.PEDESTAL_MULTI,
            PEDESTAL_EMPTY = Native950Necromancy.PEDESTAL_BASE, PEDESTAL_MAKESHIFT = 127225, PLATFORM = Native950Necromancy.PLATFORM_MULTI,
            PLATFORM_START = Native950Necromancy.PLATFORM_START, WELL_OF_SOULS = Native950Necromancy.WELL_OF_SOULS, OVERWORLD_PORTAL = 127269;

    /** The completion reward (wiki Rewards: 200 Necromancy XP; the gear and ectoplasm are handed over in the story). */
    static final Native950QuestRewards.Reward REWARD = Native950QuestRewards.Reward.none().xp(Skills.NECROMANCY, REWARD_XP);
    static final String REWARD_TEXT = "200 Necromancy XP<br>Death guard and skull lantern<br>25 ectoplasm<br>Access to Necromancy abilities";

    // ---- tiles ----
    /** Draynor: the Underworld portal (127139, wiki Object map 3104,3313) and the free tile south of it. */
    static final WorldTile PORTAL_TILE = new WorldTile(3104, 3313, 0), DRAYNOR_ARRIVAL = new WorldTile(3104, 3312, 0);
    /** Um: beside the Overworld portal (wiki Object map pin 1023,1761) and south of the ritual platform (1038,1770). */
    static final WorldTile UM_ARRIVAL = new WorldTile(1024, 1761, 1), SITE_ARRIVAL = new WorldTile(1038, 1767, 1);
    static final WorldTile PEDESTAL_TILE = new WorldTile(1038, 1776, 1), PLATFORM_TILE = new WorldTile(1038, 1770, 1),
            WELL_TILE = new WorldTile(1037, 1786, 1), WELL_CENTRE = new WorldTile(1038, 1787, 1);
    /** The ritual site box (Um ritual site, wiki Map 1038,1776 r=10, widened to the open floor). */
    static final int SITE_X0 = 1026, SITE_Y0 = 1756, SITE_X1 = 1050, SITE_Y1 = 1792, SITE_PLANE = 1;
    /** Quest-version NPC tiles beside the site (the wiki pins Malignius 30258 at 1035,1763; the others are not published). */
    static final WorldTile DEATH_TILE = new WorldTile(1041, 1767, 1), LUPE_TILE = new WorldTile(1034, 1768, 1),
            SOSTRATUS_TILE = new WorldTile(1035, 1767, 1), MALIGNIUS_TILE = new WorldTile(1035, 1763, 1),
            TED_TILE = new WorldTile(1040, 1785, 1), ANGURVADAL_TILE = new WorldTile(3103, 3312, 0);
    /**
     * The tier-1 component spots around the pedestal: five glyph spots (G0-G4) and four pentagon light source spots
     * (L0-L3). Retail spawns them per player and the cache stores no layout: these are clear tiles on a ring around the
     * pedestal with the path from the platform to the pedestal left open (Um ritual site update history). Mounds of dust
     * cover G1, G2 (square) and L0, L3 (pentagon), one on each side; G4 holds the depleted Elemental I.
     */
    static final WorldTile[] GLYPH_TILES = {new WorldTile(1038, 1778, 1), new WorldTile(1036, 1777, 1), new WorldTile(1040, 1777, 1),
            new WorldTile(1036, 1775, 1), new WorldTile(1040, 1775, 1)};
    static final WorldTile[] LIGHT_TILES = {new WorldTile(1035, 1779, 1), new WorldTile(1041, 1779, 1), new WorldTile(1035, 1773, 1),
            new WorldTile(1041, 1773, 1)};
    static final WorldTile BRUTE_TILE = new WorldTile(1044, 1778, 1), LOUT_TILE = new WorldTile(1044, 1774, 1),
            RASIAL_TILE = new WorldTile(1038, 1773, 1), HERMOD_TILE = new WorldTile(1033, 1773, 1);
    /** Private-NPC local tags: glyph spots 0-4, light spots 5-8, the trolls 9-10, Rasial and Hermod 11-12. */
    static final int TAG_GLYPH = 0, TAG_LIGHT = 5, TAG_BRUTE = 9, TAG_LOUT = 10, TAG_RASIAL = 11, TAG_HERMOD = 12;
    /** Private actors stay while the owner is anywhere on the site (it is wider than the default 18-tile leash). */
    static final int SITE_LEASH = 32;

    /** Ghost troll brute/lout (wiki infobox): 1,000 life points, Attack 1, Defence 1, melee; the rest from the cache params. */
    static final int TROLL_LIFE_POINTS = 1000, TROLL_ATTACK = 1, TROLL_DEFENCE = 1;

    final Native950QNecromancyTalk talk = new Native950QNecromancyTalk(this);
    private volatile List<Native950QuestSpawns.Spawn> spawns;

    Native950QNecromancy() { super(QUEST_KEY, DEFINITION, NAME); }

    // ================================================================= state
    @Override protected boolean legal(int stage, int flags) {
        switch (stage) {
            case 0: case STARTED: case SWORD: case OFFICE: case ARRIVED: case FOCUS: return flags == 0;
            case DUST: return (flags & ~MOUNDS) == 0;
            case LIGHTS: return (flags & ~CANDLES) == 0;
            case GLYPHS: return (flags & ~COMMUNES) == 0 && Integer.bitCount(flags) <= 2;
            case REPAIR: case RITUAL: case WELL: case WELL_SEEN: case TALENT: return (flags & ~COMMUNES) == 0 && Integer.bitCount(flags) == 2;
            case TROLLS: return (flags & ~(COMMUNES | BRUTE_KILLED | LOUT_KILLED)) == 0 && Integer.bitCount(flags & COMMUNES) == 2;
            case LANTERN: return (flags & ~(COMMUNES | LANTERN_GIVEN | ECTO_GIVEN)) == 0 && Integer.bitCount(flags & COMMUNES) == 2
                    && ((flags & ECTO_GIVEN) == 0 || (flags & LANTERN_GIVEN) != 0);
            case COMPLETE: return flags == 0;
            default: return false;
        }
    }

    /** Stage of a legal row, or -1 (a malformed row has no quest behaviour at all). */
    int legalStage(Player p) { int s = stage(p); return legalRow(s, flags(p)) ? s : -1; }
    boolean inProgress(Player p) { int s = legalStage(p); return s >= STARTED && s < COMPLETE; }
    boolean done(Player p) { return legalStage(p) >= COMPLETE; }
    /** The tutorial at the ritual site (dust to the skull lantern). */
    boolean tutorial(Player p) { int s = legalStage(p); return s >= DUST && s < COMPLETE; }

    /**
     * A character who already trained Necromancy before the quest existed: Necromancy experience while the quest has not
     * been started, Sostratus's kit already claimed, or any talent already learned. They keep every Necromancy feature;
     * the quest's gates (Sostratus's free kit, the ritual site before the quest) never apply to them.
     */
    boolean veteran(Player p) {
        if (p == null) return false;
        if (Native950Rituals.state(p).starterKit || Native950NecromancyAbilityExpansion.unlocked(p, "skeleton")) return true;
        return stage(p) == 0 && p.getSkills().getXp(Skills.NECROMANCY) > 0;
    }
    /** Past the quest's gates: completed natively, or a veteran. */
    boolean unlocked(Player p) { return done(p) || veteran(p); }

    /** The registered module (null when it failed to load: then nothing is gated). */
    static Native950QNecromancy module() {
        Native950QuestRegistry.Native950Quest m = Native950QuestRegistry.implementation(QUEST_KEY);
        return m instanceof Native950QNecromancy ? (Native950QNecromancy) m : null;
    }
    /**
     * Sostratus's free gear (Native950Rituals.starterKit): after the quest (wiki Sostratus: "After the quest, players can
     * claim a free set of deathwarden robes"), or for a veteran; null when he may hand it over.
     */
    static String kitRefusal(Player p) {
        Native950QNecromancy m = module();
        if (m == null || p == null || m.unlocked(p)) return null;
        return "You need to complete Necromancy! before Sostratus will give you any equipment.";
    }
    /** The quest itself handed over the death guard and skull lantern, so Sostratus's free set is the robes alone. */
    static boolean robesOnly(Player p) { Native950QNecromancy m = module(); return m != null && p != null && m.done(p); }

    @Override protected void extraVars(Player p) {
        int s = legalStage(p);
        // The pedestal shows the makeshift communion focus (127375 -> 127225 at varbit 53898 = 1) from the bones to the ritual.
        if (s >= LIGHTS && s <= RITUAL) writeBit(p, PEDESTAL_VARBIT, 1);
        else if (p.getVarsManager().getBitValue(PEDESTAL_VARBIT) == 1) writeBit(p, PEDESTAL_VARBIT, 0); // only ever this quest's own 1
    }

    @Override protected List<String> journal(Player p, int stage, int flags) {
        switch (stage) {
            case 0: return Arrays.asList("I can start this quest by investigating the white light portal north", "of Draynor's lodestone.");
            case STARTED: case SWORD: return Arrays.asList("I investigated a white light portal north of Draynor's lodestone.", "Something came out of it.");
            case OFFICE: return Arrays.asList("A sword came out of the portal and killed me. I woke up before Death.", "I should speak to Death.");
            case ARRIVED: return Arrays.asList("Death brought me to the City of Um in the Underworld.", "I should speak to Death again.");
            case DUST: return Arrays.asList("Rasial, the First Necromancer, drained the Well of Souls.", "Malignius Mortifer will teach me necromancy.",
                    "I need to clear the mounds of dust around the ritual site (" + Integer.bitCount(flags & MOUNDS) + "/4).");
            case FOCUS: return Arrays.asList("I need to place the grubby bones on the pedestal.");
            case LIGHTS: return Arrays.asList("I need to place the basic ritual candles on the four light source spots ("
                    + Integer.bitCount(flags & CANDLES) + "/4).");
            case GLYPHS: return Arrays.asList("I need to draw the Commune I glyph on two glyph spots (" + Integer.bitCount(flags & COMMUNES) + "/2).");
            case REPAIR: return Arrays.asList("I need to repair the depleted Elemental I glyph.");
            case RITUAL: return Arrays.asList("Everything is prepared. I should stand on the skull platform", "and start the ritual.");
            case WELL: return Arrays.asList("My ritual brought Ted back to the Well of Souls.", "I should take a closer look at the Well of Souls.");
            case WELL_SEEN: return Arrays.asList("I need a talent point to learn Conjure Skeleton Warrior.", "Sostratus has a siphon for me.");
            case TROLLS: return Arrays.asList("I should wield the death guard and defeat the ghost troll brute", "and the ghost troll lout.");
            case TALENT: return Arrays.asList("I earned a talent point. I should unlock Conjure Skeleton Warrior", "at the Well of Souls.");
            case LANTERN: return Arrays.asList("I unlocked Conjure Skeleton Warrior.", (flags & LANTERN_GIVEN) == 0
                    ? "I should talk to Malignius Mortifer about conjuring." : "Death wants a word with everyone.");
            default: {
                List<String> out = new ArrayList<>(Arrays.asList("<col=ffcc66>QUEST COMPLETE!</col>",
                        "Death took me to the City of Um, where Rasial, the First Necromancer,", "stole its souls. I will learn necromancy to stop him."));
                if (Native950QuestRewards.owed(p, this)) out.add(owedLine(p));
                return out;
            }
        }
    }
    @Override protected String owedLine(Player p) { return "Talk to Malignius Mortifer at the City of Um ritual site to collect your reward."; }
    @Override public WorldTile devTile() { return new WorldTile(DRAYNOR_ARRIVAL); }

    // ================================================================= cache identity
    @Override protected void verifyMore(Native950QuestCatalog.Quest q) {
        if (!varbit() || variable() != QUEST_VARBIT || started() != STARTED || completed() != COMPLETE)
            throw new IllegalStateException("Necromancy!'s state variable changed: " + variable() + " " + started() + ".." + completed());
        varbitRow(QUEST_VARBIT, QUEST_VARP, 0, 6);
        varbitRow(PEDESTAL_VARBIT, 11189, 0, 7);
        if (!REWARD_TEXT.equals(q.text(7823))) throw new IllegalStateException("Necromancy! reward text changed: " + q.text(7823));
        NPCDefinitions multi = NPCDefinitions.getNPCDefinitions(ANGURVADAL_MULTI);
        if (multi.transformTo == null || multi.varbitId != QUEST_VARBIT || multi.transformTo.length <= SWORD || multi.transformTo[SWORD] != ANGURVADAL)
            throw new IllegalStateException("Multi-NPC 30250 no longer draws Angurvadal at varbit 53549 = 10");
        for (int v = 0; v < multi.transformTo.length; v++) if (v != SWORD && multi.transformTo[v] != -1)
            throw new IllegalStateException("Multi-NPC 30250 draws a form at " + v);
        npc(ANGURVADAL, "Angurvadal", null); npc(DEATH_OFFICE, "Death", "Talk to"); npc(DEATH, "Death", "Talk to");
        npc(RASIAL, "Rasial, the First Necromancer", null); npc(HERMOD, "Hermod, the Spirit of War", null);
        npc(LUPE, "Lupe", "Talk to"); npc(SOSTRATUS, "Sostratus", "Talk to"); npc(MALIGNIUS, "Malignius Mortifer", "Talk to");
        npc(TED, "Ted", "Talk to"); npc(MALIGNIUS_CITY, "Malignius Mortifer", "Talk to");
        npc(MOUND_SQUARE, "Mound of dust", "Clear"); npc(MOUND_PENTAGON, "Mound of dust", "Clear");
        npc(GLYPH_SPOT, "Glyph spot", "Draw glyph"); npc(LIGHT_SPOT, "Light source spot", "Place light source");
        npc(ELEMENTAL, "Elemental I", "Draw glyph"); npc(ELEMENTAL_DEPLETED, "Elemental I (depleted)", null);
        npc(COMMUNE, "Commune I", "Draw glyph"); npc(CANDLE, "Basic ritual candle", "Place light source");
        for (int id : new int[]{ELEMENTAL, ELEMENTAL_DEPLETED, COMMUNE, CANDLE}) {
            String[] o = NPCDefinitions.getNPCDefinitions(id).menuOptions;
            if (o == null || o.length < 5 || !"Repair".equals(o[2]) || !"Check durability".equals(o[3]) || !"Clear".equals(o[4]))
                throw new IllegalStateException("Component " + id + " options changed: " + Arrays.toString(o));
        }
        for (int id : new int[]{BRUTE, LOUT}) {
            NPCDefinitions d = NPCDefinitions.getNPCDefinitions(id);
            if (!(id == BRUTE ? "Ghost troll brute" : "Ghost troll lout").equals(d.name) || d.menuOptions == null || !"Attack".equals(d.menuOptions[1])
                    || d.combatLevel != 3 || param(d, 641) != 200 || param(d, 14) != 4 || param(d, 2865) != 110 || param(d, 29) != 10)
                throw new IllegalStateException("Ghost troll " + id + " no longer matches the wiki infobox");
        }
        item(GRUBBY_BONES, "Grubby bones"); item(INK, "Basic ghostly ink"); item(CANDLE_ITEM, "Basic ritual candle");
        item(DEATH_GUARD, "Death guard"); item(SKULL_LANTERN, "Skull lantern"); item(ECTOPLASM, "Ectoplasm");
        record(CANDLE_RECORD, "Basic ritual candle", CANDLE_ITEM, 1, CANDLE_XP);
        record(ELEMENTAL_RECORD, "Elemental I", INK, ELEMENTAL_INK, GLYPH_XP);
        record(COMMUNE_RECORD, "Commune I", INK, COMMUNE_INK, GLYPH_XP);
        object(PORTAL_FIRST, "Underworld portal", "Enter"); object(PORTAL_LATER, "Underworld portal", "Enter");
        multiloc(PORTAL, QUEST_VARBIT, PORTAL_FIRST, PORTAL_LATER);
        multiloc(PEDESTAL, PEDESTAL_VARBIT, PEDESTAL_EMPTY, PEDESTAL_MAKESHIFT);
        object(PEDESTAL_EMPTY, "Pedestal", "Place focus");
        if (!"Pedestal (makeshift communion)".equals(ObjectDefinitions.getObjectDefinitions(PEDESTAL_MAKESHIFT).name))
            throw new IllegalStateException("Object 127225 is no longer the makeshift communion pedestal");
        ObjectDefinitions platform = ObjectDefinitions.getObjectDefinitions(PLATFORM);
        if (platform.transforms == null || platform.transforms[0] != PLATFORM_START) throw new IllegalStateException("Platform 127314 changed");
        object(PLATFORM_START, "Platform", "Start ritual"); object(WELL_OF_SOULS, "Well of Souls", "Manage");
        object(OVERWORLD_PORTAL, "Overworld portal", "Enter");
        if (Native950NecromancyTalents.level("skeleton") > 3) throw new IllegalStateException("Conjure Skeleton Warrior needs more Necromancy than the tutorial gives");
    }
    private static void varbitRow(int id, int varp, int low, int high) {
        VarBitDefinitions d = VarBitDefinitions.getClientVarpBitDefinitions(id);
        if (d.baseVar != varp || d.startBit != low || d.endBit != high) throw new IllegalStateException("Varbit " + id + " moved: " + d.baseVar + " " + d.startBit + "-" + d.endBit);
    }
    private static void npc(int id, String name, String first) {
        NPCDefinitions d = NPCDefinitions.getNPCDefinitions(id);
        if (!name.equals(d.name)) throw new IllegalStateException("NPC " + id + " is " + d.name + ", expected " + name);
        if (first != null && (d.menuOptions == null || !first.equals(d.menuOptions[0]))) throw new IllegalStateException("NPC " + id + " option 1 is not " + first);
    }
    private static void object(int id, String name, String option) {
        ObjectDefinitions d = ObjectDefinitions.getObjectDefinitions(id);
        if (!name.equals(d.name) || d.options == null || !option.equals(d.options[0])) throw new IllegalStateException("Object " + id + " is " + d.name + " " + Arrays.toString(d.options));
    }
    private static void multiloc(int id, int varbit, int first, int second) {
        ObjectDefinitions d = ObjectDefinitions.getObjectDefinitions(id);
        if (d.transforms == null || d.configFileId != varbit || d.transforms.length < 2 || d.transforms[0] != first || d.transforms[1] != second)
            throw new IllegalStateException("Multiloc " + id + " changed: varbit " + d.configFileId + " " + Arrays.toString(d.transforms));
    }
    private static void item(int id, String name) {
        ItemDefinitions d = ItemDefinitions.getItemDefinitions(id);
        if (!name.equals(d.getName())) throw new IllegalStateException("Item " + id + " is " + d.getName() + ", expected " + name);
    }
    /** A ritual component's production record: its name, its one input and amount, its experience (param 2697 x10). */
    private static void record(int id, String name, int input, int amount, double xp) {
        ItemDefinitions d = ItemDefinitions.getItemDefinitions(id);
        if (!name.equals(d.getName()) || d.getCSOpcode(2655, 0) != input || d.getCSOpcode(2665, 0) != amount || d.getCSOpcode(2697, 0) != (int) Math.round(xp * 10))
            throw new IllegalStateException("Component record " + id + " changed");
    }
    private static int param(NPCDefinitions n, int key) {
        Object v = n.clientScriptData == null ? null : n.clientScriptData.get(key);
        if (!(v instanceof Integer)) throw new IllegalStateException("NPC " + n.getId() + " lacks combat parameter " + key);
        return (Integer) v;
    }

    // ================================================================= places
    static boolean inSite(WorldTile t) { return t != null && Native950QuestReach.inside(t, SITE_PLANE, SITE_X0, SITE_Y0, SITE_X1, SITE_Y1); }
    static boolean at(WorldObject o, int id, WorldTile t) { return o != null && o.getId() == id && o.getX() == t.getX() && o.getY() == t.getY() && o.getPlane() == t.getPlane(); }
    static boolean portal(WorldObject o) { return at(o, PORTAL, PORTAL_TILE); }
    static boolean pedestal(WorldObject o) { return at(o, PEDESTAL, PEDESTAL_TILE); }
    static boolean platform(WorldObject o) { return at(o, PLATFORM, PLATFORM_TILE); }
    static boolean well(WorldObject o) { return at(o, WELL_OF_SOULS, WELL_TILE); }
    /** The Overworld portal (127269, a 5x5 loc at 1020,1755,1 on the 950 map) beside the ritual site. */
    static boolean overworldPortal(WorldObject o) { return o != null && o.getId() == OVERWORLD_PORTAL && Native950QuestReach.inside(o, 1, 1010, 1745, 1030, 1765); }
    static boolean siteNpc(NPC n, int id, WorldTile t) { return n != null && n.getId() == id && Native950QuestReach.npcIn(n, id, t.getPlane(), t.getX() - 6, t.getY() - 6, t.getX() + 6, t.getY() + 6); }

    /** This player's own private actor under one of this quest's tags, or -1. */
    int ownTag(Player p, NPC n) {
        if (p == null || n == null || Native950QuestNpcs.owner(n) != p) return -1;
        for (int t = 0; t <= TAG_HERMOD; t++) if (Native950QuestKills.find(p, this, t) == n) return t;
        return -1;
    }
    /** The office Death in this player's own copy of Death's office. */
    static boolean officeDeath(Player p, NPC n) {
        if (p == null || n == null || n.getId() != DEATH_OFFICE) return false;
        Native950Instances.Instance office = Native950DeathsOffice.officeOf(p);
        return office != null && !office.released() && office.npcs().contains(n);
    }

    // ================================================================= the tutorial site
    /** The form glyph spot {@code i} shows this player now, or -1. */
    int glyphForm(int stage, int flags, int i) {
        if (stage < DUST || stage >= COMPLETE) return -1;
        if (i == 4) return stage <= REPAIR ? ELEMENTAL_DEPLETED : ELEMENTAL;
        if (stage == DUST && (i == 1 || i == 2) && (flags & (1 << (i - 1))) == 0) return MOUND_SQUARE;
        if (stage >= GLYPHS && (flags & (1 << (8 + i))) != 0) return COMMUNE;
        return GLYPH_SPOT;
    }
    /** The form light source spot {@code j} shows this player now, or -1. */
    int lightForm(int stage, int flags, int j) {
        if (stage < DUST || stage >= COMPLETE) return -1;
        if (stage == DUST && (j == 0 || j == 3) && (flags & (1 << (j == 0 ? 2 : 3))) == 0) return MOUND_PENTAGON;
        if (stage >= GLYPHS || stage == LIGHTS && (flags & (1 << (4 + j))) != 0) return CANDLE;
        return LIGHT_SPOT;
    }
    /** Keeps this player's private site actors in step with their row while they are on the site (relog, leash, form changes). */
    void ensureSite(Player p) {
        int s = legalStage(p), f = s < 0 ? 0 : questFlags(p);
        for (int i = 0; i < 5; i++) ensure(p, TAG_GLYPH + i, glyphForm(s, f, i), GLYPH_TILES[i], null);
        for (int j = 0; j < 4; j++) ensure(p, TAG_LIGHT + j, lightForm(s, f, j), LIGHT_TILES[j], null);
        ensure(p, TAG_BRUTE, s == TROLLS && (f & BRUTE_KILLED) == 0 ? BRUTE : -1, BRUTE_TILE, trollProfile(BRUTE));
        ensure(p, TAG_LOUT, s == TROLLS && (f & LOUT_KILLED) == 0 ? LOUT : -1, LOUT_TILE, trollProfile(LOUT));
    }
    /** One private actor: summoned in its form, replaced when the form changed, never touched while it is dying. */
    private void ensure(Player p, int localTag, int want, WorldTile tile, Native950NpcCombatProfile profile) {
        NPC cur = Native950QuestKills.find(p, this, localTag);
        boolean alive = cur != null && !cur.hasFinished() && World.containsNPC(cur);
        if (alive && cur.isDead()) return;
        if (want < 0) { if (alive) Native950QuestKills.retire(p, this, localTag); return; }
        if (alive && cur.getId() == want) return;
        Native950QuestNpcs.summon(p, Native950QuestKills.tag(this, localTag), want, tile, profile, 0, SITE_LEASH);
    }
    void retireSite(Player p) { for (int t = 0; t <= TAG_HERMOD; t++) Native950QuestKills.retire(p, this, t); }

    /** Wiki "Ghost troll brute/lout": the cache's own combat params with the infobox life points and levels; never respawns. */
    static Native950NpcCombatProfile trollProfile(int id) {
        return Native950QuestKills.bossProfile(id, TROLL_LIFE_POINTS, TROLL_ATTACK, TROLL_DEFENCE, Native950CombatStyles.MELEE, 1);
    }

    // ================================================================= NPC hooks
    @Override public int[] npcIds() {
        return new int[]{DEATH_OFFICE, DEATH, LUPE, SOSTRATUS, MALIGNIUS, TED, MALIGNIUS_CITY, BRUTE, LOUT, ANGURVADAL,
                MOUND_SQUARE, MOUND_PENTAGON, GLYPH_SPOT, LIGHT_SPOT, ELEMENTAL, ELEMENTAL_DEPLETED, COMMUNE, CANDLE};
    }
    static boolean talkTo(NPC n, int option) { return n != null && "Talk to".equalsIgnoreCase(n.getNative950MenuOption(option)); }
    boolean questNpc(NPC n) {
        return siteNpc(n, DEATH, DEATH_TILE) || siteNpc(n, LUPE, LUPE_TILE) || siteNpc(n, SOSTRATUS, SOSTRATUS_TILE)
                || siteNpc(n, MALIGNIUS, MALIGNIUS_TILE) || siteNpc(n, TED, TED_TILE);
    }

    @Override public boolean handlesNpc(Player p, NPC n, int option) {
        if (p == null || n == null || option < 1 || option > 5) return false;
        int own = ownTag(p, n);
        if (own >= TAG_GLYPH && own < TAG_BRUTE) return n.getNative950MenuOption(option) != null && tutorial(p);
        if (!talkTo(n, option)) return false;
        if (officeDeath(p, n)) return legalStage(p) == OFFICE;
        if (siteNpc(n, TED, TED_TILE)) return legalStage(p) >= 0;                 // Ted has no other owner: quest lines, then his own
        if (siteNpc(n, MALIGNIUS_CITY, MALIGNIUS_TILE)) return Native950QuestRewards.owed(p, this); // the owed reward's holder only
        return questNpc(n) && inProgress(p) && legalStage(p) >= ARRIVED;
    }
    @Override public void interactNpc(Player p, NPC n, int option) {
        if (!handlesNpc(p, n, option)) return;
        verifyCacheBindings();
        int own = ownTag(p, n);
        if (own >= 0) { talk.component(p, n, own, n.getNative950MenuOption(option)); return; }
        if (officeDeath(p, n)) { talk.officeDeath(p, n); return; }
        if (siteNpc(n, MALIGNIUS_CITY, MALIGNIUS_TILE)) { talk.claim(p, n); return; }
        if (siteNpc(n, TED, TED_TILE) && !(inProgress(p) && legalStage(p) >= WELL)) { talk.tedOrdinary(p, n); return; }
        talk.site(p, n);
    }

    /** Ghost trolls: "You must use a necromancy weapon to attack this troll." (Transcript: attacking without the death guard). */
    @Override public String attackRefusal(Player p, NPC n) {
        if (p == null || n == null || (n.getId() != BRUTE && n.getId() != LOUT) || Native950QuestNpcs.owner(n) != p) return null;
        return necromancyWeapon(p) ? null : "You must use a necromancy weapon to attack this troll.";
    }
    static boolean necromancyWeapon(Player p) {
        int weapon = p.getEquipment().getWeaponId();
        ItemDefinitions d = weapon < 0 ? null : Native950CacheItems.definition(weapon);
        return d != null && Native950CombatStyles.classify(d) == Native950CombatStyles.NECROMANCY;
    }
    @Override public void onNpcDeath(Player killer, NPC n) {
        if (killer == null || n == null || !at(killer, TROLLS)) return;
        int bit = Native950QuestKills.ownedKill(killer, n, this, TAG_BRUTE) ? BRUTE_KILLED : Native950QuestKills.ownedKill(killer, n, this, TAG_LOUT) ? LOUT_KILLED : 0;
        if (bit == 0 || !Native950QuestKills.creditOnce(this, killer, n, BRUTE, LOUT)) return;
        int f = questFlags(killer) | bit;
        if ((f & (BRUTE_KILLED | LOUT_KILLED)) == (BRUTE_KILLED | LOUT_KILLED)) {
            set(killer, TALENT, f & COMMUNES);
            talk.trollsDone(killer);
        } else set(killer, TROLLS, f);
    }

    /**
     * Who is drawn: Angurvadal (30251, child of multi-NPC 30250) only at varbit 10; the quest's own Death, Lupe,
     * Sostratus and Malignius beside the site from the arrival to the skull lantern; Ted (standing in the Um table)
     * only once the ritual has called him back; Um's own Malignius (30289) steps aside while his quest form stands on his tile.
     */
    @Override public boolean visible(Player viewer, NPC n) {
        if (viewer != null && n != null) {
            if (siteNpc(n, TED, TED_TILE)) { int s = legalStage(viewer); return !(s >= STARTED && s < WELL); }
            if (siteNpc(n, MALIGNIUS_CITY, MALIGNIUS_TILE)) { int s = legalStage(viewer); return !(s >= ARRIVED && s < COMPLETE); }
        }
        return super.visible(viewer, n);
    }
    @Override public List<Native950QuestSpawns.Spawn> spawns() {
        List<Native950QuestSpawns.Spawn> rows = spawns;
        if (rows != null) return rows;
        synchronized (this) {
            if (spawns == null) {
                List<Native950QuestSpawns.Spawn> out = new ArrayList<>();
                out.add(Native950QuestSpawns.at(ANGURVADAL, ANGURVADAL_TILE.getX(), ANGURVADAL_TILE.getY(), 0).shownTo((v, n) -> legalStage(v) == SWORD));
                out.add(Native950QuestSpawns.at(DEATH, DEATH_TILE.getX(), DEATH_TILE.getY(), 1).shownTo((v, n) -> siteStage(v)));
                out.add(Native950QuestSpawns.at(LUPE, LUPE_TILE.getX(), LUPE_TILE.getY(), 1).shownTo((v, n) -> siteStage(v)));
                out.add(Native950QuestSpawns.at(SOSTRATUS, SOSTRATUS_TILE.getX(), SOSTRATUS_TILE.getY(), 1).shownTo((v, n) -> siteStage(v)));
                out.add(Native950QuestSpawns.at(MALIGNIUS, MALIGNIUS_TILE.getX(), MALIGNIUS_TILE.getY(), 1).shownTo((v, n) -> siteStage(v)));
                spawns = Collections.unmodifiableList(out);
            }
            return spawns;
        }
    }
    boolean siteStage(Player v) { int s = legalStage(v); return s >= ARRIVED && s < COMPLETE; }

    // ================================================================= object hooks
    @Override public int[] objectIds() { return new int[]{PORTAL, PEDESTAL, PLATFORM, WELL_OF_SOULS, OVERWORLD_PORTAL}; }
    /** The ritual-site scenery is the quest's while its tutorial runs, and before the quest for a newcomer (not a veteran). */
    boolean ownsSite(Player p) { int s = legalStage(p); return s >= STARTED && s < COMPLETE || s == 0 && !veteran(p); }
    @Override public boolean acceptsObject(Player p, WorldObject o, int option) {
        if (p == null || o == null) return false;
        if (portal(o) || overworldPortal(o)) return option == 1;
        if (pedestal(o)) return ownsSite(p) && (option == 1 || option >= 3 && option <= 5);
        if (platform(o)) return ownsSite(p) && option == 1;
        if (well(o)) return ownsSite(p) && (option == 1 || option == 2);
        return false;
    }
    /** The multiloc forms this player's client draws: the portal (127140 before the quest, 127141 after) and the empty pedestal / start platform while they are the quest's. */
    @Override public boolean matches(WorldObject o, int clickedId, Player p) {
        if (p == null || o == null) return false;
        if (portal(o)) return clickedId == (p.getVarsManager().getBitValue(QUEST_VARBIT) == 0 ? PORTAL_FIRST : PORTAL_LATER);
        if (pedestal(o)) return ownsSite(p) && clickedId == PEDESTAL_EMPTY && p.getVarsManager().getBitValue(PEDESTAL_VARBIT) == 0;
        if (platform(o)) return ownsSite(p) && clickedId == PLATFORM_START;
        return false;
    }
    @Override public String examineObject(Player p, WorldObject o) {
        return portal(o) ? "A means of travelling to the Underworld." : null; // wiki "Underworld portal" examine
    }
    @Override public void useObject(Player p, WorldObject o, int option) {
        if (!acceptsObject(p, o, option) || !Native950QuestReach.beside(p, o)) return;
        verifyCacheBindings();
        if (portal(o)) talk.portal(p, o);
        else if (overworldPortal(o)) travel(p, DRAYNOR_ARRIVAL);
        else if (pedestal(o)) talk.pedestal(p, o, option);
        else if (platform(o)) talk.platform(p, o);
        else if (well(o)) talk.well(p, o);
    }
    /** Portal travel between Draynor and Um (Underworld portal / Overworld portal). */
    static void travel(Player p, WorldTile to) {
        if (!Native950QuestReach.ready(p)) return;
        p.stopAll();
        p.setNextWorldTile(new WorldTile(to));
    }

    // ================================================================= the ritual
    /** Starts the makeshift communion from the platform: four incantations over 40 game ticks, then the output. */
    boolean startRitual(Player p, WorldObject platform) {
        if (!at(p, RITUAL)) return false;
        p.setNextFaceWorldTile(platform);
        return p.getActionManager().setAction(new Communion(new WorldTile(platform)));
    }
    private final class Communion extends Action {
        private final WorldTile anchor; private int ticks;
        Communion(WorldTile anchor) { this.anchor = anchor; }
        @Override public boolean start(Player p) { setActionDelay(p, 1); return at(p, RITUAL); }
        @Override public boolean process(Player p) {
            if (!at(p, RITUAL)) return false;
            if (p.getPlane() != anchor.getPlane() || !p.withinDistance(anchor, 12)) {
                p.sendMessage("You move too far from the platform and the ritual collapses.");
                return false;
            }
            return true;
        }
        @Override public int processWithDelay(Player p) {
            if (!process(p)) return -1;
            ticks++;
            if (ticks % 10 == 1 && ticks / 10 < INCANTATIONS.length) p.setNextForceTalk(new ForceTalk(INCANTATIONS[ticks / 10]));
            if (ticks < RITUAL_TICKS) return 0;
            complete(p);
            return -1;
        }
        @Override public void stop(Player p) { }
    }
    /** The makeshift communion's output (Makeshift communion): 100 Necromancy XP, a soul for the Well, three ectoplasm. */
    private void complete(Player p) {
        if (!at(p, RITUAL)) return;
        int f = questFlags(p);
        set(p, WELL, f);
        p.getSkills().addXp(Skills.NECROMANCY, RITUAL_XP);
        Native950Rituals.addSouls(p, 1);
        Native950Rituals.deliver(p, ECTOPLASM, RITUAL_ECTOPLASM);
        seedSite(p, f);
        p.sendMessage("You complete the ritual.");
        talk.ritualDone(p);
    }
    /**
     * The tutorial's components stay on the player's own ritual site (wiki: the candle placed "resulting in the scenery
     * variant of the non-quest item"; the transcript checks them at 5/6 after the ritual). Written into the ritual owner's
     * site only when that site is still empty, so a veteran's own layout is never touched.
     */
    static void seedSite(Player p, int flags) {
        Native950Rituals.State site = Native950Rituals.state(p);
        for (int v : site.glyph) if (v >= 0) return;
        for (int v : site.light) if (v >= 0) return;
        List<Native950NecromancyAssets.Component> all = Native950NecromancyAssets.components();
        int commune = all.indexOf(Native950NecromancyAssets.component("Commune I")), elemental = all.indexOf(Native950NecromancyAssets.component("Elemental I")),
                candle = all.indexOf(Native950NecromancyAssets.component("Basic ritual candle"));
        if (commune < 0 || elemental < 0 || candle < 0) return;
        int slot = 0;
        for (int i = 0; i < 4; i++) if ((flags & (1 << (8 + i))) != 0) { site.glyph[slot] = commune; site.glyphDurability[slot++] = 5; }
        site.glyph[slot] = elemental; site.glyphDurability[slot] = 5;
        for (int j = 0; j < 4; j++) { site.light[j] = candle; site.lightDurability[j] = 5; }
    }

    // ================================================================= talents
    /**
     * Ghost trolls killed: retail's "You have gained 1 talent point!". The kills' Necromancy combat experience normally
     * earns it through the talent owner (the first point needs 80); a character whose combat-experience setting sends
     * nothing to Necromancy is given the first point's threshold so the tutorial cannot stall.
     */
    static boolean ensureTalentPoint(Player p) {
        if (Native950NecromancyAbilityExpansion.unlocked(p, "skeleton") || Native950NecromancyAbilityExpansion.availablePoints(p) >= 1) return false;
        long need = Native950NecromancyAbilityExpansion.xpForPoints(1), have = Native950AbilityUnlocks.counter(p, "necro_combat_xp");
        if (have >= need) return false;
        Native950AbilityUnlocks.setCounter(p, "necro_combat_xp", need);
        return true;
    }
    /** Learns Conjure Skeleton Warrior through the talent owner (its own level, soul and point checks); true when known. */
    static boolean learnSkeleton(Player p) {
        if (Native950NecromancyAbilityExpansion.unlocked(p, "skeleton")) return true;
        for (Native950NecromancyAbilityExpansion.Talent t : Native950NecromancyAbilityExpansion.TALENTS)
            if ("skeleton".equals(t.key)) return Native950NecromancyAbilityExpansion.learn(p, t);
        return false;
    }

    // ================================================================= items
    @Override public int[] itemIds() { return new int[]{GRUBBY_BONES, INK, CANDLE_ITEM}; }
    /** Pitfall 8: the quest's own supplies used on anything else answer "Nothing interesting happens." */
    @Override public boolean handlesPair(Player p, int a, int b) { return p != null && (supply(a) || supply(b)); }
    @Override public boolean combine(Player p, int slotA, int idA, int slotB, int idB) {
        if (handlesPair(p, idA, idB)) p.sendMessage(NOTHING);
        return false;
    }
    static boolean supply(int id) { return id == GRUBBY_BONES || id == INK || id == CANDLE_ITEM; }
    static final String NOTHING = "Nothing interesting happens.";

    // ================================================================= lifecycle
    @Override public void playerTick(Player p) {
        if (p == null) return;
        int s = legalStage(p);
        if (s < STARTED || s >= COMPLETE) return;
        if (s >= ARRIVED && Native950DeathsOffice.officeOf(p) != null && !Native950DeathsOffice.officeOf(p).containsTile(p)) Native950Instances.sweep(p);
        if (s >= DUST && inSite(p)) ensureSite(p);
        talk.tick(p);
    }
    @Override public void onLogout(Player p) {
        talk.endPending(p);
        super.onLogout(p);
    }

    @Override public void onPlayerDeath(Player p) { talk.endPending(p); }

    @Override protected Native950QuestGuide.Target guideTarget(Player p) {
        int s = legalStage(p);
        int f = questFlags(p);
        if (s <= 0)
            return Native950QuestGuide.Target.object(PORTAL_TILE, PORTAL, "Investigate the white light portal north of Draynor.");
        switch (s) {
            case STARTED: case SWORD:
                return Native950QuestGuide.Target.object(PORTAL_TILE, PORTAL, "Investigate the Underworld portal.");
            case OFFICE:
                return Native950QuestGuide.Target.npc(DEATH_TILE, "Speak to Death.", DEATH_OFFICE, DEATH);
            case ARRIVED:
                return Native950QuestGuide.Target.npc(UM_ARRIVAL, "Speak to Death in the City of Um.", DEATH);
            case DUST:
                if (Integer.bitCount(f & MOUNDS) < 4)
                    return Native950QuestGuide.Target.tile(PLATFORM_TILE, "Clear the mounds of dust around the ritual site.");
                return Native950QuestGuide.Target.npc(MALIGNIUS_TILE, "Speak to Malignius Mortifer.", MALIGNIUS);
            case FOCUS:
                return Native950QuestGuide.Target.object(PEDESTAL_TILE, PEDESTAL_EMPTY, "Place the grubby bones on the pedestal.");
            case LIGHTS:
                return Native950QuestGuide.Target.tile(PEDESTAL_TILE, "Place basic ritual candles on the four light source spots.");
            case GLYPHS:
                return Native950QuestGuide.Target.tile(PEDESTAL_TILE, "Draw the Commune I glyph on two glyph spots.");
            case REPAIR:
                return Native950QuestGuide.Target.tile(GLYPH_TILES[4], "Repair the depleted Elemental I glyph.");
            case RITUAL:
                return Native950QuestGuide.Target.object(PLATFORM_TILE, PLATFORM_START, "Stand on the skull platform and start the ritual.");
            case WELL:
                return Native950QuestGuide.Target.object(WELL_TILE, WELL_OF_SOULS, "Take a closer look at the Well of Souls.");
            case WELL_SEEN:
                return Native950QuestGuide.Target.npc(SOSTRATUS_TILE, "Use Sostratus's siphon for a talent point.", SOSTRATUS);
            case TROLLS:
                return Native950QuestGuide.Target.npc(BRUTE_TILE, "Defeat the ghost troll brute and lout.", BRUTE, LOUT);
            case TALENT:
                return Native950QuestGuide.Target.object(WELL_CENTRE, WELL_OF_SOULS, "Unlock Conjure Skeleton Warrior at the Well of Souls.");
            case LANTERN:
                if ((f & LANTERN_GIVEN) == 0)
                    return Native950QuestGuide.Target.npc(MALIGNIUS_TILE, "Talk to Malignius Mortifer about conjuring.", MALIGNIUS);
                return Native950QuestGuide.Target.npc(DEATH_TILE, "Speak to Death.", DEATH);
            default:
                if (s >= COMPLETE && Native950QuestRewards.owed(p, this))
                    return Native950QuestGuide.Target.npc(MALIGNIUS_TILE, "Collect your reward from Malignius Mortifer.", MALIGNIUS);
                return null;
        }
    }
}
