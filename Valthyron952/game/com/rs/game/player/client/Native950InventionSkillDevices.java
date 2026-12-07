package com.rs.game.player.client;

import com.rs.game.item.Item;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.game.player.actions.invention.InventionData;
import com.rs.utils.data.parsers.items.pojos.ItemDisassembleData;
import java.util.Collections;
import java.util.Random;
import java.util.concurrent.ThreadLocalRandom;

/**
 * BIG8P2 invention: the manufactured augmented skilling tools (RS3 wiki "Pyro-matic", "Hammer-tron", "Binding rod",
 * "Crystal binding rod", "Pickpocketing bag", "Mushroomy pickpocketing bag", "Fishing rod-o-matic") and the tool perks
 * that act through them (wiki "Pyromaniac", "Tinker", "Rapid", "Breakdown", "Careless", "Wild Runes", "Polishing",
 * "Oblivious", "Prosper").
 *
 * <p>A device is manufactured as "(new)" (cache param 5527 names its charged form). Wielding it turns it into the
 * charged, untradeable device carrying an empty Invention record whose original is the "(new)" item, exactly as an
 * augmentor records the base item: from then on the pass-1 machinery (charge pack power and drain, item level, two
 * tool gizmo slots, siphons, dissolvers, disassembly) treats it like any augmented tool. "Convert" turns an unused one
 * (no gizmos, no item experience) back into "(new)". The augmented crystal tinderbox / hammer (augmentor route) count
 * as a pyro-matic / hammer-tron.
 *
 * <p>Item experience: Firemaking 6.5%, Smithing 7.8% (smelting and smithing), Thieving 3.2% (pickpocketing only) of the
 * base experience (wiki Equipment level); Runecrafting 6.5% (wiki Crystal binding rod). Charge: the pass-1 six-second
 * interval per action for firemaking/smithing/thieving; a binding rod pays 10.5 s per craft, the crystal rod and the
 * mushroomy bag twice their plain versions (wiki "twice the charge drain").
 */
public final class Native950InventionSkillDevices {
    /** new, charged, uncharged, skill. */
    static final int[][] DEVICES = {
            {37546, 36953, 36954, Skills.FISHING}, {50152, 50153, 50154, Skills.FISHING},
            {39648, 39649, 39650, Skills.FIREMAKING}, {50155, 50156, 50157, Skills.FIREMAKING},
            {39652, 39653, 39654, Skills.SMITHING}, {50158, 50159, 50160, Skills.SMITHING},
            {58895, 58896, 58897, Skills.RUNECRAFTING}, {58898, 58899, 58900, Skills.RUNECRAFTING},
            {58901, 58902, 58903, Skills.THIEVING}, {58904, 58905, 58906, Skills.THIEVING}};
    /** Augmentor-route tools that play the same role: augmented crystal tinderbox (FM), augmented crystal hammer (Smithing). */
    static final int AUG_CRYSTAL_TINDERBOX = 39657, AUG_CRYSTAL_HAMMER = 39655;
    static final int CRYSTAL_BINDING_ROD = 58899, MUSHROOMY_BAG = 58905;
    static Random random = null;

    private Native950InventionSkillDevices() {}

    static double unit() { return random != null ? random.nextDouble() : ThreadLocalRandom.current().nextDouble(); }

    static int[] row(int id) { for (int[] r : DEVICES) if (r[0] == id || r[1] == id || r[2] == id) return r; return null; }

    /** Any form of a manufactured skilling device. */
    public static boolean device(int id) { return row(id) != null; }
    /** The charged/uncharged form of a device (the item that carries the Invention record). */
    public static boolean deviceTool(int id) { int[] r = row(id); return r != null && r[0] != id; }
    /** The "(new)" item a charged/uncharged device records as its original, else 0. */
    public static int newIdOf(int id) { int[] r = row(id); return r == null || r[0] == id ? 0 : r[0]; }
    static int chargedOf(int id) { int[] r = row(id); return r == null ? -1 : r[1]; }

    // ------------------------------------------------------------------ wield conversion / Convert

    /** Once per tick (charge-pack tick): a "(new)" or uncharged device held in the main hand becomes the charged device. */
    public static void tick(Player p) {
        if (p == null || !p.isNative950() || p.getEquipment() == null) return;
        Native950InventionBankStander.tick(p);
        Item held = p.getEquipment().getItem(3);
        if (held == null) return;
        int[] r = row(held.getId());
        if (r == null || held.getId() == r[1]) return;
        Item charged;
        if (held.getId() == r[0]) {
            if (!Native950ItemState.supported(held) || !Native950ItemState.capture(held).isEmpty()) return;
            charged = new Item(r[1], 1);
            InventionData data = new InventionData(0);
            data.setOriginalItemId(r[0]);
            charged.setInventionData(data);
            charged = Native950ItemState.copy(charged);
        } else {
            // A legacy uncharged form keeps its record; this server tracks power on the charge pack, not the item id.
            if (held.getInventionData() == null) return;
            charged = Native950ItemState.copy(held);
            charged.setId(r[1]);
        }
        p.getEquipment().getItems().set(3, charged);
        p.getEquipment().refresh(3);
        p.getAppearence().generateAppearenceData();
    }

    public static boolean handlesConvert(int id, String option) { return deviceTool(id) && "Convert".equalsIgnoreCase(option); }

    /** Wiki: "can be converted back into new ones provided that they don't contain gizmos installed and have gained no item experience". */
    public static boolean convert(Player p, int slot, int id) {
        if (p == null || slot < 0 || slot >= 28) return false;
        Item item = p.getInventory().getItem(slot);
        if (item == null || item.getId() != id || !deviceTool(id)) return false;
        InventionData data = item.getInventionData();
        if (data != null && (data.getXp() > 0 || data.getGizmosCount() > 0)) {
            p.sendMessage("Only a device with no gizmos and no item experience can be converted back.");
            return false;
        }
        final Item held = item;
        if (!Native950InventionItems.exchange(p, new int[]{slot}, new int[]{id}, new int[]{1}, new Item[]{new Item(row(id)[0], 1)},
                () -> p.getInventory().getItem(slot) == held)) return false;
        p.sendMessage("You convert the " + Native950Production.name(id).toLowerCase(java.util.Locale.ROOT) + " back into a new one.");
        return true;
    }

    // ------------------------------------------------------------------ the tool in use

    /** The powered device (or augmented crystal tinderbox/hammer) wielded for this skill, else null. */
    public static Item tool(Player p, int skill) {
        if (p == null || !p.isNative950() || p.getEquipment() == null) return null;
        Item held = p.getEquipment().getItem(3);
        if (held == null) return null;
        int[] r = row(held.getId());
        boolean role = r != null ? r[3] == skill
                : held.getId() == AUG_CRYSTAL_TINDERBOX && skill == Skills.FIREMAKING || held.getId() == AUG_CRYSTAL_HAMMER && skill == Skills.SMITHING;
        try {
            return role && Native950ChargePack.powered(p, held) ? held : null;
        } catch (RuntimeException unavailable) { return null; }
    }

    /** A wielded pyro-matic (any charge state) lights logs like a tinderbox (wiki: "an augmented version of a regular tinderbox"). */
    public static boolean tinderbox(Player p) {
        Item held = p == null || p.getEquipment() == null ? null : p.getEquipment().getItem(3);
        if (held == null) return false;
        int[] r = row(held.getId());
        return r != null && r[3] == Skills.FIREMAKING || held.getId() == AUG_CRYSTAL_TINDERBOX;
    }

    static boolean roll(Player p, Item tool, int perk, double perRank) {
        return tool != null && unit() < Native950InventionPerks.toolChance(p, tool, perk, perRank);
    }

    static void charge(Player p, Item tool) { if (tool != null) Native950ChargePack.spend(p, Collections.singletonList(tool)); }

    // ------------------------------------------------------------------ Firemaking (pyro-matic)

    /**
     * One Firemaking experience award of {@code baseXp} (lighting or a bonfire log). Tinker: 5% per rank to add 25% to
     * the base experience; item experience 6.5% of the base (half for protean logs, wiki Pyro-matic); Prosper.
     * Returns the base experience to award.
     */
    public static double firemaking(Player p, double baseXp, boolean protean) {
        Item tool = tool(p, Skills.FIREMAKING);
        if (tool == null || !(baseXp > 0)) return baseXp;
        charge(p, tool);
        double out = baseXp;
        if (roll(p, tool, Native950InventionPerks.TINKER, 0.05)) {
            out = baseXp * 1.25;
            p.sendFilteredMessage("Your tinker perk allows you to carry out higher quality work, awarding extra XP.");
        }
        Native950InventionExperience.skilling(p, tool, Skills.FIREMAKING, protean ? out / 2 : out);
        Native950InventionToolPerks.prosper(p, tool, Skills.FIREMAKING);
        return out;
    }

    /**
     * Pyromaniac: 0.1% per rank, when a log is added to a bonfire, to burn every log of that type in the backpack at
     * once (not protean logs). Removes them and returns how many extra logs burn (0 = no trigger).
     */
    public static int pyromaniac(Player p, int logId) {
        Item tool = tool(p, Skills.FIREMAKING);
        if (tool == null || Native950ProteanLogs.protean(logId) || !roll(p, tool, Native950InventionPerks.PYROMANIAC, 0.001)) return 0;
        int count = p.getInventory().getAmountOf(logId);
        if (count <= 0 || !Native950Skilling.exchange(p, new Item[]{new Item(logId, count)}, new Item[0])) return 0;
        p.sendFilteredMessage("Your pyromaniac perk allows you to burn all your logs at once!");
        p.sendFilteredMessage("You burned: " + count + " x " + Native950Production.name(logId) + "!");
        return count;
    }

    // ------------------------------------------------------------------ Smithing (hammer-tron)

    /**
     * One hammer strike's progress. Careless: +10% per rank base progress. Rapid (5% per rank) and Tinker (2% per rank):
     * double progress with the retail "masterful strike" message. The strike pays the tool's charge.
     */
    public static int strike(Player p, int progress) {
        Item tool = tool(p, Skills.SMITHING);
        if (tool == null || progress <= 0) return progress;
        charge(p, tool);
        int careless = Native950InventionPerks.toolRank(p, tool, Native950InventionPerks.CARELESS);
        int out = careless > 0 ? (int) Math.floor(progress * (1 + 0.1 * careless)) : progress;
        if (roll(p, tool, Native950InventionPerks.RAPID, 0.05) || roll(p, tool, Native950InventionPerks.TINKER, 0.02)) {
            out *= 2;
            p.sendFilteredMessage("You perform a masterful strike, doubling the progress of this hammer swing.");
        }
        return out;
    }

    /** Careless: heat lost per strike rises by 10% per rank. */
    public static int heatLoss(Player p, int loss) {
        Item tool = tool(p, Skills.SMITHING);
        int careless = tool == null ? 0 : Native950InventionPerks.toolRank(p, tool, Native950InventionPerks.CARELESS);
        return careless > 0 ? (int) Math.ceil(loss * (1 + 0.1 * careless)) : loss;
    }

    /**
     * A completed Smithing action (smelted bar or smithed item): 7.8% item experience, Prosper, and - not for smelted
     * bars - Breakdown (0.8% per rank: the product's disassembly materials, without disassembling it).
     */
    public static void smithed(Player p, Item[] produced, double baseXp) {
        Item tool = tool(p, Skills.SMITHING);
        if (tool == null || produced == null || produced.length == 0) return;
        Native950InventionExperience.skilling(p, tool, Skills.SMITHING, baseXp);
        Native950InventionToolPerks.prosper(p, tool, Skills.SMITHING);
        Item made = produced[0];
        String name = Native950Production.name(made.getId());
        if (name == null || name.endsWith(" bar") || !roll(p, tool, Native950InventionPerks.BREAKDOWN, 0.008)) return;
        ItemDisassembleData d = Native950Invention.disassembly(made.getId());
        if (d == null) return;
        int[] stock = Native950Invention.materials(p), add = Native950Invention.roll(d, new Random(), Native950InventionResearch.tier(p));
        Native950InventionDisassembly.rollSpecials(Native950Invention.baseItem(made.getId()), new Random(), add);
        Native950Invention.addCapped(stock, add);
        Native950Invention.restoreMaterials(p, stock);
        p.sendFilteredMessage("Your Breakdown perk gives you the materials of the " + name.toLowerCase(java.util.Locale.ROOT) + ".");
        Native950SmithingSkills15Core.breakdown(p); // SKILLS15 smithing: Orthen furnace core -> Furnace Core buff on Breakdown
    }

    // ------------------------------------------------------------------ Runecrafting (binding rod)

    /**
     * One altar craft of {@code produced} runes for {@code baseXp} base experience (not Ourania, not the Armadyl
     * route). Pays 10.5 s of charge (21 s crystal rod); 6.5% item experience; crystal rod +5% yield; Wild Runes (1% per
     * rank: an Ourania assortment of the same count replaces the runes); Polishing (3% per rank, the whole stack moves
     * up one tier); Prosper. Returns the runes the player actually receives.
     */
    public static Item[] runecraft(Player p, Item[] produced, double baseXp) {
        RunecraftPlan plan = planRunecraft(p, produced, baseXp);
        plan.completed(p); return plan.produced;
    }
    /** Planning is side-effect free: a full backpack must not drain a rod, award item XP or roll a clue. */
    static final class RunecraftPlan {
        final Item tool; final Item[] produced; final double baseXp; final boolean wild, polished;
        private boolean committed;
        RunecraftPlan(Item tool, Item[] produced, double baseXp, boolean wild, boolean polished) {
            this.tool = tool; this.produced = produced; this.baseXp = baseXp; this.wild = wild; this.polished = polished;
        }
        void completed(Player p) {
            if (committed || tool == null) return;
            committed = true;
            Native950ChargePack.spendSeconds(p, tool, tool.getId() == CRYSTAL_BINDING_ROD ? 21 : 10.5);
            Native950InventionExperience.skilling(p, tool, Skills.RUNECRAFTING, baseXp);
            Native950InventionToolPerks.prosper(p, tool, Skills.RUNECRAFTING);
            if (wild) p.sendFilteredMessage("Your Wild Runes perk channels the Ourania Altar, providing you a random assortment of runes!");
            if (polished) p.sendMessage("Your Polishing perk upgrades the crafted resource.");
        }
    }
    static RunecraftPlan planRunecraft(Player p, Item[] produced, double baseXp) {
        Item tool = tool(p, Skills.RUNECRAFTING);
        if (tool == null || produced == null || produced.length != 1 || produced[0] == null)
            return new RunecraftPlan(null, produced, baseXp, false, false);
        int rune = produced[0].getId(), count = produced[0].getAmount();
        if (tool.getId() == CRYSTAL_BINDING_ROD) count = (int) Math.floor(count * 1.05);
        if (roll(p, tool, Native950InventionPerks.WILD_RUNES, 0.01))
            return new RunecraftPlan(tool, Native950RunecraftingOurania.roll(count), baseXp, true, false);
        int polished = Native950InventionToolPerks.polishRunes(p, tool, rune, false);
        return new RunecraftPlan(tool, new Item[]{new Item(polished, count)}, baseXp, false, polished != rune);
    }

    // ------------------------------------------------------------------ Thieving (pickpocketing bag)

    /** Oblivious: the fresh-target boost lasts five more pickpockets (wiki, 16 Feb 2026 change). */
    public static int oblivious(Player p) {
        Item tool = tool(p, Skills.THIEVING);
        return tool != null && Native950InventionPerks.toolRank(p, tool, Native950InventionPerks.OBLIVIOUS) > 0 ? 5 : 0;
    }

    /** The Oblivious message, the pickpocket on which the ordinary boost would have run out. */
    public static void obliviousKept(Player p, int tries, int boostAttempts) {
        if (oblivious(p) > 0 && tries == boostAttempts)
            p.sendFilteredMessage("Your Oblivious perk keeps your target from becoming suspicious, but not for much longer!");
    }

    /**
     * A successful pickpocket of {@code baseXp}: charge (mushroomy bag twice), 3.2% item experience, Prosper. Returns the
     * ticks until the next automatic attempt: the mushroomy bag has a 5% chance to save one (wiki).
     */
    public static int pickpocketed(Player p, double baseXp, int nextDelay) {
        Item tool = tool(p, Skills.THIEVING);
        if (tool == null) return nextDelay;
        charge(p, tool);
        if (tool.getId() == MUSHROOMY_BAG) Native950ChargePack.spendSeconds(p, tool, 6);
        Native950InventionExperience.skilling(p, tool, Skills.THIEVING, baseXp);
        Native950InventionToolPerks.prosper(p, tool, Skills.THIEVING);
        return tool.getId() == MUSHROOMY_BAG && nextDelay > 1 && unit() < 0.05 ? nextDelay - 1 : nextDelay;
    }
}
