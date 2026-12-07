package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.ObjectDefinitions;
import com.rs.game.Region;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.item.Item;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import java.util.*;

/**
 * BIG8 Archaeology: [[Relic powers]] at the [[mysterious monolith]] (RS3 wiki, fetched 27 Sep 2026).
 *
 * <p>"Offer relic" consumes each carried relic whose power is still locked and unlocks the power. "Manage powers"
 * harnesses up to three powers into the active loadout: harnessing costs 20 chronotes per monolith energy and the
 * active loadout's energy may not exceed the monolith energy limit (150 after the tutorial, +100 Mysterious Monolith:
 * Existence, +150 Architecture, +100 Symbology, +150 Mysterious City = 650). Two loadouts by default, a third bought
 * in the Guild shop (Professor), a fourth at Guildmaster; switching the active loadout costs 80% of the chronote cost
 * of its relics, less any relic that is already harnessed in the current loadout (2025 relic presets update).</p>
 *
 * <p>The dig-site scenery is multilocation {@link #MONOLITH_MULTI} (varbit {@link #MONOLITH_VARBIT}): tutorial
 * {@link #MONOLITH_TUTORIAL} ("Interact"), powered {@link #MONOLITH} ("Manage powers" / "Offer relic"), and open
 * {@link #MONOLITH_OPEN}. The client clicks a drawn child while the region still holds the parent; {@link #monolithView}
 * resolves that the same way Campus material storage does.</p>
 *
 * <p>Effects implemented: Flow State (Archaeology precision +20%, no soil), the four Inspire powers (+2% XP by skill group,
 * through the native Skills XP path), Endurance (no run energy drain) and Pouch Protector. Every other power is unlocked, harnessed and saved but its effect lives in another
 * skill's code and is NOT wired in this pass ({@link #active} is the query those systems should call).
 * DEVIATION: Mysterious City is a level-120 mystery that is not ported, so its +150 energy is granted at level 120.</p>
 */
public final class Native950ArchaeologyRelics {
    public static final int MONOLITH = 116440, MONOLITH_OPEN = 119870, MONOLITH_SMALL = 119869;
    /** Dig-site multilocation parent (map tile ~3361,3382). */
    public static final int MONOLITH_MULTI = 115416, MONOLITH_TUTORIAL = 115415, MONOLITH_VARBIT = 49357, MONOLITH_POWERED = 1;
    static final int[] MONOLITH_FORMS = {MONOLITH_TUTORIAL, MONOLITH, MONOLITH_OPEN, -1};
    private static Object verified;
    public static final class Power {
        public final int index, energy, relic;
        public final String name, effect;
        Power(int index, String name, int energy, int relic, String effect) { this.index = index; this.name = name; this.energy = energy; this.relic = relic; this.effect = effect; }
        public int chronotes() { return energy * 20; }
    }
    static final List<Power> POWERS = new ArrayList<>();
    public static final int FONT_OF_LIFE, FLOW_STATE, INSPIRE_EFFORT, POUCH_PROTECTOR = 11, ENDURANCE = 13, INSPIRE_LOVE = 29, INSPIRE_GENIUS = 31, INSPIRE_AWE = 32;
    static {
        Object[][] rows = {
                {"Font of Life", 50, 49588, "Increases maximum health by 500."},
                {"Berserker's Fury", 250, 49602, "Deal up to +5.5% damage the lower your life points are below max."},
                {"Hungry Like the Wolf", 100, 61713, "Food restores an additional 100 life points and costs no adrenaline."},
                {"Shadow's Grace", 50, 51879, "Halves the cooldown of Surge, Escape, Bladed Dive, Dive and Barge."},
                {"Blessing of Het", 100, 52828, "Food and potions heal 10% more life points."},
                {"Death Ward", 150, 49603, "5% damage reduction below 50% life points; 10% below 25%."},
                {"Fury of the Small", 150, 49592, "Adrenaline-generating basic abilities generate +1% adrenaline."},
                {"Persistent Rage", 150, 49600, "Adrenaline builds by 5% every 1.2 seconds outside combat."},
                {"Heightened Senses", 350, 49613, "Increases maximum adrenaline by 10%."},
                {"Conservation of Energy", 350, 49594, "Regain 10% adrenaline after using an ultimate ability."},
                {"Unexpected Diplomacy", 50, 49604, "10% more reputation at the Heart, Farming Guild, Menaphos and Mazcab."},
                {"Pouch Protector", 100, 49593, "Runecrafting pouches never degrade."},
                {"Nexus Mod", 150, 49597, "Arrive at the centre of the Abyss."},
                {"Endurance", 100, 49591, "Running no longer drains run energy."},
                {"Pharm Ecology", 150, 49598, "Herb and mushroom patches no longer become diseased."},
                {"Always Adze", 100, 49599, "Cut logs are always burned for Firemaking XP."},
                {"Sticky Fingers", 100, 49601, "Auto-pickpocketing is 50% faster for 33% less XP."},
                {"Deathless", 100, 49596, "No penalty for dying in Dungeoneering."},
                {"Divine Conversion", 100, 49590, "Convert an entire backpack of memories at once."},
                {"Bait and Switch", 100, 50700, "Fish are cooked when caught."},
                {"Flow State", 200, 50701, "20% more excavation precision, but no soil."},
                {"Death Note", 150, 50702, "Guaranteed bone and ash drops are noted."},
                {"Abyssal Link", 250, 49595, "Spellbook teleports need no runes but give no Magic XP."},
                {"Slayer Introspection", 200, 49589, "Choose between the minimum and maximum Slayer assignment amounts."},
                {"Ring of Luck", 50, 49609, "Always tier 1 luck."},
                {"Ring of Wealth", 100, 49610, "Always tier 2 luck."},
                {"Ring of Fortune", 150, 49611, "Always tier 3 luck."},
                {"Luck of the Dwarves", 200, 49612, "Always tier 4 luck."},
                {"Spirit Weaver", 50, 56970, "50% more XP when making Summoning pouches, one at a time."},
                {"Inspire Love", 250, 49608, "2% more XP in support skills."},
                {"Inspire Effort", 250, 49606, "2% more XP in gathering skills."},
                {"Inspire Genius", 250, 49607, "2% more XP in artisan skills."},
                {"Inspire Awe", 250, 49605, "2% more XP in combat skills."}};
        for (int i = 0; i < rows.length; i++) POWERS.add(new Power(i, (String) rows[i][0], (Integer) rows[i][1], (Integer) rows[i][2], (String) rows[i][3]));
        FONT_OF_LIFE = 0; FLOW_STATE = 20; INSPIRE_EFFORT = 30;
    }
    private Native950ArchaeologyRelics() { }

    public static List<Power> powers() { return Collections.unmodifiableList(POWERS); }
    public static Power byRelic(int item) { for (Power p : POWERS) if (p.relic == item) return p; return null; }
    public static boolean unlocked(Player p, int index) {
        if (Native950LeagueRelics.antiquarian(p) && Native950ArchaeologyState.progress(p).qualification >= Native950ArchaeologyState.INTERN) return true;
        return (Native950ArchaeologyState.relics(p).unlocked & (1L << index)) != 0;
    }
    /** True when the power is harnessed in the player's active loadout. */
    public static boolean active(Player p, int index) {
        if (p == null) return false;
        Native950ArchaeologyState.Relics r = Native950ArchaeologyState.relics(p);
        for (int v : r.loadouts[r.active]) if (v == index) return true;
        return false;
    }
    public static int loadouts(Player p) {
        Native950ArchaeologyState.Progress s = Native950ArchaeologyState.progress(p);
        return 2 + s.extraLoadout + (s.qualification >= Native950ArchaeologyState.GUILDMASTER ? 1 : 0);
    }
    /** Monolith energy limit (wiki Relic powers#Monolith energy limit). */
    public static int energyLimit(Player p) {
        int limit = 150;
        Native950ArchaeologyState.Progress s = Native950ArchaeologyState.progress(p);
        int done = s.researchEarly;
        if ((done & 1) != 0) limit += 100;
        if ((done & 2) != 0) limit += 150;
        if ((done & 4) != 0) limit += 100;
        if (p.getSkills().getLevel(Skills.ARCHAEOLOGY) >= 120) limit += 150;
        return Native950LeagueRelics.monolithEnergy(p, limit);
    }
    public static int energyUsed(int[] loadout) { int e = 0; for (int v : loadout) if (v >= 0) e += POWERS.get(v).energy; return e; }

    static void verify() {
        if (Cache.STORE != null && verified == Cache.STORE) return;
        ObjectDefinitions multi = ObjectDefinitions.getObjectDefinitions(MONOLITH_MULTI);
        if (multi.configFileId != MONOLITH_VARBIT || !Arrays.equals(multi.transforms, MONOLITH_FORMS))
            throw new IllegalStateException("Changed mysterious monolith multilocation forms");
        verified = Cache.STORE;
    }
    /** Powered child the dig-site multilocation should draw after Archaeology release. */
    static int drawn(Player p) {
        if (p == null) return MONOLITH;
        verify();
        int value = p.getVarsManager().getBitValue(MONOLITH_VARBIT);
        if (value >= 0 && value < MONOLITH_FORMS.length && MONOLITH_FORMS[value] >= 0) return MONOLITH_FORMS[value];
        return MONOLITH;
    }
    /** Once per session: publish the powered form so the client shows Manage powers / Offer relic. */
    public static void refresh(Player p) {
        if (p == null || !p.isNative950()) return;
        verify();
        Native950ArchaeologyUi.varbit(p, MONOLITH_VARBIT, MONOLITH_POWERED);
    }
    static boolean form(int id) {
        if (id == MONOLITH || id == MONOLITH_OPEN || id == MONOLITH_SMALL || id == MONOLITH_TUTORIAL || id == MONOLITH_MULTI) return true;
        for (int child : MONOLITH_FORMS) if (child == id) return true;
        return false;
    }
    public static boolean isMonolith(WorldObject o) {
        if (o == null) return false;
        if (o instanceof MonolithView || o.getId() == MONOLITH_MULTI) return true;
        return form(o.getId()) && "Mysterious monolith".equals(o.getDefinitions().name);
    }
    /**
     * Menu label for a click option. Tutorial child {@link #MONOLITH_TUTORIAL} is {@code [null, Interact, ...]};
     * left-click often arrives as option 1 against that leading null, so option 1 resolves to the first non-null label.
     */
    public static String optionLabel(WorldObject o, int option) {
        if (o == null || option < 1) return null;
        String[] opts = o.getDefinitions().options;
        if (opts == null || option > opts.length) return null;
        String op = opts[option - 1];
        if (op != null) return op;
        if (option != 1) return null;
        for (String s : opts) if (s != null) return s;
        return null;
    }
    /** True when this click is Manage powers, Offer relic, or Interact (including option-1 left-click on the tutorial child). */
    public static boolean accepts(WorldObject o, int option) {
        String op = optionLabel(o, option);
        return "Manage powers".equals(op) || "Offer relic".equals(op) || "Interact".equals(op);
    }
    private static final Object MONOLITH_VIEWS = new Object();
    static final class MonolithView extends WorldObject {
        private static final long serialVersionUID = 1L;
        final WorldObject base; final Player viewer;
        MonolithView(WorldObject base, int child, Player viewer) {
            super(child, base.getType(), base.getRotation(), base.getX(), base.getY(), base.getPlane());
            this.base = base; this.viewer = viewer;
        }
    }
    /** Client clicked a drawn child of {@link #MONOLITH_MULTI}; return that child so option strings resolve. */
    @SuppressWarnings("unchecked")
    public static WorldObject monolithView(Player p, WorldObject base, int child) {
        if (p == null || base == null || base.getId() != MONOLITH_MULTI || !form(child) || child == MONOLITH_MULTI) return null;
        verify();
        Map<WorldObject, MonolithView> views = (Map<WorldObject, MonolithView>) p.getTemporaryAttributtes().get(MONOLITH_VIEWS);
        if (views == null) { views = new IdentityHashMap<>(); p.getTemporaryAttributtes().put(MONOLITH_VIEWS, views); }
        MonolithView v = views.get(base);
        if (v == null || v.getId() != child) { v = new MonolithView(base, child, p); views.put(base, v); }
        return v;
    }
    static boolean monolithCurrent(WorldObject o) {
        if (!(o instanceof MonolithView)) return false;
        MonolithView v = (MonolithView) o;
        if (v.base == null || v.viewer == null || !v.base.matches(v) || v.base.getType() != v.getType() || v.base.getRotation() != v.getRotation()) return false;
        Region r = World.getRegion(v.base.getRegionId());
        return r.getObjectWithType(v.base.getPlane(), v.base.getXInRegion(), v.base.getYInRegion(), v.base.getType()) == v.base
                && form(v.getId());
    }
    public static void object(Player p, WorldObject o, String option, Native950ProductionMenu menu) {
        if ("Offer relic".equals(option)) { offer(p); return; }
        // Tutorial form "Interact" offers the Cup at stage 80; otherwise opens Manage powers.
        if ("Interact".equals(option) && Native950ArchaeologyTutorial.active(p) && Native950ArchaeologyTutorial.offer(p)) return;
        if (!Native950ArchaeologyRelicsUi.open(p)) manage(p, menu); // BIG8P2: retail Relic Powers window 691
    }

    /**
     * BIG8 PASS 2: harness {@code index} into loadout {@code loadout} (any loadout: "Harnessing a new relic power in an
     * inactive loadout still costs the full price"). {@code slot} 0-2 overrides that slot ("overriding an existing relic
     * power with a new one does not" need a confirmation); -1 takes the first empty slot.
     */
    public static boolean harnessInto(Player p, int index, int loadout, int slot) {
        if(index==0&&Native950ArchaeologyTutorial.active(p))return Native950ArchaeologyTutorial.harness(p,loadout,slot);
        if (index < 0 || index >= POWERS.size() || !unlocked(p, index) || loadout < 0 || loadout >= loadouts(p) || slot > 2) return false;
        Native950ArchaeologyState.Relics r = Native950ArchaeologyState.relics(p);
        int[] l = r.loadouts[loadout];
        for (int v : l) if (v == index) return false;
        if (slot < 0) for (int i = 0; i < 3; i++) if (l[i] < 0) { slot = i; break; }
        if (slot < 0) { p.sendMessage("All three relic slots are harnessed; select a slot to replace or unharness one first."); return false; }
        Power power = POWERS.get(index);
        int energy = energyUsed(l) - (l[slot] >= 0 ? POWERS.get(l[slot]).energy : 0) + power.energy;
        if (energy > energyLimit(p)) { p.sendMessage("The monolith does not have enough energy: " + energy + "/" + energyLimit(p) + "."); return false; }
        Item[] pay = {new Item(Native950ArchaeologyCollections.CHRONOTES, power.chronotes())};
        if (!Native950Skilling.exchange(p, pay, new Item[0])) { p.sendMessage("You need " + power.chronotes() + " chronotes in your backpack or currency pouch."); return false; }
        l[slot] = index; Native950ArchaeologyState.storeRelics(p, r);
        p.sendMessage("You harness " + power.name + (loadout == r.active ? "." : " into loadout " + (loadout + 1) + "."));
        Native950ArchaeologyRelicsUi.sync(p);
        return true;
    }
    public static boolean unharnessFrom(Player p, int index, int loadout) {
        if (loadout < 0 || loadout > 3) return false;
        Native950ArchaeologyState.Relics r = Native950ArchaeologyState.relics(p);
        int[] l = r.loadouts[loadout]; boolean changed = false;
        for (int i = 0; i < 3; i++) if (l[i] == index) { l[i] = -1; changed = true; }
        if (changed) { Native950ArchaeologyState.storeRelics(p, r); p.sendMessage("You unharness " + POWERS.get(index).name + "."); Native950ArchaeologyRelicsUi.sync(p); }
        return changed;
    }

    /** Offer every carried relic whose power is locked. */
    public static int offer(Player p) {
        if(Native950ArchaeologyTutorial.active(p))return Native950ArchaeologyTutorial.offer(p)?1:0;
        Native950ArchaeologyState.Relics r = Native950ArchaeologyState.relics(p);
        int n = 0;
        for (Power power : POWERS) {
            if ((r.unlocked & (1L << power.index)) != 0 || !p.getInventory().containsItem(power.relic, 1)) continue;
            if (!Native950Skilling.exchange(p, new Item[]{new Item(power.relic, 1)}, new Item[0])) continue;
            r.unlocked |= 1L << power.index; n++;
            p.sendMessage("<col=00ff00>You offer the " + Native950Production.name(power.relic) + " to the monolith and unlock " + power.name + ".</col>");
        }
        if (n == 0) p.sendMessage("You have no relics the monolith does not already know.");
        else { Native950ArchaeologyState.storeRelics(p, r); Native950ArchaeologyRelicsUi.sync(p); Native950ArchaeologyUi.refresh(p, Native950ArchaeologyRelicsUi.FACE); }
        return n;
    }
    static void manage(Player p, Native950ProductionMenu menu) {
        Native950ArchaeologyState.Relics r = Native950ArchaeologyState.relics(p);
        int[] now = r.loadouts[r.active];
        p.sendMessage("Loadout " + (r.active + 1) + ": " + describe(now) + " - monolith energy " + energyUsed(now) + "/" + energyLimit(p) + ".");
        List<Native950ProductionMenu.Choice> choices = new ArrayList<>();
        for (int v : now) if (v >= 0) { final int idx = v; choices.add(new Native950ProductionMenu.Choice("Unharness " + POWERS.get(v).name, () -> unharness(p, idx))); }
        for (Power power : POWERS) {
            if (!unlocked(p, power.index) || active(p, power.index)) continue;
            choices.add(new Native950ProductionMenu.Choice("Harness " + power.name + " (" + power.energy + " energy, " + power.chronotes() + " chronotes)", () -> harness(p, power.index)));
        }
        for (int i = 0; i < loadouts(p); i++) if (i != r.active) {
            final int target = i;
            choices.add(new Native950ProductionMenu.Choice("Activate loadout " + (i + 1) + ": " + describe(r.loadouts[i]) + " (" + switchCost(p, i) + " chronotes)", () -> activate(p, target)));
        }
        if (choices.isEmpty()) { p.sendMessage("Offer relics at the monolith to unlock relic powers."); return; }
        if (menu != null) menu.openChoices("Relic powers", choices);
    }
    static String describe(int[] loadout) {
        StringBuilder b = new StringBuilder();
        for (int v : loadout) { if (b.length() > 0) b.append(", "); b.append(v < 0 ? "empty" : POWERS.get(v).name); }
        return b.toString();
    }
    public static boolean harness(Player p, int index) {
        if(index==0&&Native950ArchaeologyTutorial.active(p))return Native950ArchaeologyTutorial.harness(p,0,-1);
        if (index < 0 || index >= POWERS.size() || !unlocked(p, index)) return false;
        Native950ArchaeologyState.Relics r = Native950ArchaeologyState.relics(p);
        int[] l = r.loadouts[r.active];
        for (int v : l) if (v == index) return false;
        int slot = -1; for (int i = 0; i < 3; i++) if (l[i] < 0) { slot = i; break; }
        if (slot < 0) { p.sendMessage("All three relic slots are harnessed; unharness one first."); return false; }
        Power power = POWERS.get(index);
        if (energyUsed(l) + power.energy > energyLimit(p)) { p.sendMessage("The monolith does not have enough energy: " + (energyUsed(l) + power.energy) + "/" + energyLimit(p) + "."); return false; }
        Item[] pay = {new Item(Native950ArchaeologyCollections.CHRONOTES, power.chronotes())};
        if (!Native950Skilling.exchange(p, pay, new Item[0])) { p.sendMessage("You need " + power.chronotes() + " chronotes in your backpack or currency pouch."); return false; }
        l[slot] = index; Native950ArchaeologyState.storeRelics(p, r); Native950ArchaeologyRelicsUi.sync(p);
        p.sendMessage("You harness " + power.name + ".");
        return true;
    }
    public static boolean unharness(Player p, int index) {
        Native950ArchaeologyState.Relics r = Native950ArchaeologyState.relics(p);
        int[] l = r.loadouts[r.active]; boolean changed = false;
        for (int i = 0; i < 3; i++) if (l[i] == index) { l[i] = -1; changed = true; }
        if (changed) { Native950ArchaeologyState.storeRelics(p, r); Native950ArchaeologyRelicsUi.sync(p); p.sendMessage("You unharness " + POWERS.get(index).name + "."); }
        return changed;
    }
    public static int switchCost(Player p, int target) {
        Native950ArchaeologyState.Relics r = Native950ArchaeologyState.relics(p);
        int cost = 0;
        for (int v : r.loadouts[target]) {
            if (v < 0) continue;
            boolean kept = false; for (int w : r.loadouts[r.active]) kept |= w == v;
            if (!kept) cost += POWERS.get(v).chronotes() * 80 / 100;
        }
        return cost;
    }
    public static boolean activate(Player p, int target) {
        if (target < 0 || target >= loadouts(p)) return false;
        Native950ArchaeologyState.Relics r = Native950ArchaeologyState.relics(p);
        if (target == r.active) return false;
        if (energyUsed(r.loadouts[target]) > energyLimit(p)) { p.sendMessage("That loadout needs more monolith energy than you have."); return false; }
        int cost = switchCost(p, target);
        if (cost > 0 && !Native950Skilling.exchange(p, new Item[]{new Item(Native950ArchaeologyCollections.CHRONOTES, cost)}, new Item[0])) {
            p.sendMessage("You need " + cost + " chronotes in your backpack or currency pouch."); return false;
        }
        r.active = target; Native950ArchaeologyState.storeRelics(p, r); Native950ArchaeologyRelicsUi.sync(p);
        p.sendMessage("Loadout " + (target + 1) + " is now active.");
        return true;
    }
    static final int[] SUPPORT = {Skills.AGILITY, Skills.DUNGEONEERING, Skills.SLAYER, Skills.THIEVING};
    static final int[] GATHERING = {Skills.ARCHAEOLOGY, Skills.DIVINATION, Skills.FARMING, Skills.FISHING, Skills.HUNTER, Skills.MINING, Skills.WOODCUTTING};
    static final int[] ARTISAN = {Skills.CRAFTING, Skills.CONSTRUCTION, Skills.COOKING, Skills.FIREMAKING, Skills.FLETCHING, Skills.HERBLORE, Skills.RUNECRAFTING, Skills.SMITHING};
    static final int[] COMBAT = {Skills.ATTACK, Skills.HITPOINTS, Skills.DEFENCE, Skills.MAGIC, Skills.PRAYER, Skills.RANGE, Skills.STRENGTH, Skills.SUMMONING, Skills.NECROMANCY};
    private static boolean in(int[] list, int skill) { for (int s : list) if (s == skill) return true; return false; }
    /** Inspire Love / Effort / Genius / Awe: 2% more XP in support / gathering / artisan / combat skills. Called from Skills (native path). */
    public static double xpMultiplier(Player p, int skill) {
        if (p == null || !p.isNative950() || Native950FeatureState.stored(p).get(Native950ArchaeologyState.TAG_RELICS) == null) return 1.0;
        int relic = in(SUPPORT, skill) ? INSPIRE_LOVE : in(GATHERING, skill) ? INSPIRE_EFFORT : in(ARTISAN, skill) ? INSPIRE_GENIUS : in(COMBAT, skill) ? INSPIRE_AWE : -1;
        return relic >= 0 && active(p, relic) ? 1.02 : 1.0;
    }
    /** Endurance: running no longer drains run energy. Called from Player.drainRunEnergy. */
    public static boolean endurance(Player p) { return p != null && p.isNative950() && Native950FeatureState.stored(p).get(Native950ArchaeologyState.TAG_RELICS) != null && active(p, ENDURANCE); }
    /** Pouch Protector: runecrafting pouches never degrade. Called from Native950RunecraftingPouches. */
    public static boolean pouchProtector(Player p) { return p != null && Native950FeatureState.stored(p).get(Native950ArchaeologyState.TAG_RELICS) != null && active(p, POUCH_PROTECTOR); }
}
