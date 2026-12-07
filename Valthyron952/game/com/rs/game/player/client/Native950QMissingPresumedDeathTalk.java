package com.rs.game.player.client;

import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.game.player.client.Native950QuestScript.Step;

import java.util.List;
import java.util.function.BooleanSupplier;

import static com.rs.game.player.client.Native950QMissingPresumedDeath.*;
import static com.rs.game.player.client.Native950QuestScript.*;

/** Missing, Presumed Death - Silvarea witnesses, Icthlarin, statue riddles, citadel gods (wiki Quick guide). */
final class Native950QMissingPresumedDeathTalk {
    private final Native950QMissingPresumedDeath q;

    Native950QMissingPresumedDeathTalk(Native950QMissingPresumedDeath q) { this.q = q; }

    private static void start(Player p, java.util.function.Supplier<List<Step>> script, BooleanSupplier guard) {
        p.getDialogueManager().startDialogue(new Native950QuestScript(script, guard));
    }
    private static BooleanSupplier near(Player p, NPC n) { return () -> Native950QuestReach.nearNpc(p, n); }

    // ================================================================= Samwell
    void samwell(Player p, NPC n) {
        BooleanSupplier guard = near(p, n);
        int s = q.stage(p);
        if (s == 0) start(p, () -> samwellStart(p), guard);
        else if (s == STARTED) start(p, () -> samwellScene1(p), guard);
        else if (s == SCENE1) start(p, () -> samwellAfterOdd(p), guard);
        else if (s == WITNESS) start(p, () -> samwellScene2(p), guard);
        else if (s == SCENE2) start(p, () -> steps(
                say(SAMWELL, "Wizard Valina at the Wizards' Tower may know about teleportation and elves."), END), guard);
        else if (s == VALINA) start(p, () -> samwellConclusion(p), guard);
        else if (s == ICTH) start(p, () -> steps(
                say(SAMWELL, "That... cat-god. Help him! My brothers' souls -"), END), guard);
        else if (s == FREED) start(p, () -> samwellFinish(p), guard);
        else if (s >= COMPLETE) start(p, () -> samwellPost(p), guard);
        else start(p, () -> steps(say(SAMWELL, "Have you found who did this?"), END), guard);
    }

    private List<Step> samwellStart(Player p) {
        return steps(
                say(SAMWELL, "Please - my brothers! Slaughtered! Their souls won't leave their bodies!"),
                say(SAMWELL, "I fled. I'm a coward. Will you investigate?"),
                menu("Select an Option", labels("I'll help.", "Not interested."),
                        steps(me("I'll help."),
                                accept(p, KEY, "Missing, Presumed Death",
                                        steps(say(SAMWELL, "Thank you! Take this notebook. Search the crime scene."),
                                                perform(() -> {
                                                    if (!Native950QuestExchange.owns(p, NOTEBOOK) && p.getInventory().hasFreeSlots())
                                                        p.getInventory().addItem(new Item(NOTEBOOK, 1));
                                                }), END),
                                        steps(me("On second thought..."), say(SAMWELL, "Please reconsider."), END))),
                        steps(me("Not interested."), say(SAMWELL, "Then my brothers are lost..."), END)),
                END);
    }

    private List<Step> samwellScene1(Player p) {
        if ((q.questFlags(p) & SCENE1_ALL) != SCENE1_ALL) {
            return steps(say(SAMWELL, "Investigate the northern monk, the plant by the chest, and the tree with the arrow."), END);
        }
        return steps(
                me("I've looked at the scene."),
                say(SAMWELL, "Wounds... a ring... an arrow that isn't elven? Ask the Odd Old Man up the quarry - he lurks."),
                menu("Select an Option", labels("I'll find him.", "Tell me more."),
                        steps(perform(() -> { if (q.at(p, STARTED)) q.advance(p, STARTED, SCENE1); }), END),
                        steps(say(SAMWELL, "He's odd, but he sees everything from that quarry."),
                                perform(() -> { if (q.at(p, STARTED)) q.advance(p, STARTED, SCENE1); }), END)),
                END);
    }

    private List<Step> samwellAfterOdd(Player p) {
        if (!q.flag(p, ODD_DONE)) {
            return steps(say(SAMWELL, "The Odd Old Man is north, up the limestone quarry."), END);
        }
        return steps(
                me("The Odd Old Man saw an elf heading east - and a tall, dark, hooded figure fleeing."),
                say(SAMWELL, "East along the path! Follow the crystals. Find more clues - and that beacon watcher."),
                menu("Select an Option", labels("On it.", "Anything else?"),
                        steps(perform(() -> { if (q.at(p, SCENE1)) q.advance(p, SCENE1, WITNESS); }), END),
                        steps(say(SAMWELL, "Be careful. Whoever did this... isn't finished."),
                                perform(() -> { if (q.at(p, SCENE1)) q.advance(p, SCENE1, WITNESS); }), END)),
                END);
    }

    private List<Step> samwellScene2(Player p) {
        if ((q.questFlags(p) & SCENE2_ALL) != SCENE2_ALL || !q.flag(p, BLAZE_DONE)) {
            return steps(say(SAMWELL, "Follow the crystals east. Investigate the elf, the plant, the clothing, the bench - and speak to Blaze."), END);
        }
        return steps(
                me("There's an elf ranger, a necklace, blue cloth, a mysterious letter - Blaze saw magic and a tall figure."),
                say(SAMWELL, "A letter? Valina at the Wizards' Tower knows Saradominist wizards and teleportation."),
                perform(() -> { if (q.at(p, WITNESS)) q.advance(p, WITNESS, SCENE2); }), END);
    }

    private List<Step> samwellConclusion(Player p) {
        return steps(
                me("Valina says elves wouldn't kill monks, Saradominists wouldn't leave souls trapped, and that letter is an invitation."),
                say(SAMWELL, "Then... who?"),
                menu("Select an Option", labels(
                        "I think somebody else did this.",
                        "A dragon?",
                        "Zamorakians?",
                        "Elves after all?",
                        "I need more time."),
                        steps(me("I think somebody else did this."), act(() -> icthlarinArrive(p))),
                        steps(me("A dragon?"), say(SAMWELL, "No claw marks like that... wait."), act(() -> icthlarinArrive(p))),
                        steps(me("Zamorakians?"), say(SAMWELL, "Perhaps, but the souls..."), act(() -> icthlarinArrive(p))),
                        steps(me("Elves after all?"), say(SAMWELL, "Valina said no..."), act(() -> icthlarinArrive(p))),
                        steps(me("I need more time."), say(SAMWELL, "Hurry."), END)),
                END);
    }

    private List<Step> icthlarinArrive(Player p) {
        return steps(
                say(ICTHLARIN, "Mortal. These souls cannot pass - Death is missing."),
                say(SAMWELL, "A talking... cat?!"),
                say(ICTHLARIN, "I am Icthlarin. Help me find Death - and face what comes."),
                perform(() -> {
                    if (q.at(p, VALINA)) q.advance(p, VALINA, ICTH);
                    q.startWightFight(p);
                }),
                say(ICTHLARIN, "Wights! Sliske's puppets. Fight!"), END);
    }

    private List<Step> samwellFinish(Player p) {
        return steps(
                say(DEATH, "Thank you. The souls of these monks will rest."),
                say(ICTHLARIN, "A new God War comes. The Stone of Jas will draw every blade."),
                say(SAMWELL, "Sliske walks free... but at least my brothers can pass on."),
                say(DEATH, "I will take them. You have done well."),
                perform(() -> Native950QuestRewards.complete(p, q, FREED, q.questFlags(p), REWARD, () -> q.at(p, FREED))),
                END);
    }

    private List<Step> samwellPost(Player p) {
        if (Native950QuestRewards.owed(p, q)) {
            return steps(say(SAMWELL, "Your reward - if you have room."),
                    perform(() -> Native950QuestRewards.claim(p, q, REWARD, () -> true)), END);
        }
        return steps(say(SAMWELL, "Thank you again. May their souls find peace."), END);
    }

    // ================================================================= Odd Old Man
    void odd(Player p, NPC n) {
        BooleanSupplier guard = near(p, n);
        if (q.stage(p) < SCENE1) {
            start(p, () -> steps(say(ODD, "Bones... lovely bones..."), END), guard);
            return;
        }
        if (q.flag(p, ODD_DONE)) {
            start(p, () -> steps(say(ODD, "East. Elf. Tall dark one. That's all."), END), guard);
            return;
        }
        start(p, () -> oddPersuade(p), guard);
    }

    private List<Step> oddPersuade(Player p) {
        return steps(
                say(ODD, "What do you want? I'm busy with... specimens."),
                menu("Select an Option", labels("Ask about the slaughtered monks.", "Never mind."),
                        steps(me("Ask about the slaughtered monks."),
                                say(ODD, "I don't talk to strangers."),
                                menu("Select an Option", labels("Persuade him.", "Leave."),
                                        steps(me("Please - lives are at stake."),
                                                say(ODD, "Hmm..."),
                                                menu("Select an Option", labels("Persuade him.", "Threaten him."),
                                                        steps(me("I'll make it worth your while."),
                                                                say(ODD, "Fine. An elf went east. Then a very tall, dark, hooded figure fled that way too."),
                                                                perform(() -> q.addFlag(p, ODD_DONE)), END),
                                                        steps(me("Talk, or I'll add you to a crime scene."),
                                                                say(ODD, "Alright, alright! Elf east. Tall hooded figure after."),
                                                                perform(() -> q.addFlag(p, ODD_DONE)), END)),
                                                END),
                                        steps(me("Leave."), END)),
                                END),
                        steps(me("Never mind."), END)),
                END);
    }

    // ================================================================= Blaze
    void blaze(Player p, NPC n) {
        BooleanSupplier guard = near(p, n);
        if (q.stage(p) < WITNESS) {
            start(p, () -> steps(say(BLAZE, "Beacon's lit. Nothing to report."), END), guard);
            return;
        }
        if (q.flag(p, BLAZE_DONE)) {
            start(p, () -> steps(say(BLAZE, "Tall figure, flash of magic. That's all I saw."), END), guard);
            return;
        }
        start(p, () -> blazeThreaten(p), guard);
    }

    private List<Step> blazeThreaten(Player p) {
        return steps(
                say(BLAZE, "Busy. Beacon duty."),
                menu("Select an Option", labels("Ask about the murdered elf.", "Never mind."),
                        steps(me("Ask about the murdered elf."),
                                say(BLAZE, "I don't answer to you."),
                                menu("Select an Option", labels("Threaten him.", "Leave."),
                                        steps(me("Talk, or the Temple Knights hear about dereliction."),
                                                say(BLAZE, "Hey now-"),
                                                menu("Select an Option", labels("Threaten him.", "Persuade him."),
                                                        steps(me("Last chance."),
                                                                say(BLAZE, "Fine! A tall figure - magic flash - then the elf was dead. I kept my head down."),
                                                                perform(() -> q.addFlag(p, BLAZE_DONE)), END),
                                                        steps(me("Please - we need witnesses."),
                                                                say(BLAZE, "Alright. Tall hooded one. Magic. Then silence."),
                                                                perform(() -> q.addFlag(p, BLAZE_DONE)), END)),
                                                END),
                                        steps(me("Leave."), END)),
                                END),
                        steps(me("Never mind."), END)),
                END);
    }

    // ================================================================= Valina
    void valina(Player p, NPC n) {
        BooleanSupplier guard = near(p, n);
        if (q.stage(p) < SCENE2) {
            start(p, () -> steps(say(VALINA_NPC, "The tower is busy. Come back later."), END), guard);
            return;
        }
        if (q.flag(p, VALINA_DONE) || q.stage(p) >= VALINA) {
            start(p, () -> steps(say(VALINA_NPC, "Return to Brother Samwell with what you know."), END), guard);
            return;
        }
        start(p, () -> valinaAsk(p), guard);
    }

    private List<Step> valinaAsk(Player p) {
        return steps(
                me("I was told by Brother Samwell that you might be able to help us."),
                say(VALINA_NPC, "About the murders? Ask."),
                menu("Select an Option", labels("Ask about the elves.", "Ask about Saradominist wizards.", "Ask about teleportation."),
                        steps(me("Ask about the elves."),
                                say(VALINA_NPC, "Elves wouldn't slaughter Saradominist monks like that - and they don't leave souls trapped."),
                                act(() -> valinaRest(p))),
                        steps(me("Ask about Saradominist wizards."),
                                say(VALINA_NPC, "No Saradominist would leave souls in agony. That letter isn't our work."),
                                act(() -> valinaRest(p))),
                        steps(me("Ask about teleportation."),
                                say(VALINA_NPC, "That letter describes a destination beyond mortal reach - an invitation of sorts."),
                                act(() -> valinaRest(p)))),
                END);
    }

    private List<Step> valinaRest(Player p) {
        return steps(
                menu("Select an Option", labels("Ask about the elves.", "Ask about Saradominist wizards.", "Ask about teleportation.", "That's enough."),
                        steps(me("Ask about the elves."),
                                say(VALINA_NPC, "Elves wouldn't do this."), act(() -> valinaRest(p))),
                        steps(me("Ask about Saradominist wizards."),
                                say(VALINA_NPC, "Not our order."), act(() -> valinaRest(p))),
                        steps(me("Ask about teleportation."),
                                say(VALINA_NPC, "The letter is an invitation beyond this plane."), act(() -> valinaRest(p))),
                        steps(me("That's enough."),
                                say(VALINA_NPC, "Tell Samwell. Someone else is behind this."),
                                perform(() -> {
                                    q.addFlag(p, VALINA_DONE);
                                    if (q.at(p, SCENE2)) q.advance(p, SCENE2, VALINA);
                                }), END)),
                END);
    }

    // ================================================================= Icthlarin
    void icthlarin(Player p, NPC n) {
        BooleanSupplier guard = near(p, n);
        int s = q.stage(p);
        if (s == ICTH) start(p, () -> icthFight(p), guard);
        else if (s == CITADEL) start(p, () -> icthCitadel(p), guard);
        else if (s == RIDDLES) start(p, () -> icthAscension(p), guard);
        else if (s >= FREED) start(p, () -> steps(
                say(ICTHLARIN, "Death is free. A darker contest has begun."), END), guard);
        else start(p, () -> steps(say(ICTHLARIN, "Find Death."), END), guard);
    }

    private List<Step> icthFight(Player p) {
        if (q.citadel.silvareaWightsAlive(p)) {
            return steps(say(ICTHLARIN, "Defeat the wights! I can only weaken them."),
                    perform(() -> q.startWightFight(p)), END);
        }
        return steps(
                say(ICTHLARIN, "Sliske took Death. This invitation opens his Empyrean Citadel."),
                say(ICTHLARIN, "Stand beside me and open the box when you're ready."),
                menu("Select an Option", labels("I'm ready.", "Not yet."),
                        steps(me("I'm ready."),
                                say(ICTHLARIN, "Open the invitation box."), END),
                        steps(me("Not yet."), say(ICTHLARIN, "Hurry. Souls wait."), END)),
                END);
    }

    private List<Step> icthCitadel(Player p) {
        return steps(
                say(ICTHLARIN, "Sliske's maze. West door, then the windows - reach the northern light chamber."),
                menu("Select an Option", labels("Understood.", "Why are we here?"),
                        steps(me("Understood."), END),
                        steps(me("Why are we here?"),
                                say(ICTHLARIN, "To free Death before Sliske's game consumes the world."), END)),
                END);
    }

    private List<Step> icthAscension(Player p) {
        if (!q.flag(p, FLAME1) || !q.flag(p, FLAME2)) {
            return steps(say(ICTHLARIN, "My shield holds Strisath's fire. Stamp the flames, free Death's cage - then return to me!"), END);
        }
        if (q.stage(p) == RIDDLES) {
            return steps(
                    say(ICTHLARIN, "Death is free! Behind me - now!"),
                    say(DEATH, "The scythe calls. We leave."),
                    perform(() -> {
                        if (q.at(p, RIDDLES)) q.advance(p, RIDDLES, FREED, FLAME1 | FLAME2);
                        p.setNextWorldTile(SAMWELL_TILE);
                        q.citadel.clear(p);
                    }),
                    say(ICTHLARIN, "Speak with Brother Samwell."), END);
        }
        return steps(say(ICTHLARIN, "Go."), END);
    }

    // ================================================================= Death / Sliske / Barrows / Statue
    void death(Player p, NPC n) {
        BooleanSupplier guard = near(p, n);
        if (q.stage(p) == RIDDLES && q.flag(p, FLAME1) && q.flag(p, FLAME2)) {
            start(p, () -> steps(
                    say(DEATH, "The cage yields. Stay close to Icthlarin!"),
                    perform(() -> p.sendMessage("Death is free - speak to Icthlarin.")), END), guard);
        } else {
            start(p, () -> steps(say(DEATH, "..."), END), guard);
        }
    }

    void sliske(Player p, NPC n) {
        start(p, () -> steps(
                say(SLISKE, "Welcome to my little gathering. Kill the most gods - claim the Stone of Jas."),
                say(SLISKE, "Or don't. Watching you fail is entertainment enough."), END),
                near(p, n));
    }

    void barrows(Player p, NPC n) {
        BooleanSupplier guard = near(p, n);
        if (q.stage(p) != RIDDLES || riddle(q.questFlags(p)) < 3) {
            start(p, () -> steps(say(BARROWS, "..."), END), guard);
            return;
        }
        start(p, () -> steps(
                say(BARROWS, "Sliske made us... guests. Enter, if you dare."),
                menu("Select an Option", labels("Enter the main room.", "Not yet."),
                        steps(me("Enter the main room."),
                                perform(() -> {
                                    p.setNextWorldTile(ASCENSION_ROOM);
                                    p.sendMessage("Sliske's ascension chamber.");
                                }),
                                say(SLISKE, "A contest! The Stone of Jas for whoever kills the most gods."),
                                say(SLISKE, "And here - a key. Free Death if you can, while Strisath burns."),
                                perform(() -> p.sendMessage("Stamp out the flames and free Death from his cage.")), END),
                        steps(me("Not yet."), END)),
                END), guard);
    }

    void statue(Player p, NPC n) { statueObject(p); }

    void statueObject(Player p) {
        int s = q.stage(p);
        if (s >= COMPLETE) {
            start(p, () -> statuePost(p), () -> true);
            return;
        }
        if (s < SHADOW) {
            start(p, () -> steps(say(STATUE_NPC, "Solve the shadows first."), END), () -> true);
            return;
        }
        if (s == SHADOW) {
            start(p, () -> statueIntro(p), () -> true);
            return;
        }
        start(p, () -> statueRiddle(p), () -> true);
    }

    private List<Step> statueIntro(Player p) {
        return steps(
                say(STATUE_NPC, "I am the Statue of Death. Solve my riddles - and I give you Death. Or a gift worthy of gods."),
                menu("Select an Option", labels("I'll solve them.", "What do I do?", "Leave."),
                        steps(me("I'll solve them."),
                                perform(() -> { if (q.at(p, SHADOW)) q.advance(p, SHADOW, RIDDLES); }),
                                say(STATUE_NPC, "Search the chests. Place the answer on the plinth."), END),
                        steps(me("What do I do?"),
                                say(STATUE_NPC, "Each riddle's answer lies in a chest. Place it on the answer plinth."),
                                perform(() -> { if (q.at(p, SHADOW)) q.advance(p, SHADOW, RIDDLES); }), END),
                        steps(me("Leave."), END)),
                END);
    }

    private List<Step> statueRiddle(Player p) {
        int r = riddle(q.questFlags(p));
        if (r >= 3) {
            return steps(say(STATUE_NPC, "A little white lie - I never had Death. Take your invitation. Jump the southern drop."),
                    perform(() -> {
                        if (!Native950QuestExchange.owns(p, ASCENSION) && p.getInventory().hasFreeSlots())
                            p.getInventory().addItem(new Item(ASCENSION, 1));
                    }), END);
        }
        String[] riddles = {
                "I can build castles that melt in the rain, but I trickle down as the seconds drain.",
                "I can fall from the sky, but I cannot climb higher. I spring with no legs; I run but don't tire.",
                "Glass can't create me, but stone and steel do. I'm made by the sun, but out of its view..."
        };
        String[] hints = {"Sand - first chest.", "Water - second chest.", "Shadow - second chest again."};
        return steps(say(STATUE_NPC, riddles[r]),
                say(STATUE_NPC, "Hint: " + hints[r]), END);
    }

    private List<Step> statuePost(Player p) {
        List<String> opts = new java.util.ArrayList<String>();
        if (!q.flag(p, CLAIM_ANIMS)) opts.add("Claim death animations.");
        if (!q.flag(p, CLAIM_LAMPS)) opts.add("Claim experience lamps.");
        if (!q.flag(p, CLAIM_AMULETS)) opts.add("Claim Barrows amulets.");
        opts.add("Take shadow mask.");
        opts.add("Leave.");
        String[] labels = opts.toArray(new String[0]);
        @SuppressWarnings("unchecked")
        List<Step>[] branches = new List[labels.length];
        for (int i = 0; i < labels.length; i++) {
            final String lab = labels[i];
            if (lab.startsWith("Claim death")) {
                branches[i] = steps(me(lab),
                        perform(() -> {
                            q.addFlag(p, CLAIM_ANIMS);
                            p.sendMessage("You unlock Death's and Icthlarin's death animations. (Cosmetic unlock message.)");
                        }), END);
            } else if (lab.startsWith("Claim experience")) {
                branches[i] = steps(me(lab), perform(() -> claimLamps(p)), END);
            } else if (lab.startsWith("Claim Barrows")) {
                branches[i] = steps(me(lab), perform(() -> claimAmulets(p)), END);
            } else if (lab.startsWith("Take shadow")) {
                branches[i] = steps(me(lab), perform(() -> {
                    if (!Native950QuestExchange.owns(p, MASK_SHADOW) && p.getInventory().hasFreeSlots()) {
                        p.getInventory().addItem(new Item(MASK_SHADOW, 1));
                        p.sendMessage("You take a Mask of Sliske, Shadow.");
                    } else p.sendMessage("You already have the shadow mask, or need space.");
                }), END);
            } else {
                branches[i] = steps(me(lab), END);
            }
        }
        return steps(say(STATUE_NPC, "Rewards for the living who freed Death."),
                menu("Select an Option", labels, branches), END);
    }

    private void claimLamps(Player p) {
        if (q.flag(p, CLAIM_LAMPS)) { p.sendMessage("You already claimed the lamps."); return; }
        if (p.getInventory().getFreeSlots() < 3) { p.sendMessage("You need 3 free inventory spaces."); return; }
        p.getInventory().addItem(new Item(LAMP_ANY, 1));
        p.getInventory().addItem(new Item(LAMP_HP, 1));
        p.getInventory().addItem(new Item(LAMP_THIEV, 1));
        q.addFlag(p, CLAIM_LAMPS);
        p.sendMessage("The statue gives you three experience lamps.");
    }

    private void claimAmulets(Player p) {
        if (q.flag(p, CLAIM_AMULETS)) { p.sendMessage("You already claimed the amulets."); return; }
        int cmb = Math.max(p.getSkills().getLevelForXp(Skills.ATTACK),
                Math.max(p.getSkills().getLevelForXp(Skills.STRENGTH),
                        Math.max(p.getSkills().getLevelForXp(Skills.DEFENCE),
                                Math.max(p.getSkills().getLevelForXp(Skills.RANGE),
                                        Math.max(p.getSkills().getLevelForXp(Skills.MAGIC),
                                                p.getSkills().getLevelForXp(Skills.HITPOINTS))))));
        // Combat level proxy: require 80 in a combat skill (approximation of combat level 80)
        if (cmb < 80) { p.sendMessage("You need a combat level of at least 80."); return; }
        if (!p.getInventory().hasFreeSlots()) { p.sendMessage("You need inventory space."); return; }
        p.getInventory().addItem(new Item(AMULET, 30));
        q.addFlag(p, CLAIM_AMULETS);
        p.sendMessage("You receive 30 Barrows amulets.");
    }

    // ================================================================= Lamps (choice via retail skill screen)
    void combatLamp(Player p, int slot) {
        if (p.isXpLocked()) { p.sendMessage("Your experience is locked, so the lamp stays unrubbed."); return; }
        int[] combat = {Skills.ATTACK, Skills.STRENGTH, Skills.DEFENCE, Skills.HITPOINTS, Skills.RANGE, Skills.MAGIC};
        java.util.List<Integer> ok = new java.util.ArrayList<Integer>();
        for (int sk : combat) if (p.getSkills().getLevelForXp(sk) >= 1) ok.add(sk);
        if (ok.isEmpty()) return;
        double xp = com.rs.cache.loaders.ItemDefinitions.getItemDefinitions(LAMP_COMBAT).getCSOpcode(58);
        Native950DndSkillChoice.open(p, slot, LAMP_COMBAT, "Choose a skill for " + (int) xp + " XP",
                ok.stream().mapToInt(Integer::intValue).toArray(),
                skill -> q.rubFixed(p, slot, LAMP_COMBAT, skill));
    }

    void anyLamp(Player p, int slot) {
        if (p.isXpLocked()) { p.sendMessage("Your experience is locked, so the lamp stays unrubbed."); return; }
        int min = Math.max(1, com.rs.cache.loaders.ItemDefinitions.getItemDefinitions(LAMP_ANY).getCSOpcode(124));
        java.util.List<Integer> ok = new java.util.ArrayList<Integer>();
        for (int sk = 0; sk < Skills.SKILL_COUNT; sk++)
            if (p.getSkills().getLevelForXp(sk) >= min) ok.add(sk);
        if (ok.isEmpty()) {
            p.sendMessage("You need a level of at least " + min + " in a skill to use this lamp.");
            return;
        }
        double xp = com.rs.cache.loaders.ItemDefinitions.getItemDefinitions(LAMP_ANY).getCSOpcode(58);
        Native950DndSkillChoice.open(p, slot, LAMP_ANY, "Choose a skill for " + (int) xp + " XP",
                ok.stream().mapToInt(Integer::intValue).toArray(),
                skill -> q.rubFixed(p, slot, LAMP_ANY, skill));
    }
}
