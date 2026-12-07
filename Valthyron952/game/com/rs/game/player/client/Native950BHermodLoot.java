package com.rs.game.player.client;

import com.rs.game.item.Item;
import com.rs.game.player.Player;

import java.util.ArrayList;
import java.util.List;

/**
 * BOSSES10 hermod: "Each member of the group will receive their own drop" (wiki "Hermod, the Spirit of War" rev 37182384).
 * Every player who damaged this Hermod gets: one common roll (x/128 table), the Hermodic plate roll (1/10), the animated
 * drumsticks bad-luck roll while not owned (1/64, "The denominator decreases by 1 for every kill until the drop is guaranteed
 * at 64 kills"), Hermod's helmet (1/500); the framework adds each recipient's Herman roll (pets.properties, 1/2,000, threshold
 * 400). Hermod "does not have access to the rare drop table". Items land at Hermod's tile, private to their owner.
 */
final class Native950BHermodLoot {
    static final int DRUMSTICKS = 55216;
    static final Native950BossLoot.Policy POLICY = Native950BossLoot.Policy.custom((b, killed, kit) -> {
        for (Player p : kit.ranking().keySet()) kit.award(p, rewards(p, kit), Native950BossLoot.Destination.GROUND);
    });

    private Native950BHermodLoot() { }

    static List<Item> rewards(Player p, Native950BossLoot.Kit kit) {
        List<Item> items = new ArrayList<Item>(kit.roll("main"));
        items.addAll(kit.roll("uniques"));
        if (!kit.owns(p, DRUMSTICKS))
            items.addAll(kit.rollRow("drumsticks", "Animated drumsticks", 1, drumsticksDenominator(Native950BossKillCount.kills(p, Native950BHermod.KEY))));
        items.addAll(kit.roll("trophy"));
        return items;
    }

    /** Kill number {@code kc} (this kill included, KC is recorded before loot): 1/64 on the first kill, 1/1 from the 64th. */
    static int drumsticksDenominator(int kc) {
        int guarantee = Native950BossAttacks.load(Native950BHermod.KEY).constant("drumsticksGuarantee");
        return Math.max(1, guarantee + 1 - Math.max(1, kc));
    }
}
