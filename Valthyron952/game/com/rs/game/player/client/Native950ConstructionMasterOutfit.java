package com.rs.game.player.client;

import com.rs.cache.loaders.ItemDefinitions;
import com.rs.game.WorldTile;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import java.util.ArrayList;
import java.util.List;

/**
 * SKILLS11P2 construction: the master constructor's outfit set effects (RS3 wiki "Master constructor's outfit", "Set
 * effects", fetched 29 Sep 2026). The hat's worn options (cache item 51017: Teleport, Quick teleport, Configure, Boost,
 * Make planks) work while the full set is worn:
 * <ul>
 *   <li>"An option to convert logs into planks (coin cost still applies; can be activated through the hat)" - the sawmill
 *       operator's fee per plank ({@link Native950PlankSeller}).</li>
 *   <li>"A temporary +3 boost to Construction level (no cooldown to activate)".</li>
 *   <li>"Unlimited teleports to ... Construction contract (leads to the location of the current contract), House portals
 *       (Rimmington, Taverley, Pollnivneach, Rellekka, Brimhaven, Yanille, Menaphos, Prifddinas, Otot), Estate agents (Varrock,
 *       Seers' Village, Falador, Ardougne, Prifddinas)" at the wiki's teleport map coordinates. The House destination uses the canonical private/shared house entry. The Rimmington estate agent
 *       still lacks an exact outfit arrival coordinate on the Wiki page.</li>
 *   <li>"Chance to instantly fill the progress bar when building furniture for Construction Contracts ... 'Your
 *       constructor's outfit allows you to quickly finish the repairs.'" - APPROX (wiki silent on the chance): 5% per repair.</li>
 * </ul>
 * The quick-teleport destination is stored in the bounded native feature envelope by Native950ConstructionOutfitTravel.
 */
public final class Native950ConstructionMasterOutfit {
    private Native950ConstructionMasterOutfit() { }

    public static final int HAT = 51017;
    static final Object[][] PORTALS = {
        { "Rimmington house portal", 2954, 3225 }, { "Taverley house portal", 2882, 3451 }, { "Pollnivneach house portal", 3339, 3004 },
        { "Rellekka house portal", 2668, 3631 }, { "Brimhaven house portal", 2757, 3177 }, { "Yanille house portal", 2546, 3095 },
        { "Menaphos house portal", 3124, 2634 }, { "Prifddinas house portal", 2166, 3336, 1 },
        // Append rather than reorder: saved quick destinations1..8 keep their original meaning.
        { "Otot house portal", 4196, 920, 0 },
    };
    static final Object[][] AGENTS = {
        { "Varrock estate agent", 3241, 3475 }, { "Seers' Village estate agent", 2738, 3503 }, { "Falador estate agent", 2983, 3369 },
        { "Ardougne estate agent", 2638, 3294 }, { "Prifddinas estate agent", 2166, 3337, 1 },
    };
    /** APPROX (wiki silent): chance per contract repair that the progress bar fills at once. */
    static final int INSTANT_PERCENT = 5;
    static final String INSTANT_MESSAGE = "Your constructor's outfit allows you to quickly finish the repairs.";
    static java.util.function.IntUnaryOperator rolls = com.rs.utils.Utils::random;
    private static final Object QUICK = new Object();

    public static boolean handlesWorn(int itemId, String option) {
        return itemId == HAT && option != null && (option.equals("Teleport") || option.equals("Quick teleport") || option.equals("Configure")
                || option.equals("Boost") || option.equals("Make planks"));
    }

    /** One routed worn option of the hat. */
    public static boolean worn(Player p, int itemId, String option) {
        if (p == null || !handlesWorn(itemId, option)) return false;
        if (!Native950ConstructionContracts.masterOutfit(p)) { p.sendMessage("You need to wear the full master constructor's outfit to do that."); return false; }
        switch (option) {
            case "Boost": return boost(p);
            case "Make planks": return makePlanks(p);
            case "Configure": return chooser(p, true);
            case "Quick teleport": return Native950ConstructionOutfitTravel.quick(p);
            default: return chooser(p, false);
        }
    }

    /** "+3 boost to Construction level", never lowering a higher boost. */
    static boolean boost(Player p) {
        int real = p.getSkills().getLevelForXp(Skills.CONSTRUCTION), now = p.getSkills().getLevel(Skills.CONSTRUCTION);
        if (now < real + 3) p.getSkills().set(Skills.CONSTRUCTION, real + 3);
        p.sendMessage("Your outfit boosts your Construction level.");
        return true;
    }

    /** Logs into planks at the operator's fee, every affordable log of each type carried. */
    static boolean makePlanks(Player p) {
        if (!Native950ConstructionOutfitTravel.outfit(p)) return false;
        final com.rs.game.item.Item[] worn = new com.rs.game.item.Item[5];
        for (int i = 0; i < worn.length; i++) worn[i] = p.getEquipment().getItem(Native950ConstructionOutfitTravel.SLOTS[i]);
        java.util.function.BooleanSupplier current = () -> {
            if (!Native950ConstructionOutfitTravel.outfit(p)) return false;
            for (int i = 0; i < worn.length; i++) if (worn[i] != p.getEquipment().getItem(Native950ConstructionOutfitTravel.SLOTS[i])) return false;
            return true;
        };
        boolean any = false;
        for (int[] c : Native950PlankSeller.conversions()) {
            if (!current.getAsBoolean()) break;
            if (p.getInventory().items.getNumberOf(c[0]) > 0) any |= Native950PlankSeller.convert(p, c, current);
        }
        if (!any) p.sendMessage("You need logs and coins to make planks.");
        return any;
    }

    /** Destination index: 0 = current contract, 1.. = portals, 100.. = estate agents. */
    static WorldTile tile(Player p, int dest) {
        if(!Native950ConstructionOutfitTravel.valid(dest)||dest==Native950ConstructionOutfitTravel.HOUSE)return null;
        if (dest == 0) {
            Native950ConstructionContracts.State s = Native950ConstructionContracts.state(p);
            if (s.contractee() == null) return null;
            int[] spots = s.spots(), done = s.done();
            for (int i = 0; i < spots.length; i++) if (done[i] == 0) { Native950ConstructionContracts.Spot sp = Native950ConstructionContracts.spot(spots[i]); return new WorldTile(sp.x, sp.y, sp.plane); }
            return null;
        }
        Object[] row = dest >= 100 ? (dest - 100 < AGENTS.length ? AGENTS[dest - 100] : null) : (dest - 1 < PORTALS.length ? PORTALS[dest - 1] : null);
        if(row!=null&&row.length>3)Native950QuestPinFile.verify("/native950/construction-outfit-arrivals-950.properties");
        return row == null ? null : new WorldTile((Integer) row[1], (Integer) row[2], row.length>3?(Integer)row[3]:0);
    }
    static String name(int dest) { return dest == Native950ConstructionOutfitTravel.HOUSE ? "House" : dest == 0 ? "your contract" : dest >= 100 ? (String) AGENTS[dest - 100][0] : (String) PORTALS[dest - 1][0]; }

    static boolean go(Player p, int dest) { return Native950ConstructionOutfitTravel.travel(p,dest); }

    static boolean chooser(Player p, boolean configure) { return Native950ConstructionOutfitTravel.chooser(p,configure); }

    /** Contract repairs: the full set's chance to fill the progress bar at once (checked when the repair starts). */
    static boolean instantFinish(Player p) {
        if (!Native950ConstructionContracts.masterOutfit(p) || rolls.applyAsInt(100) >= INSTANT_PERCENT) return false;
        p.sendMessage(INSTANT_MESSAGE);
        return true;
    }

    static String itemName(int id) { ItemDefinitions d = ItemDefinitions.getItemDefinitions(id); return d == null ? "" : d.getName(); }
}
