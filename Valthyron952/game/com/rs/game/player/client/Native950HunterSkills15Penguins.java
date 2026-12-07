package com.rs.game.player.client;

import com.rs.game.Animation;
import com.rs.game.ForceTalk;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.game.player.actions.Action;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import static com.rs.game.player.client.Native950QuestScript.*;

/**
 * SKILLS15 hunter: the Penguin Hunter area made reachable and complete (wiki "Penguin Hunter area", "Penguin (Hunter)",
 * "Jim", "Transcript:Jim", "Kgp agent (item)", "Boat (Iceberg)").
 * <ul>
 *   <li>Penguins: the wiki NPC map's 38 pins (plane 1, ids 8690/8691/8692 as pinned there); before this pass nothing placed
 *       them, so the existing net/deadfall/box methods ({@link Native950HunterPenguins}) had no prey. APPROX (wiki silent):
 *       wander radius 3.</li>
 *   <li>Jim (8676, "After Hunt for Red Raktuber"), wiki pin 2670,4004 plane 1: Talk to plays Transcript:Jim's "Ask about
 *       hunting ground" branch (first-time briefing, then the Kgp agent question); every Kgp agent handed over gives
 *       2 Hunter XP ("Players receive 2 Hunter experience per KGP penguin returned to the polar bear"). Tickle: "Hee hee
 *       hee" / "You tickle the polar bear.". LIMIT: Tuxedo-time (the clockwork-suit shrink) is not built, so the transcript's
 *       "Select an Option" menu is skipped and Talk to goes straight to the hunting-ground branch.</li>
 *   <li>Boats 21176 (Rellekka, Travel-Iceberg) and 21177 (Iceberg, Travel): "Once the Cold War quest has been started,
 *       players can interact with the boats". Cold War is not a native quest, so the gate stays open (one predicate).
 *       APPROX (wiki silent): the landing tiles 2660,3989,1 (beside the Iceberg Larry's pin 2661,3990,1) and 2707,3731,0
 *       (the Rellekka pier beside the boat), read off the 2721 collision map.</li>
 *   <li>Ice floes: "jumping across the ice blocks east of Jim" - the fourteen Stepping stone [Jump] locs 43376-43389
 *       (2673,4004 .. 2692,4010, plane 1) are hopped in order, one stone a tick, with sequence 741 (INFERRED: the stepping
 *       stone hop the agility shortcut tables use for HOPS rows).</li>
 * </ul>
 */
final class Native950HunterSkills15Penguins {
    static final int JIM = 8676, KGP_AGENT = 14833, BOAT_RELLEKKA = 21176, BOAT_ICEBERG = 21177, FIRST_STONE = 43376, LAST_STONE = 43389;
    static final int HOP_SEQ = 741;
    static final WorldTile ICEBERG_LANDING = new WorldTile(2660, 3989, 1), RELLEKKA_LANDING = new WorldTile(2707, 3731, 0);
    /** The ice floes in walking order, west shore stone first (whole-map loc scan of 43376-43389). */
    static final int[][] STONES = {{2673, 4004}, {2675, 4004}, {2678, 4004}, {2678, 4006}, {2678, 4007}, {2680, 4007}, {2683, 4007},
            {2683, 4009}, {2685, 4009}, {2685, 4011}, {2687, 4011}, {2689, 4011}, {2689, 4010}, {2692, 4010}};
    /** Wiki "Penguin (Hunter)" NPC map pins: {npcId, x, y} on plane 1. */
    static final int[][] PINS = {
        {8691, 2691, 4015}, {8691, 2693, 4016}, {8691, 2694, 4021}, {8691, 2694, 4024}, {8691, 2698, 4025}, {8691, 2699, 4027},
        {8691, 2703, 4025}, {8691, 2704, 4000}, {8692, 2705, 4002}, {8691, 2708, 3999}, {8690, 2708, 4001}, {8690, 2708, 4004},
        {8692, 2709, 4003}, {8690, 2711, 4001}, {8690, 2712, 3998}, {8692, 2712, 4002}, {8690, 2715, 4001}, {8692, 2716, 3998},
        {8691, 2720, 3996}, {8691, 2723, 3996}, {8691, 2725, 3998}, {8692, 2729, 4012}, {8690, 2732, 4025}, {8692, 2733, 4021},
        {8691, 2734, 4028}, {8692, 2735, 4013}, {8690, 2735, 4022}, {8692, 2735, 4025}, {8692, 2736, 4016}, {8692, 2737, 4023},
        {8692, 2738, 4010}, {8690, 2738, 4024}, {8690, 2739, 4020}, {8691, 2739, 4022}, {8692, 2740, 4013}, {8691, 2744, 4009},
        {8691, 2745, 4014}, {8691, 2748, 4011}};
    private Native950HunterSkills15Penguins() { }

    static List<int[]> rows() {
        List<int[]> rows = new ArrayList<>();
        for (int[] p : PINS) rows.add(new int[]{p[0], p[1], p[2], 1, 3});
        rows.add(new int[]{JIM, 2670, 4004, 1, 0});
        return rows;
    }

    /** One predicate for the boat: Cold War (wiki Boat (Iceberg)) is not native, so it is open until that module exists. */
    static boolean boatOpen(Player p) {
        for (Native950QuestCatalog.Quest q : Native950QuestCatalog.all())
            if ("Cold War".equals(q.name)) return !Native950QuestRegistry.implemented(q.key) || Native950QuestRegistry.status(p, q.key) >= 1;
        return true;
    }

    // ------------------------------------------------------------------ objects

    static boolean stone(int id) { return id >= FIRST_STONE && id <= LAST_STONE; }
    static boolean handlesObject(WorldObject o, int option) {
        if (o == null || option != 1) return false;
        int id = o.getId();
        if (id == BOAT_RELLEKKA || id == BOAT_ICEBERG) return Native950HunterAssets.verified("object", id);
        return stone(id) && Native950HunterAssets.verified("object", id);
    }

    static boolean object(Player p, WorldObject o, int option) {
        if (!handlesObject(o, option) || !Native950ThievingHunterAssets.ready(p)) return false;
        if (o.getId() == BOAT_RELLEKKA || o.getId() == BOAT_ICEBERG) {
            if (!boatOpen(p)) { p.sendMessage("You need to have started Cold War to use Larry's boat."); return true; }
            p.stopAll();
            p.setNextWorldTile(new WorldTile(o.getId() == BOAT_RELLEKKA ? ICEBERG_LANDING : RELLEKKA_LANDING));
            return true;
        }
        int nearWest = distance(p, STONES[0]), nearEast = distance(p, STONES[STONES.length - 1]);
        if (Math.min(nearWest, nearEast) > 2 || p.getPlane() != 1) return false;
        return p.getActionManager().setAction(new Hop(nearWest <= nearEast));
    }

    private static int distance(Player p, int[] t) { return Math.max(Math.abs(p.getX() - t[0]), Math.abs(p.getY() - t[1])); }

    /** Hops the floes one stone a tick, like the agility HOPS shortcuts. */
    static final class Hop extends Action {
        final boolean east; int next; boolean done;
        Hop(boolean east) { this.east = east; }
        private int[] at(int i) { return STONES[east ? i : STONES.length - 1 - i]; }
        @Override public boolean start(Player p) {
            if (!Native950ThievingHunterAssets.ready(p)) return false;
            p.resetWalkSteps(); p.lock();
            int[] first = at(0);
            next = p.getX() == first[0] && p.getY() == first[1] ? 1 : 0;
            setActionDelay(p, 0);
            return true;
        }
        @Override public boolean process(Player p) { return p.isActive() && !p.hasFinished() && !p.isDead(); }
        @Override public int processWithDelay(Player p) {
            if (next >= STONES.length) { done = true; return -1; }
            int[] t = at(next++);
            p.setNextAnimation(new Animation(HOP_SEQ));
            p.setNextWorldTile(new WorldTile(t[0], t[1], 1));
            return 0;
        }
        @Override public void stop(Player p) { p.unlock(); setActionDelay(p, 1); }
    }

    // ------------------------------------------------------------------ Jim

    static boolean handlesNpc(NPC n, int option) {
        return n != null && n.getId() == JIM && (option == 1 || option == 3) && Native950HunterAssets.verified("npc", JIM);
    }

    static boolean npc(Player p, NPC jim, int option) {
        if (!handlesNpc(jim, option) || !Native950ThievingHunterAssets.ready(p)) return false;
        if (option == 3) { // Transcript:Jim "Tickle"
            jim.setNextForceTalk(new ForceTalk("Hee hee hee"));
            p.sendMessage("You tickle the polar bear.");
            return true;
        }
        p.getDialogueManager().startDialogue(new Native950QuestScript(() -> conversation(p, jim), () -> Native950QuestReach.nearNpc(p, jim)));
        return true;
    }

    /** Transcript:Jim, "Ask about hunting ground." (see the class note on Tuxedo-time). */
    static List<Step> conversation(Player p, NPC jim) {
        if (!Native950HunterSkills15.flag(p, Native950HunterSkills15.FLAG_JIM_BRIEFED)) {
            return steps(say(JIM, "Pssst."), me("Oh, so you can talk now?"),
                say(JIM, "I could always talk. But I didn't want to reveal myself to the enemy."), me("Well, what do you want?"),
                say(JIM, "I have heard of Larry's capture. I am sorry for your loss. Larry is very brave."),
                me("Yeah. I hope he's okay. Where ever he is."),
                say(JIM, "That is why I wish to speak to you. I have been instructed to assist you in infiltrating the penguins and training for future assignments."),
                me("What? What future assignments?"),
                say(JIM, "When you go to rescue Larry, of course. It is not a task to be approached unprepared."),
                me("So what exactly am I supposed to do?"),
                say(JIM, "Should you wish to infiltrate the penguins, I have been granted access to the spell that puts you in your penguin suit."),
                say(JIM, "There is more than that, though. A new iceberg has floated down from the north, bringing with it reinforcements for the Penguin Outpost."),
                say(JIM, "To prepare you for the times ahead, we have provided some equipment for you to practise hunting and tracking penguins."),
                say(JIM, "In exchange for the experience you gain, we only ask that you hand over the captured KGP agents to us."),
                say(JIM, "Simply jump across the ice floes here."),
                me("Why KGP agents? What will you do with them?"),
                say(JIM, "That is classified. You do not need to know."),
                perform(() -> Native950HunterSkills15.setFlag(p, Native950HunterSkills15.FLAG_JIM_BRIEFED)),
                menu("What do you want to do?", labels("Press him further.", "Ignorance is bliss."),
                    steps(me("That's not good enough? I'm tired of just taking orders. What will you do with the captured penguins?"),
                        say(JIM, "Very well, if you insist on knowing. We will interrogate them and keep them imprisoned. They may reveal valuable information about Larry's location. That is why we only want KGP agents, the other penguins know nothing of"),
                        say(JIM, "interest.")),
                    steps(me("Fine, I don't want to know."), say(JIM, "It is for the best."))));
        }
        return steps(say(JIM, "Do you have any captured KGP agents you would like to hand over?"),
            menu("Select an Option", labels("Yes.", "No."),
                steps(me("Yes, I do have some."), say(JIM, "Very good. Let me take a look."),
                    act(() -> handIn(p) > 0 ? steps(say(JIM, "The PBJ thanks you for your help.")) : steps(say(JIM, "You don't appear to have any with you.")))),
                steps(me("No, I don't have any for you right now."))));
    }

    /** Every Kgp agent in the backpack for 2 Hunter XP each (wiki Kgp agent (item)); returns how many were handed over. */
    static int handIn(Player p) {
        int count = p.getInventory().getAmountOf(KGP_AGENT);
        if (count <= 0 || !Native950HunterAssets.item(KGP_AGENT)) return 0;
        Item[] agents = new Item[count];
        Arrays.fill(agents, new Item(KGP_AGENT, 1));
        if (!Native950Skilling.exchange(p, new Item[]{new Item(KGP_AGENT, count)}, new Item[0])) return 0;
        Native950HunterBoosts.award(p, 2.0 * count);
        return count;
    }
}
