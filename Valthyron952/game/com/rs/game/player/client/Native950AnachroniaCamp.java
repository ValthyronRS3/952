package com.rs.game.player.client;

import com.rs.game.npc.NPC;
import com.rs.game.player.Player;

import java.util.List;

import static com.rs.game.player.client.Native950QuestScript.*;

/**
 * Giles's Anachronia base camp tutorial (wiki Anachronia base camp tutorial, Transcript fetched 16 October 2026).
 *
 * <p>The placed Giles is 26406 at the base camp. Talking to him, or choosing Manage base camp, runs the
 * settling-in conversation: assign one worker each to wood, vines and stone, then build the tier 1 Town Hall.
 * The camp starts with 10 workers, so three assignments leave some unassigned, which is the transcript's branch.
 * Building opens the compacted resources into the camp store used by the dinosaur farm: 250 wood and 250 stone.
 * That completes achievement 1846, Setting The Foundation, whose cache condition is varbit 44451.
 *
 * <p>The retail base camp management window is not driven here. The voyage on the Stormbreaker, the footprints
 * and the dinosaur chase are the arrival before this conversation.
 */
public final class Native950AnachroniaCamp {
    private Native950AnachroniaCamp() { }

    public static final int TAG = 371, VERSION = 1, GILES = 26406, ACHIEVEMENT = 1846;
    static final int ACCEPTED = 1, ASSIGNED = 2, DONE = 3;
    private static final int WOOD = 250, STONE = 250;

    public static boolean validSaved(byte[] data) {
        return data != null && data.length == 2 && data[0] == VERSION && data[1] >= 0 && data[1] <= DONE;
    }

    static int stage(Player p) {
        byte[] data = p == null ? null : Native950FeatureState.stored(p).get(TAG);
        return validSaved(data) ? data[1] : 0;
    }

    static void stage(Player p, int stage) {
        Native950FeatureState.put(p, TAG, stage <= 0 ? null : new byte[]{VERSION, (byte) stage});
    }

    public static boolean handlesNpc(NPC npc, int option) {
        if (npc == null || npc.getId() != GILES) return false;
        String label = npc.getNative950MenuOption(option);
        return "Talk to".equalsIgnoreCase(label) || "Manage base camp".equalsIgnoreCase(label);
    }

    public static void interact(Player p, NPC npc, int option) {
        if (!handlesNpc(npc, option) || p == null || !Native950QuestReach.nearNpc(p, npc)) return;
        if ("Manage base camp".equalsIgnoreCase(npc.getNative950MenuOption(option)) && stage(p) == DONE) {
            stocks(p, npc);
            return;
        }
        p.getDialogueManager().startDialogue(new Native950QuestScript(() -> script(p, npc.getId()), () -> Native950QuestReach.nearNpc(p, npc)));
    }

    private static List<Step> script(Player p, int id) {
        int stage = stage(p);
        if (stage == DONE) return afterwards(id);
        if (stage == ASSIGNED) return beforeHall(p, id);
        if (stage == ACCEPTED) return remind(p, id);
        return offer(p, id);
    }

    private static List<Step> offer(Player p, int id) {
        return steps(
                say(id, "We've made it! Finally a safe haven away from those...monsters!"),
                say(id, "Look at this place..."),
                say(id, "Yes! We can work with this. It is strong, defendable and gives us some high ground."),
                say(id, "Of course, Mr. Mordaut is going to need a base of operations to keep everyone focused on the mission so we should focus on that first."),
                say(id, "Are you willing to help me out? You look like you can handle yourself from what I've seen so far."),
                menu("Help establish the base camp?", labels("Yes.", "No."),
                        join(steps(perform(() -> stage(p, ACCEPTED))), explain(p, id)),
                        steps(say(id, "Oh dear. What a disappointment. I hope you realise that we're all in this together. If you change your mind, please let me know."))));
    }

    private static List<Step> remind(Player p, int id) {
        return join(steps(say(id, "Have you forgotten what to do? We're building the Town Hall!")), workers(p, id));
    }

    private static List<Step> explain(Player p, int id) {
        return join(steps(
                say(id, "As soon as I set my eyes on you, I knew it would be useful to have you around. Yes, let me explain what you need to do..."),
                say(id, "Look up there, the top of this temple would make the perfect place for us to establish some kind of Town Hall. Somewhere where we can help run this camp and ensure everyone is cared for properly."),
                say(id, "As you know, just getting here - building the boat, breaking through the storm wall, navigating past those... things - it has all been a trial in itself."),
                say(id, "However, we always knew we were going to need to figure out a more permanent way of surviving."),
                say(id, "I spotted some resources we could use to build up the base on the way here. There was wood, vines, leaves, stone, hides and clay."),
                say(id, "Thankfully, King Roald gifted us a number of workers who will assist us in gathering what we need.")),
                workers(p, id));
    }

    private static List<Step> workers(Player p, int id) {
        return steps(
                say(id, "To build the Town Hall we need to gather wood, vines and stone."),
                say(id, "I am in charge of the workers; talk to me at any time to get them gathering different resources."),
                say(id, "Remember: we need at least one worker assigned to gather wood, vines and stone."),
                perform(() -> p.sendMessage("Objective: Assign at least one worker to gather wood, vines and stone.")),
                menu("Base camp", labels("Assign a worker to wood, vines and stone."),
                        join(steps(perform(() -> stage(p, ASSIGNED)),
                                perform(() -> p.sendMessage("Objective complete: Assign at least one worker to gather wood, vines and stone.")),
                                say(id, "Very good! The workers are now hard at work exploring the island for resources."),
                                me("So what do we do now?"),
                                say(id, "We wait! The workers will take time to gather the resources and will deliver them back every 10 minutes."),
                                say(id, "Tell you what though! I'll tell you a story to pass the time..."),
                                say(id, "And that was how I became the youngest accountant in Varrock history."),
                                me("Fascinating story! Have those workers returned yet?"),
                                say(id, "Let me check! Oh yes, here they are. And let me count our stock - yes the perfect amount to start building the Town Hall!")),
                                beforeHall(p, id))));
    }

    private static List<Step> beforeHall(Player p, int id) {
        return steps(
                me("So, what's next?"),
                say(id, "Along with assigning workers, you can talk to me to construct or upgrade a building."),
                say(id, "Go ahead, let the workers know it's time to build the Town Hall!"),
                perform(() -> p.sendMessage("Objective: Build the Town Hall.")),
                menu("Base camp", labels("Build the Town Hall."), built(p, id)));
    }

    private static List<Step> built(Player p, int id) {
        return steps(
                say(id, "Excellent! We did it! The first signs of civilisation on this forsaken place."),
                say(id, "The Town Hall is just one of the many buildings you can help build. I'm sure there are several people, yourself included, that could do with a safe haven building for them on the island."),
                say(id, "As you do so, each building will grant you various benefits to make life here a bit easier here on the island."),
                say(id, "Come visit me if you want to view the perks for constructing and upgrading each building."),
                say(id, "We're also going to need more space for workers and resources in the future so we should ensure we're building Sleeping Quarters and a Storehouse when we have the chance."),
                say(id, "Doing so will help us gather resources quicker and build more of the base camp."),
                say(id, "Before you go, one of the workers found this: some compacted resources. If you return them to me I can add them to our stocks. Let's take a look to see what it gives us."),
                box("You open the compacted resources and find 250 wood and 250 stone."),
                say(id, "For now, we should let the workers focus on gathering more resources. Remember to check in regularly and see what you can build!"),
                say(id, "You still have some workers that you haven't assigned to gather resources. Talk to me again to assign them."),
                say(id, "I better head up to the Town Hall now and prepare for Mr. Mordaut's arrival."),
                me("Wait... what should I do?"),
                say(id, "You're an adventurer, aren't you? How about you explore the island and see what you can discover?"),
                say(id, "You could also talk to the others here in the base camp to see what else you can learn."),
                perform(() -> complete(p)));
    }

    private static List<Step> afterwards(int id) {
        return steps(
                say(id, "Thank you for all your assistance so far!"),
                say(id, "For now, we should let the workers focus on gathering more resources. Remember to check in regularly and see what you can build!"),
                say(id, "You still have some workers that you haven't assigned to gather resources. Talk to me again to assign them."),
                say(id, "I better head up to the Town Hall now and prepare for Mr. Mordaut's arrival."),
                me("Wait... what should I do?"),
                say(id, "You're an adventurer, aren't you? How about you explore the island and see what you can discover?"),
                say(id, "You could also talk to the others here in the base camp to see what else you can learn."));
    }

    private static void stocks(Player p, NPC npc) {
        Native950PofState camp = Native950PofState.of(p);
        String held = camp.camp[0] + " wood, " + camp.camp[1] + " vines, " + camp.camp[2] + " leaves, "
                + camp.camp[3] + " hides, " + camp.camp[4] + " stone and " + camp.camp[5] + " clay.";
        p.getDialogueManager().startDialogue(new Native950QuestScript(() -> steps(
                say(npc.getId(), "Thank you for all your assistance so far!"),
                box("The Town Hall is built. The base camp holds " + held)),
                () -> Native950QuestReach.nearNpc(p, npc)));
    }

    private static void complete(Player p) {
        if (stage(p) == DONE) return;
        stage(p, DONE);
        Native950PofState camp = Native950PofState.of(p);
        camp.camp[0] += WOOD;
        camp.camp[4] += STONE;
        Native950PofState.save(p, camp);
        Native950AchievementEvents.mark(p, ACHIEVEMENT, 0);
        Native950LeaguesAnachronia.foundation(p);
        p.sendMessage("Congratulations! You have completed: 'Setting The Foundation' - Complete the base camp tutorial on Anachronia.");
    }
}
