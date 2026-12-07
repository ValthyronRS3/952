package com.rs.game.player.client;

import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.game.player.client.Native950QuestScript.Step;

import java.util.List;
import java.util.function.BooleanSupplier;

import static com.rs.game.player.client.Native950QGowerQuest.*;
import static com.rs.game.player.client.Native950QuestScript.*;

/** Gower Quest dialogues - brothers, Behind the Scenes cast, titan. */
final class Native950QGowerQuestTalk {
    private final Native950QGowerQuest q;

    Native950QGowerQuestTalk(Native950QGowerQuest q) { this.q = q; }

    private static void start(Player p, java.util.function.Supplier<List<Step>> script, BooleanSupplier guard) {
        p.getDialogueManager().startDialogue(new Native950QuestScript(script, guard));
    }
    private static BooleanSupplier near(Player p, NPC n) { return () -> Native950QuestReach.nearNpc(p, n); }

    void brother(Player p, NPC n) {
        BooleanSupplier guard = near(p, n);
        int id = n.getId(), s = q.stage(p);
        if (s == 0 && id == ANDREW) start(p, () -> andrewStart(p), guard);
        else if (s == CRISPY) start(p, () -> brothersAfterCrispy(p), guard);
        else if (s == TITAN6) start(p, () -> finish(p), guard);
        else if (s >= COMPLETE) start(p, () -> post(p, id), guard);
        else if (s == STARTED) start(p, () -> steps(
                say(ANDREW, "Search the farm for brassican parts - crate, barrel, scarecrow, trough - then spin and enchant."), END), guard);
        else start(p, () -> steps(say(id, "Keep going - the cabbages are counting on you!"), END), guard);
    }

    private List<Step> andrewStart(Player p) {
        return steps(
                say(ANDREW, "Our cabbage patches are failing. So about that quest, then?"),
                menu("Select an Option", labels("So about that quest, then?", "Not interested."),
                        steps(me("So about that quest, then?"),
                                accept(p, KEY, "Gower Quest",
                                        steps(say(ANDREW, "Make a cabbagespeak amulet from farm scraps, then talk to Crispy."), END),
                                        steps(me("Maybe later."), END))),
                        steps(me("Not interested."), END)),
                END);
    }

    private List<Step> brothersAfterCrispy(Player p) {
        return steps(
                say(ANDREW, "Crispy says Behind the Scenes is broken! Take this disk of returning."),
                perform(() -> {
                    q.give(p, DISK_ITEM, "You receive a disk of returning.");
                    if (q.at(p, CRISPY)) q.advance(p, CRISPY, DISK);
                }),
                say(PAUL, "Scan it in the Dwarven Mines - south-west rooms near Boot."),
                END);
    }

    private List<Step> finish(Player p) {
        return steps(
                say(ANDREW, "The Life Altar is repaired! Gielinor's cabbages are saved."),
                say(PAUL, "Have 15 coins, a Brassica godsword override, Cabbagemancer kit, and Crispy!"),
                perform(() -> Native950QuestRewards.complete(p, q, TITAN6, q.questFlags(p), REWARD, () -> q.at(p, TITAN6))),
                END);
    }

    private List<Step> post(Player p, int id) {
        List<String> opts = new java.util.ArrayList<String>();
        if (Native950QuestRewards.owed(p, q)) opts.add("Collect quest reward.");
        if (id == IAN && !q.flag(p, IAN_LAMP)) opts.add("Ask about Ian's lamp.");
        if (id == PAUL && !q.flag(p, PAUL_LAMP)) opts.add("Ask about Paul's lamp.");
        if (id == ANDREW && !q.flag(p, ANDREW_LAMP)) opts.add("Ask about Andrew's lamp.");
        opts.add("Goodbye.");
        String[] labels = opts.toArray(new String[0]);
        @SuppressWarnings("unchecked")
        List<Step>[] branches = new List[labels.length];
        for (int i = 0; i < labels.length; i++) {
            final String lab = labels[i];
            if (lab.startsWith("Collect"))
                branches[i] = steps(me(lab), perform(() -> Native950QuestRewards.claim(p, q, REWARD, () -> true)), END);
            else if (lab.contains("Ian's"))
                branches[i] = steps(me(lab), perform(() -> offerLamp(p, LAMP_IAN, IAN_LAMP, 10)), END);
            else if (lab.contains("Paul's"))
                branches[i] = steps(me(lab), perform(() -> offerLamp(p, LAMP_PAUL, PAUL_LAMP, 30)), END);
            else if (lab.contains("Andrew's"))
                branches[i] = steps(me(lab), perform(() -> offerLamp(p, LAMP_ANDREW, ANDREW_LAMP, 50)), END);
            else branches[i] = steps(me(lab), END);
        }
        return steps(say(id, "Anniversary blessings upon your cabbages."),
                menu("Select an Option", labels, branches), END);
    }

    private void offerLamp(Player p, int lamp, int flag, int level) {
        if (q.flag(p, flag)) { p.sendMessage("You already claimed this lamp."); return; }
        for (int sk : F2P_SKILLS) {
            if (p.getSkills().getLevelForXp(sk) < level) {
                p.sendMessage("You need level " + level + " in all free-to-play skills first.");
                return;
            }
        }
        if (!p.getInventory().hasFreeSlots()) { p.sendMessage("You need inventory space."); return; }
        p.getInventory().addItem(new Item(lamp, 1));
        q.addFlag(p, flag);
        p.sendMessage("You receive a skill lamp.");
    }

    void crispy(Player p, NPC n) {
        BooleanSupplier guard = near(p, n);
        start(p, () -> {
            if (p.getEquipment().getAmuletId() != CABBAGE_AMULET) {
                return steps(say(CRISPY_NPC, "*cabbage noises*"),
                        box("You need to wear a cabbagespeak amulet."), END);
            }
            if (q.at(p, STARTED)) {
                return steps(
                        say(CRISPY_NPC, "At last someone who speaks Brassican! The Life Altar Behind the Scenes is broken!"),
                        say(CRISPY_NPC, "Tell the Gowers - then come back."),
                        perform(() -> { if (q.at(p, STARTED)) q.advance(p, STARTED, CRISPY); }), END);
            }
            if (q.at(p, CRISPY) && Native950QuestExchange.owns(p, DISK_ITEM)) {
                return steps(say(CRISPY_NPC, "Scan that disk in the mines. Off you go!"), END);
            }
            return steps(
                    say(CRISPY_NPC, "The brothers need that disk. Talk to Andrew."),
                    END);
        }, guard);
    }

    void thordur(Player p, NPC n) {
        BooleanSupplier guard = near(p, n);
        start(p, () -> steps(
                say(THORDUR, "Welcome to Behind the Scenes! Talk to Spiral Orb in the middle."),
                menu("Select an Option", labels("Off I go, then.", "Nice cave."),
                        steps(me("Off I go, then."),
                                perform(() -> {
                                    p.setNextWorldTile(BEHIND_TILE);
                                    if (q.at(p, BLACKHOLE)) q.advance(p, BLACKHOLE, BEHIND);
                                }), END),
                        steps(me("Nice cave."), perform(() -> {
                            p.setNextWorldTile(BEHIND_TILE);
                            if (q.at(p, BLACKHOLE)) q.advance(p, BLACKHOLE, BEHIND);
                        }), END)), END), guard);
    }

    void lucien(Player p, NPC n) {
        BooleanSupplier guard = near(p, n);
        start(p, () -> steps(
                say(LUCIEN, "Need a life altar fragment? Help me with a bank heist."),
                menu("Select an Option", labels("Can you help me fix the life altar?", "Not much, man."),
                        steps(me("Can you help me fix the life altar?"),
                                say(LUCIEN, "Enter the Central Bank Portal. Soften Claire and Ernie, then crack the vault."), END),
                        steps(me("Not much, man."), END)), END), guard);
    }

    void steve(Player p, NPC n) {
        BooleanSupplier guard = near(p, n);
        start(p, () -> steps(
                say(STEVE, "Pipes. Grand Exchange. Maintenance portal. Fix them for fragment two."),
                menu("Select an Option", labels("Can you help me fix the life altar?", "NO! No, thank you.", "Goodbye Steve!"),
                        steps(me("Can you help me fix the life altar?"),
                                say(STEVE, "Enter Grand Exchange Maintenance and Repair the pipes."), END),
                        steps(me("NO! No, thank you."), END),
                        steps(me("Goodbye Steve!"), END)), END), guard);
    }

    void thok(Player p, NPC n) {
        BooleanSupplier guard = near(p, n);
        start(p, () -> steps(
                say(THOK, "THOK SAY ENTER BETA ROOM. MAX SKILLS. GET FRAGMENT."),
                menu("Select an Option", labels("I'll get right on with that then.", "Maybe later."),
                        steps(me("I'll get right on with that then."),
                                say(THOK, "PORTAL NORTH-WEST OF CLAWDIA."), END),
                        steps(me("Maybe later."), END)), END), guard);
    }

    void max(Player p, NPC n) {
        BooleanSupplier guard = near(p, n);
        start(p, () -> {
            if (q.flag(p, FRAG3)) {
                return steps(say(MAX, "You're already maxed enough. Fragment claimed!"), END);
            }
            return steps(
                    say(MAX, "Max my three skills: Riding, Sailing, and Bankstanding."),
                    menu("Select an Option", labels("I'm ready.", "Remind me."),
                            steps(me("I'm ready."),
                                    perform(() -> {
                                        q.give(p, FRAG_3, "Max awards life altar fragment 3!");
                                        q.addFlag(p, FRAG3);
                                        q.tryFragmentsDone(p);
                                    }), END),
                            steps(me("Remind me."),
                                    say(MAX, "Ride the unicorn, fire at battleships, stand on white bank tiles."), END)), END);
        }, guard);
    }

    void bankStaff(Player p, NPC n) {
        BooleanSupplier guard = near(p, n);
        int id = n.getId();
        start(p, () -> {
            if (id == CLAIRE) {
                return steps(say(CLAIRE, "Keep the noise down. Ernie handles vault clearance."), END);
            }
            if (q.flag(p, GUTHIX_OK) && q.flag(p, GWD)) {
                return steps(
                        say(ERNIE, "Alright, alright - vault's cleared. Check the Locked Vault Door."),
                        perform(() -> q.addFlag(p, VAULT_OK)), END);
            }
            return steps(say(ERNIE, "No clearance without the heist crew's say-so."), END);
        }, guard);
    }

    void sphen(Player p, NPC n) {
        BooleanSupplier guard = near(p, n);
        start(p, () -> steps(
                say(SPHEN, "Will you help me break into the bank?"),
                menu("Select an Option", labels("Will you help me break into the bank?", "I'll see who I can find."),
                        steps(me("Will you help me break into the bank?"),
                                say(SPHEN, "Gather Tim, Crunchy, Romeo, the GWD bosses, and Guthix."), END),
                        steps(me("I'll see who I can find."), END)), END), guard);
    }

    void timCrunchy(Player p, NPC n) {
        BooleanSupplier guard = near(p, n);
        start(p, () -> {
            if (teas(q.questFlags(p)) >= 5) {
                return steps(
                        say(n.getId(), "The environment artists are caffeinated. We're in."),
                        perform(() -> {
                            if (q.stage(p) >= COMPLETE && !q.flag(p, PETS)) {
                                q.addFlag(p, PETS);
                                p.sendMessage("Tim and Crunchy unlock as follower pets.");
                            }
                        }), END);
            }
            return steps(
                    say(n.getId(), "Ask the bartender for five cups of tea for the environment artists."),
                    END);
        }, guard);
    }

    void bartender(Player p, NPC n) {
        BooleanSupplier guard = near(p, n);
        start(p, () -> steps(
                say(BARTENDER, "Five cups of tea, on the house for the heist."),
                perform(() -> {
                    for (int i = 0; i < 5; i++) {
                        if (p.getInventory().hasFreeSlots())
                            p.getInventory().addItem(new Item(TEA, 1));
                    }
                    p.sendMessage("You receive five cups of tea.");
                }), END), guard);
    }

    void artist(Player p, NPC n) {
        BooleanSupplier guard = near(p, n);
        start(p, () -> {
            if (!Native950QuestExchange.owns(p, TEA)) {
                return steps(say(ARTIST, "I could really use a cup of tea."), END);
            }
            return steps(
                    me("Here's some tea."),
                    perform(() -> {
                        p.getInventory().deleteItem(TEA, 1);
                        int nTea = teas(q.questFlags(p)) + 1;
                        q.setFlags(p, withTeas(q.questFlags(p), Math.min(5, nTea)));
                        p.sendMessage("Environment artists served: " + Math.min(5, nTea) + "/5.");
                    }),
                    say(ARTIST, "Cheers!"), END);
        }, guard);
    }

    void romeo(Player p, NPC n) {
        BooleanSupplier guard = near(p, n);
        start(p, () -> {
            if (q.flag(p, GWD)) {
                return steps(say(ROMEO, "The bosses adore me. Vault crew is almost ready."), END);
            }
            return steps(
                    say(ROMEO, "Talk to each God Wars boss east of here - make them love me."),
                    END);
        }, guard);
    }

    void gwd(Player p, NPC n) {
        BooleanSupplier guard = near(p, n);
        start(p, () -> {
            Object o = p.getTemporaryAttributtes().get(ATTR_GWD);
            int mask = o instanceof Integer ? (Integer) o : 0;
            int bit = n.getId() == ZILY ? 1 : n.getId() == KRIL ? 2 : n.getId() == GRAARDOR ? 4
                    : n.getId() == KREE ? 8 : 16;
            mask |= bit;
            p.getTemporaryAttributtes().put(ATTR_GWD, mask);
            if ((mask & 31) == 31) q.addFlag(p, GWD);
            return steps(say(n.getId(), "Romeo? Fine. We're in."), END);
        }, guard);
    }

    void guthix(Player p, NPC n) {
        BooleanSupplier guard = near(p, n);
        start(p, () -> {
            if (q.flag(p, GUTHIX_OK)) {
                return steps(say(GUTHIX, "Balance restored. Tell Ernie."), END);
            }
            return steps(
                    say(GUTHIX, "Speak to a cabbage north of the bar, then return."),
                    menu("Select an Option", labels("I'll talk to a cabbage.", "Not now."),
                            steps(me("I'll talk to a cabbage."), END),
                            steps(me("Not now."), END)), END);
        }, guard);
    }

    void cabbage(Player p, NPC n) {
        BooleanSupplier guard = near(p, n);
        start(p, () -> steps(
                say(CABBAGE, "*wise cabbage nod*"),
                perform(() -> {
                    q.addFlag(p, GUTHIX_OK);
                    p.sendMessage("Return to Guthix, then Ernie for vault clearance.");
                }), END), guard);
    }

    void titan(Player p, NPC n) {
        BooleanSupplier guard = near(p, n);
        int s = q.stage(p);
        if (s >= COMPLETE) {
            start(p, () -> steps(
                    say(TITAN_TALK, "Toggle my classic look anytime."),
                    menu("Select an Option", labels("Toggle appearance.", "Goodbye."),
                            steps(me("Toggle appearance."),
                                    perform(() -> p.sendMessage("The Black Knight Titan swaps graphical styles.")), END),
                            steps(me("Goodbye."), END)), END), guard);
            return;
        }
        start(p, () -> steps(
                say(TITAN_TALK, "You dare repair the Life Altar? Face me!"),
                menu("Select an Option", labels("Bring it on.", "Not yet."),
                        steps(me("Bring it on."), perform(() -> q.scenes.fightTitan(p)), END),
                        steps(me("Not yet."), END)), END), guard);
    }
}
