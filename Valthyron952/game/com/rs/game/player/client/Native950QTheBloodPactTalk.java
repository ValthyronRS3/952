package com.rs.game.player.client;

import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.client.Native950QuestScript.Step;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.function.Supplier;

import static com.rs.game.player.client.Native950QTheBloodPact.*;
import static com.rs.game.player.client.Native950QuestScript.*;

/**
 * The Blood Pact's conversations, played from <a href="https://runescape.wiki/w/Transcript:The_Blood_Pact">Transcript:The
 * Blood Pact</a> (read 3 Oct 2026) page by page. Stage directions ({@code Qact}: the entrance cutscene's gestures, the
 * arrow that wounds Xenia, a cultist dying or leaving, the fades) are narrated as message boxes where the story needs them;
 * the camera cuts are omitted. The menus that loop back ({@code previous}) are rebuilt on every visit.
 */
final class Native950QTheBloodPactTalk {
    private Native950QTheBloodPactTalk() { }

    // ================================================================= plumbing
    private static void start(Player p, Supplier<List<Step>> script, BooleanSupplier guard) {
        p.getDialogueManager().startDialogue(new Native950QuestScript(script, guard));
    }
    private static BooleanSupplier near(Player p, NPC n) { return () -> Native950QuestReach.nearNpc(p, n, n.getSize() + 2); }
    private static BooleanSupplier below(Player p) { return () -> p.isActive() && !p.hasFinished() && !p.isDead() && Native950QTheBloodPactWorld.dungeon(p); }
    private static BooleanSupplier topside(Player p) { return () -> p.isActive() && !p.hasFinished() && !p.isDead() && Native950QTheBloodPactWorld.surface(p); }
    /** A scene: the world tick neither provokes nor starts another one while it plays. */
    private static void scene(Player p, Supplier<List<Step>> script, BooleanSupplier guard) {
        Native950QTheBloodPactWorld.run(p).scene = true;
        start(p, script, guard);
    }
    private static boolean owns(Player p, int id) { return Native950QuestExchange.owns(p, id); }
    /** Hands {@code amount} of {@code id} over while the row is unchanged; false (nothing moved) otherwise. */
    private static boolean give(Native950QTheBloodPact q, Player p, int id, int amount, BooleanSupplier guard) {
        long word = q.word(p);
        return Native950QuestExchange.exchange(p, new Item[0], new Item[]{new Item(id, amount)}, () -> q.word(p),
                () -> guard.getAsBoolean() && q.word(p) == word, () -> { });
    }
    private static String name(Player p) { return p.getDisplayName(); }

    // ================================================================= the graveyard
    static void graveyard(Native950QTheBloodPact q, Player p, NPC n) {
        BooleanSupplier guard = near(p, n);
        int s = q.stage(p);
        if (s == 0) start(p, () -> offer(q, p), guard);
        else if (s == STARTED) start(p, () -> steps(say(XENIA_GRAVE, "When you're ready, head down into the catacombs and I'll follow.")), guard);
        else if (s == RESCUED) start(p, () -> finaleScript(q, p, guard), guard);
        else if (s == COMPLETE && n.getId() == XENIA_POST) start(p, () -> afterwards(q, p, guard), guard);
    }

    /** "Before accepting the quest". */
    private static List<Step> offer(Native950QTheBloodPact q, Player p) {
        if (!q.at(p, 0)) return steps(END);
        return steps(say(XENIA_GRAVE, "I'm glad you've come by. I need some help."), firstMenu(q, p));
    }
    private static Step firstMenu(Native950QTheBloodPact q, Player p) {
        return menu("Select an Option", labels("What help do you need?", "Who are you?", "How did you know who I am?"),
                steps(say(XENIA_GRAVE, "Some cultists of Zamorak have gone into the catacombs with a prisoner. I don't know what they're planning, but I'm pretty sure it's not a tea party."),
                        say(XENIA_GRAVE, "There are three of them, and I'm not as young as I was the last time I was here. I don't want to go down there without backup."),
                        helpMenu(q, p)),
                join(whoAreYou(), steps(act(() -> steps(firstMenu(q, p))))),
                join(howDidYouKnow(p), steps(act(() -> steps(firstMenu(q, p))))));
    }
    private static Step helpMenu(Native950QTheBloodPact q, Player p) {
        return menu("Select an Option", labels("I'll help you.", "I need to know more before I help you.", "Who are you?", "How did you know who I am?"),
                steps(accept(p, KEY, "The Blood Pact",
                        steps(say(XENIA_GRAVE, "I knew you would!"), say(XENIA_GRAVE, "We've got no time to lose. You head down the stairs, and I'll follow.")),
                        steps(END))),
                steps(say(XENIA_GRAVE, "Very wise. I got into a lot of trouble in my youth by rushing in without knowing a situation."), moreMenu(q, p)),
                join(whoAreYou(), steps(act(() -> steps(helpMenu(q, p))))),
                join(howDidYouKnow(p), steps(act(() -> steps(helpMenu(q, p))))));
    }
    private static Step moreMenu(Native950QTheBloodPact q, Player p) {
        Supplier<List<Step>> again = () -> steps(moreMenu(q, p));
        return menu("Select an Option", labels("Tell me more about these cultists.", "Who did they kidnap?", "What's down there?", "Is there a reward if I help you?", "Enough questions."),
                steps(say(XENIA_GRAVE, "Lumbridge is a Saradominist town, but there will always be some people drawn to worship Zamorak. They must have found some ritual that they think will give them power over other people."), act(again)),
                steps(say(XENIA_GRAVE, "A young woman named Ilona. She had just left Lumbridge to apprentice at the Wizards' Tower."),
                        say(XENIA_GRAVE, "They grabbed her on the road. Without training she didn't have a chance."), act(again)),
                steps(say(XENIA_GRAVE, "The catacombs of Lumbridge Church. The dead of Lumbridge have been buried there since...well, for about forty years now."), act(again)),
                steps(say(XENIA_GRAVE, "The cultists all have weapons, and you'll be able to keep them if we succeed. This adventure will also help to train your combat skills."), act(again)),
                steps(say(XENIA_GRAVE, "So, will you help me, adventurer?"), act(() -> steps(helpMenu(q, p)))));
    }
    private static List<Step> whoAreYou() {
        return steps(say(XENIA_GRAVE, "My name's Xenia. I'm an adventurer."),
                say(XENIA_GRAVE, "I'm one of the old guard, I suppose. I helped found the Champions' Guild, and I've done a fair few quests in my time."),
                say(XENIA_GRAVE, "Now I'm starting to get a bit old for action, which is why I need your help."));
    }
    /** "How did you know who I am?": Legends' Quest (key 75), Vampyre Slayer (key 108), The Restless Ghost (key 76), otherwise. */
    private static List<Step> howDidYouKnow(Player p) {
        return steps(act(() -> {
            if (Native950QuestRegistry.status(p, 75) == 2)
                return steps(say(XENIA_GRAVE, "Who doesn't know who you are? You're a legend even in the Legends' Guild! It's an honour to meet you, " + name(p) + "."));
            if (Native950QuestRegistry.status(p, 108) == 2)
                return steps(say(XENIA_GRAVE, "Old Doctor Harlow told me about you. I hear you've taken up his vampyre-slaying mantle and finally put Count Draynor down. Good job."));
            if (Native950QuestRegistry.status(p, 76) == 2)
                return steps(say(XENIA_GRAVE, "Father Aereck told me it was you who put that old ghost in the graveyard here to rest. You sound like you're quite the adventurer."));
            return steps(say(XENIA_GRAVE, "Oh, I have my ways. I get the feeling that you're one to watch; you could be quite the hero some day."));
        }));
    }

    /** "Entering the catacombs / Before accepting the quest". */
    static void hey(Native950QTheBloodPact q, Player p) {
        start(p, () -> steps(say(XENIA_GRAVE, "Hey! I want to talk to you!")), () -> p.isActive() && !p.hasFinished());
    }

    // ================================================================= the dungeon scenes
    /** "Upon entering the catacombs": the cultists take Ilona away; Kayle stays to guard the door (stage 10 -> 12). */
    static void entranceScene(Native950QTheBloodPact q, Player p) {
        if (!q.at(p, STARTED)) return;
        scene(p, () -> steps(
                box("The cultists take Ilona, who is tied up, deeper into the catacombs. Kayle stops for a moment."),
                say(REESE_SCENE, "Come on, Kayle! We don't have forever."),
                say(KAYLE_SCENE, "Look, Reese; are you sure about this? There must be some other way we can..."),
                say(REESE_SCENE, "We made a blood pact, Kayle! The three of us are in this all the way."),
                say(KAYLE_SCENE, "Yes, but..."),
                say(CAITLIN_SCENE, "Do we have to take this idiot?"),
                say(REESE_SCENE, "Yes! The blood pact! You read the book!"),
                say(ILONA_SCENE, "Let me go! I didn't make any blood pact with-"),
                say(REESE_SCENE, "Shut up!"),
                say(REESE_SCENE, "Kayle, you stay here. Guard the door."),
                say(REESE_SCENE, "You, come on."),
                perform(() -> { if (q.at(p, STARTED)) q.set(p, ENTERED, 0); }),
                box("Xenia enters the catacombs behind you."),
                say(XENIA_BELOW, "Looks like there's a guard in the room ahead. I think we should be able to overpower him. Speak to me if you have any questions.")),
                below(p));
    }

    /** "Upon moving forward": Kayle's arrow wounds Xenia (stage 12 -> 14); the melee advice by what the player carries. */
    static void struck(Native950QTheBloodPact q, Player p) {
        if (!q.at(p, ENTERED)) return;
        q.set(p, STRUCK, 0);
        BooleanSupplier guard = below(p);
        scene(p, () -> {
            List<Step> out = steps(box("As you lead Xenia towards Kayle, he fires an arrow. You duck, and the arrow strikes Xenia."));
            boolean melee = carriesStyle(p, Native950CombatStyles.MELEE, false);
            if (!melee && p.getInventory().hasFreeSlots() && give(q, p, BRONZE_DAGGER, 1, guard)) {
                out.add(item(BRONZE_DAGGER, "Xenia gives you a bronze dagger."));
                out.add(say(XENIA_BELOW, "You'll need a weapon. Equip this bronze dagger, then talk to me again."));
                return out;
            }
            out.add(say(XENIA_BELOW, "Ah...<br>It looks like I'm too old for this after all. You'll have to do the rest without me."));
            out.add(say(XENIA_BELOW, "I'll follow you, but I'll stay out of combat. Return to me if you're wounded. I have some food to share."));
            if (melee) out.add(say(XENIA_BELOW, "The first cultist is using a ranged weapon, so you should attack him with your melee weapon."));
            else {
                out.add(say(XENIA_BELOW, "The first cultist is using a ranged weapon, so you should attack him with your melee weapon.<br>I see you don't have one..."));
                out.add(box("Your inventory is full. If you need a weapon, speak to Xenia again when you have dropped, destroyed or banked some of your items."));
                out.add(say(XENIA_BELOW, "Wield a melee weapon, then either run straight at him or make your way around the room so that he can't get a clear shot."));
            }
            out.add(meleeMenu(p));
            return out;
        }, guard);
    }

    /** "Upon descending the stairs": Reese and Ilona; the player's answer; Reese attacks (stage 30 -> 34). */
    static void reeseIntro(Native950QTheBloodPact q, Player p) {
        if (!q.at(p, CAITLIN_DONE)) return;
        int mercy = mercy(q.questFlags(p));
        String third = mercy == 2 ? "I let both the others live. This doesn't have to end in violence."
                : mercy == 1 ? "I'm the one who defeated your lackeys. Think you can do better?" : "I'm the one who killed your lackeys. Think you can do better?";
        Step fight = perform(() -> { if (q.at(p, CAITLIN_DONE)) q.set(p, REESE_FIGHT, q.questFlags(p)); });
        List<Step> tomb = steps(say(REESE, "This will be your tomb, adventurer. The blood pact will prevail!"), fight);
        List<Step> weak = steps(say(REESE, "They were weak. Zamorak will turn his face from them - but he will smile on me when I offer him your blood!"), fight);
        scene(p, () -> steps(say(REESE, "The potion is complete. Where are they? The whole group should be present."),
                say(ILONA_TIED, "Let me go, you-"),
                say(REESE, "Shut up!"),
                say(REESE, "Who are you? What are you doing here?"),
                menu("Select an Option", labels("My name's " + name(p) + ". I'm an adventurer.", "I'm " + name(p) + ". Don't worry, Ilona, I'm here to rescue you.", third,
                                "I'm your worst nightmare, Zamorakian scum!"),
                        tomb,
                        steps(say(ILONA_TIED, "Thank Saradomin! He's insane! He's going to kill me!"),
                                say(REESE, "Maybe you can take her place as the sacrifice, adventurer. Stand and fight!"), fight),
                        weak, tomb)), below(p));
    }

    /** "Attempting to go downstairs with no magic weapon equipped or in backpack". */
    static void downstairs(Native950QTheBloodPact q, Player p, WorldObject stairs, WorldTile to) {
        BooleanSupplier guard = () -> Native950QuestReach.beside(p, stairs);
        start(p, () -> steps(say(XENIA_BELOW, "The last cultist is a melee fighter, so you should prepare to cast a magic spell before you attack him. Come back here and I can help you."),
                menu("Select an Option", labels("Go downstairs anyway.", "Stay where you are."),
                        steps(act(() -> { p.getDialogueManager().finishDialogue(); Native950QTheBloodPactWorld.climb(p, to); return steps(END); })),
                        steps(END))), guard);
    }

    // ================================================================= Xenia below ground
    static void xenia(Native950QTheBloodPact q, Player p, NPC n) {
        BooleanSupplier guard = near(p, n);
        start(p, () -> xeniaScript(q, p, guard), guard);
    }
    private static List<Step> xeniaScript(Native950QTheBloodPact q, Player p, BooleanSupplier guard) {
        int s = q.stage(p), flags = q.questFlags(p);
        switch (s) {
            case ENTERED:
                return steps(say(XENIA_BELOW, "There's a guard in the room ahead. Together we should be able to take him out."), plainMenu());
            case STRUCK:
                if (!carriesStyle(p, Native950CombatStyles.MELEE, false) && p.getInventory().hasFreeSlots())
                    return steps(act(() -> give(q, p, BRONZE_DAGGER, 1, guard)
                            ? steps(item(BRONZE_DAGGER, "Xenia gives you a bronze dagger."), say(XENIA_BELOW, "You'll need a weapon. Equip this bronze dagger, then talk to me again."))
                            : steps(END)));
                return join(wounded(q, p, guard), steps(say(XENIA_BELOW, "The first cultist is using a ranged weapon. You should wield a melee weapon to be most effective against him."), meleeMenu(p)));
            case KAYLE_BEATEN:
                return join(wounded(q, p, guard), steps(say(XENIA_BELOW, "The first cultist is defeated, but not dead. I'll leave it up to you how to deal with him."), meleeMenu(p)));
            case KAYLE_DONE: {
                String line = wielding(p, CHARGEBOW) ? "You're holding the bow right. You should be able to attack the second cultist without any trouble."
                        : carriesStyle(p, Native950CombatStyles.RANGED, true) ? "I see you've brought your own ranged weapon. I'll assume you know how to use it!"
                        : p.getInventory().containsItem(CHARGEBOW, 1) ? "You'll need to equip the bow before you can attack the second cultist."
                        : "You'll need to pick up the bow and equip it before you can attack the second cultist.";
                return join(wounded(q, p, guard), steps(say(XENIA_BELOW, line), rangedMenu(p)));
            }
            case CAITLIN_BEATEN:
                return join(wounded(q, p, guard), steps(say(XENIA_BELOW, "I think you'll need to get across to the other gallery. There should be a winch that opens the gates so you can walk across."), rangedMenu(p)));
            case GATES_OPEN:
                return join(wounded(q, p, guard), steps(say(XENIA_BELOW, "You'll need to deal with the second cultist. You should be able to get to the other side of the gallery now that you've opened the gate."), rangedMenu(p)));
            case CAITLIN_DONE: {
                List<Step> out = join(wounded(q, p, guard), steps(say(XENIA_BELOW, "To cast combat spells, you need a magic weapon, and the correct runes to power that spell.")));
                if (wielding(p, STAFF)) out.add(say(XENIA_BELOW, "You're holding the staff correctly. You're all set to head downstairs and attack the last cultist using Air Strike."));
                else if (carriesStyle(p, Native950CombatStyles.MAGIC, true)) out.add(say(XENIA_BELOW, "I see you've brought your own magic weapon. I'll assume you know how to use it!"));
                else if (p.getInventory().containsItem(STAFF, 1)) out.add(say(XENIA_BELOW, "You should wield the cultist's staff. It'll provide air runes for the Air Strike spell."));
                out.add(magicMenu(p));
                return out;
            }
            case REESE_FIGHT: case REESE_BEATEN:
                return join(wounded(q, p, guard), steps(say(XENIA_BELOW, "If you've defeated the last cultist, you'll need to decide how to deal with him. Once you've done that, release the prisoner and we can get out of here."), magicMenu(p)));
            case REESE_DEAD:
                return steps(say(XENIA_BELOW, "You've defeated the last cultist, but you still need to untie their prisoner. She's downstairs."));
            default:
                return steps(END);
        }
    }
    /** "After Xenia has been struck": her food for a wounded player (lightly: below full life points; badly: half or less). */
    private static List<Step> wounded(Native950QTheBloodPact q, Player p, BooleanSupplier guard) {
        List<Step> out = steps(say(XENIA_BELOW, "I'll follow you, but I'll stay out of combat. Return to me if you're wounded. I have some food to share."));
        int hp = p.getHitpoints(), max = p.getMaxHitpoints();
        if (hp >= max) return out;
        boolean badly = hp * 2 <= max, food = carryingFood(p);
        if (food) { out.add(say(XENIA_BELOW, badly ? "You're badly wounded! You should eat some of the food you're carrying." : "You're lightly wounded. You should eat some of the food you're carrying.")); return out; }
        out.add(say(XENIA_BELOW, badly ? "You're badly wounded! Eat some food, quickly..." : "You're lightly wounded. Here, have some food..."));
        int amount = badly ? 4 : 1;
        out.add(act(() -> give(q, p, COOKED_MEAT, amount, guard)
                ? steps(box(badly ? "Xenia gives you 4 pieces of cooked meat. Eat food to heal yourself." : "Xenia gives you a piece of cooked meat. Eat food to heal yourself."))
                : null));
        return out;
    }
    private static List<Step> bloodPact() {
        return steps(say(XENIA_BELOW, "It's something Zamorakian cults do sometimes; a way of swearing loyalty to their leader."),
                say(XENIA_BELOW, "A blood pact doesn't have real magical power, but that kind of thing can have great power over a person if they believe strongly enough."));
    }
    private static Step alright() {
        return say(XENIA_BELOW, "Don't worry about me. I've survived worse wounds than this. I'm going to hang back from combat, but I'll be here to give you advice if you need it. I'm sure you can beat these cultists on your own.");
    }
    /** "Upon entering": the plan of attack, the blood pact, or get on with it. */
    private static Step plainMenu() {
        Supplier<List<Step>> again = () -> steps(plainMenu());
        return menu("Select an Option", labels("What's the plan of attack?", "What's a blood pact?", "Let's get on with this."),
                steps(say(XENIA_BELOW, "It looks like the cultist has a bow. The best way to deal with someone with a ranged weapon is to get close to them and attack with melee."), act(again)),
                join(bloodPact(), steps(act(again))), steps(END));
    }
    /** Anchor "tellmemore". */
    private static Step meleeMenu(Player p) {
        Supplier<List<Step>> again = () -> steps(meleeMenu(p));
        return menu("Select an Option", labels("Tell me more about melee combat.", "What's a blood pact?", "Are you going to be alright?", "I can handle this."),
                steps(say(XENIA_BELOW, "There's not much to tell. Just run up and attack. You don't even need a weapon - you can use your fists."),
                        say(XENIA_BELOW, "Melee combat is strong against rangers. Avoid magic users, though."), act(again)),
                join(bloodPact(), steps(act(again))), steps(alright(), act(again)), steps(END));
    }
    /** Anchor "tellmemore2". */
    private static Step rangedMenu(Player p) {
        Supplier<List<Step>> again = () -> steps(rangedMenu(p));
        return menu("Select an Option", labels("Tell me more about ranged combat.", "What's a blood pact?", "Are you going to be alright?", "I can handle this."),
                steps(say(XENIA_BELOW, "In order to use ranged combat, you'll need to wield a ranged weapon."),
                        say(XENIA_BELOW, "For most weapons you'll also need ammunition, but if you use a chargebow you'll always be able to fire low power magical arrows."),
                        say(XENIA_BELOW, "After that it's easy; just attack your enemy."),
                        say(XENIA_BELOW, "Ranged combat is good against magic users. It's not so good against melee fighters, since projectiles have trouble getting through heavy armour."), act(again)),
                join(bloodPact(), steps(act(again))), steps(alright(), act(again)), steps(END));
    }
    /** Anchor "tellmemore3". */
    private static Step magicMenu(Player p) {
        Supplier<List<Step>> again = () -> steps(magicMenu(p));
        return menu("Select an Option", labels("Tell me more about magic.", "What's a blood pact?", "Who was Dragith Nurn?", "Are you going to be alright?", "I can handle this."),
                steps(say(XENIA_BELOW, "Magic is based on runes. The runes contain magical power, and you can cast spells by combining them in specific ways."),
                        say(XENIA_BELOW, "It's like cooking: the runes are ingredients, and a spell is a recipe."),
                        say(XENIA_BELOW, "Most combat spells only require elemental runes. A simple spell like Air Strike uses air runes, while Water Strike needs air runes and water runes."),
                        say(XENIA_BELOW, "Some magical staves act as an infinite supply of a certain type of rune. For example, casting Air Strike normally requires an air rune, but if you're holding an Air staff you can cast it for free."),
                        say(XENIA_BELOW, "Magic is very useful against melee fighters. Watch out for rangers, though; arrows go straight through mage robes."), act(again)),
                join(bloodPact(), steps(act(again))),
                steps(say(XENIA_BELOW, "Dragith Nurn? I was hoping he wouldn't come into this."),
                        say(XENIA_BELOW, "Listen...I met Dragith Nurn once. I was just starting out as an adventurer, and he was an old man. I discovered his secret..."), act(again)),
                steps(alright(), act(again)), steps(END));
    }

    // ================================================================= the cultists
    /** "Talking to Kayle" (stage 16): questions, his death or his release; the chargebow is left on the floor (stage 20). */
    static void kayle(Native950QTheBloodPact q, Player p, NPC n) {
        if (!q.at(p, KAYLE_BEATEN)) return;
        BooleanSupplier guard = near(p, n);
        WorldTile where = new WorldTile(n);
        start(p, () -> steps(say(KAYLE_DOWN, "Are - are you going to kill me?"), kayleMenu(q, p, where)), guard);
    }
    private static Step kayleMenu(Native950QTheBloodPact q, Player p, WorldTile where) {
        return menu("Select an Option", labels("I have some questions.", "Yes. Now die!", "No. Just give me your stuff and get out of here."),
                steps(say(KAYLE_DOWN, "Y-yes! I'll tell you anything!"), kayleQuestions(q, p, where)),
                kayleFate(q, p, where, false), kayleFate(q, p, where, true));
    }
    private static Step kayleQuestions(Native950QTheBloodPact q, Player p, WorldTile where) {
        Supplier<List<Step>> again = () -> steps(kayleQuestions(q, p, where));
        List<Step> enough = steps(say(KAYLE_DOWN, "Are - are you going to kill me now?"), act(() -> steps(kayleMenu(q, p, where))));
        return menu("Select an Option", labels("Who are you?", "Who are the others?", "What were you planning to do down here?", "Enough questions."),
                steps(kayleWho(), act(again)), join(kayleOthers(), steps(act(again))),
                steps(say(KAYLE_DOWN, "I - I don't really know! Honestly!"),
                        say(KAYLE_DOWN, "Listen...Reese used to be an acolyte at the church here. He discovered something about these catacombs; I don't know what. Something about how they were built, I think."),
                        say(KAYLE_DOWN, "Caitlin was a student at the Wizards' Tower. She found something too, in the ruins of the old tower, from back when Zamorakian wizards used it."),
                        say(KAYLE_DOWN, "Caitlin and Reese put what they'd found together. They said they'd discovered a ritual they could perform, something that could give them power over life and death."),
                        say(KAYLE_DOWN, "We made a blood pact, the three of us. So that we'd be in it together, whatever happened."),
                        say(KAYLE_DOWN, "Then we kidnapped Ilona. She was another apprentice from the Wizards' Tower, someone Caitlin had known there."),
                        say(KAYLE_DOWN, "Reese and Caitlin are going down there to perform the ritual. I don't - I don't know what it involves."),
                        kaylePlan(q, p, where)),
                enough);
    }
    private static Step kaylePlan(Native950QTheBloodPact q, Player p, WorldTile where) {
        Supplier<List<Step>> again = () -> steps(kaylePlan(q, p, where));
        return menu("Select an Option", labels("And you just went along with this?", "Who are you?", "Who are the others?", "Enough questions."),
                steps(say(KAYLE_DOWN, "The blood pact! We'd made a blood pact, and Reese said that bound me to him. It meant I had to do anything he said. He...he said he could curse me."), act(again)),
                steps(kayleWho(), act(again)), join(kayleOthers(), steps(act(again))),
                steps(say(KAYLE_DOWN, "Are - are you going to kill me now?"), act(() -> steps(kayleMenu(q, p, where)))));
    }
    private static Step kayleWho() { return say(KAYLE_DOWN, "I- My name's Kayle. I'm a ranger. Well, I'd been practising the chargebow... I guess I wasn't as good as I'd thought."); }
    private static List<Step> kayleOthers() {
        return steps(say(KAYLE_DOWN, "Reese is the leader. All this, the blood pact, it was his idea. He doesn't know magic but he's a strong fighter."),
                say(KAYLE_DOWN, "Caitlin is a wizard. She was a student at the Wizards' Tower, but she left. She wanted to study dark magic."));
    }
    private static List<Step> kayleFate(Native950QTheBloodPact q, Player p, WorldTile where, boolean spare) {
        return steps(act(() -> {
                    if (!q.advance(p, KAYLE_BEATEN, KAYLE_DONE, spare ? KAYLE_SPARED : 0)) return steps(END);
                    Native950QuestGroundItems.ensurePrivate(p, CHARGEBOW, where);
                    Native950QTheBloodPactWorld.xeniaApproaches(q, p);
                    return null;
                }),
                box(spare ? "Kayle stands up and leaves the catacombs, leaving his chargebow on the floor." : "Kayle dies, leaving his chargebow on the floor."),
                say(XENIA_BELOW, spare ? "I don't think that cultist will be any more trouble. I'm glad you didn't have to kill him."
                        : "It's a pity you had to kill that man...but I'm not questioning your judgment."),
                say(XENIA_BELOW, "I think the second cultist was using magic. You should use a ranged weapon to defeat magic-users. Ask me if you need any help."));
    }

    /** "After defeating Caitlin": Xenia's word about the winch. */
    static void caitlinDefeated(Native950QTheBloodPact q, Player p) {
        start(p, () -> steps(say(XENIA_BELOW, "Well done! You'll need to open the gates to reach the other gallery. There should be a winch nearby.")), below(p));
    }
    /** "Talking to Caitlin" (stages 24/26): questions, her death or her release; the staff is left on the floor (stage 30). */
    static void caitlin(Native950QTheBloodPact q, Player p, NPC n) {
        int s = q.stage(p);
        if (!q.valid(p) || s != CAITLIN_BEATEN && s != GATES_OPEN) return;
        BooleanSupplier guard = near(p, n);
        WorldTile where = new WorldTile(n);
        start(p, () -> steps(say(CAITLIN_DOWN, "What are you waiting for? Finish me!"), caitlinMenu(q, p, where)), guard);
    }
    private static Step caitlinMenu(Native950QTheBloodPact q, Player p, WorldTile where) {
        return menu("Select an Option", labels("I have some questions.", "Time for you to die!", "I'm not killing you. Just give me your stuff and get out of here."),
                steps(say(CAITLIN_DOWN, "What?"), caitlinQuestions(q, p, where)),
                caitlinFate(q, p, where, false), caitlinFate(q, p, where, true));
    }
    private static Step caitlinQuestions(Native950QTheBloodPact q, Player p, WorldTile where) {
        Supplier<List<Step>> again = () -> steps(caitlinQuestions(q, p, where));
        boolean kayleSpared = q.flag(p, KAYLE_SPARED);
        return menu("Select an Option", labels("Who are you?", "Who are the others?", "What were you planning to do down here?", "Enough questions."),
                steps(say(CAITLIN_DOWN, "I am the wizard Caitlin."), act(again)),
                steps(say(CAITLIN_DOWN, "Reese used to be an acolyte at Lumbridge Church. He and I came up with this whole idea."),
                        say(CAITLIN_DOWN, kayleSpared ? "Kayle's just some idiot Reese roped into helping us. I heard you let him go. It's more than he deserved. He's useless."
                                : "Kayle was just some idiot Reese roped into helping us. I heard you killed him and I can't say I mind. If I'd had my way we'd have used him as the sacrifice."),
                        act(again)),
                steps(say(CAITLIN_DOWN, "Idiot hero! You don't even know what this place is, do you?"),
                        say(CAITLIN_DOWN, "This is the tomb of Dragith Nurn!"),
                        say(CAITLIN_DOWN, "Dragith Nurn was a necromancer. He lived in Lumbridge decades ago."),
                        say(CAITLIN_DOWN, "He kept his necromancy secret. Everyone thought he was just a wealthy nobleman and wizard. He paid for these catacombs to be built, and he's interred here in a special tomb."),
                        say(CAITLIN_DOWN, "Reese was an acolyte here at the church. He learned that Dragith Nurn was buried here."),
                        say(CAITLIN_DOWN, "I was a student at the Wizards' Tower. In the library, I discovered a note left by Dragith Nurn."),
                        say(CAITLIN_DOWN, "The body of a necromancer contains powerful magic. We learned we could perform a ritual on his tomb to unlock the secrets of his work."),
                        say(CAITLIN_DOWN, "We would have gained mastery over life and death!"), act(again)),
                steps(say(CAITLIN_DOWN, "All right. Now finish me!"), act(() -> steps(caitlinMenu(q, p, where)))));
    }
    private static List<Step> caitlinFate(Native950QTheBloodPact q, Player p, WorldTile where, boolean spare) {
        return steps(act(() -> {
                    int s = q.stage(p);
                    if (s != CAITLIN_BEATEN && s != GATES_OPEN || !q.advance(p, s, CAITLIN_DONE, spare ? CAITLIN_SPARED : 0)) return steps(END);
                    Native950QuestGroundItems.ensurePrivate(p, STAFF, where);
                    Native950QTheBloodPactWorld.xeniaApproaches(q, p);
                    return null;
                }),
                box(spare ? "Caitlin stands up and leaves the catacombs, leaving her staff on the floor." : "Caitlin dies, leaving her staff on the floor."),
                say(XENIA_BELOW, spare ? "The second cultist came past me on her way out. I don't think she'll be any more trouble. I'm glad you didn't have to kill her."
                        : "I heard you killed the second cultist. It's a pity it had to come to that...but I'm not questioning your judgment."),
                say(XENIA_BELOW, "I think the third cultist was a swordsman. Magic is the best thing to use against melee fighters. Speak to me if you need any help."));
    }

    /** "Talking to Reese" (stage 38): questions, his death or his poison; the fake tomb breaks (stage 42). */
    static void reese(Native950QTheBloodPact q, Player p, NPC n) {
        if (!q.at(p, REESE_BEATEN)) return;
        BooleanSupplier guard = near(p, n);
        WorldTile where = new WorldTile(n);
        start(p, () -> steps(say(REESE_DOWN, "You've beaten me, adventurer."), say(REESE_DOWN, "Now strike the final blow! End the blood pact in this tomb."), reeseMenu(q, p, where)), guard);
    }
    private static Step reeseMenu(Native950QTheBloodPact q, Player p, WorldTile where) {
        return menu("Select an Option", labels("I have some questions.", "Time for you to die!", "I'm not killing you. Give me your stuff and get out of here."),
                steps(say(REESE_DOWN, "Ask your questions."), reeseQuestions(q, p, where)),
                reeseFate(q, p, where, false),
                join(steps(say(REESE_DOWN, "No! There must be a death! The blood pact must be complete!")), reeseFate(q, p, where, true)));
    }
    private static Step reeseQuestions(Native950QTheBloodPact q, Player p, WorldTile where) {
        Supplier<List<Step>> again = () -> steps(reeseQuestions(q, p, where));
        return menu("Select an Option", labels("Who are you?", "Who were the others?", "What were you planning to do down here?", "Enough questions."),
                steps(say(REESE_DOWN, "I am Reese! Warrior of Zamorak and leader of the blood pact!"), act(again)),
                steps(say(REESE_DOWN, "Faithful servants of Zamorak! He is the god of chaos and destruction. We bound ourselves to his service!"), act(again)),
                steps(say(REESE_DOWN, "End Saradomin's dominance over Lumbridge! The tyrant god shall fall."),
                        say(REESE_DOWN, "With the blood pact, and the power of the tomb of Dragith Nurn, we would send an army of the dead to claim this town for Zamorak!"), act(again)),
                steps(say(REESE_DOWN, "Then finish me! End the blood pact in this tomb."), act(() -> steps(reeseMenu(q, p, where)))));
    }
    /**
     * Reese's death. The transcript names no weapon left behind; Reese's sword and off-hand sword are reward items Xenia
     * retrieves when they are missing, so they are left on his tile like the other cultists' weapons.
     */
    private static List<Step> reeseFate(Native950QTheBloodPact q, Player p, WorldTile where, boolean spare) {
        return steps(act(() -> {
                    if (!q.advance(p, REESE_BEATEN, REESE_DEAD, spare ? REESE_SPARED : 0)) return steps(END);
                    Native950QuestGroundItems.ensurePrivate(p, SWORD, where);
                    Native950QuestGroundItems.ensurePrivate(p, OFFHAND, where);
                    return null;
                }),
                box(spare ? "Reese drinks a poisonous potion, and dies. The fake tomb of Dragith Nurn breaks, revealing stairs to the last level of the catacombs."
                        : "Reese dies. The fake tomb of Dragith Nurn breaks, revealing stairs to the last level of the catacombs."),
                say(ILONA_TIED, "Help! Untie me so we can get out of here!"));
    }

    // ================================================================= Ilona and the finale
    /** "Untie Ilona": back to the surface with her (stage 42 -> 55); the finale plays there. */
    static void untie(Native950QTheBloodPact q, Player p, NPC n) {
        if (!q.valid(p) || q.stage(p) < REESE_DEAD) { p.sendMessage("<col=eb2f2f>You'll need to deal with Reese first.</col>"); return; }
        BooleanSupplier guard = near(p, n);
        start(p, () -> steps(menu("Are you ready to return to the surface?", labels("Yes, rescue Ilona.", "No."),
                steps(act(() -> {
                    if (!q.advance(p, REESE_DEAD, RESCUED, 0)) return steps(END);
                    p.getDialogueManager().finishDialogue();
                    Native950QTheBloodPactWorld.clear(q, p);
                    Native950QTheBloodPactWorld.run(p).finale = true;
                    p.sendMessage("You untie Ilona and lead her out of the catacombs.");
                    Native950QTheBloodPactWorld.climb(p, RESCUE_TILE);
                    return steps(END);
                })),
                steps(END))), guard);
    }
    /** "At the entrance of the catacombs": opened by the world tick once the player stands at the surface. */
    static void finale(Native950QTheBloodPact q, Player p) {
        start(p, () -> finaleScript(q, p, topside(p)), topside(p));
    }
    private static List<Step> finaleScript(Native950QTheBloodPact q, Player p, BooleanSupplier guard) {
        if (!q.at(p, RESCUED)) return steps(END);
        List<Step> out = steps(say(ILONA, "Thank the gods. We're out.<br>I thought I was going to die down there."),
                say(ILONA, "You saved my life, whoever you are. Thank you."),
                say(XENIA_GRAVE, "Well, adventurer, it looks like you have prevailed. You should keep the cultists' weapons as a reward."));
        out.add(act(() -> missingWeapons(q, p, guard, "I took the liberty of retrieving the weapons you missed.", XENIA_GRAVE, "Xenia")));
        out.add(say(XENIA_GRAVE, "Is there anything you want to ask before you go to seek out new adventures?"));
        out.add(rewardMenu(q, p, guard));
        return out;
    }
    /** The cultists' weapons this player owns nowhere: handed over while there is room; the transcript's boxes otherwise. */
    private static List<Step> missingWeapons(Native950QTheBloodPact q, Player p, BooleanSupplier guard, String opening, int speaker, String giver) {
        List<Integer> missing = new ArrayList<>();
        for (int i = 0; i < WEAPONS.length; i++) if (!owns(p, WEAPONS[i])) missing.add(i);
        if (missing.isEmpty()) return null;
        List<Step> out = steps(say(speaker, opening));
        int unpaid = 0;
        for (int i : missing) {
            if (p.getInventory().getFreeSlots() > 0 && give(q, p, WEAPONS[i], 1, guard)) out.add(item(WEAPONS[i], giver + " gives you " + WEAPON_NAMES[i] + "."));
            else unpaid++;
        }
        if (unpaid == 1) out.add(box("You don't have room in your inventory to receive your last reward. Speak to " + giver + " again when you have dropped, destroyed or banked some of your items."));
        else if (unpaid > 1) out.add(box("You don't have room in your inventory to receive " + unpaid + " of your rewards. Speak to " + giver + " again when you have dropped, destroyed or banked some of your items."));
        return out;
    }
    private static Step rewardMenu(Native950QTheBloodPact q, Player p, BooleanSupplier guard) {
        Supplier<List<Step>> again = () -> steps(rewardMenu(q, p, guard));
        return menu("Select an Option", labels("I'm ready for my reward.", "What should I do now?", "You weren't really wounded, were you?", "What will happen in the catacombs now?"),
                steps(act(() -> {
                    if (!q.at(p, RESCUED)) return steps(END);
                    if (!p.getInventory().hasFreeSlots())
                        return steps(say(XENIA_GRAVE, "I want to give you an experience lamp. Speak to me again when you have space to take it."));
                    return steps(say(XENIA_GRAVE, "Farewell, adventurer."), box("Ilona departs."), act(() -> {
                        Native950QuestRewards.complete(p, q, RESCUED, q.questFlags(p), REWARD, guard);
                        return steps(END);
                    }));
                })),
                steps(say(XENIA_GRAVE, "The cultists' ritual opened up the lower level of the catacombs, which is swarming with undead creatures. If you want to practice your combat skills, you could go down there."),
                        say(XENIA_GRAVE, "Alternatively, if you explore the world I'm sure you'll find other quests you can do."), act(again)),
                join(woundedTruth(again), steps()),
                join(happen(), steps(act(again))));
    }
    /** Anchor "wounded". */
    private static List<Step> woundedTruth(Supplier<List<Step>> back) {
        return steps(say(XENIA_GRAVE, "Very perceptive, adventurer."),
                say(XENIA_GRAVE, "I was wounded, but not as badly as I looked. I took the opportunity to see how you would fare."),
                testMenu(back));
    }
    private static Step testMenu(Supplier<List<Step>> back) {
        Supplier<List<Step>> again = () -> steps(testMenu(back));
        return menu("Select an Option", labels("You risked that woman's life for the sake of a test?", "You risked my life for the sake of a test?", "So how did I do?", "Back to my other questions..."),
                steps(say(XENIA_GRAVE, "I was prepared to step in and rescue her if you failed. You are more than capable."),
                        say(XENIA_GRAVE, "The world needs heroes. I was a hero, once, but I'm not getting any younger. I need to make sure the new generation has its own heroes."), act(again)),
                steps(say(XENIA_GRAVE, "You're a born adventurer. I can practically smell it on you. People like you have a habit of coming back from things that would kill an ordinary person."), act(again)),
                steps(say(XENIA_GRAVE, "Very well indeed. You're a hero. You're exactly the sort of person the world needs. I'm glad I met you."), act(again)),
                steps(act(back)));
    }
    /** Anchor "happen". */
    private static List<Step> happen() {
        return steps(say(XENIA_GRAVE, "Reese managed to complete the ritual with his own death. He's opened the staircase to the nest of undead creatures in the lower level of the catacombs, which is swarming with undead."),
                say(XENIA_GRAVE, "Without a necromancer to control them, the creatures won't leave the tomb. I'll warn Father Aereck not to let people go down there."),
                say(XENIA_GRAVE, "You're an adventurer, though. If you want to, you can venture into the tomb and fight the creatures."));
    }

    // ================================================================= after the quest
    /** "Talking to Xenia, before Heart of Stone": an owed or lost (unrubbed) lamp first, then her questions. */
    private static List<Step> afterwards(Native950QTheBloodPact q, Player p, BooleanSupplier guard) {
        List<Step> out = steps();
        out.add(act(() -> {
            if (Native950QuestRewards.owed(p, q)) {
                if (!p.getInventory().hasFreeSlots()) return steps(say(XENIA_POST, "I want to give you an experience lamp. Speak to me again when you have space to take it."));
                return Native950QuestRewards.claim(p, q, REWARD, guard) ? steps(item(LAMP, "Xenia gives you a combat experience lamp.")) : null;
            }
            if (q.flag(p, LAMP_RUBBED) || owns(p, LAMP)) return null;
            if (!p.getInventory().hasFreeSlots()) return steps(say(XENIA_POST, "I want to give you an experience lamp. Speak to me again when you have space to take it."));
            return give(q, p, LAMP, 1, guard) ? steps(item(LAMP, "Xenia gives you a combat experience lamp.")) : null;
        }));
        out.add(say(XENIA_POST, "Hello again, adventurer."));
        out.add(act(() -> steps(postMenu(q, p, guard))));
        return out;
    }
    private static Step postMenu(Native950QTheBloodPact q, Player p, BooleanSupplier guard) {
        boolean lost = false;
        for (int id : WEAPONS) if (!owns(p, id)) lost = true;
        List<Step> question = steps(postQuestions(q, p, guard));
        List<Step> go = steps(act(() -> !owns(p, LAMP) && !q.flag(p, LAMP_RUBBED) && !p.getInventory().hasFreeSlots()
                ? steps(say(XENIA_POST, "I want to give you an experience lamp. Speak to me again when you have space to take it."))
                : steps(say(XENIA_POST, "Farewell, adventurer."))));
        if (!lost) return menu("Choose an option:", labels("I've got a question about my adventure in the catacombs...", "I think I'll go now."), question, go);
        List<Step> weapons = steps(act(() -> {
            if (!p.getInventory().hasFreeSlots())
                return steps(say(XENIA_POST, "Yes, one of my contacts in the Champions' Guild found them and returned them to me."),
                        say(XENIA_POST, "Speak to me again when you have some free inventory space."));
            return missingWeapons(q, p, guard, "Yes, one of my contacts in the Champions' Guild found them and returned them to me.", XENIA_POST, "Xenia");
        }));
        return menu("Choose an option:", labels("I've got a question about my adventure in the catacombs...", "I've lost some of the cultists' weapons.", "I think I'll go now."),
                question, weapons, go);
    }
    private static Step postQuestions(Native950QTheBloodPact q, Player p, BooleanSupplier guard) {
        Supplier<List<Step>> again = () -> steps(postQuestions(q, p, guard));
        return menu("Select an Option", labels("You weren't really wounded, were you?", "What will happen in the catacombs now?", "What is a blood pact?", "Who was Dragith Nurn?", "I think I'll go now."),
                woundedTruth(again),
                join(happen(), steps(act(again))),
                steps(say(XENIA_POST, "It's something Zamorakian cults do sometimes; a way of swearing loyalty to their leader."),
                        say(XENIA_POST, "A blood pact doesn't have real magical power, but that kind of thing can have great power over a person if they believe strongly enough."), act(again)),
                steps(say(XENIA_POST, "Dragith Nurn was a wizard. He studied at the Wizards' Tower, but he also studied the dark art, necromancy, on his own."),
                        say(XENIA_POST, "He had a secret magical workshop beneath Lumbridge. He would steal bodies from the graveyard and perform experiments on them."),
                        say(XENIA_POST, "Necromancy was like an addiction for him. When I met him he was very troubled; very conflicted. I convinced him to put an end to it all."),
                        say(XENIA_POST, "He couldn't destroy all the undead he had created - not permanently - so he trapped them all in the lower level of his workshop and sealed it off. He converted the upper level into these catacombs."),
                        say(XENIA_POST, "Everyone thinks Dragith Nurn is buried here in this tomb, but he isn't. He built the tomb to hide the entrance to the lower level."),
                        say(XENIA_POST, "Dragith Nurn is still down there. He knew that when he died he would rise again as a monster, so he sealed himself in with his creatures."), act(again)),
                steps(say(XENIA_POST, "Farewell, adventurer.")));
    }

    /** "At the Wizard's Tower": Wizard Ilona's studies follow the cultists' fates (both of the first two spared: stun and bind). */
    static void wizardIlona(Native950QTheBloodPact q, Player p, NPC n) {
        BooleanSupplier guard = near(p, n);
        start(p, () -> steps(say(WIZARD_ILONA, "Adventurer! It's good to see you again!"), ilonaMenu(q, p, true)), guard);
    }
    private static Step ilonaMenu(Native950QTheBloodPact q, Player p, boolean first) {
        boolean spared = mercy(q.questFlags(p)) == 2;
        List<Step> how = steps(say(WIZARD_ILONA, "I passed my apprenticeship! I'm a wizard now."),
                say(WIZARD_ILONA, spared ? "I'm studying stun and bind spells. If I get into a fight again, I want to be able to disable enemies without killing them, like you did with those cultists."
                        : "I'm studying elemental battle spells. I'm not a violent person, but...after you had to kill those cultists to rescue me, it made me realise I have to be able to defend myself."));
        if (!first) return menu("Select an Option", labels("Ilona! How are you doing?", "I should go."), how, steps(END));
        return menu("Select an Option", labels("Ilona! How are you doing?", "Sorry, who are you?"), how,
                steps(say(WIZARD_ILONA, "You don't remember me? I suppose you must rescue lots of girls from evil cultists. I can't expect you to remember them all."),
                        act(() -> steps(ilonaMenu(q, p, false)))));
    }

    /** "Rubbing the Combat XP lamp": 100 XP in Attack, Defence, Strength, Ranged and Magic; the lamp is used up. */
    static void rub(Native950QTheBloodPact q, Player p, int slot) {
        Item held = p.getInventory().getItem(slot);
        if (held == null || held.getId() != LAMP) return;
        start(p, () -> steps(menu("Rub lamp?", labels("Gain <col=ff0000>100</col> Attack, Defence, Strength, Ranged and Magic XP.", "Cancel."),
                steps(act(() -> {
                    long word = q.word(p);
                    boolean complete = q.valid(p) && q.stage(p) == COMPLETE;
                    int flags = q.flags(p);
                    if (p.isXpLocked()) { p.sendMessage("Your experience is locked."); return steps(END); }
                    if (!Native950QuestExchange.exchangeSlot(p, slot, LAMP, new Item[0], () -> q.word(p), () -> q.word(p) == word,
                            () -> { if (complete) q.set(p, COMPLETE, flags | LAMP_RUBBED); for (int skill : LAMP_SKILLS) p.getSkills().addXp(skill, LAMP_XP); }))
                        return steps(END);
                    return steps(item(LAMP, "You meditate on your experiences in the Lumbridge Catacombs. You receive 100 XP in each of Attack, Defence, Strength, Ranged and Magic skills."));
                })),
                steps(END))), () -> p.isActive() && !p.hasFinished());
    }
}
