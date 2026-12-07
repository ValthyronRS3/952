package com.rs.game.player.client;

import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;

import static com.rs.game.player.client.Native950QAShadowOverAshdale.*;

/**
 * Sewers, smuggler cavern (valve puzzle, scouts, levers), ship fight (tentacles -> Agoroth).
 */
final class Native950QAShadowOverAshdaleCaves {
    private final Native950QAShadowOverAshdale q;

    static final int TAG_SCOUT0 = 0, TAG_SCOUT1 = 1, TAG_SCOUT2 = 2;
    static final int TAG_TENT0 = 10, TAG_AGOROTH = 14;

    Native950QAShadowOverAshdaleCaves(Native950QAShadowOverAshdale q) { this.q = q; }

    void clear(Player p) {
        for (int t = 0; t < Native950QuestKills.TAGS_PER_QUEST; t++) Native950QuestKills.retire(p, q, t);
        p.getTemporaryAttributtes().remove(ATTR_SCOUT_KILLS);
        p.getTemporaryAttributtes().remove(ATTR_PARTS);
    }

    void useObject(Player p, WorldObject o, int option) {
        int id = o.getId(), s = q.stage(p);
        if (id == DRAIN || id == DRAIN_B) {
            if (s == LUCY) q.advance(p, LUCY, SEWER);
            p.setNextWorldTile(new WorldTile(ASHDALE_LAND.getX() - 5, ASHDALE_LAND.getY() - 8, 0));
            p.sendMessage("You squeeze into the storm drain.");
            ensureSewerScout(p);
            return;
        }
        if (id == LADDER_UP) {
            if (s == SEWER) q.advance(p, SEWER, HOUSE);
            else if (s == LUCY) q.advance(p, LUCY, SEWER);
            p.setNextWorldTile(FARM_LAND);
            p.sendMessage("You climb out onto Ashdale Farm.");
            return;
        }
        if (id == GATE) {
            p.setNextWorldTile(HOUSE_TILE);
            p.sendMessage("You pass through the gate toward the southern house.");
            return;
        }
        if (id == TABLE) {
            q.give(p, JOURNAL_PAGE, "You find a page from an old journal.");
            q.addFlag(p, PAGE);
            return;
        }
        if (id == BUST) {
            p.sendMessage("The bust clicks - a staircase opens in the centrepiece.");
            if (q.at(p, HOUSE) || q.at(p, SEWER)) {
                if (q.at(p, SEWER)) q.advance(p, SEWER, HOUSE);
                // stay HOUSE until stairs
            }
            return;
        }
        if (id == STAIRS_DOWN) {
            if (q.at(p, HOUSE)) q.advance(p, HOUSE, CAVES);
            else if (q.at(p, SEWER)) { q.advance(p, SEWER, HOUSE); q.advance(p, HOUSE, CAVES); }
            p.setNextWorldTile(CAVES_LAND);
            p.sendMessage("You descend into the smuggler's cavern.");
            return;
        }
        if (id == SMUGGLER) {
            q.give(p, SMUGGLER_JOURNAL, "You take a smuggler's journal from the body.");
            q.addFlag(p, JOURNAL);
            ensureValveParts(p);
            return;
        }
        if (id == PIPE) {
            if (q.flag(p, PIPE_FIXED)) { p.sendMessage("The pipe is already sealed."); return; }
            p.sendMessage("Use the pitch on the pipe to seal the leak.");
            return;
        }
        if (id == SOCKET) {
            if (q.flag(p, SOCKET_FIXED)) { p.sendMessage("The socket already holds a wheel."); return; }
            p.sendMessage("Use a valve wheel on the socket.");
            return;
        }
        if (id == VALVE_A || id == VALVE_B || id == VALVE_C || id == VALVE_D || id == VALVE_E) {
            turnValve(p, id);
            return;
        }
        if (id == DOOR_WATER) {
            if (q.stage(p) >= VALVE) {
                p.setNextWorldTile(new WorldTile(CAVES_LAND.getX() + 8, CAVES_LAND.getY(), 0));
                p.sendMessage("You pass through the flooded doorway.");
                spawnBarrierScouts(p);
            } else {
                p.sendMessage("The door is sealed. Channel water through the barrels first.");
            }
            return;
        }
        if (id == LEVER) {
            pullLever(p);
            return;
        }
        if (id == CHEST) {
            lootChest(p);
            return;
        }
        if (id == GANGPLANK) {
            if (q.stage(p) == LEVERS && levers(q.questFlags(p)) >= 4) q.advance(p, LEVERS, SHIP);
            else if (q.at(p, SCOUTS) && levers(q.questFlags(p)) >= 4) {
                // shouldn't happen
            } else if (q.stage(p) < LEVERS) {
                p.sendMessage("Clear the cavern first.");
                return;
            }
            if (q.stage(p) >= LEVERS) {
                if (q.at(p, LEVERS) && levers(q.questFlags(p)) >= 4) q.advance(p, LEVERS, SHIP);
                p.setNextWorldTile(DECK);
                p.sendMessage("You board the Empress.");
                if (q.at(p, SHIP)) startShipFight(p);
            }
        }
    }

    void useItemOnObject(Player p, WorldObject o, int slot, int itemId) {
        if (o.getId() == PIPE && itemId == PITCH) {
            if (q.flag(p, PIPE_FIXED)) { p.sendMessage("Already repaired."); return; }
            boolean ok = Native950QuestExchange.exchangeSlot(p, slot, PITCH, new Item[0], () -> q.word(p),
                    () -> q.valid(p) && !q.flag(p, PIPE_FIXED),
                    () -> q.addFlag(p, PIPE_FIXED));
            if (ok) p.sendMessage("You seal the pipe with pitch.");
            return;
        }
        if (o.getId() == SOCKET && itemId == WHEEL) {
            if (q.flag(p, SOCKET_FIXED)) { p.sendMessage("Already repaired."); return; }
            if (!q.flag(p, PIPE_FIXED)) { p.sendMessage("Repair the pipe first."); return; }
            boolean ok = Native950QuestExchange.exchangeSlot(p, slot, WHEEL, new Item[0], () -> q.word(p),
                    () -> q.valid(p) && !q.flag(p, SOCKET_FIXED) && q.flag(p, PIPE_FIXED),
                    () -> q.addFlag(p, SOCKET_FIXED));
            if (ok) p.sendMessage("You fit the valve wheel into the central socket.");
        }
    }

    private void ensureValveParts(Player p) {
        if (p.getTemporaryAttributtes().get(ATTR_PARTS) != null) return;
        p.getTemporaryAttributtes().put(ATTR_PARTS, 1);
        WorldTile base = VALVE_ROOM;
        if (!Native950QuestExchange.owns(p, OUTER) && !q.flag(p, GOT_OUTER))
            Native950QuestGroundItems.spawnPrivate(p, OUTER, 1, new WorldTile(base.getX(), base.getY(), 0));
        if (!Native950QuestExchange.owns(p, INNER) && !q.flag(p, GOT_INNER))
            Native950QuestGroundItems.spawnPrivate(p, INNER, 1, new WorldTile(base.getX() + 1, base.getY(), 0));
        if (!Native950QuestExchange.owns(p, PITCH) && !q.flag(p, GOT_PITCH))
            Native950QuestGroundItems.spawnPrivate(p, PITCH, 1, new WorldTile(base.getX() + 2, base.getY(), 0));
        p.sendMessage("You spot valve parts and pitch on the cavern floor to the east.");
        p.setNextWorldTile(VALVE_ROOM);
    }

    private void turnValve(Player p, int id) {
        if (!q.flag(p, SOCKET_FIXED)) {
            p.sendMessage("Fit a valve wheel to the central socket first.");
            return;
        }
        if (!q.flag(p, PIPE_FIXED)) {
            p.sendMessage("The pipes still leak.");
            return;
        }
        int step = barrel(q.questFlags(p));
        if (step >= 4) {
            p.sendMessage("The door is open.");
            if (q.at(p, CAVES)) q.advance(p, CAVES, VALVE);
            return;
        }
        // Sequential barrels: any Turn advances the water one step (approximation of wiki sequence)
        q.setFlags(p, withBarrel(q.questFlags(p), step + 1));
        int now = barrel(q.questFlags(p));
        p.sendMessage("Water rushes to the next barrel. (" + now + "/4)");
        if (now >= 4) {
            p.sendMessage("The last barrel empties into the door mechanism - it opens!");
            if (q.at(p, CAVES)) q.advance(p, CAVES, VALVE);
        }
    }

    void ensureSewerScout(Player p) {
        if (Native950QuestKills.find(p, q, TAG_SCOUT0) != null) return;
        Native950NpcCombatProfile profile = Native950QuestKills.catalogProfile(SCOUT);
        WorldTile t = new WorldTile(ASHDALE_LAND.getX() - 3, ASHDALE_LAND.getY() - 10, 0);
        if (profile != null) Native950QuestKills.summonBoss(p, q, TAG_SCOUT0, SCOUT, t, profile);
        else Native950QuestKills.summon(p, q, TAG_SCOUT0, SCOUT, t, 0);
    }

    private void spawnBarrierScouts(Player p) {
        if (q.stage(p) != VALVE) return;
        Object o = p.getTemporaryAttributtes().get(ATTR_SCOUT_KILLS);
        if (o instanceof Integer && (Integer) o >= 3) return;
        for (int i = 0; i < 3; i++) {
            if (Native950QuestKills.find(p, q, TAG_SCOUT0 + i) != null) continue;
            WorldTile t = new WorldTile(CAVES_LAND.getX() + 10 + i, CAVES_LAND.getY() + (i % 2), 0);
            Native950NpcCombatProfile profile = Native950QuestKills.catalogProfile(SCOUT);
            if (profile != null) Native950QuestKills.summonBoss(p, q, TAG_SCOUT0 + i, SCOUT, t, profile);
            else Native950QuestKills.summon(p, q, TAG_SCOUT0 + i, SCOUT, t, 0);
        }
        if (p.getTemporaryAttributtes().get(ATTR_SCOUT_KILLS) == null)
            p.getTemporaryAttributtes().put(ATTR_SCOUT_KILLS, 0);
    }

    private void pullLever(Player p) {
        if (q.at(p, VALVE)) {
            // need scouts first
            Object o = p.getTemporaryAttributtes().get(ATTR_SCOUT_KILLS);
            int kills = o instanceof Integer ? (Integer) o : 0;
            if (kills < 3) {
                p.sendMessage("Defeat the scouts first.");
                spawnBarrierScouts(p);
                return;
            }
            q.advance(p, VALVE, SCOUTS);
        }
        if (q.at(p, SCOUTS)) q.advance(p, SCOUTS, LEVERS);
        if (!q.at(p, LEVERS) && q.stage(p) != LEVERS) {
            if (q.stage(p) > LEVERS) { p.sendMessage("The traps are sprung."); return; }
        }
        int n = levers(q.questFlags(p));
        if (n >= 4) {
            p.sendMessage("All the warriors are impaled. Head for the ship.");
            return;
        }
        q.setFlags(p, withLevers(q.questFlags(p), n + 1));
        p.sendMessage("You pull the lever while the warrior looks away. Spikes claim it! (" + (n + 1) + "/4)");
        if (levers(q.questFlags(p)) >= 4)
            p.sendMessage("The path to the ship is clear. Board the gangplank.");
    }

    private void lootChest(Player p) {
        // Three chests approximated as repeated Search on CHEST id - first three claims
        if (!q.flag(p, CHEST1)) {
            if (p.getInventory().getFreeSlots() < 2) { p.sendMessage("You need space."); return; }
            p.getInventory().addItem(new Item(COINS, 125));
            p.getInventory().addItem(new Item(SAPPHIRE, 1));
            q.addFlag(p, CHEST1);
            p.sendMessage("You find 125 coins and an uncut sapphire.");
            return;
        }
        if (!q.flag(p, CHEST2)) {
            if (p.getInventory().getFreeSlots() < 4) { p.sendMessage("You need space."); return; }
            p.getInventory().addItem(new Item(COINS, 500));
            p.getInventory().addItem(new Item(SAPPHIRE, 3));
            q.addFlag(p, CHEST2);
            p.sendMessage("You find 500 coins and three uncut sapphires.");
            return;
        }
        if (!q.flag(p, CHEST3)) {
            if (p.getInventory().getFreeSlots() < 2) { p.sendMessage("You need space."); return; }
            p.getInventory().addItem(new Item(COINS, 132));
            p.getInventory().addItem(new Item(EMERALD, 1));
            q.addFlag(p, CHEST3);
            p.sendMessage("You find 132 coins and an uncut emerald.");
            return;
        }
        p.sendMessage("The chest is empty.");
    }

    private void startShipFight(Player p) {
        boolean anyTent = false;
        for (int i = 0; i < 4; i++) {
            if (Native950QuestKills.find(p, q, TAG_TENT0 + i) != null) { anyTent = true; break; }
        }
        if (Native950QuestKills.find(p, q, TAG_AGOROTH) != null) return;
        if (anyTent) return;
        // Check if already mid-fight with boss pending after tents
        for (int i = 0; i < 4; i++) {
            WorldTile t = new WorldTile(TENT_TILES[i][0], TENT_TILES[i][1], 0);
            Native950NpcCombatProfile profile = Native950QuestKills.catalogProfile(TENTACLES[i]);
            if (profile != null) Native950QuestKills.summonBoss(p, q, TAG_TENT0 + i, TENTACLES[i], t, profile);
            else Native950QuestKills.summon(p, q, TAG_TENT0 + i, TENTACLES[i], t, 0);
        }
        p.sendMessage("Four tentacles rise from the water!");
    }

    int damage(Player p, NPC n, int requested) {
        if (n == null) return requested;
        int id = n.getId();
        if (id == TENTACLES[0] || id == TENTACLES[1] || id == TENTACLES[2] || id == TENTACLES[3]) {
            // Cap ~40 LP per hit as wiki
            return Math.min(requested, 40);
        }
        return requested;
    }

    void onNpcDeath(Player killer, NPC n) {
        if (killer == null || n == null || !q.valid(killer)) return;
        int id = n.getId();
        if (id == SCOUT) {
            for (int i = 0; i < 3; i++) {
                if (Native950QuestKills.find(killer, q, TAG_SCOUT0 + i) == n) {
                    Native950QuestKills.retire(killer, q, TAG_SCOUT0 + i);
                    Object o = killer.getTemporaryAttributtes().get(ATTR_SCOUT_KILLS);
                    int kills = (o instanceof Integer ? (Integer) o : 0) + 1;
                    killer.getTemporaryAttributtes().put(ATTR_SCOUT_KILLS, kills);
                    if (Native950QuestExchange.owns(killer, MINNOW) || killer.getInventory().hasFreeSlots()) {
                        if (!Native950QuestExchange.owns(killer, MINNOW) || true)
                            killer.getInventory().addItem(new Item(MINNOW, 3));
                    }
                    if (kills >= 3 && q.at(killer, VALVE)) {
                        killer.sendMessage("The barrier dissolves. Pull the levers ahead - carefully.");
                        q.advance(killer, VALVE, SCOUTS);
                    }
                    return;
                }
            }
            // sewer scout
            Native950QuestKills.retire(killer, q, TAG_SCOUT0);
            if (killer.getInventory().hasFreeSlots())
                killer.getInventory().addItem(new Item(MINNOW, 3));
            return;
        }
        for (int i = 0; i < 4; i++) {
            if (id == TENTACLES[i] && Native950QuestKills.find(killer, q, TAG_TENT0 + i) == n) {
                Native950QuestKills.retire(killer, q, TAG_TENT0 + i);
                boolean left = false;
                for (int j = 0; j < 4; j++) {
                    NPC t = Native950QuestKills.find(killer, q, TAG_TENT0 + j);
                    if (t != null && !t.hasFinished() && !t.isDead()) left = true;
                }
                if (!left && Native950QuestKills.find(killer, q, TAG_AGOROTH) == null) {
                    Native950NpcCombatProfile profile = Native950QuestKills.catalogProfile(AGOROTH);
                    if (profile != null) Native950QuestKills.summonBoss(killer, q, TAG_AGOROTH, AGOROTH, AGOROTH_TILE, profile);
                    else Native950QuestKills.summon(killer, q, TAG_AGOROTH, AGOROTH, AGOROTH_TILE, 0);
                    killer.sendMessage("Agoroth emerges from the depths!");
                }
                return;
            }
        }
        if (id == AGOROTH && Native950QuestKills.find(killer, q, TAG_AGOROTH) == n) {
            Native950QuestKills.retire(killer, q, TAG_AGOROTH);
            if (q.at(killer, SHIP)) q.advance(killer, SHIP, VICTORY);
            killer.setNextWorldTile(ASHDALE_LAND);
            killer.sendMessage("Agoroth falls! Ashdale is free - speak to Lucy.");
            clear(killer);
        }
    }
}
