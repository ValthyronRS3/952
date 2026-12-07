package com.rs.game.player.client;

import com.rs.game.item.Item;
import com.rs.game.player.Player;
import java.util.ArrayList;
import java.util.List;

/**
 * BOSSAUTH araxxor: the Corporeal Beast's drop model (wiki Corporeal Beast 37153250 "Drops"; Gem drop table 36827234), over
 * {@code bosses/corporeal-beast/drops.tsv}. The player who dealt the most damage receives one main roll; the main table's
 * unassigned 10/512 is the gem drop table, "whereupon its contents are rolled 10 times", each gem roll's own unassigned 1/128
 * moving the drop up to the rare table ({@link Native950BossRareDrops}); the sigil table is rolled every kill on its own (1/256,
 * then an equal chance of each sigil); then the tertiary head and the level-785 Starved ancient effigy. Charms come from
 * {@code charms.properties} (13 per drop), the Corporeal bone from {@code pets.properties} (threshold rule).
 */
final class Native950BCorporealBeastLoot {
    /** "a 10/512 chance of rolling the gem drop table, whereupon its contents are rolled 10 times" (Corporeal Beast, Drops). */
    static final int GEM_ROLLS = 10;
    /** The Beast's combat level for the effigy rate (Corporeal Beast infobox "level = 785"; Template:DropsLineEffigy). */
    static final int LEVEL = 785;

    static final Native950BossLoot.Policy POLICY = Native950BossLoot.Policy.custom((battle, killed, kit) -> {
        if (kit.ranking().isEmpty()) return;
        Player p = kit.ranking().keySet().iterator().next();
        List<Item> items = new ArrayList<Item>(kit.roll("main"));
        if (items.isEmpty()) for (int i = 0; i < GEM_ROLLS; i++) items.addAll(gem(kit));
        items.addAll(kit.roll("sigils"));
        items.addAll(kit.roll("tertiary"));
        items.addAll(Native950BTheMagisterLoot.effigy(kit, p, LEVEL));
        kit.award(p, items, Native950BossLoot.Destination.GROUND);
    });

    /** One gem-drop-table roll; its unassigned 1/128 is the "Rare drop table" row (Gem drop table 36827234). */
    static List<Item> gem(Native950BossLoot.Kit kit) {
        List<Item> gems = kit.roll("gems");
        return gems.isEmpty() ? Native950BossRareDrops.roll(kit.random()) : gems;
    }

    private Native950BCorporealBeastLoot() { }
}
