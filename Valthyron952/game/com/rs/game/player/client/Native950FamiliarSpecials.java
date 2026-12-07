package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.ItemDefinitions;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import java.util.*;

/**
 * Special moves. Every scroll stores its own point cost in item parameter 396 and its experience in the usual
 * production parameter 2697; the maximum of 60 points and the 15-per-30-seconds recharge come from the wiki
 * ([[Special moves]]) and live in Native950Familiars' per-player state. Moves that need a system this port does
 * not have refuse without consuming the scroll rather than silently doing nothing.
 */
public final class Native950FamiliarSpecials {
    /** Scroll item -> every pouch whose familiar may fire it, taken from the obelisk scroll records. */
    private static Object store;
    private static Map<Integer,Set<Integer>> owners;
    private static Map<Integer,Double> experience;

    private Native950FamiliarSpecials() { }

    private static synchronized void build() {
        if (store == Cache.STORE && owners != null) return;
        Map<Integer,Set<Integer>> nextOwners = new LinkedHashMap<Integer,Set<Integer>>();
        Map<Integer,Double> nextXp = new LinkedHashMap<Integer,Double>();
        for (Native950Production.Recipe r : Native950Summoning.recipes()) {
            if (r.produced()[0].getAmount() <= 1) continue;
            Item[] in = r.consumed();
            if (in.length != 1) continue;
            int scroll = r.produced()[0].getId();
            // The cache lists several records producing one scroll (one per pouch of a family, e.g. Call to Arms
            // from all four void pouches); every one of them may fire it.
            Set<Integer> family = nextOwners.get(scroll);
            if (family == null) { family = new LinkedHashSet<Integer>(); nextOwners.put(scroll, family); nextXp.put(scroll, r.xp); }
            family.add(in[0].getId());
        }
        owners = Collections.unmodifiableMap(nextOwners);
        experience = Collections.unmodifiableMap(nextXp);
        store = Cache.STORE;
    }

    public static boolean isScroll(int id) { build(); return owners.containsKey(id); }
    public static int size() { build(); return owners.size(); }
    public static Collection<Integer> scrolls() { build(); return owners.keySet(); }

    /**
     * SKILLS11 summoning: the two scrolls whose wiki page disagrees with the cache. [[Muspah scroll (Siphon Self)]]:
     * "costs 6 special move points" (param 396 = 20); the reborn phoenix's "Rise from the ashes scroll" 34834 has no
     * param 396 and redirects to [[Phoenix scroll (Rise From the Ashes)]]: "costs 12". The wiki wins.
     */
    static final Map<Integer,Integer> WIKI_COST = Collections.unmodifiableMap(new HashMap<Integer,Integer>() {{ put(31332, 6); put(34834, 12); }});

    /** Point cost is the scroll's own parameter 396; the wiki's table is the same number. */
    public static int cost(int scrollId) {
        if (!isScroll(scrollId)) return -1;
        if (WIKI_COST.containsKey(scrollId)) return WIKI_COST.get(scrollId);
        ItemDefinitions d = ItemDefinitions.getItemDefinitions(scrollId);
        int cost = d == null ? -1 : d.getCSOpcode(396, -1);
        return cost < 1 || cost > Native950Familiars.MAX_SPECIAL ? -1 : cost;
    }

    public static double experience(int scrollId) { build(); Double xp = experience.get(scrollId); return xp == null ? 0 : xp; }

    /** True when this scroll belongs to a familiar the player could have summoned from that exact pouch. */
    public static boolean matches(int scrollId, int pouchId) { build(); Set<Integer> family = owners.get(scrollId); return family != null && family.contains(pouchId); }

    /**
     * Fires one scroll at the active familiar. Returns the message to show; the scroll and the points are only
     * spent when the move actually resolves.
     */
    public static String use(Player p, NPC npc, int slot, int scrollId) { return use(p, npc, slot, scrollId, -1); }

    /** SKILLS11 summoning: true when a backpack pair is a scroll used on (or with) an item its move can target. */
    public static boolean handlesItemPair(int first, int second) {
        return MOVES.get(first) instanceof Native950FamiliarSpecialMoves.Targeted || MOVES.get(second) instanceof Native950FamiliarSpecialMoves.Targeted;
    }
    /** SKILLS11 summoning: a targeted scroll (Winter Storage, Swallow Whole, Ophidian Incubation) used on one backpack item. */
    public static String useOnItem(Player p, int firstSlot, int firstId, int secondSlot, int secondId) {
        boolean scrollFirst = MOVES.get(firstId) instanceof Native950FamiliarSpecialMoves.Targeted;
        int scrollSlot = scrollFirst ? firstSlot : secondSlot, scrollId = scrollFirst ? firstId : secondId, target = scrollFirst ? secondSlot : firstSlot;
        return use(p, Native950Familiars.activeNpc(p), scrollSlot, scrollId, target);
    }

    static String use(Player p, NPC npc, int slot, int scrollId, int targetSlot) {
        if (!isScroll(scrollId)) return "That is not a Summoning scroll.";
        Native950Familiars.Profile f = Native950Familiars.active(p);
        if (f == null || !Native950Familiars.controls(p, npc)) return "You need your familiar with you to use that scroll.";
        if (!matches(scrollId, f.pouchId)) return "That scroll belongs to a different familiar.";
        int cost = cost(scrollId);
        if (cost < 0) return "That scroll has no special move in this cache.";
        if (Native950Familiars.specialPoints(p) < Native950SummoningPerks.specialCost(p, cost))
            return "You need " + cost + " special move points; you have " + Native950Familiars.specialPoints(p) + ".";
        if(Native950FamiliarCombat.offensive(scrollId))return Native950FamiliarCombat.special(p,npc,slot,scrollId);
        Move move = MOVES.get(scrollId);
        if (move == null) return "That familiar's special move has not been ported yet; your scroll is untouched.";
        Item held = slot < 0 || slot >= 28 ? null : p.getInventory().getItem(slot);
        boolean stored = slot == Native950FamiliarScrollStore.STORED; // SKILLS11P2 summoning: cast from the familiar's stored scrolls
        if (stored ? Native950FamiliarScrollStore.scroll(p) != scrollId || Native950FamiliarScrollStore.stored(p) < 1
                : held == null || held.getId() != scrollId || !Native950Familiars.ordinary(held)) return "That scroll has changed.";
        Native950FamiliarSpecialMoves.Targeted aimed = move instanceof Native950FamiliarSpecialMoves.Targeted ? (Native950FamiliarSpecialMoves.Targeted) move : null;
        if (aimed != null && targetSlot == slot) return "Use the scroll on another backpack item.";
        Item targetItem = aimed != null && targetSlot >= 0 && targetSlot < 28 ? p.getInventory().getItem(targetSlot) : null;
        String refusal = aimed != null && targetSlot >= 0 ? aimed.refusal(p, targetSlot) : move.refusal(p);
        if (refusal != null) return refusal;
        if (stored ? !Native950FamiliarScrollStore.spendStored(p, scrollId) : !Native950Skilling.exchangeSlot(p, slot, scrollId, 1, new Item[0])) return "That scroll could not be used.";
        Native950Familiars.spendSpecial(p, Native950SummoningPerks.specialCost(p, cost));
        double xp = experience(scrollId);
        if (xp > 0) p.getSkills().addXp(Skills.SUMMONING, xp);
        if (aimed != null && targetSlot >= 0) {
            // The scroll's slot may have emptied; the target keeps its own slot unless the exchange compacted it.
            int at = p.getInventory().getItem(targetSlot) == targetItem ? targetSlot : -1;
            for (int i = 0; at < 0 && i < 28; i++) if (p.getInventory().getItem(i) == targetItem) at = i;
            return at < 0 ? aimed.apply(p) : aimed.apply(p, at, targetItem);
        }
        return move.apply(p);
    }

    interface Move { String refusal(Player p); String apply(Player p); }

    /**
     * SKILLS11P2 summoning: a scroll used on a world object (Multichop, Regrowth, Generate Compost). The same exact
     * consumption rules as {@link #use}: nothing is spent unless the move works on that object.
     */
    static String useOnObject(Player p, int slot, int scrollId, com.rs.game.WorldObject o) {
        if (!isScroll(scrollId)) return "That is not a Summoning scroll.";
        Native950Familiars.Profile f = Native950Familiars.active(p);
        NPC npc = Native950Familiars.activeNpc(p);
        if (f == null || !Native950Familiars.controls(p, npc)) return "You need your familiar with you to use that scroll.";
        if (!matches(scrollId, f.pouchId)) return "That scroll belongs to a different familiar.";
        int cost = cost(scrollId);
        if (cost < 0) return "That scroll has no special move in this cache.";
        if (Native950Familiars.specialPoints(p) < Native950SummoningPerks.specialCost(p, cost))
            return "You need " + cost + " special move points; you have " + Native950Familiars.specialPoints(p) + ".";
        Item held = slot < 0 || slot >= 28 ? null : p.getInventory().getItem(slot);
        if (held == null || held.getId() != scrollId || !Native950Familiars.ordinary(held)) return "That scroll has changed.";
        String refusal = Native950FamiliarScrollTargets.refusal(p, o, scrollId);
        if (refusal != null) return refusal;
        if (!Native950Skilling.exchangeSlot(p, slot, scrollId, 1, new Item[0])) return "That scroll could not be used.";
        Native950Familiars.spendSpecial(p, Native950SummoningPerks.specialCost(p, cost));
        double xp = experience(scrollId);
        if (xp > 0) p.getSkills().addXp(Skills.SUMMONING, xp);
        return Native950FamiliarScrollTargets.apply(p, o, scrollId, Native950FamiliarSpecialMoves.rolls.applyAsInt(10000) / 10000.0);
    }

    /** "Heals the player by 10% of their maximum life points." ([[Healing Aura]]) */
    private static final class Heal implements Move {
        private final int percent; private final String text;
        Heal(int percent, String text) { this.percent = percent; this.text = text; }
        public String refusal(Player p) { return p.getHitpoints() >= p.getMaxHitpoints() ? "You are already at full life points." : null; }
        public String apply(Player p) { p.heal(Math.max(1, p.getMaxHitpoints() * percent / 100)); return text; }
    }

    /** "Restores the player's run energy by half their Agility level rounded up, and boosts Agility by 2." */
    private static final class TirelessRun implements Move {
        public String refusal(Player p) { return p.getRunEnergy() >= 100 ? "Your run energy is already full." : null; }
        public String apply(Player p) {
            int agility = p.getSkills().getLevelForXp(Skills.AGILITY);
            p.setRunEnergy(Math.min(100, p.getRunEnergy() + (agility + 1) / 2));
            boost(p, Skills.AGILITY, 2);
            return "Your spirit terrorbird restores your run energy.";
        }
    }

    /** Temporary level boosts, applied the same way the engine's own boosts are. One move may boost two skills. */
    private static final class Boost implements Move {
        private final int[] skills, levels; private final String text;
        Boost(int skill, int levels, String text) { this(new int[] { skill }, new int[] { levels }, text); }
        Boost(int[] skills, int[] levels, String text) { this.skills = skills; this.levels = levels; this.text = text; }
        public String refusal(Player p) {
            for (int skill : skills)
                if (p.getSkills().getLevel(skill) > p.getSkills().getLevelForXp(skill)) return "You are already boosted.";
            return null;
        }
        public String apply(Player p) { for (int i = 0; i < skills.length; i++) boost(p, skills[i], levels[i]); return text; }
    }

    /** "creates up to 8 red spider eggs on the ground next to the player" ([[Spirit Spider scroll (Egg Spawn)]]) */
    private static final class EggSpawn implements Move {
        /**
         * The wiki documents only the maximum; this port always spawns it. SKILLS11P2 summoning (pass-1 fix): [[Spirit Spider
         * scroll (Egg Spawn)]] (29 Sep 2026): "creates up to 8 red spider eggs on the ground next to the player" - was 5.
         */
        static final int EGGS = 223, COUNT = 8, GROUND_SECONDS = 300;
        public String refusal(Player p) {
            return Native950CraftingAssets.pin("item", EGGS, Native950SummoningAssets.ITEM_INDEX, Native950SummoningAssets.ITEM_SHIFT)
                    ? null : "Your familiar cannot find anything here.";
        }
        public String apply(Player p) {
            com.rs.game.WorldTile tile = Native950Familiars.findSpace(p, 1);
            if (tile == null) tile = new com.rs.game.WorldTile(p.getX(), p.getY(), p.getPlane());
            for (int i = 0; i < COUNT; i++) com.rs.game.World.addGroundItem(new Item(EGGS, 1), tile, p, true, GROUND_SECONDS);
            return "Your spirit spider scatters " + COUNT + " red spiders' eggs beside you.";
        }
    }

    /** "Sends all essence (pure and rune) in the player's and the titan's inventory to the bank." */
    private static final class EssenceShipment implements Move {
        public String refusal(Player p) {
            if (p.getBank() == null) return "You have nowhere to send the essence.";
            return Native950FamiliarStorage.essenceCount(p) == 0 ? "You have no essence for your titan to send." : null;
        }
        public String apply(Player p) {
            int moved = Native950FamiliarStorage.bankEssence(p);
            return moved == 0 ? "Your bank has no room for the essence."
                    : "Your abyssal titan sends " + moved + " essence to your bank.";
        }
    }

    private static void boost(Player p, int skill, int levels) {
        int base = p.getSkills().getLevelForXp(skill);
        p.getSkills().set(skill, Math.min(base + levels, p.getSkills().getLevel(skill) + levels));
    }

    /**
     * Only the moves whose retail effect maps onto mechanics this port already owns. Every level and percentage
     * below is the [[Special moves]] table's own figure; every other scroll refuses without being consumed.
     */
    private static final Map<Integer,Move> MOVES = moves();
    /** SKILLS11 summoning: for the wiki audit test. */
    static boolean hasMove(int scrollId) { return MOVES.containsKey(scrollId); }
    private static Map<Integer,Move> moves() {
        Map<Integer,Move> m = new LinkedHashMap<Integer,Move>();
        m.put(12441, new TirelessRun());                                                         // Spirit Terrorbird - Tireless Run
        m.put(12434, new Heal(10, "Your unicorn's healing aura restores you."));                 // Unicorn Stallion - Healing Aura
        m.put(12439, new Boost(Skills.DEFENCE, 8, "Your war tortoise shields you."));            // War Tortoise - Testudo
        m.put(12437, new Boost(Skills.MAGIC, 7, "Your wolpertinger sharpens your magic."));      // Wolpertinger - Magic Focus
        m.put(12533, new Boost(Skills.DEFENCE, 4, "Your granite crab hardens your shell."));     // Granite Crab - Stony Shell
        m.put(12826, new Boost(Skills.STRENGTH, 9, "Your obsidian golem lends you its strength."));// Obsidian Golem - Volcanic Strength
        m.put(12427, new Boost(new int[] { Skills.AGILITY, Skills.THIEVING }, new int[] { 4, 4 },
                "Your abyssal lurker steadies your hands and your step."));                      // Abyssal Lurker - Abyssal Stealth
        m.put(12428, new EggSpawn());                                                            // Spirit Spider - Egg Spawn
        m.put(12827, new EssenceShipment());                                                     // Abyssal Titan - Essence Shipment
        m.put(Native950CraftingWikiPass.IMMENSE_HEAT_SCROLL, new Native950CraftingWikiPass.ImmenseHeat()); // Pyrelord - Immense Heat (Crafting wiki pass)
        Native950FamiliarSpecialMoves.register(m); // SKILLS11 summoning: 16 more non-combat moves
        Native950FamiliarScrollTargets.register(m); // SKILLS11P2 summoning: Multichop, Regrowth, Generate Compost, Dig for Soil, Venom Shot
        m.put(Native950Hellhound.SCROLL,new Native950Hellhound.SoulFood());
        return Collections.unmodifiableMap(m);
    }
}
