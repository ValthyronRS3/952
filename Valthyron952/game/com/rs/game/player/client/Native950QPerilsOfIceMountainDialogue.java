package com.rs.game.player.client;

import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.client.Native950QuestScript.Step;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.function.Supplier;

import static com.rs.game.player.client.Native950QPerilsOfIceMountain.*;
import static com.rs.game.player.client.Native950QuestScript.*;

/**
 * Perils of Ice Mountain conversations from the RS3 wiki transcript (29 Oct 2026).
 */
final class Native950QPerilsOfIceMountainDialogue {
    private static final Object SCENE = new Object();
    private final Native950QPerilsOfIceMountain q;

    Native950QPerilsOfIceMountainDialogue(Native950QPerilsOfIceMountain q) { this.q = q; }

    private static void start(Player p, Supplier<List<Step>> script, BooleanSupplier guard) {
        p.getDialogueManager().startDialogue(new Native950QuestScript(script, guard));
    }
    private static boolean male(Player p) { return p.getAppearence() == null || p.getAppearence().isMale(); }
    private static String boyGirl(Player p) { return male(p) ? "boy" : "girl"; }

    // ================================================================= scenes
    void endScene(Player p) {
        Native950QuestScene.end(p);
        if (p.getTemporaryAttributtes() != null) p.getTemporaryAttributtes().remove(SCENE);
    }

    void sceneTick(Player p) { /* scenes are dialogue-bound; no pending auto-talk */ }

    private Step beginScene(Player p) {
        return perform(() -> {
            Native950QuestScene.begin(p, Native950QuestScene.MAX_TICKS);
            Object owner = p.getDialogueManager().getDialogue();
            if (owner != null) p.getTemporaryAttributtes().put(SCENE, owner);
        });
    }

    private Step endSceneStep(Player p) { return perform(() -> endScene(p)); }

    private List<Step> held(Player p, Step... pages) {
        List<Step> out = new ArrayList<>(pages.length * 2);
        for (Step page : pages) {
            out.add(perform(() -> {
                Object owner = p.getTemporaryAttributtes() == null ? null : p.getTemporaryAttributtes().get(SCENE);
                if (owner != null && owner == p.getDialogueManager().getDialogue())
                    Native950QuestScene.begin(p, Native950QuestScene.MAX_TICKS);
            }));
            out.add(page);
        }
        return out;
    }

    // ================================================================= Lakki
    void lakki(Player p, NPC n) {
        BooleanSupplier guard = () -> Native950QuestReach.nearNpc(p, n);
        if (q.stage(p) == 0) {
            start(p, () -> lakkiStart(p), guard);
            return;
        }
        if (q.at(p, STARTED)) {
            start(p, () -> steps(say(LAKKI, "Have you found the crate yet?"), me("Not yet."),
                    say(LAKKI, "Please hurry. I've got to get the crates to Drorkar's power station or I'll lose my job."), END), guard);
        }
    }

    private List<Step> lakkiStart(Player p) {
        List<Step> acceptPath = steps(
                me("I could help you find the crate."),
                accept(p, KEY, "Perils of Ice Mountain",
                        steps(say(LAKKI, "Could you? Thank you!"),
                                say(LAKKI, "I've just come up the western road. It must be along the road somewhere."),
                                say(LAKKI, "When you find it, please take it to Drorkar in the power station by the mine. I can't wait any longer. I'll deliver these crates and tell him you're coming."),
                                END),
                        steps(me("I don't have the time to talk to you."), END)));
        return steps(
                say(LAKKI, "Oh dear, oh dear."),
                menu("Select an Option", labels("What's the matter?", "I could help you find the crate.", "I don't have the time to talk to you."),
                        steps(me("What's the matter?"),
                                say(LAKKI, "I'm going to lose my job! One crate is missing."),
                                say(LAKKI, "I have to get them all to Drorkar's power station. He'll kill me!"),
                                menu("Select an Option", labels("I could help you find the crate.", "I don't have the time to talk to you."),
                                        acceptPath,
                                        steps(me("I don't have the time to talk to you."), END))),
                        acceptPath,
                        steps(me("I don't have the time to talk to you."), END)),
                END);
    }

    // ================================================================= Drorkar
    void drorkar(Player p, NPC n) {
        BooleanSupplier guard = () -> Native950QuestReach.nearNpc(p, n);
        int s = q.stage(p);
        if (q.at(p, CRATE) && Native950QuestExchange.owns(p, CRATE_ITEM)) {
            start(p, () -> drorkarCrate(p), guard);
            return;
        }
        if (q.at(p, CONFRONT)) {
            start(p, () -> drorkarConfront(p), guard);
            return;
        }
        if (q.at(p, LETTER) && !Native950QuestExchange.owns(p, LETTER_ITEM)) {
            start(p, () -> steps(me("I lost the letter you gave me."),
                    say(DRORKAR, "Oh, that's quite all right. Luckily, I enjoy nothing better than writing extra copies of the letter so that an idiotic human can lose them."),
                    me("Really?"), say(DRORKAR, "Of course not, you idiot! Now, don't lose it again."),
                    perform(() -> Native950QuestExchange.exchange(p, new Item[0], new Item[]{new Item(LETTER_ITEM, 1)}, () -> q.word(p), () -> q.at(p, LETTER), () -> {})),
                    END), guard);
            return;
        }
        start(p, () -> steps(say(DRORKAR, "What do you want now?"), me("Nothing."), END), guard);
    }

    private List<Step> drorkarCrate(Player p) {
        String bg = boyGirl(p);
        return steps(
                say(DRORKAR, "Are you here with the last part of the delivery?"),
                menu("Select an Option", labels("Yes.", "No."),
                        steps(me("Yes."),
                                perform(() -> {
                                    if (q.at(p, CRATE) && Native950QuestExchange.exchange(p, new Item[]{new Item(CRATE_ITEM, 1)}, new Item[]{new Item(LETTER_ITEM, 1)},
                                            () -> q.word(p), () -> q.at(p, CRATE), () -> q.set(p, LETTER, 0)))
                                        q.publish(p);
                                }),
                                say(DRORKAR, "About time. Now I can finally bring the station up to full capacity."),
                                box("Drorkar's assistant takes a large egg from the crate and carries it to the other room of the power station."),
                                say(DRORKAR, "Now, since you're here, I've got another job for you. Take this letter to Brother Bordiss in the Monastery, to the north-east of here."),
                                menu("Select an Option", labels("Okay.", "I'm not your errand " + bg + "."),
                                        steps(me("Okay."), END),
                                        steps(me("I'm not your errand " + bg + "."),
                                                say(DRORKAR, "Oh, honestly. It's a quest, then. Deliver it and you'll get a Quest Point and a bunch of 'Letter-delivering' XP, or something. Now get going!"),
                                                me("Okay."), END))),
                        steps(me("No."), say(DRORKAR, "Where is it, then?"), me("Actually, I don't have it."), END)),
                END);
    }

    private List<Step> drorkarConfront(Player p) {
        return steps(
                say(DRORKAR, "You again? What is it now?"),
                menu("Select an Option", labels("You've got to shut down this power station.", "Nothing."),
                        steps(me("You've got to shut down this power station!"),
                                say(DRORKAR, "Really? Why is that, then?"),
                                menu("Select an Option", labels("The Oracle predicted it would cause the end of civilisation!", "It's making the icefiends extinct.", "Never mind."),
                                        steps(me("The Oracle predicted it would cause the end of civilisation!"),
                                                say(DRORKAR, "The Oracle?"),
                                                me("Yes! She talked about icebergs melting, Entrana being flooded and Varrock turning into a desert!"),
                                                say(DRORKAR, "Oh, honestly. The idea that emissions from a station like this could affect the world's temperature are plain unfounded."),
                                                say(DRORKAR, "Anyway, it's not my decision. If you want to shut us down so badly then talk to Nurmof. I'm sure he'll be delighted that you want to shut down the power source for his new pickaxe machine."),
                                                me("I'll go and talk to Nurmof, then."),
                                                say(DRORKAR, "You do that. You'll find him down inside the Dwarven Mine, right underneath this power station."),
                                                perform(() -> { if (q.at(p, CONFRONT)) q.set(p, NURMOF_STAGE, 0); }),
                                                END),
                                        steps(me("It's making the icefiends extinct. It's so much hotter than before, so they're melting."),
                                                say(DRORKAR, "That's nothing to do with us. It's all due to cows breaking wind. Oh, and volcanoes."),
                                                END),
                                        steps(me("Never mind."), END))),
                        steps(me("Nothing."), END)),
                END);
    }

    // ================================================================= Bordiss
    void bordiss(Player p, NPC n) {
        BooleanSupplier guard = () -> Native950QuestReach.nearNpc(p, n);
        if (q.at(p, LETTER) && Native950QuestExchange.owns(p, LETTER_ITEM)) {
            start(p, () -> steps(
                    me("I have a letter for you."),
                    box("Brother Bordiss reads the letter with growing anger."),
                    say(BORDISS, "Zamorak's fiery hooves!"),
                    say(ALTHRIC, "Brother Bordiss! Your vow of silence!"),
                    say(BORDISS, "It's Drorkar! First he builds his great Zamorakian smoke-machine, and now he's sent me this letter taunting me about it! That filthy little-"),
                    say(ALTHRIC, "Bordiss! Language!"),
                    say(BORDISS, "Look what he's written! 'My coal-dragon power station is now running at full capacity. You said this could never be done, but I have proved to be the better dwarf.'"),
                    say(BORDISS, "Lies! I didn't say it couldn't be done, I said it shouldn't be done! This power station will be a disaster for dwarves and everyone else."),
                    say(ALTHRIC, "Brother, you are letting Zamorak's anger overtake you. You have been such a pious servant of Saradomin; do not stray from the path now."),
                    say(BORDISS, "I...I am sorry, Brother Althric. I will renew my vow of silence."),
                    say(ALTHRIC, "I am sorry for my brother's outburst. The path of the Saradominist monk is a demanding one and Brother Bordiss is one of our newest acolytes, so I am sure you will forgive him."),
                    perform(() -> {
                        if (q.at(p, LETTER) && Native950QuestExchange.exchange(p, new Item[]{new Item(LETTER_ITEM, 1)}, new Item[0], () -> q.word(p), () -> q.at(p, LETTER), () -> q.set(p, ROSES, 0)))
                            q.publish(p);
                    }),
                    box("The red roses suddenly wilt."),
                    say(ALTHRIC, "Great Saradomin!"),
                    me("What's the matter?"),
                    say(ALTHRIC, "My roses! Look! They're dying!"),
                    perform(() -> q.ensureRoses(p)),
                    END), guard);
            return;
        }
        if (q.at(p, BORDISS_STAGE) || q.at(p, PLANS)) {
            start(p, () -> bordissPlans(p), guard);
            return;
        }
        if (q.stage(p) >= COMPLETE) {
            start(p, () -> steps(say(BORDISS, "Hello again!"),
                    menu("Select an Option", labels("How is the windmill doing?", "Goodbye."),
                            steps(me("How is the windmill doing?"),
                                    say(BORDISS, "Quite well, actually. It looks like my estimates were all correct and the wind here is quite enough to power Nurmof's machine."),
                                    END),
                            steps(me("Goodbye."), END)),
                    END), guard);
        }
    }

    private List<Step> bordissPlans(Player p) {
        if (Native950QuestExchange.owns(p, DWARVEN_KEY) && q.at(p, BORDISS_STAGE)) {
            return steps(me("Is this your key?"), box("You show the key to Bordiss."),
                    say(BORDISS, "Saradomin be praised! That's the key! Where did you find it?"),
                    me("It was in Drorkar's pocket."),
                    say(BORDISS, "Drorkar! Why, that-"),
                    say(ALTHRIC, "Language, brother!"),
                    say(BORDISS, "I'm not a failure. I didn't lose that key: Drorkar stole it!"),
                    say(BORDISS, "You've got to get those plans and give them to Nurmof. I'll pack my things - I'm going back to the Dwarven Mine!"),
                    perform(() -> { if (q.at(p, BORDISS_STAGE)) q.set(p, PLANS, q.questFlags(p) | KEY_STOLEN); }),
                    END);
        }
        return steps(
                me("Nurmof says you made plans for an alternative power station."),
                say(BORDISS, "Gah! I can't keep quiet any more!"),
                say(ALTHRIC, "Brother Bordiss! Your vow!"),
                say(BORDISS, "Yes, I made plans for a different power station. One that wouldn't need replacement dragons and wouldn't create that infernal smoke like Drorkar's Zamorakian-"),
                say(ALTHRIC, "Language, brother!"),
                me("So, what happened to these plans?"),
                say(BORDISS, "The night before I was meant to present the plans, Drorkar and I had some drinks together, but I drank too much."),
                say(BORDISS, "When I woke up the next morning, I had a terrible headache and I couldn't remember what happened the night before. I couldn't find the key to my chest anywhere!"),
                say(BORDISS, "My plans were in the chest and, without the key, I couldn't get at them. I was a failure as a dwarf. So, I came to the Monastery to atone."),
                me("We have to find the plans! The dragon power station will destroy the world, but Nurmof won't consider changing it without the plans."),
                say(BORDISS, "They're still within my chest in the Dwarven Mine, near Drogo's shop. But the chest is warded with magic - there's just no way to open it without the key."),
                say(BORDISS, "If you find the key, get the plans from the chest and show them to Nurmof. When you open the chest, you need to press a hidden catch on the side of the lock or the key won't turn."),
                perform(() -> { if (q.at(p, BORDISS_STAGE)) q.set(p, PLANS, q.questFlags(p)); }),
                END);
    }

    // ================================================================= Althric
    void althric(Player p, NPC n) {
        BooleanSupplier guard = () -> Native950QuestReach.nearNpc(p, n);
        if (q.at(p, ROSES)) {
            start(p, () -> steps(
                    say(ALTHRIC, "My poor red roses! Look at them. They're dying!"),
                    menu("Select an Option", labels("Why are they dying?", "Can I help?", "I don't care about your red roses!"),
                            steps(me("Why are they dying?"),
                                    say(ALTHRIC, "These red roses were imported from a cold northern island. It was already warmer than they're used to and now it's getting so hot that it's too much for them!"),
                                    say(ALTHRIC, "The other roses look like they're safe, for now, but if it keeps on getting hotter I think they might die too."),
                                    END),
                            steps(me("Can I help?"),
                                    say(ALTHRIC, "Could you? Thank you so much!"),
                                    say(ALTHRIC, "If you applied some compost and then watered the roses, they would recover, at least for now."),
                                    END),
                            steps(me("I don't care about your red roses!"),
                                    say(ALTHRIC, "*sniff* May the peace of Saradomin...sniff...go with you brother."), END)),
                    END), guard);
            return;
        }
        start(p, () -> steps(say(ALTHRIC, "Yes, they are. Thank you so much for helping me to save them."), END), guard);
    }

    void rosesCompostHint(Player p) {
        p.sendMessage("You should apply compost to the roses first.");
    }

    void roseCutscene(Player p) {
        BooleanSupplier guard = () -> q.at(p, ROSES) && Native950QuestReach.ready(p);
        start(p, () -> join(
                join(steps(beginScene(p)), held(p, box("The player waters the roses, and they are restored to health."),
                        me("There we go!"),
                        box("Brother Althric, Brother Bordiss and the player turn around as a gnome lands on a parachute."),
                        say(ALTHRIC, "What's that?"),
                        say(BORDISS, "Holy, flaming-"),
                        say(ALTHRIC, "Bordiss! Language!"),
                        say(ARBLENAP, "Where am I? Where's the mountain? How do I get to the mountain?"),
                        say(ALTHRIC, "Um, hello? Welcome to the Monastery of Saradomin."),
                        say(ARBLENAP, "The mountain! How do I get to it?"),
                        say(ALTHRIC, "Just go out of the main doors to the south and then head west-"),
                        say(ARBLENAP, "Thank you! Got to go!"),
                        box("Professor Arblenap walks off. Brother Althric turns to face the player."),
                        say(ALTHRIC, "What an odd little man. Perhaps you should see what he wants."))),
                steps(endSceneStep(p), perform(() -> {
                    if (q.at(p, ROSES)) q.set(p, GNOME, 0);
                    q.clearRoses();
                }), END)), guard);
    }

    // ================================================================= Arblenap
    void arblenap(Player p, NPC n) {
        BooleanSupplier guard = () -> Native950QuestReach.nearNpc(p, n);
        if (q.at(p, GNOME)) {
            start(p, () -> arblenapIntro(p), guard);
            return;
        }
        if (q.at(p, CATCH)) {
            int have = q.babyCount(p);
            if (have > 0) {
                start(p, () -> steps(
                        say(ARBLENAP, "I still can't catch the icefiends. Have you had any luck?"),
                        me(have == 1 ? "I've caught a baby icefiend!" : "I've caught " + have + " baby icefiends!"),
                        perform(() -> deliverIcefiends(p, have)),
                        END), guard);
                return;
            }
            if (!Native950QuestExchange.owns(p, NET)) {
                start(p, () -> steps(say(ARBLENAP, "I still can't catch the icefiends. Have you had any luck?"),
                        me("No, and I lost the net you gave me."),
                        perform(() -> giveNet(p)), END), guard);
                return;
            }
            start(p, () -> steps(say(ARBLENAP, "I still can't catch the icefiends. Have you had any luck?"), me("Not yet."), END), guard);
        }
    }

    private List<Step> arblenapIntro(Player p) {
        return steps(
                say(ARBLENAP, "Hold still!"),
                me("What?"),
                say(ARBLENAP, "Oh! Not you - them!"),
                me("What are you doing?"),
                say(ARBLENAP, "Trying to catch baby icefiends."),
                me("Why are you trying to catch icefiends?"),
                say(ARBLENAP, "Oh! Too hot. Dying."),
                say(ARBLENAP, "Spirit tree told me. Icefiends are already at the limits of their, um, tolerance. For temperature."),
                say(ARBLENAP, "Now it's getting hotter, for some reason. They'll die."),
                say(ARBLENAP, "So, I'm collecting some. Baby ones that is. I'm going to take them to a cold island. Otherwise they go extinct."),
                me("Can I help?"),
                say(ARBLENAP, "I don't know. Can you help?"),
                me("I could help you catch icefiends."),
                say(ARBLENAP, "Oh! Could you? Thank you! I can't seem to catch them on my own."),
                perform(() -> giveNet(p)),
                say(ARBLENAP, "Take this net. Catch four baby icefiends and give them to me."),
                me("Okay."),
                perform(() -> { if (q.at(p, GNOME)) q.set(p, CATCH, 0); }),
                END);
    }

    private void giveNet(Player p) {
        if (Native950QuestExchange.owns(p, NET)) return;
        if (p.getInventory().getFreeSlots() == 0) {
            p.sendMessage("Professor Arblenap tries to give you a net, but you don't have enough room.");
            return;
        }
        Native950QuestExchange.exchange(p, new Item[0], new Item[]{new Item(NET, 1)}, () -> q.word(p),
                () -> (q.at(p, GNOME) || q.at(p, CATCH)) && !Native950QuestExchange.owns(p, NET), () -> {});
    }

    private void deliverIcefiends(Player p, int count) {
        if (!q.at(p, CATCH)) return;
        Item[] cost = new Item[]{new Item(BABY_ITEM, count)};
        int prev = iceDelivered(q.questFlags(p));
        int next = prev + count;
        Runnable commit = () -> {
            if (!q.at(p, CATCH)) return;
            if (next >= 4) avalancheSceneStart(p);
            else q.set(p, CATCH, withIce(q.questFlags(p), next));
        };
        Native950QuestExchange.exchange(p, cost, new Item[0], () -> q.word(p), () -> q.at(p, CATCH), commit);
        if (next < 4 && q.at(p, CATCH)) {
            p.getDialogueManager().startDialogue(new Native950QuestScript(() -> steps(
                    say(ARBLENAP, next == 3 ? "Splendid! Thank you for the help. I think we need just one more."
                            : "Oh, thank you. Could you catch " + (4 - next) + " more? I need to get enough to establish a new population.")),
                    () -> Native950QuestReach.ready(p)));
        }
    }

    private void avalancheSceneStart(Player p) {
        p.getDialogueManager().startDialogue(new Native950QuestScript(() -> join(
                join(steps(beginScene(p)), held(p, box("The screen shakes. An avalanche of snow crashes down the northern slope of Ice Mountain."),
                        say(ARBLENAP, "What was that? Ground shaking. Not good!"),
                        box("The screen shakes again."),
                        say(ARBLENAP, "I, well, um, I think I've got enough icefiends anyway. Got to go!"),
                        box("Professor Arblenap teleports away. Snow falls across the mountain."),
                        me("The avalanche seemed to be centred on the northern end of the mountain. Maybe I should see if it has done any damage there."))),
                steps(endSceneStep(p), perform(() -> q.set(p, ORACLE_STAGE, 0)), END)), () -> q.at(p, CATCH)));
    }

    // ================================================================= Oracle
    void oracle(Player p, NPC n) {
        BooleanSupplier guard = () -> Native950QuestReach.nearNpc(p, n);
        if (q.at(p, ORACLE_STAGE)) {
            start(p, () -> steps(
                    say(ORACLE, "A terrible event! Oracle's tent is gone."),
                    say(ORACLE, "An Oracle without a tent is like a...me without...my tent!"),
                    me("What happened to your tent?"),
                    say(ORACLE, "Ground shakes! Ice moves! Oracle's tent is at the bottom of the mountain."),
                    me("I could fix your tent for you."),
                    say(ORACLE, "In future language, Player is a word meaning kindness."),
                    END), guard);
            return;
        }
        if (q.at(p, REBUILD)) {
            start(p, () -> oracleWarning(p), guard);
        }
    }

    void tentRepaired(Player p) {
        start(p, () -> steps(me("There, that's your tent fixed."), END), () -> true);
    }

    private List<Step> oracleWarning(Player p) {
        return steps(
                say(ORACLE, "You have a noble soul!"),
                say(ORACLE, "Oh! Oh no."),
                me("What's the matter?"),
                say(ORACLE, "The snow! Where has the snow gone?"),
                me("What? It's right here!"),
                say(ORACLE, "No, it's...gone...in the future. There is no ice on Ice Mountain...or the other ice mountains."),
                me("What other ice mountains?"),
                say(ORACLE, "I'm mountains of ice. In...in the water. The sea. I'm mostly underwater. But I melt...I split, and...and then the sea gets hotter, because the ice is gone."),
                me("The sea gets hotter?"),
                say(ORACLE, "Ice reflects? I am a sunbeam. White ice makes me turn around, but dark water lets me in and it rises and rises and the firebird-"),
                me("The firebird? What are you talking about?"),
                say(ORACLE, "My feathers! Extinguished! Island gone beneath the waves. Monks and priests must find another home. Is Varrock a desert?"),
                me("Um...no?"),
                say(ORACLE, "Desert stretches from Varrock to Lumbridge. Crops die. People fight over last food...all dead."),
                say(ORACLE, "Has...has this happened already?"),
                me("No...I think I would have noticed."),
                say(ORACLE, "Then you must stop it!"),
                me("But how?"),
                say(ORACLE, "I...I can't remember. Wait, I see YOU stopped it. Somehow!"),
                me("It must be Drorkar's power station!"),
                say(ORACLE, "Our hunger will exhaust the earth and our waste will exhaust the sky."),
                me("I'm going to go and do something!"),
                say(ORACLE, "Future can still be decided."),
                perform(() -> { if (q.at(p, REBUILD)) q.set(p, CONFRONT, 0); }),
                END);
    }

    // ================================================================= Nurmof
    void nurmof(Player p, NPC n) {
        BooleanSupplier guard = () -> Native950QuestReach.nearNpc(p, n);
        if (q.at(p, PLANS) && Native950QuestExchange.owns(p, PLANS_ITEM)) {
            start(p, () -> nurmofFinale(p), guard);
            return;
        }
        if (q.at(p, NURMOF_STAGE) || (q.at(p, PLANS) && !Native950QuestExchange.owns(p, PLANS_ITEM))) {
            start(p, () -> nurmofShutdown(p), guard);
            return;
        }
        if (q.stage(p) >= COMPLETE) {
            start(p, () -> steps(me("How is the wind power station working out?"),
                    say(NURMOF, "Very well, thank you. I had been worried about supply cutting out when the wind drops, but Bordiss has installed some kind of device to store power for those times."),
                    say(NURMOF, "It's far less smelly than the old power station, too! It almost makes me want to go for a walk on the surface, and few things make an old dwarf like me want to go to the surface!"),
                    END), guard);
        }
    }

    private List<Step> nurmofShutdown(Player p) {
        return steps(
                say(NURMOF, "Greetings and welcome to my pickaxe shop. Do you want to buy my premium quality pickaxes?"),
                me("You've got to shut down the power station!"),
                say(NURMOF, "What? What are you talking about?"),
                me("It's making Ice Mountain heat up! First the monks' flowers died, then the icefiends started melting and then an avalanche ruined the Oracle's tent."),
                say(NURMOF, "Oh dear. Bordiss thought this might happen."),
                me("He did?"),
                say(NURMOF, "Yes. He said he had an idea for a different kind of power source, one that wouldn't cause problems."),
                say(NURMOF, "He never presented it to me, though. I set a date for Bordiss and Drorkar to present their ideas, but Bordiss didn't turn up."),
                me("You've still got to shut down the power station!"),
                say(NURMOF, "I can't shut it down! My business would be destroyed."),
                say(NURMOF, "Without this machine, I can't produce enough pickaxes to meet demand."),
                perform(() -> { if (q.at(p, NURMOF_STAGE)) q.set(p, BORDISS_STAGE, 0); }),
                END);
    }

    private List<Step> nurmofFinale(Player p) {
        String name = p.getDisplayName();
        return join(steps(
                me("I have the plans to the alternative power station here."),
                say(NURMOF, "You do? Let me see them!"),
                box("Nurmof reads through the plans."),
                say(NURMOF, "You know...I think this would actually work."),
                say(NURMOF, "In fact, I'm sure it would! This is brilliant!"),
                beginScene(p)),
                join(held(p, box("Some time later..."),
                        say(DRORKAR, "The wind power station will never work! Windmills are only good for grinding flour!"),
                        box("The wind power station turns above the mine."),
                        say(BORDISS, "Nurmof, the wind power station is attached to your pickaxe machine and both are running smoothly."),
                        say(NURMOF, "Thank you, Bordiss."),
                        say(DRORKAR, "You fools! Don't you see that, um, my power station was staving off a new ice age? Yes! You have doomed yourselves!"),
                        say(NURMOF, "Shut up, Drorkar!"),
                        say(NURMOF, "Go back to Keldagrim and tell your masters not to interfere with us any more."),
                        say(NURMOF, "Thank you, " + name + ". I cannot reward you financially, but I think I have a better reward.")),
                steps(endSceneStep(p), perform(() -> finishQuest(p)), END)));
    }

    private void finishQuest(Player p) {
        if (!q.at(p, PLANS)) return;
        Native950QuestRewards.complete(p, q, PLANS, q.questFlags(p) & KEY_STOLEN, REWARD, () -> Native950QuestReach.ready(p));
        q.onQuestComplete(p);
        if (Native950QuestExchange.owns(p, PLANS_ITEM))
            Native950QuestExchange.exchange(p, new Item[]{new Item(PLANS_ITEM, 1)}, new Item[0], () -> q.word(p), () -> q.at(p, COMPLETE), () -> {});
    }
}
