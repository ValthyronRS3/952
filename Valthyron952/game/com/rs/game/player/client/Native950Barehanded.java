package com.rs.game.player.client;

import com.rs.game.WorldTile;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.game.player.actions.Action;
import com.rs.game.player.actions.hunter.FlyingEntityHunter.FlyingEntities;
import java.util.Locale;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.IntUnaryOperator;

/**
 * Barehanded butterfly catching, the 80-95 Hunter route of {@code Butterfly netting#Barehanded}.
 *
 * <p>"With high Hunter and Agility levels, butterflies can be caught without a butterfly jar or
 * butterfly net. While this rewards players with significantly higher Hunter experience, as well
 * as some Agility experience, the butterfly is released immediately afterwards and cannot be kept
 * for personal use." A 2013 patch note settles how the client picks between the two: "You will now
 * try and catch a butterfly with your hands if you have your butterfly net sheathed", so an
 * unarmed qualified player catching a butterfly takes this path and a netted one keeps the
 * existing {@link Native950Hunter.CatchAction}.
 *
 * <p>Two things retail does are deliberately not reproduced and are stated in reports/hunter.md:
 * the small crystal triskelion part, and the ring of metamorphosis double-experience chance.
 */
public final class Native950Barehanded {

    /**
     * {@code Butterfly netting#Barehanded}: NPC id, Hunter level, Agility level, Hunter XP,
     * Agility XP. The four NPC ids are the existing pinned {@code FlyingEntities} butterflies.
     */
    private static final int[][] ROWS = {
            {5085, 80, 75, 276, 50},   // Ruby harvest
            {5084, 85, 80, 318, 70},   // Sapphire glacialis
            {5083, 90, 85, 355, 100},  // Snowy knight
            {5082, 95, 90, 475, 125},  // Black warlock
    };

    private Native950Barehanded() { }

    public static boolean verifyCacheBindings() {
        for (int[] row : ROWS) if (!Native950Hunter.supports(FlyingEntities.forNPCId(row[0]))) return false;
        return true;
    }

    /** The barehanded row of an NPC id, without needing a live NPC. Table seam for the tests. */
    static int[] rowForNpc(int npcId) {
        for (int[] row : ROWS) if (row[0] == npcId) return row.clone();
        return null;
    }

    /** The barehanded row for this NPC, or null when the creature has no barehanded catch. */
    static int[] row(NPC npc, int option) {
        FlyingEntities data = Native950Hunter.definition(npc, option);
        if (data == null || data.isImpling()) return null;
        for (int[] row : ROWS) if (row[0] == data.getNpcId()) return row;
        return null;
    }

    public static boolean handles(NPC npc, int option) { return row(npc, option) != null; }

    /** True when this click should catch with bare hands instead of with a net. */
    public static boolean preferred(Player player, NPC npc, int option) {
        int[] row = row(npc, option);
        if (row == null || player == null || !player.isNative950()) return false;
        int weapon = player.getEquipment().getWeaponId();
        if (weapon == Native950Hunter.NET || weapon == Native950Hunter.MAGIC_NET) return false;
        return player.getSkills().getLevel(Skills.HUNTER) >= row[1]
                && player.getSkills().getLevel(Skills.AGILITY) >= row[2];
    }

    public static boolean start(Player player, NPC npc, int option) {
        int[] row = row(npc, option);
        return row != null && player != null && player.isNative950()
                && player.getActionManager().setAction(new BarehandAction(npc, option, row));
    }

    /**
     * No barehanded formula is published either. The 910 curve's shape is kept with its
     * bare-hands term (DynamicFormula 1 -> +5, against the net's +10 and the magic net's +15),
     * which is the same declared approximation the netted path already uses.
     */
    static int catchChance(int hunterLevel, int required) {
        return Math.min(95, Math.max(5, 35 + Math.max(0, hunterLevel - required) * 2 + 5));
    }

    static final class BarehandAction extends Action {
        private final NPC npc;
        private final int option;
        private final int[] row;
        private final IntUnaryOperator rolls;
        private WorldTile origin;
        private Object controller;
        private boolean resolved;
        BarehandAction(NPC npc, int option, int[] row) {
            this(npc, option, row, bound -> ThreadLocalRandom.current().nextInt(bound));
        }
        BarehandAction(NPC npc, int option, int[] row, IntUnaryOperator rolls) {
            this.npc = npc; this.option = option; this.row = row; this.rolls = rolls;
        }
        @Override public boolean start(Player player) {
            origin = new WorldTile(player);
            controller = player.getControlerManager().getControler();
            if (!process(player)) return false;
            player.setNextFaceEntity(npc);
            player.sendMessage("You reach out for the " + npc.getName().toLowerCase(Locale.ROOT) + "...");
            setActionDelay(player, 2);
            return true;
        }
        @Override public boolean process(Player player) {
            if (resolved || !Native950ThievingHunterAssets.ready(player, origin, controller)
                    || !Native950ThievingHunterAssets.npcCurrent(npc, row[0])
                    || !Native950World.getInstance().nativeNpcs().contains(npc)
                    || !Native950ThievingHunterAssets.npcReach(player, npc)
                    || Native950Barehanded.row(npc, option) != row
                    || Native950Thieving.underCombat(player)) return false;
            int weapon = player.getEquipment().getWeaponId();
            if (weapon == Native950Hunter.NET || weapon == Native950Hunter.MAGIC_NET) return false;
            if (player.getSkills().getLevel(Skills.HUNTER) < row[1]) {
                player.sendMessage("You need Hunter level " + row[1] + " to catch this butterfly barehanded.");
                return false;
            }
            if (player.getSkills().getLevel(Skills.AGILITY) < row[2]) {
                player.sendMessage("You need Agility level " + row[2] + " to catch this butterfly barehanded.");
                return false;
            }
            return true;
        }
        @Override public int processWithDelay(Player player) {
            if (!process(player)) return -1;
            if (rolls.applyAsInt(100) >= Math.min(95, catchChance(Native950HunterBoosts.effectiveLevel(player), row[1]) + Native950HunterBoosts.successBonus(player))) {
                resolved = true;
                player.sendMessage("The butterfly slips through your fingers.");
                return -1;
            }
            // No item exchange at all: "the butterfly is released immediately afterwards and
            // cannot be kept for personal use", so the catch is pure experience.
            resolved = true;
            Native950HunterBoosts.award(player, row[3]);
            Native950Urns.fill(player, Skills.HUNTER, row[1], row[3]); // urns: base XP
            Native950AgilityBoosts.award(player, row[4]);
            player.addCreaturesCaught();
            Native950LeaguesGlobal.hunted(player);
            player.sendMessage("You catch the " + npc.getName().toLowerCase(Locale.ROOT)
                    + " with your bare hands and release it.");
            Native950World.getInstance().respawnCapturedButterfly(npc, Native950Hunter.RESPAWN_TICKS);
            return -1;
        }
        @Override public void stop(Player player) {
            player.setNextFaceEntity(null);
            setActionDelay(player, 1);
        }
    }
}
