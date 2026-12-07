package com.rs.game.player.client;

import com.rs.cache.loaders.ItemDefinitions;
import com.rs.cache.loaders.NPCDefinitions;
import com.rs.cache.loaders.ObjectDefinitions;
import com.rs.game.ForceMovement;
import com.rs.game.ForceTalk;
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

import static com.rs.game.player.client.Native950QuestScript.*;

/**
 * Myths of the White Lands (catalogue key 148, definition 74, varbit 13876: started 5, completed 60). RS3 wiki
 * Quick guide and Transcript, read 29 Oct 2026. Free to play, 2 quest points.
 *
 * <p><b>Stages</b> of varbit 13876. SNOW may be skipped: the cave entrance promotes STARTED straight to CAVE.
 * <pre>
 *  5 STARTED   accepted from Explorer Jack; the phrase is Ectosum glissendo
 * 10 SNOW      Wizard Isidor has teleported the player to the Land of Snow
 * 20 CAVE      entered the ice caves
 * 30 LOOSE     the yeti has roared at least once; stone blocks can be pushed
 * 40 FAINT     shouted into the pipe; the yeti is unconscious
 * 45 STONES    picked up the stones (14597)
 * 50 ENCHANTED the snow imps exchanged them for enchanted stones (14598)
 * 60 COMPLETE
 * </pre>
 * <b>Flags</b> (quest bits; {@link Native950QuestRewards#DELIVERED} stays the framework's):
 * CRAFT_XP 1, AGI_XP 2, WC_XP 4, BLOCK1_SET 8, BLOCK2_SET 16, PIPE_STUDY 32, COINS_CLAIMED 64, TRUTH_TOLD 128,
 * scream-try count in bits 8-9 (0-3), CLIMBED 1024 (roots climbed, so the agility carving can be studied).
 *
 * <p><b>Approximations.</b> Stone blocks, the pipe, the two clearable walls, the stones pile and a yeti scenery
 * object are not on the map; they are spawned once the cave region is loaded. Blocks are shared world objects and
 * relocate immediately when pushed (the player slide uses {@link ForceMovement}). The north wall has no gap, so the
 * two tiles beside the niches are unclipped while both blocks are seated and clipped again if a block leaves.
 * 2020,5705 is clipped, so the yeti's knock-back lands on 2021,5705. Logout inside a cave room saves the player on
 * that room's west-archway arrival; Exit-room does the same. The 5,000 coins are the next talk after the player has
 * left Explorer Jack or logged out, rather than a timed wait. Unenchanted stones refuse a teleport out of the snow.
 */
final class Native950QMythsOfTheWhiteLands extends Native950QuestBase {
    static final int KEY = 148, DEFINITION = 74, QUEST_VARBIT = 13876;
    static final int STARTED = 5, SNOW = 10, CAVE = 20, LOOSE = 30, FAINT = 40, STONES = 45, ENCHANTED = 50, COMPLETE = 60;

    static final int CRAFT_XP = 1, AGI_XP = 2, WC_XP = 4, BLOCK1_SET = 8, BLOCK2_SET = 16, PIPE_STUDY = 32, COINS_CLAIMED = 64, TRUTH_TOLD = 128;
    static final int SCREAM_SHIFT = 8, SCREAM_MASK = 3 << SCREAM_SHIFT, CLIMBED = 1 << 10;
    static final int PROGRESS = CRAFT_XP | AGI_XP | WC_XP | BLOCK1_SET | BLOCK2_SET | PIPE_STUDY | SCREAM_MASK | CLIMBED;
    static final int ALL_FLAGS = PROGRESS | COINS_CLAIMED | TRUTH_TOLD;

    static final int JACK = 7969, ISIDOR = 16175, YETI = 8515, MARVIN = 8536, MARIUS = 8537, BENNY = 8538;
    static final int STONES_ITEM = 14597, ENCHANTED_ITEM = 14598, LAMP = 13446, COINS = 995;
    static final int CRAFT_LEVEL = 30, AGI_LEVEL = 55, WC_LEVEL = 80;
    static final int CRAFT_AWARD = 2000, AGI_AWARD = 10000, WC_AWARD = 20000;
    static final String PHRASE = "Ectosum glissendo";

    static final int BLOCK = 41664, CAVE_ENTRANCE = 41665, CREVICE_A = 41667, CREVICE_B = 41668, CREVICE_C = 41669, CREVICE_D = 41670;
    static final int ARCHWAY = 41671, STUDY = 41672, CLEAR_CRAFT = 41673, CARVING = 41675, CLEAR_WC = 41676, PIPE = 41679, PORTAL = 41681;
    static final int STONES_PILE = 41683, ROOTS = 41684, YETI_OBJECT = 41685;

    static final WorldTile JACK_TILE = new WorldTile(3204, 3241, 0), ISIDOR_TILE = new WorldTile(3093, 3156, 1);
    static final WorldTile LANDING = new WorldTile(2074, 5795, 0), PORTAL_RETURN = new WorldTile(3104, 3158, 1);
    static final WorldTile CAVE_IN = new WorldTile(1986, 5705, 0), CAVE_OUT = new WorldTile(2092, 5794, 0);
    static final WorldTile KNOCKBACK = new WorldTile(2021, 5705, 0), YETI_ROOM = new WorldTile(2034, 5705, 0);
    static final WorldTile ROOM1 = new WorldTile(1986, 5705, 0), ROOM2 = new WorldTile(2002, 5705, 0), ROOM3 = new WorldTile(2018, 5705, 0);
    static final WorldTile UPPER1 = new WorldTile(1986, 5718, 0), UPPER2 = new WorldTile(2002, 5719, 0), UPPER3 = new WorldTile(2017, 5726, 0);

    static final WorldTile BLOCK1_START = new WorldTile(2023, 5706, 0), BLOCK2_START = new WorldTile(2028, 5706, 0);
    static final WorldTile NICHE1 = new WorldTile(2021, 5710, 0), NICHE2 = new WorldTile(2027, 5710, 0);
    static final WorldTile[] BRIDGE = {new WorldTile(2022, 5711, 0), new WorldTile(2022, 5712, 0), new WorldTile(2028, 5711, 0), new WorldTile(2028, 5712, 0)};
    // Crafting clear = second cavern south wall; WC clear = upper platform south of the eastern crevice (wiki).
    static final WorldTile PIPE_TILE = new WorldTile(2033, 5724, 0), CRAFT_TILE = new WorldTile(2008, 5697, 0), WC_TILE = new WorldTile(2016, 5724, 0);
    static final WorldTile PILE_TILE = new WorldTile(2038, 5708, 0), YETI_TILE = new WorldTile(2040, 5708, 0), YETI_SCENERY = new WorldTile(2042, 5707, 0);
    static final WorldTile ROOTS_TILE = new WorldTile(2044, 5697, 0), CARVING_TILE = new WorldTile(2042, 5696, 0);
    static final WorldTile STUDY_PIPE = new WorldTile(2032, 5723, 0), STUDY_OTHER = new WorldTile(2016, 5723, 0);
    static final WorldTile CAVE_MOUTH = new WorldTile(2094, 5795, 0), PORTAL_TILE = new WorldTile(2070, 5803, 0);
    static final WorldTile SIDE_DROP = new WorldTile(2034, 5708, 0);
    static final WorldTile PLANE_UP_A = new WorldTile(2001, 5724, 1), PLANE_DOWN_A = new WorldTile(1998, 5726, 0);
    static final WorldTile PLANE_UP_C = new WorldTile(2017, 5724, 1), PLANE_DOWN_D = new WorldTile(2017, 5726, 0);

    static final WorldTile MARVIN_TILE = new WorldTile(2091, 5794, 0), MARIUS_TILE = new WorldTile(2090, 5795, 0), BENNY_TILE = new WorldTile(2092, 5796, 0);

    private static final String SLIDE = "motwl-slide", WAIT = "motwl-wait", ANCHOR = "motwl-anchor", REPILE = "motwl-repile", MEET = "motwl-meet";
    private static final int[] ORTHO = {0, 1, 1, 0, 0, -1, -1, 0};

    private static final List<Native950QuestSpawns.Spawn> SPAWNS;
    static {
        List<Native950QuestSpawns.Spawn> rows = new ArrayList<Native950QuestSpawns.Spawn>();
        rows.add(Native950QuestSpawns.at(YETI, YETI_TILE.getX(), YETI_TILE.getY(), 0)
                .shownTo((v, n) -> module() != null && module().valid(v) && module().stage(v) >= CAVE && module().stage(v) <= FAINT));
        rows.add(Native950QuestSpawns.at(MARVIN, MARVIN_TILE.getX(), MARVIN_TILE.getY(), 0)
                .shownTo((v, n) -> module() != null && module().impsShown(v)));
        rows.add(Native950QuestSpawns.at(MARIUS, MARIUS_TILE.getX(), MARIUS_TILE.getY(), 0)
                .shownTo((v, n) -> module() != null && module().impsShown(v)));
        rows.add(Native950QuestSpawns.at(BENNY, BENNY_TILE.getX(), BENNY_TILE.getY(), 0)
                .shownTo((v, n) -> module() != null && module().impsShown(v)));
        SPAWNS = Collections.unmodifiableList(rows);
    }

    static final Native950QuestRewards.Reward REWARD = Native950QuestRewards.Reward.of(new Item(LAMP, 1));

    private static WorldTile block1 = new WorldTile(BLOCK1_START), block2 = new WorldTile(BLOCK2_START);
    private static boolean bridgeOpen, pileHidden;

    final Native950QMythsOfTheWhiteLandsDialogue talk = new Native950QMythsOfTheWhiteLandsDialogue(this);

    Native950QMythsOfTheWhiteLands() { super(KEY, DEFINITION, "Myths of the White Lands"); }

    static Native950QMythsOfTheWhiteLands module() {
        Object m = Native950QuestRegistry.implementation(KEY);
        return m instanceof Native950QMythsOfTheWhiteLands ? (Native950QMythsOfTheWhiteLands) m : null;
    }

    static int screamTries(int flags) { return (flags & SCREAM_MASK) >>> SCREAM_SHIFT; }

    // ================================================================= state
    @Override protected boolean legal(int stage, int flags) {
        if (stage == 0) return flags == 0;
        if (screamTries(flags) > 3) return false;
        // STARTED/SNOW: only scream bits are impossible here; keep empty until the caves.
        if (stage == STARTED || stage == SNOW) return flags == 0;
        // From CAVE onward the optional-XP / climb / pipe / scream / block bits may appear (wiki mid-cave clears).
        if (stage == CAVE || stage == LOOSE || stage == FAINT || stage == STONES || stage == ENCHANTED)
            return (flags & ~PROGRESS) == 0;
        if (stage >= COMPLETE) return (flags & ~ALL_FLAGS) == 0;
        return false;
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
                lines.add("Explorer Jack wants the precious stones from the Land of Snow.");
                lines.add("Remind Wizard Isidor, in the Wizards' Tower, of the phrase '" + PHRASE + "'.");
                break;
            case SNOW:
                lines.add("Isidor sent me to the Land of Snow. I should squeeze into the ice cave.");
                break;
            case CAVE:
                lines.add("I am in the ice caves. The floors are slick. A yeti guards the last room.");
                break;
            case LOOSE:
                lines.add("The yeti's roar threw me out. I cannot walk in through the main archway.");
                lines.add("Stone blocks can be pushed into the gaps on the north ledge.");
                if ((flags & PIPE_STUDY) != 0) lines.add("An etching shows someone shouting into a pipe. I should shout into it.");
                else if ((flags & (BLOCK1_SET | BLOCK2_SET)) == (BLOCK1_SET | BLOCK2_SET)) lines.add("The blocks are lodged. I can squeeze through the crevices above.");
                break;
            case FAINT:
                lines.add("The pipe's shout knocked the yeti out. I can pick up the stones.");
                break;
            case STONES:
                lines.add("I have the stones. I should leave the cave; snow imps were mixed up in this.");
                if ((flags & (CRAFT_XP | AGI_XP | WC_XP)) != (CRAFT_XP | AGI_XP | WC_XP))
                    lines.add("Hidden wisdom remains for Crafting, Agility and Woodcutting.");
                break;
            case ENCHANTED:
                lines.add("The imps enchanted the stones. They are yeti dung. I should take them to Explorer Jack.");
                break;
            default:
                break;
        }
        return lines;
    }

    @Override protected String owedLine(Player p) { return "Make room in your backpack, then claim the antique lamp from Explorer Jack."; }
    @Override public int[] completedState() { return new int[]{COMPLETE, Native950QuestRewards.DELIVERED}; }
    @Override public WorldTile devTile() { return new WorldTile(JACK_TILE); }
    @Override public List<Native950QuestSpawns.Spawn> spawns() { return SPAWNS; }

    boolean impsShown(Player p) { return valid(p) && stage(p) == STONES; }

    // ================================================================= verify
    @Override protected void verifyMore(Native950QuestCatalog.Quest q) {
        if (!varbit() || variable() != QUEST_VARBIT || started() != STARTED || completed() != COMPLETE)
            throw new IllegalStateException("Myths of the White Lands state var changed");
        if (q.members || q.points != 2 || !q.skills.isEmpty()) throw new IllegalStateException("Myths of the White Lands requirements changed");
        if (!"500 XP lamp".equals(q.text(7818))) throw new IllegalStateException("Myths reward text 7818 changed: " + q.text(7818));
        if (!"The opportunity to discover hidden wisdom (requires 30 Crafting, 55 Agility, 80 Woodcutting)".equals(q.text(7823)))
            throw new IllegalStateException("Myths reward text 7823 changed: " + q.text(7823));
        npc(JACK, "Explorer Jack", "Talk to", 0);
        npc(JACK, "Explorer Jack", "Claim-rewards", 2);
        npc(ISIDOR, "Wizard Isidor", "Talk to", 0);
        npc(YETI, "Yeti", null, 0);
        npc(MARVIN, "Snow imp", "Talk to", 0);
        npc(MARIUS, "Snow imp", "Check", 0);
        npc(MARIUS, "Snow imp", "Talk to", 2);
        npc(BENNY, "Snow imp", "Talk to", 0);
        pinItem(STONES_ITEM, "Stones", null, "Destroy");
        pinItem(ENCHANTED_ITEM, "Enchanted stones", null, "Destroy");
        ItemDefinitions lamp = ItemDefinitions.getItemDefinitions(LAMP);
        if (!"Antique lamp".equals(lamp.getName()) || lamp.inventoryOptions == null || !"Rub".equals(lamp.inventoryOptions[0]))
            throw new IllegalStateException("Antique lamp 13446 changed");
        if (lamp.getCSOpcode(58, 0) != 5000 || lamp.getCSOpcode(124, 0) != 1)
            throw new IllegalStateException("Antique lamp 13446 params changed");
        pinObject(BLOCK, "Stone block", null);
        pinObject(CAVE_ENTRANCE, "Cave entrance", "Squeeze-through");
        pinObject(CREVICE_A, "Crevice", "Squeeze-through");
        pinObject(CREVICE_B, "Crevice", "Squeeze-through");
        pinObject(CREVICE_C, "Crevice", "Squeeze-through");
        pinObject(CREVICE_D, "Crevice", "Squeeze-through");
        pinObject(ARCHWAY, "Archway", "Exit-room");
        ObjectDefinitions arch = ObjectDefinitions.getObjectDefinitions(ARCHWAY);
        if (arch.options == null || arch.options.length < 2 || !"Exit-cave".equals(arch.options[1]))
            throw new IllegalStateException("Archway Exit-cave changed");
        pinObject(STUDY, "Wall", "Study");
        pinObject(CLEAR_CRAFT, "Wall", "Clear");
        pinObject(CARVING, "Wall", "Study");
        pinObject(CLEAR_WC, "Wall", "Clear");
        pinObject(PIPE, "Pipe", "Shout-in");
        pinObject(PORTAL, "Portal", "Exit");
        pinObject(STONES_PILE, "Stones", "Pick-up");
        pinObject(ROOTS, "Roots", "Climb");
    }

    private static void npc(int id, String name, String opt, int index) {
        NPCDefinitions d = NPCDefinitions.getNPCDefinitions(id);
        if (!name.equals(d.name) || d.menuOptions == null || index >= d.menuOptions.length) throw new IllegalStateException("NPC " + id + " changed");
        if (opt == null) { if (d.menuOptions[index] != null) throw new IllegalStateException("NPC " + id + " option changed"); }
        else if (!opt.equals(d.menuOptions[index])) throw new IllegalStateException("NPC " + id + " option changed: " + d.menuOptions[index]);
    }
    private static void pinItem(int id, String name, String first, String destroy) {
        ItemDefinitions d = ItemDefinitions.getItemDefinitions(id);
        if (!name.equals(d.getName()) || d.inventoryOptions == null) throw new IllegalStateException("Item " + id + " changed");
        if (first != null && !first.equals(d.inventoryOptions[0])) throw new IllegalStateException("Item " + id + " option");
        if (destroy != null && (d.inventoryOptions.length < 5 || !destroy.equals(d.inventoryOptions[4])))
            throw new IllegalStateException("Item " + id + " destroy option");
    }
    private static void pinObject(int id, String name, String opt) {
        ObjectDefinitions d = ObjectDefinitions.getObjectDefinitions(id);
        if (!name.equals(d.name)) throw new IllegalStateException("Object " + id + " name");
        if (opt == null) { if (d.options != null && d.options[0] != null) throw new IllegalStateException("Object " + id + " gained an option"); }
        else if (d.options == null || !opt.equals(d.options[0])) throw new IllegalStateException("Object " + id + " option");
    }

    // ================================================================= ids
    @Override public int[] npcIds() { return new int[]{JACK, ISIDOR, YETI, MARVIN, MARIUS, BENNY}; }
    @Override public int[] objectIds() {
        return new int[]{BLOCK, CAVE_ENTRANCE, CREVICE_A, CREVICE_B, CREVICE_C, CREVICE_D, ARCHWAY, STUDY, CLEAR_CRAFT, CARVING, CLEAR_WC, PIPE, PORTAL, STONES_PILE, ROOTS, YETI_OBJECT};
    }
    @Override public int[] itemIds() { return new int[]{STONES_ITEM, ENCHANTED_ITEM, LAMP}; }

    static boolean jack(NPC n) { return n != null && n.getId() == JACK && n.withinDistance(JACK_TILE, 8); }
    static boolean isidor(NPC n) { return n != null && n.getId() == ISIDOR && n.withinDistance(ISIDOR_TILE, 8); }
    static boolean imp(NPC n) {
        if (n == null) return false;
        if (n.getId() == MARVIN) return n.withinDistance(MARVIN_TILE, 8);
        if (n.getId() == MARIUS) return n.withinDistance(MARIUS_TILE, 8);
        return n.getId() == BENNY && n.withinDistance(BENNY_TILE, 8);
    }

    // ================================================================= NPCs
    @Override public String topic(Player p, NPC n) { return jack(n) || isidor(n) ? "Myths of the White Lands" : null; }

    @Override public boolean handlesNpc(Player p, NPC n, int option) {
        if (n == null || p == null) return false;
        String label = n.getNative950MenuOption(option);
        if (jack(n) && option == 1 && "Talk to".equalsIgnoreCase(label)) return true;
        if (jack(n) && option == 3 && "Claim-rewards".equalsIgnoreCase(label)) return valid(p) && stage(p) >= COMPLETE;
        if (isidor(n) && option == 1 && "Talk to".equalsIgnoreCase(label)) return true;
        if (imp(n) && ("Talk to".equalsIgnoreCase(label) || "Check".equalsIgnoreCase(label))) return valid(p) && stage(p) == STONES;
        return false;
    }

    @Override public void interactNpc(Player p, NPC n, int option) {
        if (!handlesNpc(p, n, option) || !Native950QuestReach.nearNpc(p, n)) return;
        verifyCacheBindings();
        Native950FaceLock.lock(p, n);
        if (jack(n)) talk.jack(p, n);
        else if (isidor(n)) talk.isidor(p, n);
        else if (imp(n)) talk.imps(p, n);
    }

    // ================================================================= objects
    @Override public boolean acceptsObject(Player p, WorldObject o, int option) {
        if (o == null || p == null || option < 1 || option > 5) return false;
        int id = o.getId();
        if (id == BLOCK) return blockIndex(o) >= 0;
        if (id == ARCHWAY) return archway(o) && (option == 1 || option == 2);
        if (id == CAVE_ENTRANCE) return option == 1 && o.matches(CAVE_MOUTH);
        if (id == PORTAL) return option == 1 && o.matches(PORTAL_TILE);
        if (id == CREVICE_A || id == CREVICE_B || id == CREVICE_C || id == CREVICE_D) return option == 1 && creviceAt(o) != null;
        if (id == STUDY || id == CARVING) return option == 1 && (o.matches(STUDY_PIPE) || o.matches(STUDY_OTHER) || o.matches(CARVING_TILE));
        if (id == CLEAR_CRAFT) return option == 1 && o.matches(CRAFT_TILE);
        if (id == CLEAR_WC) return option == 1 && o.matches(WC_TILE);
        if (id == PIPE) return option == 1 && o.matches(PIPE_TILE);
        if (id == ROOTS) return option == 1 && o.matches(ROOTS_TILE);
        if (id == STONES_PILE) return option == 1 && o.matches(PILE_TILE);
        return false;
    }

    @Override public WorldTile approach(Player p, WorldObject o, int option) {
        if (o == null || p == null) return null;
        if (World.isFloorFree(o.getPlane(), o.getX(), o.getY(), 1) && o.getId() != BLOCK) return null;
        WorldTile best = null;
        int bestD = Integer.MAX_VALUE;
        for (int i = 0; i < ORTHO.length; i += 2) {
            int x = o.getX() + ORTHO[i], y = o.getY() + ORTHO[i + 1];
            if (!World.isFloorFree(o.getPlane(), x, y, 1)) continue;
            int d = Math.abs(p.getX() - x) + Math.abs(p.getY() - y);
            if (d < bestD) { bestD = d; best = new WorldTile(x, y, o.getPlane()); }
        }
        return best;
    }

    @Override public void useObject(Player p, WorldObject o, int option) {
        if (!acceptsObject(p, o, option) || !Native950QuestReach.ready(p) || p.getPlane() != o.getPlane() || !p.withinDistance(o, 2)) return;
        verifyCacheBindings();
        int id = o.getId();
        if (id == BLOCK) { pushFromClick(p, blockIndex(o)); return; }
        if (id == ARCHWAY) { if (option == 2) leaveCave(p); else exitRoom(p, o); return; }
        if (id == CAVE_ENTRANCE) { enterCave(p); return; }
        if (id == PORTAL) { leaveSnow(p); return; }
        if (id == CREVICE_A || id == CREVICE_B || id == CREVICE_C || id == CREVICE_D) { squeeze(p, o); return; }
        if (id == PIPE) { shout(p); return; }
        if (id == STUDY || id == CARVING) { study(p, o); return; }
        if (id == CLEAR_CRAFT) { clearWall(p, Skills.CRAFTING, CRAFT_LEVEL, CRAFT_AWARD, CRAFT_XP, "Crafting"); return; }
        if (id == CLEAR_WC) { clearWall(p, Skills.WOODCUTTING, WC_LEVEL, WC_AWARD, WC_XP, "Woodcutting"); return; }
        if (id == ROOTS) { climb(p); return; }
        if (id == STONES_PILE) pickUp(p);
    }

    @Override public boolean handlesItem(Player p, int id, String option) {
        return id == LAMP && "Rub".equalsIgnoreCase(option) && Native950QuestExchange.owns(p, LAMP);
    }

    @Override public void useInventory(Player p, int slot, int id, String option) {
        if (!handlesItem(p, id, option)) return;
        verifyCacheBindings();
        Native950QMythsOfTheWhiteLandsLamp.rub(this, p, slot);
    }

    // ================================================================= movement
    @Override public void afterMovement(Player p, int fromX, int fromY, int fromPlane) {
        if (p == null || p.getTemporaryAttributtes().get(SLIDE) != null) return;
        if (inSnow(p) || inCave(p)) p.getTemporaryAttributtes().put(ANCHOR, new WorldTile(p));
        if (valid(p) && stage(p) >= COMPLETE && (questFlags(p) & COINS_CLAIMED) == 0 && !p.withinDistance(JACK_TILE, 20))
            p.getTemporaryAttributtes().remove(WAIT);
        if (!Native950QuestReach.ready(p) || Native950QuestScene.active(p) || p.isLocked()) return;
        if (fromPlane != p.getPlane()) return;
        int dx = Integer.signum(p.getX() - fromX), dy = Integer.signum(p.getY() - fromY);
        if ((dx == 0 && dy == 0) || Math.abs(p.getX() - fromX) > 1 || Math.abs(p.getY() - fromY) > 1) return;
        WorldTile from = new WorldTile(fromX, fromY, fromPlane);
        if (!ice(from) || !ice(p)) return;
        if (roarLine(p, from, new WorldTile(p))) { roar(p); return; }
        slide(p, dx, dy);
    }

    @Override public void afterTeleport(Player p, int type) {
        if (p == null || !Native950QuestExchange.ordinaryHeld(p, STONES_ITEM, 1)) return;
        Object anchor = p.getTemporaryAttributtes().get(ANCHOR);
        if (!(anchor instanceof WorldTile) || ice(p) || p.getTemporaryAttributtes().get(SLIDE) != null) return;
        p.sendMessage("The stones refuse to leave the Land of Snow. You are dragged back.");
        p.getTemporaryAttributtes().put(SLIDE, Boolean.TRUE);
        try { p.setNextWorldTile(new WorldTile((WorldTile) anchor)); }
        finally { p.getTemporaryAttributtes().remove(SLIDE); }
    }

    @Override public void onLogin(Player p) {
        ensureWorld();
        WorldTile door = entrance(p);
        if (door != null && !door.matches(p)) {
            p.getTemporaryAttributtes().put(SLIDE, Boolean.TRUE);
            try { p.setNextWorldTile(new WorldTile(door)); }
            finally { p.getTemporaryAttributtes().remove(SLIDE); }
        }
        int s = stage(p);
        if (s >= STARTED && s < COMPLETE) refreshGuide(p);
    }

    @Override public void onLogout(Player p) {
        if (p == null) return;
        p.getTemporaryAttributtes().remove(WAIT);
        WorldTile door = entrance(p);
        if (door != null && !door.matches(p)) p.setLocation(door);
        Native950QuestGuide.clearIfOwned(p, KEY);
    }

    @Override protected Native950QuestGuide.Target guideTarget(Player p) {
        int s = stage(p), f = questFlags(p);
        switch (s) {
            case STARTED:
                return Native950QuestGuide.Target.npc(ISIDOR_TILE,
                        "Remind Wizard Isidor of the phrase \"" + PHRASE + "\".", ISIDOR);
            case SNOW:
                return Native950QuestGuide.Target.object(CAVE_MOUTH, CAVE_ENTRANCE, "Squeeze into the ice cave entrance.");
            case CAVE:
                return Native950QuestGuide.Target.npc(YETI_TILE, "Reach the yeti at the end of the ice caves.", YETI);
            case LOOSE:
                if ((f & PIPE_STUDY) != 0)
                    return Native950QuestGuide.Target.object(PIPE_TILE, PIPE, "Shout into the pipe to knock out the yeti.");
                if ((f & (BLOCK1_SET | BLOCK2_SET)) != (BLOCK1_SET | BLOCK2_SET))
                    return Native950QuestGuide.Target.object(BLOCK1_START, BLOCK, "Push the stone blocks into the north ledge gaps.");
                return Native950QuestGuide.Target.object(ROOTS_TILE, ROOTS, "Climb through the crevices above the lodged blocks.");
            case FAINT:
                return Native950QuestGuide.Target.object(PILE_TILE, STONES_PILE, "Pick up the precious stones.");
            case STONES:
                if (impsShown(p))
                    return Native950QuestGuide.Target.npc(MARVIN_TILE, "Talk to the snow imps by the cave exit.", MARVIN, MARIUS, BENNY);
                return Native950QuestGuide.Target.tile(CAVE_OUT, "Leave the ice cave with the stones.");
            case ENCHANTED:
                return Native950QuestGuide.Target.npc(JACK_TILE, "Take the enchanted stones to Explorer Jack in Lumbridge.", JACK);
            default:
                return null;
        }
    }

    @Override public void worldTick() { ensureWorld(); }

    @Override public void playerTick(Player p) {
        if (p == null || !valid(p)) return;
        if (stage(p) == ENCHANTED && !Native950QuestExchange.owns(p, ENCHANTED_ITEM) && !Native950QuestExchange.owns(p, STONES_ITEM)) {
            set(p, FAINT, questFlags(p) & PROGRESS);
            if (p.getTemporaryAttributtes().put(REPILE, Boolean.TRUE) == null)
                p.sendMessage("The stones are gone. The yeti is still unconscious, so you can fetch them again.");
        }
        if (needsPile(p)) pileHidden = false;
        if (p.getTemporaryAttributtes().get(MEET) != null && stage(p) == STONES && p.withinDistance(CAVE_OUT, 4)
                && Native950QuestExchange.ordinaryHeld(p, STONES_ITEM, 1)) {
            p.getTemporaryAttributtes().remove(MEET);
            talk.imps(p, null);
        }
    }

    // ================================================================= travel
    void toSnow(Player p) {
        if (!valid(p) || stage(p) < STARTED) { p.sendMessage("Wizard Isidor does not recognise that phrase."); return; }
        if (stage(p) == STARTED) set(p, SNOW, 0);
        launch(p, LANDING, forceDirection(0, 1));
        p.sendMessage("The wizard's spell drops you in the Land of Snow.");
    }

    private void enterCave(Player p) {
        if (!valid(p) || stage(p) < STARTED) { p.sendMessage("The crevice looks dark. You have no reason to squeeze through."); return; }
        if (stage(p) < CAVE) set(p, CAVE, 0);
        launch(p, CAVE_IN, ForceMovement.WEST);
        p.sendMessage("You squeeze through into the ice caves.");
    }

    private void leaveCave(Player p) {
        launch(p, CAVE_OUT, ForceMovement.WEST);
        p.sendMessage("You squeeze out of the ice caves.");
        if (valid(p) && stage(p) == STONES && Native950QuestExchange.ordinaryHeld(p, STONES_ITEM, 1))
            p.getTemporaryAttributtes().put(MEET, Boolean.TRUE);
    }

    private void leaveSnow(Player p) {
        if (Native950QuestExchange.ordinaryHeld(p, STONES_ITEM, 1)) {
            p.sendMessage("The stones refuse to leave the Land of Snow. Enchant them before you step through the portal.");
            return;
        }
        launch(p, PORTAL_RETURN, ForceMovement.NORTH);
        p.getTemporaryAttributtes().remove(ANCHOR);
    }

    private void exitRoom(Player p, WorldObject arch) { launch(p, roomOf(arch), ForceMovement.WEST); }

    private void squeeze(Player p, WorldObject o) {
        if (!valid(p) || stage(p) < LOOSE || (questFlags(p) & (BLOCK1_SET | BLOCK2_SET)) != (BLOCK1_SET | BLOCK2_SET)) {
            p.sendMessage("The crevice is out of reach. The stone blocks might make a step if they were pushed into the gaps.");
            return;
        }
        WorldTile to = creviceAt(o);
        if (to == null) return;
        if (to.matches(SIDE_DROP)) {
            p.getTemporaryAttributtes().put(SLIDE, Boolean.TRUE);
            try { launch(p, to, ForceMovement.SOUTH); }
            finally { p.getTemporaryAttributtes().remove(SLIDE); }
        } else launch(p, to, to.getPlane() > o.getPlane() ? ForceMovement.NORTH : ForceMovement.SOUTH);
        p.sendMessage("You squeeze through the crevice.");
    }

    private void launch(Player p, WorldTile to, int direction) {
        p.resetWalkSteps();
        p.setRouteEvent(null);
        p.lock(1);
        p.setNextForceMovement(new ForceMovement(new WorldTile(to), 1, direction));
        p.setNextWorldTile(new WorldTile(to));
    }

    /** Exit-room and logout both use the west archway's arrival for the room the player is in. */
    static WorldTile entrance(Player p) {
        if (p == null || !inCave(p)) return null;
        if (p.getPlane() == 1) return p.getX() < 2010 ? PLANE_DOWN_A : PLANE_DOWN_D;
        if (p.getY() >= 5713) {
            if (p.getX() < 2000) return UPPER1;
            if (p.getX() < 2016) return UPPER2;
            return UPPER3;
        }
        if (p.getX() < 2000) return ROOM1;
        if (p.getX() < 2016) return ROOM2;
        if (p.getX() < 2033) return ROOM3;
        return YETI_ROOM;
    }

    private static WorldTile roomOf(WorldObject arch) {
        if (arch.getY() >= 5713) {
            if (arch.getX() <= 1984) return UPPER1;
            if (arch.getX() <= 2000) return UPPER2;
            return UPPER3;
        }
        if (arch.getX() <= 1984) return ROOM1;
        if (arch.getX() <= 2000) return ROOM2;
        if (arch.getX() <= 2016) return ROOM3;
        return YETI_ROOM;
    }

    private static WorldTile creviceAt(WorldObject o) {
        if (o.getId() == CREVICE_A && o.getX() == 1999 && o.getY() == 5726 && o.getPlane() == 0) return PLANE_UP_A;
        if (o.getId() == CREVICE_B && o.getX() == 2000 && o.getY() == 5726 && o.getPlane() == 1) return PLANE_DOWN_A;
        if (o.getId() == CREVICE_C && o.getX() == 2016 && o.getY() == 5726 && o.getPlane() == 0) return PLANE_UP_C;
        if (o.getId() == CREVICE_D && o.getX() == 2015 && o.getY() == 5726 && o.getPlane() == 1) return PLANE_DOWN_D;
        if (o.getId() == CREVICE_C && o.getX() == 2032 && o.getY() == 5726 && o.getPlane() == 0) return SIDE_DROP;
        return null;
    }

    // ================================================================= ice
    private void slide(Player p, int dx, int dy) {
        WorldTile dest = new WorldTile(p);
        for (int i = 0; i < 16; i++) {
            WorldTile next = new WorldTile(dest.getX() + dx, dest.getY() + dy, dest.getPlane());
            if (!ice(next) || !sameZone(dest, next)) break;
            int block = blockIndexAt(next);
            if (block >= 0) {
                if (valid(p) && stage(p) >= LOOSE && pushBlock(p, block, dx, dy) && World.isFloorFree(next.getPlane(), next.getX(), next.getY(), 1)
                        && blockIndexAt(next) < 0) { /* the block gave way */ }
                else break;
            }
            if (!World.isFloorFree(next.getPlane(), next.getX(), next.getY(), 1)) break;
            if (roarLine(p, dest, next)) { roar(p); return; }
            dest = next;
        }
        if (dest.matches(p)) return;
        int steps = Math.max(Math.abs(dest.getX() - p.getX()), Math.abs(dest.getY() - p.getY()));
        p.getTemporaryAttributtes().put(SLIDE, Boolean.TRUE);
        try {
            p.resetWalkSteps();
            p.setRouteEvent(null);
            p.lock(1);
            p.setNextForceMovement(new ForceMovement(new WorldTile(dest), Math.max(1, steps), forceDirection(dx, dy)));
            p.setNextWorldTile(new WorldTile(dest));
        } finally {
            p.getTemporaryAttributtes().remove(SLIDE);
        }
    }

    static int forceDirection(int dx, int dy) {
        if (dx > 0 && dy > 0) return ForceMovement.NORTH_EAST;
        if (dx > 0 && dy < 0) return ForceMovement.SOUTH_EAST;
        if (dx < 0 && dy > 0) return ForceMovement.NORTH_WEST;
        if (dx < 0 && dy < 0) return ForceMovement.SOUTH_WEST;
        if (dx > 0) return ForceMovement.EAST;
        if (dx < 0) return ForceMovement.WEST;
        if (dy > 0) return ForceMovement.NORTH;
        return ForceMovement.SOUTH;
    }

    private boolean roarLine(Player p, WorldTile from, WorldTile to) {
        return valid(p) && stage(p) >= CAVE && stage(p) < FAINT && from.getPlane() == 0 && to.getPlane() == 0
                && from.getX() < 2033 && to.getX() >= 2033 && from.getY() <= 5710 && to.getY() <= 5710 && to.getY() >= 5696;
    }

    private void roar(Player p) {
        int flags = questFlags(p);
        int tries = screamTries(flags);
        if ((flags & (BLOCK1_SET | BLOCK2_SET)) != (BLOCK1_SET | BLOCK2_SET)) tries = Math.min(3, tries + 1);
        int next = (flags & ~SCREAM_MASK) | (tries << SCREAM_SHIFT);
        if (stage(p) < LOOSE) set(p, LOOSE, next);
        else set(p, stage(p), next);
        p.sendMessage("The yeti's roar sends you sliding back out of the room!");
        if (tries >= 3 && (next & (BLOCK1_SET | BLOCK2_SET)) != (BLOCK1_SET | BLOCK2_SET))
            p.sendMessage("You will not get past the yeti this way. Push the stone blocks into the gaps along the north ledge.");
        for (NPC n : World.getNPCs())
            if (n != null && !n.hasFinished() && n.getId() == YETI && n.withinDistance(YETI_TILE, 12)) n.setNextForceTalk(new ForceTalk("Rrrraaaagh!"));
        p.getTemporaryAttributtes().put(SLIDE, Boolean.TRUE);
        try { launch(p, KNOCKBACK, ForceMovement.WEST); }
        finally { p.getTemporaryAttributtes().remove(SLIDE); }
    }

    // ================================================================= blocks
    private void pushFromClick(Player p, int index) {
        if (!valid(p) || stage(p) < LOOSE) { p.sendMessage("The stone block is frozen in place."); return; }
        WorldTile block = index == 0 ? block1 : block2;
        if (seated(block, NICHE1) || seated(block, NICHE2)) { credit(p); p.sendMessage("The block is already lodged in the gap."); return; }
        int dx = Integer.signum(block.getX() - p.getX()), dy = Integer.signum(block.getY() - p.getY());
        if (dx != 0 && dy != 0) { if (Math.abs(block.getX() - p.getX()) >= Math.abs(block.getY() - p.getY())) dy = 0; else dx = 0; }
        if (dx == 0 && dy == 0) return;
        if (!pushBlock(p, index, dx, dy)) p.sendMessage("The block will not slide any further that way.");
    }

    private boolean pushBlock(Player p, int index, int dx, int dy) {
        if (dx == 0 && dy == 0) return false;
        WorldTile at = index == 0 ? block1 : block2;
        WorldTile dest = at;
        for (int i = 0; i < 12; i++) {
            WorldTile next = new WorldTile(dest.getX() + dx, dest.getY() + dy, 0);
            if (!inBlockRoom(next) || !World.isFloorFree(0, next.getX(), next.getY(), 1) || blockIndexAt(next) >= 0) break;
            dest = next;
        }
        if (dest.matches(at)) return false;
        moveBlock(index, dest);
        credit(p);
        p.sendMessage("You push the stone block and it slides across the ice.");
        return true;
    }

    private void credit(Player p) {
        if (p == null || !valid(p) || stage(p) < LOOSE) return;
        int add = 0;
        if (nicheFilled(NICHE1)) add |= BLOCK1_SET;
        if (nicheFilled(NICHE2)) add |= BLOCK2_SET;
        if (add == 0) return;
        int stage = stage(p);
        int flags = (stage >= COMPLETE ? flags(p) : questFlags(p)) | add;
        if ((questFlags(p) & add) == add) return;
        boolean both = (flags & (BLOCK1_SET | BLOCK2_SET)) == (BLOCK1_SET | BLOCK2_SET);
        set(p, stage, flags);
        if (both) p.sendMessage("Both blocks have lodged into the raised platform. The crevices above are in reach.");
    }

    private static void moveBlock(int index, WorldTile dest) {
        WorldTile from = index == 0 ? block1 : block2;
        WorldObject here = World.getObjectWithId(from, BLOCK);
        if (here != null) World.removeObject(here);
        if (index == 0) block1 = new WorldTile(dest); else block2 = new WorldTile(dest);
        spawnAt(BLOCK, index == 0 ? block1 : block2);
        syncBridge();
    }

    private static boolean nicheFilled(WorldTile niche) { return seated(block1, niche) || seated(block2, niche); }
    private static boolean seated(WorldTile block, WorldTile niche) {
        return block.getX() == niche.getX() && block.getY() == niche.getY() && block.getPlane() == niche.getPlane();
    }
    private static boolean inBlockRoom(WorldTile t) { return t.getX() >= 2017 && t.getX() <= 2030 && t.getY() >= 5703 && t.getY() <= 5710; }
    private static int blockIndex(WorldObject o) { return o != null && o.getId() == BLOCK ? blockIndexAt(o) : -1; }
    private static int blockIndexAt(WorldTile t) {
        if (seated(block1, t)) return 0;
        if (seated(block2, t)) return 1;
        return -1;
    }

    private static void syncBridge() {
        boolean open = nicheFilled(NICHE1) && nicheFilled(NICHE2);
        if (open == bridgeOpen) return;
        bridgeOpen = open;
        for (WorldTile t : BRIDGE) { if (open) World.unclipTile(t); else World.clipTile(t); }
    }

    // ================================================================= pipe, wisdom, stones
    private void study(Player p, WorldObject o) {
        if (o.matches(CARVING_TILE)) { studyCarving(p); return; }
        if (!valid(p) || stage(p) < LOOSE) { focus(p); return; }
        if (o.matches(STUDY_PIPE)) {
            int flags = questFlags(p) | PIPE_STUDY;
            if ((questFlags(p) & PIPE_STUDY) == 0) set(p, stage(p), stage(p) >= COMPLETE ? flags(p) | PIPE_STUDY : flags);
            p.getDialogueManager().startDialogue(new Native950QuestScript(() -> steps(me("A primitive etching shows someone shouting into a pipe. It looks like a warning."), END), () -> true));
            return;
        }
        p.sendMessage("The painting is old and hard to make out. It might be a map of these caves.");
    }

    private void shout(Player p) {
        if (!valid(p) || stage(p) < LOOSE) { p.sendMessage("You see no reason to shout into the pipe."); return; }
        if (stage(p) >= FAINT) { p.sendMessage("The yeti is already unconscious."); return; }
        if ((questFlags(p) & PIPE_STUDY) == 0) { p.sendMessage("You see no reason to shout into the pipe."); return; }
        int flags = questFlags(p);
        set(p, FAINT, flags);
        for (NPC n : World.getNPCs())
            if (n != null && !n.hasFinished() && n.getId() == YETI) n.setNextForceTalk(new ForceTalk("..."));
        p.getDialogueManager().startDialogue(new Native950QuestScript(() -> steps(
                me("Hey! Heeeeeeeeey!"),
                box("The shout booms through the caves. The yeti passes out in fear."), END), () -> true));
    }

    private void clearWall(Player p, int skill, int level, int xp, int flag, String name) {
        // Wiki: optional clears during the caverns (room 2 Crafting, upper WC) or after the quest.
        if (!valid(p) || stage(p) < CAVE) { focus(p); return; }
        if ((questFlags(p) & flag) != 0) { p.sendMessage("You have already learned from this wall."); return; }
        if (p.getSkills().getLevel(skill) < level) { p.sendMessage("You need a " + name + " level of " + level + " to clear this wall."); return; }
        if (p.isXpLocked()) { p.sendMessage("Your experience is locked, so the wall stays as it is."); return; }
        int stage = stage(p);
        int flags = (stage >= COMPLETE ? flags(p) : questFlags(p)) | flag;
        set(p, stage, flags);
        p.getSkills().addNative950RewardXp(skill, xp);
        p.sendMessage("You clear the wall and gain " + xp + " " + name + " XP.");
    }

    private void climb(Player p) {
        if (!valid(p) || stage(p) < CAVE) { focus(p); return; }
        if (p.getSkills().getLevel(Skills.AGILITY) < AGI_LEVEL) { p.sendMessage("You need an Agility level of " + AGI_LEVEL + " to climb these roots."); return; }
        if ((questFlags(p) & CLIMBED) == 0 && stage(p) < COMPLETE) set(p, stage(p), questFlags(p) | CLIMBED);
        else if (stage(p) >= COMPLETE && (flags(p) & CLIMBED) == 0) set(p, stage(p), flags(p) | CLIMBED);
        p.sendMessage("You climb the roots. A carving on the wall above is close enough to study.");
    }

    private void studyCarving(Player p) {
        if (!valid(p) || stage(p) < CAVE) { focus(p); return; }
        if ((questFlags(p) & CLIMBED) == 0) { p.sendMessage("The carving is above the roots. Climb them first."); return; }
        if ((questFlags(p) & AGI_XP) != 0) { p.sendMessage("You have already learned from this carving."); return; }
        if (p.getSkills().getLevel(Skills.AGILITY) < AGI_LEVEL) { p.sendMessage("You need an Agility level of " + AGI_LEVEL + " to understand this carving."); return; }
        if (p.isXpLocked()) { p.sendMessage("Your experience is locked, so the carving stays unread."); return; }
        int stage = stage(p);
        set(p, stage, (stage >= COMPLETE ? flags(p) : questFlags(p)) | AGI_XP);
        p.getSkills().addNative950RewardXp(Skills.AGILITY, AGI_AWARD);
        p.sendMessage("You study the carving and gain " + AGI_AWARD + " Agility XP.");
    }

    private void focus(Player p) {
        p.getDialogueManager().startDialogue(new Native950QuestScript(() -> steps(me(
                "This must be the hidden knowledge Explorer Jack was talking about. I should probably focus on getting the stones to Explorer Jack first, though."), END), () -> true));
    }

    private void pickUp(Player p) {
        if (!valid(p) || stage(p) < FAINT || stage(p) >= COMPLETE) { p.sendMessage("You leave the stones where they are."); return; }
        if (Native950QuestExchange.owns(p, STONES_ITEM) || Native950QuestExchange.owns(p, ENCHANTED_ITEM)) {
            p.sendMessage("You already have the stones.");
            return;
        }
        if (stage(p) != FAINT && stage(p) != STONES) { p.sendMessage("The yeti is still too close."); return; }
        int from = stage(p), flags = questFlags(p);
        if (p.getInventory().getFreeSlots() == 0) { p.sendMessage("You do not have enough space in your backpack."); return; }
        boolean ok = Native950QuestExchange.exchange(p, new Item[0], new Item[]{new Item(STONES_ITEM, 1)}, () -> word(p),
                () -> valid(p) && (at(p, FAINT) || at(p, STONES)) && !Native950QuestExchange.owns(p, STONES_ITEM),
                () -> { if (from == FAINT) set(p, STONES, flags); });
        if (!ok) return;
        pileHidden = true;
        WorldObject pile = World.getObjectWithId(PILE_TILE, STONES_PILE);
        if (pile != null) World.removeObject(pile);
        p.sendMessage("You pick up the stones. They are icy cold.");
    }

    boolean enchant(Player p) {
        if (!at(p, STONES) || !Native950QuestExchange.ordinaryHeld(p, STONES_ITEM, 1)) return false;
        int flags = questFlags(p);
        return Native950QuestExchange.exchange(p, new Item[]{new Item(STONES_ITEM, 1)}, new Item[]{new Item(ENCHANTED_ITEM, 1)}, () -> word(p),
                () -> at(p, STONES) && Native950QuestExchange.ordinaryHeld(p, STONES_ITEM, 1), () -> set(p, ENCHANTED, flags));
    }

    boolean finish(Player p, boolean truth) {
        if (!at(p, ENCHANTED) || !Native950QuestExchange.ordinaryHeld(p, ENCHANTED_ITEM, 1)) return false;
        int flags = questFlags(p) | (truth ? TRUTH_TOLD : 0);
        boolean swapped = Native950QuestExchange.exchange(p, new Item[]{new Item(ENCHANTED_ITEM, 1)}, REWARD.copyItems(), () -> word(p),
                () -> at(p, ENCHANTED) && Native950QuestExchange.ordinaryHeld(p, ENCHANTED_ITEM, 1),
                () -> set(p, COMPLETE, flags | Native950QuestRewards.DELIVERED));
        if (!swapped) {
            if (!at(p, ENCHANTED)) return false;
            boolean removed = Native950QuestExchange.exchange(p, new Item[]{new Item(ENCHANTED_ITEM, 1)}, new Item[0], () -> word(p),
                    () -> at(p, ENCHANTED) && Native950QuestExchange.ordinaryHeld(p, ENCHANTED_ITEM, 1), () -> set(p, COMPLETE, flags));
            if (!removed) return false;
            p.sendMessage("You do not have enough room for your reward; it will wait until you make room.");
        }
        p.getTemporaryAttributtes().put(WAIT, Boolean.TRUE);
        p.getDialogueManager().finishDialogue();
        Native950QuestRegistry.complete(p, KEY);
        return true;
    }

    boolean giveCoins(Player p) {
        if (!valid(p) || stage(p) < COMPLETE || (questFlags(p) & COINS_CLAIMED) != 0 || p.getTemporaryAttributtes().get(WAIT) != null) return false;
        int stage = stage(p), flags = flags(p) | COINS_CLAIMED;
        if (!legalRow(stage, flags)) return false;
        boolean ok = Native950QuestExchange.exchange(p, new Item[0], new Item[]{new Item(COINS, 5000)}, () -> word(p),
                () -> valid(p) && stage(p) == stage && (questFlags(p) & COINS_CLAIMED) == 0, () -> set(p, stage, flags));
        if (!ok) p.sendMessage("You need room in your backpack for the coins.");
        return ok;
    }

    boolean waiting(Player p) { return p.getTemporaryAttributtes().get(WAIT) != null; }

    private static boolean needsPile(Player p) {
        Native950QMythsOfTheWhiteLands q = module();
        if (q == null || p == null || !q.valid(p)) return false;
        int s = q.stage(p);
        return (s == FAINT || s == STONES) && !Native950QuestExchange.owns(p, STONES_ITEM) && !Native950QuestExchange.owns(p, ENCHANTED_ITEM);
    }

    // ================================================================= zones and spawns
    static boolean inCave(WorldTile t) { return t != null && t.getPlane() <= 1 && t.getX() >= 1984 && t.getX() <= 2048 && t.getY() >= 5696 && t.getY() <= 5738; }
    static boolean inSnow(WorldTile t) { return t != null && t.getPlane() == 0 && t.getX() >= 2065 && t.getX() <= 2100 && t.getY() >= 5780 && t.getY() <= 5810; }
    static boolean ice(WorldTile t) { return inCave(t) || inSnow(t); }
    private static boolean sameZone(WorldTile a, WorldTile b) { return inCave(a) && inCave(b) || inSnow(a) && inSnow(b); }
    private static boolean archway(WorldObject o) {
        return o.getId() == ARCHWAY && (o.matches(new WorldTile(1984, 5702, 0)) || o.matches(new WorldTile(1984, 5718, 0))
                || o.matches(new WorldTile(2000, 5702, 0)) || o.matches(new WorldTile(2000, 5719, 0))
                || o.matches(new WorldTile(2016, 5702, 0)) || o.matches(new WorldTile(2032, 5702, 0)));
    }

    private static void ensureWorld() {
        World.getRegion(BLOCK1_START.getRegionId(), true);
        World.getRegion(LANDING.getRegionId(), true);
        spawnAt(BLOCK, block1);
        spawnAt(BLOCK, block2);
        sweepStrayBlocks();
        spawnAt(PIPE, PIPE_TILE);
        spawnAt(CLEAR_CRAFT, CRAFT_TILE);
        spawnAt(CLEAR_WC, WC_TILE);
        spawnAt(YETI_OBJECT, YETI_SCENERY);
        if (pileHidden) {
            WorldObject pile = World.getObjectWithId(PILE_TILE, STONES_PILE);
            if (pile != null) World.removeObject(pile);
        } else spawnAt(STONES_PILE, PILE_TILE);
        syncBridge();
    }

    private static void sweepStrayBlocks() {
        for (int x = 2017; x <= 2030; x++) for (int y = 5703; y <= 5710; y++) {
            WorldTile t = new WorldTile(x, y, 0);
            if (seated(block1, t) || seated(block2, t)) continue;
            WorldObject stray = World.getObjectWithId(t, BLOCK);
            if (stray != null) World.removeObject(stray);
        }
    }

    private static void spawnAt(int id, WorldTile t) {
        if (World.getObjectWithId(t, id) != null) return;
        World.spawnObject(new WorldObject(id, 10, 0, t.getX(), t.getY(), t.getPlane()));
    }
}
