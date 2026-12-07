package com.rs.game.player.client;

import com.rs.cache.loaders.NPCDefinitions;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

/**
 * Where unchecked farm animals come from ([[Player-owned farm#Animals]]), from the RS3 wiki's drop data (the Bucket
 * dropsline rows for every "(unchecked)" item, harvested 27 Sep 2026 into notes/pof/pof-drops-wiki.json):
 * <ul>
 * <li>Combat: rabbits 1/30 (common brown), spiders (giant 1/1,296-1/1,480 by version - 1/1,480 used; fever and jungle
 *     1/750, corpse 1/1,470; "very rare" deadly red, poison and giant crypt spiders at 1/2,000, an assumption), yaks
 *     1/3,000 (Fremennik yak), chromatic dragons 1/2,000 (their own egg), King Black Dragon 1/2,000 and Queen Black Dragon
 *     1/200 (black dragon egg). The bunny's Rellekkan cream rabbit (1/100) is already in the harvested drop tables.</li>
 * <li>Hunter: chinchompas and skillchompas 1/1,500 per catch (their own breed); white rabbits 1/50 (Piscatorian); jadinkos
 *     1/500 (their own breed).</li>
 * <li>Anachronia: feral, venomous and ripper dinosaurs 1/750; Orikalka, Rathis and Pthentraken 1/399 (bagrada, corbicula and
 *     pavosaurus rex).</li>
 * <li>Farming: 1/50 per bittercap or morchella harvest (Gloomshroom zygomite).</li>
 * <li>The trapper Adam Antite's table: the wiki's exact weights out of 1,011,001 (the royal dragon egg is 1).</li>
 * </ul>
 */
public final class Native950PofDrops {
    private Native950PofDrops() { }

    static Random random = new Random();

    private static final Map<String, int[]> COMBAT = new HashMap<>(); // cache name -> {item, denominator, second item, denominator}
    static {
        COMBAT.put("Rabbit", new int[]{43589, 30});
        COMBAT.put("Squiggles", new int[]{43589, 30});
        COMBAT.put("White rabbit", new int[]{43591, 50});
        COMBAT.put("Giant spider", new int[]{43657, 1480});
        COMBAT.put("Fever spider", new int[]{43657, 750});
        COMBAT.put("Jungle spider", new int[]{43657, 750});
        COMBAT.put("Corpse spider", new int[]{43657, 1470});
        COMBAT.put("Deadly red spider", new int[]{43657, 2000});
        COMBAT.put("Poison spider", new int[]{43657, 2000});
        COMBAT.put("Giant crypt spider", new int[]{43657, 2000});
        COMBAT.put("Yak", new int[]{43705, 3000});
        COMBAT.put("Green dragon", new int[]{43712, 2000});
        COMBAT.put("Blue dragon", new int[]{43716, 2000});
        COMBAT.put("Red dragon", new int[]{43720, 2000});
        COMBAT.put("Black dragon", new int[]{43724, 2000});
        COMBAT.put("King Black Dragon", new int[]{43724, 2000});
        COMBAT.put("Queen Black Dragon", new int[]{43724, 200});
        // Anachronia ([[Anachronia Dinosaur Farm#Animals]] and the dropsline rows): varanusaurs 1/750, the Big Game Hunter
        // bosses Orikalka, Rathis and Pthentraken 1/399 (their rex).
        COMBAT.put("Feral dinosaur", new int[]{48475, 750});
        COMBAT.put("Feral Dinosaur", new int[]{48475, 750});
        COMBAT.put("Venomous dinosaur", new int[]{48479, 750});
        COMBAT.put("Ripper dinosaur", new int[]{48483, 750});
        COMBAT.put("Orikalka", new int[]{48493, 399});
        COMBAT.put("Rathis", new int[]{48499, 399});
        COMBAT.put("Pthentraken", new int[]{48505, 399});
    }

    /** True for the farm's own pen and buyer NPCs, which share names with wild animals but are never killed. */
    static boolean farmNpc(int id) { return id >= 25700 && id <= 25900; }

    /** Extra loot for a native kill: a POF animal at the wiki rate for that creature. */
    public static List<Item> roll(NPC npc, Player owner) {
        if (npc == null || owner == null || farmNpc(npc.getId())) return Collections.emptyList();
        String name;
        try { name = NPCDefinitions.getNPCDefinitions(npc.getId()).name; } catch (RuntimeException none) { return Collections.emptyList(); }
        int[] row = COMBAT.get(name);
        if (row == null) return Collections.emptyList();
        // Apprentice Farmer: "Increased chance to get unchecked animals" (amount unpublished: +10%, Native950PofGuild).
        int denominator = Math.max(1, (int) Math.round(row[1] / Native950PofGuild.uncheckedFactor(Native950PofGuild.rank(owner))));
        if (Native950LeagueRelics.animalWrangler(owner)) denominator = Math.max(1, denominator / 20);
        if (random.nextInt(denominator) != 0) return Collections.emptyList();
        return Collections.singletonList(new Item(row[0], 1));
    }

    /** Araxyte spider egg (unchecked) from Araxxi ([[Araxxi]] drops: "Very Rare", "Only after completing the player-owned farm
     *  tutorial"; [[Player-owned farm]]: "if at least tier-1 spider perk is active at the farm"). The rate is unpublished:
     *  1/2,000 here (the same "very rare" figure pass 1 uses for spider eggs). Rolled by the Araxxi reward table. */
    public static final int ARAXYTE_EGG = 43675, ARAXYTE_EGG_DENOMINATOR = 2000;
    public static boolean araxyteEgg(Player p) {
        if (p == null) return false;
        Native950PofState s = Native950PofState.of(p);
        return s.tutorial >= Native950PofTutorial.DONE && Native950PofPerks.tier(s, Native950PofPerks.Perk.NOPE) >= 1;
    }
    /** Appends {@link #roll} to a loot list (the shared drop path's one-line hook). */
    public static List<Item> append(NPC npc, Player owner, List<Item> loot) {
        List<Item> extra = roll(npc, owner);
        if (extra.isEmpty()) return loot;
        List<Item> out = new ArrayList<>(loot); out.addAll(extra);
        return Collections.unmodifiableList(out);
    }
    static int combatDenominator(String name) { int[] row = COMBAT.get(name); return row == null ? 0 : row[1]; }

    /** Hunter: 1/1,500 per chinchompa catch gives that breed's unchecked animal (protean traps excluded by the caller). */
    public static Item hunterCatch(Player owner, String creature) {
        int previous = rarity;
        if (owner != null && Native950LeagueRelics.animalWrangler(owner)) rarity = 20;
        try { return hunterCatch(creature); }
        finally { rarity = previous; }
    }
    private static int rarity = 1;
    private static int oneIn(int denominator) { return Math.max(1, denominator / Math.max(1, rarity)); }
    public static Item hunterCatch(String creature) {
        int id;
        switch (creature) {
            case "Chinchompa": case "Grey chinchompa": id = 43598; break;
            case "Carnivorous chinchompa": case "Red chinchompa": id = 43600; break;
            case "Cobalt skillchompa": id = 43602; break;
            case "Viridian skillchompa": id = 43604; break;
            case "Azure skillchompa": id = 43606; break;
            case "Crimson skillchompa": id = 43608; break;
            case "Crystal skillchompa": id = 43610; break;
            case "Volatile chinchompa": id = 60671; break;
            case "White rabbit": return random.nextInt(oneIn(50)) == 0 ? new Item(43591, 1) : null;
            // Jadinkos: 1/500 per catch of each breed (protean traps excluded by the caller).
            case "Common jadinko": return jadinko(48453);
            case "Igneous jadinko": return jadinko(48455);
            case "Cannibal jadinko": return jadinko(48457);
            case "Aquatic jadinko": return jadinko(48459);
            case "Amphibious jadinko": return jadinko(48461);
            case "Carrion jadinko": return jadinko(48463);
            case "Draconic jadinko": return jadinko(48465);
            case "Shadow jadinko": return jadinko(48467);
            case "Diseased jadinko": return jadinko(48469);
            case "Camouflaged jadinko": return jadinko(48471);
            default: return null;
        }
        return random.nextInt(oneIn(1500)) == 0 ? new Item(id, 1) : null;
    }

    private static Item jadinko(int id) { return random.nextInt(oneIn(500)) == 0 ? new Item(id, 1) : null; }

    /** Farming: 1/50 per mushroom harvested from a planted bittercap or morchella patch (patch bombs/cape: amount/50). */
    public static int zygomites(int harvested) {
        int n = 0;
        for (int i = 0; i < harvested; i++) if (random.nextInt(50) == 0) n++;
        return n;
    }
    public static final int GLOOMSHROOM_UNCHECKED = 43678;

    // ------------------------------------------------------------------ Adam Antite, the trapper ([[Farmhand#Trapper]])

    static final int[][] TRAPPER = {
            {43684, 5000}, {43606, 10000}, {43578, 26000}, {43724, 2000}, {43621, 18000}, {43639, 18000}, {43716, 2600}, {43702, 59000},
            {43600, 10000}, {43696, 13500}, {43602, 10000}, {43589, 105000}, {43574, 31000}, {43669, 10000}, {43608, 10000}, {43610, 5000},
            {43687, 5000}, {43625, 8000}, {43643, 8000}, {43666, 10000}, {43705, 7500}, {43672, 10000}, {43678, 5000}, {43712, 3200},
            {43598, 20000}, {43663, 10000}, {43690, 18500}, {43660, 10000}, {43580, 26000}, {43591, 100000}, {43720, 2200}, {43593, 100000},
            {43586, 109000}, {43728, 1}, {43657, 10000}, {43708, 7500}, {43627, 8000}, {43645, 8000}, {43693, 13500}, {43629, 8000},
            {43647, 8000}, {43699, 13500}, {43576, 26000}, {43604, 10000}, {60671, 10000}, {43619, 40000}, {43637, 40000}, {43623, 8000},
            {43641, 8000}, {43681, 5000}};
    static final int TRAPPER_TOTAL = 1_011_001;
    public static int trapper(Random r) {
        int roll = r.nextInt(TRAPPER_TOTAL);
        for (int[] row : TRAPPER) { roll -= row[1]; if (roll < 0) return row[0]; }
        return TRAPPER[TRAPPER.length - 1][0];
    }
}
