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
import com.rs.game.player.Equipment;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/**
 * The Blood Pact (catalogue key 170, definition 335): RS3 wiki <a href="https://runescape.wiki/w/The_Blood_Pact">The Blood
 * Pact</a>, its Quick guide, Transcript:The Blood Pact, Map:The Blood Pact and the Kayle/Caitlin/Reese/Ilona/Xenia/Lumbridge
 * Catacombs pages, read 3 Oct 2026.
 *
 * <p><b>Stages are the cache's own.</b> Varbit 10826 (varp 2334 bits 0-5, started 10, completed 60) drives Xenia's multi-NPC
 * 9633 (11476 at 0, 10-11 and 55; hidden 12-54 and 56-59; 9634 at 60), Ilona's 9632 (9631 at 55), Wizard Ilona's 16173 (16174
 * at 60) and the entrance-room multiloc 48682 (Inscription 48681 below 60, Stairs 48680 at 60-61). Nothing else is pinned by
 * the cache, so the dungeon steps take monotonic values inside 12..54 where Xenia stands below ground:
 * <pre>
 *   10 STARTED         accepted at the graveyard; Xenia (11476) waits there
 *   12 ENTERED         the entrance cutscene played; Xenia (9636) follows the player below
 *   14 STRUCK          the player moved into Kayle's hall: Kayle shot Xenia and attacks
 *   16 KAYLE_BEATEN    Kayle (9628) defeated: he kneels (9629) and can be talked to
 *   20 KAYLE_DONE      Kayle killed or spared; his chargebow lies on the floor; the tomb door lets the player through
 *   24 CAITLIN_BEATEN  Caitlin (9626) defeated across the chasm (9627)
 *   26 GATES_OPEN      the winch was operated: the player can walk round to her
 *   30 CAITLIN_DONE    Caitlin killed or spared; her staff lies on the floor; down the stairs to the west
 *   34 REESE_FIGHT     Reese met in the outer chamber below; he attacks (9624)
 *   38 REESE_BEATEN    Reese defeated (9625)
 *   42 REESE_DEAD      Reese dead (spared or not); Ilona (9630) waits to be untied
 *   55 RESCUED         back at the graveyard with Xenia (11476) and Ilona (9631): the finishing conversation
 *   60 COMPLETE        Xenia 9634 at the graveyard, Wizard Ilona 16174 at the Wizards' Tower
 * </pre>
 * Flags (bits 0-3): which cultists were spared (Caitlin's and Reese's lines and Wizard Ilona's studies read them) and
 * whether the reward lamp was rubbed (so a lost lamp is replaced only while unrubbed, wiki "Talking to Xenia").
 *
 * <p><b>World.</b> The quest dungeon is the public cache map in region 15446 (upper level plane 1, middle level plane 0;
 * the lower catacombs below are spawns.json's). The cultists and the following Xenia are private actors of the player
 * ({@link Native950QTheBloodPactWorld}); the tomb doors and spear walls the RS3 server places there are not in the cache map
 * and are placed for everyone by {@link Native950QTheBloodPactWorld#ensureScenery} (see the report).
 * Conversations: {@link Native950QTheBloodPactTalk}.
 */
final class Native950QTheBloodPact extends Native950QuestBase {
    static final int KEY = 170, DEFINITION = 335, VARBIT = 10826, VARP = 2334;
    static final int STARTED = 10, ENTERED = 12, STRUCK = 14, KAYLE_BEATEN = 16, KAYLE_DONE = 20, CAITLIN_BEATEN = 24, GATES_OPEN = 26,
            CAITLIN_DONE = 30, REESE_FIGHT = 34, REESE_BEATEN = 38, REESE_DEAD = 42, RESCUED = 55, COMPLETE = 60;
    static final int[] STAGES = {STARTED, ENTERED, STRUCK, KAYLE_BEATEN, KAYLE_DONE, CAITLIN_BEATEN, GATES_OPEN, CAITLIN_DONE,
            REESE_FIGHT, REESE_BEATEN, REESE_DEAD, RESCUED, COMPLETE};
    static final int KAYLE_SPARED = 1, CAITLIN_SPARED = 2, REESE_SPARED = 4, LAMP_RUBBED = 8;

    // ---- NPCs (dumps/npcs.txt; wiki infobox ids; pinned) ----
    static final int XENIA_GRAVE = 11476, XENIA_POST = 9634, XENIA_BELOW = 9636, XENIA_MULTI = 9633;
    static final int KAYLE = 9628, KAYLE_DOWN = 9629, CAITLIN = 9626, CAITLIN_DOWN = 9627, REESE_TALK = 9623, REESE = 9624, REESE_DOWN = 9625;
    static final int ILONA_TIED = 9630, ILONA = 9631, ILONA_MULTI = 9632, WIZARD_ILONA = 16174, WIZARD_ILONA_MULTI = 16173;
    /** The entrance cutscene's actors (no options): their chatheads speak the cutscene lines. */
    static final int REESE_SCENE = 9637, CAITLIN_SCENE = 9638, KAYLE_SCENE = 9639, ILONA_SCENE = 9640;
    static final int[] NPCS = {XENIA_GRAVE, XENIA_POST, XENIA_BELOW, KAYLE, KAYLE_DOWN, CAITLIN, CAITLIN_DOWN, REESE_TALK, REESE, REESE_DOWN,
            ILONA_TIED, ILONA, WIZARD_ILONA};

    // ---- objects (dumps/objects.txt; cache map tiles from tools/quests10/the-blood-pact/BloodPactMapProbe) ----
    static final int ENTRANCE = 48797, EXIT = 48798, INSCRIPTION_MULTI = 48682, INSCRIPTION = 48681, SHORTCUT_DOWN = 48680, WINCH = 48791,
            WEST_STAIRS_DOWN = 48678, WEST_STAIRS_UP = 48677, SHORTCUT_UP = 48679, TOMB_STAIRS = 48688, LOWER_EXIT = 48683,
            TOMB_DOOR_HALL = 48785, TOMB_DOOR_GALLERY = 48793, SPEAR_WALL = 48792;
    static final int[] OBJECTS = {ENTRANCE, EXIT, INSCRIPTION_MULTI, WINCH, WEST_STAIRS_DOWN, WEST_STAIRS_UP, SHORTCUT_UP, TOMB_STAIRS, LOWER_EXIT,
            TOMB_DOOR_HALL, TOMB_DOOR_GALLERY};

    // ---- items ----
    static final int CHARGEBOW = 15597, STAFF = 15598, SWORD = 15596, OFFHAND = 30053, LAMP = 30358, BRONZE_DAGGER = 1205, COOKED_MEAT = 2142;
    /** The cultists' weapons in the order Xenia hands missing ones back (Transcript "At the entrance of the catacombs"). */
    static final int[] WEAPONS = {CHARGEBOW, STAFF, SWORD, OFFHAND};
    static final String[] WEAPON_NAMES = {"Kayle's chargebow", "Caitlin's staff", "Reese's sword", "Reese's off-hand sword"};
    static final double LAMP_XP = 100;
    static final int[] LAMP_SKILLS = {Skills.ATTACK, Skills.DEFENCE, Skills.STRENGTH, Skills.RANGE, Skills.MAGIC};

    // ---- tiles ----
    static final int REGION = 15446;
    static final WorldTile ENTRANCE_TILE = t(3247, 3198, 0), SURFACE = t(3246, 3198, 0), RESCUE_TILE = t(3245, 3197, 0),
            XENIA_TILE = t(3244, 3198, 0), ILONA_TILE = t(3244, 3197, 0), WIZARD_ILONA_TILE = t(3104, 3170, 1);
    /** Just north of the "Catacombs" exit 48798 (3877,5525,1); the wiki map's "to Lumbridge" label stands at 3877.5,5526.5. */
    static final WorldTile ARRIVAL = t(3877, 5526, 1);
    /** Map:The Blood Pact pins (jagex coordinates). */
    static final WorldTile KAYLE_TILE = t(3877, 5534, 1), CAITLIN_TILE = t(3862, 5540, 1), REESE_TILE = t(3866, 5530, 0), ILONA_TIED_TILE = t(3866, 5525, 0);
    /** Either side of the tomb doors in the west wall of Kayle's hall (the only way from the hall to the galleries). */
    static final WorldTile HALL_SIDE = t(3873, 5538, 1), GALLERY_SIDE = t(3870, 5538, 1);
    /** Wiki object pins of the two spear walls (Spear wall (Lumbridge Catacombs), object 48792). */
    static final WorldTile[] SPEAR_WALL_TILES = {t(3870, 5531, 1), t(3862, 5531, 1)};
    static final WorldTile TOMB_DOOR_HALL_TILE = t(3872, 5538, 1), TOMB_DOOR_GALLERY_TILE = t(3871, 5538, 1);
    /** The west stairs: each 2x2 flight on plane 1 (48678) above a 2x3 flight on plane 0 (48677); free tiles east of them. */
    static final WorldTile WEST_STAIRS_SOUTH = t(3858, 5533, 0), WEST_STAIRS_NORTH = t(3858, 5543, 0);
    static final WorldTile LOWER_ARRIVAL = t(3972, 5565, 0), TOMB_ROOM_FROM_LOWER = t(3866, 5523, 0), SHORTCUT_DOWN_ARRIVAL = t(3869, 5524, 0),
            SHORTCUT_UP_ARRIVAL = t(3875, 5527, 1);

    static final Native950QuestRewards.Reward REWARD = Native950QuestRewards.Reward.of(new Item(LAMP));

    private static final List<Native950QuestSpawns.Spawn> SPAWNS;
    static {
        List<Native950QuestSpawns.Spawn> rows = new ArrayList<>();
        // 9633 shows 9634 at 60 on Xenia's tile; 9632 shows 9631 at 55 (Ilona's pin 3244,3197); 16173 shows 16174 at 60
        // (Wizard Ilona's pin 3104,3170 on the Wizards' Tower's second floor); Ilona is held below from the entrance cutscene on.
        rows.add(Native950QuestSpawns.at(XENIA_POST, XENIA_TILE.getX(), XENIA_TILE.getY(), 0).shownTo((v, n) -> drawn(v) == COMPLETE));
        rows.add(Native950QuestSpawns.at(ILONA, ILONA_TILE.getX(), ILONA_TILE.getY(), 0).shownTo((v, n) -> drawn(v) == RESCUED));
        rows.add(Native950QuestSpawns.at(WIZARD_ILONA, WIZARD_ILONA_TILE.getX(), WIZARD_ILONA_TILE.getY(), 1).shownTo((v, n) -> drawn(v) == COMPLETE));
        rows.add(Native950QuestSpawns.at(ILONA_TIED, ILONA_TIED_TILE.getX(), ILONA_TIED_TILE.getY(), 0).shownTo((v, n) -> { int d = drawn(v); return d >= ENTERED && d <= REESE_DEAD; }));
        SPAWNS = Collections.unmodifiableList(rows);
    }

    Native950QTheBloodPact() { super(KEY, DEFINITION, "The Blood Pact"); }

    static Native950QTheBloodPact module() {
        Object m = Native950QuestRegistry.implementation(KEY);
        return m instanceof Native950QTheBloodPact ? (Native950QTheBloodPact) m : null;
    }
    static WorldTile t(int x, int y, int z) { return new WorldTile(x, y, z); }
    /** What this viewer's client holds for the quest varbit (the VarsManager mirror of the published value): O(1). */
    static int drawn(Player viewer) { return viewer == null || viewer.getVarsManager() == null ? 0 : viewer.getVarsManager().getBitValue(VARBIT); }

    // ================================================================= state
    static boolean isStage(int s) { for (int v : STAGES) if (v == s) return true; return false; }
    /** The flags a stage may carry: each cultist's mercy once that cultist's fate is decided; the lamp only once complete. */
    static int allowedFlags(int s) {
        if (s == COMPLETE) return KAYLE_SPARED | CAITLIN_SPARED | REESE_SPARED | LAMP_RUBBED;
        if (s >= REESE_DEAD) return KAYLE_SPARED | CAITLIN_SPARED | REESE_SPARED;
        if (s >= CAITLIN_DONE) return KAYLE_SPARED | CAITLIN_SPARED;
        if (s >= KAYLE_DONE) return KAYLE_SPARED;
        return 0;
    }
    @Override protected boolean legal(int stage, int flags) {
        if (stage == 0) return flags == 0;
        return isStage(stage) && flags >= 0 && (flags & ~allowedFlags(stage)) == 0;
    }
    boolean flag(Player p, int mask) { return valid(p) && (questFlags(p) & mask) == mask; }
    /** Valid and between two stages (inclusive). */
    boolean between(Player p, int from, int to) { if (!valid(p)) return false; int s = stage(p); return s >= from && s <= to; }
    /** Kayle and Caitlin both spared / both killed / one of each (Reese's third option, Wizard Ilona's studies). */
    static int mercy(int flags) { return ((flags & KAYLE_SPARED) != 0 ? 1 : 0) + ((flags & CAITLIN_SPARED) != 0 ? 1 : 0); }
    /** Moves the row from exactly {@code from} to {@code to}, adding {@code addFlags}; false when the row is elsewhere. */
    boolean advance(Player p, int from, int to, int addFlags) {
        if (!at(p, from)) return false;
        int next = questFlags(p) | addFlags;
        if (!legalRow(to, next)) return false;
        set(p, to, next);
        return true;
    }

    @Override public int[] completedState() { return new int[]{COMPLETE, Native950QuestRewards.DELIVERED}; }

    // ================================================================= journal
    @Override protected List<String> journal(Player p, int stage, int flags) {
        Native950QuestCatalog.Quest q = Native950QuestCatalog.get(KEY);
        if (stage == 0) return Arrays.asList(q.text(7814), q.text(7816));
        if (stage >= COMPLETE) return Native950QuestRewards.owed(p, this) ? Arrays.asList("<col=ffcc66>QUEST COMPLETE!</col>", owedLine(p))
                : Arrays.asList("<col=ffcc66>QUEST COMPLETE!</col>", "I defeated a trio of Zamorakian cultists in the catacombs beneath Lumbridge Church.");
        List<String> lines = new ArrayList<>();
        lines.add("Xenia asked me to help her rescue Ilona from three cultists of Zamorak");
        lines.add("who have taken her into the catacombs beneath Lumbridge Church.");
        switch (stage) {
            case STARTED: lines.add("I should head down into the catacombs; Xenia will follow me."); break;
            case ENTERED: lines.add("A guard stands in the room ahead. I should proceed north."); break;
            case STRUCK: lines.add("Xenia has been wounded. I need to defeat the first cultist, Kayle."); break;
            case KAYLE_BEATEN: lines.add("I defeated Kayle. I should talk to him and decide his fate."); break;
            case KAYLE_DONE: lines.add("I should take Kayle's chargebow, then open the tomb door to the west."); break;
            case CAITLIN_BEATEN: lines.add("I defeated Caitlin. I need to operate the winch to open the gates."); break;
            case GATES_OPEN: lines.add("The gates are open. I should talk to Caitlin and decide her fate."); break;
            case CAITLIN_DONE: lines.add("I should take Caitlin's staff and go down the stairs to the west."); break;
            case REESE_FIGHT: lines.add("I need to defeat Reese, the leader of the cultists."); break;
            case REESE_BEATEN: lines.add("I defeated Reese. I should talk to him and decide his fate."); break;
            case REESE_DEAD: lines.add("Reese is dead. I need to untie Ilona."); break;
            case RESCUED: lines.add("I rescued Ilona. I should speak to Xenia outside the catacombs."); break;
            default: break;
        }
        return lines;
    }
    @Override protected String owedLine(Player p) { return "Make room in your backpack, then collect your lamp from Xenia in Lumbridge cemetery."; }

    // ================================================================= cache identity
    @Override protected void verifyMore(Native950QuestCatalog.Quest q) {
        if (!varbit() || variable() != VARBIT || started() != STARTED || completed() != COMPLETE || q.points != 1 || !q.prerequisites.isEmpty() || !q.skills.isEmpty())
            throw new IllegalStateException("The Blood Pact's definition changed");
        VarBitDefinitions bit = VarBitDefinitions.getClientVarpBitDefinitions(VARBIT);
        if (bit.baseVar != VARP || bit.startBit != 0 || bit.endBit != 5) throw new IllegalStateException("Varbit 10826 layout changed");
        if (!"Talk to Xenia in the graveyard of Lumbridge Church.".equals(q.text(7814))) throw new IllegalStateException("Start text changed");
        if (!"100 Attack, Strength, Defence, Ranged and Magic XP lamp".equals(q.text(7819))
                || !"Reese's main-hand and off-hand sword<br>Kayle's chargebow (requires no arrows)<br>Caitlin's staff (requires no air runes)<br>Access to the Lumbridge Catacombs dungeon".equals(q.text(7823)))
            throw new IllegalStateException("Reward text changed");
        String[][] npcs = {{"11476", "Xenia", "Talk to"}, {"9634", "Xenia", "Talk to"}, {"9636", "Xenia", "Talk to"}, {"9628", "Kayle", "Attack"}, {"9629", "Kayle", "Talk to"},
                {"9626", "Caitlin", "Attack"}, {"9627", "Caitlin", "Talk to"}, {"9623", "Reese", "Talk to"}, {"9624", "Reese", "Attack"}, {"9625", "Reese", "Talk to"},
                {"9630", "Ilona", "Untie"}, {"9631", "Ilona", "Talk to"}, {"16174", "Wizard Ilona", "Talk to"},
                {"9637", "Reese", null}, {"9638", "Caitlin", null}, {"9639", "Kayle", null}, {"9640", "Ilona", null}};
        for (String[] row : npcs) {
            NPCDefinitions d = NPCDefinitions.getNPCDefinitions(Integer.parseInt(row[0]));
            String op = row[2] == null ? null : row[2].equals("Attack") ? d.menuOptions[1] : d.menuOptions[0];
            if (!row[1].equals(d.name) || row[2] != null && !row[2].equals(op)) throw new IllegalStateException("NPC " + row[0] + " is no longer " + row[1] + " / " + row[2]);
        }
        // multi-NPCs driven by the quest varbit
        NPCDefinitions xenia = NPCDefinitions.getNPCDefinitions(XENIA_MULTI), ilona = NPCDefinitions.getNPCDefinitions(ILONA_MULTI), wizard = NPCDefinitions.getNPCDefinitions(WIZARD_ILONA_MULTI);
        if (xenia.varbitId != VARBIT || ilona.varbitId != VARBIT || wizard.varbitId != VARBIT) throw new IllegalStateException("Multi-NPC variables changed");
        for (int v = 0; v <= 61; v++) {
            int x = form(xenia.transformTo, v), i = form(ilona.transformTo, v), w = form(wizard.transformTo, v);
            int wantX = v == 0 || v == 10 || v == 11 || v == 55 ? XENIA_GRAVE : v == 60 ? XENIA_POST : v == 61 ? WIZARD_ILONA : -1;
            if (x != wantX || i != (v == 55 ? ILONA : -1) || w != (v == 60 ? WIZARD_ILONA : -1)) throw new IllegalStateException("Multi-NPC table changed at " + v);
        }
        // the cultists' combat params (Silverlight's recipe reads them; wiki infobox: level 1, 750 life points, max hit 6)
        int[][] combat = {{KAYLE, 643, 4, 2}, {CAITLIN, 965, 3, 3}, {REESE, 641, 29, 1}};
        for (int[] c : combat) {
            NPCDefinitions d = NPCDefinitions.getNPCDefinitions(c[0]);
            if (d.combatLevel != 1 || Native950QDemonSlayerSilverlight.param(d, c[1]) != 60 || Native950QDemonSlayerSilverlight.param(d, c[2]) != 110
                    || Native950QDemonSlayerSilverlight.param(d, 2865) != 110 || Native950QDemonSlayerSilverlight.param(d, 14) != 4 || Native950QDemonSlayerSilverlight.param(d, 26) != c[3])
                throw new IllegalStateException("Cultist " + c[0] + " combat params changed");
        }
        // objects
        Object[][] objects = {{ENTRANCE, "Catacombs", "Enter"}, {EXIT, "Catacombs", "Exit"}, {INSCRIPTION, "Inscription", "Read"}, {SHORTCUT_DOWN, "Stairs", "Climb down"},
                {WINCH, "Winch", "Operate"}, {WEST_STAIRS_DOWN, "Stairs", "Climb down"}, {WEST_STAIRS_UP, "Stairs", "Climb up"}, {SHORTCUT_UP, "Stairs", "Climb up"},
                {TOMB_STAIRS, "Stairs", "Climb down"}, {LOWER_EXIT, "Lower catacomb exit", "Climb-up"}, {TOMB_DOOR_HALL, "Tomb door", "Open"},
                {TOMB_DOOR_GALLERY, "Tomb door", "Open"}, {SPEAR_WALL, "Spear wall", null}};
        for (Object[] row : objects) {
            ObjectDefinitions d = ObjectDefinitions.getObjectDefinitions((Integer) row[0]);
            if (!row[1].equals(d.name) || (row[2] == null ? d.options != null && d.options[0] != null : d.options == null || !row[2].equals(d.options[0])))
                throw new IllegalStateException("Object " + row[0] + " is no longer " + row[1] + " / " + row[2]);
        }
        ObjectDefinitions multi = ObjectDefinitions.getObjectDefinitions(INSCRIPTION_MULTI);
        if (multi.configFileId != VARBIT || multi.transforms == null || multi.transforms.length != 63) throw new IllegalStateException("Inscription multiloc changed");
        for (int v = 0; v <= 61; v++) if (multi.transforms[v] != (v >= 60 ? SHORTCUT_DOWN : INSCRIPTION)) throw new IllegalStateException("Inscription multiloc changed at " + v);
        // items
        String[][] items = {{"15597", "Kayle's chargebow", "Wield"}, {"15598", "Caitlin's staff", "Wield"}, {"15596", "Reese's sword", "Wield"},
                {"30053", "Reese's off-hand sword", "Wield"}, {"30358", "Combat XP lamp", "Rub"}, {"1205", "Bronze dagger", "Wield"}, {"2142", "Cooked meat", "Eat"}};
        for (String[] row : items) {
            ItemDefinitions d = ItemDefinitions.getItemDefinitions(Integer.parseInt(row[0]));
            boolean found = false;
            if (d.inventoryOptions != null) for (String o : d.inventoryOptions) if (row[2].equals(o)) found = true;
            if (!row[1].equals(d.getName()) || !found) throw new IllegalStateException("Item " + row[0] + " is no longer " + row[1] + " / " + row[2]);
        }
        if (Native950CombatStyles.classify(ItemDefinitions.getItemDefinitions(CHARGEBOW)) != Native950CombatStyles.RANGED
                || Native950CombatStyles.classify(ItemDefinitions.getItemDefinitions(STAFF)) != Native950CombatStyles.MAGIC
                || Native950CombatStyles.classify(ItemDefinitions.getItemDefinitions(BRONZE_DAGGER)) != Native950CombatStyles.MELEE)
            throw new IllegalStateException("Cultist weapon styles changed");
        if (ItemDefinitions.getItemDefinitions(LAMP).getCSOpcode(58) > 0) throw new IllegalStateException("Lamp 30358 now carries an XP param: route it generically");
    }

    /** A multi-NPC's child at {@code value}: values past the table use its last entry (the cache's default child). */
    static int form(int[] table, int value) { return table == null || table.length == 0 ? -1 : table[Math.min(value, table.length - 1)]; }

    // ================================================================= ids
    @Override public int[] npcIds() { return NPCS.clone(); }
    @Override public int[] objectIds() { return OBJECTS.clone(); }
    @Override public int[] itemIds() { return new int[]{LAMP, CHARGEBOW, STAFF, SWORD, OFFHAND}; }
    @Override public List<Native950QuestSpawns.Spawn> spawns() { return SPAWNS; }
    @Override public WorldTile devTile() { return SURFACE; }

    // ================================================================= NPCs
    /** The standing Xenia on her graveyard tile (the Lumbridge table's 11476 row) or this module's own rows there. */
    static boolean atGrave(NPC n) { return n != null && n.getPlane() == 0 && n.withinDistance(XENIA_TILE, 3); }

    @Override public boolean visible(Player viewer, NPC n) {
        if (n != null && n.getId() == XENIA_GRAVE && atGrave(n) && Native950QuestNpcs.owner(n) == null) {
            int d = drawn(viewer);
            return d == 0 || d == 10 || d == 11 || d == RESCUED;   // multi-NPC 9633's 11476 rows
        }
        return Native950QuestSpawns.visible(this, viewer, n);
    }

    @Override public boolean handlesNpc(Player p, NPC n, int option) {
        if (p == null || n == null || option != 1 || !valid(p)) return false;
        int s = stage(p);
        switch (n.getId()) {
            case XENIA_GRAVE: return atGrave(n) && Native950QuestNpcs.owner(n) == null && (s == 0 || s == STARTED || s == RESCUED);
            case XENIA_POST: return atGrave(n) && s == COMPLETE;
            case ILONA: return n.withinDistance(ILONA_TILE, 3) && s == RESCUED;
            case WIZARD_ILONA: return n.withinDistance(WIZARD_ILONA_TILE, 3) && n.getPlane() == 1 && s == COMPLETE;
            case ILONA_TIED: return n.withinDistance(ILONA_TIED_TILE, 2) && s >= ENTERED && s <= REESE_DEAD;
            case XENIA_BELOW: case KAYLE_DOWN: case CAITLIN_DOWN: case REESE_DOWN: return Native950QTheBloodPactWorld.owns(this, p, n) && s >= ENTERED && s <= REESE_DEAD;
            default: return false;
        }
    }
    @Override public void interactNpc(Player p, NPC n, int option) {
        if (!handlesNpc(p, n, option) || !Native950QuestReach.nearNpc(p, n)) return;
        switch (n.getId()) {
            case XENIA_GRAVE: case XENIA_POST: case ILONA: Native950QTheBloodPactTalk.graveyard(this, p, n); break;
            case WIZARD_ILONA: Native950QTheBloodPactTalk.wizardIlona(this, p, n); break;
            case ILONA_TIED: Native950QTheBloodPactTalk.untie(this, p, n); break;
            case XENIA_BELOW: Native950QTheBloodPactTalk.xenia(this, p, n); break;
            case KAYLE_DOWN: Native950QTheBloodPactTalk.kayle(this, p, n); break;
            case CAITLIN_DOWN: Native950QTheBloodPactTalk.caitlin(this, p, n); break;
            case REESE_DOWN: Native950QTheBloodPactTalk.reese(this, p, n); break;
            default: break;
        }
    }
    @Override public String attackRefusal(Player p, NPC n) { return Native950QTheBloodPactWorld.attackRefusal(this, p, n); }
    @Override public int damage(Player p, NPC n, int requested, Hit.HitLook look) { return Native950QTheBloodPactWorld.damage(this, p, n, requested); }

    // ================================================================= objects
    @Override public boolean matches(WorldObject o, int clickedId, Player p) {
        return o != null && o.getId() == INSCRIPTION_MULTI && clickedId == (drawn(p) >= COMPLETE ? SHORTCUT_DOWN : INSCRIPTION);
    }
    @Override public boolean acceptsObject(Player p, WorldObject o, int option) {
        if (o == null || option != 1) return false;
        for (int id : OBJECTS) if (o.getId() == id) return true;
        return false;
    }
    @Override public WorldTile approach(Player p, WorldObject o, int option) {
        if (o != null && (o.getId() == TOMB_DOOR_HALL || o.getId() == TOMB_DOOR_GALLERY)) return Native950QuestDoors.approach(p, HALL_SIDE, GALLERY_SIDE);
        return null;
    }
    @Override public void useObject(Player p, WorldObject o, int option) { if (acceptsObject(p, o, option)) Native950QTheBloodPactWorld.useObject(this, p, o); }

    // ================================================================= items
    @Override public boolean handlesItem(Player p, int id, String option) { return id == LAMP && "Rub".equalsIgnoreCase(option); }
    @Override public void useInventory(Player p, int slot, int id, String option) { if (handlesItem(p, id, option)) Native950QTheBloodPactTalk.rub(this, p, slot); }

    // ================================================================= ticks, session
    @Override public int populateRegion(int region) { if (region == REGION) Native950QTheBloodPactWorld.ensureScenery(); return 0; }
    @Override public void worldTick() { Native950QTheBloodPactWorld.worldTick(); }
    @Override public void playerTick(Player p) { Native950QTheBloodPactWorld.tick(this, p); }
    @Override public void onPlayerDeath(Player p) { Native950QTheBloodPactWorld.clear(this, p); }
    @Override public void onLogin(Player p) {
        int s = stage(p);
        if (s >= STARTED && s < COMPLETE) refreshGuide(p);
    }
    @Override public void onLogout(Player p) {
        Native950QTheBloodPactWorld.clear(this, p);
        Native950QuestGuide.clearIfOwned(p, KEY);
    }

    @Override protected Native950QuestGuide.Target guideTarget(Player p) {
        switch (stage(p)) {
            case STARTED:
                return Native950QuestGuide.Target.object(ENTRANCE_TILE, ENTRANCE, "Enter the catacombs beneath Lumbridge Church.");
            case ENTERED:
                return Native950QuestGuide.Target.tile(ARRIVAL, "Head north toward Kayle's hall.");
            case STRUCK:
                return Native950QuestGuide.Target.npc(KAYLE_TILE, "Defeat Kayle.", KAYLE);
            case KAYLE_BEATEN:
                return Native950QuestGuide.Target.npc(KAYLE_TILE, "Talk to Kayle and decide his fate.", KAYLE, KAYLE_DOWN);
            case KAYLE_DONE:
                return Native950QuestGuide.Target.object(TOMB_DOOR_HALL_TILE, TOMB_DOOR_HALL, "Open the west tomb door and take Kayle's chargebow.");
            case CAITLIN_BEATEN:
                return Native950QuestGuide.Target.object(CAITLIN_TILE, WINCH, "Operate the winch to open the gates.");
            case GATES_OPEN:
                return Native950QuestGuide.Target.npc(CAITLIN_TILE, "Talk to Caitlin and decide her fate.", CAITLIN, CAITLIN_DOWN);
            case CAITLIN_DONE:
                return Native950QuestGuide.Target.object(WEST_STAIRS_SOUTH, WEST_STAIRS_DOWN, "Go down the stairs to the west.");
            case REESE_FIGHT:
                return Native950QuestGuide.Target.npc(REESE_TILE, "Defeat Reese.", REESE);
            case REESE_BEATEN:
                return Native950QuestGuide.Target.npc(REESE_TILE, "Talk to Reese and decide his fate.", REESE, REESE_DOWN);
            case REESE_DEAD:
                return Native950QuestGuide.Target.npc(ILONA_TIED_TILE, "Untie Ilona.", ILONA_TIED);
            case RESCUED:
                return Native950QuestGuide.Target.npc(XENIA_TILE, "Speak to Xenia outside the catacombs.", XENIA_GRAVE, XENIA_BELOW);
            default:
                return null;
        }
    }

    // ================================================================= equipment checks (Xenia's advice)
    /** A main-hand weapon of this combat style in the backpack or worn (Native950CombatStyles' own classification). */
    static boolean carriesStyle(Player p, int style, boolean wornOnly) {
        Item worn = p.getEquipment().getItem(Equipment.SLOT_WEAPON);
        if (worn != null && styleOf(worn.getId()) == style) return true;
        if (wornOnly) return false;
        for (Item i : p.getInventory().items.getItems()) if (i != null && styleOf(i.getId()) == style) return true;
        return false;
    }
    static int styleOf(int id) {
        ItemDefinitions d = id < 0 ? null : ItemDefinitions.getItemDefinitions(id);
        return d == null || d.equipSlot != Equipment.SLOT_WEAPON ? -1 : Native950CombatStyles.classify(d);
    }
    static boolean wielding(Player p, int id) { Item worn = p.getEquipment().getItem(Equipment.SLOT_WEAPON); return worn != null && worn.getId() == id; }
    static boolean carryingFood(Player p) {
        for (Item i : p.getInventory().items.getItems()) if (i != null && Native950Food.supports(i.getId())) return true;
        return false;
    }
}
