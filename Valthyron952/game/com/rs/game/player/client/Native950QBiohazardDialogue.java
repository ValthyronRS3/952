package com.rs.game.player.client;

import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BooleanSupplier;

import static com.rs.game.player.client.Native950QBiohazard.*;
import static com.rs.game.player.client.Native950QuestScript.*;

/**
 * Biohazard's conversations, in the order and wording of the RS3 wiki's Transcript:Biohazard (read 3 Oct 2026), plus the
 * NPC transcripts it defers to (Transcript:Omart, Transcript:King Lathas, Transcript:Nurse Sarah, Transcript:Mourner,
 * Transcript:Guard (Combat Training Camp)). Every page re-checks its guard (reach to the NPC, or the door the conversation
 * belongs to) and every action re-checks its own exact stage before anything moves, so a stale, replayed or walked-away
 * answer changes nothing.
 */
final class Native950QBiohazardDialogue {
    private static final String SELECT = "Select an option";
    private final Native950QBiohazard q;

    Native950QBiohazardDialogue(Native950QBiohazard quest) { this.q = quest; }

    private int s(Player p) { return q.valid(p) ? q.stage(p) : -1; }
    private int f(Player p) { return q.valid(p) ? q.questFlags(p) : 0; }
    private static boolean vialStage(int s) { return s == SAMPLES || s == PAPER; }
    static int shiftOf(int npcId) {
        switch (npcId) {
            case CHANCY: case CHANCY_VARROCK: return CHANCY_SHIFT;
            case DA_VINCI: case DA_VINCI_VARROCK: return DA_VINCI_SHIFT;
            default: return HOPS_SHIFT;
        }
    }
    /** The vial each errand boy can carry without losing it (RS3 wiki Biohazard "Foresight" table). */
    static int rightVial(int npcId) {
        switch (npcId) {
            case CHANCY: case CHANCY_VARROCK: return CARRY_HONEY;
            case DA_VINCI: case DA_VINCI_VARROCK: return CARRY_ETHENEA;
            default: return CARRY_BROLINE;
        }
    }

    // ================================================================================================ claims
    /** The stages each NPC has lines for (cheap, side-effect free). Before and after them the NPC's own owner answers. */
    boolean claims(Player p, NPC n) {
        int s = s(p);
        if (s < 0) return false; // a malformed row: the NPCs' ordinary conversations
        switch (n.getId()) {
            case ELENA: return homeElena(n) && (s == 0 ? Native950QuestRegistry.status(p, PLAGUE_CITY) == 2 : s < COMPLETE);
            case JERICO: return s >= STARTED && s < COMPLETE;
            case OMART: return true;                                       // no transcript row: this quest owns his lines (Transcript:Omart)
            case KILRON: return s >= CROSSED && Native950QuestRegistry.status(p, PLAGUES_END) != 2;
            case NURSE_SARAH: return true;                                 // this quest's own Talk-to form (Transcript:Nurse Sarah)
            case HQ_MOURNER: return hqMourner(n);
            case CHEMIST: return s == SAMPLES && Native950QuestExchange.ordinaryHeld(p, PLAGUE_SAMPLE, 1) || s == PAPER;
            case CHANCY: case DA_VINCI: case HOPS: return vialStage(s);
            case CHANCY_VARROCK: case DA_VINCI_VARROCK: case HOPS_VARROCK: return vialStage(s) && carried(f(p), shiftOf(n.getId())) != CARRY_NONE;
            case GUIDORS_WIFE: case GUIDOR: return s >= SAMPLES;
            case KING_LATHAS: return s == LATHAS || s == COMPLETE && Native950QuestRegistry.status(p, UNDERGROUND_PASS) == 0;
            default: return false;
        }
    }

    void open(Player p, NPC n) {
        BooleanSupplier guard = () -> Native950QuestReach.nearNpc(p, n);
        p.getDialogueManager().startDialogue(new Native950QuestScript(() -> script(p, n), guard));
    }

    private List<Step> script(Player p, NPC n) {
        if (!claims(p, n)) return null;
        switch (n.getId()) {
            case ELENA: return elena(p, n);
            case JERICO: return jerico(p);
            case OMART: return omart(p, n);
            case KILRON: return kilron(p, n);
            case NURSE_SARAH: return nurse(p);
            case HQ_MOURNER: return mourner(p, n);
            case CHEMIST: return chemist(p, n);
            case CHANCY: case DA_VINCI: case HOPS: return errandBoy(p, n);
            case CHANCY_VARROCK: case DA_VINCI_VARROCK: case HOPS_VARROCK: return inn(p, n);
            case GUIDORS_WIFE: return wife(p);
            case GUIDOR: return guidor(p, n);
            case KING_LATHAS: return lathas(p, n);
            default: return null;
        }
    }

    // ================================================================================================ Elena
    private List<Step> elena(Player p, NPC n) {
        final int e = ELENA;
        int s = q.stage(p);
        switch (s) {
            case 0: return steps(me("Good day to you, Elena."), say(e, "You too, thanks for freeing me."), say(e, "It's just a shame the mourners confiscated my equipment."),
                    me("What did they take?"),
                    say(e, "My distillator, I can't test any plague samples without it. They're holding it in the mourner quarters in West Ardougne."),
                    say(e, "I must somehow retrieve that distillator if I am to find a cure for this awful affliction."),
                    accept(p, KEY, "Biohazard",
                            steps(me("I'll try to retrieve it for you."),
                                    say(e, "I was hoping you would say that. Unfortunately they discovered the tunnel and filled it in. We need another way over the wall."),
                                    me("Any ideas?"),
                                    say(e, "My father's friend Jerico is in communication with West Ardougne. He might be able to help us, he lives next to the chapel.")),
                            steps(me("Well, good luck."), say(e, "Thanks traveller."))));
            case STARTED: return steps(me("Hello Elena."), say(e, "Hello brave adventurer. Any luck finding my distillator?"), me("No, I'm afraid not."),
                    say(e, "Speak to Jerico, he will help you to cross the wall. He lives next to the chapel."));
            case JERICO_TOLD: case FED: return steps(me("Hello Elena, I've spoken to Jerico."), say(e, "Was he able to help?"),
                    me("He has two friends who will help me cross the wall, but first I need to distract the watch tower."), say(e, "Hmm, could be tricky."));
            case RELEASED: return steps(me("Elena: I've distracted the guards at the watch tower."),
                    say(e, "Yes, I saw. Quickly meet with Jerico's friends and cross the wall before the pigeons fly off."));
            case CROSSED: case POISONED: return steps(me("Hello again."), say(e, "You're back, did you find the distillator?"), me("I'm afraid not."),
                    say(e, "I can't test the samples without the distillator. Please don't give up until you find it."));
            case FOUND: return Native950QuestExchange.ordinaryHeld(p, DISTILLATOR, 1) ? distillator(p, n)
                    : steps(say(e, "So, have you managed to retrieve my distillator?"), me("I'm afraid not."), say(e, "Oh, you haven't... People may be dying even as we speak."));
            case SAMPLES: case PAPER: return backAgain(p, n);
            case ANALYSED: return steps(say(e, "You're back! So what did Guidor say?"), me("Nothing."), say(e, "What?"), me("He said that there is no plague."),
                    say(e, "So what, this thing has all been a big hoax?"), me("Or maybe we're about to uncover something huge."),
                    say(e, "Then I think this thing may be bigger than both of us."), me("What do you mean?"),
                    say(e, "I mean you need to go right to the top... You need to see the King of East Ardougne!"),
                    perform(() -> { if (q.at(p, ANALYSED)) q.set(p, LATHAS, 0); }));
            default: return steps(me("Hello Elena."), say(e, "You must go see King Lathas immediately!"));
        }
    }

    /** Transcript "Returning the Distillator" (stage 7 -> 8): the distillator for three vials and the plague sample, one exchange. */
    private List<Step> distillator(Player p, NPC n) {
        final int e = ELENA;
        return steps(say(e, "So, have you managed to retrieve my distillator?"), me("Yes, here it is!"),
                say(e, "You have? That's great! Now can you pass me those reaction agents please?"),
                box("You hand Elena the distillator and an assortment of vials."), me("Those look pretty fancy."),
                say(e, "Well, yes and no. The liquid honey isn't worth much, but the others are. Especially this colourless ethenea. Be careful with the sulphuric broline, it's highly poisonous."),
                me("You're not kidding, I can smell it from here!"), box("Elena puts the agents through the distillator."),
                say(e, "I don't understand... the touch paper hasn't changed colour at all... You'll need to go and see my old mentor Guidor. He lives in Varrock. Take these vials and this sample to him."),
                act(() -> {
                    boolean given = Native950QuestExchange.exchange(p, new Item[]{new Item(DISTILLATOR, 1)},
                            new Item[]{new Item(LIQUID_HONEY, 1), new Item(ETHENEA, 1), new Item(SULPHURIC_BROLINE, 1), new Item(PLAGUE_SAMPLE, 1)}, () -> q.word(p),
                            () -> Native950QuestReach.nearNpc(p, n) && q.at(p, FOUND), () -> q.set(p, SAMPLES, 0));
                    if (!given) { noRoom(p, 3); return steps(END); } // four items for the distillator's slot
                    return null;
                }),
                box("Elena gives you three vials and a sample in a tin container."),
                say(e, "But first you'll need some more touch paper. Go and see the chemist in Rimmington."),
                say(e, "Just don't get into any fights, and be careful who you speak to."),
                say(e, "Those vials are fragile, and plague carriers don't tend to be too popular."));
    }

    /** Transcript "Speaking to Elena again" (stages 8-9): the replacement menu. */
    private List<Step> backAgain(Player p, NPC n) {
        final int e = ELENA;
        return steps(say(e, "What are you doing back here?"),
                menu(SELECT, labels("I just find it hard to say goodbye sometimes.", "I'm afraid I've lost some of the stuff that you gave me...", "I've forgotten what I need to do."),
                        steps(me("I just find it hard to say goodbye sometimes."), say(e, "Yes... I have feelings for you too... Now get back to work!")),
                        steps(me("I'm afraid I've lost some of the stuff that you gave me..."), say(e, "That's alright, I've got plenty."),
                                act(() -> replace(p, n))),
                        steps(me("I've forgotten what I need to do."),
                                say(e, "Go to Rimmington and get some touch paper from the chemist. Use his errand boys to smuggle the vials into Varrock. Then collect the samples and take them to Guidor, my old mentor."),
                                me("Ok, I'll get to it."))));
    }

    /**
     * "Elena replaces your items": every vial and the sample the player no longer owns (backpack, worn, bank) and no
     * errand boy is carrying, in one exchange. APPROXIMATED: with nothing missing the listing is skipped (the transcript
     * quotes only the replacing case).
     */
    List<Step> replace(Player p, NPC n) {
        int s = q.stage(p), flags = q.questFlags(p);
        if (!vialStage(s)) return steps(END);
        List<Item> missing = new ArrayList<>();
        for (int vial = CARRY_ETHENEA; vial <= CARRY_BROLINE; vial++) {
            int id = VIAL_OF[vial];
            boolean carried = carried(flags, CHANCY_SHIFT) == vial || carried(flags, DA_VINCI_SHIFT) == vial || carried(flags, HOPS_SHIFT) == vial;
            if (!carried && !Native950QuestExchange.owns(p, id)) missing.add(new Item(id, 1));
        }
        if (!Native950QuestExchange.owns(p, PLAGUE_SAMPLE)) missing.add(new Item(PLAGUE_SAMPLE, 1));
        if (missing.isEmpty()) return steps(me("Great, I'll be on my way."));
        Item[] given = missing.toArray(new Item[0]);
        boolean done = Native950QuestExchange.exchange(p, new Item[0], given, () -> q.word(p),
                () -> Native950QuestReach.nearNpc(p, n) && q.at(p, s) && q.questFlags(p) == flags, () -> { });
        if (!done) { noRoom(p); return steps(END); }
        return steps(box("Elena replaces your items."),
                say(ELENA, "Ok, so that's your colourless Ethenea... Some highly toxic sulphuric broline... And some bog-standard liquid honey..."),
                me("Great, I'll be on my way."));
    }

    // ================================================================================================ Jerico
    private List<Step> jerico(Player p) {
        final int j = JERICO;
        int s = q.stage(p);
        if (s == STARTED) return steps(me("Hello Jerico."), say(j, "Hello, I've been expecting you. Elena tells me you need to cross the wall."), me("That's right."),
                say(j, "My messenger pigeons help me communicate with friends over the wall."),
                say(j, "I have arranged for two friends to aid you with a rope ladder. Omart is waiting for you at the south end of the wall."),
                say(j, "But be careful, if the mourners catch you the punishment will be severe."), me("Thanks Jerico."),
                perform(() -> { if (q.at(p, STARTED)) q.set(p, JERICO_TOLD, 0); }));
        if (s == JERICO_TOLD || s == FED) return steps(me("Hello Jerico, I need someway to distract the watch tower, any ideas?"), say(j, "Hmmm. Nothing springs to mind."),
                menu(SELECT, labels("Maybe you could shout and scream, and call them away?", "Maybe I could use your messenger pigeons to distract them?",
                                "Maybe if I'm really quiet they won't notice me?", "I can't think of anything either."),
                        steps(me("Maybe you could shout and scream, and call them away?"), say(j, "So they chase after me?"), me("Yes. How quickly can you run?"),
                                say(j, "No. I don't like this idea.")),
                        steps(me("Maybe I could use your messenger pigeons to distract them?"),
                                say(j, "You might have some luck with that idea. The pigeons are around the back of my house if you want to try that."),
                                me("Ok, maybe I'll give it a go.")),
                        steps(me("Maybe if I'm really quiet they won't notice me?"), say(j, "And what stops them seeing you?"), me("Well... perhaps I wait till nightfall?"),
                                say(j, "There's no time for that.")),
                        steps(me("I can't think of anything either."), say(j, "That's too bad."))));
        if (s == RELEASED) return steps(me("Hello there."), say(j, "The guards are distracted by the birds, you must go now, quickly traveller."));
        return steps(me("Hello again Jerico."), say(j, "So you've returned traveller. Did you get what you wanted?"), me("Not yet."),
                say(j, "Omart will be waiting by the wall, in case you need to cross again."));
    }

    /** Transcript "Searching cupboard": bird feed while the quest needs it, once (none in the backpack or the bank). */
    void searchCupboard(Player p, WorldObject o) {
        if (!Native950QuestReach.beside(p, o)) return;
        BooleanSupplier guard = () -> Native950QuestReach.beside(p, o);
        p.getDialogueManager().startDialogue(new Native950QuestScript(() -> {
            List<Step> out = steps(item(BIRD_FEED, "The cupboard is full of birdfeed."));
            int s = s(p);
            if (s < STARTED || s >= COMPLETE) return out;
            if (p.getInventory().getNumberOf(BIRD_FEED) > 0) { out.add(me("I don't need any more birdfeed.")); return out; }
            if (Native950QuestExchange.owns(p, BIRD_FEED)) { out.add(me("I shouldn't take any more of Jerico's birdfeed - I've already got enough in the bank.")); return out; }
            out.add(act(() -> {
                boolean given = Native950QuestExchange.exchange(p, new Item[0], new Item[]{new Item(BIRD_FEED, 1)}, () -> q.word(p),
                        () -> guard.getAsBoolean() && q.valid(p) && q.stage(p) == s && !Native950QuestExchange.owns(p, BIRD_FEED), () -> { });
                if (!given) { noRoom(p); return steps(END); }
                return null;
            }));
            out.add(me("Mmm, birdfeed! Now what could I do with that?"));
            return out;
        }, guard));
    }

    // ================================================================================================ the watchtower
    /** Transcript "Talking to mourners or investigating the watchtower fence". */
    void investigateFence(Player p, WorldObject o) {
        if (!Native950QBiohazard.atFence(p, o)) return;
        final int m = WATCHTOWER_MOURNER;
        int s = s(p);
        String after = s >= FED && s < COMPLETE ? "Looks sturdy." : "You wonder if you could use something on the fence to distract the guards.";
        p.getDialogueManager().startDialogue(new Native950QuestScript(() -> steps(say(m, "Keep away civilian."), me("What's it to you?"),
                say(m, "This tower's here for your protection."), perform(() -> p.sendMessage(after))), () -> Native950QBiohazard.atFence(p, o)));
    }

    // ================================================================================================ Omart and Kilron
    private List<Step> omart(Player p, NPC n) {
        final int o = OMART;
        int s = q.stage(p);
        if (Native950QuestRegistry.status(p, PLAGUES_END) == 2)
            return steps(say(o, "Looks like you won't be needing the rope ladder any more, adventurer. I heard it was you who started the revolution and freed West Ardougne!"));
        switch (s) {
            case JERICO_TOLD: case FED: return steps(me("Omart, Jerico said you might be able to help me."),
                    say(o, "He informed me of your problem traveller. I would be glad to help, I have a rope ladder and my associate, Kilron, is waiting on the other side."),
                    me("Good stuff."), say(o, "Unfortunately we can't risk it with the watch tower so close. So first we need to distract the guards in the tower."),
                    me("How?"), say(o, "Try asking Jerico, if he's not too busy with his pigeons. I'll be waiting here for you."));
            case RELEASED: return steps(say(o, "Well done, the guards are having real trouble with those birds. You must go now traveller, it's your only chance."),
                    box("Omart calls to his associate."), say(o, "Kilron!"), box("He throws one end of the rope ladder over the wall."), say(o, "You must go now traveller."),
                    menu(SELECT, labels("Ok, lets do it.", "I'll be back soon."), join(steps(me("Ok, lets do it.")), climb(p, n, true)), backSoon()));
            case COMPLETE: return steps(me("Hello Omart."),
                    say(o, "Hello Adventurer. I'm afraid it's too risky to use the ladder again, but I believe that Edmond's working on another tunnel."));
            default:
                if (s >= CROSSED) return steps(me("Hello Omart."), say(o, "Hello traveller. The guards are still distracted if you wish to cross the wall."),
                        menu(SELECT, labels("Ok, let's do it.", "I'll be back soon."), join(steps(me("Ok, let's do it.")), climb(p, n, true)), backSoon()));
                return steps(me("Hello there."), say(o, "Hello."), me("How are you?"), say(o, "Fine thanks."));
        }
    }
    private static List<Step> backSoon() { return steps(me("I'll be back soon."), say(OMART, "Don't take too long, those mourners will soon be rid of those birds.")); }

    private List<Step> kilron(Player p, NPC n) {
        final int k = KILRON;
        return steps(me("Hello Kilron."), say(k, "Hello traveller. Do you need to go back over?"),
                menu(SELECT, labels("Not yet Kilron.", "Yes I do."),
                        steps(me("Not yet Kilron."), say(k, "Okay, just give me the word.")),
                        join(steps(me("Yes I do."), say(k, "Okay, quickly now!")), climb(p, n, false))));
    }

    /**
     * Transcript: "You climb up the rope ladder..." "and drop down on the other side." The player lands beside Kilron
     * (west) or Omart (east); the first crossing is the stage 4 -> 5 transition. APPROXIMATED: the rope ladder that
     * appears on the wall is a scene object the 950 map does not place; the climb is a short move with these two lines.
     */
    private List<Step> climb(Player p, NPC n, boolean west) {
        return steps(box("You climb up the rope ladder..."), box("and drop down on the other side."),
                act(() -> {
                    int s = s(p);
                    boolean entitled = west ? s == RELEASED || s >= CROSSED && s < COMPLETE : s >= CROSSED && Native950QuestRegistry.status(p, PLAGUES_END) != 2;
                    if (!entitled || !Native950QuestReach.ready(p) || !Native950QuestReach.nearNpc(p, n)) return steps(END);
                    if (west && s == RELEASED) q.set(p, CROSSED, 0);
                    p.useStairs(-1, new WorldTile(west ? KILRON_SIDE : OMART_SIDE), 0, 1);
                    return steps(END);
                }));
    }

    // ================================================================================================ West Ardougne
    private List<Step> nurse(Player p) {
        final int n = NURSE_SARAH;
        int s = q.stage(p);
        if (Native950QuestRegistry.status(p, PLAGUES_END) == 2)
            return steps(say(n, "The plague itself was a fake, but the image of West Ardougne as a plague city wasn't too far from the truth. Malnutrition, poor sanitation... it's no wonder these people aren't healthy. Now that we can get in and out again, people are getting healthier, but it'll be a long time before West Ardougne is really a nice place to live."));
        if (s >= STARTED && s <= CROSSED) return steps(me("Hello nurse."), say(n, "I don't know how much longer I can cope here."), me("What? Is the plague getting to you?"),
                say(n, "No, strangely enough the people here don't seem to be affected. It's just the awful living conditions that is making people ill."),
                me("I was under the impression that everyone here was affected."), say(n, "Me too, but that doesn't seem to be the case."));
        if (s == POISONED || s == FOUND) return steps(me("Hello nurse."),
                say(n, "Oh hello there. I'm afraid I can't stop and talk, a group of mourners have become ill with food poisoning. I need to go over and see what I can do."),
                me("Hmmm, strange that!"));
        return steps(me("Hello there."), say(n, "Hello my dear, how are you feeling?"), me("I'm ok thanks."), say(n, "Well in that case I'd better get back to work. Take care."), me("You too."));
    }

    /** Transcript "Speaking to a mourner on the first floor": only to a doctor; every answer gives the player away and the mourner attacks. */
    private List<Step> mourner(Player p, NPC n) {
        final int m = HQ_MOURNER;
        int s = q.stage(p);
        if (!wearingGown(p) || s != POISONED && s != FOUND) { p.sendMessage("The mourner doesn't feel like talking."); return null; }
        return steps(me("Hello there."), say(m, "You're here at last! I don't know what I've eaten but I feel like I'm on death's door."),
                me("Hmm... interesting, sounds like food poisoning."), say(m, "Yes, I'd figured that out already. What can you give me to help."),
                menu(SELECT, labels("Just hold your breath and count to ten.", "The best I can do is pray for you.", "There's nothing I can do, it's fatal."),
                        steps(me("Just hold your breath and count to ten."), say(m, "What? How will that help? What kind of doctor are you?"), me("Erm... I'm new, I just started."),
                                say(m, "You're no doctor!"), attack(p, n)),
                        steps(me("The best I can do is pray for you."), say(m, "Pray for me? You're no doctor... You're an imposter!"), attack(p, n)),
                        steps(me("There's nothing I can do, it's fatal."), say(m, "No, I'm too young to die! I've never even had a girlfriend."), me("That's life for you."),
                                say(m, "Wait a minute, where's your equipment?"), me("It's erm... at home."), say(m, "You're no doctor!"), attack(p, n))));
    }
    /** "The mourner attacks the player": the native combat owner's provoke (the mourner fights back through ordinary combat). */
    private static Step attack(Player p, NPC n) {
        return act(() -> {
            p.getDialogueManager().finishDialogue();
            String refusal = Native950World.getInstance().nativeCombat().provoke(p, n);
            if (refusal != null) p.sendMessage(refusal);
            return null;
        });
    }

    /** Transcript "Using the key on the gate": the key opens the cage from either side. */
    void keyOnGate(Player p, WorldObject gate, WorldTile[] d) {
        if (!p.matches(d[1]) && !p.matches(d[2])) return;
        if (p.matches(d[1])) p.sendMessage("The key fits the gate.");
        Native950QuestDoors.pass(p, gate, d[1], d[2], null, null);
    }

    // ================================================================================================ doors
    static boolean nearDoor(Player p, WorldTile[] d) { return p.getPlane() == d[1].getPlane() && (p.withinDistance(d[1], 1) || p.withinDistance(d[2], 1)); }
    private void doorTalk(Player p, WorldTile[] d, List<Step> script) {
        p.getDialogueManager().startDialogue(new Native950QuestScript(() -> script, () -> nearDoor(p, d)));
    }

    /** Every claimed door and gate: the inside is always left freely (no shared 60 s swing); the outside per the transcripts. */
    void door(Player p, WorldObject o, WorldTile[] d, int option) {
        if (p.matches(d[2]) && d != FENCE) { Native950QuestDoors.pass(p, o, d[1], d[2], null, null); return; }
        if (!p.matches(d[1]) && !(d == FENCE && p.matches(d[2]))) return;
        int s = s(p);
        if (d == FENCE) { p.sendMessage("You squeeze through the fence."); Native950QuestDoors.pass(p, o, d[1], d[2], null, null); return; }
        if (d == HQ_FRONT || d == HQ_BACK) { hqDoor(p, o, d, s); return; }
        if (d == CAGE_SOUTH || d == CAGE_NORTH) { p.sendMessage("The gate is locked."); p.sendMessage("You need a key."); return; }
        if (d == WALL_SOUTH || d == WALL_NORTH) { wallDoor(p, o, d, s); return; }
        if (d == VARROCK_SOUTH || d == VARROCK_NORTH) { search(p, o, d); return; }
        if (d == BEDROOM) { bedroom(p, o, d); return; }
        camp(p, o, d, s, option);
    }

    /** Transcript "Attempting to open the door to the Mourners' HQ" and "Undercover Doc". After the quest the door lets the player in. */
    private void hqDoor(Player p, WorldObject o, WorldTile[] d, int s) {
        final int m = MOURNER_STANDIN;
        if (s == COMPLETE) { Native950QuestDoors.pass(p, o, d[1], d[2], null, null); return; }
        if (s < POISONED) { p.sendMessage("The door is locked. You can hear the mourners eating... You need to distract them from their stew."); return; }
        if (wearingGown(p)) {
            doorTalk(p, d, steps(say(m, "In you go doc."), act(() -> {
                if (wearingGown(p) && q.valid(p) && q.stage(p) >= POISONED && Native950QuestReach.current(o)) Native950QuestDoors.pass(p, o, d[1], d[2], null, null);
                return steps(END);
            })));
            return;
        }
        doorTalk(p, d, steps(say(m, "Stay away from there."), me("Why?"), say(m, "Several mourners are ill with food poisoning, we're waiting for a doctor.")));
    }

    /** Transcript:Mourner "Attempting to enter the gate (before Biohazard)"; after the quest the gate lets the player through (reward). */
    private void wallDoor(Player p, WorldObject o, WorldTile[] d, int s) {
        if (s == COMPLETE) { Native950QuestDoors.pass(p, o, d[1], d[2], null, null); return; }
        p.sendMessage("You try to open the large wooden doors...");
        p.sendMessage("...But they will not open.");
        doorTalk(p, d, steps(say(MOURNER_STANDIN, "Oi! What are you doing? Get away from there!")));
    }

    /** Transcript:Guard (Combat Training Camp) "Attempting to open the gate"; "Quick open" (option 2) walks straight in after the quest. */
    private void camp(Player p, WorldObject o, WorldTile[] d, int s, int option) {
        final int g = CAMP_GUARD;
        if (s != COMPLETE) {
            doorTalk(p, d, steps(say(g, "This is a restricted area, you can only enter under the authority of King Lathas."), perform(() -> p.sendMessage("The gates are locked."))));
            return;
        }
        if (option == 2) { Native950QuestDoors.pass(p, o, d[1], d[2], null, null); return; }
        doorTalk(p, d, steps(say(g, "The king has granted you access to this training area. Make good use of it, soon all your strength will be needed."),
                act(() -> { if (q.at(p, COMPLETE) && Native950QuestReach.current(o)) Native950QuestDoors.pass(p, o, d[1], d[2], null, null); return steps(END); })));
    }

    /** Transcript "Easy Entry": the guard confiscates every vial the player carries, then lets them through. */
    private void search(Player p, WorldObject o, WorldTile[] d) {
        final int g = VARROCK_GUARD;
        doorTalk(p, d, steps(say(g, "Halt. I need to conduct a search on you. There have been reports of someone bringing a virus into Varrock."),
                box("The guard searches you."),
                act(() -> {
                    if (!q.varrockGateClaimed(p) || !p.matches(d[1])) return steps(END);
                    List<Item> taken = new ArrayList<>();
                    List<Step> out = new ArrayList<>();
                    for (int id : new int[]{ETHENEA, LIQUID_HONEY, SULPHURIC_BROLINE}) {
                        int held = p.getInventory().getNumberOf(id);
                        if (held > 0) { taken.add(new Item(id, held)); out.add(box("He takes the vial of " + vialName(id) + " from you.")); }
                    }
                    int s = q.stage(p), flags = q.questFlags(p);
                    if (!taken.isEmpty() && !Native950QuestExchange.exchange(p, taken.toArray(new Item[0]), new Item[0], () -> q.word(p),
                            () -> p.matches(d[1]) && q.at(p, s) && q.questFlags(p) == flags, () -> { })) return steps(END);
                    out.add(say(g, "You may now pass."));
                    out.add(act(() -> { if (p.matches(d[1]) && Native950QuestReach.current(o)) Native950QuestDoors.pass(p, o, d[1], d[2], null, null); return steps(END); }));
                    return out;
                })));
    }
    static String vialName(int id) { return id == ETHENEA ? "ethenea" : id == LIQUID_HONEY ? "liquid honey" : "sulphuric broline"; }

    /** Transcript "Attempting to open the door" / "Opening the door" (wearing a priest outfit). */
    private void bedroom(Player p, WorldObject o, WorldTile[] d) {
        if (wearingPriestGown(p)) {
            p.sendMessage("Guidor's wife allows you to go in.");
            Native950QuestDoors.pass(p, o, d[1], d[2], null, null);
            return;
        }
        p.sendMessage("Guidor's wife refuses to let you enter.");
        final int w = GUIDORS_WIFE;
        doorTalk(p, d, steps(say(w, "Please leave my husband alone. He's very sick, and I don't want anyone bothering him."),
                me("I'm sorry to hear that. Is there anything I can do?"), say(w, "Thank you, but I just want him to see a priest."), me("A priest? Hmmm...")));
    }

    // ================================================================================================ Rimmington
    /**
     * Transcript "The Chemist" (his "Ask about Biohazard." topic). Stage 8 with the sample in the backpack: "Keeping Quiet";
     * stage 9: "Speaking to the Chemist again about the quest" (more touch paper while none is owned).
     */
    private List<Step> chemist(Player p, NPC n) {
        final int c = CHEMIST;
        if (q.stage(p) == PAPER) {
            if (Native950QuestExchange.owns(p, TOUCH_PAPER))
                return steps(me("Hello again."), say(c, "Oh hello, do you need more touch paper?"), me("No, I just wanted to say hello."), say(c, "Oh.. ok then... hello."), me("Hi."));
            return steps(me("Hello again."), say(c, "Oh hello, do you need more touch paper?"), me("Yes please."), say(c, "Ok, here you go."),
                    act(() -> {
                        boolean given = Native950QuestExchange.exchange(p, new Item[0], new Item[]{new Item(TOUCH_PAPER, 1)}, () -> q.word(p),
                                () -> Native950QuestReach.nearNpc(p, n) && q.valid(p) && q.stage(p) == PAPER && !Native950QuestExchange.owns(p, TOUCH_PAPER), () -> { });
                        if (!given) { noRoom(p); return steps(END); }
                        return null;
                    }), box("The chemist gives you some touch paper."));
        }
        String man = p.getAppearence().isMale() ? "man" : "woman", him = p.getAppearence().isMale() ? "him" : "her";
        return steps(say(c, "Sorry, I'm afraid we're just closing now. You'll have to come back another time."),
                menu(SELECT, labels("This can't wait, I'm carrying a plague sample.", "It's ok, I'm Elena's friend."),
                        join(steps(me("This can't wait, I'm carrying a plague sample.")), idiot(p, n)),
                        steps(me("It's ok, I'm Elena's friend."), say(c, "Oh, well that's different then. Must be pretty important to come all this way."),
                                say(c, "How's everyone doing there anyway? Wasn't there some plague scare?"),
                                menu(SELECT, labels("I need some more touch paper for this plague sample.", "I just need some touch paper for a guy called Guidor."),
                                        join(steps(me("That's why I'm here. I need some more touch paper for this plague sample.")), idiot(p, n)),
                                        steps(me("Who knows... I just need some touch paper for a guy called Guidor."),
                                                say(c, "Guidor? This one's on me then... the poor guy. Sorry for the interrogation."),
                                                say(c, "It's just that there've been rumours of a " + man + " travelling with the plague on " + him + "."),
                                                say(c, "They're even doing spot checks in Varrock. It's a pharmaceutical disaster!"),
                                                me("Oh right... so am I going to be ok carrying these three vials with me?"),
                                                say(c, "With touch paper as well? You're asking for trouble. You'd better use my errand boys, outside. Give them a vial each."),
                                                say(c, "They're not the most reliable people in the world. One's a painter, one's a gambler, and one's a drunk. Still if you pay peanuts you'll get monkeys, right?"),
                                                say(c, "It's better than entering Varrock with half a laboratory in your napsack."),
                                                me("Ok, thanks for your help. I know Elena appreciates it."),
                                                say(c, "Yes well don't stand around here gassing. You'd better hurry if you want to see Guidor... He won't be around for much longer."),
                                                act(() -> {
                                                    int flags = q.questFlags(p);
                                                    boolean given = Native950QuestExchange.exchange(p, new Item[0], new Item[]{new Item(TOUCH_PAPER, 1)}, () -> q.word(p),
                                                            () -> Native950QuestReach.nearNpc(p, n) && q.at(p, SAMPLES) && q.questFlags(p) == flags, () -> q.set(p, PAPER, flags));
                                                    if (!given) { noRoom(p); return steps(END); }
                                                    return null;
                                                }), box("He gives you the touch paper."))))));
    }
    /** Transcript anchor "idiot": the chemist confiscates the plague sample. */
    private List<Step> idiot(Player p, NPC n) {
        return steps(say(CHEMIST, "You idiot! A plague sample should be confined to a lab! I'm taking it off you. I'm afraid it's the only responsible thing to do."),
                act(() -> {
                    int held = p.getInventory().getNumberOf(PLAGUE_SAMPLE), s = q.stage(p), flags = q.questFlags(p);
                    boolean taken = held > 0 && Native950QuestExchange.exchange(p, new Item[]{new Item(PLAGUE_SAMPLE, held)}, new Item[0], () -> q.word(p),
                            () -> Native950QuestReach.nearNpc(p, n) && q.at(p, s) && q.questFlags(p) == flags, () -> { });
                    return taken ? steps(box("He takes the plague sample from you.")) : steps(END);
                }));
    }

    /** Transcripts "Hops", "Da Vinci", "Chancy" (Rimmington): one vial each, or "Speaking to X again after giving him a vial". */
    private List<Step> errandBoy(Player p, NPC n) {
        int id = n.getId(), shift = shiftOf(id);
        if (carried(q.questFlags(p), shift) != CARRY_NONE) {
            switch (id) {
                case HOPS: return steps(say(id, "I suppose I'd better get going. I'll meet you at the Dancing Donkey Inn."));
                case DA_VINCI: return steps(say(id, "Oh, it's you again. Please don't distract me now, I'm contemplating the sublime."));
                default: return steps(say(id, "Look, I've got your vial but I'm not taking two. I always like to play the percentages."));
            }
        }
        List<Step> greet, farewell;
        switch (id) {
            case HOPS:
                greet = steps(me("Hi, I've got something for you to take to Varrock."), say(id, "Sounds like pretty thirsty work."),
                        me("Well, there's an Inn in Varrock if you're desperate."), say(id, "Don't worry, I'm a pretty resourceful fellow you know."));
                farewell = steps(me("Ok, I'll see you in Varrock."), say(id, "Sure, I'm a regular at the Dancing Donkey Inn as it happens."));
                break;
            case DA_VINCI:
                greet = steps(me("Hello, I hear you're an errand boy for the chemist."),
                        say(id, "Well that's my job yes. But I don't necessarily define my identity in such black and white terms."),
                        me("Good for you. Now can you take a vial to Varrock for me?"), say(id, "Go on then."));
                farewell = steps(me("Ok, we're meeting at the Dancing Donkey in Varrock right?"), say(id, "That's right."));
                break;
            default:
                greet = steps(me("Hello, I've got a vial for you to take to Varrock."), say(id, "Tssch... that chemist asks for a lot for the wages he pays."),
                        me("Maybe you should ask him for more money."), say(id, "Nah... I just use my initiative here and there."));
                farewell = steps(me("Right. I'll see you later in the Dancing Donkey Inn."), say(id, "Be lucky!"));
        }
        greet.add(menu(SELECT, labels("You give him the vial of ethenea...", "You give him the vial of liquid honey...", "You give him the vial of sulphuric broline..."),
                hand(p, n, CARRY_ETHENEA, farewell), hand(p, n, CARRY_HONEY, farewell), hand(p, n, CARRY_BROLINE, farewell)));
        return greet;
    }
    /** One vial to one errand boy: the vial leaves the backpack and the boy's two flag bits record it, in one exchange. */
    private List<Step> hand(Player p, NPC n, int vial, List<Step> farewell) {
        int item = VIAL_OF[vial], shift = shiftOf(n.getId());
        return steps(act(() -> {
            if (!Native950QuestExchange.ordinaryHeld(p, item, 1)) return steps(box("You can't give him what you don't have."));
            int s = q.stage(p), flags = q.questFlags(p);
            if (!vialStage(s) || carried(flags, shift) != CARRY_NONE) return steps(END);
            int next = carrying(flags, shift, vial);
            boolean given = Native950QuestExchange.exchange(p, new Item[]{new Item(item, 1)}, new Item[0], () -> q.word(p),
                    () -> Native950QuestReach.nearNpc(p, n) && q.at(p, s) && q.questFlags(p) == flags, () -> q.set(p, s, next));
            if (!given) return steps(END);
            return join(steps(box("You give him the vial of " + vialName(item) + ".")), farewell);
        }));
    }

    // ================================================================================================ Varrock
    /**
     * Transcript "Smuggled Goods": the right vial comes back (on the floor when the backpack is full: RS3 wiki "or else they
     * will be dropped on the floor"); a wrong one is lost (drunk, painted, gambled). Either way the boy carries nothing after.
     */
    private List<Step> inn(Player p, NPC n) {
        int id = n.getId(), shift = shiftOf(id), vial = carried(q.questFlags(p), shift);
        boolean right = vial == rightVial(id);
        switch (id) {
            case HOPS_VARROCK:
                if (right) return steps(me("Hello, how was your journey?"), say(id, "Pretty thirst-inducing actually..."), me("Please tell me that you haven't drunk the contents..."),
                        say(id, "Oh the gods no! What do you take me for? Here's your vial anyway."), giveBack(p, n, vial),
                        box("He gives you the vial of sulphuric broline."), me("Thanks, I'll let you get your drink now."));
                return steps(me("Hello, how was your journey?"), say(id, "Pretty thirst-inducing actually..."), me("Please tell me that you haven't drunk the contents..."),
                        say(id, "Of course I can tell you that I haven't drunk the contents..."), say(id, "But I'd be lying. Sorry about that me old mucker, can I get you a drink?"),
                        lose(p, n, vial), me("No, I think you've done enough for now."));
            case DA_VINCI_VARROCK:
                if (right) return steps(say(id, "Hello again. I hope your journey was as pleasant as mine."), me("Well, as they say, it's always sunny in Gielinor."),
                        say(id, "Ok, here it is."), giveBack(p, n, vial), box("He gives you the vial of ethenea."), me("Thanks, you've been a big help."));
                List<Step> rest = steps(say(id, "Absolutely. It's just not stored in a vial anymore."), me("What?"),
                        say(id, "Instead it has been liberated. It now gleams from the canvas of my latest epic: The Majesty of Varrock!"),
                        me("That's great. Thanks to you I'll have to walk back to East Ardougne to get another vial."), say(id, "Well you can't put a price on art."));
                return steps(say(id, "Hello again. I hope your journey was as pleasant as mine."), me("Yep. Anyway, I'll take the package off you now."),
                        say(id, "Package? That's a funny way to describe a liquid of such exquisite beauty!"), lose(p, n, vial),
                        menu(SELECT, labels("I'm getting a bad feeling about this.", "Just give me the stuff now please."),
                                join(steps(me("I'm getting a bad feeling about this."), me("You do still have it don't you?")), rest),
                                join(steps(me("Just give me the stuff now please. You do still have it don't you?")), rest)));
            default:
                if (right) return steps(me("Hi, thanks for doing that."), say(id, "No problem."), giveBack(p, n, vial), box("He gives you the vial of liquid honey."),
                        say(id, "Next time give me something more valuable... I couldn't get anything for this on the blackmarket."), me("That was the idea."));
                return steps(me("Hi, thanks for doing that."), say(id, "No problem. I've got some money for you actually."), me("What do you mean?"),
                        say(id, "Well, it turns out that potion you gave me, was quite valuable..."), me("What?"),
                        say(id, "I know that I probably shouldn't have sold it... but some friends and I were having a little wager, the odds were just too good!"),
                        me("You sold my vial and gambled with the money?!"),
                        say(id, "Actually yes... but praise be to Saradoming because I won! So all's well that ends well right?"), lose(p, n, vial),
                        menu(SELECT, labels("No! Nothing could be further from the truth!", "You have no idea what you have just done!"),
                                steps(me("No! Nothing could be further from the truth!"), say(id, "Well, there's no pleasing some people.")),
                                steps(me("You have no idea what you have just done!"), say(id, "Ignorance is bliss I'm afraid."))));
        }
    }
    /** The carried vial back into the backpack (or onto the player's tile, theirs only, when there is no room) and the boy's bits cleared. */
    private Step giveBack(Player p, NPC n, int vial) {
        int item = VIAL_OF[vial], shift = shiftOf(n.getId());
        return act(() -> {
            int s = q.stage(p), flags = q.questFlags(p);
            if (!vialStage(s) || carried(flags, shift) != vial) return steps(END);
            int next = carrying(flags, shift, CARRY_NONE);
            boolean given = Native950QuestExchange.exchange(p, new Item[0], new Item[]{new Item(item, 1)}, () -> q.word(p),
                    () -> Native950QuestReach.nearNpc(p, n) && q.at(p, s) && q.questFlags(p) == flags, () -> q.set(p, s, next));
            if (given) return null;
            if (p.getInventory().getFreeSlots() > 0 || !Native950QuestReach.nearNpc(p, n) || !q.at(p, s) || q.questFlags(p) != flags) return steps(END);
            q.set(p, s, next);
            Native950QuestGroundItems.spawnPrivate(p, item, 1, new WorldTile(p));
            p.sendMessage("You don't have enough space in your backpack, so the vial is placed on the floor.");
            return null;
        });
    }
    /** A wrong vial is gone: the boy's bits are cleared (Elena replaces it). */
    private Step lose(Player p, NPC n, int vial) {
        int shift = shiftOf(n.getId());
        return perform(() -> {
            int s = q.stage(p), flags = q.questFlags(p);
            if (vialStage(s) && carried(flags, shift) == vial && Native950QuestReach.nearNpc(p, n)) q.set(p, s, carrying(flags, shift, CARRY_NONE));
        });
    }

    /** Transcript "Guidor's Wife" / "Talking to Guidor's wife again"; the priest's greeting while the quest needs Guidor. */
    private List<Step> wife(Player p) {
        final int w = GUIDORS_WIFE;
        int s = q.stage(p);
        if (s >= ANALYSED) return steps(me("Hello again."), say(w, "Hello there. I fear Guidor may not be long for this world!"));
        if (wearingPriestGown(p)) return steps(say(w, "Father, thank heavens you're here! My husband is very ill! Perhaps you could read him his final rites?"),
                me("I'll see what I can do."));
        return steps(me("Hello, I'm a friend of Elena, here to see Guidor."),
                say(w, "I'm afraid...(she sobs)...that Guidor is not long for this world! So I'm not letting people see him now."),
                me("I'm really sorry to hear about Guidor."), me("But I do have some very important business to attend to!"),
                say(w, "You heartless rogue! What could be more important than Guidor's life? A life spent well, if not always wisely... I just hope that Saradomin shows mercy on his soul!"),
                me("Guidor is a religious man?"), say(w, "Oh god no! But I am! If only I could get him to see a priest!"));
    }

    /** Transcript "Revelations" (stage 9 -> 10) and "Speaking to Guidor again". */
    private List<Step> guidor(Player p, NPC n) {
        final int g = GUIDOR;
        int s = q.stage(p);
        if (s >= ANALYSED) return steps(me("Hello again Guidor."), say(g, "Well, hello traveller. I still can't understand why they would lie about the plague."),
                me("It's strange, anyway how are you doing?"), say(g, "I'm hanging in there."), me("Good for you."));
        List<Step> notToxic = steps(say(g, "I don't know what this sample is, but it certainly isn't toxic."), me("So what about the plague?"),
                say(g, "Don't you understand? There is no Plague!"),
                say(g, "I'm very sorry, I can see that you've worked very hard for this... ... but it seems that someone has been lying to you."),
                say(g, "The only question is... ... why?"));
        List<Step> test = steps(say(g, "Elena eh?"), me("Yes, she wants you to analyse it. You might be the only one who can help."),
                say(g, "Right then, sounds like we'd better get to work!"),
                act(() -> {
                    if (!Native950QuestExchange.ordinaryHeld(p, PLAGUE_SAMPLE, 1))
                        return steps(say(g, "Seems like you don't actually HAVE the plague sample. It's a long way to come empty-handed... and quite a long way back to."));
                    List<Step> out = steps(me("I have the plague sample."), say(g, "Now I'll be needing some liquid honey, some sulphuric broline, and then..."),
                            me("... some ethenea?"), say(g, "Indeed!"));
                    out.add(act(() -> {
                        Item[] reagents = {new Item(ETHENEA, 1), new Item(LIQUID_HONEY, 1), new Item(SULPHURIC_BROLINE, 1), new Item(PLAGUE_SAMPLE, 1), new Item(TOUCH_PAPER, 1)};
                        for (Item i : reagents) if (!Native950QuestExchange.ordinaryHeld(p, i.getId(), 1))
                            return steps(say(g, "Look, I need all three reagents to test the plague sample. Come back when you've got them."));
                        int from = q.stage(p);
                        boolean done = vialStage(from) && Native950QuestExchange.exchange(p, reagents, new Item[0], () -> q.word(p),
                                () -> Native950QuestReach.nearNpc(p, n) && q.at(p, from), () -> q.set(p, ANALYSED, 0));
                        if (!done) return steps(END);
                        return steps(box("You give him the vials and the touch paper."),
                                say(g, "Now I'll just apply these to the sample and... I don't get it... the touch paper has remained the same."),
                                menu(SELECT, labels("That's why Elena wanted you to do it.", "So what does that mean exactly?"),
                                        join(steps(me("That's why Elena wanted you to do it, because she wasn't sure what was happening."),
                                                say(g, "Well that's just it, nothing has happened.")), notToxic),
                                        join(steps(me("So what does that mean exactly?")), notToxic)));
                    }));
                    return out;
                }));
        return steps(me("Hello, you must be Guidor. I understand that you are unwell."),
                say(g, "Is my wife asking priests to visit me now? I'm a man of science for god's sake."),
                say(g, "Ever since she heard rumors of a plague carrier travelling from Ardougne she's kept me under house arrest."),
                say(g, "Of course she means well, and I am quite frail now... So what brings you here?"),
                menu(SELECT, labels("I've come to ask your assistance in stopping a plague.", "I was just going to bless your room and I've done that now."),
                        steps(me("Well it's funny you should ask actually... I've come to ask your assistance in stopping a plague that could kill thousands."),
                                say(g, "So you're the plague carrier!"),
                                menu(SELECT, labels("No! Well, yes...", "I've been sent by your old pupil Elena."),
                                        join(steps(me("No! Well, yes... but not exactly. It's contained in a sealed unit from Elena.")), test),
                                        join(steps(me("I've been sent by your old pupil Elena, she's trying to halt the virus.")), test))),
                        steps(me("Oh, nothing, I was just going to bless your room and I've done that now. Goodbye."))));
    }

    // ================================================================================================ King Lathas
    /** Transcript "The Truth Revealed" (stage 11 -> 16, both answers end the quest), then Transcript:King Lathas "After Biohazard". */
    private List<Step> lathas(Player p, NPC n) {
        final int k = KING_LATHAS;
        BooleanSupplier guard = () -> Native950QuestReach.nearNpc(p, n);
        if (q.stage(p) == COMPLETE) {
            // An owed reward (full backpack, locked XP) is paid first, then his ordinary lines follow.
            Step claim = act(() -> { if (Native950QuestRewards.owed(p, q)) Native950QuestRewards.claim(p, q, REWARD, guard); return null; });
            // Transcript:King Lathas "After Biohazard, before Underground Pass"; the Underground Pass offer that follows is not ported.
            return steps(claim, me("Hello King Lathas."), say(k, "Adventurer, thank Saradomin or your arrival!"), me("Have your scouts found a way through the mountains?"),
                    say(k, "Not quite, we found a path to where we expected to find the Well of Voyage, an ancient portal to the western mainland. However during recent times a cluster of cultists have settled there, run by a madman named Iban."));
        }
        Step finish = act(() -> { Native950QuestRewards.complete(p, q, LATHAS, 0, REWARD, guard); return steps(END); });
        return steps(me("I assume that you are the King of East Ardougne?"), say(k, "You assume correctly, but where do you get such impertinence."),
                me("I get it from finding out that the plague is a hoax."), say(k, "A hoax? I've never heard such a ridiculous thing..."),
                me("I have evidence, from Guidor of Varrock."), say(k, "Ah... I see. Well then you are right about the plague. But I did it for the good of my people."),
                me("When is it ever good to lie to people like that?"), say(k, "When it protects them from a far greater danger, a fear too big to fathom."),
                menu(SELECT, labels("I don't understand...", "Well I've wasted enough of my time here."),
                        steps(me("I don't understand..."),
                                say(k, "Their King, Tyras, journeyed out to the West on a voyage of discovery. But he was captured by the Dark Lord."),
                                say(k, "The Dark Lord agreed to spare his life, but only on one condition... That he would drink from the Chalice of Eternity."),
                                me("So what happened?"),
                                say(k, "The chalice corrupted him. He joined forces with the Dark Lord, the embodiment of pure evil, banished all those years ago..."),
                                say(k, "And so I erected this wall, not just to protect my people, but to protect all the people of Gielinor."),
                                say(k, "Now, with the King of West Ardougne, the Dark Lord has an ally on the inside."),
                                say(k, "So I'm sorry that I lied about the plague. I just hope that you can understand my reasons."),
                                me("Well at least I know now, but what can we do about it?"),
                                say(k, "Nothing at the moment, I'm waiting for my scouts to come back. They will tell us how we can get through the mountains."),
                                say(k, "When this happens, can I count on your support?"), me("Absolutely!"),
                                say(k, "Thank the gods! I give you permission to use my training area."),
                                say(k, "It's located just to the north west of Ardougne, there you can prepare for the challenge ahead."),
                                me("Ok. There's just one thing I don't understand, how do you know so much about King Tyras?"),
                                say(k, "How could I not do? He was my brother."), finish),
                        steps(me("Well I've wasted enough of my time here."), say(k, "No time is ever wasted, thanks for all you've done."), finish)));
    }
}
