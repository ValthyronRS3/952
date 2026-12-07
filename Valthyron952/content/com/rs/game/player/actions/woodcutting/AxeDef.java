package com.rs.game.player.actions.woodcutting;

import com.google.common.collect.ImmutableList;
import com.rs.game.player.Equipment;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;

/**
 * @author lare96 <http://github.com/lare96>
 */
public enum AxeDef {
    // RS3 hatchet progression: levels are item param 771 and power is item param 485
    // (both re-checked against the wiki Hatchets table). Power is the roll value used
    // by the Woodcutting low/high chance formula, not an action delay. The fourth-pass
    // native path reads woodcutting-hatchets-950.tsv; these rows serve the legacy branch.
    BRONZE(1351, 1, 879, 17091, 100, 1),
    IRON(1349, 10, 877, 17090, 200, 2),
    STEEL(1353, 20, 875, 17089, 300, 3),
    BLACK(1361, 25, 873, 17088, 350, 4),
    MITHRIL(1355, 30, 871, 17087, 420, 5),
    ADAMANT(1357, 40, 869, 17086, 525, 7),
    RUNE(1359, 50, 867, 17085, 630, 10),
    INFERNO(13661, 60, 10251, 17093, 800, 13),
    DRAGON(6739, 60, 2846, 17092, 800, 13),
    CRYSTAL(32645, 70, 25165, 25064, 910, 14);


    public static final ImmutableList<AxeDef> ALL = ImmutableList.copyOf(values());

    public final int itemId;
    public final int level;
    public final int emote;
    public final int specialEmote;
    public final int power;
    public final int time;

    AxeDef(int itemId, int level, int emote, int specialEmote, int power, int time) {
        this.itemId = itemId;
        this.level = level;
        this.emote = emote;
        this.specialEmote = specialEmote;
        this.power = power;
        this.time = time;
    }

    public static AxeDef get(Player player) {
        for (AxeDef axe : ALL.reverse()) {
            boolean hasAxe = player.getInventory().containsItem(axe.itemId, 1)
                    || player.getEquipment().has(Equipment.SLOT_WEAPON, axe.itemId)
                    || player.getToolBelt().contains(axe.itemId);
            if (hasAxe && player.getSkills().getLevelForXp(Skills.WOODCUTTING) >= axe.level) {
                return axe;
            }
        }
        return null;
    }
}
