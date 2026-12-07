package com.rs.game.player.client;

import com.rs.game.Animation;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.game.player.actions.Action;

/**
 * Imbuing and ascending eternal magic weapons (RS3 wiki, Runecrafting "Imbuing weapons" and the Eternal magic wand/orb/staff
 * upgrade tables, 2025 Runecrafting update).
 *
 * <ul>
 *   <li>Use an eternal magic wand or orb (Runecrafting 100) or staff (104) on any rune altar except Ourania; the weapon becomes
 *       an unfinished imbued weapon until the next tier's progress is reached. Essence comes from the backpack, then the
 *       pouches; rune essence only where that altar accepts it.</li>
 *   <li>Every 3 ticks one essence gives 10 progress (12 from 101 "elemental imbuing", 13 from 106 "catalytic imbuing"); a tier
 *       needs 10 progress per listed essence and pays its listed experience in proportion to progress. Essence is saved 2% of
 *       the time from 102 and 4% from 107. Wand/orb tiers: 50/50/100/150/200/250 essence, 90 XP each; staff tiers:
 *       60/60/120/180/240/300 essence, 105 XP each. Savvy runecrafting is for crafting runes and does not apply.</li>
 *   <li>A saturated weapon used on the Ourania altar is ascended over 3 minutes (staff 3.6 minutes, the tables' time difference)
 *       for 22,500 XP (staff 31,560), +5%/+10% for wands and orbs at 105/108 and staves at 106/109, destroying the weapon; from
 *       103 it also yields 50 runes of one random Ourania type.</li>
 * </ul>
 * The project (weapon, tier, mode, progress) persists in Native950RunecraftingProgress, so an interrupted imbue resumes when
 * the unfinished imbued weapon is used on a suitable altar again. Progress bars above the head are not drawn.
 */
final class Native950RunecraftingEternal {
    static final int UNFINISHED = 58493, STEP_TICKS = 3;

    enum Weapon {
        STAFF(104, 105, 31560, 360, 106, 109, new int[]{58494, 58496, 58498, 58499, 58500, 58501, 58502}, 58504, new int[]{60, 60, 120, 180, 240, 300}),
        WAND(100, 90, 22500, 300, 105, 108, new int[]{58505, 58507, 58509, 58510, 58511, 58512, 58513}, 58515, new int[]{50, 50, 100, 150, 200, 250}),
        ORB(100, 90, 22500, 300, 105, 108, new int[]{58516, 58518, 58520, 58521, 58522, 58523, 58524}, 58526, new int[]{50, 50, 100, 150, 200, 250});
        final int level, xpPerEssence, ascendXp, ascendTicks, bonus5, bonus10, ascended; final int[] tiers, essence;
        Weapon(int level, int xpPerEssence, int ascendXp, int ascendTicks, int bonus5, int bonus10, int[] tiers, int ascended, int[] essence) {
            this.level = level; this.xpPerEssence = xpPerEssence; this.ascendXp = ascendXp; this.ascendTicks = ascendTicks;
            this.bonus5 = bonus5; this.bonus10 = bonus10; this.tiers = tiers; this.ascended = ascended; this.essence = essence;
        }
        int tierOf(int item) { for (int i = 0; i < tiers.length; i++) if (tiers[i] == item) return i; return -1; }
        /** Progress needed to go from tier {@code from} to {@code from+1}. */
        int needed(int from) { return essence[from] * 10; }
        double tierXp(int from) { return essence[from] * (double) xpPerEssence; }
    }

    private Native950RunecraftingEternal() { }

    static Weapon weapon(int item) { for (Weapon w : Weapon.values()) if (w.tierOf(item) >= 0) return w; return null; }
    static boolean handlesItem(Native950Runecrafting.Altar altar, int item) {
        return altar != null && (item == UNFINISHED || weapon(item) != null) && Native950Runecrafting.verifiedItem(item) != null;
    }

    static int progressPerStep(int level) { return level >= 106 ? 13 : level >= 101 ? 12 : 10; }
    static double savingChance(int level) { return level >= 107 ? 0.04 : level >= 102 ? 0.02 : 0; }
    static double ascendMultiplier(Weapon w, int level) { return 1 + (level >= w.bonus10 ? 0.10 : level >= w.bonus5 ? 0.05 : 0); }

    /** Item used on an altar. Returns true when the use was an eternal-weapon use (handled, even if refused). */
    static boolean use(Player p, WorldObject object, Native950Runecrafting.Altar altar, int item) {
        int level = p.getSkills().getLevel(Skills.RUNECRAFTING);
        int[] project = Native950RunecraftingProgress.readAll(p);
        Weapon w; int tier; int mode; int progress;
        if (item == UNFINISHED) {
            if (project[3] < 0) { p.sendMessage("This weapon has lost its imbuing project."); return true; }
            w = Weapon.values()[project[3]]; tier = project[4]; mode = project[5]; progress = project[6];
        } else {
            w = weapon(item); tier = w.tierOf(item); mode = tier == 6 ? 1 : 0; progress = 0;
            if (project[3] >= 0 && p.getInventory().containsItem(UNFINISHED, 1)) { p.sendMessage("Finish the weapon you are already imbuing first."); return true; }
        }
        boolean ourania = altar == Native950Runecrafting.Altar.OURANIA;
        if (level < w.level) { p.sendMessage("You need a Runecrafting level of " + w.level + " to " + (mode == 1 ? "ascend" : "imbue") + " this weapon."); return true; }
        if (mode == 1 && !ourania) { p.sendMessage("A fully saturated weapon can only be ascended at the Ourania altar."); return true; }
        if (mode == 0 && ourania) { p.sendMessage("Weapons are imbued at the other rune altars; the Ourania altar ascends saturated weapons."); return true; }
        if (mode == 0 && progress < w.needed(tier) && pure(p) + normal(p, altar) <= 0) { p.sendMessage("You need essence to imbue this weapon."); return true; }
        if (item != UNFINISHED) {
            if (!Native950Skilling.exchange(p, new Item[]{new Item(item, 1)}, new Item[]{new Item(UNFINISHED, 1)})) return true;
            Native950RunecraftingProgress.project(p, w.ordinal(), tier, mode, 0);
        }
        p.getActionManager().setAction(new Project(object, altar, w, tier, mode, progress));
        return true;
    }

    private static int pure(Player p) { return p.getInventory().getAmountOf(7936) + Native950RunecraftingPouches.available(p, 7936); }
    private static int normal(Player p, Native950Runecrafting.Altar altar) {
        return altar.pureOnly ? 0 : p.getInventory().getAmountOf(1436) + Native950RunecraftingPouches.available(p, 1436);
    }
    /** Backpack first, then pouches; pure before rune essence. */
    private static boolean consume(Player p, Native950Runecrafting.Altar altar) {
        for (int id : altar.pureOnly ? new int[]{7936} : new int[]{7936, 1436}) {
            if (p.getInventory().containsItem(id, 1)) { p.getInventory().deleteItem(id, 1); return true; }
        }
        for (int id : altar.pureOnly ? new int[]{7936} : new int[]{7936, 1436})
            if (Native950RunecraftingPouches.available(p, id) > 0) return Native950RunecraftingPouches.take(p, id, 1) == 1;
        return false;
    }

    private static final class Project extends Action {
        final WorldObject object; final Native950Runecrafting.Altar altar; final Weapon weapon; final int tier, mode;
        int progress; WorldTile origin; Object controller; boolean stopped; double paid;
        Project(WorldObject object, Native950Runecrafting.Altar altar, Weapon weapon, int tier, int mode, int progress) {
            this.object = object; this.altar = altar; this.weapon = weapon; this.tier = tier; this.mode = mode; this.progress = progress;
        }
        private int needed() { return mode == 1 ? weapon.ascendTicks / STEP_TICKS * 10 : weapon.needed(tier); }
        private boolean environment(Player p) {
            return !stopped && controller == p.getControlerManager().getControler() && !Native950Thieving.underCombat(p) && Native950Runecrafting.stationary(p)
                    && origin != null && p.matches(origin) && Native950Mining.current(object) && Native950Mining.inReach(p, object)
                    && Native950Runecrafting.definition(object) == altar && p.getInventory().containsItem(UNFINISHED, 1);
        }
        @Override public boolean start(Player p) {
            origin = new WorldTile(p); controller = p.getControlerManager().getControler();
            if (!environment(p)) return false;
            p.setNextFaceWorldTile(object); p.sendMessage(mode == 1 ? "You begin to ascend the weapon." : "You begin to imbue the weapon."); setActionDelay(p, Native950Skilling.cadence(STEP_TICKS)); return true;
        }
        @Override public boolean process(Player p) { return environment(p) && (mode == 1 || progress >= needed() || pure(p) + normal(p, altar) > 0); }
        @Override public int processWithDelay(Player p) {
            if (!process(p)) { if (mode == 0 && pure(p) + normal(p, altar) <= 0) p.sendMessage("You have run out of essence."); return -1; }
            int level = p.getSkills().getLevel(Skills.RUNECRAFTING), gain = mode == 1 ? 10 : progressPerStep(level);
            if (mode == 0 && progress < needed() && !(Native950BossRandom.live().chance(savingChance(level))) && !consume(p, altar)) return -1;
            gain = Math.min(gain, needed() - progress); progress += gain;
            double total = mode == 1 ? weapon.ascendXp * ascendMultiplier(weapon, level) : weapon.tierXp(tier);
            double xp = total * gain / needed();
            p.getSkills().addXp(Skills.RUNECRAFTING, xp); Native950SkillingPets.experience(p, Skills.RUNECRAFTING, xp);
            p.setNextAnimation(new Animation(Native950Runecrafting.CRAFT_SEQUENCE));
            if (progress < needed()) { Native950RunecraftingProgress.project(p, weapon.ordinal(), tier, mode, progress); return Native950Skilling.cadence(STEP_TICKS); }
            if (mode == 1) {
                Native950RunecraftingProgress.project(p, -1, 0, 0, 0);
                p.getInventory().deleteItem(UNFINISHED, 1);
                if (level >= 103) {
                    int[][] runes = Native950RunecraftingOurania.runes(); int rune = runes[Native950BossRandom.live().between(0, runes.length - 1)][0];
                    if (!Native950Skilling.giveItem(p, rune, 50)) com.rs.game.World.addGroundItem(new Item(rune, 50), new WorldTile(p), p, true, 60);
                }
                p.sendMessage("The weapon's power is released into the altar as it ascends.");
            } else {
                // Retain finished work if delivery is refused, so retrying neither spends essence nor awards twice.
                Native950RunecraftingProgress.project(p, weapon.ordinal(), tier, mode, progress);
                if(!Native950Skilling.exchange(p, new Item[]{new Item(UNFINISHED, 1)}, new Item[]{new Item(weapon.tiers[tier + 1], 1)}))return -1;
                Native950RunecraftingProgress.project(p, -1, 0, 0, 0);
                Native950AchievementRunecrafting.imbued(p,weapon,tier+1);
                p.sendMessage("You finish imbuing the weapon.");
            }
            return -1;
        }
        @Override public void stop(Player p) { stopped = true; p.setNextAnimation(new Animation(-1)); setActionDelay(p, 1); }
    }
}
