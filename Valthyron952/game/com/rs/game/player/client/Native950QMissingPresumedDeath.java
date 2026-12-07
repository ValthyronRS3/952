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
 * Missing, Presumed Death (catalogue key 200, definition 364, varbit 20621: started 1, completed 100).
 * RS3 wiki Quick guide and article, read 31 Oct 2026. Free to play, 2 quest points.
 *
 * <p><b>Stages</b> of varbit 20621:
 * <pre>
 *   1 STARTED     notebook; investigate first Silvarea crime scene
 *  10 SCENE1      reported scene-1 clues; seek Odd Old Man
 *  20 WITNESS     Odd Old Man persuaded; report to Samwell
 *  30 SCENE2      elf trail + Blaze Sharpeye
 *  40 VALINA      Wizard Valina questioned
 *  50 ICTH        Icthlarin; defeat Silvarea wights; invitation box
 *  60 CITADEL     Empyrean Citadel; maze to light room
 *  70 LIGHTS      levers on; light-room wights cleared
 *  80 SHADOW      shadow-caster puzzle solved
 *  90 RIDDLES     Statue of Death riddles solved; ascension invite
 *  95 FREED       Death freed from Strisath's rampage
 * 100 COMPLETE    rewarded by Brother Samwell
 * </pre>
 *
 * <p><b>Flags</b> (quest bits; {@link Native950QuestRewards#DELIVERED} is framework bit 30):
 * scene clues, witness/blaze/valina, lever trio, shadow rotations packed, riddle step,
 * flame stamps, post-quest statue claims.
 *
 * <p><b>Approximations.</b> Crystal trail is eastward object investigates. Citadel maze parkour is
 * sequential window/obstacle/rock interactions with teleports. Light-room wights take damage only
 * near lever light tiles. Shadow puzzle tracks four caster rotate counts (wiki solution).
 * Flame stamping is object clicks on flame multilocs. Dragonkin fireballs / Icthlarin shield HP
 * are not simulated - freeing Death completes the sequence. Post-quest death animations are messages.
 * Scaled wight combat uses catalogue profiles when available.
 */
final class Native950QMissingPresumedDeath extends Native950QuestBase {
    static final int KEY = 200, DEFINITION = 364, QUEST_VARBIT = 20621, BASE_VARP = 3885;

    static final int STARTED = 1, SCENE1 = 10, WITNESS = 20, SCENE2 = 30, VALINA = 40, ICTH = 50,
            CITADEL = 60, LIGHTS = 70, SHADOW = 80, RIDDLES = 90, FREED = 95, COMPLETE = 100;
    static final int[] STAGES = {STARTED, SCENE1, WITNESS, SCENE2, VALINA, ICTH, CITADEL, LIGHTS,
            SHADOW, RIDDLES, FREED, COMPLETE};

    // ---- flags -----------------------------------------------------------------------------------------------
    static final int CLUE_TORSO = 1, CLUE_RING = 1 << 1, CLUE_ARROW = 1 << 2, CLUE_SOUL1 = 1 << 3;
    static final int SCENE1_ALL = CLUE_TORSO | CLUE_RING | CLUE_ARROW;
    static final int CLUE_ELF = 1 << 4, CLUE_NECK = 1 << 5, CLUE_CLOTH = 1 << 6, CLUE_LETTER = 1 << 7, CLUE_SOUL2 = 1 << 8;
    static final int SCENE2_ALL = CLUE_ELF | CLUE_NECK | CLUE_CLOTH | CLUE_LETTER;
    static final int ODD_DONE = 1 << 9, BLAZE_DONE = 1 << 10, VALINA_DONE = 1 << 11;
    static final int LEV_W = 1 << 12, LEV_S = 1 << 13, LEV_E = 1 << 14;
    static final int LEVERS = LEV_W | LEV_S | LEV_E;
    static final int RIDDLE_SHIFT = 15, RIDDLE_MASK = 3 << RIDDLE_SHIFT; // 0..3
    static final int FLAME1 = 1 << 17, FLAME2 = 1 << 18;
    static final int CLAIM_LAMPS = 1 << 19, CLAIM_AMULETS = 1 << 20, CLAIM_ANIMS = 1 << 21;
    /** Shadow caster counts packed: 3 bits each for BL,TL,TR,BR (bits 22 unused - use temp attrs instead). */

    // ---- NPCs ------------------------------------------------------------------------------------------------
    static final int SAMWELL = 18458, ODD = 9173, BLAZE = 5191, VALINA_NPC = 16186;
    static final int ICTHLARIN = 18465, DEATH = 18516, SLISKE = 18502;
    static final int STATUE_NPC = 18500, BARROWS = 18475;
    static final int WIGHT = 18467, WIGHT_FOOT = 18496, WIGHT_RANGER = 18497;

    // ---- objects ---------------------------------------------------------------------------------------------
    static final int MONK = 87700, PLANT = 87718, TREE_ARROW = 87712, ELF = 87706;
    static final int PLANT2 = 87719, CLOTHING = 87721, BENCH = 87727, BOX_INVITE = 87714;
    static final int WINDOW = 87745, OBSTACLE = 87748, DOOR_N = 87730, DOOR_E = 87732, DOOR_S = 87734;
    static final int LEVER_A = 87763, LEVER_B = 87764, LEVER_C = 87765;
    /** Wiki solution: BL×1, TL×2, TR×3, BR×1. Map coords: W/S, W/N, E/N, E/S. */
    static final int CASTER_BL = 87645, CASTER_TL = 87646, CASTER_TR = 87644, CASTER_BR = 87643;
    static final int PANEL = 87685, CHEST1 = 87783, CHEST2 = 87784, CHEST3 = 87785, PLINTH = 87774;
    static final int CAGE = 87793, FLAME = 87792, STATUE_OBJ = 87800, DROP = 87744;

    // ---- items -----------------------------------------------------------------------------------------------
    static final int NOTEBOOK = 29738, RING = 29739, NECKLACE = 29740, LETTER = 29741;
    static final int INVITE_BOX = 29742, ASCENSION = 29751;
    static final int SAND = 29744, WATER = 29747, SHADOW_ITEM = 29743;
    static final int LAMP_COMBAT = 29752, LAMP_AGILITY = 29753, LAMP_PRAYER = 29754;
    static final int BOOK = 29755, LAMP_ANY = 29756, LAMP_HP = 29757, LAMP_THIEV = 29758;
    static final int AMULET = 29759, MASK_LIGHT = 29760, MASK_SHADOW = 29761;

    // ---- tiles -----------------------------------------------------------------------------------------------
    static final WorldTile SAMWELL_TILE = t(3378, 3486, 0), ODD_TILE = t(3388, 3517, 0);
    static final WorldTile BLAZE_TILE = t(3394, 3469, 0), VALINA_TILE = t(3101, 3169, 0);
    static final WorldTile CITADEL_LAND = t(3785, 4520, 1), LIGHT_ROOM = t(3785, 4540, 1);
    static final WorldTile SHADOW_ROOM = t(3788, 4554, 1), RIDDLE_ROOM = t(3787, 4385, 1);
    static final WorldTile ASCENSION_ROOM = t(3785, 4510, 1), LIGHT_SPOT = t(3785, 4542, 1);

    static final String ATTR_CAST_BL = "mpd-cbl", ATTR_CAST_TL = "mpd-ctl", ATTR_CAST_TR = "mpd-ctr", ATTR_CAST_BR = "mpd-cbr";
    static final String ATTR_MAZE = "mpd-maze", ATTR_WIGHT_WAVE = "mpd-wave";

    static final Native950QuestRewards.Reward REWARD = Native950QuestRewards.Reward.of(
            new Item(LAMP_COMBAT, 1), new Item(LAMP_AGILITY, 1), new Item(LAMP_PRAYER, 1),
            new Item(MASK_LIGHT, 1), new Item(BOOK, 1), new Item(INVITE_BOX, 1));

    private static final List<Native950QuestSpawns.Spawn> SPAWNS;
    static {
        List<Native950QuestSpawns.Spawn> rows = new ArrayList<Native950QuestSpawns.Spawn>();
        rows.add(Native950QuestSpawns.at(SAMWELL, SAMWELL_TILE.getX(), SAMWELL_TILE.getY(), 0)
                .shownTo((v, n) -> module() != null && module().valid(v)));
        rows.add(Native950QuestSpawns.at(ODD, ODD_TILE.getX(), ODD_TILE.getY(), 0)
                .shownTo((v, n) -> module() != null && module().valid(v) && module().stage(v) >= SCENE1 && module().stage(v) < SCENE2));
        rows.add(Native950QuestSpawns.at(BLAZE, BLAZE_TILE.getX(), BLAZE_TILE.getY(), 0)
                .shownTo((v, n) -> module() != null && module().valid(v) && module().stage(v) >= WITNESS && module().stage(v) < VALINA));
        rows.add(Native950QuestSpawns.at(VALINA_NPC, VALINA_TILE.getX(), VALINA_TILE.getY(), 0)
                .shownTo((v, n) -> module() != null && module().valid(v) && module().stage(v) >= SCENE2 && module().stage(v) < ICTH));
        rows.add(Native950QuestSpawns.at(ICTHLARIN, SAMWELL_TILE.getX() + 2, SAMWELL_TILE.getY(), 0)
                .shownTo((v, n) -> module() != null && module().valid(v) && module().stage(v) == ICTH));
        rows.add(Native950QuestSpawns.at(ICTHLARIN, CITADEL_LAND.getX(), CITADEL_LAND.getY(), 1)
                .shownTo((v, n) -> module() != null && module().valid(v) && module().stage(v) >= CITADEL && module().stage(v) < FREED));
        rows.add(Native950QuestSpawns.at(ICTHLARIN, ASCENSION_ROOM.getX(), ASCENSION_ROOM.getY(), 1)
                .shownTo((v, n) -> module() != null && module().valid(v) && module().stage(v) == RIDDLES));
        rows.add(Native950QuestSpawns.at(DEATH, ASCENSION_ROOM.getX() - 3, ASCENSION_ROOM.getY() + 2, 1)
                .shownTo((v, n) -> module() != null && module().valid(v) && module().stage(v) == RIDDLES
                        && module().flag(v, FLAME1) && module().flag(v, FLAME2)));
        rows.add(Native950QuestSpawns.at(BARROWS, ASCENSION_ROOM.getX() + 2, ASCENSION_ROOM.getY() - 2, 1)
                .shownTo((v, n) -> module() != null && module().valid(v) && module().stage(v) == RIDDLES));
        rows.add(Native950QuestSpawns.at(STATUE_NPC, RIDDLE_ROOM.getX(), RIDDLE_ROOM.getY(), 1)
                .shownTo((v, n) -> module() != null && module().valid(v) && module().stage(v) >= SHADOW));
        SPAWNS = Collections.unmodifiableList(rows);
    }

    final Native950QMissingPresumedDeathTalk talk = new Native950QMissingPresumedDeathTalk(this);
    final Native950QMissingPresumedDeathCitadel citadel = new Native950QMissingPresumedDeathCitadel(this);

    Native950QMissingPresumedDeath() { super(KEY, DEFINITION, "Missing, Presumed Death"); }

    static Native950QMissingPresumedDeath module() {
        Object m = Native950QuestRegistry.implementation(KEY);
        return m instanceof Native950QMissingPresumedDeath ? (Native950QMissingPresumedDeath) m : null;
    }
    static WorldTile t(int x, int y, int z) { return new WorldTile(x, y, z); }
    static boolean isStage(int s) { for (int v : STAGES) if (v == s) return true; return false; }

    boolean flag(Player p, int mask) { return valid(p) && (questFlags(p) & mask) == mask; }
    static int riddle(int flags) { return (flags & RIDDLE_MASK) >>> RIDDLE_SHIFT; }
    static int withRiddle(int flags, int n) { return (flags & ~RIDDLE_MASK) | ((n & 3) << RIDDLE_SHIFT); }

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
        if (s == STARTED && (f & SCENE1_ALL) == SCENE1_ALL) { /* wait for Samwell report */ }
        if (s == LIGHTS && (f & LEVERS) == LEVERS) { /* combat clears separately */ }
    }

    // ================================================================= state
    @Override protected boolean legal(int stage, int flags) {
        if (stage == 0) return flags == 0;
        if (!isStage(stage)) return false;
        if (riddle(flags) > 3) return false;
        int allow = SCENE1_ALL | CLUE_SOUL1 | SCENE2_ALL | CLUE_SOUL2 | ODD_DONE | BLAZE_DONE | VALINA_DONE
                | LEVERS | RIDDLE_MASK | FLAME1 | FLAME2 | CLAIM_LAMPS | CLAIM_AMULETS | CLAIM_ANIMS;
        if ((flags & ~allow) != 0) return false;
        if (stage >= SCENE1 && (flags & SCENE1_ALL) != SCENE1_ALL) return false;
        if (stage >= WITNESS && (flags & ODD_DONE) == 0) return false;
        if (stage >= SCENE2 && ((flags & SCENE2_ALL) != SCENE2_ALL || (flags & BLAZE_DONE) == 0)) return false;
        if (stage >= VALINA && (flags & VALINA_DONE) == 0) return false;
        if (stage >= SHADOW && (flags & LEVERS) != LEVERS) return false;
        if (stage > RIDDLES && riddle(flags) < 3) return false;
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
            case STARTED: lines.add("Investigate the murdered monks near Brother Samwell."); break;
            case SCENE1: lines.add("Ask the Odd Old Man up the quarry what he saw."); break;
            case WITNESS: lines.add("Follow the crystals east; investigate the elf and speak to Blaze Sharpeye."); break;
            case SCENE2: lines.add("Ask Wizard Valina at the Wizards' Tower about the clues."); break;
            case VALINA: lines.add("Return to Brother Samwell with your conclusions."); break;
            case ICTH: lines.add("Defeat Sliske's wights with Icthlarin, then open the invitation box."); break;
            case CITADEL: lines.add("Navigate Sliske's maze to the northern light chamber."); break;
            case LIGHTS: lines.add("Pull the three levers and kill the wights in the light."); break;
            case SHADOW: lines.add("Solve the shadow-caster puzzle on the viewing panel."); break;
            case RIDDLES: lines.add("Answer the Statue of Death, then free Death during Sliske's ascension."); break;
            case FREED: lines.add("Speak to Brother Samwell in Silvarea."); break;
            default: break;
        }
        return lines;
    }
    @Override protected String owedLine(Player p) { return "Make room in your backpack, then collect your reward from Brother Samwell."; }
    @Override public int[] completedState() { return new int[]{COMPLETE, Native950QuestRewards.DELIVERED}; }
    @Override public WorldTile devTile() { return new WorldTile(SAMWELL_TILE); }
    @Override public List<Native950QuestSpawns.Spawn> spawns() { return SPAWNS; }

    // ================================================================= verify
    @Override protected void verifyMore(Native950QuestCatalog.Quest q) {
        if (!varbit() || variable() != QUEST_VARBIT || started() != STARTED || completed() != COMPLETE)
            throw new IllegalStateException("Missing, Presumed Death state var changed");
        if (q.members || q.points != 2 || !q.skills.isEmpty() || !q.prerequisites.isEmpty())
            throw new IllegalStateException("Missing, Presumed Death requirements changed");
        VarBitDefinitions bit = VarBitDefinitions.getClientVarpBitDefinitions(QUEST_VARBIT);
        if (bit.baseVar != BASE_VARP || bit.startBit != 0 || bit.endBit != 6)
            throw new IllegalStateException("Varbit 20621 layout changed");
        if (!q.text(7814).contains("Brother Samwell")) throw new IllegalStateException("Start text changed");
        npc(SAMWELL, "Brother Samwell", "Talk to"); npc(ODD, "Odd Old Man", "Talk to");
        npc(BLAZE, "Blaze Sharpeye", "Talk to"); npc(VALINA_NPC, "Wizard Valina", "Talk to");
        npc(ICTHLARIN, "Icthlarin", "Talk to"); npc(DEATH, "Death", "Talk to");
        npc(SLISKE, "Sliske", "Talk to"); npc(BARROWS, "Ahrim the Blighted", "Talk to");
        pinName(STATUE_NPC, "Statue of Death"); // dialogue via object 87800; NPC shell has no Talk to
        pinItem(NOTEBOOK, "Investigator's notebook"); pinItem(RING, "Lost ring");
        pinItem(NECKLACE, "Lost necklace"); pinItem(LETTER, "Mysterious letter");
        pinItem(INVITE_BOX, "Invitation box"); pinItem(LAMP_COMBAT, "Combat lamp");
        pinItem(LAMP_AGILITY, "Agility lamp"); pinItem(LAMP_PRAYER, "Prayer lamp");
        pinItem(BOOK, "Book of the underworld"); pinItem(MASK_LIGHT, "Mask of Sliske, Light");
        ItemDefinitions combat = ItemDefinitions.getItemDefinitions(LAMP_COMBAT);
        if (combat.getCSOpcode(58) != 1500) throw new IllegalStateException("Combat lamp XP param changed");
        pinObject(MONK, "Slaughtered monk", "Investigate"); pinObject(PANEL, "Viewing panel", "Use");
        pinObject(LEVER_A, "Lever", "Pull"); pinObject(STATUE_OBJ, "Statue of Death", "Talk to");
    }
    private static void npc(int id, String name, String opt) {
        NPCDefinitions d = NPCDefinitions.getNPCDefinitions(id);
        if (!name.equals(d.getName())) throw new IllegalStateException("NPC " + id + " name: " + d.getName());
        boolean found = false;
        if (d.menuOptions != null) for (String o : d.menuOptions) if (opt.equals(o)) found = true;
        if (!found) throw new IllegalStateException("NPC " + id + " missing " + opt);
    }
    private static void pinName(int id, String name) {
        NPCDefinitions d = NPCDefinitions.getNPCDefinitions(id);
        if (!name.equals(d.getName())) throw new IllegalStateException("NPC " + id + " name: " + d.getName());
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
        return new int[]{SAMWELL, ODD, BLAZE, VALINA_NPC, ICTHLARIN, DEATH, SLISKE, STATUE_NPC, BARROWS,
                WIGHT, WIGHT_FOOT, WIGHT_RANGER};
    }
    @Override public int[] objectIds() {
        return new int[]{MONK, PLANT, TREE_ARROW, ELF, PLANT2, CLOTHING, BENCH, BOX_INVITE,
                WINDOW, OBSTACLE, DOOR_N, DOOR_E, DOOR_S, LEVER_A, LEVER_B, LEVER_C,
                CASTER_BL, CASTER_TL, CASTER_TR, CASTER_BR, PANEL, CHEST1, CHEST2, CHEST3, PLINTH,
                CAGE, FLAME, STATUE_OBJ, DROP};
    }
    @Override public int[] itemIds() {
        return new int[]{NOTEBOOK, RING, NECKLACE, LETTER, INVITE_BOX, ASCENSION, SAND, WATER, SHADOW_ITEM,
                LAMP_COMBAT, LAMP_AGILITY, LAMP_PRAYER, BOOK, LAMP_ANY, LAMP_HP, LAMP_THIEV, AMULET,
                MASK_LIGHT, MASK_SHADOW};
    }

    // ================================================================= hooks
    @Override public boolean handlesNpc(Player p, NPC n, int option) {
        if (!valid(p) || n == null || option != 1) return false;
        int id = n.getId();
        return id == SAMWELL || id == ODD || id == BLAZE || id == VALINA_NPC || id == ICTHLARIN
                || id == DEATH || id == STATUE_NPC || id == BARROWS || id == SLISKE;
    }
    @Override public void interactNpc(Player p, NPC n, int option) {
        int id = n.getId();
        if (id == SAMWELL) talk.samwell(p, n);
        else if (id == ODD) talk.odd(p, n);
        else if (id == BLAZE) talk.blaze(p, n);
        else if (id == VALINA_NPC) talk.valina(p, n);
        else if (id == ICTHLARIN) talk.icthlarin(p, n);
        else if (id == DEATH) talk.death(p, n);
        else if (id == STATUE_NPC) talk.statue(p, n);
        else if (id == BARROWS) talk.barrows(p, n);
        else if (id == SLISKE) talk.sliske(p, n);
    }

    @Override public boolean acceptsObject(Player p, WorldObject o, int option) {
        if (!valid(p) || o == null) return false;
        int id = o.getId(), s = stage(p);
        if (option == 1) {
            if (id == MONK || id == PLANT || id == TREE_ARROW) return s == STARTED;
            if (id == ELF || id == PLANT2 || id == CLOTHING || id == BENCH) return s >= WITNESS && s <= SCENE2;
            if (id == WINDOW || id == OBSTACLE || id == DOOR_N || id == DOOR_E || id == DOOR_S || id == DROP)
                return s >= CITADEL && s < FREED;
            if (id == LEVER_A || id == LEVER_B || id == LEVER_C) return s == CITADEL || s == LIGHTS;
            if (id == CASTER_BL || id == CASTER_TL || id == CASTER_TR || id == CASTER_BR || id == PANEL)
                return s == LIGHTS || s == SHADOW;
            if (id == CHEST1 || id == CHEST2 || id == CHEST3 || id == PLINTH) return s == SHADOW || s == RIDDLES;
            if (id == CAGE || id == FLAME) return s == RIDDLES;
            if (id == STATUE_OBJ) return s >= SHADOW;
            return false;
        }
        if (option == 2 && id == STATUE_OBJ) return s >= COMPLETE;
        return false;
    }
    @Override public void useObject(Player p, WorldObject o, int option) {
        int id = o.getId();
        if (id == MONK) { addFlag(p, CLUE_TORSO); p.sendMessage("The monk's torso shows deep claw-like wounds."); return; }
        if (id == PLANT) {
            give(p, RING, "You find a lost ring in the plant.");
            addFlag(p, CLUE_RING);
            return;
        }
        if (id == TREE_ARROW) { addFlag(p, CLUE_ARROW); p.sendMessage("An arrow is lodged in the tree - not elven make."); return; }
        if (id == ELF) { addFlag(p, CLUE_ELF); addFlag(p, CLUE_SOUL2); p.sendMessage("You investigate the elf ranger and hear her trapped soul."); return; }
        if (id == PLANT2) { give(p, NECKLACE, "You find a lost necklace."); addFlag(p, CLUE_NECK); return; }
        if (id == CLOTHING) { addFlag(p, CLUE_CLOTH); p.sendMessage("Torn blue clothing hangs on the fence."); return; }
        if (id == BENCH) { give(p, LETTER, "You find a mysterious letter on the bench."); addFlag(p, CLUE_LETTER); return; }
        if (id == STATUE_OBJ) {
            if (option == 2) {
                if (!Native950QuestExchange.owns(p, MASK_SHADOW) && p.getInventory().hasFreeSlots()) {
                    p.getInventory().addItem(new Item(MASK_SHADOW, 1));
                    p.sendMessage("You take a Mask of Sliske, Shadow.");
                }
                return;
            }
            talk.statueObject(p);
            return;
        }
        citadel.useObject(p, o, option);
    }

    void give(Player p, int id, String msg) {
        if (!Native950QuestExchange.owns(p, id)) {
            if (!p.getInventory().hasFreeSlots()) { p.sendMessage("You need inventory space."); return; }
            p.getInventory().addItem(new Item(id, 1));
        }
        p.sendMessage(msg);
    }

    @Override public int damage(Player p, NPC n, int requested, Hit.HitLook look) {
        return citadel.damage(p, n, requested, look);
    }
    @Override public void onNpcDeath(Player killer, NPC n) { citadel.onNpcDeath(killer, n); }

    @Override public boolean handlesItem(Player p, int id, String option) {
        if (!valid(p)) return false;
        if (id == NOTEBOOK && "Read".equalsIgnoreCase(option)) return true;
        if (id == LETTER && "Read".equalsIgnoreCase(option)) return true;
        if ((id == RING || id == NECKLACE) && "Investigate".equalsIgnoreCase(option)) return true;
        if (id == INVITE_BOX && "Open".equalsIgnoreCase(option)) return stage(p) >= ICTH;
        if ((id == LAMP_COMBAT || id == LAMP_AGILITY || id == LAMP_PRAYER || id == LAMP_ANY || id == LAMP_HP || id == LAMP_THIEV)
                && "Rub".equalsIgnoreCase(option)) return stage(p) >= COMPLETE;
        if (id == BOOK && "Read".equalsIgnoreCase(option)) return true;
        return false;
    }
    @Override public void useInventory(Player p, int slot, int id, String option) {
        if (id == NOTEBOOK) { p.sendMessage("Your notebook tracks the Silvarea murders and Sliske's trail."); return; }
        if (id == LETTER) { p.sendMessage("The letter hints at a meeting beyond mortal reach - an invitation."); return; }
        if (id == RING || id == NECKLACE) { p.sendMessage("Saradominist craftsmanship. Not elven."); return; }
        if (id == INVITE_BOX) {
            if (stage(p) < ICTH) return;
            if (at(p, ICTH)) advance(p, ICTH, CITADEL);
            p.setNextWorldTile(CITADEL_LAND);
            p.sendMessage("You open the invitation box and arrive at the Empyrean Citadel.");
            return;
        }
        if (id == BOOK) { p.sendMessage("A treatise on Death, Icthlarin, and the underworld."); return; }
        if (id == LAMP_COMBAT) { talk.combatLamp(p, slot); return; }
        if (id == LAMP_AGILITY) rubFixed(p, slot, id, Skills.AGILITY);
        else if (id == LAMP_PRAYER) rubFixed(p, slot, id, Skills.PRAYER);
        else if (id == LAMP_HP) rubFixed(p, slot, id, Skills.HITPOINTS);
        else if (id == LAMP_THIEV) rubFixed(p, slot, id, Skills.THIEVING);
        else if (id == LAMP_ANY) talk.anyLamp(p, slot);
    }

    /**
     * MPD lamps store XP in param 58 directly (not ×10): combat 1500, agility 1000, prayer 500,
     * antique 30000, constitution/thieving 50000 - matches quest reward text params 7818/7821/7823.
     */
    void rubFixed(Player p, int slot, int id, int skill) {
        if (p.isXpLocked()) { p.sendMessage("Your experience is locked, so the lamp stays unrubbed."); return; }
        int min = Math.max(1, ItemDefinitions.getItemDefinitions(id).getCSOpcode(124));
        if (p.getSkills().getLevelForXp(skill) < min) {
            p.sendMessage("You need a " + Skills.SKILL_NAME[skill] + " level of at least " + min + ".");
            return;
        }
        double xp = ItemDefinitions.getItemDefinitions(id).getCSOpcode(58);
        if (xp <= 0) return;
        boolean done = Native950QuestExchange.exchangeSlot(p, slot, id, new Item[0], () -> 0,
                () -> !p.isXpLocked(),
                () -> p.getSkills().addNative950RewardXp(skill, xp));
        if (done) p.sendMessage("The lamp grants you " + (long) xp + " " + Skills.SKILL_NAME[skill] + " XP.");
    }

    @Override public boolean start(Player p) {
        if (!super.start(p)) return false;
        if (!Native950QuestExchange.owns(p, NOTEBOOK) && p.getInventory().hasFreeSlots())
            p.getInventory().addItem(new Item(NOTEBOOK, 1));
        return true;
    }

    void startWightFight(Player p) { citadel.spawnSilvareaWights(p); }

    @Override public void onLogin(Player p) {
        if (!valid(p)) return;
        int s = stage(p);
        if (s >= STARTED && s < COMPLETE) refreshGuide(p);
    }

    @Override public void onLogout(Player p) {
        citadel.clear(p);
        Native950QuestGuide.clearIfOwned(p, KEY);
    }

    @Override protected Native950QuestGuide.Target guideTarget(Player p) {
        int s = stage(p), f = questFlags(p);
        switch (s) {
            case STARTED:
                if ((f & SCENE1_ALL) != SCENE1_ALL)
                    return Native950QuestGuide.Target.object(SAMWELL_TILE, MONK,
                            "Investigate the murdered monks near Brother Samwell.");
                return Native950QuestGuide.Target.npc(SAMWELL_TILE, "Report your findings to Brother Samwell.", SAMWELL);
            case SCENE1:
                return Native950QuestGuide.Target.npc(ODD_TILE, "Ask the Odd Old Man what he saw.", ODD);
            case WITNESS:
                if ((f & SCENE2_ALL) != SCENE2_ALL)
                    return Native950QuestGuide.Target.object(BLAZE_TILE, ELF,
                            "Follow the crystals east and investigate the elf trail.");
                return Native950QuestGuide.Target.npc(BLAZE_TILE, "Speak to Blaze Sharpeye.", BLAZE);
            case SCENE2:
                return Native950QuestGuide.Target.npc(VALINA_TILE, "Ask Wizard Valina about the clues.", VALINA_NPC);
            case VALINA:
                return Native950QuestGuide.Target.npc(SAMWELL_TILE, "Return to Brother Samwell with your conclusions.", SAMWELL);
            case ICTH:
                if (!Native950QuestExchange.owns(p, INVITE_BOX))
                    return Native950QuestGuide.Target.npc(SAMWELL_TILE, "Defeat Sliske's wights with Icthlarin.", ICTHLARIN);
                return Native950QuestGuide.Target.object(SAMWELL_TILE, BOX_INVITE, "Open the invitation box.");
            case CITADEL:
                return Native950QuestGuide.Target.object(CITADEL_LAND, WINDOW, "Navigate Sliske's maze to the light chamber.");
            case LIGHTS:
                if ((f & LEVERS) != LEVERS)
                    return Native950QuestGuide.Target.object(LIGHT_ROOM, LEVER_A, "Pull the three levers in the light room.");
                return Native950QuestGuide.Target.tile(LIGHT_SPOT, "Kill the wights while standing in the light.");
            case SHADOW:
                return Native950QuestGuide.Target.object(SHADOW_ROOM, PANEL, "Solve the shadow-caster puzzle on the panel.");
            case RIDDLES:
                if (riddle(f) < 3)
                    return Native950QuestGuide.Target.object(RIDDLE_ROOM, STATUE_OBJ, "Answer the Statue of Death's riddles.");
                if (!flag(p, FLAME1) || !flag(p, FLAME2))
                    return Native950QuestGuide.Target.object(ASCENSION_ROOM, FLAME, "Stamp both flames during Sliske's ascension.");
                return Native950QuestGuide.Target.npc(ASCENSION_ROOM, "Free Death from Strisath's rampage.", DEATH);
            case FREED:
                return Native950QuestGuide.Target.npc(SAMWELL_TILE, "Speak to Brother Samwell in Silvarea.", SAMWELL);
            default:
                return null;
        }
    }
}
