package com.rs.game.player.client;

import com.rs.cache.loaders.NPCDefinitions;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.game.player.actions.Action;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.IntUnaryOperator;

/**
 * SKILLS11 hunter: Charming moths (RS3 wiki "Charming moth", "Hunter#Charming moths").
 *
 * <p>Wiki: "Charming moths are Hunter creatures that can be caught barehanded with level 88 Hunter and 83 Agility. They are
 * found on the eastern coast of the Wilderness, near Daemonheim. ... Charming moths can be caught multiple times before
 * fleeing, awarding a charm and experience for each successful catch. Successful catch awards 570 Hunter experience and 90
 * Agility experience." Charm table: gold 4/10, green 3/10, crimson 2/10, blue 1/10. NPC 23139; the twelve LocLine pins are
 * appended to {@code data/npcs/spawns.json}.
 *
 * <p>APPROX (wiki silent): the catch chance is the port's barehanded curve ({@link Native950Barehanded#catchChance}) plus
 * worn Hunter boosts; a moth flees after a catch 1 time in {@link #FLEE_ONE_IN}; the rare crystal triskelion fragment row
 * has no published rate and is not rolled. Tellervo's net (665 XP, no Agility XP) is not bound.
 */
public final class Native950HunterCharmingMoths {
    static final int MOTH = 23139, HUNTER = 88, AGILITY = 83, FLEE_ONE_IN = 4, RESPAWN_TICKS = 30;
    static final double HUNTER_XP = 570, AGILITY_XP = 90;
    /** Gold, green, crimson, blue charm with their tenths. */
    static final int[][] CHARMS = {{12158, 4}, {12159, 3}, {12160, 2}, {12163, 1}};

    private Native950HunterCharmingMoths() { }

    static boolean candidate(int npcId) { return npcId == MOTH; }
    static boolean verifiedNpc(int npcId, NPCDefinitions d) { return npcId == MOTH && d != null && d.hasOption("Catch") && Native950HunterAssets.verified("npc", MOTH); }

    public static boolean handlesNpc(NPC npc, int option) {
        return npc != null && npc.getId() == MOTH && option >= 1 && option <= 5 && "Catch".equalsIgnoreCase(npc.getNative950MenuOption(option))
                && Native950HunterAssets.verified("npc", MOTH);
    }

    static int charm(int tenthsRoll) {
        int r = tenthsRoll;
        for (int[] c : CHARMS) { if (r < c[1]) return c[0]; r -= c[1]; }
        return CHARMS[CHARMS.length - 1][0];
    }

    public static boolean start(Player p, NPC npc, int option) {
        return handlesNpc(npc, option) && p != null && p.isNative950()
                && p.getActionManager().setAction(new CatchAction(npc, bound -> ThreadLocalRandom.current().nextInt(bound)));
    }

    static final class CatchAction extends Action {
        private final NPC npc; private final IntUnaryOperator rolls;
        private WorldTile origin; private Object controller; private boolean resolved;
        CatchAction(NPC npc, IntUnaryOperator rolls) { this.npc = npc; this.rolls = rolls; }
        @Override public boolean start(Player p) {
            origin = new WorldTile(p); controller = p.getControlerManager().getControler();
            if (!process(p)) return false;
            p.setNextFaceEntity(npc); p.sendMessage("You reach out for the charming moth...");
            setActionDelay(p, 2); return true;
        }
        @Override public boolean process(Player p) {
            if (resolved || !Native950ThievingHunterAssets.ready(p, origin, controller) || npc.hasFinished()
                    || !Native950World.getInstance().nativeNpcs().contains(npc) || !Native950ThievingHunterAssets.npcReach(p, npc)
                    || Native950Thieving.underCombat(p)) return false;
            if (p.getSkills().getLevel(Skills.HUNTER) < HUNTER) { p.sendMessage("You need Hunter level " + HUNTER + " to catch a charming moth."); return false; }
            if (p.getSkills().getLevel(Skills.AGILITY) < AGILITY) { p.sendMessage("You need Agility level " + AGILITY + " to catch a charming moth."); return false; }
            if (Native950LeagueRelics.wranglerBank(p)) return true;
            return Native950Skilling.canGiveItems(p, new Item[]{new Item(CHARMS[0][0], Native950LeagueRelics.animalWrangler(p) ? 10 : 1)});
        }
        @Override public int processWithDelay(Player p) {
            if (!process(p)) return -1;
            resolved = true;
            if (!Native950LeagueRelics.animalWrangler(p) && rolls.applyAsInt(100) >= Math.min(95, Native950Barehanded.catchChance(Native950HunterBoosts.effectiveLevel(p), HUNTER) + Native950HunterBoosts.successBonus(p))) {
                p.sendMessage("The charming moth slips through your fingers."); return -1;
            }
            int charms = Native950LeagueRelics.animalWrangler(p) ? 10 : 1;
            Item charm = new Item(charm(rolls.applyAsInt(10)), charms);
            if (Native950LeagueRelics.wranglerBank(p)) { Native950LeagueRelics.bank(p, charm); p.sendMessage("The hunter loot is sent to your bank."); }
            else if (!Native950Skilling.giveItems(p, new Item[]{charm})) return -1;
            Native950HunterBoosts.award(p, HUNTER_XP);
            Native950Urns.fill(p, Skills.HUNTER, HUNTER, HUNTER_XP);
            Native950AgilityBoosts.award(p, AGILITY_XP);
            p.addCreaturesCaught();
            Native950LeaguesGlobal.hunted(p);
            Native950LeagueRelics.wranglerBonus(p, "hunter");
            if (rolls.applyAsInt(FLEE_ONE_IN) == 0) {
                p.sendMessage("You catch the charming moth and find a charm; the moth flutters away.");
                Native950World.getInstance().respawnCapturedButterfly(npc, RESPAWN_TICKS);
            } else p.sendMessage("You catch the charming moth and find a charm, then let it go.");
            return -1;
        }
        @Override public void stop(Player p) { p.setNextFaceEntity(null); setActionDelay(p, 1); }
    }
}

