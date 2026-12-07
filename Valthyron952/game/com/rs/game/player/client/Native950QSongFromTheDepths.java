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
import com.rs.game.player.Player;
import com.rs.game.player.Skills;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/**
 * Song from the Depths (catalogue key 192, definition 352, varbit 12689: started 5, completed 75).
 * RS3 wiki Quick guide and article, read 31 Oct 2026. Free to play, 1 quest point.
 *
 * <p><b>Stages</b> of varbit 12689 (multiples of 5):
 * <pre>
 *  5 STARTED    accepted; restless sleep potion
 * 10 DREAMING   drank potion; follow souls to the cave
 * 15 CAVE       entered Dreamer's cave; speak to the Raptor
 * 20 MAZE       maze doors N->W->S->E->exit
 * 25 SYMBOLS    illuminated symbols (2 then 3)
 * 30 TREE       sapling / plant-pot puzzle
 * 35 BELLY      jumped the chasm; inside the dragon
 * 40 REMORA     Remora freed; gear from the Raptor
 * 45 ESCAPED    back on the surface with rewards
 * 75 COMPLETE   reported to Lucille
 * </pre>
 *
 * <p><b>Flags</b> (quest bits; {@link Native950QuestRewards#DELIVERED} is framework bit 30):
 * maze steps, symbol finds, sapling step, ancient-writing claims.
 *
 * <p><b>Approximations.</b> Dream fog / wake-on-leave is a distance check around Rimmington that returns
 * the player to Lucille for another potion. Maze doors advance in wiki order on each Enter (wrong-path
 * doors also Enter but only the next sequential step counts). Symbols are found via {@link #afterMovement}
 * on predefined corner tiles. Sapling doorways after each plant step are message + stage advance when
 * the four plantings are done. Acid deals light damage on Swim-through. Siren cyst burst is dialogue +
 * coral crossbow message (no cyst object in cache). Voice cutscenes are force-talk / messages.
 * Music unlocks and QBD damage reduction are not wired.
 */
final class Native950QSongFromTheDepths extends Native950QuestBase {
    static final int KEY = 192, DEFINITION = 352, QUEST_VARBIT = 12689, BASE_VARP = 2570;

    static final int STARTED = 5, DREAMING = 10, CAVE = 15, MAZE = 20, SYMBOLS = 25, TREE = 30,
            BELLY = 35, REMORA = 40, ESCAPED = 45, COMPLETE = 75;
    static final int[] STAGES = {STARTED, DREAMING, CAVE, MAZE, SYMBOLS, TREE, BELLY, REMORA, ESCAPED, COMPLETE};

    // ---- flags -----------------------------------------------------------------------------------------------
    static final int MAZE_SHIFT = 0, MAZE_MASK = 7; // 0..5 steps
    static final int SYM1_A = 1 << 3, SYM1_B = 1 << 4, SYM1_ALL = SYM1_A | SYM1_B;
    static final int SYM2_A = 1 << 5, SYM2_B = 1 << 6, SYM2_C = 1 << 7, SYM2_ALL = SYM2_A | SYM2_B | SYM2_C;
    static final int SAP_SHIFT = 8, SAP_MASK = 7 << SAP_SHIFT; // 0..4
    static final int WRITE_50 = 1 << 11, WRITE_80 = 1 << 12;

    // ---- NPCs ------------------------------------------------------------------------------------------------
    static final int LUCILLE = 15469, WAYLAN = 15471, RAPTOR = 15474, SIREN_NPC = 15499;
    static final int DREAM_SOUL = 15480, WAYLAN_SOUL = 15482;

    // ---- objects ---------------------------------------------------------------------------------------------
    static final int CAVE_SURFACE = 70792, CAVE_EXIT = 70793, CAVE_DREAM = 72450, CAVE_MAZE = 72322;
    static final int DOOR_MAZE_MIN = 72323, DOOR_MAZE_MAX = 72341;
    static final int DOORWAY = 72298, DOORWAY_B = 72299, DOORWAY_C = 72300, DOORWAY_D = 72301;
    static final int DOORWAY_E = 72311, DOORWAY_F = 72312, DOORWAY_G = 72403, DOORWAY_H = 72407;
    static final int DOORWAY_I = 72411, DOORWAY_J = 72415, DOORWAY_K = 72419, DOORWAY_L = 72451;
    static final int SYMBOL = 72297;
    static final int SAPLING_BURN = 72373, SAPLING_OBJ = 72386;
    static final int POT_WATER = 72378, POT_FUNGI = 72379, POT_IVY = 72380, POT_WEB = 72381;
    static final int CHASM = 72453, ACID = 72459, ACID_B = 72460, DEEP_CHASM = 75463;
    static final int WRITINGS_A = 72464, WRITINGS_B = 72467;
    static final int BOOKCASE = 72293, WAYLAN_LISTEN = 72443;

    // ---- items -----------------------------------------------------------------------------------------------
    static final int POTION = 24313;
    static final int BURNING = 24309, DEAD = 24310, BUDDING = 24311, HEALTHY = 24312;
    static final int CROSSBOW = 24303, BOLTS = 24304, NECKLACE = 24302, LAMP = 42629;

    // ---- tiles -----------------------------------------------------------------------------------------------
    static final WorldTile LUCILLE_TILE = t(2946, 3207, 0);
    static final WorldTile CAVE_ENTER_LAND = t(1048, 6165, 0);
    static final WorldTile MAZE_START = t(1055, 6174, 0);
    static final WorldTile SYMBOL_ROOM = t(1075, 6174, 0);
    static final WorldTile TREE_ROOM = t(1095, 6174, 0);
    static final WorldTile BELLY_LAND = t(1112, 6168, 0);
    static final WorldTile SIREN_TILE = t(1125, 6175, 0);
    static final WorldTile SURFACE_OUT = t(2988, 3234, 0);
    static final WorldTile RIM_CENTRE = t(2957, 3217, 0);

    /** Symbol discovery pads (room 1: two corners; room 2: three pads). */
    static final WorldTile[] SYM1_TILES = {t(1082, 6180, 0), t(1068, 6180, 0)};
    static final WorldTile[] SYM2_TILES = {t(1074, 6172, 0), t(1074, 6180, 0), t(1082, 6172, 0)};

    static final Native950QuestRewards.Reward REWARD = Native950QuestRewards.Reward.of(
            new Item(LAMP, 1), new Item(CROSSBOW, 1), new Item(BOLTS, 50), new Item(NECKLACE, 1));

    private static final List<Native950QuestSpawns.Spawn> SPAWNS;
    static {
        List<Native950QuestSpawns.Spawn> rows = new ArrayList<Native950QuestSpawns.Spawn>();
        rows.add(Native950QuestSpawns.at(LUCILLE, LUCILLE_TILE.getX(), LUCILLE_TILE.getY(), 0)
                .shownTo((v, n) -> module() != null && module().valid(v)));
        rows.add(Native950QuestSpawns.at(WAYLAN, LUCILLE_TILE.getX() + 1, LUCILLE_TILE.getY(), 0)
                .shownTo((v, n) -> module() != null && module().valid(v) && module().stage(v) < COMPLETE));
        rows.add(Native950QuestSpawns.at(RAPTOR, 1060, 6174, 0)
                .shownTo((v, n) -> module() != null && module().raptorCave(v)));
        rows.add(Native950QuestSpawns.at(RAPTOR, SIREN_TILE.getX() - 2, SIREN_TILE.getY(), 0)
                .shownTo((v, n) -> module() != null && module().raptorBelly(v)));
        rows.add(Native950QuestSpawns.at(SIREN_NPC, SIREN_TILE.getX(), SIREN_TILE.getY(), 0)
                .shownTo((v, n) -> module() != null && module().valid(v) && module().stage(v) == BELLY));
        rows.add(Native950QuestSpawns.at(DREAM_SOUL, 2960, 3220, 0)
                .shownTo((v, n) -> module() != null && module().soulsShown(v)));
        rows.add(Native950QuestSpawns.at(WAYLAN_SOUL, 2965, 3225, 0)
                .shownTo((v, n) -> module() != null && module().soulsShown(v)));
        SPAWNS = Collections.unmodifiableList(rows);
    }

    final Native950QSongFromTheDepthsTalk talk = new Native950QSongFromTheDepthsTalk(this);

    Native950QSongFromTheDepths() { super(KEY, DEFINITION, "Song from the Depths"); }

    static Native950QSongFromTheDepths module() {
        Object m = Native950QuestRegistry.implementation(KEY);
        return m instanceof Native950QSongFromTheDepths ? (Native950QSongFromTheDepths) m : null;
    }
    static WorldTile t(int x, int y, int z) { return new WorldTile(x, y, z); }
    static boolean isStage(int s) { for (int v : STAGES) if (v == s) return true; return false; }

    boolean raptorCave(Player p) {
        return valid(p) && stage(p) >= CAVE && stage(p) < MAZE;
    }
    boolean raptorBelly(Player p) {
        return valid(p) && (stage(p) == BELLY || stage(p) == REMORA);
    }
    boolean soulsShown(Player p) {
        return valid(p) && stage(p) == DREAMING;
    }

    static int mazeStep(int flags) { return flags & MAZE_MASK; }
    static int withMaze(int flags, int step) { return (flags & ~MAZE_MASK) | (step & MAZE_MASK); }
    static int sapStep(int flags) { return (flags & SAP_MASK) >>> SAP_SHIFT; }
    static int withSap(int flags, int step) { return (flags & ~SAP_MASK) | ((step & 7) << SAP_SHIFT); }

    boolean advance(Player p, int from, int to) { return advance(p, from, to, 0); }
    boolean advance(Player p, int from, int to, int add) {
        if (!at(p, from)) return false;
        int next = questFlags(p) | add;
        if (!legalRow(to, next)) return false;
        set(p, to, next);
        return true;
    }
    boolean setFlags(Player p, int next) {
        if (!valid(p)) return false;
        if (!legalRow(stage(p), next)) return false;
        set(p, stage(p), next);
        maybeAdvance(p);
        return true;
    }
    void addFlag(Player p, int bit) {
        if (!valid(p) || (questFlags(p) & bit) != 0) return;
        setFlags(p, questFlags(p) | bit);
    }
    void maybeAdvance(Player p) {
        int s = stage(p), f = questFlags(p);
        if (s == MAZE && mazeStep(f) >= 5) { set(p, SYMBOLS, f); s = SYMBOLS; }
        if (s == SYMBOLS && (f & SYM1_ALL) == SYM1_ALL && (f & SYM2_ALL) == SYM2_ALL) { set(p, TREE, f); s = TREE; }
        if (s == TREE && sapStep(f) >= 4) { set(p, BELLY, f); }
    }

    // ================================================================= state
    @Override protected boolean legal(int stage, int flags) {
        if (stage == 0) return flags == 0;
        if (!isStage(stage)) return false;
        if (mazeStep(flags) > 5 || sapStep(flags) > 4) return false;
        int allow = MAZE_MASK | SYM1_ALL | SYM2_ALL | SAP_MASK | WRITE_50 | WRITE_80;
        if ((flags & ~allow) != 0) return false;
        if (stage >= SYMBOLS && mazeStep(flags) < 5) return false;
        if (stage >= TREE && ((flags & SYM1_ALL) != SYM1_ALL || (flags & SYM2_ALL) != SYM2_ALL)) return false;
        if (stage >= BELLY && sapStep(flags) < 4) return false;
        return true;
    }

    @Override protected void extraVars(Player p) {
        if (!valid(p)) {
            writeBit(p, 12690, 0);
            return;
        }
        // Dream cave entrance multilocs around Rimmington (vb 12690)
        writeBit(p, 12690, stage(p) >= DREAMING && stage(p) < ESCAPED ? 1 : 0);
    }

    @Override protected List<String> journal(Player p, int stage, int flags) {
        Native950QuestCatalog.Quest q = Native950QuestCatalog.get(KEY);
        if (stage == 0) return Arrays.asList(q.text(7814));
        if (stage >= COMPLETE) return Native950QuestRewards.owed(p, this)
                ? Arrays.asList("<col=ffcc66>QUEST COMPLETE!</col>", owedLine(p))
                : Collections.singletonList("<col=ffcc66>QUEST COMPLETE!</col>");
        List<String> lines = new ArrayList<String>();
        switch (stage) {
            case STARTED: lines.add("Lucille gave me a restless sleep potion. I should drink it in her house."); break;
            case DREAMING: lines.add("I'm dreaming. Follow the souls north-east to the cave near the Rimmington mine."); break;
            case CAVE: lines.add("Speak to the Raptor in the Dreamer's cave, then follow him through the door."); break;
            case MAZE: lines.add("The Haunting Voice guides me: north, west, south, east, then the final door."); break;
            case SYMBOLS: lines.add("Find the illuminated symbols so the doorway opens."); break;
            case TREE: lines.add("Nurse the burning sapling through water, fungi, ivy, then cobwebs."); break;
            case BELLY: lines.add("Inside the dragon - reach Remora and free her."); break;
            case REMORA: lines.add("Talk to the Raptor, then return to Lucille in Rimmington."); break;
            case ESCAPED: lines.add("Tell Lucille what happened."); break;
            default: break;
        }
        return lines;
    }
    @Override protected String owedLine(Player p) { return "Make room in your backpack, then collect your reward from Lucille."; }
    @Override public int[] completedState() { return new int[]{COMPLETE, Native950QuestRewards.DELIVERED}; }
    @Override public WorldTile devTile() { return new WorldTile(LUCILLE_TILE); }
    @Override public List<Native950QuestSpawns.Spawn> spawns() { return SPAWNS; }

    // ================================================================= verify
    @Override protected void verifyMore(Native950QuestCatalog.Quest q) {
        if (!varbit() || variable() != QUEST_VARBIT || started() != STARTED || completed() != COMPLETE)
            throw new IllegalStateException("Song from the Depths state var changed");
        if (q.members || q.points != 1 || !q.skills.isEmpty() || !q.prerequisites.isEmpty())
            throw new IllegalStateException("Song from the Depths requirements changed");
        VarBitDefinitions bit = VarBitDefinitions.getClientVarpBitDefinitions(QUEST_VARBIT);
        if (bit.baseVar != BASE_VARP || bit.startBit != 0 || bit.endBit != 7)
            throw new IllegalStateException("Varbit 12689 layout changed");
        if (!q.text(7814).contains("Lucille")) throw new IllegalStateException("Start text changed");
        npc(LUCILLE, "Lucille", "Talk to"); npc(WAYLAN, "Waylan", "Talk to");
        npc(RAPTOR, "The Raptor", "Talk to");
        pinItem(POTION, "Restless sleep potion"); pinItem(BURNING, "Burning sapling");
        pinItem(DEAD, "Dead sapling"); pinItem(BUDDING, "Budding sapling"); pinItem(HEALTHY, "Healthy sapling");
        pinItem(CROSSBOW, "Coral crossbow"); pinItem(BOLTS, "Coral bolts");
        pinItem(NECKLACE, "Remora's necklace"); pinItem(LAMP, "Constitution XP lamp");
        ItemDefinitions lamp = ItemDefinitions.getItemDefinitions(LAMP);
        if (lamp.getCSOpcode(58) != 7000) throw new IllegalStateException("Constitution lamp XP param changed");
        if (lamp.getCSOpcode(4242, -1) != Skills.HITPOINTS) throw new IllegalStateException("Constitution lamp skill changed");
        pinObject(CAVE_SURFACE, "Cave entrance", "Enter"); pinObject(CHASM, "Chasm", "Jump");
        pinObject(POT_WATER, "Plant pot", "Plant in"); pinObject(SAPLING_BURN, "Burning sapling", "Take");
        pinObject(WRITINGS_A, "Ancient writings", "Read");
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
        if (!name.equals(d.name)) throw new IllegalStateException("Object " + id + " name: " + d.name);
        boolean found = false;
        if (d.options != null) for (String o : d.options) if (opt.equals(o)) found = true;
        if (!found) throw new IllegalStateException("Object " + id + " missing " + opt);
    }

    // ================================================================= ids
    @Override public int[] npcIds() {
        return new int[]{LUCILLE, WAYLAN, RAPTOR, SIREN_NPC, DREAM_SOUL, WAYLAN_SOUL};
    }
    @Override public int[] objectIds() {
        return new int[]{CAVE_SURFACE, CAVE_EXIT, CAVE_DREAM, CAVE_MAZE,
                DOORWAY, DOORWAY_B, DOORWAY_C, DOORWAY_D, DOORWAY_E, DOORWAY_F,
                DOORWAY_G, DOORWAY_H, DOORWAY_I, DOORWAY_J, DOORWAY_K, DOORWAY_L,
                SYMBOL, SAPLING_BURN, SAPLING_OBJ, POT_WATER, POT_FUNGI, POT_IVY, POT_WEB,
                CHASM, ACID, ACID_B, DEEP_CHASM, WRITINGS_A, WRITINGS_B, BOOKCASE, WAYLAN_LISTEN,
                72323, 72324, 72325, 72326, 72327, 72328, 72329, 72330, 72331, 72332,
                72333, 72334, 72335, 72336, 72337, 72338, 72339, 72340, 72341};
    }
    @Override public int[] itemIds() {
        return new int[]{POTION, BURNING, DEAD, BUDDING, HEALTHY, CROSSBOW, BOLTS, NECKLACE, LAMP};
    }

    // ================================================================= hooks
    @Override public boolean handlesNpc(Player p, NPC n, int option) {
        if (!valid(p) || n == null || option != 1) return false;
        int id = n.getId();
        return id == LUCILLE || id == WAYLAN || id == RAPTOR || id == SIREN_NPC;
    }
    @Override public void interactNpc(Player p, NPC n, int option) {
        int id = n.getId();
        if (id == LUCILLE) talk.lucille(p, n);
        else if (id == WAYLAN) talk.waylan(p, n);
        else if (id == RAPTOR) talk.raptor(p, n);
        else if (id == SIREN_NPC) talk.siren(p, n);
    }

    @Override public boolean acceptsObject(Player p, WorldObject o, int option) {
        if (!valid(p) || o == null || option != 1) return false;
        int id = o.getId(), s = stage(p);
        if (id == CAVE_SURFACE || id == CAVE_DREAM || id == CAVE_MAZE) return s >= DREAMING;
        if (id == CAVE_EXIT) return s >= CAVE && s < ESCAPED;
        if (id >= DOOR_MAZE_MIN && id <= DOOR_MAZE_MAX) return s >= CAVE && s <= MAZE;
        if (isDoorway(id)) return s >= CAVE && s < ESCAPED;
        if (id == SAPLING_BURN || id == SAPLING_OBJ) return s == TREE;
        if (id == POT_WATER || id == POT_FUNGI || id == POT_IVY || id == POT_WEB) return s == TREE;
        if (id == CHASM || id == DEEP_CHASM) return s >= TREE;
        if (id == ACID || id == ACID_B) return s >= BELLY;
        if (id == WRITINGS_A || id == WRITINGS_B) return s >= COMPLETE;
        if (id == BOOKCASE || id == WAYLAN_LISTEN) return s >= STARTED;
        return false;
    }
    private static boolean isDoorway(int id) {
        return id == DOORWAY || id == DOORWAY_B || id == DOORWAY_C || id == DOORWAY_D
                || id == DOORWAY_E || id == DOORWAY_F || id == DOORWAY_G || id == DOORWAY_H
                || id == DOORWAY_I || id == DOORWAY_J || id == DOORWAY_K || id == DOORWAY_L;
    }

    @Override public boolean acceptsItemOnObject(Player p, WorldObject o, int itemId) {
        if (!valid(p) || o == null || stage(p) != TREE) return false;
        int id = o.getId();
        if (id != POT_WATER && id != POT_FUNGI && id != POT_IVY && id != POT_WEB) return false;
        return itemId == BURNING || itemId == DEAD || itemId == BUDDING || itemId == HEALTHY;
    }
    @Override public void useItemOnObject(Player p, WorldObject o, int slot, int itemId) {
        plant(p, o.getId(), itemId);
    }

    @Override public void useObject(Player p, WorldObject o, int option) {
        int id = o.getId(), s = stage(p);
        if (id == CAVE_SURFACE || id == CAVE_DREAM) {
            if (s == DREAMING) advance(p, DREAMING, CAVE);
            if (stage(p) >= CAVE && stage(p) < ESCAPED) {
                p.setNextWorldTile(CAVE_ENTER_LAND);
                p.sendMessage("You enter the Dreamer's cave...");
            }
            return;
        }
        if (id == CAVE_MAZE || id == CAVE_EXIT) {
            if (s >= ESCAPED || s >= COMPLETE) {
                p.setNextWorldTile(SURFACE_OUT);
                return;
            }
            p.setNextWorldTile(SURFACE_OUT);
            if (stage(p) >= DREAMING && stage(p) < ESCAPED) {
                p.sendMessage("You wake from the dream. Speak to Lucille for another potion.");
                // keep stage; Lucille re-issues potion
            }
            return;
        }
        if (id >= DOOR_MAZE_MIN && id <= DOOR_MAZE_MAX) { mazeDoor(p); return; }
        if (isDoorway(id)) { doorway(p, id); return; }
        if (id == SAPLING_BURN || (id >= SAPLING_OBJ && id <= 72401)) { takeSapling(p); return; }
        if (id == POT_WATER || id == POT_FUNGI || id == POT_IVY || id == POT_WEB) {
            p.sendMessage("Use the correct sapling on this pot.");
            return;
        }
        if (id == CHASM || id == DEEP_CHASM) {
            if (s == TREE && sapStep(questFlags(p)) >= 4) advance(p, TREE, BELLY);
            if (stage(p) >= BELLY) {
                p.setNextWorldTile(BELLY_LAND);
                p.sendMessage("You jump into the chasm - and into the belly of the beast!");
            }
            return;
        }
        if (id == ACID || id == ACID_B) {
            int dmg = 2 + (int) (Math.random() * 14);
            p.applyHit(new Hit(p, dmg, Hit.HitLook.REGULAR_DAMAGE));
            p.sendMessage("The acid burns you.");
            return;
        }
        if (id == WRITINGS_A || id == WRITINGS_B) { readWritings(p, id); return; }
        if (id == BOOKCASE) { p.sendMessage("Nothing useful here."); return; }
        if (id == WAYLAN_LISTEN) {
            p.sendMessage("Waylan mutters about woods and cricket legs...");
        }
    }

    private void mazeDoor(Player p) {
        if (at(p, CAVE)) advance(p, CAVE, MAZE);
        if (!at(p, MAZE) && stage(p) != MAZE) {
            if (stage(p) > MAZE) { p.sendMessage("You've already cleared the maze."); return; }
        }
        int step = mazeStep(questFlags(p));
        if (step >= 5) {
            p.sendMessage("The maze is behind you.");
            if (at(p, MAZE)) set(p, SYMBOLS, questFlags(p));
            return;
        }
        String[] hints = {"north", "west", "south", "east", "final northern"};
        setFlags(p, withMaze(questFlags(p), step + 1));
        p.sendMessage("You pass through the " + hints[step] + " door.");
        if (mazeStep(questFlags(p)) >= 5) {
            p.sendMessage("The souls walk through a doorway that fades...");
            p.setNextWorldTile(SYMBOL_ROOM);
        }
    }

    private void doorway(Player p, int id) {
        int s = stage(p);
        if (s == CAVE) {
            talk.raptorDoor(p);
            return;
        }
        if (s == MAZE) { mazeDoor(p); return; }
        if (s == SYMBOLS) {
            int f = questFlags(p);
            if ((f & SYM1_ALL) != SYM1_ALL) {
                p.sendMessage("The doorway won't open until you find both symbols in this room.");
                return;
            }
            if ((f & SYM2_ALL) != SYM2_ALL) {
                p.sendMessage("You enter a second chamber of symbols.");
                p.setNextWorldTile(t(SYMBOL_ROOM.getX() + 8, SYMBOL_ROOM.getY(), 0));
                return;
            }
            p.setNextWorldTile(TREE_ROOM);
            p.sendMessage("You follow the souls into the sapling chamber.");
            maybeAdvance(p);
            return;
        }
        if (s == TREE) {
            int sap = sapStep(questFlags(p));
            if (sap <= 0) { p.sendMessage("Plant the burning sapling in the water pot first."); return; }
            if (sap < 4) {
                p.sendMessage("You pass through the elemental doorway.");
                return;
            }
            p.sendMessage("The grown tree bridges the gap. Head north.");
            return;
        }
        if (s == BELLY) {
            p.setNextWorldTile(SIREN_TILE);
            p.sendMessage("You push through another opening in the dragon's gut...");
            talk.sirenApproach(p);
        }
    }

    private void takeSapling(Player p) {
        int sap = sapStep(questFlags(p));
        int give = sap == 0 ? BURNING : sap == 1 ? DEAD : sap == 2 ? BUDDING : HEALTHY;
        if (Native950QuestExchange.owns(p, BURNING) || Native950QuestExchange.owns(p, DEAD)
                || Native950QuestExchange.owns(p, BUDDING) || Native950QuestExchange.owns(p, HEALTHY)) {
            p.sendMessage("You're already carrying a sapling.");
            return;
        }
        if (!p.getInventory().hasFreeSlots()) { p.sendMessage("You need inventory space."); return; }
        p.getInventory().addItem(new Item(give, 1));
        p.sendMessage("You take the " + ItemDefinitions.getItemDefinitions(give).getName().toLowerCase() + ".");
    }

    private void plant(Player p, int potId, int itemId) {
        int sap = sapStep(questFlags(p));
        boolean ok = (sap == 0 && potId == POT_WATER && itemId == BURNING)
                || (sap == 1 && potId == POT_FUNGI && itemId == DEAD)
                || (sap == 2 && potId == POT_IVY && itemId == BUDDING)
                || (sap == 3 && potId == POT_WEB && itemId == HEALTHY);
        if (!ok) {
            p.sendMessage("That doesn't seem right. The Haunting Voice urges you to try again.");
            return;
        }
        p.getInventory().deleteItem(itemId, 1);
        setFlags(p, withSap(questFlags(p), sap + 1));
        String[] msgs = {
                "The flames die in the water. Walk through the waterfall doorway.",
                "Fungi restore life to the sapling. Take the budding doorway.",
                "Ivy speeds its growth. Pass through the ivy doorway.",
                "Cobwebs finish the tree - a bridge spans the hole!"
        };
        p.sendMessage(msgs[sap]);
        if (sap + 1 >= 4) maybeAdvance(p);
    }

    private void readWritings(Player p, int id) {
        if (id == WRITINGS_A && (questFlags(p) & WRITE_50) == 0) {
            if (p.getSkills().getLevelForXp(Skills.HITPOINTS) < 50) {
                p.sendMessage("You need 50 Constitution to understand these writings.");
                return;
            }
            p.getSkills().addNative950RewardXp(Skills.HITPOINTS, 5000);
            addFlag(p, WRITE_50);
            p.sendMessage("You learn from the ancient writings. (+5,000 Constitution XP)");
            return;
        }
        if (id == WRITINGS_B && (questFlags(p) & WRITE_80) == 0) {
            if (p.getSkills().getLevelForXp(Skills.HITPOINTS) < 80) {
                p.sendMessage("You need 80 Constitution to understand these writings.");
                return;
            }
            p.getSkills().addNative950RewardXp(Skills.HITPOINTS, 25000);
            addFlag(p, WRITE_80);
            p.sendMessage("You learn from the ancient writings. (+25,000 Constitution XP)");
            return;
        }
        p.sendMessage("You've already studied these writings.");
    }

    @Override public void afterMovement(Player p, int fromX, int fromY, int fromPlane) {
        if (!valid(p)) return;
        int s = stage(p);
        if (s == DREAMING) {
            int dx = p.getX() - RIM_CENTRE.getX(), dy = p.getY() - RIM_CENTRE.getY();
            if (dx * dx + dy * dy > 80 * 80 && p.getY() < 6000) {
                p.sendMessage("You wander too far and wake from the dream.");
                p.setNextWorldTile(LUCILLE_TILE);
                // stay DREAMING; Lucille re-gives potion
            }
            return;
        }
        if (s != SYMBOLS) return;
        int f = questFlags(p);
        if ((f & SYM1_ALL) != SYM1_ALL) {
            if (near(p, SYM1_TILES[0]) && (f & SYM1_A) == 0) {
                addFlag(p, SYM1_A);
                p.sendMessage("You discover an illuminated symbol! (" + symProgress(p) + ")");
            } else if (near(p, SYM1_TILES[1]) && (f & SYM1_B) == 0) {
                addFlag(p, SYM1_B);
                p.sendMessage("You discover an illuminated symbol! (" + symProgress(p) + ")");
            }
            if ((questFlags(p) & SYM1_ALL) == SYM1_ALL)
                p.sendMessage("A sparkling doorway forms in the corner of the room.");
            return;
        }
        if ((f & SYM2_ALL) != SYM2_ALL) {
            int[] bits = {SYM2_A, SYM2_B, SYM2_C};
            for (int i = 0; i < SYM2_TILES.length; i++) {
                if (near(p, SYM2_TILES[i]) && (questFlags(p) & bits[i]) == 0) {
                    addFlag(p, bits[i]);
                    p.sendMessage("You discover an illuminated symbol! (" + symProgress(p) + ")");
                    break;
                }
            }
            if ((questFlags(p) & SYM2_ALL) == SYM2_ALL)
                p.sendMessage("Another sparkling doorway appears. Follow the souls north.");
        }
    }
    private static boolean near(Player p, WorldTile t) {
        return Math.abs(p.getX() - t.getX()) <= 1 && Math.abs(p.getY() - t.getY()) <= 1 && p.getPlane() == t.getPlane();
    }
    private String symProgress(Player p) {
        int f = questFlags(p), n = 0;
        if ((f & SYM1_A) != 0) n++;
        if ((f & SYM1_B) != 0) n++;
        if ((f & SYM2_A) != 0) n++;
        if ((f & SYM2_B) != 0) n++;
        if ((f & SYM2_C) != 0) n++;
        // cutscene already "found" one visually; bar targets 5 discovery moments -> show over ~100%
        return Math.min(100, n * 20) + "%";
    }

    @Override public boolean handlesItem(Player p, int id, String option) {
        if (!valid(p)) return false;
        if (id == POTION && "Drink".equalsIgnoreCase(option)) return stage(p) >= STARTED && stage(p) < ESCAPED;
        if (id == LAMP && "Rub".equalsIgnoreCase(option)) return stage(p) >= COMPLETE;
        if (id == NECKLACE && "Teleport".equalsIgnoreCase(option)) return stage(p) >= COMPLETE;
        return false;
    }
    @Override public void useInventory(Player p, int slot, int id, String option) {
        if (id == POTION) {
            if (stage(p) == STARTED) {
                if (!inLucilleHouse(p)) {
                    p.sendMessage("You should drink the potion in Lucille's house.");
                    return;
                }
                p.getInventory().deleteItem(POTION, 1);
                advance(p, STARTED, DREAMING);
                p.sendMessage("The world grows foggy as you slip into the shared dream...");
                publish(p);
                return;
            }
            if (stage(p) >= DREAMING && stage(p) < ESCAPED) {
                p.getInventory().deleteItem(POTION, 1);
                p.sendMessage("You drink another restless sleep potion and return to the dream.");
                if (stage(p) >= CAVE) p.setNextWorldTile(CAVE_ENTER_LAND);
                else p.setNextWorldTile(LUCILLE_TILE);
            }
            return;
        }
        if (id == LAMP) Native950QuestLamps.rub(p, slot, id, Skills.HITPOINTS);
        if (id == NECKLACE) {
            p.sendMessage("The necklace hums - Queen Black Dragon and Mature grotworm teleports unlock with the grotworm cave.");
        }
    }
    private static boolean inLucilleHouse(Player p) {
        return p.getX() >= 2943 && p.getX() <= 2950 && p.getY() >= 3203 && p.getY() <= 3210 && p.getPlane() == 0;
    }

    @Override public boolean start(Player p) {
        if (!super.start(p)) return false;
        return true;
    }

    void givePotion(Player p) {
        if (Native950QuestExchange.owns(p, POTION)) return;
        if (!p.getInventory().hasFreeSlots()) { p.sendMessage("You need space for the potion."); return; }
        p.getInventory().addItem(new Item(POTION, 1));
    }
    void giveEscapeGear(Player p) {
        for (Item it : new Item[]{new Item(CROSSBOW, 1), new Item(BOLTS, 50), new Item(NECKLACE, 1)}) {
            if (!Native950QuestExchange.owns(p, it.getId()) || it.getId() == BOLTS) {
                if (p.getInventory().hasFreeSlots() || it.getId() == BOLTS && Native950QuestExchange.owns(p, BOLTS))
                    p.getInventory().addItem(it);
            }
        }
    }

    @Override public void onLogin(Player p) {
        int s = stage(p);
        if (s >= STARTED && s < COMPLETE) refreshGuide(p);
    }
    @Override public void onLogout(Player p) { Native950QuestGuide.clearIfOwned(p, KEY); }

    @Override protected Native950QuestGuide.Target guideTarget(Player p) {
        int s = stage(p), f = questFlags(p);
        switch (s) {
            case STARTED:
                return Native950QuestGuide.Target.npc(LUCILLE_TILE, "Drink the restless sleep potion in Lucille's house.", LUCILLE);
            case DREAMING:
                return Native950QuestGuide.Target.tile(new WorldTile(2960, 3220, 0), "Follow the souls to the cave near Rimmington mine.");
            case CAVE:
                return Native950QuestGuide.Target.npc(new WorldTile(1060, 6174, 0), "Speak to the Raptor in the Dreamer's cave.", RAPTOR);
            case MAZE:
                return Native950QuestGuide.Target.tile(MAZE_START, "Take the maze doors: north, west, south, east, then exit.");
            case SYMBOLS:
                if ((f & SYM1_A) == 0) return Native950QuestGuide.Target.tile(SYM1_TILES[0], "Find the illuminated symbols.");
                if ((f & SYM1_B) == 0) return Native950QuestGuide.Target.tile(SYM1_TILES[1], "Find the illuminated symbols.");
                if ((f & SYM2_A) == 0) return Native950QuestGuide.Target.tile(SYM2_TILES[0], "Find the remaining symbols.");
                if ((f & SYM2_B) == 0) return Native950QuestGuide.Target.tile(SYM2_TILES[1], "Find the remaining symbols.");
                if ((f & SYM2_C) == 0) return Native950QuestGuide.Target.tile(SYM2_TILES[2], "Find the remaining symbols.");
                return Native950QuestGuide.Target.tile(SYMBOL_ROOM, "Pass through the symbol doorway.");
            case TREE: {
                int sap = sapStep(f);
                if (sap == 0 && !Native950QuestExchange.owns(p, BURNING))
                    return Native950QuestGuide.Target.object(TREE_ROOM, SAPLING_BURN, "Take the burning sapling.");
                if (sap < 4) {
                    int[] pots = {POT_WATER, POT_FUNGI, POT_IVY, POT_WEB};
                    return Native950QuestGuide.Target.object(TREE_ROOM, pots[sap], "Nurse the sapling through the plant pots.");
                }
                return Native950QuestGuide.Target.object(BELLY_LAND, CHASM, "Jump the chasm into the dragon.");
            }
            case BELLY:
                return Native950QuestGuide.Target.npc(SIREN_TILE, "Reach Remora and free her.", SIREN_NPC);
            case REMORA:
                return Native950QuestGuide.Target.npc(new WorldTile(SIREN_TILE.getX() - 2, SIREN_TILE.getY(), 0), "Talk to the Raptor, then leave the cave.", RAPTOR);
            case ESCAPED:
                return Native950QuestGuide.Target.npc(LUCILLE_TILE, "Tell Lucille what happened.", LUCILLE);
            default:
                return null;
        }
    }
}
