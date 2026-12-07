package com.rs.game.player.client;

import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.client.Native950QuestScript.Step;

import java.util.List;
import java.util.function.BooleanSupplier;

import static com.rs.game.player.client.Native950QDeathOfChivalry.*;
import static com.rs.game.player.client.Native950QuestScript.*;

/** Monastery Owen/Saradomin, Dawn, Fern intro, and finale. Wiki Quick guide options. */
final class Native950QDeathOfChivalryTalk {
    private final Native950QDeathOfChivalry q;

    Native950QDeathOfChivalryTalk(Native950QDeathOfChivalry q) { this.q = q; }

    private static void start(Player p, java.util.function.Supplier<List<Step>> script, BooleanSupplier guard) {
        p.getDialogueManager().startDialogue(new Native950QuestScript(script, guard));
    }
    private static BooleanSupplier near(Player p, NPC n) { return () -> Native950QuestReach.nearNpc(p, n); }

    void monastery(Player p, NPC n) {
        BooleanSupplier guard = near(p, n);
        int s = q.stage(p);
        if (n.getId() == OWEN) {
            if (s == 0) start(p, () -> owenStart(p), guard);
            else if (s == STARTED) start(p, () -> steps(say(OWEN, "Saradomin waits for you. Speak with him."), END), guard);
            else start(p, () -> steps(say(OWEN, "We should press on."), END), guard);
            return;
        }
        if (n.getId() == SARADOMIN) {
            if (s == STARTED) start(p, () -> saraAccept(p), guard);
            else if (s == MET_SARA) start(p, () -> saraArmour(p), guard);
            else if (s == DISGUISED) start(p, () -> saraTeleport(p), guard);
            else if (s == DAWN_DEAD) start(p, () -> finale(p), guard);
            else if (s >= COMPLETE) start(p, () -> saraPost(p), guard);
            else start(p, () -> steps(say(SARADOMIN, "Go. Retrieve the weapon."), END), guard);
        }
    }

    private List<Step> owenStart(Player p) {
        return steps(say(OWEN, "Player! Thank the gods you're here. Something terrible is afoot."),
                menu("Select an Option", labels(
                        "The who with the what now?",
                        "I guess I have one of those faces.",
                        "Saradomin must have had a good reason..."),
                        steps(me("The who with the what now?"), act(() -> owenPitch(p))),
                        steps(me("I guess I have one of those faces."), act(() -> owenPitch(p))),
                        steps(me("Saradomin must have had a good reason..."), act(() -> owenPitch(p)))),
                END);
    }
    private List<Step> owenPitch(Player p) {
        return steps(say(OWEN, "I am Sir Owen Sonde of the Temple Knights. Saradomin himself has need of us."),
                say(OWEN, "He will be here momentarily. Prepare yourself."),
                say(SARADOMIN, "Kneel, mortal."),
                menu("Select an Option", labels("(Kneel before Saradomin.)", "(Remain standing.)"),
                        steps(me("(Kneel before Saradomin.)"), act(() -> saraAccept(p))),
                        steps(me("(Remain standing.)"), act(() -> saraAccept(p)))),
                END);
    }

    private List<Step> saraAccept(Player p) {
        if (q.stage(p) == STARTED) {
            return steps(say(SARADOMIN, "Take the armour beside you. Disguise yourselves and infiltrate the fortress."),
                    perform(() -> { if (q.at(p, STARTED)) q.set(p, MET_SARA, 0); }), END);
        }
        return steps(say(SARADOMIN, "The Black Knights hide a weapon of the God Wars in their fortress. You will retrieve it."),
                menu("Select an Option", labels("How can I help?", "I'm not interested."),
                        steps(me("How can I help?"),
                                accept(p, KEY, "The Death of Chivalry",
                                        steps(say(SARADOMIN, "Take the armour beside you. Disguise yourselves and infiltrate the fortress."),
                                                perform(() -> { if (q.at(p, STARTED)) q.set(p, MET_SARA, 0); }),
                                                END),
                                        steps(me("On second thought..."), say(SARADOMIN, "Do not waste my time."), END))),
                        steps(me("I'm not interested."), say(SARADOMIN, "Then leave."), END)),
                END);
    }

    private List<Step> saraArmour(Player p) {
        if (!q.armourEquipped(p)) {
            return steps(say(SARADOMIN, "Equip every piece of the Black Knight captain's armour, then speak to me."), END);
        }
        return steps(say(SARADOMIN, "Good. You look the part. Shall I send you to the fortress?"),
                menu("Select an Option", labels("Yes.", "Not yet."),
                        steps(me("Yes."),
                                perform(() -> {
                                    if (q.at(p, MET_SARA) && q.armourEquipped(p)) {
                                        q.set(p, DISGUISED, 0);
                                        q.setSuspicion(p, 0);
                                        p.setNextWorldTile(new com.rs.game.WorldTile(FORTRESS_LAND));
                                    }
                                }),
                                say(SARADOMIN, "Go. Do not fail me."), END),
                        steps(me("Not yet."), say(SARADOMIN, "Hurry."), END)),
                END);
    }

    private List<Step> saraTeleport(Player p) {
        return steps(say(SARADOMIN, "Shall I return you to the fortress?"),
                menu("Select an Option", labels("Yes.", "No."),
                        steps(me("Yes."),
                                perform(() -> {
                                    if (q.at(p, DISGUISED)) {
                                        q.setSuspicion(p, 0);
                                        p.setNextWorldTile(new com.rs.game.WorldTile(FORTRESS_LAND));
                                    }
                                }), END),
                        steps(me("No."), END)),
                END);
    }

    void pickupArmour(Player p) {
        if (!q.at(p, MET_SARA)) { p.sendMessage("Nothing interesting happens."); return; }
        if (q.ownsArmourSet(p)) { p.sendMessage("You already have the armour."); return; }
        Item[] give = new Item[]{new Item(HELM), new Item(CUIRASS), new Item(GOWN), new Item(GAUNTLETS), new Item(BOOTS)};
        boolean ok = Native950QuestExchange.exchange(p, new Item[0], give, () -> q.word(p),
                () -> q.at(p, MET_SARA) && !q.ownsArmourSet(p), () -> { });
        if (!ok) p.sendMessage("You need five free backpack spaces for the armour.");
        else {
            p.sendMessage("You take the Black Knight captain's armour.");
            q.publish(p);
        }
    }

    void dawn(Player p, NPC n) {
        BooleanSupplier guard = near(p, n);
        if (q.at(p, KNIGHTS_DEAD)) start(p, () -> dawnFree(p), guard);
        else if (q.at(p, DAWN_FREE)) start(p, () -> dawnChat(p), guard);
        else start(p, () -> steps(say(DAWN_TALK, "We must move quickly."), END), guard);
    }
    private List<Step> dawnFree(Player p) {
        return steps(say(DAMSEL, "Thank you! I am Dawn. That witch Fern took me."),
                menu("Select an Option", labels("Continue.", "Who are you?", "What happened?", "Tell me everything."),
                        steps(me("Continue."), act(() -> dawnAfter(p))),
                        steps(me("Who are you?"), say(DAWN_TALK, "A captive of the Kinshra. Please, we must stop Fern."), act(() -> dawnAfter(p))),
                        steps(me("What happened?"), say(DAWN_TALK, "They seek the Wand of Resurrection."), act(() -> dawnAfter(p))),
                        steps(me("Tell me everything."), say(DAWN_TALK, "Later. Fern is close."), act(() -> dawnAfter(p)))),
                END);
    }
    private List<Step> dawnAfter(Player p) {
        return steps(perform(() -> q.advance(p, KNIGHTS_DEAD, DAWN_FREE, 0)),
                say(DAWN_TALK, "Search the supply crate, then we face Fern to the south."), END);
    }
    private List<Step> dawnChat(Player p) {
        return steps(say(DAWN_TALK, "Fern waits beyond the portcullis. Be ready."), END);
    }

    void fern(Player p, NPC n) {
        start(p, () -> fernTalk(p), near(p, n));
    }
    private List<Step> fernTalk(Player p) {
        return steps(say(FERN_TALK, "So. Saradomin's dogs come for the wand."),
                menu("Select an Option", labels("We want the wand.", "Stand down.", "I am ready to be judged.", "I fight to protect the innocent."),
                        steps(me("We want the wand."), act(() -> fernFight(p))),
                        steps(me("Stand down."), act(() -> fernFight(p))),
                        steps(me("I am ready to be judged."),
                                menu("Select an Option", labels("I fight to protect the innocent.", "I'm ready."),
                                        steps(me("I fight to protect the innocent."), act(() -> fernFight(p))),
                                        steps(me("I'm ready."), act(() -> fernFight(p))))),
                        steps(me("I fight to protect the innocent."),
                                menu("Select an Option", labels("I'm ready."),
                                        steps(me("I'm ready."), act(() -> fernFight(p)))))),
                END);
    }
    private List<Step> fernFight(Player p) {
        return steps(say(FERN_TALK, "Then die!"),
                perform(() -> Native950QDeathOfChivalryCrypt.startFern(q, p)), END);
    }

    void owenFollow(Player p, NPC n) {
        start(p, () -> steps(say(n.getId(), "Stay sharp. Wrong answers raise suspicion."), END), near(p, n));
    }

    private List<Step> finale(Player p) {
        return steps(say(SARADOMIN, "You have the wand. The choice of what to do with it is yours."),
                menu("Select an Option", labels(
                        "I've made my decision.",
                        "What should I do?",
                        "Tell me of the wand.",
                        "I've made my decision."),
                        steps(me("I've made my decision."), act(() -> finaleChoice(p))),
                        steps(me("What should I do?"), say(SARADOMIN, "Give it to me, or keep it. Choose."), act(() -> finaleChoice(p))),
                        steps(me("Tell me of the wand."), say(SARADOMIN, "It raises the dead. A terrible power."), act(() -> finaleChoice(p))),
                        steps(me("I've made my decision."), act(() -> finaleChoice(p)))),
                END);
    }
    private List<Step> finaleChoice(Player p) {
        return steps(menu("Select an Option", labels("I will give you the wand.", "I will keep the wand."),
                        steps(me("I will give you the wand."),
                                menu("Select an Option", labels("Were we too late?", "Why would you help us?"),
                                        steps(me("Were we too late?"), act(() -> finaleEnd(p))),
                                        steps(me("Why would you help us?"), act(() -> finaleEnd(p))))),
                        steps(me("I will keep the wand."), act(() -> finaleEnd(p)))),
                END);
    }
    private List<Step> finaleEnd(Player p) {
        return steps(say(SARADOMIN, "Very well. Take these rewards for your service."),
                menu("Select an Option", labels("Teleport me to Edgeville.", "I will stay in the tombs."),
                        steps(me("Teleport me to Edgeville."),
                                perform(() -> { if (q.finish(p)) p.setNextWorldTile(new com.rs.game.WorldTile(MONASTERY)); }), END),
                        steps(me("I will stay in the tombs."),
                                perform(() -> q.finish(p)), END)),
                END);
    }

    private List<Step> saraPost(Player p) {
        if (Native950QuestRewards.owed(p, q)) {
            return steps(say(SARADOMIN, "Your rewards await."),
                    perform(() -> q.claim(p)), END);
        }
        return steps(say(SARADOMIN, "The crypt remains open to you. Use the Skull of Remembrance."),
                menu("Select an Option", labels(
                        "About a title...",
                        "Replace my combat lamp.",
                        "Replace my prayer lamp.",
                        "Goodbye."),
                        steps(me("About a title..."), act(() -> titleMenu(p))),
                        steps(me("Replace my combat lamp."),
                                perform(() -> Native950QDeathOfChivalryLamps.replace(q, p, LAMP_COMBAT)), END),
                        steps(me("Replace my prayer lamp."),
                                perform(() -> Native950QDeathOfChivalryLamps.replace(q, p, LAMP_PRAYER)), END),
                        steps(me("Goodbye."), END)),
                END);
    }
    private List<Step> titleMenu(Player p) {
        return steps(menu("Choose a knightly title:", labels("the Gallant", "the Pious", "the Brave", "the Valiant"),
                steps(perform(() -> setTitle(p, 1)), END),
                steps(perform(() -> setTitle(p, 2)), END),
                steps(perform(() -> setTitle(p, 3)), END),
                steps(perform(() -> setTitle(p, 4)), END)));
    }
    private void setTitle(Player p, int title) {
        if (!q.valid(p) || q.stage(p) < COMPLETE) return;
        int next = withTitle(q.questFlags(p), title);
        if (q.legalRow(COMPLETE, next | (q.flags(p) & Native950QuestRewards.DELIVERED)))
            q.set(p, COMPLETE, next | (q.flags(p) & Native950QuestRewards.DELIVERED));
        p.sendMessage("You are now known as " + p.getDisplayName() + " the "
                + (title == 1 ? "Gallant" : title == 2 ? "Pious" : title == 3 ? "Brave" : "Valiant") + ".");
    }
}
