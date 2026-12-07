package com.rs.game.player.client;

import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.client.Native950QuestScript.Step;

import java.util.List;
import java.util.function.BooleanSupplier;

import static com.rs.game.player.client.Native950QVioletIsBlue.*;
import static com.rs.game.player.client.Native950QuestScript.*;

/** Violet is Blue - Violet, Trevor, Betty. */
final class Native950QVioletIsBlueTalk {
    private final Native950QVioletIsBlue q;

    Native950QVioletIsBlueTalk(Native950QVioletIsBlue q) { this.q = q; }

    private static void start(Player p, java.util.function.Supplier<List<Step>> script, BooleanSupplier guard) {
        p.getDialogueManager().startDialogue(new Native950QuestScript(script, guard));
    }
    private static BooleanSupplier near(Player p, NPC n) { return () -> Native950QuestReach.nearNpc(p, n); }

    void violet(Player p, NPC n) {
        BooleanSupplier guard = near(p, n);
        int s = q.stage(p);
        if (s == 0) start(p, () -> startQuest(p), guard);
        else if (s >= COMPLETE) start(p, () -> post(p), guard);
        else if (sled(q.questFlags(p)) >= 5) start(p, () -> finish(p), guard);
        else if (q.flag(p, ICE)) start(p, () -> steps(
                say(VIOLET_SLED, "Build my sled! Ice, fire, barrel, crate, chop the sign - then the open space."), END), guard);
        else if (q.flag(p, SNOW_DONE)) start(p, () -> steps(
                say(VIOLET_ICE, "Push me across the ice! Stay on your path."), END), guard);
        else if (q.flag(p, HEADS_DONE)) start(p, () -> steps(
                say(VIOLET_SNOW, "Build the melted snowmen - snowballs, coal, hats, carrots, branches!"), END), guard);
        else if (q.flag(p, ADVENTURE)) start(p, () -> steps(
                say(VIOLET_ADV, "Grab icy snow behind me and stick heads on those headless golems!"), END), guard);
        else if (flies(q.questFlags(p)) >= 10) start(p, () -> adventureReady(p), guard);
        else if (letters(q.questFlags(p)) >= 5) start(p, () -> steps(
                say(VIOLET, "Ask Mum or Dad - then we go outside!"), END), guard);
        else if (q.flag(p, HOUSE)) start(p, () -> letterGame(p), guard);
        else start(p, () -> steps(
                say(VIOLET_START, "Come through the portal! Race up the hill - dodge snowballs - then knock on my door!"),
                END), guard);
    }

    private List<Step> startQuest(Player p) {
        return steps(
                say(VIOLET_START, "Hi! I'm Violet. Want to come to the Land of Snow?"),
                menu("Select an Option", labels("Accept Quest", "Not Right Now"),
                        steps(me("Accept Quest"),
                                accept(p, KEY, "Violet is Blue",
                                        steps(say(VIOLET_START, "Enter the portal! I'll meet you inside."), END),
                                        steps(me("Changed my mind."), END))),
                        steps(me("Not Right Now"), END)),
                END);
    }

    private List<Step> letterGame(Player p) {
        char letter = q.currentLetter(p);
        p.getTemporaryAttributtes().put(ATTR_LETTER, letter);
        int need = itemFor(letter);
        String name = com.rs.cache.loaders.ItemDefinitions.getItemDefinitions(need).getName();
        return steps(
                say(VIOLET, "Bring me something beginning with '" + letter + "'!"),
                menu("Select an Option", labels("Hand over " + name + ".", "I'll keep searching."),
                        steps(me("Hand over " + name + "."),
                                perform(() -> {
                                    int give = need;
                                    if (!Native950QuestExchange.owns(p, give)) {
                                        if (letter == 'S' && Native950QuestExchange.owns(p, SOCK)) give = SOCK;
                                        else if (letter == 'W' && Native950QuestExchange.owns(p, 44577)) give = 44577;
                                        else { p.sendMessage("You don't have that item."); return; }
                                    }
                                    p.getInventory().deleteItem(give, 1);
                                    int n = letters(q.questFlags(p)) + 1;
                                    q.setFlags(p, withLetters(q.questFlags(p), Math.min(5, n)));
                                    p.sendMessage("Letters delivered: " + Math.min(5, n) + "/5.");
                                }), END),
                        steps(me("I'll keep searching."), END)),
                END);
    }

    static int itemFor(char letter) {
        switch (Character.toUpperCase(letter)) {
            case 'C': return BOOTS;
            case 'E': return EMPTY_JAR;
            case 'F': return UNICORN;
            case 'H': return WITCH;
            case 'I': return FIGURE;
            case 'M': return MITTENS;
            case 'S': return SCARF;
            case 'T': return TOY_LION;
            case 'W': return CARVING;
            case 'Y': return YOYO;
            default: return BOOTS;
        }
    }

    private List<Step> adventureReady(Player p) {
        return steps(
                say(VIOLET_ADV, "Fireflies! Adventure time - snow heads next!"),
                perform(() -> q.addFlag(p, ADVENTURE)),
                END);
    }

    private List<Step> finish(Player p) {
        return steps(
                say(VIOLET_END, "My sled! What should we name it?"),
                menu("Name the sled", labels("Snowflake Express", "Violet's Rocket", "Yeti Special"),
                        steps(me("Snowflake Express"), act(() -> complete(p))),
                        steps(me("Violet's Rocket"), act(() -> complete(p))),
                        steps(me("Yeti Special"), act(() -> complete(p)))),
                END);
    }

    private List<Step> complete(Player p) {
        return steps(
                say(VIOLET_END, "Whee! Yeti Town festival, here we come!"),
                perform(() -> Native950QuestRewards.complete(p, q, STARTED, q.questFlags(p), REWARD,
                        () -> q.at(p, STARTED) && sled(q.questFlags(p)) >= 5)),
                box("You unlock the Yeti title and access to Yeti Town."),
                END);
    }

    private List<Step> post(Player p) {
        if (Native950QuestRewards.owed(p, q)) {
            return steps(say(VIOLET_END, "Your lamps!"),
                    perform(() -> Native950QuestRewards.claim(p, q, REWARD, () -> true)), END);
        }
        return steps(say(VIOLET_END, "Thaw the frozen snow implings around Yeti Town for bonus XP!"), END);
    }

    void trevor(Player p, NPC n) {
        BooleanSupplier guard = near(p, n);
        start(p, () -> {
            if (letters(q.questFlags(p)) >= 5 && !q.flag(p, SYRUP)) {
                return steps(
                        say(TREVOR, "Take Violet outside. Grab a bucket, maple syrup, and check the leaning trees."),
                        menu("Select an Option", labels("Let's go!", "Not yet."),
                                steps(me("Let's go!"),
                                        perform(() -> {
                                            p.setNextWorldTile(PATH);
                                            q.give(p, JAR_EMPTY, "Trevor gives you a firefly jar.");
                                        }), END),
                                steps(me("Not yet."), END)), END);
            }
            if (q.flag(p, SYRUP) && q.flag(p, TREES) && flies(q.questFlags(p)) < 10) {
                return steps(
                        say(TREVOR_OUT, "Here's a firefly jar. Shake bushes and Catch fireflies - need ten!"),
                        perform(() -> {
                            if (!Native950QuestExchange.owns(p, JAR_EMPTY) && !Native950QuestExchange.owns(p, JAR_FLIES))
                                q.give(p, JAR_EMPTY, "You receive a firefly jar.");
                        }), END);
            }
            return steps(say(TREVOR, "Look after Violet."), END);
        }, guard);
    }

    void betty(Player p, NPC n) {
        BooleanSupplier guard = near(p, n);
        start(p, () -> steps(say(BETTY, "She's our little snowflake. Be careful out there."), END), guard);
    }
}
