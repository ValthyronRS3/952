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
 * Stolen Hearts (catalogue key 175, definition 355, varbit 11870: started 5, completed 105).
 * RS3 wiki Quick guide and Transcript:Stolen Hearts, read 31 Oct 2026. Free to play, 3 quest points.
 *
 * <p><b>Stages</b> of varbit 11870 (multiples of 5):
 * <pre>
 *  5 STARTED       accepted with Ozan
 * 10 RECRUITED     passed Khnum's Skulls recruitment test
 * 15 TAILING       agreed to follow Khnum to HQ
 * 20 JAIL          entered the abandoned jail; Leela arrives
 * 25 INTERROGATED  Khnum named Lady Keli and the shoreline escape
 * 30 FIGHTING      shoreline mercenaries engaged
 * 35 NOTE          ransom note obtained
 * 40 CREED         passphrase from Leela; travel to Al Kharid
 * 45 ROOFTOPS      palace guard refused; rooftop route unlocked
 * 55 PALACE_ROOF   parkour complete; on the palace roof
 * 60 VAULT         broke in through the skylight
 * 65 SCROLL        History of the Kharid-ib read
 * 70 WEIGHT        heavy Het weight in the backpack
 * 75 CAUGHT        weight placed; Osman confrontation
 *105 COMPLETE      passphrase accepted; rewards delivered
 * </pre>
 *
 * <p><b>Flags</b> (quest bits; {@link Native950QuestRewards#DELIVERED} is framework bit 30):
 * TITLE 0-3 in bits 0-1 (enforcer/don/swindler/dodger), PASSPHRASE 0-3 in bits 2-3,
 * PARKOUR step 0-20 in bits 4-8, MEMBERS_LAMPS claimed bit 9, SCROLL_OPEN bit 10.
 *
 * <p><b>Approximations.</b> Stalking Khnum is shortened: after agreeing to follow, enter the abandoned
 * jail east of Draynor (no distance-band mini-game). Ozan follows as a private NPC during rooftops and
 * Al Kharid travel. Parkour advances by interacting with each scenery piece in order (Ozan animation
 * waits are skipped). Het scales use a dialogue-driven two-weighing puzzle instead of the retail drag UI.
 * Members Agility/Thieving lamps are reclaimable from Osman after completion. Voice-over cutscenes are
 * force-talk and messages.
 */
final class Native950QStolenHearts extends Native950QuestBase {
    static final int KEY = 175, DEFINITION = 355, QUEST_VARBIT = 11870, BASE_VARP = 2449;

    static final int STARTED = 5, RECRUITED = 10, TAILING = 15, JAIL = 20, INTERROGATED = 25,
            FIGHTING = 30, NOTE = 35, CREED = 40, ROOFTOPS = 45, PALACE_ROOF = 55, VAULT = 60,
            SCROLL = 65, WEIGHT = 70, CAUGHT = 75, COMPLETE = 105;
    static final int[] STAGES = {STARTED, RECRUITED, TAILING, JAIL, INTERROGATED, FIGHTING, NOTE, CREED,
            ROOFTOPS, PALACE_ROOF, VAULT, SCROLL, WEIGHT, CAUGHT, COMPLETE};

    static final int TITLE_MASK = 3, PASS_SHIFT = 2, PASS_MASK = 3 << PASS_SHIFT;
    static final int PARK_SHIFT = 4, PARK_MASK = 0x1F << PARK_SHIFT;
    static final int MEMBERS_LAMPS = 1 << 9, CHEST_LOOTED = 1 << 10;

    static final int TITLE_ENFORCER = 0, TITLE_DON = 1, TITLE_SWINDLER = 2, TITLE_DODGER = 3;
    static final String[] PASSPHRASES = {"Hamazanama", "Kakolookiyam", "Scheherazade", "Zomorrodnegar"};
    static final String[] TITLES = {"the Enforcer", "Don", "the Swindler", "Artful Dodger"};

    // ---- NPCs ------------------------------------------------------------------------------------------------
    static final int OZAN = 7820, OZAN_QUEST = 15860, KHNUM = 15866, KHNUM_JAIL = 24560;
    static final int LEELA = 13172, OSMAN = 15908, PALACE_GUARD = 15901;
    static final int MERC_TALK_A = 15886, MERC_TALK_B = 15889;
    static final int MERC_FIGHT_A = 15898, MERC_FIGHT_B = 15899, JOE_FIGHT = 15897;
    static final int KELI = 15876, BOUNCER = 447;

    // ---- objects ---------------------------------------------------------------------------------------------
    static final int HQ_TRAP_CLOSED = 75852, HQ_TRAP_OPEN = 75853;
    static final int JAIL_DOOR = 3434, JAIL_CELL = 3442;
    static final int DOMMIK_LADDER = 75899, PLANK = 75900, AWNING_SLIDE = 75901, WASHING = 75902;
    static final int LADDER_A = 75903, PLANKS = 75904, LADDER_B = 75905, SCAFFOLD_A = 75906;
    static final int RUG = 75908, FRAME = 75909, SCAFFOLD_B = 75910, AWNING_BOUNCE = 75911;
    static final int BRICK_A = 75913, FLAGPOLE = 75915, BRICK_B = 75919, SKYLIGHT = 75920;
    static final int CHEST_CLOSED = 75868, CHEST_OPEN = 75869;
    static final int HET_SCALES = 75870, HET_SCALES_B = 75871, DISPLAY = 75875;

    // ---- items -----------------------------------------------------------------------------------------------
    static final int RANSOM = 25127, HISTORY = 25128, WEIGHT_ITEM = 25129, KHARID_IB = 25130;
    static final int LAMP_COMBAT = 25131, LAMP_AGILITY = 25132, LAMP_THIEVING = 25133, LAMP_CON = 26480;
    static final int COINS = 995, REWARD_COINS = 2500;

    // ---- tiles -----------------------------------------------------------------------------------------------
    static final WorldTile OZAN_TILE = t(3094, 3276, 0), HQ_TRAP = t(3091, 3277, 0);
    static final WorldTile SKULLERY = t(3091, 9677, 0), JAIL_TILE = t(3123, 3243, 0);
    static final WorldTile SHORE = t(3128, 3200, 0), LEELA_JAIL = t(3122, 3259, 0);
    static final WorldTile PALACE_GATE = t(3293, 3165, 0), DOMMIK = t(3321, 3194, 0);
    static final WorldTile VAULT_TILE = t(3292, 3151, 0), OSMAN_TILE = t(3290, 3157, 0);
    static final WorldTile ROOF_LAND = t(3292, 3152, 2);

    static final String ATTR_TITLE_Q = "sh-title-q", ATTR_HEAVY = "sh-heavy", ATTR_WEIGHS = "sh-weighs";
    static final String ATTR_LEFT = "sh-left", ATTR_RIGHT = "sh-right", ATTR_CANDIDATES = "sh-cands";

    static final Native950QuestRewards.Reward REWARD = Native950QuestRewards.Reward.of(
            new Item(COINS, REWARD_COINS), new Item(LAMP_COMBAT, 1), new Item(LAMP_CON, 1));

    private static final List<Native950QuestSpawns.Spawn> SPAWNS;
    static {
        List<Native950QuestSpawns.Spawn> rows = new ArrayList<Native950QuestSpawns.Spawn>();
        rows.add(Native950QuestSpawns.at(OZAN, OZAN_TILE.getX(), OZAN_TILE.getY(), 0)
                .shownTo((v, n) -> module() != null && module().ozanDraynor(v)));
        rows.add(Native950QuestSpawns.at(KHNUM, SKULLERY.getX(), SKULLERY.getY(), 0)
                .shownTo((v, n) -> module() != null && module().khnumSkullery(v)));
        rows.add(Native950QuestSpawns.at(KHNUM_JAIL, JAIL_TILE.getX(), JAIL_TILE.getY(), 0)
                .shownTo((v, n) -> module() != null && module().khnumJail(v)));
        rows.add(Native950QuestSpawns.at(LEELA, LEELA_JAIL.getX(), LEELA_JAIL.getY(), 0)
                .shownTo((v, n) -> module() != null && module().leelaShown(v)));
        rows.add(Native950QuestSpawns.at(MERC_TALK_A, SHORE.getX() - 1, SHORE.getY(), 0)
                .shownTo((v, n) -> module() != null && module().shoreTalk(v)));
        rows.add(Native950QuestSpawns.at(MERC_TALK_B, SHORE.getX() + 1, SHORE.getY(), 0)
                .shownTo((v, n) -> module() != null && module().shoreTalk(v)));
        rows.add(Native950QuestSpawns.at(KELI, SHORE.getX(), SHORE.getY() - 1, 0)
                .shownTo((v, n) -> module() != null && module().shoreTalk(v)));
        rows.add(Native950QuestSpawns.at(PALACE_GUARD, PALACE_GATE.getX(), PALACE_GATE.getY(), 0)
                .shownTo((v, n) -> module() != null && module().valid(v) && module().stage(v) >= CREED
                        && module().stage(v) < COMPLETE));
        rows.add(Native950QuestSpawns.at(OSMAN, OSMAN_TILE.getX(), OSMAN_TILE.getY(), 0)
                .shownTo((v, n) -> module() != null && module().osmanShown(v)));
        SPAWNS = Collections.unmodifiableList(rows);
    }

    final Native950QStolenHeartsTalk talk = new Native950QStolenHeartsTalk(this);
    final Native950QStolenHeartsParkour parkour = new Native950QStolenHeartsParkour(this);
    final Native950QStolenHeartsPuzzle puzzle = new Native950QStolenHeartsPuzzle(this);
    final Native950QStolenHeartsCombat combat = new Native950QStolenHeartsCombat(this);

    Native950QStolenHearts() { super(KEY, DEFINITION, "Stolen Hearts"); }

    static Native950QStolenHearts module() {
        Object m = Native950QuestRegistry.implementation(KEY);
        return m instanceof Native950QStolenHearts ? (Native950QStolenHearts) m : null;
    }
    static WorldTile t(int x, int y, int z) { return new WorldTile(x, y, z); }
    static boolean isStage(int s) { for (int v : STAGES) if (v == s) return true; return false; }

    boolean ozanDraynor(Player p) { return valid(p) && stage(p) < CREED; }
    boolean khnumSkullery(Player p) { return valid(p) && stage(p) >= STARTED && stage(p) < TAILING; }
    boolean khnumJail(Player p) {
        if (!valid(p)) return false;
        int s = stage(p);
        return s >= JAIL && s < CREED || s >= COMPLETE;
    }
    boolean leelaShown(Player p) { return valid(p) && stage(p) >= JAIL && stage(p) < CREED; }
    boolean shoreTalk(Player p) { return valid(p) && stage(p) >= INTERROGATED && stage(p) < FIGHTING; }
    boolean osmanShown(Player p) { return valid(p) && stage(p) >= CAUGHT; }

    static int title(int flags) { return flags & TITLE_MASK; }
    static int passphrase(int flags) { return (flags & PASS_MASK) >>> PASS_SHIFT; }
    static int parkStep(int flags) { return (flags & PARK_MASK) >>> PARK_SHIFT; }
    static int withTitle(int flags, int title) { return (flags & ~TITLE_MASK) | (title & TITLE_MASK); }
    static int withPass(int flags, int pass) { return (flags & ~PASS_MASK) | ((pass & 3) << PASS_SHIFT); }
    static int withPark(int flags, int step) { return (flags & ~PARK_MASK) | ((step & 0x1F) << PARK_SHIFT); }

    boolean advance(Player p, int from, int to) { return advance(p, from, to, 0); }
    boolean advance(Player p, int from, int to, int addFlags) {
        if (!at(p, from)) return false;
        int next = questFlags(p) | addFlags;
        if (!legalRow(to, next)) return false;
        set(p, to, next);
        return true;
    }
    boolean setFlags(Player p, int nextFlags) {
        if (!valid(p)) return false;
        int s = stage(p);
        if (!legalRow(s, nextFlags)) return false;
        set(p, s, nextFlags);
        return true;
    }

    // ================================================================= state
    @Override protected boolean legal(int stage, int flags) {
        if (stage == 0) return flags == 0;
        if (!isStage(stage)) return false;
        if (title(flags) > 3 || passphrase(flags) > 3 || parkStep(flags) > 20) return false;
        int allow = TITLE_MASK | PASS_MASK | PARK_MASK | MEMBERS_LAMPS | CHEST_LOOTED;
        if ((flags & ~allow) != 0) return false;
        if (stage < RECRUITED) return (flags & ~(TITLE_MASK)) == 0;
        if (stage < CREED) return (flags & ~(TITLE_MASK | PASS_MASK)) == (flags & (TITLE_MASK | PASS_MASK));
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
            case STARTED: lines.add("Ozan asked me to infiltrate The Skulls via the trapdoor near him and speak to Khnum."); break;
            case RECRUITED: lines.add("I'm in The Skulls. I should tell Ozan what Khnum said about a job at headquarters."); break;
            case TAILING: lines.add("I should follow Khnum to the abandoned jail east of Draynor and enter."); break;
            case JAIL: lines.add("Leela arrived. We need to interrogate Khnum about the kidnapping."); break;
            case INTERROGATED: lines.add("Lady Keli has Prince Ali. Head to the shoreline south of Draynor."); break;
            case FIGHTING: lines.add("Defeat Lady Keli's mercenaries and pick up the ransom note."); break;
            case NOTE: lines.add("Talk to Leela about the ransom, then travel to Al Kharid with Ozan."); break;
            case CREED: lines.add("Enter Al Kharid palace and speak to the palace guard. Remember Leela's passphrase."); break;
            case ROOFTOPS: lines.add("Climb Dommik's crafting store and cross the rooftops into the palace."); break;
            case PALACE_ROOF: lines.add("Break in through the skylight into the treasure vault."); break;
            case VAULT: lines.add("Search an ornate chest for the History of the Kharid-ib."); break;
            case SCROLL: lines.add("Use Het's scales to find the heaviest weight in two weighings."); break;
            case WEIGHT: lines.add("Place the heavy weight on the Kharid-ib display."); break;
            case CAUGHT: lines.add("Tell Osman Leela's passphrase."); break;
            default: break;
        }
        return lines;
    }
    @Override protected String owedLine(Player p) { return "Make room in your backpack, then collect your reward from Osman."; }
    @Override public int[] completedState() { return new int[]{COMPLETE, Native950QuestRewards.DELIVERED}; }
    @Override public WorldTile devTile() { return new WorldTile(OZAN_TILE); }
    @Override public List<Native950QuestSpawns.Spawn> spawns() { return SPAWNS; }

    // ================================================================= verify
    @Override protected void verifyMore(Native950QuestCatalog.Quest q) {
        if (!varbit() || variable() != QUEST_VARBIT || started() != STARTED || completed() != COMPLETE)
            throw new IllegalStateException("Stolen Hearts state var changed");
        if (q.members || q.points != 3 || !q.skills.isEmpty() || !q.prerequisites.isEmpty())
            throw new IllegalStateException("Stolen Hearts requirements changed");
        VarBitDefinitions bit = VarBitDefinitions.getClientVarpBitDefinitions(QUEST_VARBIT);
        if (bit.baseVar != BASE_VARP || bit.startBit != 0 || bit.endBit != 6)
            throw new IllegalStateException("Varbit 11870 layout changed");
        if (!"Talk to Ozan in Draynor Village.".equals(q.text(7814)))
            throw new IllegalStateException("Start text changed");
        npc(OZAN, "Ozan", "Talk to"); npc(KHNUM, "Khnum", "Talk to");
        npc(LEELA, "Leela", "Talk to"); npc(OSMAN, "Osman", "Talk to");
        npc(PALACE_GUARD, "Palace guard", "Talk to");
        npc(MERC_FIGHT_A, "Skulls mercenary", "Attack"); npc(JOE_FIGHT, "Mercenary Joe", "Attack");
        pinItem(RANSOM, "Ransom note"); pinItem(HISTORY, "History of the Kharid-ib");
        pinItem(WEIGHT_ITEM, "Weight"); pinItem(KHARID_IB, "Kharid-ib");
        pinItem(LAMP_COMBAT, "Combat XP lamp"); pinItem(LAMP_CON, "Constitution XP lamp");
        ItemDefinitions combat = ItemDefinitions.getItemDefinitions(LAMP_COMBAT);
        if (combat.getCSOpcode(58) != 2500) throw new IllegalStateException("Combat lamp XP param changed");
        pinObject(HQ_TRAP_CLOSED, "Trapdoor", "Open"); pinObject(PLANK, "Plank", "Walk across");
        pinObject(HET_SCALES, "Het scales", "Inspect"); pinObject(DISPLAY, "Kharid-ib display", "Place weight");
        pinObject(SKYLIGHT, "Skylight", "Break in");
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
        return new int[]{OZAN, OZAN_QUEST, KHNUM, KHNUM_JAIL, LEELA, OSMAN, PALACE_GUARD, BOUNCER,
                MERC_TALK_A, MERC_TALK_B, MERC_FIGHT_A, MERC_FIGHT_B, JOE_FIGHT, KELI};
    }
    @Override public int[] objectIds() {
        return new int[]{HQ_TRAP_CLOSED, HQ_TRAP_OPEN, JAIL_DOOR, JAIL_CELL,
                DOMMIK_LADDER, PLANK, AWNING_SLIDE, WASHING, LADDER_A, PLANKS, LADDER_B, SCAFFOLD_A,
                RUG, FRAME, SCAFFOLD_B, AWNING_BOUNCE, BRICK_A, FLAGPOLE, BRICK_B, SKYLIGHT,
                CHEST_CLOSED, CHEST_OPEN, HET_SCALES, HET_SCALES_B, DISPLAY};
    }
    @Override public int[] itemIds() {
        return new int[]{RANSOM, HISTORY, WEIGHT_ITEM, KHARID_IB, LAMP_COMBAT, LAMP_AGILITY, LAMP_THIEVING, LAMP_CON};
    }

    // ================================================================= hooks
    @Override public boolean handlesNpc(Player p, NPC n, int option) {
        if (!valid(p) || n == null || option != 1) return false;
        int id = n.getId();
        return id == OZAN || id == OZAN_QUEST || id == KHNUM || id == KHNUM_JAIL || id == LEELA
                || id == OSMAN || id == PALACE_GUARD || id == MERC_TALK_A || id == MERC_TALK_B || id == KELI;
    }
    @Override public void interactNpc(Player p, NPC n, int option) {
        int id = n.getId();
        if (id == OZAN || id == OZAN_QUEST) talk.ozan(p, n);
        else if (id == KHNUM || id == KHNUM_JAIL) talk.khnum(p, n);
        else if (id == LEELA) talk.leela(p, n);
        else if (id == OSMAN) talk.osman(p, n);
        else if (id == PALACE_GUARD) talk.guard(p, n);
        else if (id == MERC_TALK_A || id == MERC_TALK_B || id == KELI) combat.talkShore(p, n);
    }

    @Override public boolean acceptsObject(Player p, WorldObject o, int option) {
        if (!valid(p) || o == null || option != 1) return false;
        int id = o.getId();
        if (id == HQ_TRAP_CLOSED || id == HQ_TRAP_OPEN) return stage(p) >= STARTED && stage(p) < TAILING;
        if (id == JAIL_DOOR || id == JAIL_CELL) return stage(p) >= TAILING && stage(p) < FIGHTING;
        if (parkour.handles(id)) return stage(p) >= ROOFTOPS && stage(p) < VAULT;
        if (id == SKYLIGHT) return stage(p) >= PALACE_ROOF && stage(p) < VAULT;
        if (id == CHEST_CLOSED || id == CHEST_OPEN) return stage(p) >= VAULT && stage(p) < WEIGHT;
        if (id == HET_SCALES || id == HET_SCALES_B) return stage(p) >= SCROLL && stage(p) < WEIGHT;
        if (id == DISPLAY) return stage(p) == WEIGHT && Native950QuestExchange.owns(p, WEIGHT_ITEM);
        return false;
    }
    @Override public void useObject(Player p, WorldObject o, int option) {
        int id = o.getId();
        if (id == HQ_TRAP_CLOSED || id == HQ_TRAP_OPEN) {
            if (p.getPlane() == 0) p.setNextWorldTile(SKULLERY);
            else p.setNextWorldTile(HQ_TRAP);
            return;
        }
        if (id == JAIL_DOOR || id == JAIL_CELL) {
            if (at(p, TAILING)) {
                advance(p, TAILING, JAIL);
                p.sendMessage("You confront Khnum. Leela bursts in, crossbow ready!");
                p.sendMessage("After a tense stand-off, she lowers her weapon - you're on the same side.");
            }
            p.setNextWorldTile(JAIL_TILE);
            return;
        }
        if (id == SKYLIGHT) {
            if (advance(p, PALACE_ROOF, VAULT) || at(p, VAULT)) {
                p.setNextWorldTile(VAULT_TILE);
                p.sendMessage("You drop into the treasure vault.");
            }
            return;
        }
        if (id == CHEST_CLOSED || id == CHEST_OPEN) {
            if (at(p, VAULT) && (questFlags(p) & CHEST_LOOTED) == 0) {
                if (!p.getInventory().hasFreeSlots()) { p.sendMessage("You need inventory space."); return; }
                p.getInventory().addItem(new Item(HISTORY, 1));
                setFlags(p, questFlags(p) | CHEST_LOOTED);
                p.sendMessage("You find a scroll: History of the Kharid-ib.");
            } else p.sendMessage("The chest is empty.");
            return;
        }
        if (id == HET_SCALES || id == HET_SCALES_B) { puzzle.inspect(p); return; }
        if (id == DISPLAY) { puzzle.placeWeight(p); return; }
        parkour.use(p, id);
    }

    @Override public boolean handlesItem(Player p, int id, String option) {
        if (!valid(p)) return false;
        if ((id == RANSOM || id == HISTORY) && "Read".equalsIgnoreCase(option)) return true;
        if ((id == LAMP_COMBAT || id == LAMP_CON || id == LAMP_AGILITY || id == LAMP_THIEVING)
                && "Rub".equalsIgnoreCase(option)) return stage(p) >= COMPLETE;
        return false;
    }
    @Override public void useInventory(Player p, int slot, int id, String option) {
        if (id == RANSOM) {
            p.sendMessage("Follow the path of the sun into the lion's mouth. The emir's heart for the prince's life. You have until the sun sets on the desert two days from now.");
            return;
        }
        if (id == HISTORY) {
            p.sendMessage("The scroll describes Het's scales: eight weights equal, one heavier - find it in two weighings.");
            if (at(p, VAULT)) advance(p, VAULT, SCROLL);
            return;
        }
        if (id == LAMP_COMBAT) { Native950QuestLamps.use(p, slot, id); return; }
        if (id == LAMP_CON) {
            if (p.getSkills().getLevelForXp(Skills.HITPOINTS) < 4) {
                p.sendMessage("You need a Constitution level of at least 4 to use this lamp.");
                return;
            }
            boolean done = Native950QuestExchange.exchangeSlot(p, slot, id, new Item[0], () -> word(p),
                    () -> !p.isXpLocked(),
                    () -> p.getSkills().addNative950RewardXp(Skills.HITPOINTS, 250));
            if (done) p.sendMessage("The lamp grants you 250 Constitution XP.");
            return;
        }
        if (id == LAMP_AGILITY || id == LAMP_THIEVING) {
            int skill = id == LAMP_AGILITY ? Skills.AGILITY : Skills.THIEVING;
            if (p.getSkills().getLevelForXp(skill) < 1) return;
            boolean done = Native950QuestExchange.exchangeSlot(p, slot, id, new Item[0], () -> word(p),
                    () -> !p.isXpLocked(),
                    () -> p.getSkills().addNative950RewardXp(skill, 250));
            if (done) p.sendMessage("The lamp grants you 250 " + Skills.SKILL_NAME[skill] + " XP.");
        }
    }

    @Override public int damage(Player p, NPC n, int requested, Hit.HitLook look) {
        return combat.damage(p, n, requested, look);
    }
    @Override public void onNpcDeath(Player killer, NPC n) { combat.onNpcDeath(killer, n); }
    @Override public void afterMovement(Player p, int fromX, int fromY, int fromPlane) {
        combat.tickFollower(p);
    }
    @Override public void onLogin(Player p) {
        combat.clearFollower(p);
        int s = stage(p);
        if (s >= STARTED && s < COMPLETE) refreshGuide(p);
    }
    @Override public void onLogout(Player p) {
        combat.clearFollower(p);
        Native950QuestGuide.clearIfOwned(p, KEY);
    }

    @Override protected Native950QuestGuide.Target guideTarget(Player p) {
        int s = stage(p), f = questFlags(p);
        switch (s) {
            case STARTED:
                return Native950QuestGuide.Target.object(HQ_TRAP, HQ_TRAP_CLOSED, "Open the trapdoor and speak to Khnum in The Skulls.");
            case RECRUITED:
                return Native950QuestGuide.Target.npc(OZAN_TILE, "Tell Ozan what Khnum said about headquarters.", OZAN, OZAN_QUEST);
            case TAILING:
                return Native950QuestGuide.Target.tile(JAIL_TILE, "Follow Khnum to the abandoned jail east of Draynor.");
            case JAIL:
                return Native950QuestGuide.Target.npc(LEELA_JAIL, "Interrogate Khnum with Leela.", KHNUM_JAIL, LEELA);
            case INTERROGATED:
                return Native950QuestGuide.Target.tile(SHORE, "Head to the shoreline south of Draynor.");
            case FIGHTING:
                return Native950QuestGuide.Target.npc(SHORE, "Defeat Lady Keli's mercenaries.", MERC_FIGHT_A, MERC_FIGHT_B, JOE_FIGHT);
            case NOTE:
                return Native950QuestGuide.Target.npc(LEELA_JAIL, "Talk to Leela about the ransom note.", LEELA);
            case CREED:
                return Native950QuestGuide.Target.npc(PALACE_GATE, "Speak to the Al Kharid palace guard.", PALACE_GUARD);
            case ROOFTOPS: {
                int step = parkStep(f);
                if (step >= Native950QStolenHeartsParkour.COURSE.length)
                    return Native950QuestGuide.Target.tile(ROOF_LAND, "Reach the palace roof.");
                int oid = Native950QStolenHeartsParkour.COURSE[step];
                WorldTile at = step == 0 ? DOMMIK
                        : Native950QStolenHeartsParkour.LANDS[Math.min(step - 1, Native950QStolenHeartsParkour.LANDS.length - 1)];
                return Native950QuestGuide.Target.object(at, oid, "Cross the rooftops into the palace.");
            }
            case PALACE_ROOF:
                return Native950QuestGuide.Target.object(ROOF_LAND, SKYLIGHT, "Break in through the skylight.");
            case VAULT:
                return Native950QuestGuide.Target.object(VAULT_TILE, CHEST_CLOSED, "Search the ornate chest for the History of the Kharid-ib.");
            case SCROLL:
                return Native950QuestGuide.Target.object(VAULT_TILE, HET_SCALES, "Weigh the weights on Het's scales.");
            case WEIGHT:
                return Native950QuestGuide.Target.object(VAULT_TILE, DISPLAY, "Place the heavy weight on the Kharid-ib display.");
            case CAUGHT:
                return Native950QuestGuide.Target.npc(OSMAN_TILE, "Tell Osman Leela's passphrase.", OSMAN);
            default:
                return null;
        }
    }
}
