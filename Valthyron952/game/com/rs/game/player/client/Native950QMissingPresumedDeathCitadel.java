package com.rs.game.player.client;

import com.rs.game.Hit;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;

import static com.rs.game.player.client.Native950QMissingPresumedDeath.*;

/**
 * Empyrean Citadel maze / light-room combat / shadow casters / riddle chests / flame stamp / Silvarea wights.
 * Approximations noted on {@link Native950QMissingPresumedDeath}.
 */
final class Native950QMissingPresumedDeathCitadel {
    private final Native950QMissingPresumedDeath q;

    /** Local kill tags: 0-3 Silvarea wave; 10-13 light-room wights (quest tags are 0..15). */
    static final int TAG_SILV_BASE = 0, TAG_LIGHT_BASE = 10;

    Native950QMissingPresumedDeathCitadel(Native950QMissingPresumedDeath q) { this.q = q; }

    void clear(Player p) {
        for (int t = 0; t < Native950QuestKills.TAGS_PER_QUEST; t++) Native950QuestKills.retire(p, q, t);
        p.getTemporaryAttributtes().remove(ATTR_CAST_BL);
        p.getTemporaryAttributtes().remove(ATTR_CAST_TL);
        p.getTemporaryAttributtes().remove(ATTR_CAST_TR);
        p.getTemporaryAttributtes().remove(ATTR_CAST_BR);
        p.getTemporaryAttributtes().remove(ATTR_MAZE);
        p.getTemporaryAttributtes().remove(ATTR_WIGHT_WAVE);
    }

    // ================================================================= Silvarea wights
    void spawnSilvareaWights(Player p) {
        if (silvareaWightsAlive(p)) return;
        WorldTile base = SAMWELL_TILE;
        int[] ids = {WIGHT, WIGHT_RANGER, WIGHT_FOOT, WIGHT};
        for (int i = 0; i < ids.length; i++) {
            WorldTile t = new WorldTile(base.getX() + (i % 2) * 2 - 1, base.getY() + 2 + (i / 2), 0);
            Native950NpcCombatProfile profile = Native950QuestKills.catalogProfile(ids[i]);
            if (profile != null) Native950QuestKills.summonBoss(p, q, TAG_SILV_BASE + i, ids[i], t, profile);
            else Native950QuestKills.summon(p, q, TAG_SILV_BASE + i, ids[i], t, 0);
        }
        p.getTemporaryAttributtes().put(ATTR_WIGHT_WAVE, 0);
    }

    boolean silvareaWightsAlive(Player p) {
        for (int i = 0; i < 4; i++) {
            NPC n = Native950QuestKills.find(p, q, TAG_SILV_BASE + i);
            if (n != null && !n.hasFinished() && !n.isDead()) return true;
        }
        return false;
    }

    // ================================================================= Objects
    void useObject(Player p, WorldObject o, int option) {
        int id = o.getId(), s = q.stage(p);
        if (id == WINDOW || id == OBSTACLE || id == DOOR_N || id == DOOR_E || id == DOOR_S || id == DROP) {
            maze(p, id);
            return;
        }
        if (id == LEVER_A || id == LEVER_B || id == LEVER_C) { pullLever(p, id); return; }
        if (id == CASTER_BL || id == CASTER_TL || id == CASTER_TR || id == CASTER_BR) { rotate(p, id); return; }
        if (id == PANEL) { panel(p); return; }
        if (id == CHEST1 || id == CHEST2 || id == CHEST3) { chest(p, id); return; }
        if (id == PLINTH) { plinth(p); return; }
        if (id == FLAME) { stampFlame(p); return; }
        if (id == CAGE) { freeCage(p); return; }
        if (id == BOX_INVITE) {
            p.sendMessage("Open the invitation box from your inventory while standing near Icthlarin.");
        }
    }

    private void maze(Player p, int id) {
        int s = q.stage(p);
        if (s < CITADEL || s >= FREED) return;
        Object stepObj = p.getTemporaryAttributtes().get(ATTR_MAZE);
        int step = stepObj instanceof Integer ? (Integer) stepObj : 0;
        // Sequential parkour: window -> jump/planks/rocks -> west window -> obstacle -> north door -> light room
        if (id == WINDOW) {
            step = Math.max(step, 1);
            p.getTemporaryAttributtes().put(ATTR_MAZE, step);
            p.sendMessage("You watch through the window - gods gather in the citadel.");
            p.setNextWorldTile(new WorldTile(CITADEL_LAND.getX() + 3, CITADEL_LAND.getY() + 2, 1));
            return;
        }
        if (id == OBSTACLE) {
            step = Math.max(step, 2);
            p.getTemporaryAttributtes().put(ATTR_MAZE, step);
            p.sendMessage("You squeeze through the obstacle.");
            p.setNextWorldTile(new WorldTile(LIGHT_ROOM.getX(), LIGHT_ROOM.getY() - 4, 1));
            return;
        }
        if (id == DOOR_N || id == DOOR_E || id == DOOR_S) {
            if (s == CITADEL && step >= 2) {
                q.advance(p, CITADEL, LIGHTS);
                p.setNextWorldTile(LIGHT_ROOM);
                p.sendMessage("You enter the light chamber. Pull the three levers.");
                return;
            }
            if (s == LIGHTS && (q.questFlags(p) & LEVERS) == LEVERS && !lightWightsAlive(p)) {
                q.advance(p, LIGHTS, SHADOW);
                p.setNextWorldTile(SHADOW_ROOM);
                p.sendMessage("You enter the shadow chamber. Use the viewing panel.");
                return;
            }
            if (s == SHADOW) {
                p.sendMessage("Solve the shadow puzzle on the viewing panel first.");
                return;
            }
            if (s == RIDDLES && riddle(q.questFlags(p)) >= 3) {
                if (id == DOOR_S || id == DROP) {
                    p.setNextWorldTile(new WorldTile(ASCENSION_ROOM.getX(), ASCENSION_ROOM.getY() - 6, 1));
                    p.sendMessage("You jump the drop. Speak to a Barrows brother.");
                    return;
                }
            }
            if (s == RIDDLES) {
                p.setNextWorldTile(RIDDLE_ROOM);
                p.sendMessage("You enter the statue chamber.");
                return;
            }
            p.sendMessage("The door is sealed for now.");
            return;
        }
        if (id == DROP) {
            if (s == RIDDLES && riddle(q.questFlags(p)) >= 3) {
                p.setNextWorldTile(new WorldTile(ASCENSION_ROOM.getX(), ASCENSION_ROOM.getY() - 6, 1));
                p.sendMessage("You jump off the drop.");
            }
        }
    }

    private void pullLever(Player p, int id) {
        if (q.stage(p) != LIGHTS && q.stage(p) != CITADEL) return;
        if (q.at(p, CITADEL)) q.advance(p, CITADEL, LIGHTS);
        int bit = id == LEVER_A ? LEV_W : id == LEVER_B ? LEV_S : LEV_E;
        if (q.flag(p, bit)) {
            p.sendMessage("That lever is already pulled.");
            return;
        }
        q.addFlag(p, bit);
        p.sendMessage("You pull the lever. Light floods part of the room.");
        if ((q.questFlags(p) & LEVERS) == LEVERS) {
            p.sendMessage("All three lights are on. Lead the wights into the light!");
            spawnLightWights(p, 0);
        }
    }

    private void spawnLightWights(Player p, int wave) {
        p.getTemporaryAttributtes().put(ATTR_WIGHT_WAVE, wave);
        for (int i = 0; i < 4; i++) Native950QuestKills.retire(p, q, TAG_LIGHT_BASE + i);
        int count = wave == 0 ? 3 : 4;
        int[] ids = wave == 0
                ? new int[]{WIGHT_FOOT, WIGHT_RANGER, WIGHT_RANGER}
                : new int[]{WIGHT_FOOT, WIGHT_FOOT, WIGHT_FOOT, WIGHT_FOOT};
        for (int i = 0; i < count; i++) {
            WorldTile t = new WorldTile(LIGHT_ROOM.getX() + (i % 2) * 3 - 1, LIGHT_ROOM.getY() + (i / 2) * 2, 1);
            Native950NpcCombatProfile profile = Native950QuestKills.catalogProfile(ids[i]);
            if (profile != null) Native950QuestKills.summonBoss(p, q, TAG_LIGHT_BASE + i, ids[i], t, profile);
            else Native950QuestKills.summon(p, q, TAG_LIGHT_BASE + i, ids[i], t, 0);
        }
    }

    private boolean lightWightsAlive(Player p) {
        for (int i = 0; i < 4; i++) {
            NPC n = Native950QuestKills.find(p, q, TAG_LIGHT_BASE + i);
            if (n != null && !n.hasFinished() && !n.isDead()) return true;
        }
        return false;
    }

    private boolean inLight(Player p, NPC n) {
        // Approx: within 3 tiles of the light-spot centre after all levers
        if ((q.questFlags(p) & LEVERS) != LEVERS) return false;
        return n.withinDistance(LIGHT_SPOT, 3);
    }

    int damage(Player p, NPC n, int requested, Hit.HitLook look) {
        if (n == null) return requested;
        int id = n.getId();
        if (id != WIGHT && id != WIGHT_FOOT && id != WIGHT_RANGER) return requested;
        // Silvarea: Icthlarin weakens - always allow damage
        if (q.stage(p) == ICTH) return Math.max(1, requested);
        // Light room: only damage in the light
        if (q.stage(p) == LIGHTS) {
            if (!inLight(p, n)) {
                p.sendMessage("The wight is unharmed in the dark - lure it into the light!", true);
                return 0;
            }
            return Math.max(1, requested);
        }
        return requested;
    }

    void onNpcDeath(Player killer, NPC n) {
        if (killer == null || n == null || !q.valid(killer)) return;
        int id = n.getId();
        if (id != WIGHT && id != WIGHT_FOOT && id != WIGHT_RANGER) return;
        for (int i = 0; i < 4; i++) {
            if (Native950QuestKills.find(killer, q, TAG_SILV_BASE + i) == n) {
                Native950QuestKills.retire(killer, q, TAG_SILV_BASE + i);
                if (!silvareaWightsAlive(killer))
                    killer.sendMessage("The wights fall. Speak to Icthlarin.");
                return;
            }
        }
        for (int i = 0; i < 4; i++) {
            if (Native950QuestKills.find(killer, q, TAG_LIGHT_BASE + i) == n) {
                Native950QuestKills.retire(killer, q, TAG_LIGHT_BASE + i);
                if (!lightWightsAlive(killer)) {
                    Object w = killer.getTemporaryAttributtes().get(ATTR_WIGHT_WAVE);
                    int wave = w instanceof Integer ? (Integer) w : 0;
                    if (wave == 0) {
                        killer.sendMessage("More wights emerge!");
                        spawnLightWights(killer, 1);
                    } else {
                        killer.sendMessage("The chamber is clear. Head north through the door.");
                    }
                }
                return;
            }
        }
    }

    // ================================================================= Shadow puzzle
    private int cast(Player p, String attr) {
        Object o = p.getTemporaryAttributtes().get(attr);
        return o instanceof Integer ? (Integer) o : 0;
    }

    private void rotate(Player p, int id) {
        if (q.stage(p) != LIGHTS && q.stage(p) != SHADOW) return;
        if (q.at(p, LIGHTS) && (q.questFlags(p) & LEVERS) == LEVERS && !lightWightsAlive(p))
            q.advance(p, LIGHTS, SHADOW);
        if (q.stage(p) != SHADOW) {
            p.sendMessage("Clear the light room first.");
            return;
        }
        String attr = id == CASTER_BL ? ATTR_CAST_BL : id == CASTER_TL ? ATTR_CAST_TL
                : id == CASTER_TR ? ATTR_CAST_TR : ATTR_CAST_BR;
        int next = (cast(p, attr) + 1) % 4;
        p.getTemporaryAttributtes().put(attr, next);
        p.sendMessage("You rotate the shadow caster. (" + next + " turn" + (next == 1 ? "" : "s") + ")");
    }

    private void panel(Player p) {
        if (q.stage(p) != SHADOW && !(q.stage(p) == LIGHTS && (q.questFlags(p) & LEVERS) == LEVERS && !lightWightsAlive(p))) {
            p.sendMessage("Nothing interesting happens.");
            return;
        }
        if (q.at(p, LIGHTS)) q.advance(p, LIGHTS, SHADOW);
        // Wiki: BL1 TL2 TR3 BR1
        boolean solved = cast(p, ATTR_CAST_BL) == 1 && cast(p, ATTR_CAST_TL) == 2
                && cast(p, ATTR_CAST_TR) == 3 && cast(p, ATTR_CAST_BR) == 1;
        if (!solved) {
            p.sendMessage("Light: \"Rotate the casters!\" Shadow: \"Bottom-left once, top-left twice, top-right thrice, bottom-right once...\"");
            p.sendMessage("Current - BL:" + cast(p, ATTR_CAST_BL) + " TL:" + cast(p, ATTR_CAST_TL)
                    + " TR:" + cast(p, ATTR_CAST_TR) + " BR:" + cast(p, ATTR_CAST_BR));
            return;
        }
        p.sendMessage("The shadows align. The eastern door unlocks.");
        p.setNextWorldTile(RIDDLE_ROOM);
        // Stay on SHADOW until statue talked - or auto-ready
    }

    // ================================================================= Riddles
    private void chest(Player p, int id) {
        if (q.stage(p) != RIDDLES) {
            p.sendMessage("Talk to the Statue of Death first.");
            return;
        }
        int r = riddle(q.questFlags(p));
        if (r >= 3) { p.sendMessage("The chests are empty."); return; }
        // r0 -> first chest Sand; r1 -> second Water; r2 -> second Shadow
        if (r == 0 && id != CHEST1) { p.sendMessage("Try the first chest (east)."); return; }
        if (r == 1 && id != CHEST2) { p.sendMessage("Try the second chest (middle)."); return; }
        if (r == 2 && id != CHEST2) { p.sendMessage("Try the second chest again."); return; }
        int give = r == 0 ? SAND : r == 1 ? WATER : SHADOW_ITEM;
        String name = r == 0 ? "Sand" : r == 1 ? "Water" : "Shadow";
        if (Native950QuestExchange.owns(p, SAND) || Native950QuestExchange.owns(p, WATER) || Native950QuestExchange.owns(p, SHADOW_ITEM)) {
            p.sendMessage("Place your answer on the plinth first.");
            return;
        }
        if (!p.getInventory().hasFreeSlots()) { p.sendMessage("You need inventory space."); return; }
        p.getInventory().addItem(new Item(give, 1));
        p.sendMessage("You take " + name + " from the chest.");
    }

    private void plinth(Player p) {
        if (q.stage(p) != RIDDLES) return;
        int r = riddle(q.questFlags(p));
        if (r >= 3) { p.sendMessage("The plinth is satisfied."); return; }
        int need = r == 0 ? SAND : r == 1 ? WATER : SHADOW_ITEM;
        if (!Native950QuestExchange.owns(p, need)) {
            p.sendMessage("Place the correct answer from the chest.");
            return;
        }
        // consume answer
        p.getInventory().deleteItem(need, 1);
        int next = r + 1;
        q.setFlags(p, withRiddle(q.questFlags(p), next));
        if (next >= 3) {
            if (!Native950QuestExchange.owns(p, ASCENSION) && p.getInventory().hasFreeSlots())
                p.getInventory().addItem(new Item(ASCENSION, 1));
            p.sendMessage("The statue chuckles - a white lie. You receive Sliske's ascension invitation. View the west window, then the south drop.");
        } else {
            p.sendMessage("Correct! The statue poses another riddle.");
        }
    }

    private void stampFlame(Player p) {
        if (q.stage(p) != RIDDLES) return;
        if (!q.flag(p, FLAME1)) {
            q.addFlag(p, FLAME1);
            p.sendMessage("You stamp out the first set of flames.");
            return;
        }
        if (!q.flag(p, FLAME2)) {
            q.addFlag(p, FLAME2);
            p.sendMessage("You stamp out the second set of flames. Free Death's cage!");
            return;
        }
        p.sendMessage("The path to the cage is clear.");
    }

    private void freeCage(Player p) {
        if (q.stage(p) != RIDDLES) return;
        if (!q.flag(p, FLAME1) || !q.flag(p, FLAME2)) {
            p.sendMessage("Stamp out the flames first.");
            return;
        }
        p.sendMessage("You free Death from the cage! Speak to Icthlarin.");
    }
}
