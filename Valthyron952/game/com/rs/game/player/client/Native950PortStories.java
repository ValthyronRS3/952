package com.rs.game.player.client;

import com.rs.game.player.Player;
import com.rs.game.player.client.Native950PortData.Voyage;
import com.rs.game.player.client.Native950PortState.Ship;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Special voyages offered by visiting adventurers (RS3 wiki "Player-owned port/Special voyages", "Player-owned port"
 * sections Special voyages / Clue voyages / Hidden voyages, fetched 27 Sep 2026). The voyage rows are the cache's:
 *
 * <ul>
 *   <li>Story voyages (type 6): six per adventurer - "Meet the ..." (the Arc), then one each for the Skull, Hook,
 *       Scythe, Bowl and Pincers - in descending id order; the last pays trade goods. Completing "Meet the ..."
 *       is how an adventurer is met (port score +50; icons need it). Story voyages add no distance (wiki).</li>
 *   <li>Final story missions (type 6, two adventurers): three per pair (Whaler/Assassin, Biologist/Convict,
 *       Trapper/Chef, Exile/Memory), offered once both storylines are complete and both are in port.</li>
 *   <li>Clue voyages (type 10): three per adventurer (Whaler, Trapper, Chef, Exile, Memory, Tengu) in id order;
 *       a clue is found only if the voyage succeeds and was sent to the right island. Hidden voyages (type 11)
 *       open after all three clues.</li>
 *   <li>Resource, trade good, experience and scroll voyages (types 1, 8, 4, 5) of the highest unlocked region, and
 *       joint voyages when both adventurers are in port.</li>
 * </ul>
 * Visitors: up to two a day from the adventurers whose skill is 90+, weighted by the icons built for them (wiki:
 * icons "increase the chance that a specific adventurer will appear"). Totems add their wiki percentages to the chance
 * of scroll (telescope), experience (parrot) and clue (map table) voyages being among the offers.
 *
 * <p>APPROXIMATIONS: the unpublished offer odds (story always, others 35% + totem bonus, at most three per
 * adventurer). Pass 2: a clue's island is one of its region's islands ({@link Native950PortVisitors#ISLANDS}), fixed per
 * player; the player directs the adventurer with "Clue focus" in the bar, else each voyage goes to a random island not
 * yet searched (the wiki's "with enough voyages, the correct location is guaranteed"); map tables give hints.
 */
public final class Native950PortStories {
    private Native950PortStories() { }

    static final int[][] FINAL_PAIRS = {{1, 4}, {2, 5}, {7, 8}, {10, 11}};
    static final int CLUE_ISLANDS = 5;

    static List<Voyage> story(int adventurer) {
        List<Voyage> out = new ArrayList<>();
        for (Voyage v : Native950PortData.voyages().values())
            if (v.type == Native950PortData.T_STORY && v.adventurers[0] == adventurer && v.adventurers[1] == 0) out.add(v);
        out.sort(Comparator.comparingInt((Voyage v) -> v.id).reversed());
        return out;
    }
    static List<Voyage> finals(int pair) {
        int a = FINAL_PAIRS[pair][0], b = FINAL_PAIRS[pair][1];
        List<Voyage> out = new ArrayList<>();
        for (Voyage v : Native950PortData.voyages().values())
            if (v.type == Native950PortData.T_STORY && v.involves(a) && v.involves(b) && v.adventurers[1] != 0) out.add(v);
        out.sort(Comparator.comparingInt((Voyage v) -> v.id).reversed());
        return out;
    }
    static List<Voyage> ofType(int type, int adventurer) {
        List<Voyage> out = new ArrayList<>();
        for (Voyage v : Native950PortData.voyages().values()) if (v.type == type && v.adventurers[0] == adventurer && v.adventurers[1] == 0) out.add(v);
        out.sort(Comparator.comparingInt(v -> v.id));
        return out;
    }
    static boolean storyComplete(Native950PortState s, int adventurer) { return s.story[adventurer] >= story(adventurer).size() && s.story[adventurer] > 0; }

    /** Picks today's visitors and their special voyages. */
    static void roll(Player p, Native950PortState s) {
        Set<Integer> atSea = new HashSet<>();
        for (Ship sh : s.ships) { Voyage v = Native950PortData.voyage(sh.voyage); if (v != null) for (int a : v.adventurers) if (a > 0) atSea.add(a); }
        List<Integer> pool = new ArrayList<>();
        for (int a = 1; a <= 12; a++) {
            if (p == null || p.getSkills().getLevelForXp(Native950PortData.ADVENTURER_SKILL[a]) < 90 || atSea.contains(a)) continue;
            int weight = 1;
            for (int i = Native950PortState.B_ICON1; i <= Native950PortState.B_ICON3; i++) if (s.buildings[i] == a) weight += 2;
            for (int w = 0; w < weight; w++) pool.add(a);
        }
        Collections.shuffle(pool, Native950Port.random);
        s.visitors[0] = pool.isEmpty() ? 0 : pool.get(0);
        s.visitors[1] = 0;
        for (int a : pool) if (a != s.visitors[0]) { s.visitors[1] = a; break; }
        java.util.Arrays.fill(s.special, 0);
        List<Voyage> offers = new ArrayList<>();
        int region = Native950Port.unlockedRegion(s), focus = Native950Port.focusRegion(s);
        for (int a : s.visitors) if (a != 0) offers.addAll(offersFor(s, a, region, focus));
        if (s.visitors[0] != 0 && s.visitors[1] != 0) offers.addAll(joint(s, s.visitors[0], s.visitors[1], region));
        int n = 0;
        for (Voyage v : offers) if (n < Native950PortState.SPECIAL) s.special[n++] = v.id;
    }

    static List<Voyage> offersFor(Native950PortState s, int a, int region, int focus) {
        List<Voyage> out = new ArrayList<>();
        List<Voyage> story = story(a);
        boolean met = (s.metAdventurers & 1 << a) != 0;
        int next = s.story[a];
        if (!met) { if (!story.isEmpty()) out.add(story.get(0)); return out; } // "Meet the ..." first
        if (next < story.size() && story.get(next).region() <= region) out.add(story.get(next));
        List<Voyage> clues = ofType(Native950PortData.T_CLUE, a);
        int clue = s.clues[a];
        if (clue < clues.size() && clues.get(clue).region() <= region && roll(35 + Native950Port.totemPercent(s, Native950Port.TOTEM_MAP))) {
            Native950PortVisitors.clueAnswer(s, a); // pass 2: one of the clue region's islands
            out.add(clues.get(clue));
        }
        if (!clues.isEmpty() && clue >= clues.size() && roll(35)) {
            List<Voyage> hidden = new ArrayList<>();
            for (Voyage v : ofType(Native950PortData.T_HIDDEN, a)) if (v.region() <= focus) hidden.add(v);
            for (Voyage v : ofType(Native950PortData.T_UNIQUE, a)) if (v.region() <= focus) hidden.add(v);
            if (!hidden.isEmpty()) out.add(hidden.get(Native950Port.random.nextInt(hidden.size())));
        }
        List<Voyage> resource = new ArrayList<>(), xp = new ArrayList<>(), scroll = new ArrayList<>();
        for (Voyage v : Native950PortData.voyages().values()) {
            if (v.adventurers[0] != a || v.adventurers[1] != 0 || v.region() != region) continue;
            if (v.type == Native950PortData.T_STANDARD || v.type == Native950PortData.T_TRADE) resource.add(v);
            else if (v.type == Native950PortData.T_XP) xp.add(v);
            else if (v.type == Native950PortData.T_SCROLL) scroll.add(v);
        }
        if (!scroll.isEmpty() && roll(35 + Native950Port.totemPercent(s, Native950Port.TOTEM_TELESCOPE))) out.add(pick(scroll));
        if (!xp.isEmpty() && roll(35 + Native950Port.totemPercent(s, Native950Port.TOTEM_PARROT))) out.add(pick(xp));
        if (!resource.isEmpty() && out.size() < 3) out.add(pick(resource));
        while (out.size() > 3) out.remove(out.size() - 1);
        return out;
    }
    static List<Voyage> joint(Native950PortState s, int a, int b, int region) {
        List<Voyage> out = new ArrayList<>();
        for (int pair = 0; pair < FINAL_PAIRS.length; pair++) {
            int x = FINAL_PAIRS[pair][0], y = FINAL_PAIRS[pair][1];
            if (!((x == a && y == b) || (x == b && y == a))) continue;
            List<Voyage> f = finals(pair);
            if (storyComplete(s, x) && storyComplete(s, y) && s.finalStory[pair] < f.size()) out.add(f.get(s.finalStory[pair]));
        }
        List<Voyage> joint = new ArrayList<>();
        for (Voyage v : Native950PortData.voyages().values())
            if (v.region() == region && v.adventurers[1] != 0 && v.adventurers[2] == 0 && v.involves(a) && v.involves(b)
                    && (v.type == Native950PortData.T_STANDARD || v.type == Native950PortData.T_TRADE || v.type == Native950PortData.T_XP)) joint.add(v);
        if (!joint.isEmpty()) out.add(pick(joint));
        return out;
    }
    static boolean roll(int percent) { return Native950Port.random.nextInt(100) < percent; }
    static Voyage pick(List<Voyage> list) { return list.get(Native950Port.random.nextInt(list.size())); }

    /** Progress rewards of a successful special voyage; returns false when a clue voyage went to the wrong island. */
    static boolean progress(Player p, Native950PortState s, Voyage v, Native950Port.Result r) {
        if (v.type == Native950PortData.T_STORY) {
            if (v.adventurers[1] != 0) {
                for (int pair = 0; pair < FINAL_PAIRS.length; pair++) if (v.involves(FINAL_PAIRS[pair][0]) && v.involves(FINAL_PAIRS[pair][1])) {
                    List<Voyage> f = finals(pair);
                    if (s.finalStory[pair] < f.size() && f.get(s.finalStory[pair]).id == v.id) { s.finalStory[pair]++; s.storiesDone++; }
                }
            } else {
                int a = v.adventurers[0];
                List<Voyage> story = story(a);
                if (s.story[a] < story.size() && story.get(s.story[a]).id == v.id) {
                    s.story[a]++; s.storiesDone++;
                    if (s.story[a] == 1) { s.metAdventurers |= 1 << a; r.lines.add("You have met the " + Native950PortData.ADVENTURERS[a] + "!"); }
                }
            }
            String recap = Native950PortData.voyageRecap(v.id);
            if (recap != null && !recap.isEmpty()) r.lines.add(recap);
            return true;
        }
        if (v.type == Native950PortData.T_CLUE) {
            int a = v.adventurers[0];
            // Pass 2: the island the player directed the adventurer to (Clue focus), else a random unsearched one of the
            // clue region's islands (Native950PortVisitors); the right island is fixed per player.
            int answer = Native950PortVisitors.clueAnswer(s, a);
            int island = Native950PortVisitors.destination(s, a);
            String[] names = Native950PortVisitors.clueIslands(s, a);
            String where = island >= 1 && island <= names.length ? names[island - 1] : "the island";
            s.clueTried[a] |= 1 << island; s.clueChosen[a] = 0;
            if (island != answer) { r.lines.add("The " + Native950PortData.ADVENTURERS[a] + " searched " + where + " and found nothing. They will not search there again."); return false; }
            s.clues[a]++; s.cluesFound++; s.clueAnswer[a] = 0; s.clueTried[a] = 0;
            r.lines.add("The " + Native950PortData.ADVENTURERS[a] + " found what they were looking for on " + where + ".");
            r.lines.add("The " + Native950PortData.ADVENTURERS[a] + " has found a clue!");
            if (s.clues[a] >= ofType(Native950PortData.T_CLUE, a).size()) r.lines.add("The " + Native950PortData.ADVENTURERS[a] + "'s hidden voyage is now available.");
            return true;
        }
        return true;
    }
}
