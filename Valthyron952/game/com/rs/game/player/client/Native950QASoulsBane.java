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
 * A Soul's Bane (catalogue key 100, definition 36, varbit 12392: started 1, completed 13).
 * RS3 wiki Quick guide and Transcript:A Soul's Bane, read 31 Oct 2026. Free to play, 1 quest point.
 *
 * <p><b>Stages</b> of varbit 12392:
 * <pre>
 *  1 STARTED      accepted; may enter the rift
 *  2 RAGE_DONE    Room of Rage cleared (40 Attack XP); fear unlocked
 *  3 FEAR_DONE    five fear reapers slain; confusion unlocked
 *  4 CONF_DONE    five real confusion beasts slain; hopeless unlocked
 *  5 HOPE_DONE    five hopeless creatures fully slain; bridge of hope up
 *  6 TOLNA_MET    entered Tolna's chamber (father cutscene)
 *  7 HEADS_DEAD   three Tolna heads defeated
 *  8 RETURNED     Tolna sent the player to the surface
 * 13 COMPLETE     spoke to Tolna on the surface; lamps + 500 coins
 * </pre>
 *
 * <p>Side varbits on varps 2511/2512 drive multilocs (weapon rack, rage fires, black hole, confusing doors).
 * Incomplete-room progress (rage meter, fear/confusion/hopeless counts) is temporary and resets on leave/logout,
 * matching the wiki.
 *
 * <p><b>Approximations.</b> Cutscene cameras are force-talk + messages. The rage meter is five matching kills
 * (then a clear-all). Confusion fake beasts vanish after eight zero-damage hits. Hopeless eating-heal (75% LP)
 * is not hooked. Post-quest training uses the same instanced map with training NPC ids 3661-3667. Anger
 * cosmetic overrides are not unlocked in the overrides UI (weapons still function in the quest). Tolna fire
 * immunity is not applied (all magic damages the heads).
 */
final class Native950QASoulsBane extends Native950QuestBase {
    static final int KEY = 100, DEFINITION = 36, QUEST_VARBIT = 12392, BASE_VARP = 2511;

    static final int STARTED = 1, RAGE_DONE = 2, FEAR_DONE = 3, CONF_DONE = 4, HOPE_DONE = 5,
            TOLNA_MET = 6, HEADS_DEAD = 7, RETURNED = 8, COMPLETE = 13;
    static final int[] STAGES = {STARTED, RAGE_DONE, FEAR_DONE, CONF_DONE, HOPE_DONE, TOLNA_MET, HEADS_DEAD, RETURNED, COMPLETE};

    // ---- side varbits ----------------------------------------------------------------------------------------
    static final int VB_RAGE_METER = 12393, VB_FEAR = 12394;
    static final int VB_DOOR0 = 12395, VB_DOOR1 = 12396, VB_DOOR2 = 12397, VB_DOOR3 = 12398, VB_DOOR4 = 12399;
    static final int VB_FIRE = 12409, VB_RACK = 12410, VB_BLACK = 12411, VB_EXIT_DOOR = 12412, VB_RIFT = 12413;
    static final int[] VB_DOORS = {VB_DOOR0, VB_DOOR1, VB_DOOR2, VB_DOOR3, VB_DOOR4};

    // ---- NPCs ------------------------------------------------------------------------------------------------
    static final int LAUNA = 3639, LAUNA_B = 3640, BRANA = 3641;
    static final int TOLNA_TALK = 3643, TOLNA_CUT = 3644;
    static final int ANGRY_BEAR = 3645, ANGRY_UNICORN = 3646, ANGRY_RAT = 3647, ANGRY_GOBLIN = 3648;
    static final int FEAR_REAPER = 3649;
    static final int CONF0 = 3650, CONF1 = 3651, CONF2 = 3652, CONF3 = 3653, CONF4 = 3654;
    static final int HOPE0 = 3655, HOPE1 = 3656, HOPE2 = 3657;
    static final int TOLNA_HEAD_A = 3658, TOLNA_HEAD_B = 3659, TOLNA_HEAD_C = 3660;
    static final int TRAIN_UNICORN = 3661, TRAIN_RAT = 3662, TRAIN_GOBLIN = 3663, TRAIN_BEAR = 3664;
    static final int TRAIN_FEAR = 3665, TRAIN_CONF = 3666, TRAIN_HOPE = 3667;
    static final int TOLNA_SURFACE = 5462;

    static final int[] ANGRY_NPCS = {ANGRY_BEAR, ANGRY_UNICORN, ANGRY_RAT, ANGRY_GOBLIN};
    static final int[] CONF = {CONF0, CONF1, CONF2, CONF3, CONF4};
    static final int[] HEADS = {TOLNA_HEAD_A, TOLNA_HEAD_B, TOLNA_HEAD_C};
    static final int[] HOPE_FORMS = {HOPE0, HOPE1, HOPE2};

    // ---- objects ---------------------------------------------------------------------------------------------
    static final int EXIT_RAGE_SURFACE = 13878, EXIT_RAGE_EAST = 13882, FIRE_MULTI = 13880, FIRE = 13881;
    static final int DARK0 = 13891, DARK1 = 13892, DARK2 = 13893, DARK3 = 13894, DARK4 = 13895, DARK5 = 13896;
    static final int BLACK_MULTI = 13898, BLACK_A = 13899, BLACK_B = 13900;
    static final int EXIT_FEAR_SURFACE = 13901, EXIT_FEAR_SOUTH = 13904;
    static final int DOOR_MULTI0 = 13907, DOOR_MULTI1 = 13908, DOOR_MULTI2 = 13909, DOOR_MULTI3 = 13910, DOOR_MULTI4 = 13911;
    static final int DOOR_EXIT_MULTI = 13912;
    static final int DOOR0 = 13913, DOOR1 = 13915, DOOR2 = 13917, DOOR3 = 13919, DOOR4 = 13921;
    static final int DOOR_EXIT_A = 13923, DOOR_EXIT_B = 13924;
    static final int EXIT_HOPE_SURFACE = 13932, EXIT_HOPE_TOLNA = 13933;
    static final int RIFT_A = 13967, RIFT_B = 13969, RIFT_C = 13971, RIFT_D = 13973, RIFT_E = 13974;
    static final int RIFT_F = 13975, RIFT_G = 13976, RIFT_H = 13978, RIFT_MULTI = 13968;
    static final int RACK_MULTI = 13993, RACK0 = 13994, RACK1 = 13995, RACK2 = 13996, RACK3 = 13997, RACK4 = 13998;
    static final int ROPE_UP = 13999;

    static final int[] DARK_HOLES = {DARK0, DARK1, DARK2, DARK3, DARK4, DARK5};
    static final int[] RIFTS = {RIFT_A, RIFT_B, RIFT_C, RIFT_D, RIFT_E, RIFT_F, RIFT_G, RIFT_H, RIFT_MULTI};
    static final int[] DOOR_MULTIS = {DOOR_MULTI0, DOOR_MULTI1, DOOR_MULTI2, DOOR_MULTI3, DOOR_MULTI4, DOOR_EXIT_MULTI};
    static final int[] DOOR_FORMS = {DOOR0, DOOR1, DOOR2, DOOR3, DOOR4, DOOR_EXIT_A, DOOR_EXIT_B};
    static final int[] RACK_FORMS = {RACK_MULTI, RACK0, RACK1, RACK2, RACK3, RACK4};

    // ---- items -----------------------------------------------------------------------------------------------
    static final int SWORD = 7806, BATTLEAXE = 7807, MAUL = 7808, SPEAR = 7809;
    static final int[] ANGER_WEAPONS = {SWORD, BATTLEAXE, MAUL, SPEAR};
    static final int LAMP_DEF = 41372, LAMP_CON = 41373, COINS = 995;

    // ---- tiles -----------------------------------------------------------------------------------------------
    static final WorldTile LAUNA_TILE = t(3309, 3453, 0), SURFACE = t(3308, 3454, 0);
    static final WorldTile RAGE_LAND = t(3016, 5238, 0), FEAR_LAND = t(3050, 5235, 0);
    static final WorldTile CONF_LAND = t(3056, 5200, 0), HOPE_LAND = t(3035, 5195, 0), TOLNA_LAND = t(3021, 5182, 0);
    static final WorldTile RACK_TILE = t(3012, 5243, 0), BRANA_TILE = t(3021, 5184, 0);
    static final WorldTile[] DARK_TILES = {
            t(3065, 5245, 0), t(3068, 5227, 0), t(3063, 5219, 0),
            t(3052, 5219, 0), t(3046, 5229, 0), t(3046, 5239, 0)
    };
    static final WorldTile[] ANGRY_TILES = {
            t(3018, 5235, 0), t(3022, 5230, 0), t(3026, 5236, 0), t(3020, 5242, 0),
            t(3028, 5224, 0), t(3014, 5228, 0), t(3032, 5232, 0), t(3024, 5240, 0)
    };
    static final WorldTile[] CONF_TILES = {
            t(3053, 5202, 0), t(3057, 5197, 0), t(3060, 5201, 0), t(3055, 5196, 0), t(3058, 5204, 0)
    };
    static final WorldTile[] HOPE_TILES = {
            t(3025, 5195, 0), t(3028, 5193, 0), t(3026, 5198, 0), t(3030, 5196, 0), t(3024, 5191, 0)
    };
    static final WorldTile[] HEAD_TILES = {t(3019, 5178, 0), t(3023, 5178, 0), t(3021, 5175, 0)};

    static final int ANGRY_LP = 1250, REAPER_LP = 1000, CONF_LP = 1200, HOPE_LP = 1100, HEAD_LP = 1500;
    static final int RAGE_NEED = 5, FEAR_NEED = 5, CONF_NEED = 5, HOPE_NEED = 5, HOPE_FORMS_NEED = 3;
    static final int FAKE_HITS = 8, RAGE_ATTACK_XP = 40;

    static final String ATTR_RAGE = "sbane-rage", ATTR_FEAR = "sbane-fear", ATTR_FEAR_HOLE = "sbane-fear-hole";
    static final String ATTR_CONF = "sbane-conf", ATTR_CONF_REAL = "sbane-conf-real", ATTR_CONF_HITS = "sbane-conf-hits";
    static final String ATTR_HOPE = "sbane-hope", ATTR_HEADS = "sbane-heads", ATTR_TRAIN = "sbane-train";
    static final String ATTR_WEAPON = "sbane-weapon";

    static final Native950QuestRewards.Reward REWARD = Native950QuestRewards.Reward.of(
            new Item(LAMP_DEF, 1), new Item(LAMP_CON, 1), new Item(COINS, 500));

    private static final List<Native950QuestSpawns.Spawn> SPAWNS;
    static {
        List<Native950QuestSpawns.Spawn> rows = new ArrayList<Native950QuestSpawns.Spawn>();
        rows.add(Native950QuestSpawns.at(LAUNA, LAUNA_TILE.getX(), LAUNA_TILE.getY(), 0)
                .shownTo((v, n) -> module() != null && module().launaShown(v)));
        rows.add(Native950QuestSpawns.at(TOLNA_SURFACE, SURFACE.getX(), SURFACE.getY(), 0)
                .shownTo((v, n) -> module() != null && module().tolnaSurfaceShown(v)));
        SPAWNS = Collections.unmodifiableList(rows);
    }

    final Native950QASoulsBaneTalk talk = new Native950QASoulsBaneTalk(this);
    final Native950QASoulsBaneRift rift = new Native950QASoulsBaneRift(this);

    Native950QASoulsBane() { super(KEY, DEFINITION, "A Soul's Bane"); }

    static Native950QASoulsBane module() {
        Object m = Native950QuestRegistry.implementation(KEY);
        return m instanceof Native950QASoulsBane ? (Native950QASoulsBane) m : null;
    }
    static WorldTile t(int x, int y, int z) { return new WorldTile(x, y, z); }

    static boolean isStage(int s) { for (int v : STAGES) if (v == s) return true; return false; }
    boolean launaShown(Player p) { return valid(p) && stage(p) < RETURNED; }
    boolean tolnaSurfaceShown(Player p) { return valid(p) && stage(p) >= RETURNED; }

    static int angerForNpc(int npcId) {
        if (npcId == ANGRY_UNICORN) return SWORD;
        if (npcId == ANGRY_BEAR) return SPEAR;
        if (npcId == ANGRY_RAT) return MAUL;
        if (npcId == ANGRY_GOBLIN) return BATTLEAXE;
        return -1;
    }
    static boolean isAngerWeapon(int id) {
        for (int w : ANGER_WEAPONS) if (w == id) return true;
        return false;
    }
    static int wieldedAnger(Player p) {
        Item w = p.getEquipment().getItem(Equipment.SLOT_WEAPON);
        if (w == null) return -1;
        return isAngerWeapon(w.getId()) ? w.getId() : -1;
    }
    static void stripAnger(Player p) {
        for (int id : ANGER_WEAPONS) {
            p.getInventory().deleteItem(id, Integer.MAX_VALUE);
            Item worn = p.getEquipment().getItem(Equipment.SLOT_WEAPON);
            if (worn != null && worn.getId() == id) {
                p.getEquipment().getItems().set(Equipment.SLOT_WEAPON, null);
                p.getEquipment().refresh(Equipment.SLOT_WEAPON);
                p.getAppearence().generateAppearenceData();
            }
        }
        p.getTemporaryAttributtes().remove(ATTR_WEAPON);
    }

    // ================================================================= state
    @Override protected boolean legal(int stage, int flags) {
        if (flags != 0 && stage < COMPLETE) return false;
        if (stage == 0) return flags == 0;
        if (stage == COMPLETE) return flags == 0 || flags == Native950QuestRewards.DELIVERED
                || (flags & ~Native950QuestRewards.DELIVERED) == 0;
        return isStage(stage) && flags == 0;
    }

    @Override protected void extraVars(Player p) {
        if (!valid(p)) {
            writeBit(p, VB_RAGE_METER, 0); writeBit(p, VB_FEAR, 0);
            for (int vb : VB_DOORS) writeBit(p, vb, 0);
            writeBit(p, VB_FIRE, 0); writeBit(p, VB_RACK, 0); writeBit(p, VB_BLACK, 0);
            writeBit(p, VB_EXIT_DOOR, 0); writeBit(p, VB_RIFT, 0);
            return;
        }
        int s = stage(p);
        int rageTemp = temp(p, ATTR_RAGE);
        writeBit(p, VB_RAGE_METER, s >= RAGE_DONE ? 15 : Math.min(15, rageTemp * 3));
        writeBit(p, VB_FEAR, s >= FEAR_DONE ? FEAR_NEED : Math.min(FEAR_NEED, temp(p, ATTR_FEAR)));
        int conf = s >= CONF_DONE ? CONF_NEED : Math.min(CONF_NEED, temp(p, ATTR_CONF));
        for (int i = 0; i < VB_DOORS.length; i++) writeBit(p, VB_DOORS[i], i < conf ? 1 : 0);
        writeBit(p, VB_FIRE, s >= RAGE_DONE ? 1 : 0);
        int weapon = temp(p, ATTR_WEAPON);
        int rack = 0;
        if (weapon == SWORD) rack = 1; else if (weapon == SPEAR) rack = 2; else if (weapon == MAUL) rack = 3;
        else if (weapon == BATTLEAXE) rack = 4;
        writeBit(p, VB_RACK, rack);
        writeBit(p, VB_BLACK, s >= FEAR_DONE ? 1 : 0);
        writeBit(p, VB_EXIT_DOOR, s >= CONF_DONE ? 1 : 0);
        writeBit(p, VB_RIFT, s >= STARTED ? 1 : 0);
    }

    static int temp(Player p, String key) {
        Object v = p.getTemporaryAttributtes().get(key);
        return v instanceof Integer ? (Integer) v : 0;
    }
    static void tempSet(Player p, String key, int value) { p.getTemporaryAttributtes().put(key, value); }
    static void clearRoomProgress(Player p) {
        p.getTemporaryAttributtes().remove(ATTR_RAGE);
        p.getTemporaryAttributtes().remove(ATTR_FEAR);
        p.getTemporaryAttributtes().remove(ATTR_FEAR_HOLE);
        p.getTemporaryAttributtes().remove(ATTR_CONF);
        p.getTemporaryAttributtes().remove(ATTR_CONF_REAL);
        p.getTemporaryAttributtes().remove(ATTR_CONF_HITS);
        p.getTemporaryAttributtes().remove(ATTR_HOPE);
        p.getTemporaryAttributtes().remove(ATTR_HEADS);
        p.getTemporaryAttributtes().remove(ATTR_TRAIN);
        stripAnger(p);
    }

    @Override protected List<String> journal(Player p, int stage, int flags) {
        Native950QuestCatalog.Quest q = Native950QuestCatalog.get(KEY);
        if (stage == 0) return Arrays.asList(q.text(7814));
        if (stage >= COMPLETE) return Native950QuestRewards.owed(p, this)
                ? Arrays.asList("<col=ffcc66>QUEST COMPLETE!</col>", owedLine(p))
                : Collections.singletonList("<col=ffcc66>QUEST COMPLETE!</col>");
        List<String> lines = new ArrayList<String>();
        switch (stage) {
            case STARTED:
                lines.add("Launa asked me to search the rift for her husband and son Tolna.");
                lines.add("I should climb down into the rift beside her.");
                break;
            case RAGE_DONE:
                lines.add("I overcame Tolna's anger. An exit to the east leads deeper into the rift.");
                break;
            case FEAR_DONE:
                lines.add("I overcame Tolna's fear. A black hole now leads onward.");
                break;
            case CONF_DONE:
                lines.add("I overcame Tolna's confusion. One confusing door remains as an exit.");
                break;
            case HOPE_DONE:
                lines.add("I restored Tolna's hope. The bridge of hope leads to him.");
                break;
            case TOLNA_MET:
                lines.add("Tolna has become a three-headed monster. I must defeat all three heads.");
                break;
            case HEADS_DEAD:
                lines.add("I should speak to Tolna now that he is himself again.");
                break;
            case RETURNED:
                lines.add("Tolna is waiting by the rift on the surface. I should speak to him.");
                break;
            default: break;
        }
        return lines;
    }
    @Override protected String owedLine(Player p) { return "Make room in your backpack, then collect your reward from Tolna."; }
    @Override public int[] completedState() { return new int[]{COMPLETE, Native950QuestRewards.DELIVERED}; }
    @Override public WorldTile devTile() { return new WorldTile(LAUNA_TILE); }
    @Override public List<Native950QuestSpawns.Spawn> spawns() { return SPAWNS; }

    boolean advance(Player p, int from, int to) {
        if (!at(p, from)) return false;
        if (!legalRow(to, 0)) return false;
        set(p, to, 0);
        return true;
    }

    // ================================================================= verify
    @Override protected void verifyMore(Native950QuestCatalog.Quest q) {
        if (!varbit() || variable() != QUEST_VARBIT || started() != STARTED || completed() != COMPLETE)
            throw new IllegalStateException("A Soul's Bane state var changed");
        if (q.members || q.points != 1 || !q.skills.isEmpty() || !q.prerequisites.isEmpty())
            throw new IllegalStateException("A Soul's Bane requirements changed");
        VarBitDefinitions bit = VarBitDefinitions.getClientVarpBitDefinitions(QUEST_VARBIT);
        if (bit.baseVar != BASE_VARP || bit.startBit != 0 || bit.endBit != 4)
            throw new IllegalStateException("Varbit 12392 layout changed");
        npc(LAUNA, "Launa", "Talk to"); npc(BRANA, "Brana", "Talk to");
        npc(TOLNA_TALK, "Tolna", "Talk to"); npc(TOLNA_SURFACE, "Tolna", "Talk to");
        npc(ANGRY_BEAR, "Angry bear", "Attack"); npc(ANGRY_UNICORN, "Angry unicorn", "Attack");
        npc(ANGRY_RAT, "Angry giant rat", "Attack"); npc(ANGRY_GOBLIN, "Angry goblin", "Attack");
        npc(FEAR_REAPER, "Fear reaper", "Attack"); npc(CONF0, "Confusion beast", "Attack");
        npc(HOPE0, "Hopeless creature", "Attack"); npc(TOLNA_HEAD_A, "Tolna", "Attack");
        pinItem(SWORD, "Anger sword"); pinItem(BATTLEAXE, "Anger battleaxe");
        pinItem(MAUL, "Anger maul"); pinItem(SPEAR, "Anger spear");
        pinItem(LAMP_DEF, "Defence XP lamp"); pinItem(LAMP_CON, "Constitution XP lamp");
        ItemDefinitions def = ItemDefinitions.getItemDefinitions(LAMP_DEF);
        if (def.getCSOpcode(58) != 5000) throw new IllegalStateException("Defence lamp XP param changed");
        pinObject(RACK_MULTI, null, "Take-from");
        pinObject(DARK0, "Dark hole", "Look-inside");
        pinObject(EXIT_RAGE_EAST, "Exit", "Enter");
        pinObject(BLACK_MULTI, null, "Enter");
        pinObject(RIFT_A, "Rift", "Enter");
    }
    private static void npc(int id, String name, String opt) {
        NPCDefinitions d = NPCDefinitions.getNPCDefinitions(id);
        if (!name.equals(d.getName())) throw new IllegalStateException("NPC " + id + " name: " + d.getName());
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
        if (name != null && !name.equals(d.name)) throw new IllegalStateException("Object " + id + " name: " + d.name);
        boolean found = false;
        if (d.options != null) for (String o : d.options) if (opt.equals(o)) found = true;
        if (!found) throw new IllegalStateException("Object " + id + " missing " + opt);
    }

    // ================================================================= ids
    @Override public int[] npcIds() {
        return new int[]{LAUNA, LAUNA_B, BRANA, TOLNA_TALK, TOLNA_CUT,
                ANGRY_BEAR, ANGRY_UNICORN, ANGRY_RAT, ANGRY_GOBLIN, FEAR_REAPER,
                CONF0, CONF1, CONF2, CONF3, CONF4, HOPE0, HOPE1, HOPE2,
                TOLNA_HEAD_A, TOLNA_HEAD_B, TOLNA_HEAD_C,
                TRAIN_UNICORN, TRAIN_RAT, TRAIN_GOBLIN, TRAIN_BEAR, TRAIN_FEAR, TRAIN_CONF, TRAIN_HOPE,
                TOLNA_SURFACE};
    }
    @Override public int[] objectIds() {
        return new int[]{EXIT_RAGE_SURFACE, EXIT_RAGE_EAST, FIRE_MULTI, FIRE,
                DARK0, DARK1, DARK2, DARK3, DARK4, DARK5,
                BLACK_MULTI, BLACK_A, BLACK_B, EXIT_FEAR_SURFACE, EXIT_FEAR_SOUTH,
                DOOR_MULTI0, DOOR_MULTI1, DOOR_MULTI2, DOOR_MULTI3, DOOR_MULTI4, DOOR_EXIT_MULTI,
                DOOR0, DOOR1, DOOR2, DOOR3, DOOR4, DOOR_EXIT_A, DOOR_EXIT_B,
                EXIT_HOPE_SURFACE, EXIT_HOPE_TOLNA,
                RIFT_A, RIFT_B, RIFT_C, RIFT_D, RIFT_E, RIFT_F, RIFT_G, RIFT_H, RIFT_MULTI,
                RACK_MULTI, RACK0, RACK1, RACK2, RACK3, RACK4, ROPE_UP};
    }
    @Override public int[] itemIds() {
        return new int[]{SWORD, BATTLEAXE, MAUL, SPEAR, LAMP_DEF, LAMP_CON};
    }

    // ================================================================= hooks
    @Override public boolean handlesNpc(Player p, NPC n, int option) {
        if (!valid(p) || n == null) return false;
        int id = n.getId();
        if (id == LAUNA || id == LAUNA_B || id == TOLNA_SURFACE || id == TOLNA_TALK || id == BRANA) return option == 1;
        return false;
    }
    @Override public void interactNpc(Player p, NPC n, int option) {
        if (n.getId() == LAUNA || n.getId() == LAUNA_B) talk.launa(p, n);
        else if (n.getId() == TOLNA_SURFACE || n.getId() == TOLNA_TALK) talk.tolna(p, n);
        else if (n.getId() == BRANA) talk.brana(p, n);
    }

    @Override public boolean acceptsObject(Player p, WorldObject o, int option) {
        if (!valid(p) || o == null || option != 1) return false;
        int id = o.getId();
        for (int r : RIFTS) if (id == r) return stage(p) >= STARTED;
        if (id == RACK_MULTI || isRackForm(id)) return rift.inside(p) && stage(p) >= STARTED && stage(p) < RAGE_DONE;
        for (int d : DARK_HOLES) if (id == d) return rift.inside(p);
        if (id == BLACK_MULTI || id == BLACK_A || id == BLACK_B) return rift.inside(p);
        if (id == EXIT_RAGE_EAST || id == EXIT_RAGE_SURFACE || id == EXIT_FEAR_SURFACE || id == EXIT_FEAR_SOUTH
                || id == EXIT_HOPE_SURFACE || id == EXIT_HOPE_TOLNA || id == ROPE_UP) return rift.inside(p);
        for (int d : DOOR_MULTIS) if (id == d) return rift.inside(p);
        for (int d : DOOR_FORMS) if (id == d) return rift.inside(p);
        return false;
    }
    @Override public boolean matches(WorldObject o, int clickedId, Player p) {
        if (o == null) return false;
        int base = o.getId();
        if (base == RACK_MULTI || isRackForm(base)) return isRackForm(clickedId) || clickedId == RACK_MULTI;
        if (base == BLACK_MULTI || base == BLACK_A || base == BLACK_B)
            return clickedId == BLACK_MULTI || clickedId == BLACK_A || clickedId == BLACK_B;
        if (base == FIRE_MULTI || base == FIRE) return clickedId == FIRE_MULTI || clickedId == FIRE;
        for (int i = 0; i < DOOR_MULTIS.length; i++) {
            if (base == DOOR_MULTIS[i] || contains(DOOR_FORMS, base))
                return contains(DOOR_MULTIS, clickedId) || contains(DOOR_FORMS, clickedId);
        }
        for (int r : RIFTS) if (base == r) return contains(RIFTS, clickedId);
        return base == clickedId;
    }
    static boolean isRackForm(int id) { return contains(RACK_FORMS, id); }
    static boolean contains(int[] ids, int id) { for (int v : ids) if (v == id) return true; return false; }

    @Override public void useObject(Player p, WorldObject o, int option) {
        int id = o.getId();
        for (int r : RIFTS) if (id == r) { rift.enterFromSurface(p); return; }
        if (id == RACK_MULTI || isRackForm(id)) { rift.takeWeapon(p); return; }
        for (int i = 0; i < DARK_HOLES.length; i++) if (id == DARK_HOLES[i]) { rift.lookHole(p, i); return; }
        if (id == BLACK_MULTI || id == BLACK_A || id == BLACK_B) { rift.enterBlackHole(p); return; }
        if (id == EXIT_RAGE_EAST) { rift.fromRageToFear(p); return; }
        if (id == EXIT_HOPE_TOLNA) { rift.fromHopeToTolna(p); return; }
        if (id == EXIT_RAGE_SURFACE || id == EXIT_FEAR_SURFACE || id == EXIT_FEAR_SOUTH
                || id == EXIT_HOPE_SURFACE || id == ROPE_UP) { rift.leaveToSurface(p, true); return; }
        for (int d : DOOR_MULTIS) if (id == d) { rift.enterConfusionDoor(p, id); return; }
        for (int d : DOOR_FORMS) if (id == d) { rift.enterConfusionDoor(p, id); return; }
    }

    @Override public boolean handlesItem(Player p, int id, String option) {
        if (!valid(p)) return false;
        if (isAngerWeapon(id) && ("Drop".equalsIgnoreCase(option) || "drop".equals(option) || "Destroy".equalsIgnoreCase(option)))
            return true;
        if ((id == LAMP_DEF || id == LAMP_CON) && "Rub".equalsIgnoreCase(option)) return stage(p) >= COMPLETE;
        return false;
    }
    @Override public void useInventory(Player p, int slot, int id, String option) {
        if (isAngerWeapon(id)) {
            p.getInventory().deleteItem(id, 1);
            tempSet(p, ATTR_WEAPON, 0);
            String name = id == SWORD ? "sword" : id == SPEAR ? "spear" : id == MAUL ? "maul" : "axe";
            p.sendMessage("The " + name + " returned to the wall as you dropped it!");
            publish(p);
            return;
        }
        if (id == LAMP_DEF) Native950QuestLamps.rub(p, slot, id, Skills.DEFENCE);
        else if (id == LAMP_CON) Native950QuestLamps.rub(p, slot, id, Skills.HITPOINTS);
    }

    @Override public int damage(Player p, NPC n, int requested, Hit.HitLook look) {
        if (!valid(p) || n == null || !rift.inside(p)) return requested;
        return rift.damage(p, n, requested, look);
    }
    @Override public void onNpcDeath(Player killer, NPC n) {
        if (killer == null || n == null || !valid(killer)) return;
        rift.onNpcDeath(killer, n);
    }
    @Override public String attackRefusal(Player p, NPC n) {
        if (!valid(p) || n == null || !rift.inside(p)) return null;
        return rift.attackRefusal(p, n);
    }

    @Override public void onLogout(Player p) {
        if (rift.inside(p)) rift.leaveToSurface(p, false);
        else clearRoomProgress(p);
        Native950QuestGuide.clearIfOwned(p, KEY);
    }
    @Override public void onPlayerDeath(Player p) {
        clearRoomProgress(p);
    }
    @Override public void onLogin(Player p) {
        if (!valid(p)) return;
        clearRoomProgress(p);
        if (rift.inside(p)) rift.leaveToSurface(p, false);
        int s = stage(p);
        if (s >= STARTED && s < COMPLETE) refreshGuide(p);
    }

    @Override protected Native950QuestGuide.Target guideTarget(Player p) {
        int s = stage(p);
        if (s == RETURNED)
            return Native950QuestGuide.Target.npc(SURFACE, "Talk to Tolna by the rift.", TOLNA_SURFACE);
        if (!rift.inside(p)) {
            if (s == STARTED)
                return Native950QuestGuide.Target.object(LAUNA_TILE, RIFT_A, "Enter the rift beside Launa.");
            return null;
        }
        switch (s) {
            case STARTED:
                if (wieldedAnger(p) < 0)
                    return Native950QuestGuide.Target.object(RACK_TILE, RACK_MULTI, "Take an anger weapon from the rack.");
                return Native950QuestGuide.Target.tile(RAGE_LAND, "Clear the Room of Rage with matching anger weapons.");
            case RAGE_DONE:
                if (p.withinDistance(RAGE_LAND, 20))
                    return Native950QuestGuide.Target.object(RAGE_LAND, EXIT_RAGE_EAST, "Leave the Room of Rage to the east.");
                return Native950QuestGuide.Target.tile(FEAR_LAND, "Slay five fear reapers in the next cavern.");
            case FEAR_DONE:
                return Native950QuestGuide.Target.object(FEAR_LAND, BLACK_MULTI, "Enter the black hole to the Room of Confusion.");
            case CONF_DONE:
                return Native950QuestGuide.Target.object(CONF_LAND, DOOR_MULTI0, "Pass through the confusing door.");
            case HOPE_DONE:
                return Native950QuestGuide.Target.object(HOPE_LAND, EXIT_HOPE_TOLNA, "Cross the bridge of hope to Tolna.");
            case TOLNA_MET:
                return Native950QuestGuide.Target.npc(TOLNA_LAND, "Defeat Tolna's three heads.", TOLNA_HEAD_A, TOLNA_HEAD_B, TOLNA_HEAD_C);
            case HEADS_DEAD:
                return Native950QuestGuide.Target.npc(BRANA_TILE, "Speak to Tolna now that he is himself again.", TOLNA_CUT);
            default:
                return null;
        }
    }
}
