package com.rs.game.player.client;

import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.client.Native950QuestScript.Step;

import java.util.List;
import java.util.function.BooleanSupplier;

import static com.rs.game.player.client.Native950QBrokenHome.*;
import static com.rs.game.player.client.Native950QuestScript.*;

/** Broken Home - Maria, Ormod/Senecianus, Lenian, emaciated spirit. */
final class Native950QBrokenHomeTalk {
    private final Native950QBrokenHome q;

    Native950QBrokenHomeTalk(Native950QBrokenHome q) { this.q = q; }

    private static void start(Player p, java.util.function.Supplier<List<Step>> script, BooleanSupplier guard) {
        p.getDialogueManager().startDialogue(new Native950QuestScript(script, guard));
    }
    private static BooleanSupplier near(Player p, NPC n) { return () -> Native950QuestReach.nearNpc(p, n); }

    void maria(Player p, NPC n) {
        BooleanSupplier guard = near(p, n);
        int s = q.stage(p);
        if (s == 0) start(p, () -> mariaStart(p), guard);
        else if (s == STARTED) start(p, () -> steps(
                say(MARIA, "Deposit everything - backpack and worn - then enter the mansion. No followers."), END), guard);
        else if (s == BANISHED) start(p, () -> mariaFinish(p), guard);
        else if (s >= COMPLETE) start(p, () -> mariaPost(p), guard);
        else start(p, () -> steps(
                say(MARIA, "Please - save Ingram! If you die inside, you'll wake at your last safe room."),
                menu("Select an Option", labels("Reset my mansion progress.", "I'll keep going."),
                        steps(me("Reset my mansion progress."),
                                perform(() -> {
                                    if (q.stage(p) > STARTED && q.stage(p) < COMPLETE)
                                        q.set(p, STARTED, 0);
                                    p.setNextWorldTile(MARIA_TILE);
                                    p.sendMessage("Maria resets your run. Enter again when ready.");
                                }), END),
                        steps(me("I'll keep going."), END)),
                END), guard);
    }

    private List<Step> mariaStart(Player p) {
        return steps(
                say(MARIA, "Please help! A ghost haunts my master's mansion - most of the servants are dead!"),
                say(MARIA, "Ingram found something under the basement. He's still inside. The doors are sealed with magic."),
                menu("Select an Option", labels("I'll help.", "Not interested."),
                        steps(me("I'll help."),
                                accept(p, KEY, "Broken Home",
                                        steps(say(MARIA, "Thank you! Empty your pockets at the deposit box, then enter."),
                                                perform(() -> p.getTemporaryAttributtes().put(ATTR_START_MS, System.currentTimeMillis())),
                                                END),
                                        steps(me("On second thought..."), say(MARIA, "Please reconsider."), END))),
                        steps(me("Not interested."), say(MARIA, "Then Ingram is lost..."), END)),
                END);
    }

    private List<Step> mariaFinish(Player p) {
        return steps(
                me("The curse is broken. Ormod and Senecianus are at peace - for now."),
                say(MARIA, "You did it! Take this - you've earned it."),
                perform(() -> Native950QuestRewards.complete(p, q, BANISHED, q.questFlags(p), REWARD, () -> q.at(p, BANISHED))),
                END);
    }

    private List<Step> mariaPost(Player p) {
        List<String> opts = new java.util.ArrayList<String>();
        if (Native950QuestRewards.owed(p, q)) opts.add("Collect quest reward.");
        opts.add("Replay the mansion.");
        if (!q.flag(p, WEEKLY_CLAIMED)) opts.add("Claim weekly replay lamp.");
        if (!q.flag(p, CHALLENGE_NODEATH) || !q.flag(p, CHALLENGE_MEAT) || !q.flag(p, CHALLENGE_TIME))
            opts.add("Ask about challenges.");
        opts.add("Goodbye.");
        String[] labels = opts.toArray(new String[0]);
        @SuppressWarnings("unchecked")
        List<Step>[] branches = new List[labels.length];
        for (int i = 0; i < labels.length; i++) {
            final String lab = labels[i];
            if (lab.startsWith("Collect")) {
                branches[i] = steps(me(lab), perform(() -> Native950QuestRewards.claim(p, q, REWARD, () -> true)), END);
            } else if (lab.startsWith("Replay")) {
                branches[i] = steps(me(lab),
                        say(MARIA, "Empty your gear and enter again. Challenges apply on replays."),
                        perform(() -> {
                            p.getTemporaryAttributtes().put(ATTR_REPLAY, 1);
                            p.getTemporaryAttributtes().put(ATTR_START_MS, System.currentTimeMillis());
                            p.getTemporaryAttributtes().put(ATTR_DEATHS, 0);
                            p.getTemporaryAttributtes().put(ATTR_MEATS_USED, 0);
                            q.set(p, STARTED, q.questFlags(p) & (CHALLENGE_NODEATH | CHALLENGE_MEAT | CHALLENGE_TIME | WEEKLY_CLAIMED));
                        }), END);
            } else if (lab.startsWith("Claim weekly")) {
                branches[i] = steps(me(lab), perform(() -> claimWeekly(p)), END);
            } else if (lab.startsWith("Ask about")) {
                branches[i] = steps(me(lab),
                        say(MARIA, "No deaths -> huge lamp. One meat or less + no deaths -> Rowena. Under 37 minutes with both -> surgeon's ring."),
                        END);
            } else {
                branches[i] = steps(me(lab), END);
            }
        }
        return steps(say(MARIA, "The mansion still whispers. Replay if you dare."),
                menu("Select an Option", labels, branches), END);
    }

    private void claimWeekly(Player p) {
        if (q.flag(p, WEEKLY_CLAIMED)) { p.sendMessage("You already claimed this week's lamp."); return; }
        if (!p.getInventory().hasFreeSlots()) { p.sendMessage("You need inventory space."); return; }
        boolean allChallenges = q.flag(p, CHALLENGE_NODEATH) && q.flag(p, CHALLENGE_MEAT) && q.flag(p, CHALLENGE_TIME);
        // Large vs huge - use tier lamps as stand-in (wiki large/huge prismatic)
        int lamp = allChallenges ? 32522 : 32519; // tier 9 / tier 6 as huge/large stand-ins
        p.getInventory().addItem(new Item(lamp, 1));
        q.addFlag(p, WEEKLY_CLAIMED);
        p.sendMessage(allChallenges
                ? "Maria awards a huge experience lamp for the week."
                : "Maria awards a large experience lamp for the week.");
    }

    void spirit(Player p, NPC n) {
        BooleanSupplier guard = near(p, n);
        if (q.stage(p) < HAIR) {
            start(p, () -> steps(say(SPIRIT, "..."), END), guard);
            return;
        }
        start(p, () -> steps(
                say(SPIRIT, "Mother's brush... you returned it. Take this - the noose key."),
                perform(() -> {
                    q.give(p, KEY_NOOSE, "You receive the noose key.");
                    if (q.at(p, HAIR)) q.advance(p, HAIR, NOOSE);
                }), END), guard);
    }

    void ormod(Player p, NPC n) {
        BooleanSupplier guard = near(p, n);
        if (q.stage(p) < CURSE) {
            start(p, () -> steps(say(ORMOD, "Get out of my house!"), END), guard);
            return;
        }
        start(p, () -> ormodChoice(p), guard);
    }

    void ormodAfter(Player p) {
        start(p, () -> ormodChoice(p), () -> true);
    }

    private List<Step> ormodChoice(Player p) {
        return steps(
                say(ORMOD, "The curse lifts... What becomes of me?"),
                menu("Select an Option", labels(
                        "Find peace.",
                        "Wander no more.",
                        "Be free of this house."),
                        steps(me("Find peace."), say(ORMOD, "Peace... at last."), act(() -> afterOrmod(p))),
                        steps(me("Wander no more."), say(ORMOD, "No more wandering."), act(() -> afterOrmod(p))),
                        steps(me("Be free of this house."), say(ORMOD, "Free..."), act(() -> afterOrmod(p)))),
                END);
    }

    private List<Step> afterOrmod(Player p) {
        return steps(say(ORMOD, "Tell Lenian... I am sorry."),
                perform(() -> {
                    if (q.at(p, CURSE)) q.advance(p, CURSE, BANISHED);
                    evaluateChallenges(p);
                }), END);
    }

    void lenian(Player p, NPC n) {
        BooleanSupplier guard = near(p, n);
        if (q.stage(p) < BANISHED) {
            start(p, () -> steps(say(LENIAN, "Father..."), END), guard);
            return;
        }
        start(p, () -> steps(
                say(LENIAN, "Thank you. The house can breathe again."),
                say(LENIAN, "Exit through the south door and speak to Maria."),
                perform(() -> evaluateChallenges(p)), END), guard);
    }

    private void evaluateChallenges(Player p) {
        if (p.getTemporaryAttributtes().get(ATTR_REPLAY) == null) return;
        Object d = p.getTemporaryAttributtes().get(ATTR_DEATHS);
        Object m = p.getTemporaryAttributtes().get(ATTR_MEATS_USED);
        Object t0 = p.getTemporaryAttributtes().get(ATTR_START_MS);
        int deaths = d instanceof Integer ? (Integer) d : 99;
        int meats = m instanceof Integer ? (Integer) m : 99;
        long start = t0 instanceof Long ? (Long) t0 : 0L;
        long mins = start == 0 ? 999 : (System.currentTimeMillis() - start) / 60000L;
        if (deaths == 0) {
            q.addFlag(p, CHALLENGE_NODEATH);
            p.sendMessage("Challenge: completed without dying.");
        }
        if (deaths == 0 && meats <= 1) {
            q.addFlag(p, CHALLENGE_MEAT);
            if (!Native950QuestExchange.owns(p, ROWENA) && p.getInventory().hasFreeSlots()) {
                p.getInventory().addItem(new Item(ROWENA, 1));
                p.sendMessage("You receive Rowena, the ghost pet.");
            }
        }
        if (deaths == 0 && meats <= 1 && mins < 37) {
            q.addFlag(p, CHALLENGE_TIME);
            if (!Native950QuestExchange.owns(p, RING_SURGEON) && p.getInventory().hasFreeSlots()) {
                p.getInventory().addItem(new Item(RING_SURGEON, 1));
                p.sendMessage("You unlock the Asylum surgeon's ring.");
            }
        }
    }
}
