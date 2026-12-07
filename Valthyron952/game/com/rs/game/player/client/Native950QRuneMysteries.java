package com.rs.game.player.client;

import com.rs.cache.loaders.ItemDefinitions;
import com.rs.cache.loaders.NPCDefinitions;
import com.rs.cache.loaders.ObjectDefinitions;
import com.rs.cache.loaders.VarBitDefinitions;
import com.rs.game.Hit;
import com.rs.game.World;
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
 * Rune Mysteries (catalogue key 194, definition 358, varbit 16863: started 1, completed 170).
 * RS3 wiki Quick guide and article, read 31 Oct 2026. Free to play, 1 quest point.
 *
 * <p><b>Stages</b> of varbit 16863 (retail is dense 1-170; native landmarks below):
 * <pre>
 *   1 STARTED      accepted with Ariane; lure library vortex into the beam
 *  10 LIBRARY      vortex cleared; talk to Ariane on the bridge
 *  20 INVESTIGATE  ask Traiborn, Sedridor, and Ellaron
 *  30 REPORTED     told Ariane about Traiborn / the ruins
 *  40 HINT         Ellaron hinted at the organ / Water Surge books
 *  50 BOOKS        both books found and read
 *  60 KEY          Wizards' Tower basement key from the organ
 *  70 RUINS        entered the First Tower ruins with Ariane
 *  80 ORDER        passed the rune guardian's test
 *  90 GAP          statue bridge crossed; downstairs with Ariane
 * 100 STUDY        held a vortex in Ariane's circle
 * 110 DELAY        distracted Sedridor at the organ
 * 170 COMPLETE     reported to Ariane outside the ruins
 * </pre>
 *
 * <p><b>Flags</b> (quest bits; {@link Native950QuestRewards#DELIVERED} is framework bit 30):
 * wizard asks, book reads, order colour (0-3), organ-distract count, statue pushed.
 *
 * <p><b>Approximations.</b> Library/study vortex lures use magic damage near the beam/circle
 * (no auto-cast pathing AI). Organ note UI is a dialogue note menu with the wiki count sequence.
 * Ruins map uses tower-island exterior tiles plus teleports for the guardian chamber and study hall.
 * Sedridor's Icyenic Purge is messages + organ Plays. Titles are recorded as completion messages
 * (no title registry). Music unlocks and museum kudos are not wired. Love Story dialogue branch omitted.
 */
final class Native950QRuneMysteries extends Native950QuestBase {
    static final int KEY = 194, DEFINITION = 358, QUEST_VARBIT = 16863, BASE_VARP = 3294;

    static final int STARTED = 1, LIBRARY = 10, INVESTIGATE = 20, REPORTED = 30, HINT = 40, BOOKS = 50,
            KEY_GOT = 60, RUINS = 70, ORDER = 80, GAP = 90, STUDY = 100, DELAY = 110, COMPLETE = 170;
    static final int[] STAGES = {STARTED, LIBRARY, INVESTIGATE, REPORTED, HINT, BOOKS, KEY_GOT, RUINS, ORDER,
            GAP, STUDY, DELAY, COMPLETE};

    // ---- flags -----------------------------------------------------------------------------------------------
    static final int Q_TRAIBORN = 1, Q_SEDRIDOR = 1 << 1, Q_ELLARON = 1 << 2;
    static final int ASKED_ALL = Q_TRAIBORN | Q_SEDRIDOR | Q_ELLARON;
    static final int READ_H = 1 << 3, READ_W = 1 << 4, BOOKS_ALL = READ_H | READ_W;
    static final int ORDER_SHIFT = 5, ORDER_MASK = 3 << ORDER_SHIFT; // 0 blue 1 red 2 green 3 grey
    static final int STATUE = 1 << 7;
    static final int DISTRACT_SHIFT = 8, DISTRACT_MASK = 3 << DISTRACT_SHIFT; // 0..3

    // ---- NPCs ------------------------------------------------------------------------------------------------
    static final int ARIANE = 16158, SEDRIDOR = 16143, TRAIBORN = 16180, ELLARON = 16182;
    static final int GUARDIAN = 16171, VORTEX = 16141;

    // ---- objects ---------------------------------------------------------------------------------------------
    static final int BEAM_G = 79773, BEAM_M = 79774, BEAM_R = 79776;
    static final int MIND_SPIKE_OBJ = 79902, ORGAN = 79498, BOOKCASE = 79424;
    static final int DOOR_RUINS = 79383, DOOR_RUINS_B = 79385;
    static final int STATUE_CLIMB = 79939, CIRCLE_A = 80519, CIRCLE_B = 80520;
    static final int STAIRS_RUINS = 79913;

    // ---- items -----------------------------------------------------------------------------------------------
    static final int SPIKE_AIR = 26109, KEY_ITEM = 26113, BOOK_H = 26114, BOOK_W = 26115;
    static final int HAT = 26116, AIR_TALISMAN = 1438, MIND_RUNE = 558, LAMP = 36800;

    // ---- tiles -----------------------------------------------------------------------------------------------
    /**
     * Lobby start tile. 3106,3160 is solid in this cache, so the spawn was skipped and Ariane never
     * appeared. 3103,3171 is the walkable foyer tile beside the vortex.
     */
    static final WorldTile LOBBY = t(3103, 3171, 0), BRIDGE = t(3105, 3165, 0);
    static final WorldTile BEAM_TILE = t(3104, 3157, 0), LIBRARY_VORTEX = t(3100, 3158, 0);
    /** Library floor beside the beam. The cache never places object 79902, so the quest spawns it here. */
    static final WorldTile SPIKE_TILE = t(3103, 3157, 0);
    static final WorldTile TRAIBORN_TILE = t(3093, 3159, 2), SEDRIDOR_TILE = t(3103, 3159, 2);
    static final WorldTile ELLARON_TILE = t(3111, 3159, 2), ORGAN_TILE = t(3104, 3152, 0);
    static final WorldTile RUINS_DOOR = t(3110, 3165, 0), GUARDIAN_ROOM = t(3112, 3168, 0);
    static final WorldTile STUDY_ROOM = t(3108, 3172, 0), CIRCLE_TILE = t(3106, 3172, 0);
    static final WorldTile ARIANE_EXIT = t(3110, 3163, 0);

    static final String ATTR_LURE = "rm-lure", ATTR_HOLD = "rm-hold", ATTR_NOTE = "rm-note";
    static final String ATTR_ORG_B = "rm-ob", ATTR_ORG_AS = "rm-oas", ATTR_ORG_GS = "rm-ogs", ATTR_ORG_G = "rm-og";
    static final String[] ORDERS = {"the Blue", "the Red", "the Green", "the Grey"};

    static final Native950QuestRewards.Reward REWARD = Native950QuestRewards.Reward.of(
            new Item(LAMP, 1), new Item(SPIKE_AIR, 1), new Item(HAT, 1),
            new Item(AIR_TALISMAN, 1), new Item(MIND_RUNE, 70));

    private static final List<Native950QuestSpawns.Spawn> SPAWNS;
    static {
        List<Native950QuestSpawns.Spawn> rows = new ArrayList<Native950QuestSpawns.Spawn>();
        // dedupeRadius 0: stage-gated Ariane tiles are a few steps apart; default radius 8 collapsed them
        // into one NPC, so not-started players often saw nobody (bridge Ariane is hidden until LIBRARY).
        rows.add(arianeAt(LOBBY).shownTo((v, n) -> module() != null && module().arianeLobby(v)));
        rows.add(arianeAt(BRIDGE).shownTo((v, n) -> module() != null && module().arianeBridge(v)));
        rows.add(arianeAt(RUINS_DOOR).shownTo((v, n) -> module() != null && module().arianeRuins(v)));
        rows.add(arianeAt(new WorldTile(STUDY_ROOM.getX() - 1, STUDY_ROOM.getY(), STUDY_ROOM.getPlane()))
                .shownTo((v, n) -> module() != null && module().arianeStudy(v)));
        rows.add(arianeAt(ARIANE_EXIT).shownTo((v, n) -> module() != null && module().arianeExit(v)));
        rows.add(Native950QuestSpawns.at(TRAIBORN, TRAIBORN_TILE.getX(), TRAIBORN_TILE.getY(), 2)
                .shownTo((v, n) -> module() != null && module().valid(v) && module().stage(v) >= LIBRARY));
        rows.add(Native950QuestSpawns.at(SEDRIDOR, SEDRIDOR_TILE.getX(), SEDRIDOR_TILE.getY(), 2)
                .shownTo((v, n) -> module() != null && module().valid(v) && module().stage(v) >= LIBRARY));
        rows.add(Native950QuestSpawns.at(ELLARON, ELLARON_TILE.getX(), ELLARON_TILE.getY(), 2)
                .shownTo((v, n) -> module() != null && module().valid(v) && module().stage(v) >= LIBRARY));
        rows.add(Native950QuestSpawns.at(GUARDIAN, GUARDIAN_ROOM.getX(), GUARDIAN_ROOM.getY(), 0)
                .shownTo((v, n) -> module() != null && module().valid(v)
                        && module().stage(v) >= RUINS && module().stage(v) < ORDER));
        SPAWNS = Collections.unmodifiableList(rows);
    }

    /** Same Ariane id on several stage tiles; never dedupe across those tiles. */
    private static Native950QuestSpawns.Spawn arianeAt(WorldTile tile) {
        return Native950QuestSpawns.at(ARIANE, tile.getX(), tile.getY(), tile.getPlane(), 0, 0, null);
    }

    final Native950QRuneMysteriesTalk talk = new Native950QRuneMysteriesTalk(this);

    Native950QRuneMysteries() { super(KEY, DEFINITION, "Rune Mysteries"); }

    static Native950QRuneMysteries module() {
        Object m = Native950QuestRegistry.implementation(KEY);
        return m instanceof Native950QRuneMysteries ? (Native950QRuneMysteries) m : null;
    }
    static WorldTile t(int x, int y, int z) { return new WorldTile(x, y, z); }
    static boolean isStage(int s) { for (int v : STAGES) if (v == s) return true; return false; }

    /** Before start and during the library vortex step - Ariane waits in the tower lobby. */
    boolean arianeLobby(Player p) {
        if (p == null) return false;
        int s = stage(p);
        return s < LIBRARY && (s == 0 || valid(p));
    }
    boolean arianeBridge(Player p) {
        if (!valid(p)) return false;
        int s = stage(p);
        // KEY_GOT moves her to the ruins door (arianeRuins); keep these mutually exclusive.
        return s == LIBRARY || s == INVESTIGATE || s == REPORTED || s == HINT || s == BOOKS;
    }
    boolean arianeRuins(Player p) {
        return valid(p) && stage(p) >= KEY_GOT && stage(p) < STUDY;
    }
    boolean arianeStudy(Player p) {
        return valid(p) && (stage(p) == GAP || stage(p) == STUDY);
    }
    boolean arianeExit(Player p) {
        return valid(p) && stage(p) >= DELAY;
    }

    static int order(int flags) { return (flags & ORDER_MASK) >>> ORDER_SHIFT; }
    static int withOrder(int flags, int o) { return (flags & ~ORDER_MASK) | ((o & 3) << ORDER_SHIFT); }
    static int distract(int flags) { return (flags & DISTRACT_MASK) >>> DISTRACT_SHIFT; }
    static int withDistract(int flags, int n) { return (flags & ~DISTRACT_MASK) | ((n & 3) << DISTRACT_SHIFT); }

    boolean flag(Player p, int mask) { return valid(p) && (questFlags(p) & mask) == mask; }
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
        if (s == INVESTIGATE && (f & ASKED_ALL) == ASKED_ALL) { /* stay until report */ }
        if (s == BOOKS && (f & BOOKS_ALL) == BOOKS_ALL) { /* organ next */ }
        if (s == STUDY && distract(f) >= 3) { set(p, DELAY, f); }
    }

    // ================================================================= state
    @Override protected boolean legal(int stage, int flags) {
        if (stage == 0) return flags == 0;
        if (!isStage(stage)) return false;
        if (order(flags) > 3 || distract(flags) > 3) return false;
        int allow = ASKED_ALL | BOOKS_ALL | ORDER_MASK | STATUE | DISTRACT_MASK;
        if ((flags & ~allow) != 0) return false;
        if (stage >= REPORTED && (flags & ASKED_ALL) != ASKED_ALL) return false;
        if (stage >= KEY_GOT && (flags & BOOKS_ALL) != BOOKS_ALL) return false;
        if (stage > ORDER && (flags & STATUE) == 0 && stage >= GAP) return false;
        return true;
    }

    @Override protected List<String> journal(Player p, int stage, int flags) {
        Native950QuestCatalog.Quest q = Native950QuestCatalog.get(KEY);
        if (stage == 0) return Arrays.asList(q.text(7814));
        if (stage >= COMPLETE) return Native950QuestRewards.owed(p, this)
                ? Arrays.asList("<col=ffcc66>QUEST COMPLETE!</col>", owedLine(p))
                : Collections.singletonList("<col=ffcc66>QUEST COMPLETE!</col>");
        List<String> lines = new ArrayList<String>();
        switch (stage) {
            case STARTED: lines.add("Lure the magical vortex into the Wizards' Tower power beam with Magic."); break;
            case LIBRARY: lines.add("Talk to Ariane on the bridge outside the tower."); break;
            case INVESTIGATE: lines.add("Ask Wizard Traiborn, Archmage Sedridor, and Wizard Ellaron about anything unusual."); break;
            case REPORTED: lines.add("Ask Ellaron how to enter the old tower ruins."); break;
            case HINT: lines.add("Find Ellaron's books in the eastern bookcase, read them, then play the organ."); break;
            case BOOKS: lines.add("Play B×10, A#×7, G#×1, G×1 on the organ to reveal the basement key."); break;
            case KEY_GOT: lines.add("Meet Ariane by the ruins entrance and open the door with the key."); break;
            case RUINS: lines.add("Take the rune guardian's apprenticeship test."); break;
            case ORDER: lines.add("Climb behind the statue, push it down, and cross the gap."); break;
            case GAP: lines.add("Lure a vortex into Ariane's circle and keep it there."); break;
            case STUDY: lines.add("Distract Sedridor by playing the organ in the tower."); break;
            case DELAY: lines.add("Talk to Ariane outside the ruins entrance."); break;
            default: break;
        }
        return lines;
    }
    @Override protected String owedLine(Player p) { return "Make room in your backpack, then collect your reward from Ariane."; }
    @Override public int[] completedState() { return new int[]{COMPLETE, Native950QuestRewards.DELIVERED}; }
    @Override public WorldTile devTile() { return new WorldTile(LOBBY); }
    @Override public List<Native950QuestSpawns.Spawn> spawns() { return SPAWNS; }

    // ================================================================= verify
    @Override protected void verifyMore(Native950QuestCatalog.Quest q) {
        if (!varbit() || variable() != QUEST_VARBIT || started() != STARTED || completed() != COMPLETE)
            throw new IllegalStateException("Rune Mysteries state var changed");
        if (q.members || q.points != 1 || !q.skills.isEmpty() || !q.prerequisites.isEmpty())
            throw new IllegalStateException("Rune Mysteries requirements changed");
        VarBitDefinitions bit = VarBitDefinitions.getClientVarpBitDefinitions(QUEST_VARBIT);
        if (bit.baseVar != BASE_VARP || bit.startBit != 0 || bit.endBit != 7)
            throw new IllegalStateException("Varbit 16863 layout changed");
        if (!q.text(7814).contains("Ariane")) throw new IllegalStateException("Start text changed");
        npc(ARIANE, "Ariane", "Talk to"); npc(TRAIBORN, "Wizard Traiborn", "Talk to");
        npc(SEDRIDOR, "Archmage Sedridor", "Talk to"); npc(ELLARON, "Wizard Ellaron", "Talk to");
        npc(GUARDIAN, "Rune guardian", "Talk to");
        pinItem(SPIKE_AIR, "Tower mindspike (air)"); pinItem(KEY_ITEM, "Wizards' Tower basement key");
        pinItem(BOOK_H, "The Harmony of the Runes"); pinItem(BOOK_W, "The Runes of the Spells of Water");
        pinItem(HAT, "First tower hat"); pinItem(AIR_TALISMAN, "Air talisman");
        pinItem(MIND_RUNE, "Mind rune"); pinItem(LAMP, "Magic lamp");
        ItemDefinitions lamp = ItemDefinitions.getItemDefinitions(LAMP);
        if (lamp.getCSOpcode(58) != 2500) throw new IllegalStateException("Magic lamp XP param changed");
        if (lamp.getCSOpcode(4242, -1) != Skills.MAGIC) throw new IllegalStateException("Magic lamp skill changed");
        pinObject(BEAM_G, "Beam", "Ascend"); pinObject(ORGAN, "Organ", "Play");
        pinObject(MIND_SPIKE_OBJ, "<col=ff9040>Tower Mindspike (air)</col>", "Take");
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
        return new int[]{ARIANE, SEDRIDOR, TRAIBORN, ELLARON, GUARDIAN, VORTEX};
    }
    @Override public int[] objectIds() {
        return new int[]{BEAM_G, BEAM_M, BEAM_R, MIND_SPIKE_OBJ, ORGAN, BOOKCASE,
                DOOR_RUINS, DOOR_RUINS_B, STATUE_CLIMB, CIRCLE_A, CIRCLE_B, STAIRS_RUINS};
    }
    @Override public int[] itemIds() {
        return new int[]{SPIKE_AIR, KEY_ITEM, BOOK_H, BOOK_W, HAT, AIR_TALISMAN, MIND_RUNE, LAMP};
    }

    // ================================================================= hooks
    @Override public boolean handlesNpc(Player p, NPC n, int option) {
        if (!valid(p) || n == null) return false;
        int id = n.getId();
        if (option == 1) {
            return id == ARIANE || id == TRAIBORN || id == SEDRIDOR || id == ELLARON || id == GUARDIAN;
        }
        if (option == 2 && id == VORTEX) return stage(p) == STARTED || stage(p) == GAP;
        return false;
    }
    @Override public boolean consumeAttack(Player p, NPC n) {
        if (!valid(p) || n == null || n.getId() != VORTEX) return false;
        int stage = stage(p);
        if (stage != STARTED && stage != GAP) return false;
        pull(n, stage == GAP ? CIRCLE_TILE : BEAM_TILE);
        lure(p, n);
        return true;
    }
    @Override public void interactNpc(Player p, NPC n, int option) {
        int id = n.getId();
        if (id == ARIANE) talk.ariane(p, n);
        else if (id == TRAIBORN) talk.traiborn(p, n);
        else if (id == SEDRIDOR) talk.sedridor(p, n);
        else if (id == ELLARON) talk.ellaron(p, n);
        else if (id == GUARDIAN) talk.guardian(p, n);
        else if (id == VORTEX) {
            // Attack is option 2. Claiming it used to swallow the click, so combat never started
            // and the vortex (combat level 0) could not be lured.
            pull(n, at(p, GAP) ? CIRCLE_TILE : BEAM_TILE);
            lure(p, n);
        }
    }

    @Override public boolean acceptsObject(Player p, WorldObject o, int option) {
        if (!valid(p) || o == null) return false;
        int id = o.getId(), s = stage(p);
        if (id == MIND_SPIKE_OBJ) return option == 1 && s >= STARTED && s < LIBRARY;
        if (id == ORGAN) return option == 1 && s >= BOOKS && s < COMPLETE;
        if (id == BOOKCASE) return option == 1 && s >= HINT && s <= BOOKS;
        if (id == BEAM_G || id == BEAM_M || id == BEAM_R) return option >= 1 && option <= 5 && s >= LIBRARY;
        if (id == DOOR_RUINS || id == DOOR_RUINS_B) return option == 1 && s >= KEY_GOT;
        if (id == STATUE_CLIMB) return option == 1 && s >= ORDER && s <= GAP;
        if (id == CIRCLE_A || id == CIRCLE_B) return option == 1 && s == GAP;
        if (id == STAIRS_RUINS) return option == 1 && s >= ORDER;
        return false;
    }
    @Override public boolean acceptsItemOnObject(Player p, WorldObject o, int itemId) {
        if (!valid(p) || o == null) return false;
        return (o.getId() == DOOR_RUINS || o.getId() == DOOR_RUINS_B) && itemId == KEY_ITEM && stage(p) >= KEY_GOT;
    }
    @Override public void useItemOnObject(Player p, WorldObject o, int slot, int itemId) {
        if (itemId != KEY_ITEM) return;
        openRuins(p);
    }
    @Override public void useObject(Player p, WorldObject o, int option) {
        int id = o.getId();
        if (id == MIND_SPIKE_OBJ) {
            if (!Native950QuestExchange.owns(p, SPIKE_AIR) && p.getInventory().hasFreeSlots()) {
                p.getInventory().addItem(new Item(SPIKE_AIR, 1));
                p.sendMessage("You take a Tower mindspike (air).");
                clearMindspike();
                ensureVortex(p);
            } else p.sendMessage("You already have a mindspike.");
            return;
        }
        if (id == BOOKCASE) {
            if (!Native950QuestExchange.owns(p, BOOK_H) && p.getInventory().hasFreeSlots())
                p.getInventory().addItem(new Item(BOOK_H, 1));
            if (!Native950QuestExchange.owns(p, BOOK_W) && p.getInventory().hasFreeSlots())
                p.getInventory().addItem(new Item(BOOK_W, 1));
            p.sendMessage("You find The Harmony of the Runes and The Runes of the Spells of Water.");
            return;
        }
        if (id == ORGAN) { talk.organ(p); return; }
        if (id == BEAM_G || id == BEAM_M || id == BEAM_R) { useBeam(p, id, option); return; }
        if (id == DOOR_RUINS || id == DOOR_RUINS_B) {
            if (Native950QuestExchange.owns(p, KEY_ITEM) || stage(p) >= RUINS) openRuins(p);
            else p.sendMessage("The door is locked. You need the basement key.");
            return;
        }
        if (id == STATUE_CLIMB) {
            if ((questFlags(p) & STATUE) == 0) {
                addFlag(p, STATUE);
                p.sendMessage("You climb behind the statue and push - it topples across the gap!");
            }
            p.setNextWorldTile(STUDY_ROOM);
            if (at(p, ORDER)) advance(p, ORDER, GAP);
            return;
        }
        if (id == CIRCLE_A || id == CIRCLE_B) {
            p.sendMessage("Ariane's circle - lure a vortex here with Magic and keep it inside.");
            ensureStudyVortex(p);
            return;
        }
        if (id == STAIRS_RUINS) {
            p.setNextWorldTile(STUDY_ROOM);
        }
    }

    private void useBeam(Player p, int id, int option) {
        // Ascend / Descend / Top / Bottom
        if (id == BEAM_G) {
            if (option == 2) p.setNextWorldTile(new WorldTile(3104, 3157, 3));
            else p.setNextWorldTile(new WorldTile(3104, 3157, 1));
            return;
        }
        if (id == BEAM_M) {
            if (option == 2) p.setNextWorldTile(new WorldTile(3104, 3157, 2));
            else if (option == 3 || option == 5) p.setNextWorldTile(new WorldTile(3104, 3157, 0));
            else if (option == 4) p.setNextWorldTile(new WorldTile(3104, 3157, 3));
            else p.sendMessage("You stand in the beam.");
            return;
        }
        if (id == BEAM_R) {
            if (option == 2) p.setNextWorldTile(new WorldTile(3104, 3157, 0));
            else p.setNextWorldTile(new WorldTile(3104, 3157, 2));
        }
    }

    private void openRuins(Player p) {
        if (Native950QuestExchange.owns(p, KEY_ITEM)) p.getInventory().deleteItem(KEY_ITEM, 1);
        if (at(p, KEY_GOT)) advance(p, KEY_GOT, RUINS);
        p.setNextWorldTile(GUARDIAN_ROOM);
        p.sendMessage("You unlock the ruins and enter the Chamber of Shrines with Ariane.");
    }

    /** The library mindspike is not in the cache map. It stays on the floor until it is taken. */
    void ensureMindspike(Player p) {
        if (p == null || !at(p, STARTED) || Native950QuestExchange.owns(p, SPIKE_AIR)) return;
        if (World.getObjectWithId(SPIKE_TILE, MIND_SPIKE_OBJ) != null) return;
        World.spawnObject(new WorldObject(MIND_SPIKE_OBJ, 10, 0, SPIKE_TILE.getX(), SPIKE_TILE.getY(), SPIKE_TILE.getPlane()));
    }
    void clearMindspike() {
        WorldObject here = World.getObjectWithId(SPIKE_TILE, MIND_SPIKE_OBJ);
        if (here != null) World.removeObject(here);
    }

    void ensureVortex(Player p) {
        if (stage(p) != STARTED) return;
        if (Native950QuestKills.find(p, this, 0) != null) return;
        Native950NpcCombatProfile profile = Native950QuestKills.catalogProfile(VORTEX);
        if (profile != null) Native950QuestKills.summonBoss(p, this, 0, VORTEX, LIBRARY_VORTEX, profile);
        else Native950QuestKills.summon(p, this, 0, VORTEX, LIBRARY_VORTEX, 0);
    }
    void ensureStudyVortex(Player p) {
        if (stage(p) != GAP) return;
        if (Native950QuestKills.find(p, this, 1) != null) return;
        Native950NpcCombatProfile profile = Native950QuestKills.catalogProfile(VORTEX);
        if (profile != null) Native950QuestKills.summonBoss(p, this, 1, VORTEX, CIRCLE_TILE, profile);
        else Native950QuestKills.summon(p, this, 1, VORTEX, CIRCLE_TILE, 0);
    }

    @Override public boolean acceptsItemOnNpc(Player p, NPC n, int itemId) {
        return valid(p) && n != null && n.getId() == VORTEX && itemId == SPIKE_AIR
                && (at(p, STARTED) || at(p, GAP));
    }
    @Override public void useItemOnNpc(Player p, NPC n, int slot, int itemId) {
        if (n.getId() != VORTEX) return;
        lure(p, n);
    }

    @Override public int damage(Player p, NPC n, int requested, Hit.HitLook look) {
        if (n == null || n.getId() != VORTEX) return requested;
        if (look == Hit.HitLook.MAGIC_DAMAGE || look == Hit.HitLook.UNBLOCKABLE_MAGIC_DAMAGE
                || look == Hit.HitLook.REGULAR_DAMAGE) {
            lure(p, n);
            return Math.max(1, requested);
        }
        return requested;
    }

    /** Step the vortex one tile toward the beam or circle. Attack is the lure. */
    private static void pull(NPC n, WorldTile goal) {
        if (n == null || goal == null || n.getPlane() != goal.getPlane()) return;
        int x = n.getX() + Integer.compare(goal.getX(), n.getX());
        int y = n.getY() + Integer.compare(goal.getY(), n.getY());
        if (x == n.getX() && y == n.getY()) return;
        if (!World.isFloorFree(n.getPlane(), x, y, 1)) return;
        n.setNextWorldTile(new WorldTile(x, y, n.getPlane()));
    }

    private void lure(Player p, NPC n) {
        if (at(p, STARTED)) {
            int hits = attr(p, ATTR_LURE) + 1;
            p.getTemporaryAttributtes().put(ATTR_LURE, hits);
            boolean inBeam = Math.abs(n.getX() - BEAM_TILE.getX()) <= 2
                    && Math.abs(n.getY() - BEAM_TILE.getY()) <= 2 && n.getPlane() == BEAM_TILE.getPlane();
            if (inBeam || near(p, BEAM_TILE, 3) || hits >= 5) {
                Native950QuestKills.retire(p, this, 0);
                p.sendMessage("The vortex is pulled into the power beam and vanishes!");
                advance(p, STARTED, LIBRARY);
                clearMindspike();
                p.getTemporaryAttributtes().remove(ATTR_LURE);
            } else p.sendMessage("Keep casting - lure it into the central beam!");
            return;
        }
        if (at(p, GAP)) {
            n.setNextWorldTile(CIRCLE_TILE);
            if (attr(p, ATTR_HOLD) < 1) p.getTemporaryAttributtes().put(ATTR_HOLD, 1);
            p.sendMessage("The vortex drifts into Ariane's circle...");
        }
    }

    @Override public void playerTick(Player p) {
        if (!valid(p)) return;
        if (at(p, STARTED)) {
            ensureMindspike(p);
            if (near(p, SPIKE_TILE, 18) || near(p, BEAM_TILE, 18)) ensureVortex(p);
            return;
        }
        if (!at(p, GAP)) return;
        NPC v = Native950QuestKills.find(p, this, 1);
        if (v == null) { ensureStudyVortex(p); return; }
        boolean in = Math.abs(v.getX() - CIRCLE_TILE.getX()) <= 1 && Math.abs(v.getY() - CIRCLE_TILE.getY()) <= 1;
        int hold = attr(p, ATTR_HOLD);
        if (in) {
            hold++;
            p.getTemporaryAttributtes().put(ATTR_HOLD, hold);
            if (hold % 10 == 0) p.sendMessage("Ariane studies the vortex... (" + Math.min(100, hold * 2) + "%)");
            if (hold >= 50) {
                Native950QuestKills.retire(p, this, 1);
                p.getTemporaryAttributtes().remove(ATTR_HOLD);
                p.sendMessage("Ariane finishes her examination. The vortices are soul fragments!");
                advance(p, GAP, STUDY);
                talk.arianeAfterStudy(p);
            }
        } else if (hold > 0) {
            p.getTemporaryAttributtes().put(ATTR_HOLD, Math.max(0, hold - 2));
        }
    }

    private static int attr(Player p, String key) {
        Object o = p.getTemporaryAttributtes().get(key);
        return o instanceof Integer ? (Integer) o : 0;
    }
    private static boolean near(Player p, WorldTile t, int r) {
        return Math.abs(p.getX() - t.getX()) <= r && Math.abs(p.getY() - t.getY()) <= r && p.getPlane() == t.getPlane();
    }

    @Override public boolean handlesItem(Player p, int id, String option) {
        if (!valid(p)) return false;
        if ((id == BOOK_H || id == BOOK_W) && ("Read".equalsIgnoreCase(option) || "View diagram".equalsIgnoreCase(option)))
            return true;
        if (id == LAMP && "Rub".equalsIgnoreCase(option)) return stage(p) >= COMPLETE;
        if (id == SPIKE_AIR && "Change element".equalsIgnoreCase(option)) return true;
        return false;
    }
    @Override public void useInventory(Player p, int slot, int id, String option) {
        if (id == BOOK_H) {
            p.sendMessage("The book links Magic to musical harmony - notes mapped to runes.");
            addFlag(p, READ_H);
            if (flag(p, BOOKS_ALL) && at(p, HINT)) advance(p, HINT, BOOKS);
            else if (flag(p, BOOKS_ALL) && stage(p) < BOOKS && stage(p) >= HINT) set(p, BOOKS, questFlags(p));
            return;
        }
        if (id == BOOK_W) {
            p.sendMessage("Water Surge's rune diagram suggests a melody on the tower organ.");
            addFlag(p, READ_W);
            if ((questFlags(p) & BOOKS_ALL) == BOOKS_ALL) {
                if (at(p, HINT)) advance(p, HINT, BOOKS);
                else if (stage(p) >= HINT && stage(p) < BOOKS) set(p, BOOKS, questFlags(p));
            }
            return;
        }
        if (id == LAMP) {
            if (p.isXpLocked()) { p.sendMessage("Your experience is locked, so the lamp stays unrubbed."); return; }
            boolean done = Native950QuestExchange.exchangeSlot(p, slot, id, new Item[0], () -> 0,
                    () -> !p.isXpLocked(),
                    () -> {
                        p.getSkills().addNative950RewardXp(Skills.MAGIC, 250);
                        p.getSkills().addNative950RewardXp(Skills.RUNECRAFTING, 250);
                    });
            if (done) p.sendMessage("The lamp grants 250 Magic XP and 250 Runecrafting XP.");
            return;
        }
        if (id == SPIKE_AIR) p.sendMessage("The mindspike hums with air magic.");
    }

    @Override public boolean start(Player p) {
        if (!super.start(p)) return false;
        p.sendMessage("A magical vortex attacks the library! Take a mindspike and lure it into the beam.");
        ensureMindspike(p);
        ensureVortex(p);
        return true;
    }

    void giveKey(Player p) {
        if (!p.getInventory().hasFreeSlots() && !Native950QuestExchange.owns(p, KEY_ITEM)) {
            p.sendMessage("You need inventory space for the key.");
            return;
        }
        if (!Native950QuestExchange.owns(p, KEY_ITEM)) p.getInventory().addItem(new Item(KEY_ITEM, 1));
        if (at(p, BOOKS)) advance(p, BOOKS, KEY_GOT);
        p.sendMessage("A Wizards' Tower basement key appears from the organ!");
    }

    void bumpDistract(Player p) {
        if (!at(p, STUDY)) return;
        int n = distract(questFlags(p)) + 1;
        setFlags(p, withDistract(questFlags(p), Math.min(3, n)));
        if (n == 1) p.sendMessage("Sedridor scowls as the organ interrupts the Icyenic Purge.");
        else if (n == 2) p.sendMessage("Ariane prepares her enchantment in the ruins...");
        else if (n >= 3) {
            p.sendMessage("Ariane seals the vortices. Sedridor's ritual collapses in confusion.");
            if (at(p, STUDY)) set(p, DELAY, questFlags(p));
        }
    }

    @Override public void onLogin(Player p) {
        int s = stage(p);
        if (at(p, STARTED)) {
            ensureMindspike(p);
            ensureVortex(p);
        }
        if (s >= STARTED && s < COMPLETE) refreshGuide(p);
    }
    @Override public void onLogout(Player p) {
        Native950QuestKills.retire(p, this, 0);
        Native950QuestKills.retire(p, this, 1);
        Native950QuestGuide.clearIfOwned(p, KEY);
    }

    @Override protected Native950QuestGuide.Target guideTarget(Player p) {
        int s = stage(p), f = questFlags(p);
        switch (s) {
            case STARTED:
                if (!Native950QuestExchange.owns(p, SPIKE_AIR))
                    return Native950QuestGuide.Target.tile(SPIKE_TILE, "Take the Tower mindspike on the library floor.");
                return Native950QuestGuide.Target.tile(BEAM_TILE, "Lure the vortex into the Wizards' Tower beam with Magic.");
            case LIBRARY:
                return Native950QuestGuide.Target.npc(BRIDGE, "Talk to Ariane on the bridge.", ARIANE);
            case INVESTIGATE:
                if ((f & Q_TRAIBORN) == 0)
                    return Native950QuestGuide.Target.npc(TRAIBORN_TILE, "Ask Wizard Traiborn about anything unusual.", TRAIBORN);
                if ((f & Q_SEDRIDOR) == 0)
                    return Native950QuestGuide.Target.npc(SEDRIDOR_TILE, "Ask Archmage Sedridor about anything unusual.", SEDRIDOR);
                if ((f & Q_ELLARON) == 0)
                    return Native950QuestGuide.Target.npc(ELLARON_TILE, "Ask Wizard Ellaron about anything unusual.", ELLARON);
                return Native950QuestGuide.Target.npc(BRIDGE, "Tell Ariane what the wizards said.", ARIANE);
            case REPORTED:
                return Native950QuestGuide.Target.npc(ELLARON_TILE, "Ask Ellaron how to enter the old tower ruins.", ELLARON);
            case HINT:
            case BOOKS:
                if ((f & READ_H) == 0 || (f & READ_W) == 0)
                    return Native950QuestGuide.Target.object(ELLARON_TILE, BOOKCASE, "Read Ellaron's books in the eastern bookcase.");
                return Native950QuestGuide.Target.object(ORGAN_TILE, ORGAN, "Play the organ sequence for the basement key.");
            case KEY_GOT:
                return Native950QuestGuide.Target.npc(RUINS_DOOR, "Meet Ariane at the ruins entrance.", ARIANE);
            case RUINS:
                return Native950QuestGuide.Target.npc(GUARDIAN_ROOM, "Take the rune guardian's apprenticeship test.", GUARDIAN);
            case ORDER:
                return Native950QuestGuide.Target.object(GUARDIAN_ROOM, STATUE_CLIMB, "Climb behind the statue and push it down.");
            case GAP:
                return Native950QuestGuide.Target.tile(CIRCLE_TILE, "Lure a vortex into Ariane's circle.");
            case STUDY:
                return Native950QuestGuide.Target.object(ORGAN_TILE, ORGAN, "Distract Sedridor by playing the organ.");
            case DELAY:
                return Native950QuestGuide.Target.npc(ARIANE_EXIT, "Talk to Ariane outside the ruins.", ARIANE);
            default:
                return null;
        }
    }
}
