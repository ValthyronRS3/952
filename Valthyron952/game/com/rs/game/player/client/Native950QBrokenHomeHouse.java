package com.rs.game.player.client;

import com.rs.game.Hit;
import com.rs.game.WorldObject;
import com.rs.game.item.Item;
import com.rs.game.player.Player;

import static com.rs.game.player.client.Native950QBrokenHome.*;

/**
 * Gulvas mansion interactions: room-graph doors (via {@link Native950QBrokenHomeInstance}),
 * keys, puzzles, purple damage, Senecianus chase, safe rooms.
 */
final class Native950QBrokenHomeHouse {
    private final Native950QBrokenHome q;

    Native950QBrokenHomeHouse(Native950QBrokenHome q) { this.q = q; }

    void useObject(Player p, WorldObject o, int option) {
        int id = o.getId();
        if (id == DEPOSIT) {
            p.getBank().depositAllEquipment(false);
            p.getBank().depositAllInventory(false);
            p.sendMessage("You deposit everything. The mansion will accept you empty-handed.");
            return;
        }
        if (id == ENTER) {
            Native950QBrokenHomeInstance.enter(q, p);
            return;
        }
        Native950QBrokenHomeInstance session = Native950QBrokenHomeInstance.of(p);
        if (session != null && session.isSpawnedDoor(o)) {
            session.useDoor(o, option);
            return;
        }
        if (id == DOOR || id == DOOR_PLAIN || id == DOOR_SIMPLE
                || id == STAIRS_D || id == STAIRS_A || id == STAIRS_A0 || id == STAIRS_A2 || id == STAIRS_D1
                || id == STAIRS_D2 || id == STAIRS_USE || id == STAIRS_D3 || id == LADDER) {
            if (session != null) session.useDoor(o, option);
            else p.sendMessage("Enter the mansion through the front door first.");
            return;
        }
        if (id == CLOCK_OBJ) { p.sendMessage("Use the clock hands on the grandfather clock."); return; }
        if (id == BOOKS) { sortBooks(p); return; }
        if (id == STATUE || id == 93594 || id == 93595 || id == 93597 || id == 93598 || id == 93599
                || id == 93601 || id == 93602 || id == 93603 || id == 93605 || id == 93606 || id == 93607) {
            pushStatue(p);
            return;
        }
        if (id == NOTES) {
            q.give(p, KEY_SPIDER, "You find the spider key and a scroll fragment.");
            q.give(p, FRAG_A, "You pocket a scroll fragment.");
            q.addFlag(p, FRAG1);
            if (q.at(p, STATUES)) q.advance(p, STATUES, SPIDER);
            return;
        }
        if (id == DEAD_SERVANT) {
            q.give(p, EYE, "You find another eye gem on the servant.");
            return;
        }
        if (id == CURTAIN) {
            p.sendMessage("You draw back the curtain.");
            return;
        }
        if (id == FACELESS) {
            q.give(p, KEY_STATUE, "The faceless servant presses the statue key into your hand.");
            if (q.at(p, SPIDER)) q.advance(p, SPIDER, STATUE_K);
            return;
        }
        if (id == SHRINE_OBJ) {
            q.give(p, KEY_SKULL, "You take the skull key from the shrine.");
            q.give(p, KEY_PIANO, "You also find a grand piano key.");
            if (q.at(p, SCYTHE)) q.advance(p, SCYTHE, SHRINE);
            q.checkpoint(p);
            return;
        }
        if (id == SCRIBBLINGS) {
            q.give(p, FRAG_B, "You tear a scroll fragment from Ormod's scribblings.");
            q.addFlag(p, FRAG2);
            return;
        }
        if (id == PIANO) {
            p.sendMessage("Use the grand piano key on the piano - or Play once you have it.");
            if (Native950QuestExchange.owns(p, KEY_PIANO))
                p.sendMessage("The piano's chords unlock a nearby passage.");
            return;
        }
        if (id == SKELETON) {
            q.give(p, EYE, "Among the ashes you find an eye gem.");
            if (q.at(p, SHRINE)) q.advance(p, SHRINE, SKULL);
            return;
        }
        if (id == BUTLER) {
            q.give(p, KEY_CLEAVER, "You take the cleaver key from the butler.");
            if (q.at(p, SKULL)) q.advance(p, SKULL, KNIVES);
            q.checkpoint(p);
            return;
        }
        if (id == DRAWERS) {
            q.give(p, PIPETTE_EMPTY, "You take a large pipette.");
            q.addFlag(p, PIPETTE);
            return;
        }
        if (id == PIG) {
            if (!Native950QuestExchange.owns(p, PIPETTE_EMPTY)) {
                p.sendMessage("You need an empty large pipette.");
                return;
            }
            p.getInventory().deleteItem(PIPETTE_EMPTY, 1);
            p.getInventory().addItem(new Item(PIPETTE_BILE, 1));
            q.addFlag(p, BILE);
            p.sendMessage("You fill the pipette with pig bile.");
            return;
        }
        if (id == FURNACE) {
            q.give(p, HUMAN_ASHES, "You scoop human ashes from the furnace.");
            q.addFlag(p, ASHES);
            return;
        }
        if (id == CAULDRON) {
            p.sendMessage("Use pig bile and human ashes on the cauldron, then pipette the brew.");
            return;
        }
        if (id == FROZEN) {
            q.give(p, KEY_DOLL, "You pry the doll key from the frozen servant.");
            if (q.at(p, ALKALI)) q.advance(p, ALKALI, DOLL);
            return;
        }
        if (id == THIEF) {
            q.give(p, EYE, "You find an eye gem on the thief.");
            return;
        }
        if (id == SHRINE_SON) {
            q.give(p, HAIRBRUSH, "You take mother's hairbrush from the shrine.");
            if (q.at(p, DOLL)) q.advance(p, DOLL, HAIR);
            q.checkpoint(p);
            return;
        }
        if (id == TRAP) {
            p.sendMessage("You drop through the trap door.");
            if (session != null) session.goTo(Native950QBrokenHomeRooms.THIEF_R);
            return;
        }
        if (id == CUPBOARD) {
            if (session != null && session.isSpawnedDoor(o)) {
                session.useDoor(o, option);
                return;
            }
            if (!Native950QuestExchange.owns(p, KEY_NOOSE) && q.stage(p) < NOOSE) {
                p.sendMessage("You need the noose key.");
                return;
            }
            p.sendMessage("You climb into the cupboard and into the hidden basement.");
            if (q.at(p, NOOSE)) q.advance(p, NOOSE, BASEMENT);
            if (session != null) session.goTo(Native950QBrokenHomeRooms.BASE_CORR);
            q.checkpoint(p);
            return;
        }
        if (id == PEEPHOLE) {
            p.sendMessage("You peek through the peephole - nothing friendly stares back.");
            return;
        }
        if (id == PRESSURE || id == 93631 || id == 93632 || id == 93641 || id == 93649
                || id == 93650 || id == 93658 || id == 93659 || id == 93667 || id == 93668) {
            if (session != null) {
                session.onStandPlate();
                if (session.ancientOpen())
                    p.sendMessage("The plates stay lit. Descend the stairs to the east.");
                else
                    p.sendMessage("Walk onto the middle pressure plate in front of the ancient door.");
            }
            return;
        }
        if (id == ANCIENT_DOOR) {
            if (session == null) {
                p.sendMessage("Enter the mansion through the front door first.");
                return;
            }
            if (!session.ancientOpen()) {
                p.sendMessage("The ancient door is sealed. Move the three southern statues, then stand on the middle pressure plate.");
                return;
            }
            p.sendMessage("The ancient door yields. You descend the stairs.");
            session.goTo(Native950QBrokenHomeRooms.GEAR_R);
            return;
        }
        if (id == GEAR) {
            p.sendMessage("You abseil down the mountaineering gear.");
            q.checkpoint(p);
            if (session != null) session.goTo(Native950QBrokenHomeRooms.CURSE_UP);
            return;
        }
        if (id == ROPE) {
            p.sendMessage("You climb the rope.");
            if (session != null) session.goTo(Native950QBrokenHomeRooms.CURSE_UP);
            return;
        }
        if (id == RANTINGS) {
            q.give(p, FRAG_C, "You tear the last scroll fragment from Ingram's rantings.");
            q.addFlag(p, FRAG3);
            p.sendMessage("Combine all three fragments with Nabor's notes to make a Break Curse scroll.");
            return;
        }
        if (id == CHEST_MEAT) {
            if (q.flag(p, MEAT1) && Native950QuestExchange.owns(p, MEAT)) {
                p.sendMessage("You already took mystery meat from a safe chest.");
                return;
            }
            q.give(p, MEAT, "You find mystery meat. It will fully heal you.");
            q.addFlag(p, MEAT1);
            return;
        }
        if (id == TEMPORAL) {
            if (q.stage(p) < COMPLETE && p.getTemporaryAttributtes().get(ATTR_REPLAY) == null) {
                p.sendMessage("A temporal seal blocks this chest on your first run.");
                return;
            }
            int tier = Math.min(8, Math.max(0, path(q.questFlags(p)) % 9));
            int need = (tier + 1) * 10;
            for (int s = 0; s < 26; s++) {
                if (p.getSkills().getLevelForXp(s) < need) {
                    p.sendMessage("You need level " + need + " in all non-elite skills for this chest.");
                    return;
                }
            }
            int lamp = TEMPORAL_LAMPS[tier];
            q.give(p, lamp, "You claim a tier " + (tier + 1) + " XP lamp from the temporal chest.");
            q.setFlags(p, withPath(q.questFlags(p), path(q.questFlags(p)) + 1));
        }
    }

    void useItemOnObject(Player p, WorldObject o, int slot, int itemId) {
        int id = o.getId();
        if (id == CLOCK_OBJ && itemId == CLOCK_HANDS) {
            boolean ok = Native950QuestExchange.exchangeSlot(p, slot, CLOCK_HANDS, new Item[]{new Item(EYE, 1)}, () -> q.word(p),
                    () -> q.valid(p) && q.stage(p) >= RAVEN,
                    () -> { if (q.at(p, RAVEN)) q.advance(p, RAVEN, CLOCK); });
            if (ok) {
                p.sendMessage("The clock ticks. An eye gem drops into your hand.");
                q.checkpoint(p);
            }
            return;
        }
        if (id == CAULDRON) {
            if (itemId == PIPETTE_BILE || itemId == HUMAN_ASHES) {
                if (itemId == PIPETTE_BILE) {
                    p.getInventory().deleteItem(PIPETTE_BILE, 1);
                    q.addFlag(p, BILE);
                } else {
                    p.getInventory().deleteItem(HUMAN_ASHES, 1);
                    q.addFlag(p, ASHES);
                }
                p.sendMessage("You tip it into the cauldron.");
                if (q.flag(p, BILE) && q.flag(p, ASHES)) {
                    q.addFlag(p, BREW);
                    p.sendMessage("The cauldron hisses - use an empty pipette to take the alkaline concoction.");
                }
                return;
            }
            if (itemId == PIPETTE_EMPTY && q.flag(p, BREW)) {
                p.getInventory().deleteItem(PIPETTE_EMPTY, 1);
                p.getInventory().addItem(new Item(ALKALINE, 1));
                p.sendMessage("You draw the alkaline concoction.");
                return;
            }
        }
        if ((id == DOOR || id == DOOR_PLAIN || id == DOOR_SIMPLE) && itemId == ALKALINE) {
            p.getInventory().deleteItem(ALKALINE, 1);
            p.sendMessage("The alkaline concoction eats through the seal. The door opens.");
            if (q.at(p, KNIVES)) q.advance(p, KNIVES, ALKALI);
            Native950QBrokenHomeInstance session = Native950QBrokenHomeInstance.of(p);
            if (session != null) session.goTo(Native950QBrokenHomeRooms.DOLL_R);
            return;
        }
        if (id == PIANO && itemId == KEY_PIANO) {
            p.sendMessage("The piano unlocks with a hollow chord.");
            return;
        }
    }

    private void sortBooks(Player p) {
        int s = q.stage(p);
        if (s < RAVEN) return;
        int n = books(q.questFlags(p)) + 1;
        q.setFlags(p, withBooks(q.questFlags(p), Math.min(5, n)));
        p.sendMessage("You rearrange the books. (" + books(q.questFlags(p)) + "/5)");
        if (books(q.questFlags(p)) >= 5) {
            q.give(p, EYE, "Two eye gems tumble from the stack.");
            q.give(p, EYE, "Another eye gem glints in the pile.");
            if (q.at(p, CLOCK) || q.at(p, RAVEN)) {
                if (q.at(p, RAVEN)) q.advance(p, RAVEN, CLOCK);
                if (q.at(p, CLOCK)) q.advance(p, CLOCK, STATUES);
            }
            p.sendMessage("The books are ordered. Head for the statue puzzle.");
        }
    }

    private void pushStatue(Player p) {
        Native950QBrokenHomeInstance session = Native950QBrokenHomeInstance.of(p);
        // Asylum pressure-plate puzzle: Move (not Push) the three southern statues.
        if (session != null && session.currentRoom() == Native950QBrokenHomeRooms.ANCIENT_R
                && q.stage(p) >= BASEMENT && q.stage(p) <= ANCIENT) {
            session.moveAncientStatue(null);
            return;
        }
        int s = q.stage(p);
        if (s >= STATUE_K && s <= SCYTHE) {
            int n = statues(q.questFlags(p)) + 1;
            q.setFlags(p, withStatues(q.questFlags(p), Math.min(10, n)));
            p.sendMessage("You investigate the statue. (" + statues(q.questFlags(p)) + ")");
            if (statues(q.questFlags(p)) >= 6 && s == STATUE_K) {
                q.give(p, KEY_SCYTHE, "The scythe key lies behind the last statue.");
                q.advance(p, STATUE_K, SCYTHE);
            }
            return;
        }
        if (s < CLOCK) { p.sendMessage("Nothing interesting happens."); return; }
        if (q.at(p, CLOCK) && books(q.questFlags(p)) < 5) {
            p.sendMessage("Finish sorting the books first.");
            return;
        }
        int n = statues(q.questFlags(p)) + 1;
        q.setFlags(p, withStatues(q.questFlags(p), Math.min(10, n)));
        p.sendMessage("You push a statue into place. (" + statues(q.questFlags(p)) + "/7)");
        if (statues(q.questFlags(p)) >= 7) {
            q.give(p, EYE, "The fourth eye gem rests on the table.");
            if (q.at(p, CLOCK)) q.advance(p, CLOCK, STATUES);
            p.sendMessage("The statue puzzle is solved.");
        }
    }

    void afterMovement(Player p) {
        if (!q.valid(p) || !Native950QBrokenHomeInstance.inMansion(p)) return;
        Native950QBrokenHomeInstance session = Native950QBrokenHomeInstance.of(p);
        if (session != null) session.onStandPlate();
        int s = q.stage(p);
        if (s < RAVEN || s >= BANISHED) return;
        if (s >= SHRINE && s < BANISHED && Math.random() < 0.08) {
            int dmg = Math.max(5, p.getMaxHitpoints() / 20);
            p.applyHit(new Hit(p, dmg, Hit.HitLook.REGULAR_DAMAGE));
            p.sendMessage("Purple energy burns you!", true);
        }
        if (p.getTemporaryAttributtes().get(ATTR_CHASE) != null && s >= NOOSE && s < BANISHED) {
            if (Math.random() < 0.12) {
                p.sendMessage("Senecianus catches you!");
                p.applyHit(new Hit(p, p.getHitpoints(), Hit.HitLook.REGULAR_DAMAGE));
            }
        }
    }

    void onDeath(Player p) {
        if (!q.valid(p) || q.stage(p) < RAVEN || q.stage(p) >= COMPLETE) return;
        Object d = p.getTemporaryAttributtes().get(ATTR_DEATHS);
        p.getTemporaryAttributtes().put(ATTR_DEATHS, (d instanceof Integer ? (Integer) d : 0) + 1);
        int deaths = d instanceof Integer ? (Integer) d + 1 : 1;
        double pct = deaths <= 1 ? 0.30 : deaths == 2 ? 0.35 : deaths == 3 ? 0.40 : 0.50;
        Native950QBrokenHomeInstance session = Native950QBrokenHomeInstance.of(p);
        if (session != null) session.restoreCheckpoint();
        p.heal(Math.max(1, (int) (p.getMaxHitpoints() * pct) - p.getHitpoints()));
        p.sendMessage("You wake in a safe room with " + (int) (pct * 100) + "% health. (Safe death.)");
    }
}
