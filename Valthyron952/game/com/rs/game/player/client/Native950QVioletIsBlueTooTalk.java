package com.rs.game.player.client;

import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.client.Native950QuestScript.Step;

import java.util.List;
import java.util.function.BooleanSupplier;

import static com.rs.game.player.client.Native950QVioletIsBlueToo.*;
import static com.rs.game.player.client.Native950QuestScript.*;

/** Violet is Blue Too dialogues. */
final class Native950QVioletIsBlueTooTalk {
    private final Native950QVioletIsBlueToo q;

    Native950QVioletIsBlueTooTalk(Native950QVioletIsBlueToo q) { this.q = q; }

    private static void start(Player p, java.util.function.Supplier<List<Step>> script, BooleanSupplier guard) {
        p.getDialogueManager().startDialogue(new Native950QuestScript(script, guard));
    }

    private static BooleanSupplier near(Player p, NPC n) { return () -> Native950QuestReach.nearNpc(p, n); }

    void postie(Player p, NPC n) {
        BooleanSupplier guard = near(p, n);
        int s = q.stage(p);
        if (s == 0) start(p, () -> offer(p), () -> true);
        else if (s >= COMPLETE) start(p, () -> steps(say(POSTIE, "Happy Yeti Town festival!"), END), guard);
        else start(p, () -> steps(say(POSTIE, "The portal to the Land of Snow is right here. Find Posty inside."), END), guard);
    }

    private List<Step> offer(Player p) {
        return steps(
                say(POSTIE, "Postie Pete! Violet is Blue Too - Boris the snow imp is missing and Christmas is two days away!"),
                accept(p, KEY, "Violet is Blue Too",
                        steps(say(POSTIE, "Enter the portal and find Posty. He has a letter for you."),
                                perform(() -> q.refreshGuide(p)), END),
                        steps(me("Not Right Now"), END)),
                END);
    }

    void posty(Player p, NPC n) {
        BooleanSupplier guard = near(p, n);
        if (q.stage(p) != STARTED) return;
        if (Native950QuestExchange.owns(p, LETTER)) {
            start(p, () -> steps(say(POSTY, "Deliver those letters to Violet at her house."), END), guard);
            return;
        }
        start(p, () -> steps(
                box("Posty hands you a stack of letters from Violet."),
                perform(() -> {
                    if (!Native950QuestExchange.owns(p, LETTER)) {
                        if (p.getInventory().hasFreeSlots()) p.getInventory().addItem(new Item(LETTER, 1));
                    }
                }),
                say(POSTY, "Knock on Violet's door north of here and talk to her."),
                END), guard);
    }

    void violet(Player p, NPC n) {
        BooleanSupplier guard = near(p, n);
        int f = q.questFlags(p);
        if (q.stage(p) == STARTED && clue(f) < 4) {
            start(p, () -> steps(
                    say(VIOLET, "Search my chest, rug, fireplace and barrel for clues about Boris!"),
                    END), guard);
            return;
        }
        if (q.stage(p) == STARTED && clue(f) >= 4 && !q.flag(p, OUTSIDE)) {
            start(p, () -> steps(
                    say(VIOLET, "Peek outside - snow imps saw Boris head toward the farm!"),
                    perform(() -> q.addFlag(p, OUTSIDE)), END), guard);
            return;
        }
        if (q.stage(p) == STARTED && q.flag(p, OUTSIDE) && !q.flag(p, IMP)) {
            start(p, () -> steps(say(VIOLET, "Talk to the snow imps near the exit."), END), guard);
            return;
        }
        start(p, () -> steps(say(VIOLET, "Help Yeti Town get ready for Christmas!"), END), guard);
    }

    void snowImp(Player p, NPC n) {
        BooleanSupplier guard = near(p, n);
        if (q.stage(p) != STARTED || q.flag(p, IMP)) {
            start(p, () -> steps(say(SNOW_IMP, "Boris went toward the farm and the square."), END), guard);
            return;
        }
        start(p, () -> steps(
                say(SNOW_IMP, "We saw Boris Claus sneak off with Hal's snow impling crate!"),
                perform(() -> q.addFlag(p, IMP)), END), guard);
    }

    void farmChest(Player p) {
        if (Native950QVioletIsBlueToo.brad(q.questFlags(p)) < 1) q.setFlags(p, withBrad(q.questFlags(p), 1));
    }

    void bradNpc(Player p, NPC n) {
        BooleanSupplier guard = near(p, n);
        int b = Native950QVioletIsBlueToo.brad(q.questFlags(p));
        if (b == 0) start(p, () -> steps(say(BRAD, "Assistant Brad - Susi needs helpers for deliveries."), END), guard);
        else if (b == 1) start(p, () -> steps(
                say(BRAD, "Pick Susi, Timothy and Taylor to help decorate."),
                menu("Select an Option", labels("I'll help Susi.", "Who else?"),
                        steps(me("I'll help Susi."),
                                perform(() -> q.setFlags(p, withBrad(q.questFlags(p), 2))), END),
                        steps(me("Who else?"), END)), END), guard);
        else if (b == 2) start(p, () -> steps(
                perform(() -> q.setFlags(p, withBrad(q.questFlags(p), 3))),
                say(BRAD, "Great - Susi is by the square, Timothy has the list, Taylor handles trees."), END), guard);
        else start(p, () -> steps(say(BRAD, "Keep decorating!"), END), guard);
    }

    void susi(Player p, NPC n) {
        BooleanSupplier guard = near(p, n);
        int f = q.questFlags(p);
        if (!q.flag(p, SUSI_GAVE) && Native950QVioletIsBlueToo.brad(f) >= 2) {
            start(p, () -> steps(
                    say(SUSI, "Gather treats from Elizabeth, Peter, Mozzie and Neal's houses."),
                    perform(() -> q.addFlag(p, SUSI_GAVE)), END), guard);
            return;
        }
        if (gather(f) == 0xF && !q.flag(p, SUSI_DONE)) {
            start(p, () -> steps(
                    say(SUSI, "Perfect! Now the lampposts and doors."),
                    perform(() -> q.addFlag(p, SUSI_DONE)), END), guard);
            return;
        }
        start(p, () -> steps(say(SUSI, "Four houses - one treat from each."), END), guard);
    }

    void houseVisit(Player p, NPC n, int gatherBit, int timStep) {
        BooleanSupplier guard = near(p, n);
        int npcId = n.getId();
        start(p, () -> steps(
                perform(() -> {
                    int f = q.questFlags(p);
                    int g = gather(f);
                    if ((g & (1 << gatherBit)) == 0) q.setFlags(p, withGather(f, g | (1 << gatherBit)));
                    if (tim(f) == timStep) q.advanceTim(p, timStep + 1);
                }),
                say(npcId, "Here - take this for the festival."), END), guard);
    }

    void timothy(Player p, NPC n) {
        BooleanSupplier guard = near(p, n);
        int t = tim(q.questFlags(p));
        if (t == 0) start(p, () -> steps(
                say(TIMOTHY, "I'm updating Santa's list - talk to Posty, then the kids around town."),
                perform(() -> q.advanceTim(p, 1)), END), guard);
        else if (t == 7) start(p, () -> steps(
                say(TIMOTHY, "You found the list! Yeti Town is back on Santa's good side."),
                perform(() -> q.advanceTim(p, 8)), END), guard);
        else if (t >= 8) start(p, () -> steps(say(TIMOTHY, "The list is back safe. Thanks!"), END), guard);
        else start(p, () -> steps(say(TIMOTHY, "Keep checking with everyone on the list."), END), guard);
    }

    void taylor(Player p, NPC n) {
        BooleanSupplier guard = near(p, n);
        start(p, () -> steps(
                say(TAYLOR, "Inspect the wonky tree on the farm, decorate the one in town, then admire it."),
                END), guard);
    }

    void hal(Player p, NPC n) {
        BooleanSupplier guard = near(p, n);
        if (q.flag(p, HAL)) {
            start(p, () -> steps(say(HAL, "Launch me from the hill south of the square!"), END), guard);
            return;
        }
        start(p, () -> steps(
                say(HAL, "I'm Hal the snow impling. Boris borrowed my crate!"),
                perform(() -> {
                    q.addFlag(p, HAL);
                    if (!Native950QuestExchange.owns(p, HAL_ITEM) && p.getInventory().hasFreeSlots())
                        p.getInventory().addItem(new Item(HAL_ITEM, 1));
                }),
                say(HAL, "Launch me from the hill when you're ready."), END), guard);
    }

    void claus(Player p, NPC n) {
        BooleanSupplier guard = near(p, n);
        start(p, () -> steps(
                say(CLAUS, "Boris Claus here - I was only playing hide and seek!"),
                perform(() -> {
                    q.addFlag(p, HOME);
                    q.refreshGuide(p);
                }),
                say(CLAUS, "Tell Betty and Trevor at Violet's house that all is well."), END), guard);
    }

    void betty(Player p, NPC n) {
        BooleanSupplier guard = near(p, n);
        if (q.stage(p) == STARTED && q.readyToComplete(p)) {
            start(p, () -> finish(p), guard);
            return;
        }
        if (q.stage(p) >= COMPLETE) start(p, () -> post(p), guard);
        else start(p, () -> steps(say(BETTY, "Violet's waiting for news about Boris."), END), guard);
    }

    void trevor(Player p, NPC n) {
        BooleanSupplier guard = near(p, n);
        start(p, () -> steps(say(TREVOR, "We'll keep the kettle on."), END), guard);
    }

    private List<Step> finish(Player p) {
        return steps(
                say(BETTY, "Christmas is saved! Take these rewards."),
                perform(() -> Native950QuestRewards.complete(p, q, STARTED, q.questFlags(p), REWARD,
                        () -> q.at(p, STARTED) && q.readyToComplete(p))),
                box("You receive lamps and Fairylight cosmetic overrides."),
                perform(() -> Native950QuestGuide.clear(p)),
                END);
    }

    private List<Step> post(Player p) {
        if (Native950QuestRewards.owed(p, q)) {
            return steps(say(BETTY, "Your rewards!"),
                    perform(() -> Native950QuestRewards.claim(p, q, REWARD, () -> true)), END);
        }
        return steps(say(BETTY, "Yeti Town festival is the best day of the year."), END);
    }
}
