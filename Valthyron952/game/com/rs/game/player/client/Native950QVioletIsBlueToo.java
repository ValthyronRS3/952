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
import java.util.function.BiPredicate;

/**
 * Violet is Blue Too (catalogue key 305, definition 453, varbit 36215: started 5, completed 100).
 * RS3 wiki Quick guide, read 1 Nov 2026. Free, 1 quest point. Requires Violet is Blue (def 400).
 */
final class Native950QVioletIsBlueToo extends Native950QuestBase {
    static final int KEY = 305, DEFINITION = 453, QUEST_VARBIT = 36215, BASE_VARP = 9711;
    static final int STARTED = 5, COMPLETE = 100;
    static final int VIB_KEY = 235, VIB_DEFINITION = 400;

    static final int CLUE_SHIFT = 0, CLUE_MASK = 7;
    static final int OUTSIDE = 1 << 3, IMP = 1 << 4;
    static final int BRAD_SHIFT = 5, BRAD_MASK = 3 << BRAD_SHIFT;
    static final int GATHER_SHIFT = 7, GATHER_MASK = 15 << GATHER_SHIFT;
    static final int SUSI_GAVE = 1 << 11;
    static final int LAMPS_SHIFT = 12, LAMPS_MASK = 7 << LAMPS_SHIFT;
    static final int DOORS_SHIFT = 15, DOORS_MASK = 15 << DOORS_SHIFT;
    static final int SUSI_DONE = 1 << 19;
    static final int TIM_SHIFT = 20, TIM_MASK = 15 << TIM_SHIFT;
    static final int HAL = 1 << 24;
    static final int LAUNCH_SHIFT = 25, LAUNCH_MASK = 3 << LAUNCH_SHIFT;
    static final int ADMIRE = 1 << 27, HOME = 1 << 28;

    static final int POSTIE = 27370, POSTY = 27367, POSTY_SNOW = 27383;
    static final int VIOLET = 27368, VIOLET_IN = 27389;
    static final int TREVOR = 27374, BETTY = 27375, BRAD = 27390, SUSI = 27391, TIMOTHY = 27392, TAYLOR = 27377;
    static final int HAL_NPC = 27394, ELIZABETH = 27384, PETER = 27385, MOZZIE = 27386, NEAL = 27387;
    static final int SNOW_IMP = 27372, SNOWMAN = 27376, CLAUS = 27397, KORG = 27382, STACEY = 27395;

    static final int PORTAL_IN = 43808, PORTAL_OUT = 43809;
    static final int HOUSE_DOOR = 118741, CHEST = 118751, RUG = 118753, FIREPLACE = 118755, BARREL = 118757;
    static final int FARM_CHEST = 118802, WONKY_FARM = 118761, WONKY_TOWN = 118764, WONKY_DONE = 118766;
    static final int LAMPPOST_DECO = 118787, LIST = 118785, LETTERS = 118740;

    static final int HAL_ITEM = 51110, LETTER = 51107;
    static final int LAMP_JOY = 51111, LAMP_WONDER = 51112, LAMP_LAUGHTER = 51113;
    static final int FAIRYLIGHT_WHIP = 51114, FAIRYLIGHT_NECKLACE = 51115;

    static final WorldTile PORTAL_TILE = t(2848, 3495, 0);
    static final WorldTile SNOW_ENTRY = t(5029, 9871, 0);
    static final WorldTile HOUSE_DOOR_TILE = t(5154, 9952, 0), HOUSE_IN = t(5150, 9958, 0);
    static final WorldTile CHEST_T = t(5155, 9957, 0), RUG_T = t(5144, 9963, 0);
    static final WorldTile FIRE_T = t(5141, 9951, 0), BARREL_T = t(5145, 9959, 0);
    static final WorldTile OUTSIDE_PEEK = t(5154, 9948, 0), FARM_CHEST_T = t(5024, 9937, 0);
    static final WorldTile TOWN = t(5184, 9792, 0), BRAD_T = t(5190, 9790, 0), SUSI_T = t(5192, 9784, 0);
    static final WorldTile TIM_T = t(5178, 9790, 0), TAYLOR_T = t(5225, 9768, 0);
    static final WorldTile WONKY_FARM_T = t(5220, 9765, 0), WONKY_TOWN_T = t(5184, 9788, 0);
    static final WorldTile HAL_T = t(5180, 9784, 0), HILL_LAUNCH = t(5184, 9760, 0);
    static final WorldTile POSTY_TOWN = t(5184, 9795, 0), ELIZ_T = t(5170, 9790, 0);
    static final WorldTile PETER_T = t(5195, 9790, 0), MOZZIE_T = t(5205, 9775, 0);
    static final WorldTile NEAL_T = t(5188, 9755, 0), LIST_T = t(5195, 9755, 0);
    static final WorldTile D0 = t(5198, 9788, 0), D1 = t(5170, 9795, 0), D2 = t(5165, 9785, 0), D3 = t(5175, 9778, 0);

    static final Native950QuestRewards.Reward REWARD = Native950QuestRewards.Reward.of(
            new Item(LAMP_JOY, 1), new Item(LAMP_WONDER, 1), new Item(LAMP_LAUGHTER, 1),
            new Item(FAIRYLIGHT_WHIP, 1), new Item(FAIRYLIGHT_NECKLACE, 1));

    private static final List<Native950QuestSpawns.Spawn> SPAWNS;
    static {
        List<Native950QuestSpawns.Spawn> rows = new ArrayList<>();
        rows.add(Native950QuestSpawns.at(POSTIE, PORTAL_TILE.getX(), PORTAL_TILE.getY() - 2, 0)
                .shownTo((v, n) -> { Native950QVioletIsBlueToo q = module(); return q != null && q.valid(v) && q.stage(v) < COMPLETE; }));
        BiPredicate<Player, NPC> snow = (v, n) -> {
            Native950QVioletIsBlueToo q = module();
            return q != null && q.valid(v) && q.stage(v) == STARTED;
        };
        rows.add(Native950QuestSpawns.at(POSTY_SNOW, POSTY_TOWN.getX(), POSTY_TOWN.getY(), 0).shownTo(snow));
        rows.add(Native950QuestSpawns.at(VIOLET_IN, HOUSE_IN.getX(), HOUSE_IN.getY(), 0).shownTo(snow));
        rows.add(Native950QuestSpawns.at(BRAD, BRAD_T.getX(), BRAD_T.getY(), 0).shownTo(snow));
        rows.add(Native950QuestSpawns.at(SUSI, SUSI_T.getX(), SUSI_T.getY(), 0).shownTo(snow));
        rows.add(Native950QuestSpawns.at(TIMOTHY, TIM_T.getX(), TIM_T.getY(), 0).shownTo(snow));
        rows.add(Native950QuestSpawns.at(TAYLOR, TAYLOR_T.getX(), TAYLOR_T.getY(), 0).shownTo(snow));
        rows.add(Native950QuestSpawns.at(HAL_NPC, HAL_T.getX(), HAL_T.getY(), 0).shownTo(snow));
        rows.add(Native950QuestSpawns.at(ELIZABETH, ELIZ_T.getX(), ELIZ_T.getY(), 0).shownTo(snow));
        rows.add(Native950QuestSpawns.at(PETER, PETER_T.getX(), PETER_T.getY(), 0).shownTo(snow));
        rows.add(Native950QuestSpawns.at(MOZZIE, MOZZIE_T.getX(), MOZZIE_T.getY(), 0).shownTo(snow));
        rows.add(Native950QuestSpawns.at(NEAL, NEAL_T.getX(), NEAL_T.getY(), 0).shownTo(snow));
        rows.add(Native950QuestSpawns.at(SNOW_IMP, SNOW_ENTRY.getX() + 1, SNOW_ENTRY.getY(), 0).shownTo(snow));
        rows.add(Native950QuestSpawns.at(CLAUS, TOWN.getX(), TOWN.getY(), 0).shownTo(snow));
        BiPredicate<Player, NPC> home = (v, n) -> {
            Native950QVioletIsBlueToo q = module();
            if (q == null || !q.valid(v)) return false;
            return q.stage(v) == STARTED && (q.flag(v, HOME) || q.readyToComplete(v)) || q.stage(v) >= COMPLETE;
        };
        rows.add(Native950QuestSpawns.at(BETTY, HOUSE_IN.getX() + 2, HOUSE_IN.getY() + 2, 0).shownTo(home));
        rows.add(Native950QuestSpawns.at(TREVOR, HOUSE_IN.getX() + 4, HOUSE_IN.getY() + 2, 0).shownTo(home));
        SPAWNS = Collections.unmodifiableList(rows);
    }

    final Native950QVioletIsBlueTooTalk talk = new Native950QVioletIsBlueTooTalk(this);
    final Native950QVioletIsBlueTooWorld world = new Native950QVioletIsBlueTooWorld(this);

    Native950QVioletIsBlueToo() { super(KEY, DEFINITION, "Violet is Blue Too"); }

    @Override public boolean start(Player p) {
        if (stage(p) != 0 || !Native950QuestRequirements.met(p, Native950QuestRequirements.definition(key()))) return false;
        verifyCacheBindings();
        set(p, started(), 0);
        return true;
    }

    static Native950QVioletIsBlueToo module() {
        Object m = Native950QuestRegistry.implementation(KEY);
        return m instanceof Native950QVioletIsBlueToo ? (Native950QVioletIsBlueToo) m : null;
    }

    static WorldTile t(int x, int y, int z) { return new WorldTile(x, y, z); }

    /** ViB2 owns the shared portal while this quest is in progress. */
    static boolean ownsPortal(Player p) {
        Native950QVioletIsBlueToo q = module();
        return q != null && q.valid(p) && q.stage(p) >= STARTED && q.stage(p) < COMPLETE;
    }

    static int clue(int f) { return f & CLUE_MASK; }
    static int withClue(int f, int n) { return (f & ~CLUE_MASK) | (n & CLUE_MASK); }
    static int brad(int f) { return (f & BRAD_MASK) >>> BRAD_SHIFT; }
    static int withBrad(int f, int n) { return (f & ~BRAD_MASK) | ((n & 3) << BRAD_SHIFT); }
    static int gather(int f) { return (f & GATHER_MASK) >>> GATHER_SHIFT; }
    static int withGather(int f, int n) { return (f & ~GATHER_MASK) | ((n & 15) << GATHER_SHIFT); }
    static int lamps(int f) { return (f & LAMPS_MASK) >>> LAMPS_SHIFT; }
    static int withLamps(int f, int n) { return (f & ~LAMPS_MASK) | ((n & 7) << LAMPS_SHIFT); }
    static int doors(int f) { return (f & DOORS_MASK) >>> DOORS_SHIFT; }
    static int withDoors(int f, int n) { return (f & ~DOORS_MASK) | ((n & 15) << DOORS_SHIFT); }
    static int tim(int f) { return (f & TIM_MASK) >>> TIM_SHIFT; }
    static int withTim(int f, int n) { return (f & ~TIM_MASK) | ((n & 15) << TIM_SHIFT); }
    static int launch(int f) { return (f & LAUNCH_MASK) >>> LAUNCH_SHIFT; }
    static int withLaunch(int f, int n) { return (f & ~LAUNCH_MASK) | ((n & 3) << LAUNCH_SHIFT); }

    boolean flag(Player p, int mask) { return valid(p) && (questFlags(p) & mask) != 0; }

    boolean setFlags(Player p, int next) {
        if (!valid(p) || !legalRow(stage(p), next)) return false;
        set(p, stage(p), next);
        refreshGuide(p);
        return true;
    }

    void addFlag(Player p, int bit) {
        if (!valid(p) || (questFlags(p) & bit) != 0) return;
        setFlags(p, questFlags(p) | bit);
    }

    void advanceTim(Player p, int next) {
        if (!valid(p) || tim(questFlags(p)) >= next) return;
        setFlags(p, withTim(questFlags(p), next));
    }

    boolean readyToComplete(Player p) {
        if (!valid(p)) return false;
        int f = questFlags(p);
        return clue(f) >= 4 && flag(p, OUTSIDE) && flag(p, IMP) && brad(f) >= 3 && gather(f) == 0xF
                && flag(p, SUSI_DONE) && lamps(f) >= 5 && doors(f) == 0xF && tim(f) >= 8
                && flag(p, HAL) && launch(f) >= 3 && flag(p, ADMIRE) && flag(p, HOME);
    }

    @Override protected boolean legal(int stage, int flags) {
        int allow = CLUE_MASK | OUTSIDE | IMP | BRAD_MASK | GATHER_MASK | SUSI_GAVE | LAMPS_MASK | DOORS_MASK
                | SUSI_DONE | TIM_MASK | HAL | LAUNCH_MASK | ADMIRE | HOME;
        if (stage == 0) return flags == 0;
        if (stage == STARTED) {
            if (clue(flags) > 4 || brad(flags) > 3 || gather(flags) > 15 || lamps(flags) > 5
                    || doors(flags) > 15 || tim(flags) > 8 || launch(flags) > 3) return false;
            return (flags & ~allow) == 0;
        }
        if (stage == COMPLETE) return (flags & ~allow & ~Native950QuestRewards.DELIVERED) == 0;
        return false;
    }

    @Override protected List<String> journal(Player p, int stage, int flags) {
        Native950QuestCatalog.Quest q = Native950QuestCatalog.get(KEY);
        if (stage == 0) return Arrays.asList(q.text(7814));
        if (stage >= COMPLETE) return Native950QuestRewards.owed(p, this)
                ? Arrays.asList("<col=ffcc66>QUEST COMPLETE!</col>", owedLine(p))
                : Collections.singletonList("<col=ffcc66>QUEST COMPLETE!</col>");
        List<String> lines = new ArrayList<>();
        lines.add("Find Boris the snow imp and save Yeti Town's Christmas.");
        if (clue(flags) < 4) lines.add("Search Violet's chest, rug, fireplace and barrel for clues.");
        else if (!flag(p, IMP)) lines.add("Talk to snow imps about Boris.");
        else if (brad(flags) < 3) lines.add("Help Assistant Brad and Susi in Yeti Town.");
        else if (gather(flags) != 0xF || !flag(p, SUSI_DONE)) lines.add("Gather treats from four houses for Susi.");
        else if (lamps(flags) < 5 || doors(flags) != 0xF) lines.add("Decorate lampposts and doors.");
        else if (tim(flags) < 8) lines.add("Help Timothy with Santa's list.");
        else if (!flag(p, HAL) || launch(flags) < 3) lines.add("Help Hal the snow impling on the hill.");
        else if (!flag(p, ADMIRE)) lines.add("Admire the wonky tree in town.");
        else if (!flag(p, HOME)) lines.add("Find Boris Claus.");
        else lines.add("Return to Betty at Violet's house.");
        return lines;
    }

    @Override public int[] completedState() { return new int[]{COMPLETE, Native950QuestRewards.DELIVERED}; }

    @Override protected String owedLine(Player p) { return "Make room in your backpack, then collect your rewards from Betty."; }
    @Override public WorldTile devTile() { return new WorldTile(PORTAL_TILE); }
    @Override public List<Native950QuestSpawns.Spawn> spawns() { return SPAWNS; }
    @Override public int populateRegion(int region) { return Native950QVioletIsBlueTooWorld.ensure(region); }

    @Override protected void verifyMore(Native950QuestCatalog.Quest q) {
        if (!varbit() || variable() != QUEST_VARBIT || started() != STARTED || completed() != COMPLETE)
            throw new IllegalStateException("Violet is Blue Too state var changed");
        if (q.members || q.points != 1 || !q.skills.isEmpty() || q.pointRequirement != 0)
            throw new IllegalStateException("Violet is Blue Too requirements changed");
        if (q.prerequisites.size() != 1 || !q.prerequisites.contains(VIB_DEFINITION))
            throw new IllegalStateException("Violet is Blue Too prerequisites changed");
        if (!q.text(7814).contains("Postie Pete")) throw new IllegalStateException("Start text changed");
        if (!q.text(7823).contains("Fairylight")) throw new IllegalStateException("Reward text changed");
        VarBitDefinitions bit = VarBitDefinitions.getClientVarpBitDefinitions(QUEST_VARBIT);
        if (bit.baseVar != BASE_VARP || bit.startBit != 0 || bit.endBit != 7)
            throw new IllegalStateException("Varbit 36215 layout changed");
        npc(POSTIE, "Postie Pete"); npc(VIOLET, "Violet"); npc(BRAD, "Assistant Brad");
        pinItem(LAMP_JOY, "Lamp of joy"); pinItem(FAIRYLIGHT_WHIP, "Fairylight whip");
        if (ItemDefinitions.getItemDefinitions(LAMP_JOY).getCSOpcode(58) != 40000)
            throw new IllegalStateException("Lamp of joy XP param changed");
        pinObject(PORTAL_IN, "Land of Snow portal", "Enter");
        pinObject(HOUSE_DOOR, "Door", "Knock");
        pinObject(CHEST, "Chest", "Search");
    }

    private static void npc(int id, String name) {
        NPCDefinitions d = NPCDefinitions.getNPCDefinitions(id);
        if (!name.equals(d.getName())) throw new IllegalStateException("NPC " + id + " name: " + d.getName());
    }

    private static void pinItem(int id, String name) {
        if (!name.equals(ItemDefinitions.getItemDefinitions(id).getName()))
            throw new IllegalStateException("Item " + id + " name changed");
    }

    private static void pinObject(int id, String name, String opt) {
        ObjectDefinitions d = ObjectDefinitions.getObjectDefinitions(id);
        if (!name.equals(d.name)) throw new IllegalStateException("Object " + id + " name: " + d.name);
        boolean found = false;
        if (d.options != null) for (String o : d.options) if (opt.equals(o)) found = true;
        if (!found) throw new IllegalStateException("Object " + id + " missing " + opt);
    }

    @Override public int[] npcIds() {
        return new int[]{POSTIE, POSTY, POSTY_SNOW, VIOLET, VIOLET_IN, TREVOR, BETTY, BRAD, SUSI, TIMOTHY, TAYLOR,
                HAL_NPC, ELIZABETH, PETER, MOZZIE, NEAL, SNOW_IMP, SNOWMAN, CLAUS, KORG, STACEY};
    }

    @Override public int[] objectIds() {
        return new int[]{PORTAL_IN, PORTAL_OUT, HOUSE_DOOR, CHEST, RUG, FIREPLACE, BARREL, FARM_CHEST,
                WONKY_FARM, WONKY_TOWN, WONKY_DONE, LAMPPOST_DECO, LIST, LETTERS,
                118750, 118752, 118754, 118756, 118729, 118773, 118774, 118776, 118777, 118779, 118780, 118782, 118783};
    }

    @Override public int[] itemIds() {
        return new int[]{HAL_ITEM, LETTER, LAMP_JOY, LAMP_WONDER, LAMP_LAUGHTER, FAIRYLIGHT_WHIP, FAIRYLIGHT_NECKLACE};
    }

    static boolean talkTo(NPC n, int option) {
        return n != null && "Talk to".equals(n.getNative950MenuOption(option));
    }

    @Override public boolean handlesNpc(Player p, NPC n, int option) {
        if (!valid(p) || !talkTo(n, option)) return false;
        int id = n.getId();
        if (id == POSTIE) return stage(p) == 0 || stage(p) == STARTED || stage(p) >= COMPLETE;
        if (id == POSTY || id == POSTY_SNOW) return stage(p) == STARTED;
        if (id == VIOLET || id == VIOLET_IN) return stage(p) == STARTED;
        if (id == SNOW_IMP) return stage(p) == STARTED;
        if (id == BRAD || id == SUSI || id == TIMOTHY || id == TAYLOR || id == HAL_NPC || id == CLAUS) return stage(p) == STARTED;
        if (id == ELIZABETH || id == PETER || id == MOZZIE || id == NEAL) return stage(p) == STARTED && flag(p, SUSI_GAVE);
        if (id == BETTY || id == TREVOR) return stage(p) == STARTED || stage(p) >= COMPLETE;
        return false;
    }

    @Override public String topic(Player p, NPC n) {
        if (n.getId() == BETTY && stage(p) == STARTED && readyToComplete(p)) return "Boris is safe!";
        return null;
    }

    @Override public void interactNpc(Player p, NPC n, int option) {
        if (!handlesNpc(p, n, option) || !Native950QuestReach.nearNpc(p, n)) return;
        verifyCacheBindings();
        Native950FaceLock.lock(p, n);
        int id = n.getId();
        if (id == POSTIE) talk.postie(p, n);
        else if (id == POSTY || id == POSTY_SNOW) {
            if (tim(questFlags(p)) == 1) advanceTim(p, 2);
            talk.posty(p, n);
        } else if (id == VIOLET || id == VIOLET_IN) talk.violet(p, n);
        else if (id == SNOW_IMP) talk.snowImp(p, n);
        else if (id == BRAD) talk.bradNpc(p, n);
        else if (id == SUSI) talk.susi(p, n);
        else if (id == TIMOTHY) talk.timothy(p, n);
        else if (id == TAYLOR) talk.taylor(p, n);
        else if (id == HAL_NPC) talk.hal(p, n);
        else if (id == CLAUS) talk.claus(p, n);
        else if (id == ELIZABETH) talk.houseVisit(p, n, 0, 2);
        else if (id == PETER) talk.houseVisit(p, n, 1, 3);
        else if (id == MOZZIE) talk.houseVisit(p, n, 2, 4);
        else if (id == NEAL) talk.houseVisit(p, n, 3, 5);
        else if (id == BETTY) talk.betty(p, n);
        else if (id == TREVOR) talk.trevor(p, n);
    }

    @Override public boolean acceptsObject(Player p, WorldObject o, int option) {
        return world.acceptsObject(p, o, option);
    }

    @Override public void useObject(Player p, WorldObject o, int option) {
        if (!acceptsObject(p, o, option) || !Native950QuestReach.ready(p)) return;
        verifyCacheBindings();
        world.useObject(p, o, option);
    }

    @Override public boolean handlesItem(Player p, int id, String option) {
        if (!valid(p) || stage(p) != STARTED) return false;
        if (id == HAL_ITEM && "Launch".equalsIgnoreCase(option)) return true;
        if ((id == LAMP_JOY || id == LAMP_WONDER || id == LAMP_LAUGHTER) && "Rub".equalsIgnoreCase(option))
            return stage(p) >= COMPLETE;
        return false;
    }

    @Override public void useInventory(Player p, int slot, int id, String option) {
        if (id == HAL_ITEM) { world.useInventory(p, slot, id, option); return; }
        if ((id == LAMP_JOY || id == LAMP_WONDER || id == LAMP_LAUGHTER) && stage(p) >= COMPLETE)
            rubLamp(p, slot, id);
    }

    private void rubLamp(Player p, int slot, int id) {
        if (p.isXpLocked()) { p.sendMessage("Your experience is locked."); return; }
        int[] skills = new int[Skills.SKILL_COUNT];
        for (int i = 0; i < skills.length; i++) skills[i] = i;
        Native950DndSkillChoice.open(p, slot, id, "Choose a skill for XP", skills, skill -> {
            double xp = 40000;
            if (skill == Skills.INVENTION || skill == Skills.ARCHAEOLOGY || skill == Skills.NECROMANCY) xp = 20000;
            final double amount = xp;
            boolean done = Native950QuestExchange.exchangeSlot(p, slot, id, new Item[0], () -> word(p),
                    () -> !p.isXpLocked() && stage(p) >= COMPLETE,
                    () -> p.getSkills().addNative950RewardXp(skill, amount));
            if (done) p.sendMessage("The lamp grants you " + (long) amount + " " + Skills.SKILL_NAME[skill] + " XP.");
        });
    }

    @Override public void onLogin(Player p) {
        if (valid(p) && stage(p) == STARTED) refreshGuide(p);
    }

    @Override public void onLogout(Player p) {
        if (valid(p) && stage(p) == STARTED) p.setNextWorldTile(PORTAL_TILE);
    }

    void refreshGuide(Player p) {
        if (p == null || !valid(p)) return;
        if (stage(p) != STARTED) { Native950QuestGuide.clear(p); return; }
        Native950QuestGuide.aimResolved(p, KEY, this::guideTarget);
    }

    Native950QuestGuide.Target guideTarget(Player p) {
        int f = questFlags(p);
        if (stage(p) == 0)
            return Native950QuestGuide.Target.npc(PORTAL_TILE, "Talk to Postie Pete.", POSTIE).area(PORTAL_TILE, 6, 6);
        if (!Native950QuestExchange.owns(p, LETTER))
            return Native950QuestGuide.Target.npc(POSTY_TOWN, "Enter the portal and talk to Posty.", POSTY_SNOW)
                    .area(POSTY_TOWN, 8, 8);
        if (clue(f) < 4)
            return Native950QuestGuide.Target.object(HOUSE_DOOR_TILE, HOUSE_DOOR, "Knock on Violet's door and search for clues.")
                    .area(HOUSE_IN, 8, 8);
        if (!flag(p, IMP))
            return Native950QuestGuide.Target.npc(SNOW_ENTRY, "Talk to snow imps near the exit.", SNOW_IMP).area(SNOW_ENTRY, 6, 6);
        if (brad(f) < 3)
            return Native950QuestGuide.Target.npc(BRAD_T, "Talk to Assistant Brad.", BRAD).area(BRAD_T, 6, 6);
        if (gather(f) != 0xF || !flag(p, SUSI_DONE))
            return Native950QuestGuide.Target.npc(SUSI_T, "Help Susi gather treats.", SUSI).area(SUSI_T, 6, 6);
        if (lamps(f) < 5 || doors(f) != 0xF)
            return Native950QuestGuide.Target.object(TOWN, LAMPPOST_DECO, "Decorate lampposts and doors.").area(TOWN, 12, 12);
        if (tim(f) < 8)
            return Native950QuestGuide.Target.npc(TIM_T, "Help Timothy with the list.", TIMOTHY).area(TIM_T, 6, 6);
        if (!flag(p, HAL) || launch(f) < 3)
            return Native950QuestGuide.Target.npc(HILL_LAUNCH, "Launch Hal from the hill.", HAL_NPC).area(HILL_LAUNCH, 6, 6);
        if (!flag(p, ADMIRE))
            return Native950QuestGuide.Target.object(WONKY_TOWN_T, WONKY_DONE, "Admire the wonky tree.").area(WONKY_TOWN_T, 4, 4);
        if (!flag(p, HOME))
            return Native950QuestGuide.Target.npc(TOWN, "Find Boris Claus.", CLAUS).area(TOWN, 8, 8);
        return Native950QuestGuide.Target.npc(HOUSE_IN, "Return to Betty.", BETTY).area(HOUSE_IN, 6, 6);
    }
}
