package com.rs.game.player.client;

import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.player.Equipment;
import com.rs.game.player.Player;
import io.netty.channel.embedded.EmbeddedChannel;
import org.junit.Test;

import static org.junit.Assert.*;

/** Regression cases for backpack bypasses and false Slayer protection substitutions. */
public final class Native950SlayerEquipmentTest {
    @Test public void protectionMustBeWornInTheCorrectSlot() {
        int[][] cases = {
                {1612, 4166, Equipment.SLOT_HAT}, {1604, 4168, Equipment.SLOT_HAT},
                {1616, 4156, Equipment.SLOT_SHIELD}, {1620, 4156, Equipment.SLOT_SHIELD},
                {1624, 4164, Equipment.SLOT_HAT}, {7823, 4551, Equipment.SLOT_HAT},
                {2850, 6720, Equipment.SLOT_HANDS}, {3153, 7053, Equipment.SLOT_SHIELD},
                {3201, 7159, Equipment.SLOT_FEET}, {4355, 8923, Equipment.SLOT_AMULET},
                {14849, 23035, Equipment.SLOT_HANDS}
        };
        EmbeddedChannel channel = new EmbeddedChannel();
        try {
            Player player = Player.createNative950("slayergear", new WorldTile(3217, 3258, 0), channel);
            for (int[] c : cases) {
                assertNotNull("catalog NPC " + c[0], Native950SlayerAssets.monster(c[0]));
                player.getInventory().getItems().set(0, new Item(c[1], 1));
                assertNotNull("backpack item must not protect " + c[0], Native950Slayer.equipmentRefusal(player, c[0]));
                player.getEquipment().getItems().set(Equipment.SLOT_POCKET, new Item(c[1], 1));
                assertNotNull("wrong slot must not protect " + c[0], Native950Slayer.equipmentRefusal(player, c[0]));
                player.getEquipment().getItems().set(Equipment.SLOT_POCKET, null);
                player.getEquipment().getItems().set(c[2], new Item(c[1], 1));
                assertNull("worn item must protect " + c[0], Native950Slayer.equipmentRefusal(player, c[0]));
                player.getEquipment().getItems().set(c[2], null);
                player.getInventory().getItems().set(0, null);
            }
        } finally { channel.finishAndReleaseAll(); }
    }

    @Test public void maskedEarmuffsOnlyProvideEarmuffsAndFaceMaskProtection() {
        EmbeddedChannel channel = new EmbeddedChannel();
        try {
            Player player = Player.createNative950("slayermask", new WorldTile(3217, 3258, 0), channel);
            player.getEquipment().getItems().set(Equipment.SLOT_HAT, new Item(13277, 1));
            assertNull(Native950Slayer.equipmentRefusal(player, 1612));
            assertNull(Native950Slayer.equipmentRefusal(player, 1624));
            assertNotNull(Native950Slayer.equipmentRefusal(player, 1604));
            assertNotNull(Native950Slayer.equipmentRefusal(player, 7823));
            assertNotNull(Native950Slayer.equipmentRefusal(player, 4355));
        } finally { channel.finishAndReleaseAll(); }
    }

    @Test public void mirrorMasksAndHelmsProtectBothRelevantFamiliesOnlyWhenWorn() {
        EmbeddedChannel channel = new EmbeddedChannel();
        try {
            Player player = Player.createNative950("slayermirror", new WorldTile(3217, 3258, 0), channel);
            for (int item : new int[] {27618, 27619, 27620, 27621}) {
                player.getInventory().getItems().set(0, new Item(item, 1));
                assertNotNull(Native950Slayer.equipmentRefusal(player, 1616));
                player.getEquipment().getItems().set(Equipment.SLOT_HAT, new Item(item, 1));
                assertNull(Native950Slayer.equipmentRefusal(player, 1616));
                assertNull(Native950Slayer.equipmentRefusal(player, 1620));
                assertNotNull(Native950Slayer.equipmentRefusal(player, 4355));
                player.getEquipment().getItems().set(Equipment.SLOT_HAT, null);
            }
            player.getEquipment().getItems().set(Equipment.SLOT_HAT, new Item(27622, 1));
            assertNotNull("a Kurask mask is not a mirror", Native950Slayer.equipmentRefusal(player, 1616));
        } finally { channel.finishAndReleaseAll(); }
    }

    @Test public void finishingItemsStayUsableFromTheBackpack() {
        EmbeddedChannel channel = new EmbeddedChannel();
        try {
            Player player = Player.createNative950("slayerfinish", new WorldTile(3217, 3258, 0), channel);
            player.getInventory().getItems().set(0, new Item(4161, 1));
            assertNull(Native950Slayer.finishingRefusal(player, 1631));
            player.getInventory().getItems().set(0, new Item(6696, 1));
            assertNull(Native950Slayer.finishingRefusal(player, 2804));
            player.getInventory().getItems().set(0, new Item(7421, 1));
            assertNull(Native950Slayer.finishingRefusal(player, 3346));
        } finally { channel.finishAndReleaseAll(); }
    }
}
