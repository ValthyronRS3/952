package com.rs.game.player.client;

import com.rs.game.Animation;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.game.player.actions.Action;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * The masterwork staff creation chain (RS3 wiki "Masterwork staff" Steps, and each intermediate item's recipe; 2025
 * Runecrafting update). Item ids, recipe inputs and action counts are cross-checked against the 950 cache records
 * (param 2655/2665.. inputs, 9122 action count, 5446 ticks per action) and pinned in runecrafting-wikipass-950.properties.
 *
 * <p>Runecrafting altar steps ("any Runecrafting altar" = the 14 fixed-rune altars and the soul altar; Ourania and the
 * necromantic altars are not rune altars for elemental or catalytic runes):</p>
 * <ul>
 *   <li>Volatile runic brick: 1,000 pure essence fragments used on the altar with 1,000 each of the 15 elemental/catalytic
 *       runes; 110 Runecrafting (not boostable), 100 XP, 5 ticks per brick. A wielded staff supplying an element removes
 *       that rune (wiki: elemental battlestaff). Rune pouches are not implemented natively, so runes come from the backpack.</li>
 *   <li>Unwrapped masterwork staff grip: 10 inert eternal magic staves, 110, 1 XP, 5 ticks. The same item starts an
 *       eternal staff imbue (Native950RunecraftingEternal); with 10+ staves at 110 a choice is offered.</li>
 *   <li>Runic imbued diamond -> elemental diamond at the air, water, earth and fire altars (any order); elemental ->
 *       catalysed at the mind, body, cosmic, chaos, nature, law, astral, death, blood, soul and time altars; 1 XP, 5 ticks
 *       per altar. The visited altars are one per-player mask (persisted), not per diamond.</li>
 *   <li>Timed projects, 1 XP per action of 5 ticks, progress saved when interrupted (persisted in
 *       feature tag 46, see {@link #state}): imbued conduit 500 actions, focus housing (with the abyssal runic synapse) 250,
 *       housed focus 250, staff focus 250, staff handle 250, masterwork staff 750.</li>
 * </ul>
 * <p>Other steps:</p>
 * <ul>
 *   <li>Backpack: masterwork runic conduit (4 melodic essence + brick, Crafting 90, 1 XP); runic imbued diamond (4 binding
 *       essence + diamond, Runecrafting 110, 1 XP); dyed undead dragon leather (brown dye on undead dragon leather,
 *       Crafting 90, 0 XP); timed Crafting projects: wrapped grip (unwrapped grip + dyed leather, 250 actions of 4 ticks,
 *       1 XP each), smoothed diamond (250 x 4 ticks, 1 XP), unhoused focus (smoothed diamond + brick, 500 x 4 ticks =
 *       2,000 ticks, 2 XP each = 1,000 XP).</li>
 *   <li>Anvil (hammer, Smithing 90, 1 XP, 10,000 progress; one masterwork piece at a time): grounded masterwork staff base
 *       (2 gold bars, brick, 4 crystalline essence) and masterwork focus bracket (2 gold bars, glorious bar).
 *       APPROXIMATION: no heat model, 17 progress per 2-tick strike (the wiki's masterwork plate takes 1,160 ticks for
 *       10,000 progress).</li>
 *   <li>Dragonkin anvil (40200): an attuned crystal staff/wand/orb, seismic wand/singularity or Cywir wand/orb breaks into
 *       2 crystalline/binding/melodic essence (1 when a tracked degradation charge is below 50%); Smithing 99 and
 *       Runecrafting 99, 0 XP. Augmented weapons are not accepted.</li>
 * </ul>
 * The achievement "Crafting to Your Own Rune" (unlock 322 on every record) has no native tracker and is not enforced.
 */
final class Native950RunecraftingMasterwork {
    // Every step delay goes through Native950Skilling.cadence(ticks): ActionManager runs a step (delay + 1) ticks later.
    static final int FRAGMENTS = 58471, BRICK = 58472, INERT_STAFF = 58494, UNWRAPPED_GRIP = 58482, WRAPPED_GRIP = 58483,
            CONDUIT = 58475, IMBUED_CONDUIT = 58476, HOUSING = 58477, SYNAPSE = Native950RunecraftingProgress.SYNAPSE,
            RUNIC_DIAMOND = 58467, ELEMENTAL_DIAMOND = 58468, CATALYSED_DIAMOND = 58469, SMOOTHED_DIAMOND = 58470,
            UNHOUSED_FOCUS = 58478, HOUSED_FOCUS = 58479, BRACKET = 58480, STAFF_FOCUS = 58481, BASE = 58484, HANDLE = 58485,
            STAFF = 58486, STAFF_USED = 58488, STAFF_AUGMENTED = 58491,
            CRYSTALLINE = 58461, MELODIC = 58463, BINDING = 58465, DIAMOND = 1601, GOLD_BAR = 2357, GLORIOUS_BAR = 45991,
            UNDEAD_LEATHER = 56075, BROWN_DYE = 57170, DYED_LEATHER = 57456, HAMMER = 2347, DRAGONKIN_ANVIL = 40200;
    static final int BRICK_FRAGMENTS = 1000, BRICK_RUNES_EACH = 1000, BRICK_XP = 100, GRIP_STAVES = 10, ALTAR_TICKS = 5, INSTANT_TICKS = 5;
    /** Air, mind, water, earth, fire, body, cosmic, chaos, astral, nature, law, death, blood, soul, time (wiki order). */
    static final int[] BRICK_RUNES = {556, 558, 555, 557, 554, 559, 564, 562, 9075, 561, 563, 560, 565, 566, 58450};
    static final String MISSING_RUNES = "You need 1,000 air, mind, water, earth, fire, body, cosmic, chaos, astral, nature, law, death, blood, soul and time runes to create a volatile runic brick.";
    /** Masterworked Mending weapons: masterwork 2h sword, bow and staff (new, used, augmented). */
    static final int[] MENDING_WEAPONS = {57462, 57464, 57467, 58223, 58225, 58227, STAFF, STAFF_USED, STAFF_AUGMENTED};
    static final double MENDING = 0.02;
    /** {weapon, essence, used variant (charges tracked) or -1}: breakdown at the dragonkin anvil (cache param 7809). */
    static final int[][] BREAKDOWN = {
            {32659, CRYSTALLINE}, {32660, CRYSTALLINE}, {32661, CRYSTALLINE}, {32662, CRYSTALLINE}, {32663, CRYSTALLINE}, {32664, CRYSTALLINE},
            {28617, BINDING}, {28619, BINDING}, {28621, BINDING}, {28623, BINDING},
            {37085, MELODIC}, {37088, MELODIC}, {40600, MELODIC}, {40603, MELODIC}};
    static final int SMITH_PROGRESS = 10000, SMITH_PER_STRIKE = 17, SMITH_STRIKE_TICKS = 2, SMITH_SEQUENCE = 22143;

    /** Timed projects; {@code slot} indexes the persisted progress. */
    enum Project {
        IMBUE_CONDUIT(0, Skills.RUNECRAFTING, 110, 500, 5, 1, new int[][]{{CONDUIT, 1}}, IMBUED_CONDUIT, "masterwork runic conduit"),
        FOCUS_HOUSING(1, Skills.RUNECRAFTING, 110, 250, 5, 1, new int[][]{{IMBUED_CONDUIT, 1}, {SYNAPSE, 1}}, HOUSING, "masterwork focus housing"),
        HOUSE_FOCUS(2, Skills.RUNECRAFTING, 110, 250, 5, 1, new int[][]{{UNHOUSED_FOCUS, 1}, {HOUSING, 1}}, HOUSED_FOCUS, "housed masterwork focus"),
        MOUNT_FOCUS(3, Skills.RUNECRAFTING, 110, 250, 5, 1, new int[][]{{HOUSED_FOCUS, 1}, {BRACKET, 1}}, STAFF_FOCUS, "masterwork staff focus"),
        STAFF_HANDLE(4, Skills.RUNECRAFTING, 110, 250, 5, 1, new int[][]{{BASE, 1}, {WRAPPED_GRIP, 2}}, HANDLE, "masterwork staff handle"),
        MASTERWORK_STAFF(5, Skills.RUNECRAFTING, 110, 750, 5, 1, new int[][]{{HANDLE, 1}, {STAFF_FOCUS, 1}}, STAFF, "masterwork staff"),
        WRAP_GRIP(6, Skills.CRAFTING, 90, 250, 4, 1, new int[][]{{UNWRAPPED_GRIP, 1}, {DYED_LEATHER, 1}}, WRAPPED_GRIP, "wrapped masterwork staff grip"),
        SMOOTH_DIAMOND(7, Skills.CRAFTING, 90, 250, 4, 1, new int[][]{{CATALYSED_DIAMOND, 1}}, SMOOTHED_DIAMOND, "smoothed catalysed elemental diamond"),
        UNHOUSED(8, Skills.CRAFTING, 90, 500, 4, 2, new int[][]{{SMOOTHED_DIAMOND, 1}, {BRICK, 1}}, UNHOUSED_FOCUS, "unhoused masterwork focus");
        final int slot, skill, level, actions, ticks, xp, product; final int[][] inputs; final String name;
        Project(int slot, int skill, int level, int actions, int ticks, int xp, int[][] inputs, int product, String name) {
            this.slot = slot; this.skill = skill; this.level = level; this.actions = actions; this.ticks = ticks; this.xp = xp;
            this.inputs = inputs; this.product = product; this.name = name;
        }
        boolean altar() { return skill == Skills.RUNECRAFTING; }
        boolean uses(int item) { for (int[] in : inputs) if (in[0] == item) return true; return false; }
        Item[] consumed() { Item[] out = new Item[inputs.length]; for (int i = 0; i < inputs.length; i++) out[i] = new Item(inputs[i][0], inputs[i][1]); return out; }
    }
    enum Smith {
        STAFF_BASE(1, BASE, new int[][]{{GOLD_BAR, 2}, {BRICK, 1}, {CRYSTALLINE, 4}}, "grounded masterwork staff base"),
        FOCUS_BRACKET(2, BRACKET, new int[][]{{GOLD_BAR, 2}, {GLORIOUS_BAR, 1}}, "masterwork focus bracket");
        final int kind, product; final int[][] inputs; final String name;
        Smith(int kind, int product, int[][] inputs, String name) { this.kind = kind; this.product = product; this.inputs = inputs; this.name = name; }
        Item[] consumed() { Item[] out = new Item[inputs.length]; for (int i = 0; i < inputs.length; i++) out[i] = new Item(inputs[i][0], inputs[i][1]); return out; }
    }

    private Native950RunecraftingMasterwork() { }

    // ------------------------------------------------------------------ identities

    static boolean verified(int item) { return Native950RunecraftingWikiPassAssets.item(item) != null; }
    static List<Native950ItemCatalog.Entry> itemEntries() {
        Map<Integer, Native950ItemCatalog.Entry> list = new LinkedHashMap<>();
        int[] ids = {FRAGMENTS, BRICK, INERT_STAFF, UNWRAPPED_GRIP, WRAPPED_GRIP, CONDUIT, IMBUED_CONDUIT, HOUSING, SYNAPSE, RUNIC_DIAMOND,
                ELEMENTAL_DIAMOND, CATALYSED_DIAMOND, SMOOTHED_DIAMOND, UNHOUSED_FOCUS, HOUSED_FOCUS, BRACKET, STAFF_FOCUS, BASE, HANDLE,
                STAFF, STAFF_USED, CRYSTALLINE, MELODIC, BINDING, DIAMOND, GOLD_BAR, GLORIOUS_BAR, UNDEAD_LEATHER, BROWN_DYE, DYED_LEATHER, HAMMER};
        for (int id : ids) { Native950ItemCatalog.Entry e = Native950RunecraftingWikiPassAssets.item(id); if (e != null) list.put(id, e); }
        for (int[] row : BREAKDOWN) { Native950ItemCatalog.Entry e = Native950RunecraftingWikiPassAssets.item(row[0]); if (e != null) list.put(row[0], e); }
        return Collections.unmodifiableList(new ArrayList<>(list.values()));
    }

    // ------------------------------------------------------------------ altars

    /** Altar key: the Altar ordinal, {@link #SOUL} for the soul altar, -1 for anything else (Ourania included). */
    static final int SOUL = 100;
    static int altarKey(WorldObject object) {
        Native950Runecrafting.Altar altar = Native950Runecrafting.definition(object);
        if (altar != null) return altar == Native950Runecrafting.Altar.OURANIA ? -1 : altar.ordinal();
        return Native950RunecraftingSoul.isAltar(object) ? SOUL : -1;
    }
    /** Elemental diamond altars (bits 0-3) and catalytic ones (bits 4-14). */
    static final Native950Runecrafting.Altar[] ELEMENTAL = {Native950Runecrafting.Altar.AIR, Native950Runecrafting.Altar.WATER,
            Native950Runecrafting.Altar.EARTH, Native950Runecrafting.Altar.FIRE};
    static final int[] CATALYTIC_KEYS = {Native950Runecrafting.Altar.MIND.ordinal(), Native950Runecrafting.Altar.BODY.ordinal(),
            Native950Runecrafting.Altar.COSMIC.ordinal(), Native950Runecrafting.Altar.CHAOS.ordinal(), Native950Runecrafting.Altar.NATURE.ordinal(),
            Native950Runecrafting.Altar.LAW.ordinal(), Native950Runecrafting.Altar.ASTRAL.ordinal(), Native950Runecrafting.Altar.DEATH.ordinal(),
            Native950Runecrafting.Altar.BLOOD.ordinal(), SOUL, Native950Runecrafting.Altar.TIME.ordinal()};
    static final String[] CATALYTIC_NAMES = {"mind", "body", "cosmic", "chaos", "nature", "law", "astral", "death", "blood", "soul", "time"};
    static int diamondBit(int item, int key) {
        if (item == RUNIC_DIAMOND) { for (int i = 0; i < ELEMENTAL.length; i++) if (ELEMENTAL[i].ordinal() == key) return i; return -1; }
        if (item == ELEMENTAL_DIAMOND) { for (int i = 0; i < CATALYTIC_KEYS.length; i++) if (CATALYTIC_KEYS[i] == key) return 4 + i; return -1; }
        return -1;
    }
    static final int ELEMENTAL_MASK = 0xF, CATALYTIC_MASK = 0x7FF0;

    static Project altarProject(int item) {
        for (Project project : Project.values()) if (project.altar() && project.uses(item)) {
            if (item == HOUSING) return Project.HOUSE_FOCUS;
            return project;
        }
        return null;
    }

    /** True when this item means something masterwork on this altar (soul altar included). */
    static boolean handlesAltarItem(Player p, WorldObject object, int item) {
        int key = altarKey(object);
        if (key < 0 || !verified(item)) return false;
        if (item == INERT_STAFF) return p != null && p.getInventory().getAmountOf(INERT_STAFF) >= GRIP_STAVES && level(p, Skills.RUNECRAFTING) >= 110;
        return item == FRAGMENTS || item == RUNIC_DIAMOND || item == ELEMENTAL_DIAMOND || altarProject(item) != null;
    }

    static boolean useOnAltar(Player p, WorldObject object, int item) {
        int key = altarKey(object);
        if (key < 0) return false;
        if (item == INERT_STAFF) { chooseStaffUse(p, object); return true; }
        if (item == FRAGMENTS) return startBricks(p, object);
        if (item == RUNIC_DIAMOND || item == ELEMENTAL_DIAMOND) return imbueDiamond(p, object, item);
        Project project = altarProject(item);
        return project != null && start(p, object, project);
    }

    private static void chooseStaffUse(Player p, WorldObject object) {
        Native950RunecraftingGripUi.choose(p, object);
    }

    static int level(Player p, int skill) { return p.getSkills().getLevel(skill); }
    static int realLevel(Player p, int skill) { return p.getSkills().getLevelForXp(skill); }

    /** Runes the brick still needs from the backpack: the wielded staff's elements are free. */
    static int[] brickCost(Player p) {
        int supply = Native950Magic.elementSupply(p.getEquipment().getWeaponId());
        int[] need = new int[BRICK_RUNES.length];
        for (int i = 0; i < BRICK_RUNES.length; i++) {
            int rune = BRICK_RUNES[i], element = rune == 556 ? Native950Magic.AIR : rune == 555 ? Native950Magic.WATER : rune == 557 ? Native950Magic.EARTH : rune == 554 ? Native950Magic.FIRE : 0;
            need[i] = element > 0 && Native950Magic.supplies(supply, element) ? 0 : BRICK_RUNES_EACH;
        }
        return need;
    }
    static Item[] brickInputs(Player p) {
        List<Item> in = new ArrayList<>(); in.add(new Item(FRAGMENTS, BRICK_FRAGMENTS));
        int[] need = brickCost(p);
        for (int i = 0; i < BRICK_RUNES.length; i++) if (need[i] > 0) in.add(new Item(BRICK_RUNES[i], need[i]));
        return in.toArray(new Item[0]);
    }
    static boolean carries(Player p, Item[] items) { for (Item i : items) if (!p.getInventory().containsItem(i.getId(), i.getAmount())) return false; return true; }

    static boolean startBricks(Player p, WorldObject object) {
        if (realLevel(p, Skills.RUNECRAFTING) < 110) { p.sendMessage("You need a Runecrafting level of 110 to create a volatile runic brick."); return true; }
        if (p.getInventory().getAmountOf(FRAGMENTS) < BRICK_FRAGMENTS) { p.sendMessage("You need 1,000 pure essence fragments to create a volatile runic brick."); return true; }
        if (!carries(p, brickInputs(p))) { p.sendMessage(MISSING_RUNES); return true; }
        p.getActionManager().setAction(new Repeat(object, true));
        return true;
    }
    static boolean startGrips(Player p, WorldObject object) {
        if (level(p, Skills.RUNECRAFTING) < 110) { p.sendMessage("You need a Runecrafting level of 110 to make a masterwork staff grip."); return false; }
        if (p.getInventory().getAmountOf(INERT_STAFF) < GRIP_STAVES) { p.sendMessage("You need 10 inert eternal magic staves to make a masterwork staff grip."); return false; }
        return startGrips(p, object, p.getInventory().getAmountOf(INERT_STAFF) / GRIP_STAVES);
    }

    static boolean startGrips(Player p, WorldObject object, int amount) {
        if (amount < 1 || amount > p.getInventory().getAmountOf(INERT_STAFF) / GRIP_STAVES
                || level(p, Skills.RUNECRAFTING) < 110) return false;
        return p.getActionManager().setAction(new Repeat(object, false, amount));
    }

    /** Bricks or grips, one per 5 ticks while the materials last. */
    private static final class Repeat extends Action {
        final WorldObject object; final boolean brick; WorldTile origin; Object controller; boolean stopped;
        int remaining;
        Repeat(WorldObject object, boolean brick) { this(object, brick, Integer.MAX_VALUE); }
        Repeat(WorldObject object, boolean brick, int remaining) { this.object = object; this.brick = brick; this.remaining = remaining; }
        private Item[] inputs(Player p) { return brick ? brickInputs(p) : new Item[]{new Item(INERT_STAFF, GRIP_STAVES)}; }
        private boolean environment(Player p) { return !stopped && steady(p, origin, controller) && altarHere(p, object)
                && (brick || level(p, Skills.RUNECRAFTING) >= 110 && com.rs.game.World.getObjectWithType(object, object.getType()) == object); }
        @Override public boolean start(Player p) {
            origin = new WorldTile(p); controller = p.getControlerManager().getControler();
            if (!environment(p) || !carries(p, inputs(p))) return false;
            p.setNextFaceWorldTile(object); animate(p); setActionDelay(p, Native950Skilling.cadence(ALTAR_TICKS)); return true;
        }
        @Override public boolean process(Player p) { return environment(p) && carries(p, inputs(p)); }
        @Override public int processWithDelay(Player p) {
            if (!process(p)) return -1;
            int product = brick ? BRICK : UNWRAPPED_GRIP;
            boolean completed = brick ? Native950Skilling.exchange(p, inputs(p), new Item[]{new Item(product, 1)})
                    : Native950QuestExchange.exchange(p, inputs(p), new Item[]{new Item(product, 1)},
                        (java.util.function.IntSupplier) () -> remaining, () -> environment(p) && p.getActionManager().getAction() == this, () -> {});
            if (!completed) { if (p.getActionManager().getAction() != this) return 0; return -1; }
            xp(p, Skills.RUNECRAFTING, brick ? BRICK_XP : 1);
            remaining--;
            p.sendMessage(brick ? "You bind the runes and essence fragments into a volatile runic brick." : "You bind the staves together into an unwrapped masterwork staff grip.");
            if (remaining <= 0 || !carries(p, inputs(p))) { if (brick && p.getInventory().getAmountOf(FRAGMENTS) >= BRICK_FRAGMENTS) p.sendMessage(MISSING_RUNES); return -1; }
            animate(p); return Native950Skilling.cadence(ALTAR_TICKS);
        }
        @Override public void stop(Player p) { stopped = true; p.setNextAnimation(new Animation(-1)); setActionDelay(p, 1); }
    }

    static boolean imbueDiamond(Player p, WorldObject object, int item) {
        int key = altarKey(object), bit = diamondBit(item, key);
        if (level(p, Skills.RUNECRAFTING) < 110) { p.sendMessage("You need a Runecrafting level of 110 to imbue the diamond."); return true; }
        if (bit < 0) {
            p.sendMessage(item == RUNIC_DIAMOND ? "This diamond needs to be imbued at the air, water, earth and fire altars."
                    : "This diamond needs to be imbued at the catalytic altars: mind, body, cosmic, chaos, nature, law, astral, death, blood, soul and time.");
            return true;
        }
        int mask = state(p)[0];
        if ((mask & (1 << bit)) != 0) { p.sendMessage("You have already imbued the diamond at this altar."); return true; }
        p.getActionManager().setAction(new DiamondImbue(object, item, bit));
        return true;
    }
    private static final class DiamondImbue extends Action {
        final WorldObject object; final int item, bit; WorldTile origin; Object controller; boolean stopped;
        DiamondImbue(WorldObject object, int item, int bit) { this.object = object; this.item = item; this.bit = bit; }
        private boolean environment(Player p) { return !stopped && steady(p, origin, controller) && altarHere(p, object) && p.getInventory().containsItem(item, 1); }
        @Override public boolean start(Player p) {
            origin = new WorldTile(p); controller = p.getControlerManager().getControler();
            if (!environment(p)) return false;
            p.setNextFaceWorldTile(object); animate(p); setActionDelay(p, Native950Skilling.cadence(INSTANT_TICKS)); return true;
        }
        @Override public boolean process(Player p) { return environment(p); }
        @Override public int processWithDelay(Player p) {
            if (!process(p)) return -1;
            int[] mw = state(p);
            int mask = mw[0] | (1 << bit);
            int group = item == RUNIC_DIAMOND ? ELEMENTAL_MASK : CATALYTIC_MASK;
            if ((mask & group) == group) {
                int next = item == RUNIC_DIAMOND ? ELEMENTAL_DIAMOND : CATALYSED_DIAMOND;
                if (!Native950Skilling.exchange(p, new Item[]{new Item(item, 1)}, new Item[]{new Item(next, 1)})) return -1;
                mask &= ~group;
                p.sendMessage(item == RUNIC_DIAMOND ? "The diamond is now bound to elemental energy." : "The diamond is now bursting with catalysed elemental energy.");
            } else p.sendMessage("You imbue the diamond with the altar's energy.");
            mw[0] = mask; state(p, mw);
            xp(p, Skills.RUNECRAFTING, 1);
            return -1;
        }
        @Override public void stop(Player p) { stopped = true; setActionDelay(p, 1); }
    }

    /** "Check" on a runic imbued or elemental diamond: the altars it still needs. */
    static String diamondStatus(Player p, int item) {
        int mask = state(p)[0];
        StringBuilder missing = new StringBuilder();
        if (item == RUNIC_DIAMOND) { String[] n = {"air", "water", "earth", "fire"}; for (int i = 0; i < 4; i++) if ((mask & (1 << i)) == 0) missing.append(missing.length() > 0 ? ", " : "").append(n[i]); }
        else for (int i = 0; i < CATALYTIC_NAMES.length; i++) if ((mask & (1 << (4 + i))) == 0) missing.append(missing.length() > 0 ? ", " : "").append(CATALYTIC_NAMES[i]);
        return missing.length() == 0 ? "The diamond has been imbued at every altar it needs." : "The diamond still needs to be imbued at the " + missing + " altar" + (missing.indexOf(",") >= 0 ? "s." : ".");
    }

    // ------------------------------------------------------------------ timed projects

    static boolean start(Player p, WorldObject object, Project project) {
        if (level(p, project.skill) < project.level) { p.sendMessage("You need a " + (project.altar() ? "Runecrafting" : "Crafting") + " level of " + project.level + " to make the " + project.name + "."); return project.altar(); }
        if (!carries(p, project.consumed())) {
            if (project == Project.FOCUS_HOUSING && !p.getInventory().containsItem(SYNAPSE, 1)) p.sendMessage("You need an abyssal runic synapse to make the masterwork focus housing.");
            else p.sendMessage("You do not have the materials to make the " + project.name + ".");
            return project.altar();
        }
        return p.getActionManager().setAction(new Timed(object, project)) || project.altar();
    }
    static int progress(Player p, Project project) { return state(p)[1 + project.slot]; }

    private static final class Timed extends Action {
        final WorldObject object; final Project project; WorldTile origin; Object controller; boolean stopped;
        Timed(WorldObject object, Project project) { this.object = object; this.project = project; }
        private boolean environment(Player p) {
            return !stopped && steady(p, origin, controller) && (object == null || altarHere(p, object)) && carries(p, project.consumed());
        }
        @Override public boolean start(Player p) {
            origin = new WorldTile(p); controller = p.getControlerManager().getControler();
            if (!environment(p)) return false;
            if (object != null) p.setNextFaceWorldTile(object);
            int done = progress(p, project);
            p.sendMessage(done > 0 ? "You resume work on the " + project.name + " (" + done + "/" + project.actions + ")." : "You begin work on the " + project.name + ".");
            if (project.altar()) animate(p);
            setActionDelay(p, Native950Skilling.cadence(project.ticks)); return true;
        }
        @Override public boolean process(Player p) { return environment(p); }
        @Override public int processWithDelay(Player p) {
            if (!process(p)) return -1;
            int[] mw = state(p);
            int done = Math.min(project.actions, mw[1 + project.slot] + 1);
            if (done >= project.actions) {
                if (!Native950Skilling.exchange(p, project.consumed(), new Item[]{new Item(project.product, 1)})) { p.sendMessage("You do not have enough space in your backpack."); return -1; }
                mw[1 + project.slot] = 0; state(p, mw);
                xp(p, project.skill, project.xp);
                p.sendMessage("You finish the " + project.name + ".");
                return -1;
            }
            mw[1 + project.slot] = done; state(p, mw);
            xp(p, project.skill, project.xp);
            if (project.altar()) animate(p);
            return Native950Skilling.cadence(project.ticks);
        }
        @Override public void stop(Player p) { stopped = true; p.setNextAnimation(new Animation(-1)); setActionDelay(p, 1); }
    }

    // ------------------------------------------------------------------ backpack

    /** Item-on-item pairs this module owns. */
    static Object pair(int a, int b) {
        if (is(a, b, MELODIC, BRICK)) return "conduit";
        if (is(a, b, BINDING, DIAMOND)) return "diamond";
        if (is(a, b, BROWN_DYE, UNDEAD_LEATHER)) return "leather";
        if (is(a, b, UNWRAPPED_GRIP, DYED_LEATHER)) return Project.WRAP_GRIP;
        if (is(a, b, SMOOTHED_DIAMOND, BRICK)) return Project.UNHOUSED;
        return null;
    }
    private static boolean is(int a, int b, int x, int y) { return a == x && b == y || a == y && b == x; }
    static boolean handlesPair(int a, int b) { return pair(a, b) != null && verified(a) && verified(b); }
    static boolean combine(Player p, int a, int b) {
        Object what = pair(a, b);
        if (what instanceof Project) return start(p, null, (Project) what);
        if ("conduit".equals(what)) return craftConduit(p);
        if ("diamond".equals(what)) return infuseDiamond(p);
        if ("leather".equals(what)) return dyeLeather(p);
        return false;
    }
    /** Backpack menu options: "Craft" on melodic/binding essence and the smoothed diamond, "Smooth", "Wrap", "Check". */
    static boolean handlesOption(int item, String option) {
        if (option == null || !verified(item)) return false;
        switch (item) {
            case MELODIC: case BINDING: case SMOOTHED_DIAMOND: return "Craft".equalsIgnoreCase(option);
            case CATALYSED_DIAMOND: return "Smooth".equalsIgnoreCase(option);
            case UNWRAPPED_GRIP: return "Wrap".equalsIgnoreCase(option);
            case RUNIC_DIAMOND: case ELEMENTAL_DIAMOND: return "Check".equalsIgnoreCase(option);
            default: return false;
        }
    }
    static boolean option(Player p, int item, String option) {
        switch (item) {
            case MELODIC: return craftConduit(p);
            case BINDING: return infuseDiamond(p);
            case SMOOTHED_DIAMOND: return start(p, null, Project.UNHOUSED);
            case CATALYSED_DIAMOND: return start(p, null, Project.SMOOTH_DIAMOND);
            case UNWRAPPED_GRIP: return start(p, null, Project.WRAP_GRIP);
            case RUNIC_DIAMOND: case ELEMENTAL_DIAMOND: p.sendMessage(diamondStatus(p, item)); return true;
            default: return false;
        }
    }
    static boolean craftConduit(Player p) {
        if (level(p, Skills.CRAFTING) < 90) { p.sendMessage("You need a Crafting level of 90 to make a masterwork runic conduit."); return false; }
        Item[] in = {new Item(MELODIC, 4), new Item(BRICK, 1)};
        if (!carries(p, in)) { p.sendMessage("You need 4 melodic essence and a volatile runic brick to make a masterwork runic conduit."); return false; }
        if (!Native950Skilling.exchange(p, in, new Item[]{new Item(CONDUIT, 1)})) return false;
        xp(p, Skills.CRAFTING, 1); p.sendMessage("You combine the melodic essence and the brick into a masterwork runic conduit."); return true;
    }
    static boolean infuseDiamond(Player p) {
        if (level(p, Skills.RUNECRAFTING) < 110) { p.sendMessage("You need a Runecrafting level of 110 to infuse the diamond."); return false; }
        Item[] in = {new Item(BINDING, 4), new Item(DIAMOND, 1)};
        if (!carries(p, in)) { p.sendMessage("You need 4 binding essence and a diamond to make a runic imbued diamond."); return false; }
        if (!Native950Skilling.exchange(p, in, new Item[]{new Item(RUNIC_DIAMOND, 1)})) return false;
        int[] mw = state(p); mw[0] &= ~(ELEMENTAL_MASK | CATALYTIC_MASK); state(p, mw);
        xp(p, Skills.RUNECRAFTING, 1); p.sendMessage("You infuse the diamond with binding essence."); return true;
    }
    static boolean dyeLeather(Player p) {
        if (realLevel(p, Skills.CRAFTING) < 90) { p.sendMessage("You need a Crafting level of 90 to dye undead dragon leather."); return false; }
        Item[] in = {new Item(UNDEAD_LEATHER, 1), new Item(BROWN_DYE, 1)};
        if (!carries(p, in) || !Native950Skilling.exchange(p, in, new Item[]{new Item(DYED_LEATHER, 1)})) return false;
        p.sendMessage("You dye the undead dragon leather brown."); return true;
    }

    // ------------------------------------------------------------------ anvils

    static boolean acceptsAnvilItem(WorldObject object, int item) {
        if (object == null || !verified(item)) return false;
        if (object.getId() == DRAGONKIN_ANVIL && Native950RunecraftingWikiPassAssets.verified("object", DRAGONKIN_ANVIL)) return breakdown(item) != null;
        return Native950Smithing.isStation(object) && (item == GOLD_BAR || item == BRICK || item == CRYSTALLINE || item == GLORIOUS_BAR);
    }
    static boolean useOnAnvil(Player p, WorldObject object, int item) {
        if (object.getId() == DRAGONKIN_ANVIL) return breakDown(p, item);
        Smith smith = item == GLORIOUS_BAR ? Smith.FOCUS_BRACKET : item == BRICK || item == CRYSTALLINE ? Smith.STAFF_BASE
                : carries(p, Smith.STAFF_BASE.consumed()) ? Smith.STAFF_BASE : Smith.FOCUS_BRACKET;
        return startSmith(p, object, smith);
    }
    static int[] breakdown(int item) { for (int[] row : BREAKDOWN) if (row[0] == item) return row; return null; }
    static boolean breakDown(Player p, int item) {
        int[] row = breakdown(item);
        if (row == null) return false;
        if (level(p, Skills.SMITHING) < 99 || level(p, Skills.RUNECRAFTING) < 99) { p.sendMessage("You need Smithing and Runecrafting levels of 99 to break this weapon down."); return false; }
        int slot = p.getInventory().getItems().getThisItemSlot(item);
        Item weapon = slot < 0 ? null : p.getInventory().getItem(slot);
        if (weapon == null) return false;
        int amount = 2;
        int full = com.rs.cache.loaders.ItemDefinitions.getItemDefinitions(item).getCSOpcode(3385, 0);
        if (weapon.getCharges() > 0 && full > 0 && weapon.getCharges() * 2 < full) amount = 1;
        if (!Native950Skilling.exchangeSlot(p, slot, item, 1, new Item[]{new Item(row[1], amount)})) { p.sendMessage("You do not have enough space in your backpack."); return false; }
        p.sendMessage("You break the weapon down into " + amount + " essence.");
        return true;
    }

    static boolean startSmith(Player p, WorldObject anvil, Smith smith) {
        if (level(p, Skills.SMITHING) < 90) { p.sendMessage("You need a Smithing level of 90 to make the " + smith.name + "."); return false; }
        if (!p.getInventory().containsItem(HAMMER, 1) && !Native950Toolbelt.has(p, HAMMER)) { p.sendMessage("You need a hammer to work the metal."); return false; }
        if (!carries(p, smith.consumed())) { p.sendMessage("You do not have the materials to make the " + smith.name + "."); return false; }
        int[] mw = state(p);
        int kind = mw[11], done = mw[10];
        if (kind != 0 && kind != smith.kind && done > 0) {
            Smith other = kind == 1 ? Smith.STAFF_BASE : Smith.FOCUS_BRACKET;
            if (carries(p, other.consumed())) { p.sendMessage("You may only work on one masterwork piece at a time. Finish the " + other.name + " first."); return false; }
            done = 0;
        }
        mw[11] = smith.kind; mw[10] = done; state(p, mw);
        return p.getActionManager().setAction(new Forge(anvil, smith));
    }
    private static final class Forge extends Action {
        final WorldObject anvil; final Smith smith; WorldTile origin; Object controller; boolean stopped;
        Forge(WorldObject anvil, Smith smith) { this.anvil = anvil; this.smith = smith; }
        private boolean environment(Player p) {
            return !stopped && steady(p, origin, controller) && Native950Mining.current(anvil) && Native950Smithing.inReach(p, anvil)
                    && carries(p, smith.consumed()) && (p.getInventory().containsItem(HAMMER, 1) || Native950Toolbelt.has(p, HAMMER));
        }
        @Override public boolean start(Player p) {
            origin = new WorldTile(p); controller = p.getControlerManager().getControler();
            if (!environment(p)) return false;
            p.setNextFaceWorldTile(anvil); strike(p); setActionDelay(p, Native950Skilling.cadence(SMITH_STRIKE_TICKS)); return true;
        }
        private void strike(Player p) { if (Native950SmithingAssets.pin("sequence." + SMITH_SEQUENCE)) p.setNextAnimation(new Animation(SMITH_SEQUENCE)); }
        @Override public boolean process(Player p) { return environment(p); }
        @Override public int processWithDelay(Player p) {
            if (!process(p)) return -1;
            int[] mw = state(p);
            int done = Math.min(SMITH_PROGRESS, mw[10] + SMITH_PER_STRIKE);
            if (done >= SMITH_PROGRESS) {
                if (!Native950Skilling.exchange(p, smith.consumed(), new Item[]{new Item(smith.product, 1)})) { p.sendMessage("You do not have enough space in your backpack."); return -1; }
                mw[10] = 0; mw[11] = 0; state(p, mw);
                xp(p, Skills.SMITHING, 1); p.sendMessage("You finish the " + smith.name + ".");
                return -1;
            }
            mw[10] = done; state(p, mw);
            strike(p); return Native950Skilling.cadence(SMITH_STRIKE_TICKS);
        }
        @Override public void stop(Player p) { stopped = true; p.setNextAnimation(new Animation(-1)); setActionDelay(p, 1); }
    }

    // ------------------------------------------------------------------ combat passive

    static boolean mendingWeapon(int weapon) { for (int id : MENDING_WEAPONS) if (id == weapon) return Native950RunecraftingWikiPassAssets.verified("item", id); return false; }
    private static final String MENDING_CARRY = "native950.masterwork.mending.carry";
    /**
     * Masterworked Mending (wiki): the wielder heals 2% of the damage dealt with a masterwork weapon, uncapped. Engine
     * damage is in tens of life points; the sub-unit remainder carries to the next hit. Bleeds that continue after the
     * weapon is removed are not tracked (the weapon is checked when each hit lands).
     */
    static void mending(Player p, int damage) {
        if (p == null || damage <= 0 || p.isDead() || !mendingWeapon(p.getEquipment().getWeaponId())) return;
        Object carried = p.getTemporaryAttributtes().get(MENDING_CARRY);
        double total = damage * MENDING + (carried instanceof Double ? (Double) carried : 0);
        int heal = (int) total;
        p.getTemporaryAttributtes().put(MENDING_CARRY, total - heal);
        if (heal <= 0 || p.getHitpoints() >= p.getMaxHitpoints()) return;
        p.heal(heal, 0, 0, false); p.addHitBars(); p.refreshHitPoints();
    }

    // ------------------------------------------------------------------ persistence (feature tag 46)

    /**
     * Feature tag {@link #TAG} (own tag, not the Runecrafting progress tag 44): version byte then 12 ints -
     * [0] diamond altar mask (bits 0-3 air/water/earth/fire, 4-14 mind..time), [1..9] timed-project actions done
     * (Project.slot + 1), [10] masterwork smithing progress (0..10,000), [11] its piece (0 none, 1 staff base, 2 bracket).
     */
    static final int TAG = 46, VERSION = 1, INTS = 12, BYTES = 1 + 4 * INTS;
    static int[] state(Player p) {
        int[] out = new int[INTS];
        byte[] raw = p == null ? null : Native950FeatureState.stored(p).get(TAG);
        if (raw == null || raw.length != BYTES || raw[0] != VERSION) return out;
        java.nio.ByteBuffer b = java.nio.ByteBuffer.wrap(raw); b.get();
        for (int i = 0; i < INTS; i++) out[i] = b.getInt();
        if (out[0] < 0 || out[0] > (ELEMENTAL_MASK | CATALYTIC_MASK)) out[0] = 0;
        for (Project project : Project.values()) { int v = out[1 + project.slot]; if (v < 0 || v >= project.actions) out[1 + project.slot] = 0; }
        if (out[11] < 0 || out[11] > 2 || out[10] < 0 || out[10] >= SMITH_PROGRESS) { out[10] = 0; out[11] = 0; }
        return out;
    }
    static void state(Player p, int[] v) {
        if (p == null || v == null || v.length != INTS) return;
        boolean empty = true; for (int x : v) if (x != 0) { empty = false; break; }
        if (empty) { Native950FeatureState.put(p, TAG, null); return; }
        java.nio.ByteBuffer b = java.nio.ByteBuffer.allocate(BYTES); b.put((byte) VERSION);
        for (int x : v) b.putInt(x);
        Native950FeatureState.put(p, TAG, b.array());
    }

    // ------------------------------------------------------------------ shared

    static boolean steady(Player p, WorldTile origin, Object controller) {
        return controller == p.getControlerManager().getControler() && !Native950Thieving.underCombat(p) && Native950Runecrafting.stationary(p)
                && origin != null && p.matches(origin);
    }
    static boolean altarHere(Player p, WorldObject object) {
        return Native950Mining.current(object) && Native950Mining.inReach(p, object) && altarKey(object) >= 0;
    }
    static void animate(Player p) { if (Native950Runecrafting.verifiedEffects()) p.setNextAnimation(new Animation(Native950Runecrafting.CRAFT_SEQUENCE)); }
    static void xp(Player p, int skill, double xp) {
        if (xp <= 0) return;
        p.getSkills().addXp(skill, xp); Native950SkillingPets.experience(p, skill, xp);
    }
}
