package com.rs.game.player.client;

import com.rs.cache.loaders.ItemDefinitions;
import com.rs.cache.loaders.NPCDefinitions;
import com.rs.cache.loaders.ObjectDefinitions;
import com.rs.cache.loaders.VarBitDefinitions;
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
 * One Piercing Note (catalogue key 187, definition 196, varbit 12258: started 10, completed 100).
 * RS3 wiki Quick guide and Transcript, read 31 Oct 2026. Free to play, 2 quest points.
 *
 * <p><b>Stages</b> of varbit 12258:
 * <pre>
 * 10 STARTED        accepted; notebook + Sister Anna's cell key
 * 20 SCENE1         Anna cell, dorm cloth, infirmary body inspected
 * 30 QUESTIONED     five suspects questioned (Debora after clock to 12)
 * 40 REPORTED1      first report to Benita; Elena murdered in cellar
 * 50 SCENE2         Elena clues, letters, sack, Valerio/Cecilia follow-ups
 * 60 REPORTED2      second report; fetch Catherina inside
 * 70 CATHERINA_DEAD escort cutscene; winch; trap planned with Benita
 * 80 TRAP_SET       Sister Cabbage bait; hid in cabinet; chase begins
 * 90 TOWER          killer on clock tower; bell rings; Anna falls
 *100 COMPLETE       told Benita; lamp + Citharede robes
 * </pre>
 *
 * <p><b>Flags</b> (quest bits; {@link Native950QuestRewards#DELIVERED} is bit 30):
 * scene-1 inspections, suspect marks, scene-2 clues, trap steps, clock-finale, Cecilia stay/leave.
 *
 * <p><b>Approximations.</b> Suspect questioning collapses each person's required dialogue tree into one
 * completed conversation (all clue lines awarded). Chase cutscenes are messages + teleports to the tower.
 * Troubadour Dance emote and Devotion/Sacrifice/Transfigure unlocks are recorded as completion messages
 * (no emote/ability registry wiring). Holy Cithara / illuminated books are post-quest members content
 * left for later modules. Reliquary Saradomin-gear damage is not applied.
 */
final class Native950QOnePiercingNote extends Native950QuestBase {
    static final int KEY = 187, DEFINITION = 196, QUEST_VARBIT = 12258, BASE_VARP = 2498;

    static final int STARTED = 10, SCENE1 = 20, QUESTIONED = 30, REPORTED1 = 40, SCENE2 = 50,
            REPORTED2 = 60, CATHERINA_DEAD = 70, TRAP_SET = 80, TOWER = 90, COMPLETE = 100;
    static final int[] STAGES = {STARTED, SCENE1, QUESTIONED, REPORTED1, SCENE2, REPORTED2,
            CATHERINA_DEAD, TRAP_SET, TOWER, COMPLETE};

    // ---- flags -----------------------------------------------------------------------------------------------
    static final int ANNA_BED = 1, ANNA_WINDOW = 1 << 1, DORM_CLOTH = 1 << 2, ANNA_BODY = 1 << 3;
    static final int SCENE1_ALL = ANNA_BED | ANNA_WINDOW | DORM_CLOTH | ANNA_BODY;

    static final int Q_VALERIO = 1 << 4, Q_ELENA = 1 << 5, Q_CECILIA = 1 << 6, Q_CATHERINA = 1 << 7, Q_DEBORA = 1 << 8;
    static final int CLOCK_DEBORA = 1 << 9;
    static final int SUSPECTS_ALL = Q_VALERIO | Q_ELENA | Q_CECILIA | Q_CATHERINA | Q_DEBORA;

    static final int ELENA_BLOOD = 1 << 10, ELENA_BODY = 1 << 11, CABINET = 1 << 12, SACK = 1 << 13;
    static final int LETTERS = 1 << 14, VALERIO2 = 1 << 15, CECILIA2 = 1 << 16;
    static final int SCENE2_ALL = ELENA_BLOOD | ELENA_BODY | CABINET | SACK | LETTERS | VALERIO2 | CECILIA2;

    static final int WINCH = 1 << 17, CANDLE_MOVED = 1 << 18, CABBAGE_ON = 1 << 19, ROBES_ON = 1 << 20;
    static final int HIDING = 1 << 21, CLOCK_FINALE = 1 << 22, DEBORA_LEFT = 1 << 23, CECILIA_STAY = 1 << 24;

    // ---- NPCs ------------------------------------------------------------------------------------------------
    static final int CATHERINA = 14635, BENITA = 14630, ELENA = 14666, CECILIA = 14658;
    static final int DEBORA = 14670, FEET = 14671, ANNA = 14625, VALERIO = 14643, VALERIO_OUT = 15939;
    static final int KILLER_CATCH = 14622, KILLER_KO = 14623, KILLER_TALK = 14624;

    // ---- objects ---------------------------------------------------------------------------------------------
    static final int BED_ANNA = 63330, WINDOW_OPEN = 63344, BED_DORM = 63329, BED_INFIRM = 63331;
    static final int BED_ELENA = 63328, BODY_ELENA = 63333, BLOOD = 63334, BODY_CATH = 63352;
    static final int CLOCK = 63972, CELLAR = 63589, CABINET_CLOSED = 63203, CABINET_OPEN = 63205, CABINET_HIDE = 63206;
    static final int SACK_OBJ = 63976, LADDER_UP = 63591, LADDER_DOWN = 63592, WINCH_OBJ = 63593;
    static final int GATE_CLOSED = 63961, GATE_OPEN = 63962;
    static final int CANDLE_MOVE = 63979, CANDLE_IDLE = 63980, CABBAGE_SCENERY = 63788;
    static final int STAIRS_TOWER = 63583, STAIRS_T1_DOWN = 63584, STAIRS_T1_UP = 63585;
    static final int STAIRS_T2_DOWN = 63586, STAIRS_T2_UP = 63587, STAIRS_T3_DOWN = 63588;

    // ---- items -----------------------------------------------------------------------------------------------
    static final int KEY_ANNA = 22432, KEY_ELENA = 22433;
    static final int CLOTH_A = 22434, CLOTH_B = 22435, HYMN = 22436, LETTERS_ITEM = 22438, NOTEBOOK = 22439;
    static final int CABBAGE = 1965, LAMP = 41540;
    static final int ROBE_TOP = 22413, HOOD = 22414, ROBE_BOTTOM = 22415, SYMBOL = 22417;

    // ---- tiles -----------------------------------------------------------------------------------------------
    static final WorldTile CATHERINA_OUT = t(3412, 3158, 0), BENITA_TILE = t(3424, 3176, 0);
    static final WorldTile VALERIO_TILE = t(3408, 3156, 0), ELENA_TILE = t(3426, 3172, 0);
    static final WorldTile CECILIA_TILE = t(3440, 3165, 0), CATHERINA_CHAPEL = t(3435, 3163, 0);
    static final WorldTile FEET_TILE = t(3446, 3174, 2), CELLAR_LAND = t(3452, 9571, 0);
    static final WorldTile TOWER_TOP = t(3446, 3174, 3), ABBEY_GATE = t(3414, 3161, 0);

    static final String ATTR_CLOCK = "opn-clock"; // 0..11 hour position; 0 = 12

    static final Native950QuestRewards.Reward REWARD = Native950QuestRewards.Reward.of(
            new Item(LAMP, 1), new Item(HOOD, 1), new Item(ROBE_TOP, 1), new Item(ROBE_BOTTOM, 1), new Item(SYMBOL, 1));

    private static final List<Native950QuestSpawns.Spawn> SPAWNS;
    static {
        List<Native950QuestSpawns.Spawn> rows = new ArrayList<Native950QuestSpawns.Spawn>();
        rows.add(Native950QuestSpawns.at(CATHERINA, CATHERINA_OUT.getX(), CATHERINA_OUT.getY(), 0)
                .shownTo((v, n) -> module() != null && module().catherinaOutside(v)));
        rows.add(Native950QuestSpawns.at(CATHERINA, CATHERINA_CHAPEL.getX(), CATHERINA_CHAPEL.getY(), 0)
                .shownTo((v, n) -> module() != null && module().catherinaChapel(v)));
        rows.add(Native950QuestSpawns.at(BENITA, BENITA_TILE.getX(), BENITA_TILE.getY(), 0)
                .shownTo((v, n) -> module() != null && module().valid(v) && module().stage(v) >= STARTED));
        rows.add(Native950QuestSpawns.at(ELENA, ELENA_TILE.getX(), ELENA_TILE.getY(), 0)
                .shownTo((v, n) -> module() != null && module().valid(v) && module().stage(v) >= STARTED && module().stage(v) < REPORTED1));
        rows.add(Native950QuestSpawns.at(CECILIA, CECILIA_TILE.getX(), CECILIA_TILE.getY(), 0)
                .shownTo((v, n) -> module() != null && module().valid(v) && module().stage(v) >= STARTED));
        rows.add(Native950QuestSpawns.at(VALERIO_OUT, VALERIO_TILE.getX(), VALERIO_TILE.getY(), 0)
                .shownTo((v, n) -> module() != null && module().valid(v) && module().stage(v) >= STARTED));
        rows.add(Native950QuestSpawns.at(FEET, FEET_TILE.getX(), FEET_TILE.getY(), 2)
                .shownTo((v, n) -> module() != null && module().feetShown(v)));
        rows.add(Native950QuestSpawns.at(DEBORA, FEET_TILE.getX(), FEET_TILE.getY(), 2)
                .shownTo((v, n) -> module() != null && module().deboraShown(v)));
        rows.add(Native950QuestSpawns.at(ANNA, TOWER_TOP.getX(), TOWER_TOP.getY(), 3)
                .shownTo((v, n) -> module() != null && module().valid(v) && module().stage(v) == TOWER));
        SPAWNS = Collections.unmodifiableList(rows);
    }

    final Native950QOnePiercingNoteTalk talk = new Native950QOnePiercingNoteTalk(this);

    Native950QOnePiercingNote() { super(KEY, DEFINITION, "One Piercing Note"); }

    static Native950QOnePiercingNote module() {
        Object m = Native950QuestRegistry.implementation(KEY);
        return m instanceof Native950QOnePiercingNote ? (Native950QOnePiercingNote) m : null;
    }
    static WorldTile t(int x, int y, int z) { return new WorldTile(x, y, z); }
    static boolean isStage(int s) { for (int v : STAGES) if (v == s) return true; return false; }

    boolean catherinaOutside(Player p) {
        if (!valid(p)) return false;
        int s = stage(p);
        return s == 0 || s == STARTED || s == REPORTED2;
    }
    boolean catherinaChapel(Player p) {
        return valid(p) && stage(p) >= STARTED && stage(p) < REPORTED2;
    }
    boolean feetShown(Player p) {
        return valid(p) && stage(p) >= STARTED && stage(p) < QUESTIONED && (questFlags(p) & CLOCK_DEBORA) == 0;
    }
    boolean deboraShown(Player p) {
        return valid(p) && ((questFlags(p) & CLOCK_DEBORA) != 0 && stage(p) < TOWER
                || stage(p) == TOWER && (questFlags(p) & DEBORA_LEFT) == 0);
    }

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
        int s = stage(p);
        if (!legalRow(s, next)) return false;
        set(p, s, next);
        maybeAdvance(p);
        return true;
    }
    void addFlag(Player p, int bit) {
        if (!valid(p) || (questFlags(p) & bit) != 0) return;
        setFlags(p, questFlags(p) | bit);
    }
    void maybeAdvance(Player p) {
        int s = stage(p), f = questFlags(p);
        if (s == STARTED && (f & SCENE1_ALL) == SCENE1_ALL) { set(p, SCENE1, f); s = SCENE1; }
        if (s == SCENE1 && (f & SUSPECTS_ALL) == SUSPECTS_ALL) { set(p, QUESTIONED, f); }
        if (s == REPORTED1 && (f & SCENE2_ALL) == SCENE2_ALL) { set(p, SCENE2, f); }
    }

    // ================================================================= state
    @Override protected boolean legal(int stage, int flags) {
        if (stage == 0) return flags == 0;
        if (!isStage(stage)) return false;
        int allow = SCENE1_ALL | SUSPECTS_ALL | CLOCK_DEBORA | SCENE2_ALL | WINCH | CANDLE_MOVED
                | CABBAGE_ON | ROBES_ON | HIDING | CLOCK_FINALE | DEBORA_LEFT | CECILIA_STAY;
        if ((flags & ~allow) != 0) return false;
        if (stage >= SCENE1 && (flags & SCENE1_ALL) != SCENE1_ALL) return false;
        if (stage >= QUESTIONED && (flags & SUSPECTS_ALL) != SUSPECTS_ALL) return false;
        if (stage >= SCENE2 && (flags & SCENE2_ALL) != SCENE2_ALL) return false;
        return true;
    }

    @Override protected void extraVars(Player p) {
        if (!valid(p)) {
            writeBit(p, 12269, 0);
            return;
        }
        // Debora feet multiloc: 0 = feet under clock, 1 = Debora out
        writeBit(p, 12269, (questFlags(p) & CLOCK_DEBORA) != 0 ? 1 : 0);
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
                lines.add("Abbess Benita asked me to investigate Sister Anna's death quietly.");
                lines.add("Inspect Anna's cell, the applicants' dorm, and the infirmary body.");
                break;
            case SCENE1: lines.add("Question Valerio, Elena, Cecilia, Catherina, and Debora (fix the clock to 12)."); break;
            case QUESTIONED: lines.add("Return to Abbess Benita with my findings."); break;
            case REPORTED1: lines.add("Sister Elena was murdered in the cellar. Gather every clue there."); break;
            case SCENE2: lines.add("Report Elena's murder clues to Abbess Benita."); break;
            case REPORTED2: lines.add("Bring Sister Catherina back inside from the troubadours."); break;
            case CATHERINA_DEAD: lines.add("Operate the winch, then plan a trap with Abbess Benita."); break;
            case TRAP_SET: lines.add("Chase The Killer to the clock tower."); break;
            case TOWER: lines.add("Set the clock to 12, free Debora, and confront Sister Anna."); break;
            default: break;
        }
        return lines;
    }
    @Override protected String owedLine(Player p) { return "Make room in your backpack, then collect your reward from Abbess Benita."; }
    @Override public int[] completedState() { return new int[]{COMPLETE, Native950QuestRewards.DELIVERED}; }
    @Override public WorldTile devTile() { return new WorldTile(CATHERINA_OUT); }
    @Override public List<Native950QuestSpawns.Spawn> spawns() { return SPAWNS; }

    // ================================================================= verify
    @Override protected void verifyMore(Native950QuestCatalog.Quest q) {
        if (!varbit() || variable() != QUEST_VARBIT || started() != STARTED || completed() != COMPLETE)
            throw new IllegalStateException("One Piercing Note state var changed");
        if (q.members || q.points != 2 || !q.skills.isEmpty() || !q.prerequisites.isEmpty())
            throw new IllegalStateException("One Piercing Note requirements changed");
        VarBitDefinitions bit = VarBitDefinitions.getClientVarpBitDefinitions(QUEST_VARBIT);
        if (bit.baseVar != BASE_VARP || bit.startBit != 0 || bit.endBit != 6)
            throw new IllegalStateException("Varbit 12258 layout changed");
        if (!q.text(7814).contains("Sister Catherina")) throw new IllegalStateException("Start text changed");
        npc(CATHERINA, "Sister Catherina", "Talk to"); npc(BENITA, "Abbess Benita", "Talk to");
        npc(ELENA, "Sister Elena", "Talk to"); npc(CECILIA, "Sister Cecilia", "Talk to");
        npc(DEBORA, "Sister Debora", "Talk to"); npc(FEET, "Feet", "Talk to");
        npc(ANNA, "Sister Anna", "Talk to"); npc(VALERIO_OUT, "Valerio", "Talk to");
        pinItem(KEY_ANNA, "Sister Anna's cell key"); pinItem(KEY_ELENA, "Sister Elena's cell key");
        pinItem(CLOTH_A, "Cloth fragment"); pinItem(LETTERS_ITEM, "Letters");
        pinItem(NOTEBOOK, "Investigator's notebook"); pinItem(LAMP, "Prayer XP lamp");
        pinItem(HOOD, "Citharede hood"); pinItem(ROBE_TOP, "Citharede robe top");
        pinItem(ROBE_BOTTOM, "Citharede robe bottom"); pinItem(SYMBOL, "Citharede symbol");
        ItemDefinitions lamp = ItemDefinitions.getItemDefinitions(LAMP);
        if (lamp.getCSOpcode(58) != 2500) throw new IllegalStateException("Prayer lamp XP param changed");
        pinObject(BED_ANNA, "Bed", "Inspect"); pinObject(CLOCK, "Clock mechanism", "Operate");
        pinObject(CELLAR, "Stairs", "Climb-down"); pinObject(CANDLE_MOVE, "Candelabrum", "Move");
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
        return new int[]{CATHERINA, BENITA, ELENA, CECILIA, DEBORA, FEET, ANNA, VALERIO, VALERIO_OUT,
                KILLER_CATCH, KILLER_KO, KILLER_TALK};
    }
    @Override public int[] objectIds() {
        return new int[]{BED_ANNA, WINDOW_OPEN, BED_DORM, BED_INFIRM, BED_ELENA, BODY_ELENA, BLOOD, BODY_CATH,
                CLOCK, CELLAR, CABINET_CLOSED, CABINET_OPEN, CABINET_HIDE, SACK_OBJ,
                LADDER_UP, LADDER_DOWN, WINCH_OBJ, GATE_CLOSED, GATE_OPEN,
                CANDLE_MOVE, CANDLE_IDLE, CABBAGE_SCENERY, STAIRS_TOWER,
                STAIRS_T1_DOWN, STAIRS_T1_UP, STAIRS_T2_DOWN, STAIRS_T2_UP, STAIRS_T3_DOWN};
    }
    @Override public int[] itemIds() {
        return new int[]{KEY_ANNA, KEY_ELENA, CLOTH_A, CLOTH_B, HYMN, LETTERS_ITEM, NOTEBOOK, CABBAGE, LAMP,
                ROBE_TOP, HOOD, ROBE_BOTTOM, SYMBOL};
    }

    // ================================================================= hooks
    @Override public boolean handlesNpc(Player p, NPC n, int option) {
        if (!valid(p) || n == null) return false;
        int id = n.getId();
        if (option == 1) {
            return id == CATHERINA || id == BENITA || id == ELENA || id == CECILIA || id == DEBORA || id == FEET
                    || id == ANNA || id == VALERIO || id == VALERIO_OUT || id == KILLER_TALK;
        }
        if (option == 1 || option == 2) {
            if (id == KILLER_CATCH || id == KILLER_KO) return stage(p) == TRAP_SET;
        }
        return false;
    }
    @Override public void interactNpc(Player p, NPC n, int option) {
        int id = n.getId();
        if (id == CATHERINA) talk.catherina(p, n);
        else if (id == BENITA) talk.benita(p, n);
        else if (id == ELENA) talk.elena(p, n);
        else if (id == CECILIA) talk.cecilia(p, n);
        else if (id == DEBORA || id == FEET) talk.debora(p, n);
        else if (id == VALERIO || id == VALERIO_OUT) talk.valerio(p, n);
        else if (id == ANNA || id == KILLER_TALK) talk.anna(p, n);
        else if (id == KILLER_CATCH || id == KILLER_KO) talk.knockKiller(p, n);
    }

    @Override public boolean acceptsObject(Player p, WorldObject o, int option) {
        if (!valid(p) || o == null) return false;
        int id = o.getId(), s = stage(p);
        if (id == CABBAGE_SCENERY) return option == 2 && s >= CATHERINA_DEAD;
        if (option != 1) return false;
        if (id == BED_ANNA || id == WINDOW_OPEN || id == BED_DORM || id == BED_INFIRM) return s >= STARTED && s < QUESTIONED;
        if (id == CLOCK) return s >= STARTED;
        if (id == CELLAR || id == BLOOD || id == BODY_ELENA || id == CABINET_CLOSED || id == CABINET_OPEN
                || id == CABINET_HIDE || id == SACK_OBJ || id == BED_ELENA) return s >= REPORTED1;
        if (id == LADDER_UP || id == LADDER_DOWN || id == WINCH_OBJ || id == BODY_CATH) return s >= REPORTED2;
        if (id == CANDLE_MOVE || id == CANDLE_IDLE) return s >= CATHERINA_DEAD;
        if (id == STAIRS_TOWER || id == STAIRS_T1_DOWN || id == STAIRS_T1_UP || id == STAIRS_T2_DOWN
                || id == STAIRS_T2_UP || id == STAIRS_T3_DOWN || id == GATE_CLOSED || id == GATE_OPEN)
            return s >= STARTED;
        return false;
    }
    @Override public boolean acceptsItemOnObject(Player p, WorldObject o, int itemId) {
        if (!valid(p) || o == null) return false;
        int id = o.getId();
        if ((id == CANDLE_MOVE || id == CANDLE_IDLE) && itemId == CABBAGE) return stage(p) >= CATHERINA_DEAD;
        if ((id == CANDLE_MOVE || id == CANDLE_IDLE) && (itemId == ROBE_TOP || itemId == HOOD || itemId == ROBE_BOTTOM || itemId == SYMBOL))
            return flag(p, CABBAGE_ON);
        return false;
    }
    @Override public void useItemOnObject(Player p, WorldObject o, int slot, int itemId) {
        int id = o.getId();
        if ((id == CANDLE_MOVE || id == CANDLE_IDLE) && itemId == CABBAGE) {
            if (!Native950QuestExchange.owns(p, CABBAGE)) return;
            p.getInventory().deleteItem(CABBAGE, 1);
            addFlag(p, CABBAGE_ON);
            p.sendMessage("You balance a cabbage on the candelabrum.");
            return;
        }
        if ((id == CANDLE_MOVE || id == CANDLE_IDLE) && flag(p, CABBAGE_ON)
                && (itemId == ROBE_TOP || itemId == HOOD || itemId == ROBE_BOTTOM || itemId == SYMBOL)) {
            for (int robe : new int[]{ROBE_TOP, HOOD, ROBE_BOTTOM, SYMBOL}) {
                if (Native950QuestExchange.owns(p, robe)) p.getInventory().deleteItem(robe, 1);
            }
            addFlag(p, ROBES_ON);
            p.sendMessage("You dress Sister Cabbage in Citharede robes.");
        }
    }
    @Override public void useObject(Player p, WorldObject o, int option) {
        int id = o.getId();
        if (id == BED_ANNA) {
            if (!flag(p, ANNA_BED)) {
                giveOrMsg(p, CLOTH_A, "You find a cloth fragment under the bed.");
                addFlag(p, ANNA_BED);
            } else p.sendMessage("You've already searched the bed.");
            return;
        }
        if (id == WINDOW_OPEN) {
            if (!flag(p, ANNA_WINDOW)) {
                addFlag(p, ANNA_WINDOW);
                p.sendMessage("The window was broken from the inside.");
            } else p.sendMessage("Nothing more to learn from the window.");
            return;
        }
        if (id == BED_DORM) {
            if (!flag(p, DORM_CLOTH)) {
                giveOrMsg(p, CLOTH_B, "You find another cloth fragment.");
                addFlag(p, DORM_CLOTH);
            } else p.sendMessage("You've already searched this bed.");
            return;
        }
        if (id == BED_INFIRM) {
            if (!flag(p, ANNA_BODY)) {
                addFlag(p, ANNA_BODY);
                p.sendMessage("You examine Sister Anna's wounds - claw marks, carefully prepared for burial.");
            } else p.sendMessage("You've already examined the body.");
            return;
        }
        if (id == CLOCK) { operateClock(p); return; }
        if (id == CELLAR) {
            if (p.getY() >= 9000) {
                p.setNextWorldTile(new WorldTile(3452, 3171, 0));
                p.sendMessage("You climb out of the cellar.");
            } else {
                p.setNextWorldTile(CELLAR_LAND);
                p.sendMessage("You descend into the cellar.");
            }
            return;
        }
        if (id == BLOOD) {
            if (stage(p) >= REPORTED1) { addFlag(p, ELENA_BLOOD); p.sendMessage("Fresh bloodstains lead from the stairs."); }
            return;
        }
        if (id == BODY_ELENA) {
            if (stage(p) >= REPORTED1) { addFlag(p, ELENA_BODY); p.sendMessage("Sister Elena's body shows the same claw marks."); }
            return;
        }
        if (id == CABINET_CLOSED || id == CABINET_OPEN || id == CABINET_HIDE) {
            if (flag(p, ROBES_ON) && at(p, CATHERINA_DEAD)) {
                addFlag(p, HIDING);
                p.sendMessage("You hide. The Killer attacks Sister Cabbage - now!");
                advance(p, CATHERINA_DEAD, TRAP_SET);
                Native950QuestKills.summon(p, this, 0, KILLER_KO, CELLAR_LAND, 0);
                return;
            }
            if (stage(p) >= CATHERINA_DEAD) {
                giveRobes(p);
                return;
            }
            if (stage(p) >= REPORTED1) {
                addFlag(p, CABINET);
                p.sendMessage("You search the robe cabinet.");
            }
            return;
        }
        if (id == SACK_OBJ) {
            if (stage(p) >= REPORTED1) { addFlag(p, SACK); p.sendMessage("You find scraps linking Elena to the troubadours."); }
            return;
        }
        if (id == BED_ELENA) {
            if (stage(p) >= REPORTED1 && Native950QuestExchange.owns(p, KEY_ELENA)) {
                if (!Native950QuestExchange.owns(p, LETTERS_ITEM)) {
                    giveOrMsg(p, LETTERS_ITEM, "You find a bundle of letters. Read them.");
                } else p.sendMessage("You've already taken the letters.");
            } else p.sendMessage("The cell is locked. You need Sister Elena's cell key.");
            return;
        }
        if (id == LADDER_UP) { p.setNextWorldTile(new WorldTile(3415, 3160, 1)); return; }
        if (id == LADDER_DOWN) { p.setNextWorldTile(new WorldTile(3415, 3160, 0)); return; }
        if (id == WINCH_OBJ) {
            addFlag(p, WINCH);
            p.sendMessage("You operate the winch. The portcullis rises.");
            return;
        }
        if (id == BODY_CATH) {
            p.sendMessage("Sister Catherina... too late.");
            return;
        }
        if (id == CABBAGE_SCENERY) {
            if (!p.getInventory().hasFreeSlots()) { p.sendMessage("You need inventory space."); return; }
            p.getInventory().addItem(new Item(CABBAGE, 1));
            p.sendMessage("You pick a cabbage.");
            return;
        }
        if (id == CANDLE_MOVE || id == CANDLE_IDLE) {
            addFlag(p, CANDLE_MOVED);
            p.sendMessage("You move the candelabrum beside the reliquary.");
            return;
        }
        if (id == GATE_OPEN || id == GATE_CLOSED) {
            p.sendMessage(flag(p, WINCH) ? "You pass through the gate." : "The portcullis is down. Operate the winch.");
            return;
        }
        if (id == STAIRS_TOWER) {
            if (stage(p) == TRAP_SET) {
                advance(p, TRAP_SET, TOWER);
                p.setNextWorldTile(TOWER_TOP);
                p.sendMessage("The Killer flees to the clock tower with Sister Debora!");
            } else p.setNextWorldTile(new WorldTile(3446, 3174, 1));
            return;
        }
        if (id == STAIRS_T1_DOWN) { p.setNextWorldTile(new WorldTile(3446, 3174, 0)); return; }
        if (id == STAIRS_T1_UP) { p.setNextWorldTile(new WorldTile(3448, 3179, 2)); return; }
        if (id == STAIRS_T2_DOWN) { p.setNextWorldTile(new WorldTile(3449, 3177, 1)); return; }
        if (id == STAIRS_T2_UP) { p.setNextWorldTile(TOWER_TOP); return; }
        if (id == STAIRS_T3_DOWN) { p.setNextWorldTile(new WorldTile(3451, 3175, 2)); }
    }

    private void operateClock(Player p) {
        Object o = p.getTemporaryAttributtes().get(ATTR_CLOCK);
        int pos = o instanceof Integer ? (Integer) o : 3; // start off-12
        pos = (pos + 1) % 12;
        p.getTemporaryAttributtes().put(ATTR_CLOCK, pos);
        if (pos == 0) {
            p.sendMessage("The clock strikes twelve.");
            if (stage(p) >= STARTED && stage(p) < QUESTIONED) {
                addFlag(p, CLOCK_DEBORA);
                p.sendMessage("Sister Debora crawls out from under the mechanism.");
                publish(p);
            }
            if (at(p, TOWER)) {
                addFlag(p, CLOCK_FINALE);
                p.sendMessage("The bell rings. Sister Anna recoils!");
            }
        } else {
            p.sendMessage("The clock hands move. It now shows " + (pos == 0 ? 12 : pos) + ".");
        }
    }

    private void giveOrMsg(Player p, int id, String msg) {
        if (!p.getInventory().hasFreeSlots() && !Native950QuestExchange.owns(p, id)) {
            p.sendMessage("You need inventory space.");
            return;
        }
        if (!Native950QuestExchange.owns(p, id)) p.getInventory().addItem(new Item(id, 1));
        p.sendMessage(msg);
    }
    private void giveRobes(Player p) {
        int[] robes = {HOOD, ROBE_TOP, ROBE_BOTTOM, SYMBOL};
        int need = 0;
        for (int id : robes) if (!Native950QuestExchange.owns(p, id)) need++;
        if (need > 0 && p.getInventory().getFreeSlots() < need) {
            p.sendMessage("You need inventory space for the Citharede robes.");
            return;
        }
        for (int id : robes) {
            if (!Native950QuestExchange.owns(p, id)) p.getInventory().addItem(new Item(id, 1));
        }
        p.sendMessage("You take a set of Citharede robes from the cabinet.");
    }

    @Override public boolean handlesItem(Player p, int id, String option) {
        if (!valid(p)) return false;
        if ((id == LETTERS_ITEM || id == NOTEBOOK || id == HYMN) && "Read".equalsIgnoreCase(option)) return true;
        if (id == LAMP && "Rub".equalsIgnoreCase(option)) return stage(p) >= COMPLETE;
        return false;
    }
    @Override public void useInventory(Player p, int slot, int id, String option) {
        if (id == LETTERS_ITEM) {
            p.sendMessage("The letters reveal Elena's secret meetings with Valerio.");
            addFlag(p, LETTERS);
            return;
        }
        if (id == NOTEBOOK) {
            p.sendMessage("Your investigator's notebook tracks clues around the abbey.");
            return;
        }
        if (id == HYMN) {
            p.sendMessage("A hymn to Saint Elspeth - her piercing note that slew a demon.");
            return;
        }
        if (id == LAMP) Native950QuestLamps.rub(p, slot, id, Skills.PRAYER);
    }

    @Override public boolean start(Player p) {
        if (!super.start(p)) return false;
        if (p.getInventory().getFreeSlots() < 2) {
            p.sendMessage("You need space for a notebook and a key.");
            // still started; Benita will hand items on talk
        }
        return true;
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
            case SCENE1:
                if ((f & SCENE1_ALL) != SCENE1_ALL)
                    return Native950QuestGuide.Target.tile(BENITA_TILE, "Inspect Anna's cell, dorm, and the infirmary.");
                return guideSuspect(f);
            case QUESTIONED:
                return Native950QuestGuide.Target.npc(BENITA_TILE, "Report your findings to Abbess Benita.", BENITA);
            case REPORTED1:
            case SCENE2:
                if ((f & SCENE2_ALL) != SCENE2_ALL)
                    return Native950QuestGuide.Target.object(CELLAR_LAND, CELLAR, "Gather every clue in the cellar.");
                return Native950QuestGuide.Target.npc(BENITA_TILE, "Report Elena's murder clues to Benita.", BENITA);
            case REPORTED2:
                return Native950QuestGuide.Target.npc(CATHERINA_OUT, "Bring Sister Catherina back inside.", CATHERINA);
            case CATHERINA_DEAD:
                if ((f & WINCH) == 0)
                    return Native950QuestGuide.Target.object(CELLAR_LAND, WINCH_OBJ, "Operate the cellar winch.");
                return Native950QuestGuide.Target.npc(BENITA_TILE, "Plan a trap with Abbess Benita.", BENITA);
            case TRAP_SET:
                return Native950QuestGuide.Target.object(FEET_TILE, STAIRS_TOWER, "Chase The Killer to the clock tower.");
            case TOWER:
                return Native950QuestGuide.Target.npc(TOWER_TOP, "Confront Sister Anna on the clock tower.", ANNA, KILLER_TALK);
            default:
                return null;
        }
    }

    private Native950QuestGuide.Target guideSuspect(int flags) {
        if ((flags & Q_VALERIO) == 0)
            return Native950QuestGuide.Target.npc(VALERIO_TILE, "Question Valerio.", VALERIO_OUT);
        if ((flags & Q_ELENA) == 0)
            return Native950QuestGuide.Target.npc(ELENA_TILE, "Question Sister Elena.", ELENA);
        if ((flags & Q_CECILIA) == 0)
            return Native950QuestGuide.Target.npc(CECILIA_TILE, "Question Sister Cecilia.", CECILIA);
        if ((flags & Q_CATHERINA) == 0)
            return Native950QuestGuide.Target.npc(CATHERINA_CHAPEL, "Question Sister Catherina.", CATHERINA);
        if ((flags & Q_DEBORA) == 0)
            return Native950QuestGuide.Target.object(FEET_TILE, CLOCK, "Set the clock to 12, then question Debora.");
        return Native950QuestGuide.Target.npc(BENITA_TILE, "Return to Abbess Benita with your findings.", BENITA);
    }
}
