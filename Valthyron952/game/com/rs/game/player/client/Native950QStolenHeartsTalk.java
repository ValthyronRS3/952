package com.rs.game.player.client;

import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.client.Native950QuestScript.Step;

import java.util.List;
import java.util.function.BooleanSupplier;

import static com.rs.game.player.client.Native950QStolenHearts.*;
import static com.rs.game.player.client.Native950QuestScript.*;

/** Transcript:Stolen Hearts - Ozan, Khnum, Leela, Osman, palace guard. */
final class Native950QStolenHeartsTalk {
    private final Native950QStolenHearts q;

    Native950QStolenHeartsTalk(Native950QStolenHearts q) { this.q = q; }

    private static void start(Player p, java.util.function.Supplier<List<Step>> script, BooleanSupplier guard) {
        p.getDialogueManager().startDialogue(new Native950QuestScript(script, guard));
    }
    private static BooleanSupplier near(Player p, NPC n) { return () -> Native950QuestReach.nearNpc(p, n); }

    // ================================================================= Ozan
    void ozan(Player p, NPC n) {
        BooleanSupplier guard = near(p, n);
        int s = q.stage(p);
        if (s == 0) start(p, () -> ozanStart(p), guard);
        else if (s == STARTED) start(p, () -> steps(
                say(OZAN, "Any luck with Khnum? The Skullery trapdoor is in the house beside me."), END), guard);
        else if (s == RECRUITED) start(p, () -> ozanRecruited(p), guard);
        else if (s == TAILING) start(p, () -> steps(
                say(OZAN, "Keep your distance and follow Khnum to the old jail east of the village."), END), guard);
        else if (s >= JAIL && s < NOTE) start(p, () -> steps(
                say(OZAN, "Let's see this through. Khnum has answers - and Leela has a crossbow."), END), guard);
        else if (s == NOTE) start(p, () -> ozanTravel(p), guard);
        else if (s == CREED || s == ROOFTOPS) start(p, () -> ozanAlKharid(p), guard);
        else if (s >= COMPLETE) start(p, () -> steps(
                say(OZAN, "Thanks again. Al Kharid feels like home once more."), END), guard);
        else start(p, () -> steps(say(OZAN, "Stay sharp."), END), guard);
    }

    private List<Step> ozanStart(Player p) {
        return steps(say(OZAN, "Hey! You're the adventurer everyone's talking about. Fancy helping an old friend of mine?"),
                say(OZAN, "Khnum used to be a palace guard in Al Kharid. He's fallen in with a gang called The Skulls here in Draynor. I need someone to check he's alright - someone who isn't me."),
                menu("Select an Option", labels("I'll help.", "Not interested."),
                        steps(me("I'll help."),
                                accept(p, KEY, "Stolen Hearts",
                                        steps(say(OZAN, "Great. Pose as a thug, take the trapdoor into the Skullery, and talk to Khnum."),
                                                say(OZAN, "Find out if he's safe - and what The Skulls are planning."), END),
                                        steps(me("On second thought..."), say(OZAN, "Another time, then."), END))),
                        steps(me("Not interested."), say(OZAN, "Fair enough."), END)),
                END);
    }

    private List<Step> ozanRecruited(Player p) {
        return steps(me("I'm in The Skulls. Khnum wants me at headquarters for a job, but he won't say where."),
                say(OZAN, "Then we follow him. When he leaves for the meet, keep your distance - not too close, not too far."),
                say(OZAN, "The abandoned jail east of Draynor is their HQ. Head there once you're ready."),
                perform(() -> q.advance(p, RECRUITED, TAILING)), END);
    }

    private List<Step> ozanTravel(Player p) {
        return steps(say(OZAN, "Leela's passphrase will get us past Osman. Ready for Al Kharid?"),
                menu("Select an Option", labels("Let's go.", "Not yet."),
                        steps(me("Let's go."),
                                perform(() -> {
                                    if (q.at(p, NOTE)) q.advance(p, NOTE, CREED);
                                    q.combat.ensureFollower(p);
                                    p.sendMessage("Ozan will follow you to Al Kharid.");
                                }),
                                say(OZAN, "Home teleport to the Al Kharid lodestone when you can. I'll stick with you."), END),
                        steps(me("Not yet."), say(OZAN, "Don't take too long - the prince hasn't got forever."), END)),
                END);
    }

    private List<Step> ozanAlKharid(Player p) {
        if (q.at(p, CREED)) {
            return steps(say(OZAN, "The palace guard won't let us in. Good thing I know the rooftops."),
                    say(OZAN, "Meet me at Dommik's crafting store in the north-east. We'll climb from there."),
                    perform(() -> { q.advance(p, CREED, ROOFTOPS); q.combat.ensureFollower(p); }), END);
        }
        return steps(say(OZAN, "Rooftops. One obstacle at a time - wait for me if I lag behind."),
                perform(() -> q.combat.ensureFollower(p)), END);
    }

    // ================================================================= Khnum
    void khnum(Player p, NPC n) {
        BooleanSupplier guard = near(p, n);
        int s = q.stage(p);
        if (s == STARTED) start(p, () -> khnumTest(p), guard);
        else if (s == RECRUITED) start(p, () -> steps(
                say(KHNUM, "Headquarters. Find it yourself if you're Skulls material. Don't be late."), END), guard);
        else if (s >= JAIL && s < INTERROGATED) start(p, () -> khnumInterrogate(p), guard);
        else if (s >= COMPLETE) start(p, () -> khnumTitles(p), guard);
        else start(p, () -> steps(say(KHNUM, "I've said enough."), END), guard);
    }

    private List<Step> khnumTest(Player p) {
        p.getTemporaryAttributtes().put(ATTR_TITLE_Q, new int[]{0, 0, 0});
        return steps(say(KHNUM, "So. You want in. Tell me how you'd handle a few... hypotheticals."),
                act(() -> khnumQ1(p)));
    }
    private List<Step> khnumQ1(Player p) {
        return steps(say(KHNUM, "An old couple ask you to carry their bags. What do you do?"),
                menu("Select an Option", labels(
                        "Take their bags...and keep them!",
                        "Carry their goods home and case the joint.",
                        "Make friends, get put into their will, then collect."),
                        steps(me("Take their bags...and keep them!"), perform(() -> score(p, 0)), act(() -> khnumQ2(p))),
                        steps(me("Carry their goods home and case the joint."), perform(() -> score(p, 1)), act(() -> khnumQ2(p))),
                        steps(me("Make friends, get put into their will, then collect."), perform(() -> score(p, 2)), act(() -> khnumQ2(p)))),
                END);
    }
    private List<Step> khnumQ2(Player p) {
        return steps(say(KHNUM, "Your mates are locked up. How do you break them out?"),
                menu("Select an Option", labels(
                        "Incite a prison riot.",
                        "Dig a tunnel.",
                        "Fake their deaths."),
                        steps(me("Incite a prison riot."), perform(() -> score(p, 0)), act(() -> khnumQ3(p))),
                        steps(me("Dig a tunnel."), perform(() -> score(p, 1)), act(() -> khnumQ3(p))),
                        steps(me("Fake their deaths."), perform(() -> score(p, 2)), act(() -> khnumQ3(p)))),
                END);
    }
    private List<Step> khnumQ3(Player p) {
        return steps(say(KHNUM, "Someone insults The Skulls. Your move?"),
                menu("Select an Option", labels(
                        "Kick them in the hypotheticals...",
                        "Have my lackeys work them over...",
                        "Make nice, walk away...find out where they live..."),
                        steps(me("Kick them in the hypotheticals..."), perform(() -> finishTest(p, 0)), END),
                        steps(me("Have my lackeys work them over..."), perform(() -> finishTest(p, 1)), END),
                        steps(me("Make nice, walk away...find out where they live..."), perform(() -> finishTest(p, 2)), END)),
                END);
    }
    private void score(Player p, int ans) {
        Object o = p.getTemporaryAttributtes().get(ATTR_TITLE_Q);
        if (!(o instanceof int[])) return;
        int[] counts = (int[]) o;
        if (ans >= 0 && ans < 3) counts[ans]++;
    }
    private void finishTest(Player p, int ans) {
        score(p, ans);
        Object o = p.getTemporaryAttributtes().get(ATTR_TITLE_Q);
        int title = TITLE_DODGER;
        if (o instanceof int[]) {
            int[] c = (int[]) o;
            if (c[0] >= 2) title = TITLE_ENFORCER;
            else if (c[1] >= 2) title = TITLE_DON;
            else if (c[2] >= 2) title = TITLE_SWINDLER;
            else if (c[0] == 1 && c[1] == 1 && c[2] == 1) title = TITLE_DODGER;
            else if (c[0] >= c[1] && c[0] >= c[2]) title = TITLE_ENFORCER;
            else if (c[1] >= c[2]) title = TITLE_DON;
            else title = TITLE_SWINDLER;
        }
        if (q.at(p, STARTED)) {
            q.set(p, RECRUITED, withTitle(0, title));
            p.sendMessage("Khnum: Welcome to The Skulls. Meet me at headquarters when you're ready.");
            p.sendMessage("Your Skulls style leans " + TITLES[title] + ".");
        }
    }

    private List<Step> khnumInterrogate(Player p) {
        return steps(say(KHNUM, "You and Ozan... I should have known."),
                me("Tell us about the kidnapping."),
                say(KHNUM, "We're just guides for Lady Keli. She's taking the prince by ship from the south coast."),
                say(KHNUM, "I never wanted this. Al Kharid cast me out for helping Ozan years ago."),
                perform(() -> q.advance(p, JAIL, INTERROGATED)),
                say(KHNUM, "Go. Stop her - if you can."), END);
    }

    private List<Step> khnumTitles(Player p) {
        int cur = title(q.questFlags(p));
        return steps(say(KHNUM_JAIL, "Fancy a different title? You're currently " + TITLES[cur] + "."),
                menu("Select an Option", labels(
                        "Artful Dodger", "the Enforcer", "Don", "the Swindler", "Never mind."),
                        steps(perform(() -> setTitle(p, TITLE_DODGER)), END),
                        steps(perform(() -> setTitle(p, TITLE_ENFORCER)), END),
                        steps(perform(() -> setTitle(p, TITLE_DON)), END),
                        steps(perform(() -> setTitle(p, TITLE_SWINDLER)), END),
                        steps(me("Never mind."), END)),
                END);
    }
    private void setTitle(Player p, int t) {
        if (q.stage(p) < COMPLETE) return;
        q.setFlags(p, withTitle(q.questFlags(p), t));
        p.sendMessage("Your title is now " + TITLES[t] + ".");
    }

    // ================================================================= Leela
    void leela(Player p, NPC n) {
        BooleanSupplier guard = near(p, n);
        int s = q.stage(p);
        if (s >= JAIL && s < INTERROGATED) start(p, () -> steps(
                say(LEELA, "Press Khnum. He knows where they've taken Prince Ali."), END), guard);
        else if (s == INTERROGATED || s == FIGHTING) start(p, () -> steps(
                say(LEELA, "The shoreline - south, past the pale wisps. Hurry!"), END), guard);
        else if (s == NOTE) start(p, () -> leelaPassphrase(p), guard);
        else start(p, () -> steps(say(LEELA, "My father Osman must hear of this."), END), guard);
    }

    private List<Step> leelaPassphrase(Player p) {
        return steps(say(LEELA, "Take word to my father, Osman, in Al Kharid. He won't trust you without a passphrase."),
                say(LEELA, "Remember this:"),
                perform(() -> {
                    int pick = (int) (Math.random() * PASSPHRASES.length);
                    q.setFlags(p, withPass(q.questFlags(p), pick));
                    p.sendMessage("Passphrase: " + PASSPHRASES[pick]);
                }),
                say(LEELA, "Speak it to Osman when the time comes. Go with Ozan."), END);
    }

    // ================================================================= Guard / Osman
    void guard(Player p, NPC n) {
        BooleanSupplier guard = near(p, n);
        if (q.stage(p) < CREED) {
            start(p, () -> steps(say(PALACE_GUARD, "Move along."), END), guard);
            return;
        }
        start(p, () -> steps(
                me("We need to see Osman. It's about Prince Ali."),
                say(PALACE_GUARD, "Not a chance. Palace is sealed."),
                perform(() -> {
                    if (q.at(p, CREED)) q.advance(p, CREED, ROOFTOPS);
                    q.combat.ensureFollower(p);
                }),
                say(OZAN_QUEST, "Told you. Rooftops it is - Dommik's store, north-east."), END), guard);
    }

    void osman(Player p, NPC n) {
        BooleanSupplier guard = near(p, n);
        int s = q.stage(p);
        if (s == CAUGHT) start(p, () -> osmanPass(p), guard);
        else if (s >= COMPLETE) start(p, () -> osmanPost(p), guard);
        else start(p, () -> steps(say(OSMAN, "I am busy."), END), guard);
    }

    private List<Step> osmanPass(Player p) {
        int correct = passphrase(q.questFlags(p));
        return steps(say(OSMAN, "Thieves! Hand over the diamond and explain yourselves."),
                me("Leela sent us. We have her passphrase."),
                menu("Select an Option", labels(PASSPHRASES),
                        steps(perform(() -> tryPass(p, 0, correct)), END),
                        steps(perform(() -> tryPass(p, 1, correct)), END),
                        steps(perform(() -> tryPass(p, 2, correct)), END),
                        steps(perform(() -> tryPass(p, 3, correct)), END)),
                END);
    }
    private void tryPass(Player p, int choice, int correct) {
        if (!q.at(p, CAUGHT)) return;
        if (choice != correct) {
            p.sendMessage("Osman: Wrong. Try again - or Ozan will blurt it out soon enough.");
            // after a wrong guess, allow Ozan to help: accept any on second try via advancing anyway if flags say so
            Object fails = p.getTemporaryAttributtes().get("sh-pass-fail");
            int n = fails instanceof Integer ? (Integer) fails : 0;
            n++;
            p.getTemporaryAttributtes().put("sh-pass-fail", n);
            if (n >= 3) {
                p.sendMessage("Ozan: It's " + PASSPHRASES[correct] + "!");
                completeQuest(p);
            }
            return;
        }
        completeQuest(p);
    }
    private void completeQuest(Player p) {
        if (!q.at(p, CAUGHT)) return;
        p.sendMessage("Osman: Leela trusts you... stand down, guards.");
        p.sendMessage("The Emir forbids the Kharid-ib as ransom. In the chaos that follows, he collapses...");
        p.sendMessage("Osman frees you and restores Ozan's citizenship.");
        Native950QuestExchange.owns(p, KHARID_IB);
        p.getInventory().deleteItem(KHARID_IB, Integer.MAX_VALUE);
        p.getInventory().deleteItem(WEIGHT_ITEM, Integer.MAX_VALUE);
        Native950QuestRewards.complete(p, q, CAUGHT, q.questFlags(p), REWARD, () -> q.at(p, CAUGHT));
    }

    private List<Step> osmanPost(Player p) {
        if (Native950QuestRewards.owed(p, q)) {
            return steps(say(OSMAN, "Your reward still waits."),
                    perform(() -> Native950QuestRewards.claim(p, q, REWARD, () -> true)), END);
        }
        if ((q.questFlags(p) & MEMBERS_LAMPS) == 0 && p.getInventory().getFreeSlots() >= 2) {
            return steps(say(OSMAN, "These lamps are for those who walk further paths. Take them."),
                    perform(() -> {
                        if ((q.questFlags(p) & MEMBERS_LAMPS) != 0) return;
                        p.getInventory().addItem(new Item(LAMP_AGILITY, 1));
                        p.getInventory().addItem(new Item(LAMP_THIEVING, 1));
                        q.setFlags(p, q.questFlags(p) | MEMBERS_LAMPS);
                    }), END);
        }
        return steps(say(OSMAN, "Al Kharid owes you a debt. Diamond in the Rough awaits, when you are ready."), END);
    }
}
