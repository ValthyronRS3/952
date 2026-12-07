package com.rs.game.player.client;

import com.rs.game.Animation;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Equipment;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.game.player.actions.Action;
import com.rs.game.player.client.Native950HunterCreatures.Reward;
import com.rs.game.player.client.Native950HunterCreatures.Row;
import com.rs.game.player.client.Native950HunterCreatures.Trap;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.IntUnaryOperator;

/**
 * Falconry (Hunter 43/57/69) on the Piscatoris spotted, dark and dashing kebbits, which
 * already spawn and already publish a literal {@code Catch} in menu slot 1 of the 950
 * cache, so the existing NPC skill route carries the click with no router change.
 *
 * <p>Retail's two-step falcon (the glove swaps to {@code 10023} while the bird is out and
 * the kill is collected from a {@code Gyr Falcon [Retrieve]}) is not reproduced: the
 * native NPC layer does not bind {@code setNextNPCTransformation}, so a caught kebbit
 * cannot become a Gyr Falcon. The catch resolves in one step instead, with the same level
 * gates, rewards and Hunter XP. This is stated as an approximation in reports/hunter.md.
 */
public final class Native950Falconry {

    /** Falconer's glove with the bird on it; worn in the weapon slot in this engine. */
    public static final int GLOVE = 10024;
    /** Falconer's glove after the bird has been released. */
    public static final int RELEASED_GLOVE = 10023;
    static final int SWING_ANIMATION = 1560;
    static final int RESPAWN_TICKS = 100;

    private Native950Falconry() { }

    public static boolean verifyCacheBindings() {
        if (!Native950HunterAssets.item(GLOVE) || !Native950HunterAssets.item(RELEASED_GLOVE)
                || !Native950HunterAssets.verified("sequence", SWING_ANIMATION)) return false;
        for (Row row : Native950HunterCreatures.catchableBy(Trap.FALCONRY))
            if (!Native950HunterCreatures.supported(row)) return false;
        return true;
    }

    /** The falconry row for this NPC, or null when it is not a falconry kebbit. */
    public static Row definition(NPC npc, int option) {
        if (npc == null || option != 1 || !"Catch".equalsIgnoreCase(npc.getNative950MenuOption(1))) return null;
        Row row = Native950HunterCreatures.forNpc(npc.getId());
        return row != null && row.trap == Trap.FALCONRY && Native950HunterCreatures.supported(row) ? row : null;
    }

    public static boolean handles(NPC npc, int option) { return definition(npc, option) != null; }

    public static boolean start(Player player, NPC npc, int option) {
        Row row = definition(npc, option);
        return player != null && player.isNative950() && row != null
                && player.getActionManager().setAction(new FalconAction(npc, row));
    }

    /** "You need both hands free to use a falcon" - the glove occupies the weapon slot. */
    static boolean armed(Player player) {
        return player.getEquipment().getWeaponId() == GLOVE && player.getEquipment().getShieldId() == -1;
    }

    /**
     * No published falconry formula exists either; the same declared curve the trap and net
     * paths use is applied, with no bait term because falconry has no bait.
     */
    static int catchChance(int hunterLevel, int required) {
        return Math.min(95, Math.max(5, 35 + Math.max(0, hunterLevel - required) * 2));
    }

    static final class FalconAction extends Action {
        private final NPC npc;
        private final Row row;
        private final IntUnaryOperator rolls;
        private WorldTile origin;
        private Object controller;
        private boolean resolved;
        private Item[] reward;
        FalconAction(NPC npc, Row row) { this(npc, row, bound -> ThreadLocalRandom.current().nextInt(bound)); }
        FalconAction(NPC npc, Row row, IntUnaryOperator rolls) { this.npc = npc; this.row = row; this.rolls = rolls; }
        @Override public boolean start(Player player) {
            origin = new WorldTile(player);
            controller = player.getControlerManager().getControler();
            if (!process(player)) return false;
            player.setNextFaceEntity(npc);
            player.setNextAnimation(new Animation(SWING_ANIMATION));
            player.sendMessage("You release the falcon...");
            setActionDelay(player, 3);
            return true;
        }
        @Override public boolean process(Player player) {
            if (resolved || !Native950ThievingHunterAssets.ready(player, origin, controller)
                    || !Native950ThievingHunterAssets.npcCurrent(npc, npc.getId())
                    || !Native950World.getInstance().nativeNpcs().contains(npc)
                    || definition(npc, 1) != row || Native950Thieving.underCombat(player)) return false;
            if (!armed(player)) {
                player.sendMessage("You need a falconer's glove and both hands free to use a falcon."); return false;
            }
            if (player.getSkills().getLevel(Skills.HUNTER) < row.level) {
                player.sendMessage("You need a Hunter level of " + row.level + " to capture this kebbit."); return false;
            }
            return Native950Skilling.canGiveItems(player, rewards());
        }
        /** Rolled once so the room check and the payout are always the same items. */
        private Item[] rewards() {
            if (reward != null) return reward;
            List<Item> out = new ArrayList<Item>();
            for (Reward line : row.rewards) out.add(line.roll(rolls));
            return reward = out.toArray(new Item[out.size()]);
        }
        @Override public int processWithDelay(Player player) {
            if (!process(player)) return -1;
            if (rolls.applyAsInt(100) >= Math.min(95, catchChance(Native950HunterBoosts.effectiveLevel(player), row.level) + Native950HunterBoosts.successBonus(player))) {
                resolved = true;
                player.sendMessage("The falcon swoops down on the kebbit, but just barely misses catching it.");
                return -1;
            }
            if (!Native950Skilling.giveItems(player, rewards())) return -1;
            resolved = true;
            Native950HunterBoosts.award(player, row.xp);
            Native950Urns.fill(player, Skills.HUNTER, row.level, row.xp); // urns: base XP
            player.addCreaturesCaught();
            Native950LeaguesGlobal.hunted(player);
            player.sendMessage("The falcon successfully swoops down and captures the "
                    + row.name.toLowerCase(Locale.ROOT) + ".");
            Native950World.getInstance().respawnCapturedCreature(npc, RESPAWN_TICKS);
            return -1;
        }
        @Override public void stop(Player player) {
            if (!resolved) player.setNextAnimation(new Animation(-1));
            player.setNextFaceEntity(null);
            setActionDelay(player, 1);
        }
    }

    /** Equipment slot the glove occupies, exposed for the acceptance program. */
    static int gloveSlot() { return Equipment.SLOT_WEAPON; }
}
