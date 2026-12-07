package com.rs.game.player.client;

import com.rs.cache.loaders.ItemDefinitions;
import com.rs.cache.loaders.NPCDefinitions;
import com.rs.cache.loaders.ObjectDefinitions;
import com.rs.cache.loaders.VarBitDefinitions;
import com.rs.game.Hit;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Equipment;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/**
 * The Death of Chivalry (catalogue key 159, definition 363, varbit 19966: started 5, completed 170).
 * RS3 wiki Quick guide and Transcript, read 30 Oct 2026. Free to play, 3 quest points.
 *
 * <p><b>Stages</b> of varbit 19966 (multiples of 5; portal multiloc 86739 indexes by stage):
 * <pre>
 *  5 STARTED      accepted; monastery Owen visible
 * 10 MET_SARA     Saradomin present; armour available
 * 15 DISGUISED    armour equipped; can teleport to fortress
 * 20 FORTRESS     at fortress; past first guard
 * 25 YORK_DONE    past Lieutenant York
 * 30 STAIR1_DONE  past NW stairs guard onto floor 1
 * 35 MARIUS_DONE  past Hierophant Marius
 * 40 STAIR2_DONE  past SE stairs guard
 * 50 GRAVES_DONE  Graves knocked out/searched (portal enterable at 40+)
 * 55 RITUAL_PREP  materials gathered
 * 60 RITUAL_SET   circle repaired, candles placed+lit, chalk used
 * 65 CHANTED      three candle chants done; portal open
 * 70 CRYPT        entered crypt via portal
 * 75 KNIGHTS_DEAD three black knights defeated; key obtained
 * 80 DAWN_FREE    cage unlocked; Dawn talked
 * 90 FERN_DEAD    Fern defeated
 *100 WAND_READY   tile puzzle solved; blood ward can be breached
 *110 OWEN_DEAD    zombie Owen+knights defeated; shield taken
 *120 DAWN_DEAD    Dawn defeated; body searched
 *170 COMPLETE     Saradomin finale; combat lamp 28928, prayer lamp 28929
 * </pre>
 *
 * <p><b>Flags</b> (quest bits; {@link Native950QuestRewards#DELIVERED} is framework bit 30).
 * Suspicion is a temporary attribute ({@code doc-suspicion}), not a flag.
 *
 * <p><b>Approximations.</b> Owen follows as a private non-combat NPC during fortress infiltration (no full
 * cutscene camera). Dawn skeleton waves at 75/50/25% HP use onNpcDeath + damage-hook summoning rather than a
 * dedicated boss script. Dulcin cosmetic override is recorded as a flag only (no full overrides UI). Title
 * selection is stored as a 3-bit choice (0=none, 1-4 = Gallant/Pious/Brave/Valiant). Ancient coffin lamps
 * (28930/28932) are one-shot via coffin flags; quest lamps 28928/28929 track rubs for replacement. Cabbage
 * replant is a direct scorch-mark Search consuming 12 cabbage seeds (5324) at Farming 7 for +250 Farming XP
 * rather than a full farming-patch grow cycle. Tile animal floor pieces are Touch objects 86825 spawned on the
 * sixteen wiki pair coords when the wand room is first entered.
 */
final class Native950QDeathOfChivalry extends Native950QuestBase {
    static final int KEY = 159, DEFINITION = 363, QUEST_VARBIT = 19966, BASE_VARP = 3820;

    static final int STARTED = 5, MET_SARA = 10, DISGUISED = 15, FORTRESS = 20, YORK_DONE = 25, STAIR1_DONE = 30,
            MARIUS_DONE = 35, STAIR2_DONE = 40, GRAVES_DONE = 50, RITUAL_PREP = 55, RITUAL_SET = 60, CHANTED = 65,
            CRYPT = 70, KNIGHTS_DEAD = 75, DAWN_FREE = 80, FERN_DEAD = 90, WAND_READY = 100, OWEN_DEAD = 110,
            DAWN_DEAD = 120, COMPLETE = 170;

    static final int[] STAGES = {STARTED, MET_SARA, DISGUISED, FORTRESS, YORK_DONE, STAIR1_DONE, MARIUS_DONE,
            STAIR2_DONE, GRAVES_DONE, RITUAL_PREP, RITUAL_SET, CHANTED, CRYPT, KNIGHTS_DEAD, DAWN_FREE, FERN_DEAD,
            WAND_READY, OWEN_DEAD, DAWN_DEAD, COMPLETE};

    // ---- flags -----------------------------------------------------------------------------------------------
    static final int GRAVES_KILLED = 1, LETTER = 1 << 1, CANDLES = 1 << 2, CHALK = 1 << 3, GRIMOIRE_READ = 1 << 4,
            CIRCLE_FIXED = 1 << 5;
    static final int CANDLE0_PLACED = 1 << 6, CANDLE1_PLACED = 1 << 7, CANDLE2_PLACED = 1 << 8;
    static final int CANDLE0_LIT = 1 << 9, CANDLE1_LIT = 1 << 10, CANDLE2_LIT = 1 << 11;
    static final int CHANT0 = 1 << 12, CHANT1 = 1 << 13, CHANT2 = 1 << 14;
    static final int KEY_FLAG = 1 << 15, RUNES_TAKEN = 1 << 16, MESSAGE_TAKEN = 1 << 17, SUPPLY_DONE = 1 << 18;
    static final int OWEN_SHIELD = 1 << 19, DAWN_LOOT = 1 << 20;
    static final int TITLE_SHIFT = 21, TITLE_MASK = 7 << TITLE_SHIFT; // 0 none, 1 Gallant, 2 Pious, 3 Brave, 4 Valiant
    static final int COFFIN40 = 1 << 24, COFFIN60 = 1 << 25, COFFIN80 = 1 << 26;
    static final int CABBAGE_DONE = 1 << 27, DULCIN_OVERRIDE = 1 << 28;
    /** Combat lamp rubbed. Prayer lamp rub is bit-packed with dulcin's neighbour via {@link #LAMP_PRAYER_RUBBED}. */
    static final int LAMP_COMBAT_RUBBED = 1 << 29;
    /**
     * Prayer lamp rubbed - stored in the unused high half of the title field when title &lt;= 4:
     * title uses values 0-4 (bits 21-22 primarily); bit 23 of TITLE_MASK doubles as this when set with title value|4 cleared.
     * Implementation stores it as an independent OR of {@code 1<<23} and keeps title in bits 21-22 only (0-3...4 needs bit 23).
     * Titles are therefore recorded as 1-4 in bits 21-23 normally; prayer rub is tracked by destroying the lamp only
     * (approximation: Saradomin replaces an unowned prayer lamp once while delivered). Constant kept for call sites.
     */
    static final int LAMP_PRAYER_RUBBED = 0; // intentional: prayer rub has no spare flag bit; see Lamps / javadoc Approximations

    static final int RITUAL_MATS = LETTER | CANDLES | CHALK | GRIMOIRE_READ;
    static final int CANDLES_ALL_PLACED = CANDLE0_PLACED | CANDLE1_PLACED | CANDLE2_PLACED;
    static final int CANDLES_ALL_LIT = CANDLE0_LIT | CANDLE1_LIT | CANDLE2_LIT;
    static final int CHANTS_ALL = CHANT0 | CHANT1 | CHANT2;
    static final int RITUAL_READY = CIRCLE_FIXED | CANDLES_ALL_PLACED | CANDLES_ALL_LIT; // chalk use is CIRCLE after chalk item

    // ---- side varbits (varps 3820-3823) -----------------------------------------------------------------------
    static final int VB_OWEN = 19967, VB_SARA = 19968, VB_ARMOUR = 19973, VB_GRIMOIRE = 19988, VB_CIRCLE = 19992;
    static final int VB_CANDLE_NW = 19994, VB_CANDLE_NE = 19995, VB_CANDLE_SE = 19996;
    static final int VB_YORK = 20004, VB_MARIUS = 20005, VB_GRAVES = 20006;

    // ---- NPCs ------------------------------------------------------------------------------------------------
    static final int OWEN = 18021, OWEN_FOLLOW = 18022, OWEN_FOLLOW_B = 18023;
    static final int OWEN_CRYPT = 18028, OWEN_ZOMBIE = 18030, OWEN_CORPSE = 18031, OWEN_POST = 18032;
    static final int SARA_MULTI = 18035, SARADOMIN = 24060;
    static final int GUARD_A = 18036, GUARD_B = 18037, GUARD_C = 18038;
    static final int YORK = 18039, MARIUS = 18043, GRAVES = 18047, GRAVES_BODY = 18048;
    static final int KNIGHT_A = 18071, KNIGHT_B = 18072, KNIGHT_C = 18073;
    static final int KNIGHT_BODY_A = 18074, KNIGHT_BODY_B = 18075, KNIGHT_BODY_C = 18076;
    static final int DAMSEL = 18077, DAWN_TALK = 18079, DAWN_ATTACK = 18083, DAWN_CORPSE = 18084;
    static final int FERN_TALK = 18086, FERN_ATTACK = 18087;
    static final int ZOMBIE_A = 18089, ZOMBIE_B = 18090;
    static final int SKEL_W = 18091, SKEL_W2 = 18092, SKEL_A = 18093, SKEL_M = 18094;

    // ---- objects ---------------------------------------------------------------------------------------------
    static final int OWEN_MULTI_OBJ = 86694, ARMOUR_MULTI = 86699, ARMOUR_SUIT = 86695, ARMOUR_EMPTY = 86696;
    static final int PORTCULLIS_FORT = 86700;
    static final int STAIRS_NW_UP = 86701, STAIRS_NW_DOWN = 86702, STAIRS_SE_UP = 86703, STAIRS_SE_DOWN = 86704;
    static final int STAIRS_NW2_UP = 86705, STAIRS_NW2_DOWN = 86706, DESK = 86707;
    static final int STAIRS_RITUAL_UP = 86709, STAIRS_RITUAL_DOWN = 86710;
    static final int GRIMOIRE_MULTI = 86713, GRIMOIRE_OBJ = 86711, LECTERN = 86712;
    static final int WARDROBE = 86714, WARDROBE_OPEN = 86715, CANDLE_BOX = 86717, SHELF = 86719;
    static final int CIRCLE_MULTI = 86726, CIRCLE_FIXED_OBJ = 86725;
    static final int CANDLE_MULTI_NW = 86733, CANDLE_MULTI_NE = 86734, CANDLE_MULTI_SE = 86735;
    static final int MELTED = 86727, UNLIT = 86729, LIT = 86731;
    static final int PORTAL_MULTI = 86739, PORTAL_ENTER = 86738, PORTAL_CRYPT = 86743;
    static final int CAGE = 86766, SUPPLY = 86767, MESSAGE_OBJ = 86768, DOORWAY = 86770;
    static final int PORTCULLIS_FERN = 86815, PORTCULLIS_TOMB = 86810, BLOOD_WARD = 86818, WAND_PEDESTAL = 86819;
    static final int TOUCH_TILE = 86825;
    static final int COFFIN_40 = 86791, COFFIN_60 = 86794, COFFIN_80 = 86797;
    static final int SCORCH = 86683;

    // ---- items -----------------------------------------------------------------------------------------------
    static final int HELM = 28912, CUIRASS = 28913, GOWN = 28914, GAUNTLETS = 28915, BOOTS = 28916;
    static final int[] ARMOUR = {HELM, CUIRASS, GOWN, GAUNTLETS, BOOTS};
    static final int JOURNAL = 28917, JOURNAL_B = 28918, GRIMOIRE_ITEM = 28919, RED_CANDLE = 28920, CHALK_ITEM = 28921;
    static final int CAGE_KEY = 28922, LETTER_ITEM = 28923, HANDWRITTEN = 28924, WAND = 28925, DAWN_KEY = 28926;
    static final int SKULL = 28927, LAMP_COMBAT = 28928, LAMP_PRAYER = 28929;
    static final int LAMP_ANCIENT = 28930, GILDED_CABBAGE = 28931, LAMP_ANCIENT_PRAYER = 28932, SHIELD = 28933;
    static final int FIRE_RUNE = 554, WATER_RUNE = 555, COINS = 995, CABBAGE_SEED = 5324;

    // ---- tiles -----------------------------------------------------------------------------------------------
    static final WorldTile OWEN_TILE = t(3051, 3502, 0), SARA_TILE = t(3052, 3504, 0), ARMOUR_TILE = t(3047, 3499, 0);
    static final WorldTile MONASTERY = t(3051, 3502, 0), FORTRESS_LAND = t(3021, 3536, 0);
    static final WorldTile PORTCULLIS_TILE = t(3022, 3538, 0);
    static final WorldTile GUARD_PORT_TILE = t(3021, 3539, 0), YORK_TILE = t(3015, 3555, 0);
    static final WorldTile STAIR_NW_TILE = t(2998, 3576, 0), GUARD_STAIR1_TILE = t(2999, 3575, 0);
    static final WorldTile MARIUS_TILE = t(3016, 3542, 1), STAIR_SE_TILE = t(3030, 3535, 1), GUARD_STAIR2_TILE = t(3029, 3536, 1);
    static final WorldTile GRAVES_TILE = t(3022, 3568, 2), DESK_TILE = t(3022, 3575, 2);
    static final WorldTile RITUAL_STAIR = t(3030, 3576, 2), RITUAL_ROOM = t(3032, 3578, 3);
    static final WorldTile WARDROBE_TILE = t(3026, 3574, 3), CANDLE_BOX_TILE = t(3027, 3571, 3), SHELF_TILE = t(3026, 3576, 3);
    static final WorldTile GRIMOIRE_TILE = t(3029, 3576, 3), CIRCLE_TILE = t(3032, 3578, 3), PORTAL_TILE = t(3033, 3579, 3);
    static final WorldTile CANDLE_NW_TILE = t(3032, 3581, 3), CANDLE_NE_TILE = t(3035, 3581, 3), CANDLE_SE_TILE = t(3035, 3578, 3);
    static final WorldTile CRYPT_LAND = t(93, 990, 0), CAGE_TILE = t(101, 932, 0), SUPPLY_TILE = t(96, 923, 0);
    static final WorldTile MESSAGE_TILE = t(104, 923, 0), DOORWAY_TILE = t(117, 926, 0);
    static final WorldTile FERN_GATE = t(95, 886, 0), FERN_TILE = t(95, 880, 0);
    static final WorldTile WARD_TILE = t(96, 840, 0), TOMB_GATE = t(159, 911, 0), SARA_CRYPT = t(155, 915, 0);
    static final WorldTile DAWN_FIGHT = t(100, 920, 0), OWEN_FIGHT = t(98, 925, 0);

    /** Touch-tile pairs: Centaur, Lion, Owl, Rabbit, Unicorn, Icyene, Star, Knight. */
    static final int[][] TILE_PAIRS = {
            {94, 842, 96, 838}, {95, 842, 98, 840}, {94, 839, 96, 842}, {97, 842, 98, 838},
            {95, 838, 98, 842}, {94, 838, 94, 841}, {97, 838, 98, 839}, {94, 840, 98, 841}
    };

    static final String SUSPICION = "doc-suspicion", PUZZLE = "doc-puzzle", PUZZLE_FIRST = "doc-puzzle-first";
    static final String DAWN_WAVE = "doc-dawn-wave", RUN = "doc-run";

    /** Completion backpack: the two lamps. Shield, skull and coins are claimed from bodies during the quest. */
    static final Native950QuestRewards.Reward REWARD = Native950QuestRewards.Reward.of(
            new Item(LAMP_COMBAT, 1), new Item(LAMP_PRAYER, 1));

    private static final List<Native950QuestSpawns.Spawn> SPAWNS;
    static {
        List<Native950QuestSpawns.Spawn> rows = new ArrayList<Native950QuestSpawns.Spawn>();
        rows.add(Native950QuestSpawns.at(OWEN, OWEN_TILE.getX(), OWEN_TILE.getY(), 0)
                .shownTo((v, n) -> module() != null && module().owenMonastery(v)));
        rows.add(Native950QuestSpawns.at(SARADOMIN, SARA_TILE.getX(), SARA_TILE.getY(), 0)
                .shownTo((v, n) -> module() != null && module().saraMonastery(v)));
        rows.add(Native950QuestSpawns.at(GUARD_A, GUARD_PORT_TILE.getX(), GUARD_PORT_TILE.getY(), 0)
                .shownTo((v, n) -> module() != null && module().between(v, DISGUISED, FORTRESS)));
        rows.add(Native950QuestSpawns.at(YORK, YORK_TILE.getX(), YORK_TILE.getY(), 0)
                .shownTo((v, n) -> module() != null && module().between(v, FORTRESS, YORK_DONE)));
        rows.add(Native950QuestSpawns.at(GUARD_B, GUARD_STAIR1_TILE.getX(), GUARD_STAIR1_TILE.getY(), 0)
                .shownTo((v, n) -> module() != null && module().between(v, YORK_DONE, STAIR1_DONE)));
        rows.add(Native950QuestSpawns.at(MARIUS, MARIUS_TILE.getX(), MARIUS_TILE.getY(), 1)
                .shownTo((v, n) -> module() != null && module().between(v, STAIR1_DONE, MARIUS_DONE)));
        rows.add(Native950QuestSpawns.at(GUARD_C, GUARD_STAIR2_TILE.getX(), GUARD_STAIR2_TILE.getY(), 1)
                .shownTo((v, n) -> module() != null && module().between(v, MARIUS_DONE, STAIR2_DONE)));
        rows.add(Native950QuestSpawns.at(GRAVES, GRAVES_TILE.getX(), GRAVES_TILE.getY(), 2)
                .shownTo((v, n) -> module() != null && module().at(v, STAIR2_DONE)));
        rows.add(Native950QuestSpawns.at(GRAVES_BODY, GRAVES_TILE.getX(), GRAVES_TILE.getY(), 2)
                .shownTo((v, n) -> module() != null && module().valid(v) && module().stage(v) >= GRAVES_DONE
                        && (module().questFlags(v) & GRAVES_KILLED) != 0 && module().stage(v) < COMPLETE));
        SPAWNS = Collections.unmodifiableList(rows);
    }

    final Native950QDeathOfChivalryTalk talk = new Native950QDeathOfChivalryTalk(this);

    Native950QDeathOfChivalry() { super(KEY, DEFINITION, "The Death of Chivalry"); }

    static Native950QDeathOfChivalry module() {
        Object m = Native950QuestRegistry.implementation(KEY);
        return m instanceof Native950QDeathOfChivalry ? (Native950QDeathOfChivalry) m : null;
    }
    static WorldTile t(int x, int y, int z) { return new WorldTile(x, y, z); }

    static int title(int flags) { return (flags & TITLE_MASK) >>> TITLE_SHIFT; }
    static int withTitle(int flags, int title) { return (flags & ~TITLE_MASK) | ((title & 7) << TITLE_SHIFT); }
    static boolean isStage(int s) { for (int v : STAGES) if (v == s) return true; return false; }

    boolean between(Player p, int from, int to) {
        if (!valid(p)) return false;
        int s = stage(p);
        return s >= from && s <= to;
    }
    boolean owenMonastery(Player p) { return valid(p) && stage(p) >= STARTED && stage(p) <= DISGUISED; }
    boolean saraMonastery(Player p) { return valid(p) && stage(p) >= MET_SARA && stage(p) <= DISGUISED; }
    boolean flag(Player p, int mask) { return valid(p) && (questFlags(p) & mask) == mask; }

    static int suspicion(Player p) {
        Object v = p.getTemporaryAttributtes().get(SUSPICION);
        return v instanceof Integer ? (Integer) v : 0;
    }
    static void setSuspicion(Player p, int value) {
        p.getTemporaryAttributtes().put(SUSPICION, Math.max(0, Math.min(100, value)));
    }
    static void addSuspicion(Player p, int delta) { setSuspicion(p, suspicion(p) + delta); }

    static int scaledLife(Player p) {
        int combat = p.getSkills() == null ? 3 : Math.max(3, p.getSkills().getCombatLevel());
        int lp = combat * 150;
        return Math.max(1000, Math.min(49500, lp));
    }
    static int scaledLife(Player p, double factor) {
        return Math.max(1000, Math.min(49500, (int) (scaledLife(p) * factor)));
    }

    boolean armourEquipped(Player p) {
        return worn(p, Equipment.SLOT_HAT, HELM) && worn(p, Equipment.SLOT_CHEST, CUIRASS)
                && worn(p, Equipment.SLOT_LEGS, GOWN) && worn(p, Equipment.SLOT_HANDS, GAUNTLETS)
                && worn(p, Equipment.SLOT_FEET, BOOTS);
    }
    boolean armourWornAny(Player p) {
        for (int id : ARMOUR) if (wornId(p, id)) return true;
        return false;
    }
    static boolean worn(Player p, int slot, int id) {
        Item i = p.getEquipment().getItem(slot);
        return i != null && i.getId() == id;
    }
    static boolean wornId(Player p, int id) {
        for (int s = 0; s < 15; s++) {
            Item i = p.getEquipment().getItem(s);
            if (i != null && i.getId() == id) return true;
        }
        return false;
    }
    boolean ownsArmourSet(Player p) {
        for (int id : ARMOUR) if (!Native950QuestExchange.owns(p, id) && !wornId(p, id)) return false;
        return true;
    }

    // ================================================================= state
    @Override protected boolean legal(int stage, int flags) {
        if (stage == 0) return flags == 0;
        if (!isStage(stage)) return false;
        if (title(flags) > 4) return false;
        int ritual = LETTER | CANDLES | CHALK | GRIMOIRE_READ | CIRCLE_FIXED | CANDLES_ALL_PLACED | CANDLES_ALL_LIT | CHANTS_ALL;
        int mid = GRAVES_KILLED | ritual | KEY_FLAG | RUNES_TAKEN | MESSAGE_TAKEN | SUPPLY_DONE | OWEN_SHIELD | DAWN_LOOT;
        int post = TITLE_MASK | COFFIN40 | COFFIN60 | COFFIN80 | CABBAGE_DONE | DULCIN_OVERRIDE | LAMP_COMBAT_RUBBED;
        if (stage < GRAVES_DONE) return flags == 0;
        if (stage == GRAVES_DONE) return (flags & ~(GRAVES_KILLED | RITUAL_MATS)) == 0
                && ((flags & GRAVES_KILLED) == GRAVES_KILLED || flags == 0 || (flags & RITUAL_MATS) != 0);
        if (stage == RITUAL_PREP) return (flags & GRAVES_KILLED) == GRAVES_KILLED && (flags & RITUAL_MATS) == RITUAL_MATS
                && (flags & ~(GRAVES_KILLED | RITUAL_MATS | CIRCLE_FIXED | CANDLES_ALL_PLACED | CANDLES_ALL_LIT)) == 0;
        if (stage == RITUAL_SET) return (flags & (GRAVES_KILLED | RITUAL_MATS | RITUAL_READY)) == (GRAVES_KILLED | RITUAL_MATS | RITUAL_READY)
                && (flags & ~(GRAVES_KILLED | RITUAL_MATS | RITUAL_READY | CHANTS_ALL)) == 0;
        if (stage == CHANTED) return (flags & (GRAVES_KILLED | RITUAL_MATS | RITUAL_READY | CHANTS_ALL))
                == (GRAVES_KILLED | RITUAL_MATS | RITUAL_READY | CHANTS_ALL)
                && (flags & ~(GRAVES_KILLED | ritual | KEY_FLAG | RUNES_TAKEN | MESSAGE_TAKEN | SUPPLY_DONE)) == 0;
        if (stage >= CRYPT && stage < COMPLETE) {
            int allow = mid;
            if (stage < KNIGHTS_DEAD) allow &= ~KEY_FLAG;
            if (stage < OWEN_DEAD) allow &= ~OWEN_SHIELD;
            if (stage < DAWN_DEAD) allow &= ~DAWN_LOOT;
            return (flags & GRAVES_KILLED) == GRAVES_KILLED && (flags & RITUAL_MATS) == RITUAL_MATS
                    && (flags & RITUAL_READY) == RITUAL_READY && (flags & CHANTS_ALL) == CHANTS_ALL
                    && (flags & ~allow) == 0;
        }
        if (stage == COMPLETE) return (flags & ~(mid | post)) == 0
                && (flags & GRAVES_KILLED) == GRAVES_KILLED
                && (flags & DAWN_LOOT) == DAWN_LOOT;
        return false;
    }

    @Override protected void extraVars(Player p) {
        if (!valid(p)) {
            writeBit(p, VB_OWEN, 0); writeBit(p, VB_SARA, 0); writeBit(p, VB_ARMOUR, 0);
            writeBit(p, VB_GRIMOIRE, 0); writeBit(p, VB_CIRCLE, 0);
            writeBit(p, VB_CANDLE_NW, 0); writeBit(p, VB_CANDLE_NE, 0); writeBit(p, VB_CANDLE_SE, 0);
            writeBit(p, VB_YORK, 0); writeBit(p, VB_MARIUS, 0); writeBit(p, VB_GRAVES, 0);
            return;
        }
        int s = stage(p), f = questFlags(p);
        writeBit(p, VB_OWEN, s >= STARTED && s <= DISGUISED ? 2 : 0);
        writeBit(p, VB_SARA, s >= MET_SARA && s <= DISGUISED ? 1 : 0);
        if (s == MET_SARA && !ownsArmourSet(p)) writeBit(p, VB_ARMOUR, 1);
        else if (s >= DISGUISED || ownsArmourSet(p)) writeBit(p, VB_ARMOUR, 2);
        else writeBit(p, VB_ARMOUR, 0);
        writeBit(p, VB_GRIMOIRE, (f & GRIMOIRE_READ) != 0 || Native950QuestExchange.owns(p, GRIMOIRE_ITEM) ? 1 : 0);
        writeBit(p, VB_CIRCLE, (f & CIRCLE_FIXED) != 0 ? 5 : 0);
        writeBit(p, VB_CANDLE_NW, candleVar(f, CANDLE0_PLACED, CANDLE0_LIT));
        writeBit(p, VB_CANDLE_NE, candleVar(f, CANDLE1_PLACED, CANDLE1_LIT));
        writeBit(p, VB_CANDLE_SE, candleVar(f, CANDLE2_PLACED, CANDLE2_LIT));
        writeBit(p, VB_YORK, s > YORK_DONE ? 1 : 0);
        writeBit(p, VB_MARIUS, s > MARIUS_DONE ? 1 : 0);
        writeBit(p, VB_GRAVES, (f & GRAVES_KILLED) != 0 ? 1 : 0);
    }
    static int candleVar(int f, int placed, int lit) {
        if ((f & lit) != 0) return 2;
        if ((f & placed) != 0) return 1;
        return 0;
    }

    @Override protected List<String> journal(Player p, int stage, int flags) {
        Native950QuestCatalog.Quest q = Native950QuestCatalog.get(KEY);
        if (stage == 0) return Arrays.asList(q.text(7814));
        if (stage >= COMPLETE) return Native950QuestRewards.owed(p, this)
                ? Arrays.asList("<col=ffcc66>QUEST COMPLETE!</col>", owedLine(p))
                : Collections.singletonList("<col=ffcc66>QUEST COMPLETE!</col>");
        List<String> lines = new ArrayList<String>();
        switch (stage) {
            case STARTED: lines.add("Saradomin appeared at the monastery. I should speak with him."); break;
            case MET_SARA: lines.add("I should pick up the Black Knight captain's armour and equip all five pieces."); break;
            case DISGUISED: lines.add("Disguised, I can ask Saradomin to teleport me to the Black Knights' Fortress."); break;
            case FORTRESS: lines.add("I am inside the fortress. I should speak to Lieutenant York."); break;
            case YORK_DONE: lines.add("I should climb the north-west staircase."); break;
            case STAIR1_DONE: lines.add("I should speak to Hierophant Marius on this floor."); break;
            case MARIUS_DONE: lines.add("I should climb the south-east staircase."); break;
            case STAIR2_DONE: lines.add("I should speak to Lieutenant Graves."); break;
            case GRAVES_DONE: lines.add("I need ritual materials from Dulcin's quarters upstairs: letter, candles, chalk and the grimoire."); break;
            case RITUAL_PREP: lines.add("Repair the circle, place and light the candles, then use chalk on the circle."); break;
            case RITUAL_SET: lines.add("Chant over the candles NW, then NE, then SE."); break;
            case CHANTED: lines.add("The portal is open. Remove the disguise armour and enter."); break;
            case CRYPT: lines.add("Defeat the three Black Knights in the crypt."); break;
            case KNIGHTS_DEAD: lines.add("Search the knights for a key and free Dawn from the cage."); break;
            case DAWN_FREE: lines.add("Search the supply crate, then face Fern beyond the portcullis."); break;
            case FERN_DEAD: lines.add("Solve the tile puzzle and breach the blood ward to take the wand."); break;
            case WAND_READY: lines.add("Dawn stole the wand. Defeat zombie Owen and the Black Knight zombies."); break;
            case OWEN_DEAD: lines.add("Take Owen's shield and defeat Dawn."); break;
            case DAWN_DEAD: lines.add("Search Dawn's body, then speak to Saradomin in the tomb."); break;
            default: break;
        }
        return lines;
    }
    @Override protected String owedLine(Player p) { return "Make room in your backpack, then collect your rewards from Saradomin."; }
    @Override public int[] completedState() { return new int[]{COMPLETE, GRAVES_KILLED | RITUAL_MATS | RITUAL_READY | CHANTS_ALL | KEY_FLAG | DAWN_LOOT | Native950QuestRewards.DELIVERED}; }
    @Override public WorldTile devTile() { return new WorldTile(OWEN_TILE); }
    @Override public List<Native950QuestSpawns.Spawn> spawns() { return SPAWNS; }

    boolean advance(Player p, int from, int to, int addFlags) {
        if (!at(p, from)) return false;
        int next = questFlags(p) | addFlags;
        if (!legalRow(to, next)) return false;
        set(p, to, next);
        return true;
    }
    boolean setFlags(Player p, int addFlags) {
        if (!valid(p)) return false;
        int s = stage(p), next = questFlags(p) | addFlags;
        if (!legalRow(s, next)) return false;
        set(p, s, next);
        return true;
    }

    // ================================================================= verify
    @Override protected void verifyMore(Native950QuestCatalog.Quest q) {
        if (!varbit() || variable() != QUEST_VARBIT || started() != STARTED || completed() != COMPLETE)
            throw new IllegalStateException("Death of Chivalry state var changed");
        if (q.members || q.points != 3 || !q.skills.isEmpty() || !q.prerequisites.isEmpty())
            throw new IllegalStateException("Death of Chivalry requirements changed");
        VarBitDefinitions bit = VarBitDefinitions.getClientVarpBitDefinitions(QUEST_VARBIT);
        if (bit.baseVar != BASE_VARP || bit.startBit != 0 || bit.endBit != 7)
            throw new IllegalStateException("Varbit 19966 layout changed");
        if (!"Talk to Sir Owen at the monastery west of Edgeville.".equals(q.text(7814)))
            throw new IllegalStateException("Start text changed");
        npc(OWEN, "Sir Owen", "Talk to"); npc(SARADOMIN, "Saradomin", "Talk to");
        npc(GUARD_A, "Fortress guard", "Talk to"); npc(YORK, "Lieutenant York", "Talk to");
        npc(MARIUS, "Hierophant Marius", "Talk to"); npc(GRAVES, "Lieutenant Graves", "Talk to");
        npc(GRAVES_BODY, "Lieutenant Graves", "Search");
        npc(KNIGHT_A, "Black Knight", "Attack"); npc(FERN_ATTACK, "Fern", "Attack");
        npc(DAWN_ATTACK, "Dawn", "Attack"); npc(OWEN_ZOMBIE, "Sir Owen", "Attack");
        pinItem(HELM, "Black Knight captain's helm"); pinItem(CUIRASS, "Black Knight captain's cuirass");
        pinItem(GOWN, "Black Knight captain's gown"); pinItem(GAUNTLETS, "Black Knight captain's gauntlets");
        pinItem(BOOTS, "Black Knight captain's boots");
        pinItem(GRIMOIRE_ITEM, "Grimoire"); pinItem(RED_CANDLE, "Red candle"); pinItem(CHALK_ITEM, "Chalk");
        pinItem(CAGE_KEY, "Cage door key"); pinItem(LETTER_ITEM, "Letter from Lord Daquarius"); pinItem(WAND, "Wand of Resurrection");
        pinItem(DAWN_KEY, "Dawn's key"); pinItem(SKULL, "Skull of Remembrance");
        pinItem(LAMP_COMBAT, "Combat XP lamp"); pinItem(LAMP_PRAYER, "Prayer XP lamp");
        pinItem(SHIELD, "Sir Owen Sonde's shield");
        ItemDefinitions combat = ItemDefinitions.getItemDefinitions(LAMP_COMBAT);
        if (combat.getCSOpcode(58, 0) != 5000) throw new IllegalStateException("Combat lamp XP param changed");
        pinObject(ARMOUR_SUIT, "Suit of armour", "Pick up"); pinObject(PORTCULLIS_FORT, "Portcullis", "Open");
        pinObject(CAGE, "Cage", "Unlock"); pinObject(SUPPLY, "Supply crate", "Search");
        pinObject(BLOOD_WARD, "Blood ward", "Breach"); pinObject(TOUCH_TILE, "Tile", "Touch");
        pinObject(PORTAL_ENTER, "Portal", "Enter"); pinObject(PORTAL_CRYPT, "Portal", "Enter");
    }
    private static void npc(int id, String name, String opt) {
        NPCDefinitions d = NPCDefinitions.getNPCDefinitions(id);
        if (!name.equals(d.name)) throw new IllegalStateException("NPC " + id + " name: " + d.name);
        boolean found = false;
        if (d.menuOptions != null) for (String o : d.menuOptions) if (opt.equals(o)) found = true;
        if (!found) throw new IllegalStateException("NPC " + id + " missing " + opt);
    }
    private static void pinItem(int id, String name) {
        ItemDefinitions d = ItemDefinitions.getItemDefinitions(id);
        if (!name.equals(d.getName())) throw new IllegalStateException("Item " + id + " name: " + d.getName());
    }
    private static void pinObject(int id, String name, String opt) {
        ObjectDefinitions d = ObjectDefinitions.getObjectDefinitions(id);
        if (!name.equals(d.name)) throw new IllegalStateException("Object " + id + " name: " + d.name);
        boolean found = false;
        if (d.options != null) for (String o : d.options) if (opt.equals(o)) found = true;
        if (!found) throw new IllegalStateException("Object " + id + " missing " + opt);
    }

    // ================================================================= ids
    @Override public int[] npcIds() {
        return new int[]{OWEN, OWEN_FOLLOW, OWEN_FOLLOW_B, OWEN_CRYPT, OWEN_ZOMBIE, OWEN_CORPSE, OWEN_POST,
                SARADOMIN, GUARD_A, GUARD_B, GUARD_C, YORK, MARIUS, GRAVES, GRAVES_BODY,
                KNIGHT_A, KNIGHT_B, KNIGHT_C, KNIGHT_BODY_A, KNIGHT_BODY_B, KNIGHT_BODY_C,
                DAMSEL, DAWN_TALK, DAWN_ATTACK, DAWN_CORPSE, FERN_TALK, FERN_ATTACK,
                ZOMBIE_A, ZOMBIE_B, SKEL_W, SKEL_W2, SKEL_A, SKEL_M};
    }
    @Override public int[] objectIds() {
        return new int[]{OWEN_MULTI_OBJ, ARMOUR_MULTI, ARMOUR_SUIT, ARMOUR_EMPTY, PORTCULLIS_FORT,
                STAIRS_NW_UP, STAIRS_NW_DOWN, STAIRS_SE_UP, STAIRS_SE_DOWN, STAIRS_NW2_UP, STAIRS_NW2_DOWN, DESK,
                STAIRS_RITUAL_UP, STAIRS_RITUAL_DOWN, GRIMOIRE_MULTI, GRIMOIRE_OBJ, LECTERN,
                WARDROBE, WARDROBE_OPEN, CANDLE_BOX, SHELF, CIRCLE_MULTI, CIRCLE_FIXED_OBJ,
                CANDLE_MULTI_NW, CANDLE_MULTI_NE, CANDLE_MULTI_SE, MELTED, UNLIT, LIT,
                PORTAL_MULTI, PORTAL_ENTER, PORTAL_CRYPT, CAGE, SUPPLY, MESSAGE_OBJ, DOORWAY,
                PORTCULLIS_FERN, PORTCULLIS_TOMB, BLOOD_WARD, WAND_PEDESTAL, TOUCH_TILE,
                COFFIN_40, COFFIN_60, COFFIN_80, SCORCH};
    }
    @Override public int[] itemIds() {
        return new int[]{HELM, CUIRASS, GOWN, GAUNTLETS, BOOTS, JOURNAL, JOURNAL_B, GRIMOIRE_ITEM, RED_CANDLE,
                CHALK_ITEM, CAGE_KEY, LETTER_ITEM, HANDWRITTEN, WAND, DAWN_KEY, SKULL, LAMP_COMBAT, LAMP_PRAYER,
                LAMP_ANCIENT, GILDED_CABBAGE, LAMP_ANCIENT_PRAYER, SHIELD};
    }

    // ================================================================= NPCs
    @Override public boolean handlesNpc(Player p, NPC n, int option) {
        if (p == null || n == null || !valid(p)) return false;
        String opt = n.getNative950MenuOption(option);
        if (opt == null) return false;
        int id = n.getId(), s = stage(p);
        if ("Talk to".equalsIgnoreCase(opt)) {
            if (id == OWEN && owenMonastery(p)) return true;
            if (id == SARADOMIN && (saraMonastery(p) || s == DAWN_DEAD || s >= COMPLETE)) return true;
            if (id == GUARD_A || id == GUARD_B || id == GUARD_C || id == YORK || id == MARIUS || id == GRAVES)
                return s >= DISGUISED && s <= STAIR2_DONE;
            if (id == DAMSEL || id == DAWN_TALK) return s >= KNIGHTS_DEAD && s <= DAWN_FREE;
            if (id == FERN_TALK) return s == DAWN_FREE;
            if (id == OWEN_FOLLOW || id == OWEN_FOLLOW_B || id == OWEN_CRYPT) return Native950QuestNpcs.owner(n) == p;
            return false;
        }
        if ("Search".equalsIgnoreCase(opt)) {
            if (id == GRAVES_BODY) return s >= GRAVES_DONE;
            if (id == KNIGHT_BODY_A || id == KNIGHT_BODY_B || id == KNIGHT_BODY_C) return s >= KNIGHTS_DEAD;
            if (id == OWEN_CORPSE) return s >= OWEN_DEAD;
            if (id == DAWN_CORPSE) return s >= DAWN_DEAD;
            return false;
        }
        if ("Attack".equalsIgnoreCase(opt)) return Native950QuestNpcs.owner(n) == p;
        return false;
    }
    @Override public void interactNpc(Player p, NPC n, int option) {
        if (!handlesNpc(p, n, option) || !Native950QuestReach.nearNpc(p, n)) return;
        verifyCacheBindings();
        String opt = n.getNative950MenuOption(option);
        if ("Talk to".equalsIgnoreCase(opt)) {
            if (n.getId() == OWEN || n.getId() == SARADOMIN) talk.monastery(p, n);
            else if (n.getId() == GUARD_A || n.getId() == GUARD_B || n.getId() == GUARD_C || n.getId() == YORK
                    || n.getId() == MARIUS || n.getId() == GRAVES) Native950QDeathOfChivalryFortress.talk(this, p, n);
            else if (n.getId() == DAMSEL || n.getId() == DAWN_TALK) talk.dawn(p, n);
            else if (n.getId() == FERN_TALK) talk.fern(p, n);
            else if (n.getId() == OWEN_FOLLOW || n.getId() == OWEN_FOLLOW_B || n.getId() == OWEN_CRYPT) talk.owenFollow(p, n);
            return;
        }
        if ("Search".equalsIgnoreCase(opt)) Native950QDeathOfChivalryCrypt.searchNpc(this, p, n);
    }
    @Override public String attackRefusal(Player p, NPC n) { return Native950QDeathOfChivalryCrypt.attackRefusal(this, p, n); }
    @Override public int damage(Player p, NPC n, int requested, Hit.HitLook look) {
        return Native950QDeathOfChivalryCrypt.damage(this, p, n, requested);
    }
    @Override public void onNpcDeath(Player killer, NPC n) { Native950QDeathOfChivalryCrypt.onDeath(this, killer, n); }

    // ================================================================= objects
    @Override public boolean matches(WorldObject o, int clickedId, Player p) {
        if (o == null || p == null || !valid(p)) return false;
        int id = o.getId();
        if (id == ARMOUR_MULTI) return clickedId == ARMOUR_SUIT || clickedId == ARMOUR_EMPTY;
        if (id == GRIMOIRE_MULTI) return clickedId == GRIMOIRE_OBJ || clickedId == LECTERN;
        if (id == CIRCLE_MULTI) return clickedId >= 86720 && clickedId <= 86725;
        if (id == CANDLE_MULTI_NW || id == CANDLE_MULTI_NE || id == CANDLE_MULTI_SE)
            return clickedId == MELTED || clickedId == UNLIT || clickedId == LIT;
        if (id == PORTAL_MULTI) return clickedId == PORTAL_ENTER || clickedId == 86737;
        return false;
    }
    @Override public boolean acceptsObject(Player p, WorldObject o, int option) {
        if (o == null || option < 1 || option > 2 || !valid(p)) return false;
        int id = o.getId();
        for (int want : objectIds()) if (id == want) return stage(p) > 0 || id == OWEN_MULTI_OBJ;
        return false;
    }
    @Override public void useObject(Player p, WorldObject o, int option) {
        if (!acceptsObject(p, o, option) || !Native950QuestReach.beside(p, o)) return;
        verifyCacheBindings();
        int id = o.getId(), s = stage(p);
        if (id == ARMOUR_MULTI || id == ARMOUR_SUIT) { talk.pickupArmour(p); return; }
        if (id == PORTCULLIS_FORT) { Native950QDeathOfChivalryFortress.openPortcullis(this, p); return; }
        if (id == STAIRS_NW_UP || id == STAIRS_SE_UP || id == STAIRS_NW2_UP || id == STAIRS_RITUAL_UP
                || id == STAIRS_NW_DOWN || id == STAIRS_SE_DOWN || id == STAIRS_NW2_DOWN || id == STAIRS_RITUAL_DOWN) {
            Native950QDeathOfChivalryFortress.stairs(this, p, o); return;
        }
        if (id == DESK) { p.sendMessage("You find Captain Dulcin's journal, but it is locked."); return; }
        if (id == WARDROBE || id == WARDROBE_OPEN || id == CANDLE_BOX || id == SHELF || id == GRIMOIRE_MULTI
                || id == GRIMOIRE_OBJ || id == LECTERN || id == CIRCLE_MULTI || id == CIRCLE_FIXED_OBJ
                || id == CANDLE_MULTI_NW || id == CANDLE_MULTI_NE || id == CANDLE_MULTI_SE
                || id == MELTED || id == UNLIT || id == LIT || id == PORTAL_MULTI || id == PORTAL_ENTER) {
            Native950QDeathOfChivalryRitual.use(this, p, o, option); return;
        }
        if (id == PORTAL_CRYPT || id == CAGE || id == SUPPLY || id == MESSAGE_OBJ || id == DOORWAY
                || id == PORTCULLIS_FERN || id == PORTCULLIS_TOMB || id == BLOOD_WARD || id == WAND_PEDESTAL
                || id == TOUCH_TILE || id == COFFIN_40 || id == COFFIN_60 || id == COFFIN_80 || id == SCORCH) {
            Native950QDeathOfChivalryCrypt.useObject(this, p, o, option); return;
        }
    }
    @Override public boolean acceptsItemOnObject(Player p, WorldObject o, int itemId) {
        if (!valid(p) || o == null) return false;
        int id = o.getId();
        if (itemId == RED_CANDLE && (id == CANDLE_MULTI_NW || id == CANDLE_MULTI_NE || id == CANDLE_MULTI_SE || id == MELTED)) return true;
        if (itemId == CHALK_ITEM && (id == CIRCLE_MULTI || id == CIRCLE_FIXED_OBJ || (id >= 86720 && id <= 86725))) return true;
        if (itemId == SKULL && (id == DAWN_CORPSE || o.getId() == 0)) return false;
        return false;
    }
    @Override public void useItemOnObject(Player p, WorldObject o, int slot, int itemId) {
        if (!acceptsItemOnObject(p, o, itemId) || !Native950QuestReach.beside(p, o)) return;
        Native950QDeathOfChivalryRitual.itemOnObject(this, p, o, slot, itemId);
    }
    @Override public boolean acceptsItemOnNpc(Player p, NPC n, int itemId) {
        return valid(p) && n != null && itemId == SKULL && n.getId() == DAWN_CORPSE && stage(p) >= COMPLETE;
    }
    @Override public void useItemOnNpc(Player p, NPC n, int slot, int itemId) {
        if (!acceptsItemOnNpc(p, n, itemId) || !Native950QuestReach.nearNpc(p, n)) return;
        if (setFlags(p, DULCIN_OVERRIDE)) p.sendMessage("You unlock the Dulcin armour override.");
    }

    // ================================================================= items
    @Override public boolean handlesItem(Player p, int id, String option) {
        if ("Rub".equalsIgnoreCase(option) && (id == LAMP_COMBAT || id == LAMP_PRAYER || id == LAMP_ANCIENT || id == LAMP_ANCIENT_PRAYER))
            return true;
        if ("Read".equalsIgnoreCase(option) && (id == GRIMOIRE_ITEM || id == JOURNAL || id == JOURNAL_B || id == LETTER_ITEM || id == HANDWRITTEN))
            return true;
        if (("Gaze into".equalsIgnoreCase(option) || "Teleport".equalsIgnoreCase(option)) && id == SKULL) return true;
        if ("Destroy".equalsIgnoreCase(option)) for (int a : ARMOUR) if (a == id) return true;
        return false;
    }
    @Override public void useInventory(Player p, int slot, int id, String option) {
        if (!handlesItem(p, id, option) || !Native950QuestReach.ready(p)) return;
        verifyCacheBindings();
        if ("Rub".equalsIgnoreCase(option)) { Native950QDeathOfChivalryLamps.rub(this, p, slot, id); return; }
        if ("Read".equalsIgnoreCase(option) && id == GRIMOIRE_ITEM) { Native950QDeathOfChivalryRitual.readGrimoire(this, p, slot); return; }
        if ("Read".equalsIgnoreCase(option)) { p.sendMessage("You read the document."); return; }
        if (id == SKULL && ("Gaze into".equalsIgnoreCase(option) || "Teleport".equalsIgnoreCase(option))) {
            if (valid(p) && stage(p) >= COMPLETE) p.setNextWorldTile(new WorldTile(RITUAL_ROOM));
            else p.sendMessage("Nothing interesting happens.");
        }
    }

    // ================================================================= ticks
    @Override public void playerTick(Player p) {
        if (p == null || !p.isNative950() || !valid(p)) return;
        Native950QDeathOfChivalryCrypt.tick(this, p);
        Native950QDeathOfChivalryFortress.tickFollower(this, p);
    }
    @Override public void onLogin(Player p) {
        int s = stage(p);
        if (s >= STARTED && s < COMPLETE) refreshGuide(p);
    }
    @Override public void onPlayerDeath(Player p) { Native950QDeathOfChivalryCrypt.clear(this, p); }
    @Override public void onLogout(Player p) {
        Native950QDeathOfChivalryCrypt.clear(this, p);
        Native950QuestGuide.clearIfOwned(p, KEY);
    }

    @Override protected Native950QuestGuide.Target guideTarget(Player p) {
        int s = stage(p), f = questFlags(p);
        switch (s) {
            case STARTED:
                return Native950QuestGuide.Target.npc(SARA_TILE, "Speak with Saradomin at the monastery.", SARADOMIN);
            case MET_SARA:
                return Native950QuestGuide.Target.object(ARMOUR_TILE, ARMOUR_SUIT, "Pick up and equip all five Black Knight captain's armour pieces.");
            case DISGUISED:
                return Native950QuestGuide.Target.npc(SARA_TILE, "Ask Saradomin to teleport you to the Black Knights' Fortress.", SARADOMIN);
            case FORTRESS:
                return Native950QuestGuide.Target.npc(YORK_TILE, "Speak to Lieutenant York inside the fortress.", YORK);
            case YORK_DONE:
                return Native950QuestGuide.Target.object(STAIR_NW_TILE, STAIRS_NW_UP, "Climb the north-west staircase.");
            case STAIR1_DONE:
                return Native950QuestGuide.Target.npc(MARIUS_TILE, "Speak to Hierophant Marius on this floor.", MARIUS);
            case MARIUS_DONE:
                return Native950QuestGuide.Target.object(STAIR_SE_TILE, STAIRS_SE_UP, "Climb the south-east staircase.");
            case STAIR2_DONE:
                return Native950QuestGuide.Target.npc(GRAVES_TILE, "Speak to Lieutenant Graves upstairs.", GRAVES);
            case GRAVES_DONE:
                if ((f & LETTER) == 0)
                    return Native950QuestGuide.Target.object(DESK_TILE, DESK, "Search Dulcin's desk for the letter.");
                if ((f & CANDLES) == 0)
                    return Native950QuestGuide.Target.object(CANDLE_BOX_TILE, CANDLE_BOX, "Take red candles from the candle box.");
                if ((f & CHALK) == 0)
                    return Native950QuestGuide.Target.object(SHELF_TILE, SHELF, "Take chalk from the shelf.");
                if ((f & GRIMOIRE_READ) == 0)
                    return Native950QuestGuide.Target.object(GRIMOIRE_TILE, GRIMOIRE_OBJ, "Read the grimoire on the lectern.");
                return Native950QuestGuide.Target.object(RITUAL_STAIR, STAIRS_RITUAL_UP, "Climb to the ritual room upstairs.");
            case RITUAL_PREP:
                return Native950QuestGuide.Target.object(CIRCLE_TILE, CIRCLE_MULTI, "Repair the circle, place and light the candles, then use chalk.");
            case RITUAL_SET:
                return Native950QuestGuide.Target.object(CIRCLE_TILE, CIRCLE_MULTI, "Chant over the NW, NE, then SE candles.");
            case CHANTED:
                return Native950QuestGuide.Target.object(PORTAL_TILE, PORTAL_ENTER, "Remove the disguise and enter the portal.");
            case CRYPT:
                return Native950QuestGuide.Target.tile(CRYPT_LAND, "Defeat the three Black Knights in the crypt.");
            case KNIGHTS_DEAD:
                if ((f & KEY_FLAG) == 0)
                    return Native950QuestGuide.Target.tile(DAWN_FIGHT, "Search the knights' bodies for the cage key.");
                return Native950QuestGuide.Target.object(CAGE_TILE, CAGE, "Unlock Dawn's cage with the key.");
            case DAWN_FREE:
                if ((f & SUPPLY_DONE) == 0)
                    return Native950QuestGuide.Target.object(SUPPLY_TILE, SUPPLY, "Search the supply crate.");
                return Native950QuestGuide.Target.object(FERN_GATE, PORTCULLIS_FERN, "Face Fern beyond the portcullis.");
            case FERN_DEAD:
                return Native950QuestGuide.Target.object(WARD_TILE, BLOOD_WARD, "Solve the tile puzzle and breach the blood ward.");
            case WAND_READY:
                return Native950QuestGuide.Target.npc(OWEN_FIGHT, "Defeat zombie Owen and the Black Knight zombies.", OWEN_ZOMBIE, ZOMBIE_A, ZOMBIE_B);
            case OWEN_DEAD:
                return Native950QuestGuide.Target.npc(DAWN_FIGHT, "Defeat Dawn.", DAWN_ATTACK);
            case DAWN_DEAD:
                return Native950QuestGuide.Target.npc(SARA_CRYPT, "Search Dawn's body, then speak to Saradomin in the tomb.", SARADOMIN);
            default:
                return null;
        }
    }

    void kickFromFortress(Player p) {
        setSuspicion(p, 0);
        if (valid(p) && stage(p) >= FORTRESS && stage(p) < GRAVES_DONE) set(p, DISGUISED, 0);
        p.setNextWorldTile(new WorldTile(MONASTERY));
        p.sendMessage("Your cover is blown! You are thrown out of the fortress.");
        Native950QDeathOfChivalryCrypt.clear(this, p);
    }

    boolean finish(Player p) {
        if (!at(p, DAWN_DEAD) || !flag(p, DAWN_LOOT)) return false;
        int flags = questFlags(p);
        return Native950QuestRewards.complete(p, this, DAWN_DEAD, flags, REWARD, () -> at(p, DAWN_DEAD) && flag(p, DAWN_LOOT));
    }
    boolean claim(Player p) {
        return Native950QuestRewards.claim(p, this, REWARD, () -> Native950QuestReach.ready(p));
    }
}
