package com.rs.game.player.client;

import com.rs.game.World;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.item.floor.FloorItem;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.content.ItemConstants;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** The native transport seam over the existing NPC tables and World floor-item lifecycle. */
public final class Native950Loot {
    private Native950Loot() { }
    public static final int PRIVATE_SECONDS = 60;
    static Item goldenTouch(Player owner,Item item){
        if(owner==null||item==null||!Native950RangedMagicAbilityExpansion.goldenTouch(owner)||!Native950MagicUtility.alchemisable(item.getId(),true))return item;
        int value=Native950MagicUtility.alchemyCoins(item.getId(),true);
        int limit=Native950GameSettings.get(owner,41696);
        long coins=(long)value*item.getAmount();
        return value>5&&value<=limit&&coins<=Integer.MAX_VALUE?new Item(995,(int)coins):item;
    }
    // runescape.wiki/w/Drops and /w/Drop: invisible to others for the first 100 ticks, then "remain on the ground
    // for another 200 ticks" - 60 s private + 120 s public (Utils.secondsToTicks: 0.6 s per tick).
    public static final int PUBLIC_SECONDS = 120;

    /** Invoked once on NPC death by the world owner, with the existing damage-credit winner. */
    public static List<FloorItem> createDeathDrops(NPC npc, Player owner) {
        Native950PrayerEquipment.onKill(owner, npc); // SKILLS11 prayer: ectoplasmator ghost XP
        List<Item> selected = Native950NpcDrops.roll(npc, owner);
        if (selected.isEmpty()) return Collections.emptyList();
        WorldTile tile = new WorldTile(npc.getCoordFaceX(npc.getSize()), npc.getCoordFaceY(npc.getSize()), npc.getPlane());
        List<FloorItem> created = new ArrayList<FloorItem>(selected.size());
        for (Item original : selected) {
            if(!Native950DropSocialSettings.receivesClue(owner,original.getId()))continue;
            if (Native950NecromancyGrimoire.storeBones(owner, original)) { Native950BossRecords.recordDrop(owner,npc.getId(),original.getId(),original.getAmount()); continue; } // SKILLS11P2 necromancy: Underworld Grimoire bones to the focus storage (before the bonecrusher)
            // Drop cleaners: a carried bonecrusher/herbicide/seedicide destroys selected unnoted drops for XP.
            if (Native950DropCleaners.consume(owner, original)) { Native950BossRecords.recordDrop(owner,npc.getId(),original.getId(),original.getAmount()); continue; }
            if (Native950InventionSpringCleaner.consume(owner, original, tile)) { Native950BossRecords.recordDrop(owner,npc.getId(),original.getId(),original.getAmount()); continue; } // BIG8P2 invention: spring cleaner
            // Urns: "the player does not receive demonic ashes as a drop when killing a demon with a suitable urn".
            if (Native950Urns.collectAshes(owner, original.getId(), original.getAmount())) continue;
            Item item=goldenTouch(owner,original);
            item=Native950ArchaeologyRelicEffects.deathNote(owner,item); // BIG8P2 archaeology: Death Note relic

            // This exact legacy rule is read only after cache/bootstrap initialization. GIM's
            // referenced managers have inert constructors; no start/load/service method runs.
            boolean transferable = ItemConstants.isTradeable(item);
            FloorItem floor = World.addGroundItem(item, tile, owner, true, PRIVATE_SECONDS, 2, PUBLIC_SECONDS, false);
            if (floor != null) { floor.setPublicTransferAllowed(transferable); created.add(floor); Native950BossRecords.recordDrop(owner,npc.getId(),original.getId(),original.getAmount()); Native950RuneMetrics.drop(owner,item.getId(),item.getAmount()); }
        }
        return Collections.unmodifiableList(created);
    }
}
