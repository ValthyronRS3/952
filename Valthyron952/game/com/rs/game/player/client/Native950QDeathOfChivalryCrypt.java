package com.rs.game.player.client;

import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.game.player.client.Native950QuestScript.Step;

import java.util.Arrays;
import java.util.List;

import static com.rs.game.player.client.Native950QDeathOfChivalry.*;
import static com.rs.game.player.client.Native950QuestScript.*;

/**
 * Crypt combat (knights, Fern, Owen zombies, Dawn + skeleton waves), cage/supply, tile puzzle, coffins, cabbage.
 */
final class Native950QDeathOfChivalryCrypt {
    static final int TAG_K0 = 0, TAG_K1 = 1, TAG_K2 = 2, TAG_FERN = 3, TAG_OWEN = 4, TAG_Z0 = 5, TAG_Z1 = 6, TAG_DAWN = 7;
    static final int TAG_SK0 = 8, TAG_SK1 = 9, TAG_SK2 = 10, TAG_SK3 = 11;

    private Native950QDeathOfChivalryCrypt() { }

    private static void start(Player p, java.util.function.Supplier<List<Step>> script) {
        p.getDialogueManager().startDialogue(new Native950QuestScript(script, () -> Native950QuestReach.ready(p)));
    }

    static void clear(Native950QDeathOfChivalry q, Player p) {
        if (p == null) return;
        for (int t = 0; t <= 14; t++) Native950QuestKills.retire(p, q, t);
        p.getTemporaryAttributtes().remove(PUZZLE);
        p.getTemporaryAttributtes().remove(PUZZLE_FIRST);
        p.getTemporaryAttributtes().remove(DAWN_WAVE);
    }

    static String attackRefusal(Native950QDeathOfChivalry q, Player p, NPC n) {
        if (n == null || Native950QuestNpcs.owner(n) == null) return null;
        return Native950QuestNpcs.owner(n) == p ? null : "That is not your opponent.";
    }

    static int damage(Native950QDeathOfChivalry q, Player p, NPC n, int requested) {
        if (n == null || n.getId() != DAWN_ATTACK || Native950QuestNpcs.owner(n) != p) return requested;
        int max = n.getMaxHitpoints(), hp = n.getHitpoints();
        Object wave = p.getTemporaryAttributtes().get(DAWN_WAVE);
        int done = wave instanceof Integer ? (Integer) wave : 0;
        int after = Math.max(0, hp - requested);
        if (done < 1 && after * 100 <= max * 75) spawnSkeletons(q, p, 1);
        else if (done < 2 && after * 100 <= max * 50) spawnSkeletons(q, p, 2);
        else if (done < 3 && after * 100 <= max * 25) spawnSkeletons(q, p, 3);
        return requested;
    }

    private static void spawnSkeletons(Native950QDeathOfChivalry q, Player p, int wave) {
        p.getTemporaryAttributtes().put(DAWN_WAVE, wave);
        int[] ids = {SKEL_W, SKEL_W2, SKEL_A, SKEL_M};
        int[] tags = {TAG_SK0, TAG_SK1, TAG_SK2, TAG_SK3};
        for (int i = 0; i < 4; i++) {
            Native950QuestKills.retire(p, q, tags[i]);
            WorldTile t = new WorldTile(p.getX() + (i % 2 == 0 ? -1 : 1), p.getY() + (i < 2 ? -1 : 1), p.getPlane());
            Native950NpcCombatProfile profile = profile(p, ids[i], 0.35);
            if (profile != null) Native950QuestKills.summonBoss(p, q, tags[i], ids[i], t, profile);
        }
        p.sendMessage("Dawn summons skeletons!");
    }

    static Native950NpcCombatProfile profile(Player p, int npcId, double factor) {
        try {
            return Native950QuestKills.bossProfile(npcId, scaledLife(p, factor), 50, 50, Native950CombatStyles.MELEE, 1);
        } catch (RuntimeException missing) {
            Native950NpcCombatProfile cat = Native950QuestKills.catalogProfile(npcId);
            return cat;
        }
    }

    static void ensureKnights(Native950QDeathOfChivalry q, Player p) {
        if (!q.at(p, CRYPT)) return;
        WorldTile[] homes = {new WorldTile(95, 980, 0), new WorldTile(100, 978, 0), new WorldTile(90, 978, 0)};
        int[] ids = {KNIGHT_A, KNIGHT_B, KNIGHT_C};
        int[] tags = {TAG_K0, TAG_K1, TAG_K2};
        for (int i = 0; i < 3; i++) {
            NPC n = Native950QuestKills.find(p, q, tags[i]);
            if (n != null && !n.hasFinished() && !n.isDead()) continue;
            Native950NpcCombatProfile profile = profile(p, ids[i], 0.55);
            if (profile != null) Native950QuestKills.summonBoss(p, q, tags[i], ids[i], homes[i], profile);
        }
    }

    static void startFern(Native950QDeathOfChivalry q, Player p) {
        if (!q.at(p, DAWN_FREE)) return;
        Native950QuestKills.retire(p, q, TAG_FERN);
        Native950NpcCombatProfile profile = profile(p, FERN_ATTACK, 0.8);
        WorldTile at = new WorldTile(FERN_TILE);
        if (profile != null) Native950QuestKills.summonBoss(p, q, TAG_FERN, FERN_ATTACK, at, profile);
    }

    static void onDeath(Native950QDeathOfChivalry q, Player killer, NPC n) {
        if (killer == null || n == null || !q.valid(killer)) return;
        if (!Native950QuestKills.creditOnce(q, killer, n)) return;
        int id = n.getId();
        if (id == KNIGHT_A || id == KNIGHT_B || id == KNIGHT_C) {
            if (!q.at(killer, CRYPT)) return;
            WorldTile at = new WorldTile(n);
            int body = id == KNIGHT_A ? KNIGHT_BODY_A : id == KNIGHT_B ? KNIGHT_BODY_B : KNIGHT_BODY_C;
            int tag = id == KNIGHT_A ? TAG_K0 : id == KNIGHT_B ? TAG_K1 : TAG_K2;
            Native950QuestKills.retire(killer, q, tag);
            Native950QuestKills.summon(killer, q, tag, body, at, 0);
            if (allKnightsDown(q, killer)) {
                // wait for key from search
            }
            return;
        }
        if (id == FERN_ATTACK) {
            Native950QuestKills.retire(killer, q, TAG_FERN);
            if (q.at(killer, DAWN_FREE)) {
                q.set(killer, FERN_DEAD, q.questFlags(killer));
                killer.getSkills().addNative950RewardXp(Skills.STRENGTH, 125);
                killer.sendMessage("You gain 125 Strength XP as the portcullis opens.");
            }
            return;
        }
        if (id == OWEN_ZOMBIE || id == ZOMBIE_A || id == ZOMBIE_B) {
            checkOwenWaveClear(q, killer);
            return;
        }
        if (id == DAWN_ATTACK) {
            WorldTile at = new WorldTile(n);
            Native950QuestKills.retire(killer, q, TAG_DAWN);
            for (int t = TAG_SK0; t <= TAG_SK3; t++) Native950QuestKills.retire(killer, q, t);
            Native950QuestKills.summon(killer, q, TAG_DAWN, DAWN_CORPSE, at, 0);
            if (q.at(killer, OWEN_DEAD)) q.set(killer, DAWN_DEAD, q.questFlags(killer));
            return;
        }
        if (id == SKEL_W || id == SKEL_W2 || id == SKEL_A || id == SKEL_M) {
            // wave trash
        }
    }

    private static boolean allKnightsDown(Native950QDeathOfChivalry q, Player p) {
        for (int tag : new int[]{TAG_K0, TAG_K1, TAG_K2}) {
            NPC n = Native950QuestKills.find(p, q, tag);
            if (n == null) return false;
            int id = n.getId();
            if (id != KNIGHT_BODY_A && id != KNIGHT_BODY_B && id != KNIGHT_BODY_C) return false;
        }
        return true;
    }

    private static void checkOwenWaveClear(Native950QDeathOfChivalry q, Player p) {
        if (!q.at(p, WAND_READY)) return;
        NPC owen = Native950QuestKills.find(p, q, TAG_OWEN);
        NPC z0 = Native950QuestKills.find(p, q, TAG_Z0);
        NPC z1 = Native950QuestKills.find(p, q, TAG_Z1);
        boolean owenDead = owen == null || owen.isDead() || owen.hasFinished() || owen.getId() == OWEN_CORPSE;
        boolean z0Dead = z0 == null || z0.isDead() || z0.hasFinished();
        boolean z1Dead = z1 == null || z1.isDead() || z1.hasFinished();
        if (owenDead && z0Dead && z1Dead) {
            Native950QuestKills.retire(p, q, TAG_OWEN);
            Native950QuestKills.summon(p, q, TAG_OWEN, OWEN_CORPSE, new WorldTile(OWEN_FIGHT), 0);
            // stage advances when shield taken
        }
    }

    static void searchNpc(Native950QDeathOfChivalry q, Player p, NPC n) {
        int id = n.getId();
        if (id == KNIGHT_BODY_A || id == KNIGHT_BODY_B || id == KNIGHT_BODY_C) {
            if (q.flag(p, KEY_FLAG) || Native950QuestExchange.owns(p, CAGE_KEY)) {
                p.sendMessage("You already have the cage door key."); return;
            }
            if (!allKnightsDown(q, p) && q.at(p, CRYPT)) {
                p.sendMessage("Defeat all three knights first."); return;
            }
            boolean ok = Native950QuestExchange.exchange(p, new Item[0], new Item[]{new Item(CAGE_KEY)}, () -> q.word(p),
                    () -> q.valid(p) && q.stage(p) >= CRYPT && !q.flag(p, KEY_FLAG),
                    () -> {
                        int next = q.questFlags(p) | KEY_FLAG;
                        if (q.at(p, CRYPT)) q.set(p, KNIGHTS_DEAD, next);
                        else q.set(p, q.stage(p), next);
                    });
            if (ok) p.sendMessage("You find a cage door key.");
            else p.sendMessage("You need space for the key.");
            return;
        }
        if (id == OWEN_CORPSE) {
            if (q.flag(p, OWEN_SHIELD) || Native950QuestExchange.owns(p, SHIELD)) {
                p.sendMessage("You already took Owen's shield."); return;
            }
            boolean ok = Native950QuestExchange.exchange(p, new Item[0], new Item[]{new Item(SHIELD)}, () -> q.word(p),
                    () -> q.at(p, WAND_READY) || q.at(p, OWEN_DEAD),
                    () -> {
                        int next = q.questFlags(p) | OWEN_SHIELD;
                        q.set(p, OWEN_DEAD, next);
                        startDawn(q, p);
                    });
            if (ok) p.sendMessage("You take Sir Owen Sonde's shield.");
            else p.sendMessage("You need space for the shield.");
            return;
        }
        if (id == DAWN_CORPSE) {
            if (q.flag(p, DAWN_LOOT)) { p.sendMessage("You already searched Dawn."); return; }
            Item[] loot = {new Item(WAND), new Item(DAWN_KEY), new Item(SKULL)};
            boolean ok = Native950QuestExchange.exchange(p, new Item[0], loot, () -> q.word(p),
                    () -> q.at(p, DAWN_DEAD) && !q.flag(p, DAWN_LOOT),
                    () -> q.set(p, DAWN_DEAD, q.questFlags(p) | DAWN_LOOT));
            if (ok) p.sendMessage("You take the wand, Dawn's key and the Skull of Remembrance.");
            else p.sendMessage("You need more backpack space.");
            return;
        }
        if (id == GRAVES_BODY) {
            p.sendMessage("You find nothing more of use.");
        }
    }

    private static void startDawn(Native950QDeathOfChivalry q, Player p) {
        Native950QuestKills.retire(p, q, TAG_DAWN);
        p.getTemporaryAttributtes().put(DAWN_WAVE, 0);
        Native950NpcCombatProfile profile = profile(p, DAWN_ATTACK, 1.0);
        if (profile != null) Native950QuestKills.summonBoss(p, q, TAG_DAWN, DAWN_ATTACK, new WorldTile(DAWN_FIGHT), profile);
    }

    static void useObject(Native950QDeathOfChivalry q, Player p, WorldObject o, int option) {
        int id = o.getId();
        if (id == CAGE) {
            if (!q.at(p, KNIGHTS_DEAD) && q.stage(p) < KNIGHTS_DEAD) {
                p.sendMessage("Nothing interesting happens."); return;
            }
            if (!Native950QuestExchange.owns(p, CAGE_KEY) && !q.flag(p, KEY_FLAG)) {
                p.sendMessage("The cage is locked."); return;
            }
            start(p, () -> steps(box("You unlock the cage."),
                    perform(() -> Native950QuestKills.summon(p, q, 12, DAMSEL, new WorldTile(CAGE_TILE), 0)),
                    END));
            // Dawn talk advances stage
            return;
        }
        if (id == SUPPLY) {
            if (q.flag(p, RUNES_TAKEN)) { p.sendMessage("The crate is empty."); return; }
            Item[] runes = {new Item(FIRE_RUNE, 100), new Item(WATER_RUNE, 200)};
            boolean ok = Native950QuestExchange.exchange(p, new Item[0], runes, () -> q.word(p),
                    () -> q.valid(p) && q.stage(p) >= DAWN_FREE && !q.flag(p, RUNES_TAKEN),
                    () -> q.setFlags(p, RUNES_TAKEN | SUPPLY_DONE));
            if (ok) p.sendMessage("You take 100 fire runes and 200 water runes.");
            else p.sendMessage("You need space for the runes.");
            return;
        }
        if (id == MESSAGE_OBJ) {
            if (q.flag(p, MESSAGE_TAKEN)) { p.sendMessage("You already took the message."); return; }
            boolean ok = Native950QuestExchange.exchange(p, new Item[0], new Item[]{new Item(HANDWRITTEN)}, () -> q.word(p),
                    () -> q.valid(p) && !q.flag(p, MESSAGE_TAKEN),
                    () -> q.setFlags(p, MESSAGE_TAKEN));
            if (ok) p.sendMessage("You take a handwritten message.");
            return;
        }
        if (id == DOORWAY) {
            p.setNextWorldTile(new WorldTile(120, 926, 0));
            return;
        }
        if (id == PORTCULLIS_FERN) {
            if (q.stage(p) < DAWN_FREE) { p.sendMessage("Nothing interesting happens."); return; }
            if (q.stage(p) == DAWN_FREE) p.setNextWorldTile(new WorldTile(95, 884, 0));
            else p.setNextWorldTile(new WorldTile(95, 884, 0));
            return;
        }
        if (id == PORTCULLIS_TOMB) {
            if (q.stage(p) < OWEN_DEAD) { p.sendMessage("The portcullis is shut."); return; }
            p.setNextWorldTile(new WorldTile(SARA_CRYPT));
            return;
        }
        if (id == TOUCH_TILE) { touchTile(q, p, o); return; }
        if (id == BLOOD_WARD) { breach(q, p); return; }
        if (id == WAND_PEDESTAL) { takeWand(q, p); return; }
        if (id == PORTAL_CRYPT) {
            p.setNextWorldTile(new WorldTile(PORTAL_TILE));
            return;
        }
        if (id == COFFIN_40 || id == COFFIN_60 || id == COFFIN_80) { coffin(q, p, id); return; }
        if (id == SCORCH) { cabbage(q, p); return; }
    }

    private static void touchTile(Native950QDeathOfChivalry q, Player p, WorldObject o) {
        if (q.stage(p) < FERN_DEAD) { p.sendMessage("Nothing interesting happens."); return; }
        if (q.at(p, WAND_READY) || q.stage(p) > WAND_READY) { p.sendMessage("The puzzle is already solved."); return; }
        ensureTiles(p);
        int[] state = puzzle(p);
        int idx = tileSlot(o);
        if (idx < 0) { p.sendMessage("Nothing interesting happens."); return; }
        if (optionReset(o)) { Arrays.fill(state, -1); p.getTemporaryAttributtes().put(PUZZLE, state); p.sendMessage("You reset the tiles."); return; }
        // state: matched pairs bitmask in [8], first pick in [9], mistakes in [10]
        if (state.length < 11) state = new int[]{-1, -1, -1, -1, -1, -1, -1, -1, 0, -1, 0};
        int matched = state[8], first = state[9], mistakes = state[10];
        int pair = idx / 2;
        if (((matched >> pair) & 1) != 0) { p.sendMessage("That pair is already matched."); return; }
        if (first < 0) {
            state[9] = idx;
            p.getTemporaryAttributtes().put(PUZZLE, state);
            p.sendMessage("You touch the tile.");
            return;
        }
        int firstPair = first / 2;
        if (first == idx) return;
        if (firstPair == pair) {
            matched |= (1 << pair);
            state[8] = matched;
            state[9] = -1;
            p.getTemporaryAttributtes().put(PUZZLE, state);
            p.sendMessage("The tiles match!");
            if (matched == 0xFF) {
                q.set(p, WAND_READY, q.questFlags(p));
                p.sendMessage("The blood ward weakens.");
            }
            return;
        }
        mistakes++;
        state[10] = mistakes;
        state[9] = -1;
        p.getTemporaryAttributtes().put(PUZZLE, state);
        p.sendMessage("The tiles do not match.");
        if (mistakes >= 8) {
            Arrays.fill(state, -1);
            state[8] = 0; state[9] = -1; state[10] = 0;
            p.getTemporaryAttributtes().put(PUZZLE, state);
            p.sendMessage("Too many mistakes - the puzzle resets.");
        }
    }
    private static boolean optionReset(WorldObject o) { return false; } // Reset is option 2 routed separately if needed
    private static int[] puzzle(Player p) {
        Object v = p.getTemporaryAttributtes().get(PUZZLE);
        if (v instanceof int[]) return (int[]) v;
        int[] fresh = new int[11];
        Arrays.fill(fresh, -1);
        fresh[8] = 0; fresh[9] = -1; fresh[10] = 0;
        p.getTemporaryAttributtes().put(PUZZLE, fresh);
        return fresh;
    }
    private static int tileSlot(WorldObject o) {
        for (int i = 0; i < TILE_PAIRS.length; i++) {
            int[] pair = TILE_PAIRS[i];
            if (o.getPlane() != 0) continue;
            if (o.getX() == pair[0] && o.getY() == pair[1]) return i * 2;
            if (o.getX() == pair[2] && o.getY() == pair[3]) return i * 2 + 1;
        }
        return -1;
    }
    private static void ensureTiles(Player p) {
        if (Boolean.TRUE.equals(p.getTemporaryAttributtes().get(PUZZLE_FIRST))) return;
        p.getTemporaryAttributtes().put(PUZZLE_FIRST, Boolean.TRUE);
        // Touch tiles exist as map scenery in region 269; no spawn needed when present. Documented approximation if missing.
    }

    private static void breach(Native950QDeathOfChivalry q, Player p) {
        if (!q.at(p, WAND_READY) && q.stage(p) < WAND_READY) {
            p.sendMessage("The ward still holds."); return;
        }
        start(p, () -> steps(
                box("Breaching the blood ward will cost you."),
                menu("Select an Option", labels("I shall sacrifice my own blood.", "Not now."),
                        steps(me("I shall sacrifice my own blood."),
                                menu("Are you sure?", labels("Yes.", "No."),
                                        steps(me("Yes."),
                                                perform(() -> {
                                                    int dmg = Math.max(1, p.getHitpoints() / 10);
                                                    p.applyHit(new com.rs.game.Hit(p, dmg, com.rs.game.Hit.HitLook.REGULAR_DAMAGE));
                                                    p.sendMessage("You breach the ward.");
                                                }), END),
                                        steps(me("No."), END)),
                                END),
                        steps(me("Not now."), END)),
                END));
    }

    private static void takeWand(Native950QDeathOfChivalry q, Player p) {
        if (q.stage(p) < WAND_READY) { p.sendMessage("Nothing interesting happens."); return; }
        start(p, () -> steps(
                say(DAWN_TALK, "I'll be taking that!"),
                box("Dawn steals the Wand of Resurrection and raises the dead!"),
                perform(() -> {
                    Native950NpcCombatProfile op = profile(p, OWEN_ZOMBIE, 0.9);
                    Native950NpcCombatProfile zp = profile(p, ZOMBIE_A, 0.5);
                    if (op != null) Native950QuestKills.summonBoss(p, q, TAG_OWEN, OWEN_ZOMBIE, new WorldTile(OWEN_FIGHT), op);
                    if (zp != null) {
                        Native950QuestKills.summonBoss(p, q, TAG_Z0, ZOMBIE_A, new WorldTile(96, 924, 0), zp);
                        Native950QuestKills.summonBoss(p, q, TAG_Z1, ZOMBIE_B, new WorldTile(100, 924, 0), zp);
                    }
                    // remain on WAND_READY until shield taken
                }), END));
    }

    private static void coffin(Native950QDeathOfChivalry q, Player p, int id) {
        if (!q.valid(p) || q.stage(p) < COMPLETE) { p.sendMessage("Nothing interesting happens."); return; }
        int str = p.getSkills().getLevelForXp(Skills.STRENGTH);
        if (id == COFFIN_40) {
            if (str < 40) { p.sendMessage("You need 40 Strength."); return; }
            if (q.flag(p, COFFIN40)) { p.sendMessage("The coffin is empty."); return; }
            giveCoffin(q, p, COFFIN40, LAMP_ANCIENT, "You find an ancient combat lamp.");
        } else if (id == COFFIN_60) {
            if (str < 60) { p.sendMessage("You need 60 Strength."); return; }
            if (q.flag(p, COFFIN60)) { p.sendMessage("The coffin is empty."); return; }
            giveCoffin(q, p, COFFIN60, GILDED_CABBAGE, "You find a gilded cabbage.");
        } else if (id == COFFIN_80) {
            if (str < 80) { p.sendMessage("You need 80 Strength."); return; }
            if (p.getSkills().getLevelForXp(Skills.PRAYER) < 65) { p.sendMessage("You need 65 Prayer."); return; }
            if (q.flag(p, COFFIN80)) { p.sendMessage("The coffin is empty."); return; }
            giveCoffin(q, p, COFFIN80, LAMP_ANCIENT_PRAYER, "You find an ancient Prayer lamp.");
        }
    }
    private static void giveCoffin(Native950QDeathOfChivalry q, Player p, int flag, int item, String msg) {
        boolean ok = Native950QuestExchange.exchange(p, new Item[0], new Item[]{new Item(item)}, () -> q.word(p),
                () -> q.valid(p) && q.stage(p) >= COMPLETE && !q.flag(p, flag),
                () -> q.set(p, COMPLETE, q.flags(p) | flag));
        if (ok) p.sendMessage(msg);
        else p.sendMessage("You need backpack space.");
    }

    private static void cabbage(Native950QDeathOfChivalry q, Player p) {
        if (!q.valid(p) || q.stage(p) < COMPLETE) { p.sendMessage("Nothing interesting happens."); return; }
        if (q.flag(p, CABBAGE_DONE)) { p.sendMessage("You have already replanted the cabbages."); return; }
        if (p.getSkills().getLevelForXp(Skills.FARMING) < 7) { p.sendMessage("You need 7 Farming."); return; }
        if (!Native950QuestExchange.ordinaryHeld(p, CABBAGE_SEED, 12)) {
            p.sendMessage("You need 12 cabbage seeds."); return;
        }
        boolean ok = Native950QuestExchange.exchange(p, new Item[]{new Item(CABBAGE_SEED, 12)}, new Item[0], () -> q.word(p),
                () -> q.valid(p) && q.stage(p) >= COMPLETE && !q.flag(p, CABBAGE_DONE)
                        && Native950QuestExchange.ordinaryHeld(p, CABBAGE_SEED, 12),
                () -> {
                    q.set(p, COMPLETE, q.flags(p) | CABBAGE_DONE);
                    p.getSkills().addNative950RewardXp(Skills.FARMING, 250);
                });
        if (ok) p.sendMessage("You replant the cabbages and gain 250 Farming XP.");
    }

    static void tick(Native950QDeathOfChivalry q, Player p) {
        if (!q.valid(p)) return;
        if (q.at(p, CRYPT)) ensureKnights(q, p);
        // Auto-advance knights stage when key already held after bodies
        if (q.at(p, CRYPT) && q.flag(p, KEY_FLAG)) q.set(p, KNIGHTS_DEAD, q.questFlags(p));
    }
}
