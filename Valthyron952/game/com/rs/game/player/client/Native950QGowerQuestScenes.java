package com.rs.game.player.client;

import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;

import java.util.Arrays;

import static com.rs.game.player.client.Native950QGowerQuest.*;

/** Gower Quest - farm crafting, black hole, Behind the Scenes portals, titan, lamps. */
final class Native950QGowerQuestScenes {
    private final Native950QGowerQuest q;

    Native950QGowerQuestScenes(Native950QGowerQuest q) { this.q = q; }

    void useObject(Player p, WorldObject o, int option) {
        int id = o.getId();
        if (id == RESET_CRATE) {
            if (q.stage(p) < COMPLETE) return;
            q.set(p, 0, 0);
            p.sendMessage("You reset Gower Quest (rewards and quest point removed on retail; here stage clears).");
            return;
        }
        if (id == CRATE) {
            q.give(p, ESSENCE, "You find pure essence in the crate.");
            q.addFlag(p, GOT_ESS);
            return;
        }
        if (id == BARREL) {
            q.give(p, SPROUT, "You fish a brussels sprout from the water barrel.");
            q.addFlag(p, GOT_SPROUT);
            return;
        }
        if (id == SCARECROW) {
            q.give(p, MOUNT, "You take a cruciferous mounting from the scarecrow.");
            q.addFlag(p, GOT_MOUNT);
            return;
        }
        if (id == TROUGH) {
            q.give(p, ROOT, "You dig a broccoli root from the food trough.");
            q.addFlag(p, GOT_ROOT);
            return;
        }
        if (id == SPIN_WHEEL) {
            if (!Native950QuestExchange.owns(p, ROOT)) {
                p.sendMessage("You need a broccoli root to spin.");
                return;
            }
            if (Native950QuestExchange.exchange(p, new Item[]{new Item(ROOT, 1)}, new Item[]{new Item(STRING, 1)},
                    () -> q.word(p), () -> true, () -> q.addFlag(p, GOT_STRING)))
                p.sendMessage("You spin the broccoli root into broccoli string.");
            return;
        }
        if (id == TABLE) {
            if (option == 2) { // Look under
                q.give(p, ORANGE, "Under the table you find an orange.");
                q.addFlag(p, BH_ORANGE);
            } else {
                q.give(p, ROCK, "You take a rock from the table.");
                q.addFlag(p, BH_ROCK);
            }
            return;
        }
        if (id == WALL) {
            p.sendMessage("Use the rock on this wall.");
            return;
        }
        if (id == BUMPY) {
            p.sendMessage("Use the small key on the bumpy wall.");
            return;
        }
        if (id == WISPY) {
            p.sendMessage("Use the tinderbox on the scary wispy thing.");
            return;
        }
        if (id == SHAPE) {
            p.sendMessage("Use the skull on the unusual shape.");
            return;
        }
        if (id == GATE) {
            if (!q.flag(p, BH_SKULL) && !q.flag(p, BH_WALL)) {
                p.sendMessage("Solve the Black Hole puzzles first.");
                return;
            }
            p.setNextWorldTile(BEHIND_TILE);
            p.sendMessage("You enter The Gate of Lloigh-enn. Speak to Thordur / Spiral Orb.");
            if (q.at(p, BLACKHOLE)) { /* stay until thordur */ }
            return;
        }
        if (id == SPIRAL_OBJ) {
            q.addFlag(p, SPIRAL);
            if (q.at(p, BLACKHOLE)) q.advance(p, BLACKHOLE, BEHIND);
            p.sendMessage("Spiral Orb spins a briefing: Lucien, Steve, and Thok each hold a fragment.");
            return;
        }
        if (id == PORTAL_BANK) {
            p.setNextWorldTile(BANK_TILE);
            p.sendMessage("Central Bank Portal.");
            return;
        }
        if (id == PORTAL_GE) {
            p.setNextWorldTile(GE_TILE);
            p.sendMessage("Grand Exchange Maintenance.");
            return;
        }
        if (id == PORTAL_BETA) {
            p.setNextWorldTile(BETA_TILE);
            p.sendMessage("Beta Room Portal.");
            return;
        }
        if (id == PORTAL_ALTAR) {
            if (q.stage(p) < ALTAR && !(q.flag(p, FRAG1) && q.flag(p, FRAG2) && q.flag(p, FRAG3))) {
                p.sendMessage("You still need all three life altar fragments.");
                return;
            }
            q.tryFragmentsDone(p);
            p.setNextWorldTile(ALTAR_TILE);
            p.sendMessage("Life Altar Portal.");
            return;
        }
        if (id == EXIT) {
            p.setNextWorldTile(BEHIND_TILE);
            p.sendMessage("You leave the area.");
            return;
        }
        if (id == PIPES) {
            q.give(p, FRAG_2, "The pipes click into place. Life altar fragment 2!");
            q.addFlag(p, FRAG2);
            q.tryFragmentsDone(p);
            return;
        }
        if (id == VAULT_LOCKED || id == VAULT_OPEN) {
            if (!q.flag(p, VAULT_OK) && id == VAULT_LOCKED) {
                p.sendMessage("The vault is locked. Soften Claire/Ernie after the heist crew is ready.");
                return;
            }
            p.sendMessage("You enter the vault. Open the Bank Safety box.");
            return;
        }
        if (id == SAFETY || id == SAFETY_OPEN) {
            q.give(p, FRAG_1, "Inside the safety box: life altar fragment 1!");
            q.addFlag(p, FRAG1);
            q.tryFragmentsDone(p);
            return;
        }
        if (id == UNICORN || id == ISLAND || id == BUBBLES || id == JETTY) {
            p.sendMessage("Max training progress noted.");
            return;
        }
        if (id == LIFE_ALTAR) {
            p.sendMessage("The Life Altar needs its fragments - and a fight with the Black Knight Titan.");
            if (Native950QuestExchange.owns(p, FRAG_1)) p.getInventory().deleteItem(FRAG_1, 1);
            if (Native950QuestExchange.owns(p, FRAG_2)) p.getInventory().deleteItem(FRAG_2, 1);
            if (Native950QuestExchange.owns(p, FRAG_3)) p.getInventory().deleteItem(FRAG_3, 1);
            fightTitan(p);
        }
    }

    void useItemOnObject(Player p, WorldObject o, int slot, int itemId) {
        int id = o.getId();
        if (id == SPIN_WHEEL && itemId == ROOT) {
            useObject(p, o, 1);
            return;
        }
        if (id == WALL && itemId == ROCK) {
            p.getInventory().deleteItem(ROCK, 1);
            q.addFlag(p, BH_WALL);
            p.sendMessage("You wedge the rock into the wall.");
            return;
        }
        if (id == BUMPY && itemId == SMALL_KEY) {
            p.getInventory().deleteItem(SMALL_KEY, 1);
            q.give(p, TINDERBOX, "The bumpy wall yields a tinderbox.");
            q.addFlag(p, BH_TINDER);
            return;
        }
        if (id == WISPY && itemId == TINDERBOX) {
            p.getInventory().deleteItem(TINDERBOX, 1);
            q.give(p, SKULL, "The wispy thing drops a skull.");
            q.addFlag(p, BH_SKULL);
            return;
        }
        if (id == SHAPE && itemId == SKULL) {
            p.getInventory().deleteItem(SKULL, 1);
            p.sendMessage("The unusual shape accepts the skull. The Gate of Lloigh-enn awaits.");
            q.addFlag(p, BH_SKULL);
        }
    }

    void fightTitan(Player p) {
        if (q.stage(p) < ALTAR) {
            if (q.flag(p, FRAG1) && q.flag(p, FRAG2) && q.flag(p, FRAG3) && q.at(p, BEHIND))
                q.advance(p, BEHIND, ALTAR);
            if (q.stage(p) < ALTAR) {
                p.sendMessage("Investigate the Life Altar first.");
                return;
            }
        }
        Native950QuestKills.retire(p, q, TAG_TITAN);
        WorldTile t = new WorldTile(ALTAR_TILE.getX() + 2, ALTAR_TILE.getY(), 0);
        Native950NpcCombatProfile profile = Native950QuestKills.catalogProfile(TITAN_FIGHT);
        if (profile != null) Native950QuestKills.summonBoss(p, q, TAG_TITAN, TITAN_FIGHT, t, profile);
        else Native950QuestKills.summon(p, q, TAG_TITAN, TITAN_FIGHT, t, 20);
        p.sendMessage("The Black Knight Titan challenges you!");
    }

    void onTitanDeath(Player killer) {
        Native950QuestKills.retire(killer, q, TAG_TITAN);
        Object o = killer.getTemporaryAttributtes().get(ATTR_KILLS);
        int kills = (o instanceof Integer ? (Integer) o : 0) + 1;
        killer.getTemporaryAttributtes().put(ATTR_KILLS, kills);
        killer.sendMessage("Black Knight Titan defeated (" + kills + "/6).");
        if (kills == 3 && q.at(killer, ALTAR)) {
            q.advance(killer, ALTAR, TITAN3);
            killer.sendMessage("A cutscene plays. The Titan returns stronger - three more!");
            fightTitan(killer);
            return;
        }
        if (kills >= 6) {
            if (q.at(killer, ALTAR)) q.advance(killer, ALTAR, TITAN6);
            if (q.at(killer, TITAN3)) q.advance(killer, TITAN3, TITAN6);
            killer.sendMessage("The Titan falls for good. Speak to the Gower brothers!");
            killer.setNextWorldTile(FARM);
            return;
        }
        if (kills < 6) fightTitan(killer);
    }

    void rubLamp(Player p, int slot, int id) {
        if (p.isXpLocked()) { p.sendMessage("Your experience is locked."); return; }
        double xp;
        if (id == LAMP_IAN) xp = 250;
        else if (id == LAMP_PAUL) xp = 1500;
        else xp = 12000;
        final double amount = xp;
        Native950DndSkillChoice.open(p, slot, id, "Choose a free-to-play skill for " + (int) amount + " XP",
                Arrays.copyOf(F2P_SKILLS, F2P_SKILLS.length),
                skill -> {
                    boolean done = Native950QuestExchange.exchangeSlot(p, slot, id, new Item[0], () -> q.word(p),
                            () -> !p.isXpLocked(),
                            () -> p.getSkills().addNative950RewardXp(skill, amount));
                    if (done) p.sendMessage("The lamp grants you " + (long) amount + " " + Skills.SKILL_NAME[skill] + " XP.");
                });
    }
}
