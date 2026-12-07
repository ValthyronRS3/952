package com.rs.game.player.client;

import com.rs.game.Animation;
import com.rs.game.Graphics;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.game.player.actions.Action;
import com.rs.game.player.content.RuneCrafting;

/**
 * Soul runes (level 90), the only 90+ Runecrafting method.
 *
 * RS3 wiki, Template:Soul rune crafting: "A charger is located east of the altar... The altar must
 * first be charged by depositing pure essence into the charger and then choose the 'Charge altar'
 * option on it to start crafting soul runes. 4 essence will generate 1 charge, giving 10
 * Runecrafting experience and taking 6 seconds to create. 5 charges can be used to create 12 soul
 * runes, giving 220 experience per charge... The charger has a capacity of 100 essence... The altar
 * can hold up to 100 charges."
 *
 * Cache: charger 109428 [Deposit, Charge altar, Check storage] at 1956,6688; soul altar 109429
 * [Use, null, Craft runes, Imbue weapons, Configure] at 1952,6686 (reports/runecrafting-audit.md 1.4).
 */
public final class Native950RunecraftingSoul {
    public static final int CHARGER = 109428, ALTAR = 109429, SOUL_RUNE = 566, LEVEL = 90;
    /** 6 seconds per charge at 600 ms a tick. */
    public static final int CHARGE_TICKS = 10;
    private static final Object KEY = new Object();

    private Native950RunecraftingSoul() { }

    static int[] state(Player p) {
        Object value = p.getTemporaryAttributtes().get(KEY);
        if (value instanceof int[] && ((int[]) value).length == 2) return (int[]) value;
        int[] fresh = new int[2];
        p.getTemporaryAttributtes().put(KEY, fresh);
        return fresh;
    }

    public static int[] snapshot(Player p) { return p == null || !p.isNative950() ? new int[2] : state(p).clone(); }

    public static int[] validateSnapshot(int[] values) {
        if (values == null || values.length != 2) throw new IllegalArgumentException("Invalid soul altar state length");
        if (values[0] < 0 || values[0] > RuneCrafting.SOUL_CHARGER_ESSENCE_CAP
                || values[1] < 0 || values[1] > RuneCrafting.SOUL_ALTAR_CHARGE_CAP)
            throw new IllegalArgumentException("Soul altar state out of range");
        return values.clone();
    }

    public static void restore(Player p, int[] values) {
        if (p != null) p.getTemporaryAttributtes().put(KEY, validateSnapshot(values));
    }

    public static int chargerEssence(Player p) { return state(p)[0]; }
    public static int altarCharges(Player p) { return state(p)[1]; }

    public static boolean isCharger(WorldObject object) {
        if (object == null || object.getId() != CHARGER || !Native950Runecrafting.verifiedObject(CHARGER)) return false;
        com.rs.cache.loaders.ObjectDefinitions d = object.getDefinitions();
        return d != null && d.loaded && d.transforms == null && d.options != null && d.options.length >= 3
                && "Deposit".equals(d.options[0]) && "Charge altar".equals(d.options[1]) && "Check storage".equals(d.options[2]);
    }

    public static boolean handles(WorldObject object, int option) {
        return option >= 1 && option <= 3 && isCharger(object);
    }

    /** The soul altar itself: ordinary altar captions, but it binds stored charges, not essence. */
    public static boolean isAltar(WorldObject object) {
        if (object == null || object.getId() != ALTAR || object.getType() < 0 || object.getType() > 22
                || !Native950Runecrafting.verifiedObject(ALTAR)) return false;
        com.rs.cache.loaders.ObjectDefinitions d = object.getDefinitions();
        return d != null && d.loaded && d.transforms == null && "Soul altar".equals(d.name)
                && d.options != null && d.options.length >= 3 && "Craft runes".equals(d.options[2]);
    }

    public static boolean start(Player p, WorldObject object, int option) {
        if (p == null || !p.isNative950() || !isCharger(object)) return false;
        if (!Native950Mining.current(object) || !Native950Mining.inReach(p, object)) return false;
        if (p.getSkills().getLevel(Skills.RUNECRAFTING) < LEVEL) {
            p.sendMessage("You need a Runecrafting level of " + LEVEL + " to use the soul altar.");
            return false;
        }
        int[] s = state(p);
        if (option == 3) {
            p.sendMessage("The charger holds " + s[0] + " of " + RuneCrafting.SOUL_CHARGER_ESSENCE_CAP
                    + " pure essence, and the altar holds " + s[1] + " of " + RuneCrafting.SOUL_ALTAR_CHARGE_CAP + " charges.");
            return true;
        }
        if (option == 1) return deposit(p, s);
        return p.getActionManager().setAction(new ChargeAltar(object));
    }

    private static boolean deposit(Player p, int[] s) {
        int free = RuneCrafting.SOUL_CHARGER_ESSENCE_CAP - s[0];
        if (free <= 0) { p.sendMessage("The charger is already full."); return false; }
        int available = p.getInventory().getAmountOf(Native950RunecraftingPouches.PURE_ESSENCE)
                + Native950RunecraftingPouches.available(p, Native950RunecraftingPouches.PURE_ESSENCE);
        if (available <= 0) { p.sendMessage("You need pure essence to charge the soul altar."); return false; }
        int moved = Math.min(free, available);
        int fromBackpack = Math.min(moved, p.getInventory().getAmountOf(Native950RunecraftingPouches.PURE_ESSENCE));
        if (!Native950RunecraftingPouchTxn.exchange(p,fromBackpack==0?new Item[0]:new Item[]{new Item(Native950RunecraftingPouches.PURE_ESSENCE,fromBackpack)},new Item[0],moved-fromBackpack,0,0)) {p.sendMessage("The essence could not be deposited.");return false;}
        int fromPouches=moved-fromBackpack;s[0]+=moved;
        p.sendMessage("You deposit " + (fromBackpack + fromPouches) + " pure essence into the charger; it now holds " + s[0] + ".");
        return true;
    }

    /** Repeating charge action: 4 pure essence -> 1 charge for 10 XP, every 6 seconds. */
    static final class ChargeAltar extends Action {
        final WorldObject charger; WorldTile origin; Object controller; boolean stopped;
        ChargeAltar(WorldObject charger) { this.charger = charger; }
        private boolean environment(Player p) {
            return !stopped && controller == p.getControlerManager().getControler() && !Native950Thieving.underCombat(p)
                    && Native950Runecrafting.stationary(p) && origin != null && p.matches(origin)
                    && Native950Mining.current(charger) && Native950Mining.inReach(p, charger) && isCharger(charger);
        }
        @Override public boolean start(Player p) {
            origin = new WorldTile(p); controller = p.getControlerManager().getControler();
            if (p.getNextWalkDirection() != -1 || p.hasTeleported() || !environment(p)) return false;
            int[] s = state(p);
            if (s[0] < RuneCrafting.SOUL_ESSENCE_PER_CHARGE) {
                p.sendMessage("Deposit at least " + RuneCrafting.SOUL_ESSENCE_PER_CHARGE + " pure essence into the charger first.");
                return false;
            }
            if (s[1] >= RuneCrafting.SOUL_ALTAR_CHARGE_CAP) {
                p.sendMessage("The soul altar cannot hold any more charges; bind them into runes first."); return false;
            }
            p.setNextFaceWorldTile(charger); setActionDelay(p, 1); return true;
        }
        @Override public boolean process(Player p) {
            int[] s = state(p);
            return environment(p) && p.getSkills().getLevel(Skills.RUNECRAFTING) >= LEVEL
                    && s[0] >= RuneCrafting.SOUL_ESSENCE_PER_CHARGE && s[1] < RuneCrafting.SOUL_ALTAR_CHARGE_CAP;
        }
        @Override public int processWithDelay(Player p) {
            if (!process(p)) return -1;
            int[] s = state(p);
            s[0] -= RuneCrafting.SOUL_ESSENCE_PER_CHARGE; s[1]++;
            p.getSkills().addXp(Skills.RUNECRAFTING, RuneCrafting.SOUL_CHARGE_XP);
            p.setNextAnimation(new Animation(791));
            p.sendMessage("You charge the soul altar. Charges: " + s[1] + "; essence left: " + s[0] + ".");
            return Native950Skilling.cadence(CHARGE_TICKS);
        }
        @Override public void stop(Player p) { stopped = true; p.setNextAnimation(new Animation(-1)); setActionDelay(p, 1); }
    }

    /**
     * Bind stored charges into soul runes. Five charges make twelve runes and pay 220 XP per charge.
     * Retail lets an individual charge fail to bind (no runes, full XP); the failure rate is not
     * published and the wiki's own totals (100 charges -> 240 runes, 22,000 XP) assume every charge
     * binds, so this port binds every charge. See reports/runecrafting.md.
     */
    public static boolean craft(Player p, WorldObject object) {
        // isAltar re-validates the cache definition and current(...) refuses a removed altar; the
        // reach test stays with the router (processSkillApproach -> canReachNow), which owns it for
        // this one-shot option exactly as it does for every other object option.
        if (p == null || !p.isNative950() || !isAltar(object) || !Native950Mining.current(object)) return false;
        if (p.getSkills().getLevel(Skills.RUNECRAFTING) < LEVEL) {
            p.sendMessage("You need a Runecrafting level of " + LEVEL + " to craft soul runes."); return false;
        }
        int[] s = state(p);
        int batches = s[1] / RuneCrafting.SOUL_CHARGES_PER_CRAFT;
        if (batches <= 0) {
            p.sendMessage("The soul altar needs at least " + RuneCrafting.SOUL_CHARGES_PER_CRAFT
                    + " charges; use the charger to the east first.");
            return false;
        }
        int charges = batches * RuneCrafting.SOUL_CHARGES_PER_CRAFT;
        int runes = Native950Powerbursts.sorceryPreview(p, batches * RuneCrafting.SOUL_RUNES_PER_CRAFT);
        if (Native950Runecrafting.verifiedItem(SOUL_RUNE) == null) return false;
        Native950RunecraftingProgress.Anima anima = Native950RunecraftingProgress.animaPlan(p, SOUL_RUNE, charges, Native950BossRandom.live());
        java.util.List<Item> ingredients = new java.util.ArrayList<>(); anima.ingredients(ingredients);
        Native950RunecraftingSkills15Attuner.Plan attuned = Native950RunecraftingSkills15Attuner.plan(p, 17, Native950BossRandom.live()); // SKILLS15 runecrafting: runic attuner (soul altar key 17)
        Item[] produced = anima.outputs(new Item[]{new Item(SOUL_RUNE, runes)}); produced = new Item[]{new Item(SOUL_RUNE, attuned.runes(produced[0].getAmount(), Native950BossRandom.live()))};
        if (!(ingredients.isEmpty() ? Native950Skilling.giveItems(p, produced) : Native950Skilling.exchange(p, ingredients.toArray(new Item[0]), produced))) {
            p.sendMessage("Your backpack cannot hold the soul runes."); return false;
        }
        s[1] -= charges;
        runes = produced[0].getAmount(); anima.completed(p); Native950Powerbursts.sorceryCrafted(p);
        Native950AchievementEvents.runes(p,produced);
        p.getSkills().addXp(Skills.RUNECRAFTING, RuneCrafting.SOUL_CRAFT_XP_PER_CHARGE * charges * (Native950Runecrafting.savvyMultiplier(p) + attuned.xpBonus));
        Native950Urns.fill(p, Skills.RUNECRAFTING, 90, RuneCrafting.SOUL_CRAFT_XP_PER_CHARGE * charges * (Native950Runecrafting.savvyMultiplier(p) + attuned.xpBonus));
        Native950RunecraftingProgress.crafted(p, 0, charges, Native950BossRandom.live());
        p.addRunesMade(runes); p.addSoulRunesMade(runes);
        p.setNextAnimation(new Animation(791)); p.setNextGraphics(new Graphics(186, 0, 110));
        p.sendMessage("You attempt to bind the temple's power into Soul runes."); // SKILLS15 runecrafting: exact Template:Soul rune crafting text
        Native950RunecraftingSkills15.playCraftSound(p, Native950RunecraftingSkills15.craftSound(SOUL_RUNE));
        if (attuned.active) Native950RunecraftingSkills15Attuner.completed(p, attuned, Native950BossRandom.live());
        return true;
    }

    public static java.util.List<Native950ItemCatalog.Entry> itemEntries() {
        java.util.List<Native950ItemCatalog.Entry> entries = new java.util.ArrayList<>();
        Native950ItemCatalog.Entry rune = Native950Runecrafting.verifiedItem(SOUL_RUNE);
        if (rune != null) entries.add(rune);
        return entries;
    }

    public static void verifyCacheBindings() {
        if (!Native950Runecrafting.verifiedObject(CHARGER) || !Native950Runecrafting.verifiedObject(ALTAR)
                || Native950Runecrafting.verifiedItem(SOUL_RUNE) == null)
            throw new IllegalStateException("Unverified 950 soul altar binding");
        if (!isCharger(new WorldObject(CHARGER, 10, 2, 1956, 6688, 0)))
            throw new IllegalStateException("950 soul charger options changed");
    }
}
