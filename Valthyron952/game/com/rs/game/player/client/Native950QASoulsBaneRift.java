package com.rs.game.player.client;

import com.rs.game.ForceTalk;
import com.rs.game.Hit;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.game.player.client.Native950QuestScript.Step;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.BooleanSupplier;

import static com.rs.game.player.client.Native950QASoulsBane.*;
import static com.rs.game.player.client.Native950QuestScript.*;

/**
 * Instanced Tolna's rift: rage / fear / confusion / hopelessness / Tolna heads, plus post-quest training.
 * Source map region 12113 (chunks 376,648 size 8x8), planes 0-1.
 */
final class Native950QASoulsBaneRift implements Native950QuestInstances.Callbacks {
    static final Native950Instances.Template TEMPLATE = new Native950Instances.Template("souls-bane-rift", RAGE_LAND,
            new Native950Instances.Copy(376, 648, 8, 8, 0, 0, 0, 0, 0),
            new Native950Instances.Copy(376, 648, 8, 8, 1, 0, 0, 1, 0),
            new Native950Instances.Copy(376, 648, 8, 8, 2, 0, 0, 2, 0));

    private static final Object KEY = new Object();
    private static final int TAG_ANGRY = 0, TAG_REAPER = 1, TAG_CONF = 2, TAG_HOPE = 7, TAG_HEAD = 12, TAG_BRANA = 15;
    private static final String[] FEAR_LINES = {
            "Help me!", "Is anybody there?", "Ahhhh!", "What on Gielinor?", "Oh No!",
            "Who's that?", "Who's there?", "What's going on?", "Hello?", "I can't see!"
    };
    private static final String[] FEAR_AFTER = {
            "I don't like looking in these holes but I must!",
            "I don't feel quite so afraid now.",
            "These holes aren't that spooky.",
            "This isn't so scary after all!",
            "Phew, I don't feel so scared now. This feels like the figment of someone's imagination!"
    };
    private static final String[] HOPE_LINES = {
            "Is there any end to killing these monsters?",
            "This is hard work!",
            "I've almost killed them all now.",
            "Maybe if I kill one more?",
            "A bridge of hope! Tolna should feel that help is at hand by now!"
    };

    private final Native950QASoulsBane q;
    private Native950Instances.Instance instance;
    private Player owner;
    private final List<NPC> spawned = new ArrayList<NPC>();
    private boolean training;

    Native950QASoulsBaneRift(Native950QASoulsBane q) { this.q = q; }

    static Native950QASoulsBaneRift of(Player p) {
        Object o = p == null ? null : p.getTemporaryAttributtes().get(KEY);
        return o instanceof Native950QASoulsBaneRift ? (Native950QASoulsBaneRift) o : null;
    }

    boolean inside(Player p) {
        Native950QASoulsBaneRift r = of(p);
        return r != null && r.instance != null && !r.instance.released() && r.instance.containsTile(p);
    }

    void enterFromSurface(Player p) {
        if (!q.valid(p) || q.stage(p) < STARTED) {
            p.sendMessage("You must speak to Launa first.");
            return;
        }
        if (q.stage(p) == RETURNED) {
            p.sendMessage("You must talk to Tolna next to the entrance.");
            return;
        }
        if (Native950Instances.of(p) != null) {
            p.sendMessage("You are already somewhere private.");
            return;
        }
        clearRoomProgress(p);
        training = q.stage(p) >= COMPLETE;
        Native950QASoulsBaneRift session = new Native950QASoulsBaneRift(q);
        session.training = training;
        session.owner = p;
        try { session.instance = Native950QuestInstances.enter(p, TEMPLATE, session); }
        catch (RuntimeException refused) { p.sendMessage("The rift refuses you for now."); return; }
        if (session.instance == null) { p.sendMessage("The rift refuses you for now."); return; }
        p.getTemporaryAttributtes().put(KEY, session);
        WorldTile land = landTile(q.stage(p), training);
        p.setNextWorldTile(session.instance.tileOf(land));
        if (training) {
            session.spawnTraining();
            p.sendMessage("You climb into the rift's training cavern.");
            return;
        }
        p.sendMessage("You climb down into the rift.");
        if (q.stage(p) == STARTED) {
            p.sendMessage("Tolna's Voice: Why should I, Tolna, be trapped in such a wretched place?");
            p.sendMessage("Tolna's Voice: Arrghh, It's not fair! Feel my ANGER!");
            p.sendMessage("You have unlocked a new music track: Wrath and Ruin.");
        }
        session.populate(q.stage(p));
        q.publish(p);
    }

    private static WorldTile landTile(int stage, boolean train) {
        if (train || stage <= STARTED) return RAGE_LAND;
        if (stage == RAGE_DONE) return FEAR_LAND;
        if (stage == FEAR_DONE) return CONF_LAND;
        if (stage == CONF_DONE) return HOPE_LAND;
        return TOLNA_LAND;
    }

    void leaveToSurface(Player p, boolean ask) {
        if (ask && q.stage(p) < COMPLETE && incompleteRoom(p)) {
            BooleanSupplier guard = () -> true;
            p.getDialogueManager().startDialogue(new Native950QuestScript(() -> steps(
                    menu("Do you wish to leave?", labels(
                            "Yes, I don't mind starting this room again.",
                            "No, I'll finish this room first."),
                            steps(me("Yes, I don't mind starting this room again."),
                                    perform(() -> exitNow(p)), END),
                            steps(me("No, I'll finish this room first."), END)),
                    END), guard));
            return;
        }
        exitNow(p);
    }

    private boolean incompleteRoom(Player p) {
        int s = q.stage(p);
        if (s == STARTED && temp(p, ATTR_RAGE) > 0) return true;
        if (s == RAGE_DONE && temp(p, ATTR_FEAR) > 0 && temp(p, ATTR_FEAR) < FEAR_NEED) return true;
        if (s == FEAR_DONE && temp(p, ATTR_CONF) > 0 && temp(p, ATTR_CONF) < CONF_NEED) return true;
        if (s == CONF_DONE && temp(p, ATTR_HOPE) > 0) return true;
        return false;
    }

    private void exitNow(Player p) {
        clearRoomProgress(p);
        Native950QASoulsBaneRift r = of(p);
        if (r != null) r.releaseLocal();
        try {
            Native950Instances.Instance inst = Native950Instances.of(p);
            if (inst != null) inst.setReturnTile(p, SURFACE);
        } catch (RuntimeException ignore) { }
        Native950QuestInstances.leave(p);
        p.setNextWorldTile(SURFACE);
        p.sendMessage("You've returned to the entrance");
        q.publish(p);
    }

    private void releaseLocal() {
        for (NPC n : spawned) if (n != null && !n.hasFinished()) n.finish();
        spawned.clear();
        if (owner != null && of(owner) == this) owner.getTemporaryAttributtes().remove(KEY);
        instance = null;
    }

    @Override public void released(Native950Instances.Instance i) {
        if (i == instance) {
            clearRoomProgress(owner);
            releaseLocal();
        }
    }

    private void populate(int stage) {
        if (training) { spawnTraining(); return; }
        if (stage <= STARTED) spawnAngry();
        else if (stage == RAGE_DONE) { /* fear on demand via holes */ pickFearHole(owner); }
        else if (stage == FEAR_DONE) spawnConfusion();
        else if (stage == CONF_DONE) spawnHopeless();
        else if (stage >= HOPE_DONE && stage < HEADS_DEAD) spawnTolna();
        else if (stage == HEADS_DEAD) spawnTolnaTalk();
    }

    private NPC spawn(int id, WorldTile source, Native950NpcCombatProfile profile) {
        if (instance == null) return null;
        NPC n = Native950QuestInstances.spawn(instance, id, source, profile);
        if (n != null) spawned.add(n);
        return n;
    }

    private static Native950NpcCombatProfile profile(int id, int lp, int atk, int def) {
        try { return Native950QuestKills.bossProfile(id, lp, atk, def, 0, 1); }
        catch (RuntimeException missing) {
            Native950NpcCombatProfile cat = Native950QuestKills.catalogProfile(id);
            return cat != null ? cat : Native950QuestKills.bossProfile(id, lp, atk, def, 0, 1);
        }
    }

    private void spawnAngry() {
        int[] ids = {ANGRY_UNICORN, ANGRY_BEAR, ANGRY_RAT, ANGRY_GOBLIN};
        for (int i = 0; i < ANGRY_TILES.length; i++) {
            int id = ids[i % ids.length];
            spawn(id, ANGRY_TILES[i], profile(id, ANGRY_LP, 40, 20));
        }
    }

    private void spawnConfusion() {
        int real = ThreadLocalRandom.current().nextInt(CONF.length);
        tempSet(owner, ATTR_CONF_REAL, real);
        for (int i = 0; i < CONF.length; i++) {
            spawn(CONF[i], CONF_TILES[i], profile(CONF[i], CONF_LP, 35, 25));
        }
    }

    private void spawnHopeless() {
        tempSet(owner, ATTR_HOPE, 0);
        for (int i = 0; i < HOPE_TILES.length; i++) {
            NPC n = spawn(HOPE0, HOPE_TILES[i], profile(HOPE0, HOPE_LP, 30, 20));
            if (n != null) n.getTemporaryAttributtes().put("sbane-hope-i", i);
        }
    }

    private void spawnTolna() {
        spawn(BRANA, BRANA_TILE, null);
        if (q.stage(owner) < TOLNA_MET) {
            owner.sendMessage("Brana: Son! Is that you?");
            owner.sendMessage("Tolna: Why should I speak to you? Besides, I'm no longer the boy you once knew.");
            owner.sendMessage("Tolna: Ah, we have a visitor!");
            owner.sendMessage("Tolna: Hah! If that's the way you think, then you shall both die!");
            if (q.at(owner, HOPE_DONE)) q.set(owner, TOLNA_MET, 0);
        }
        tempSet(owner, ATTR_HEADS, 0);
        for (int i = 0; i < HEADS.length; i++) {
            spawn(HEADS[i], HEAD_TILES[i], profile(HEADS[i], HEAD_LP, 40, 30));
        }
    }

    private void spawnTolnaTalk() {
        spawn(BRANA, BRANA_TILE, null);
        spawn(TOLNA_TALK, HEAD_TILES[1], null);
    }

    private void spawnTraining() {
        int[][] rows = {
                {TRAIN_UNICORN, 3018, 5235}, {TRAIN_BEAR, 3022, 5230}, {TRAIN_RAT, 3026, 5236}, {TRAIN_GOBLIN, 3020, 5242},
                {TRAIN_FEAR, 3055, 5235}, {TRAIN_CONF, 3056, 5200}, {TRAIN_HOPE, 3026, 5195}
        };
        for (int[] row : rows) {
            spawn(row[0], new WorldTile(row[1], row[2], 0), Native950QuestKills.catalogProfile(row[0]));
        }
    }

    void takeWeapon(Player p) {
        if (!inside(p) || q.stage(p) >= RAGE_DONE) return;
        stripAnger(p);
        BooleanSupplier guard = () -> inside(p);
        p.getDialogueManager().startDialogue(new Native950QuestScript(() -> steps(
                menu("Which weapon would you like to take?", labels(
                        "The Sword", "The Spear", "The Maul", "The Battleaxe", "None"),
                        steps(perform(() -> giveWeapon(p, SWORD)), END),
                        steps(perform(() -> giveWeapon(p, SPEAR)), END),
                        steps(perform(() -> giveWeapon(p, MAUL)), END),
                        steps(perform(() -> giveWeapon(p, BATTLEAXE)), END),
                        steps(perform(() -> {
                            p.sendMessage("You didn't take any weapon");
                            tempSet(p, ATTR_WEAPON, 0);
                            q.publish(p);
                        }), END)),
                END), guard));
    }

    private void giveWeapon(Player p, int id) {
        stripAnger(p);
        if (!p.getInventory().hasFreeSlots()) { p.sendMessage("You need space for a weapon."); return; }
        p.getInventory().addItem(new Item(id, 1));
        tempSet(p, ATTR_WEAPON, id);
        q.publish(p);
    }

    void lookHole(Player p, int holeIndex) {
        if (!inside(p)) return;
        if (q.stage(p) >= FEAR_DONE) {
            p.sendMessage("There is nothing in there to be afraid of.");
            return;
        }
        if (q.stage(p) < RAGE_DONE) {
            p.sendMessage("I should deal with the anger room first.");
            return;
        }
        for (NPC n : spawned) {
            if (n != null && n.getId() == FEAR_REAPER && !n.hasFinished() && !n.isDead()) {
                p.sendMessage("A fear reaper is already after you!");
                return;
            }
        }
        int hole = temp(p, ATTR_FEAR_HOLE);
        if (hole <= 0) { pickFearHole(p); hole = temp(p, ATTR_FEAR_HOLE); }
        Random rng = ThreadLocalRandom.current();
        p.sendMessage(FEAR_LINES[rng.nextInt(FEAR_LINES.length)]);
        if (holeIndex + 1 != hole) return;
        NPC reaper = spawn(FEAR_REAPER, DARK_TILES[holeIndex],
                profile(FEAR_REAPER, REAPER_LP, 35, 25));
        if (reaper != null) {
            String refusal = Native950World.getInstance().nativeCombat().provoke(p, reaper);
            if (refusal != null) p.sendMessage(refusal);
        }
    }

    private void pickFearHole(Player p) {
        tempSet(p, ATTR_FEAR_HOLE, ThreadLocalRandom.current().nextInt(DARK_TILES.length) + 1);
    }

    void enterBlackHole(Player p) {
        if (!inside(p)) return;
        if (q.stage(p) < FEAR_DONE) {
            p.sendMessage("This door's darker than the rest. There is no WAY I'm going in there.");
            return;
        }
        p.setNextWorldTile(instance.tileOf(CONF_LAND));
        if (q.stage(p) == FEAR_DONE) {
            p.sendMessage("Tolna's Voice: Where am I? How long have I been here? Am I still the person I once was?");
            p.sendMessage("Tolna's Voice: Oh why am I so CONFUSED?");
            p.sendMessage("You have unlocked a new music track: Method of Madness.");
            clearRoomProgress(p);
            spawnConfusion();
        }
        q.publish(p);
    }

    void fromRageToFear(Player p) {
        if (!inside(p)) return;
        if (q.stage(p) < RAGE_DONE) {
            p.sendMessage("Fires block the way east.");
            return;
        }
        p.setNextWorldTile(instance.tileOf(FEAR_LAND));
        if (q.stage(p) == RAGE_DONE) {
            p.sendMessage("Tolna's Voice: It's so quiet and dark. I FEAR I may never escape this horrid place.");
            p.sendMessage("Tolna's Voice: Mum, Dad, help me!");
            p.sendMessage("Hmmm, no light sources. So why can I still see down here? This can't just be a simple dungeon.");
            p.sendMessage("You have unlocked a new music track: Fear and Loathing.");
            clearRoomProgress(p);
            pickFearHole(p);
        }
        q.publish(p);
    }

    void enterConfusionDoor(Player p, int id) {
        if (!inside(p)) return;
        if (q.stage(p) < CONF_DONE) {
            p.sendMessage("The door leads nowhere useful.");
            return;
        }
        p.setNextWorldTile(instance.tileOf(HOPE_LAND));
        if (q.stage(p) == CONF_DONE) {
            p.sendMessage("Tolna's Voice: What's the point? No-one will ever help me.");
            p.sendMessage("Tolna's Voice: I'm not worth anything. Will anyone ever combat my HOPELESSNESS?");
            p.sendMessage("You have unlocked a new music track: No Way Out.");
            clearRoomProgress(p);
            spawnHopeless();
        }
        q.publish(p);
    }

    void fromHopeToTolna(Player p) {
        if (!inside(p)) return;
        if (q.stage(p) < HOPE_DONE) {
            p.sendMessage("There is no bridge of hope yet.");
            return;
        }
        clearRoomProgress(p);
        p.setNextWorldTile(instance.tileOf(TOLNA_LAND));
        spawnTolna();
        q.publish(p);
    }

    String attackRefusal(Player p, NPC n) {
        int id = n.getId();
        if (id == BRANA || id == TOLNA_TALK || id == TOLNA_CUT) return "You can't attack them.";
        if (contains(ANGRY_NPCS, id) && q.stage(p) >= RAGE_DONE) return "Those creatures no longer threaten you.";
        return null;
    }

    int damage(Player p, NPC n, int requested, Hit.HitLook look) {
        int id = n.getId();
        if (contains(ANGRY_NPCS, id)) {
            int need = angerForNpc(id);
            int wielded = wieldedAnger(p);
            if (wielded != need) {
                p.sendMessage("You can't deal any damage!");
                return 0;
            }
            int boosted = Math.min(ANGRY_LP, Math.max(1, requested * 10));
            return boosted;
        }
        if (contains(CONF, id)) {
            int real = temp(p, ATTR_CONF_REAL);
            int idx = indexOf(CONF, id);
            if (idx != real) {
                p.sendMessage("Does this creature really exist?");
                Object hv = p.getTemporaryAttributtes().get(ATTR_CONF_HITS + "-" + id);
                int hits = (hv instanceof Integer ? (Integer) hv : 0) + 1;
                p.getTemporaryAttributtes().put(ATTR_CONF_HITS + "-" + id, hits);
                if (hits >= FAKE_HITS) {
                    p.sendMessage("That monster wasn't even real!");
                    n.setHitpoints(0);
                    n.sendDeath(p);
                }
                return 0;
            }
            return requested;
        }
        return requested;
    }

    void onNpcDeath(Player killer, NPC n) {
        if (!inside(killer) || training) return;
        int id = n.getId();
        if (contains(ANGRY_NPCS, id) && q.at(killer, STARTED)) {
            int rage = temp(killer, ATTR_RAGE) + 1;
            tempSet(killer, ATTR_RAGE, rage);
            q.publish(killer);
            if (rage >= RAGE_NEED) finishRage(killer);
            return;
        }
        if (id == FEAR_REAPER && q.at(killer, RAGE_DONE)) {
            int fear = temp(killer, ATTR_FEAR) + 1;
            tempSet(killer, ATTR_FEAR, fear);
            if (fear <= FEAR_AFTER.length) killer.sendMessage(FEAR_AFTER[Math.min(fear, FEAR_AFTER.length) - 1]);
            q.publish(killer);
            if (fear >= FEAR_NEED) finishFear(killer);
            else pickFearHole(killer);
            return;
        }
        if (contains(CONF, id) && q.at(killer, FEAR_DONE)) {
            int real = temp(killer, ATTR_CONF_REAL);
            if (indexOf(CONF, id) != real) return;
            killer.sendMessage("Those other monsters were just hallucinations!");
            int conf = temp(killer, ATTR_CONF) + 1;
            tempSet(killer, ATTR_CONF, conf);
            q.publish(killer);
            despawnConfusion();
            if (conf >= CONF_NEED) finishConfusion(killer);
            else spawnConfusion();
            return;
        }
        if (contains(HOPE_FORMS, id) && q.at(killer, CONF_DONE)) {
            handleHopeDeath(killer, n);
            return;
        }
        if (contains(HEADS, id) && (q.at(killer, TOLNA_MET) || q.at(killer, HOPE_DONE))) {
            int heads = temp(killer, ATTR_HEADS) + 1;
            tempSet(killer, ATTR_HEADS, heads);
            if (heads >= 3) finishHeads(killer);
        }
    }

    private void finishRage(Player p) {
        p.setNextForceTalk(new ForceTalk("Wow! How did I do that? There is something truly mental about this place!"));
        for (NPC n : new ArrayList<NPC>(spawned)) {
            if (n != null && contains(ANGRY_NPCS, n.getId()) && !n.hasFinished()) {
                n.setHitpoints(0);
                n.sendDeath(p);
            }
        }
        stripAnger(p);
        p.getSkills().addXp(Skills.ATTACK, RAGE_ATTACK_XP);
        p.sendMessage("Launa: Where are you going?");
        p.sendMessage("Tolna: I can't live with your rules any more. Mother.");
        p.sendMessage("Tolna: I'm tired of working hard for very little money. There's great wealth that's mine for the taking!");
        if (q.advance(p, STARTED, RAGE_DONE)) q.publish(p);
    }

    private void finishFear(Player p) {
        p.sendMessage("A cutscene plays of Tolna falling into the rift...");
        if (q.advance(p, RAGE_DONE, FEAR_DONE)) q.publish(p);
    }

    private void finishConfusion(Player p) {
        p.sendMessage("Aha! The exit is now clear! This Tolna's mind really is a mess.");
        p.sendMessage("Tolna: Leave me... But I don't want to... How can you say that...");
        if (q.advance(p, FEAR_DONE, CONF_DONE)) q.publish(p);
    }

    private void despawnConfusion() {
        for (NPC n : new ArrayList<NPC>(spawned)) {
            if (n != null && contains(CONF, n.getId()) && !n.hasFinished()) n.finish();
        }
    }

    private void handleHopeDeath(Player killer, NPC n) {
        int form = indexOf(HOPE_FORMS, n.getId());
        if (form < 0) return;
        Object idxObj = n.getTemporaryAttributtes().get("sbane-hope-i");
        int slot = idxObj instanceof Integer ? (Integer) idxObj : 0;
        if (slot < 0 || slot >= HOPE_TILES.length) slot = 0;
        if (form < HOPE_FORMS_NEED - 1) {
            int nextId = HOPE_FORMS[form + 1];
            NPC next = spawn(nextId, HOPE_TILES[slot], profile(nextId, HOPE_LP - form * 200, 30, 20));
            if (next != null) {
                next.getTemporaryAttributtes().put("sbane-hope-i", slot);
                killer.sendMessage("These monsters seem to draw away your very lifeforce!");
            }
            return;
        }
        int done = temp(killer, ATTR_HOPE) + 1;
        tempSet(killer, ATTR_HOPE, done);
        if (done <= HOPE_LINES.length) killer.sendMessage(HOPE_LINES[done - 1]);
        if (done >= HOPE_NEED) {
            if (q.advance(killer, CONF_DONE, HOPE_DONE)) {
                killer.sendMessage("A bridge of hope appears across the rift!");
                q.publish(killer);
            }
        }
    }

    private void finishHeads(Player p) {
        for (NPC n : new ArrayList<NPC>(spawned)) {
            if (n != null && contains(HEADS, n.getId()) && !n.hasFinished()) n.finish();
        }
        if (q.stage(p) == HOPE_DONE) q.set(p, TOLNA_MET, 0);
        if (q.advance(p, TOLNA_MET, HEADS_DEAD) || q.at(p, HEADS_DEAD)) {
            spawnTolnaTalk();
            p.sendMessage("Tolna returns to his human form.");
            q.publish(p);
        }
    }

    static int indexOf(int[] ids, int id) {
        for (int i = 0; i < ids.length; i++) if (ids[i] == id) return i;
        return -1;
    }
}
