package com.rs.game.player.client;

import com.rs.cache.loaders.ItemDefinitions;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Equipment;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.IntUnaryOperator;

/**
 * SKILLS11P2 necromancy: the Necromancy Cape of Accomplishment, its sellers and its perks.
 * <ul>
 *   <li><b>Sellers</b> ([[The Spirit of Accomplishment]], NPC 30310; [[The Spirit of Mastery]], NPC 30312; fetched
 *       29 Sep 2026): both stand on the City of Um dock ({{NPC map}} 1078,1723 plane 1 and 1077,1715 plane 1 - both tiles
 *       are clear on the 950 collision map, tools/necromancy/NecromancyP2Probe.java). "For players with level 99 in
 *       Necromancy, the Spirit of Accomplishment sells the Necromancy cape for 99,000 coins or 92,000 coins when equipped
 *       with a ring of charos (a)"; "The spirit appears when the player reaches level 99 Necromancy" (the trivia: boosts
 *       no longer make it appear) - so it is drawn per viewer from the base level. The Spirit of Mastery "sells the
 *       Necromancy master cape for 120,000 coins" to players with level 120 and "normally appears when the player
 *       reaches level 120". The cache agrees: both NPCs sit behind player varbits (30309 -> 30310 on varbit 53606,
 *       30311 -> 30312 on varbit 53607) and the master cape's wear requirement is 120 Necromancy.
 *       [[Necromancy cape]]: the ring of charos (a) "or its imbued version" gives the discount; the cape comes with the
 *       [[Necromancy hood]] and is trimmed when the player has another level 99 skill.</li>
 *   <li><b>Cape perk</b> ({{Skill cape perks|Necromancy}}): "provides the effect of an alteration glyph during rituals.
 *       The glyph can be changed at will, but boosts cannot be used to select a glyph above the player's base level.
 *       The glyph cannot be changed during a ritual." [[Rituals#Beneficial ritual items]]: "can attune to an alteration
 *       glyph to provide the effects for free (no additional benefit for Necromancy master cape)". The cache gives every
 *       wearable Necromancy cape (normal, trimmed, hooded, master) the "Alteration glyph" option (param 529 worn,
 *       backpack option 3/4).</li>
 *   <li><b>Master cape perk</b> ({{Skill cape perks|Necromancy master}}): "gives a 10% chance not to drain runes when
 *       using Lesser or Greater Bone Shield."</li>
 * </ul>
 */
public final class Native950NecromancyCape {
    private Native950NecromancyCape() { }

    public static final int SPIRIT_OF_ACCOMPLISHMENT = 30310, SPIRIT_OF_MASTERY = 30312;
    public static final int CAPE = 55203, CAPE_T = 55204, HOODED = 55205, HOODED_T = 55206, HOOD = 55207, MASTER_CAPE = 55208;
    /** Every Necromancy cape the cache gives the "Alteration glyph" option (retro looks are not separate items). */
    static final int[] GLYPH_CAPES = {CAPE, CAPE_T, HOODED, HOODED_T, MASTER_CAPE};
    public static final int PRICE = 99000, CHAROS_PRICE = 92000, MASTER_PRICE = 120000, COINS = 995;
    public static final int RING_OF_CHAROS_A = 6465, RING_OF_CHAROS_A_I = 15016;
    public static final int BONE_SHIELD_SAVE_PERCENT = 10;
    /** The twelve alteration glyph records (Multiply I .. Attraction III), necromancy-glyphs-950.tsv. */
    static final int FIRST_ALTERATION = 55650, LAST_ALTERATION = 55661;
    public static final String GLYPH_OPTION = "Alteration glyph";
    public static final String MID_RITUAL = "You cannot change your cape's alteration glyph during a ritual.";
    /** Test seam for the master cape's 10% roll: returns 0..n-1. */
    static IntUnaryOperator rolls = com.rs.utils.Utils::random;

    static boolean isAlterationRecord(int record) { return record >= FIRST_ALTERATION && record <= LAST_ALTERATION; }
    static boolean glyphCape(int id) { for (int c : GLYPH_CAPES) if (c == id) return true; return false; }

    /** The base (unboosted) Necromancy level. */
    static int baseLevel(Player p) { return p.getSkills().getLevelForXp(Skills.NECROMANCY); }

    /** The cache's own wear requirement of the master cape (120 Necromancy, judged from experience). */
    static boolean qualifiesMaster(Player p) {
        ItemDefinitions d = Native950CacheItems.definition(MASTER_CAPE);
        return d != null && Native950EquipmentActions.missingRequirementsFromXp(Native950EquipmentTypes.requirements(d), p.getSkills()::getXp) == null;
    }

    // ------------------------------------------------------------------ the spirits

    /** Per-viewer drawing: the spirits appear at 99 / 120 base Necromancy. */
    static boolean visible(Player viewer, NPC n) {
        if (viewer == null || n == null) return true;
        if (n.getId() == SPIRIT_OF_ACCOMPLISHMENT) return baseLevel(viewer) >= 99;
        if (n.getId() == SPIRIT_OF_MASTERY) return qualifiesMaster(viewer);
        return true;
    }

    static boolean spirit(NPC n) { return n != null && (n.getId() == SPIRIT_OF_ACCOMPLISHMENT || n.getId() == SPIRIT_OF_MASTERY); }

    static boolean handlesNpc(NPC n, int option) {
        return spirit(n) && "Trade".equalsIgnoreCase(n.getNative950MenuOption(option));
    }

    static boolean wearingCharos(Player p) {
        Item ring = p.getEquipment().getItem(Equipment.SLOT_RING);
        return ring != null && (ring.getId() == RING_OF_CHAROS_A || ring.getId() == RING_OF_CHAROS_A_I);
    }
    /** 99,000 coins, or 92,000 while a ring of charos (a) or (a)(i) is worn ([[Necromancy cape]]). */
    public static int capePrice(Player p) { return wearingCharos(p) ? CHAROS_PRICE : PRICE; }

    static String coins(int amount) { return String.format(java.util.Locale.ROOT, "%,d", amount); }

    /** Trade: the stock the spirit shows (its store holds the cape and hood; the master spirit the master cape). */
    static List<Native950ProductionMenu.Choice> choices(Player p, NPC n) {
        List<Native950ProductionMenu.Choice> list = new ArrayList<Native950ProductionMenu.Choice>();
        if (n.getId() == SPIRIT_OF_ACCOMPLISHMENT) {
            final int cape = Native950SummoningCape.ninetyNines(p) > 1 ? CAPE_T : CAPE;
            list.add(new Native950ProductionMenu.Choice("Buy " + Native950Production.name(cape) + " and hood (" + coins(capePrice(p)) + " coins)",
                    new Runnable() { public void run() { buyCape(p); } }));
        } else if (n.getId() == SPIRIT_OF_MASTERY) {
            list.add(new Native950ProductionMenu.Choice("Buy Necromancy master cape (" + coins(MASTER_PRICE) + " coins)",
                    new Runnable() { public void run() { buyMaster(p); } }));
        }
        return list;
    }

    static boolean trade(Player p, NPC n) {
        if (!handlesNpc(n, 1) && !spirit(n)) return false;
        if (!visible(p, n)) return false;
        Native950ProductionMenu menu = p.getInterfaceManager().getNative950ProductionMenu();
        if (menu == null) return false;
        menu.openChoices(n.getId() == SPIRIT_OF_MASTERY ? "The Spirit of Mastery" : "The Spirit of Accomplishment", choices(p, n));
        return true;
    }

    public static boolean buyCape(Player p) {
        if (baseLevel(p) < 99) { p.sendMessage("You need level 99 Necromancy to buy the Necromancy cape."); return false; }
        int cape = Native950SummoningCape.ninetyNines(p) > 1 ? CAPE_T : CAPE;
        int price = capePrice(p);
        if (p.getInventory().getAmountOf(COINS) < price) { p.sendMessage("You need " + coins(price) + " coins to buy the Necromancy cape."); return false; }
        if (!Native950Skilling.exchange(p, new Item[] {new Item(COINS, price)}, new Item[] {new Item(cape, 1), new Item(HOOD, 1)})) {
            p.sendMessage("You need two free backpack spaces for the cape and hood."); return false;
        }
        p.sendMessage("You buy the " + Native950Production.name(cape) + " and hood for " + coins(price) + " coins.");
        return true;
    }

    public static boolean buyMaster(Player p) {
        if (!qualifiesMaster(p)) { p.sendMessage("You need level 120 Necromancy to buy the Necromancy master cape."); return false; }
        if (p.getInventory().getAmountOf(COINS) < MASTER_PRICE) { p.sendMessage("You need 120,000 coins to buy the Necromancy master cape."); return false; }
        if (!Native950Skilling.exchange(p, new Item[] {new Item(COINS, MASTER_PRICE)}, new Item[] {new Item(MASTER_CAPE, 1)})) {
            p.sendMessage("You need a free backpack space for the cape."); return false;
        }
        p.sendMessage("You buy the Necromancy master cape for 120,000 coins.");
        return true;
    }

    // ------------------------------------------------------------------ cape perk: the attuned alteration glyph

    /** The alteration glyph component with this record id, or null. */
    static Native950NecromancyAssets.Component alterationGlyph(int record) {
        if (!isAlterationRecord(record)) return null;
        for (Native950NecromancyAssets.Component c : Native950NecromancyAssets.components())
            if (!c.light && c.record == record && c.effect != null) return c;
        return null;
    }
    static List<Native950NecromancyAssets.Component> alterationGlyphs() {
        List<Native950NecromancyAssets.Component> out = new ArrayList<Native950NecromancyAssets.Component>();
        for (Native950NecromancyAssets.Component c : Native950NecromancyAssets.components())
            if (!c.light && c.effect != null && isAlterationRecord(c.record)) out.add(c);
        return out;
    }

    /** A worn Necromancy cape (any glyph cape) - the cape itself requires 99 (120 for the master cape) to wear. */
    public static boolean wearsGlyphCape(Player p) {
        Item cape = p == null || p.getEquipment() == null ? null : p.getEquipment().getItem(Equipment.SLOT_CAPE);
        return cape != null && glyphCape(cape.getId()) && baseLevel(p) >= 99;
    }

    /** The glyph the worn cape provides now, or null (no cape, nothing attuned, or above the base level). */
    public static Native950NecromancyAssets.Component attuned(Player p) {
        if (!wearsGlyphCape(p)) return null;
        Native950NecromancyAssets.Component c = alterationGlyph(Native950NecromancyStorage.capeGlyph(p));
        return c == null || c.level > baseLevel(p) ? null : c;
    }

    /** The attuned glyph's contribution to one alteration effect key ("output", "duration", "disturbance", "attraction"). */
    public static double effect(Player p, String key) {
        Native950NecromancyAssets.Component c = attuned(p);
        if (c == null || c.effect == null) return 0.0D;
        double total = 0.0D;
        for (String part : c.effect.split(",")) {
            part = part.trim();
            if (part.startsWith(key)) total += Math.abs(Integer.parseInt(part.substring(key.length()).replace("+", "")));
        }
        return total;
    }

    /** Attunes the cape; null on success, else the refusal. Base level only; never during a ritual. */
    public static String attune(Player p, int record) {
        if (Native950Rituals.channelling(p)) return MID_RITUAL;
        Native950NecromancyAssets.Component c = alterationGlyph(record);
        if (c == null) return "That is not an alteration glyph.";
        if (c.level > baseLevel(p)) return "You need level " + c.level + " Necromancy to attune your cape to " + c.name + ".";
        Native950NecromancyStorage.setCapeGlyph(p, record);
        p.sendMessage("Your Necromancy cape is now attuned to " + c.name + ".");
        return null;
    }

    public static boolean handlesItem(int id, String option) { return glyphCape(id) && GLYPH_OPTION.equalsIgnoreCase(option); }
    /** Worn options this skill routes: the cape's "Alteration glyph" and the Underworld Grimoire teleports. */
    public static boolean handlesWorn(int id, String option) {
        return handlesItem(id, option) || Native950NecromancyGrimoire.handlesWorn(id, option)
                || (id == Native950NecromancyRitualExtras.MODIFIED_MASK && "Spawn moth".equalsIgnoreCase(option));
    }
    public static void worn(Player p, int id, String option) {
        if (id == Native950NecromancyRitualExtras.MODIFIED_MASK) { Native950NecromancyRitualExtras.use(p, id); return; }
        if (handlesItem(id, option)) chooseGlyph(p);
        else if (Native950NecromancyGrimoire.handlesWorn(id, option)) Native950NecromancyGrimoire.worn(p, id, option);
    }

    /** Backpack or worn "Alteration glyph": the glyphs the base level allows. */
    public static boolean chooseGlyph(final Player p) {
        if (p == null) return false;
        if (Native950Rituals.channelling(p)) { p.sendMessage(MID_RITUAL); return true; }
        Native950ProductionMenu menu = p.getInterfaceManager().getNative950ProductionMenu();
        if (menu == null) return false;
        List<Native950ProductionMenu.Choice> list = new ArrayList<Native950ProductionMenu.Choice>();
        int base = baseLevel(p);
        for (final Native950NecromancyAssets.Component c : alterationGlyphs()) {
            if (c.level > base) continue;
            list.add(new Native950ProductionMenu.Choice(c.name + " (level " + c.level + ")", new Runnable() {
                public void run() { String refusal = attune(p, c.record); if (refusal != null) p.sendMessage(refusal); }
            }));
        }
        if (list.isEmpty()) { p.sendMessage("You do not have the Necromancy level to attune any alteration glyph."); return true; }
        Native950NecromancyAssets.Component now = alterationGlyph(Native950NecromancyStorage.capeGlyph(p));
        menu.openChoices("Alteration glyph" + (now == null ? "" : " (now " + now.name + ")"), list);
        return true;
    }

    // ------------------------------------------------------------------ master cape perk

    /** Lesser/Greater Bone Shield rune drain: true when the worn master cape saves this cast's runes (10%). */
    public static boolean saveBoneShieldRunes(Player p) {
        Item cape = p == null || p.getEquipment() == null ? null : p.getEquipment().getItem(Equipment.SLOT_CAPE);
        if (cape == null || cape.getId() != MASTER_CAPE) return false;
        if (rolls.applyAsInt(100) >= BONE_SHIELD_SAVE_PERCENT) return false;
        p.sendMessage("Your Necromancy master cape saves you the runes.");
        return true;
    }

    /** For the tests: the cache confirms every cape id is a Necromancy cape with the expected wear level and option. */
    static boolean verified(int id) {
        ItemDefinitions d = Native950CacheItems.definition(id);
        Map<Integer, Integer> req = d == null ? null : Native950EquipmentTypes.requirements(d);
        return d != null && d.getCSOpcode(277, -1) == Skills.NECROMANCY && d.equipSlot == Equipment.SLOT_CAPE && req != null
                && Integer.valueOf(id == MASTER_CAPE ? 120 : 99).equals(req.get(Skills.NECROMANCY))
                && GLYPH_OPTION.equals(d.getStringOpcode(529));
    }
}
