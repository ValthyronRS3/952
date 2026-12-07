package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.World;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Equipment;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.utils.data.parsers.npcs.NPCCombatDefinitionsDataParser;
import com.rs.utils.data.parsers.npcs.NPCStatsDataParser;
import io.netty.channel.embedded.EmbeddedChannel;
import java.nio.file.Paths;
import java.util.concurrent.TimeUnit;

/** Isolated paired-cache regression for Slayer weapon eligibility and final-ammunition kill credit. */
public final class Native950SlayerEquipmentAcceptance {
    private static int checks;
    private Native950SlayerEquipmentAcceptance() { }

    public static void main(String[] args) throws Exception {
        try {
            check(args.length == 1, "Usage: Native950SlayerEquipmentAcceptance <950-flat-cache-directory>");
            System.setProperty(Native950World.SPAWNS_PROPERTY, "false");
            System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY, "false");
            Cache.initFlatReadOnly(Paths.get(args[0]));
            Native950World.getInstance().execute(() -> { run(); return null; }).get(120, TimeUnit.SECONDS);
            System.out.println("PASS Native950SlayerEquipmentAcceptance: " + checks
                    + " checks; worn protection, mirrors, leaf weapons, matching ammunition, Slayer Dart, quiver, final-shot credit.");
            System.exit(0);
        } catch (Throwable failure) { failure.printStackTrace(); System.exit(1); }
    }

    private static void run() throws Exception {
        NPCCombatDefinitionsDataParser.init();
        NPCStatsDataParser.init();
        EmbeddedChannel channel = new EmbeddedChannel();
        Player player = Player.createNative950("slayergeartest", new WorldTile(3217, 3258, 0), channel);
        try {
            player.setActive(true);
            for (int skill : new int[] {Skills.ATTACK, Skills.STRENGTH, Skills.RANGE, Skills.MAGIC, Skills.DEFENCE, Skills.SLAYER}) {
                player.getSkills().setXpWithoutRefresh(skill, Skills.getXPForLevel(skill, 99));
                player.getSkills().setLevelWithoutRefresh(skill, 99);
            }
            for (int weapon : new int[] {4158, 13290}) {
                equip(player, Equipment.SLOT_WEAPON, weapon);
                weapon(player, true, "leaf weapon " + weapon);
            }
            equip(player, Equipment.SLOT_WEAPON, 4151);
            equip(player, Equipment.SLOT_ARROWS, 13280);
            player.getInventory().getItems().set(0, new Item(4158, 1));
            weapon(player, false, "whip with carried spear and equipped broad bolts");
            equip(player, Equipment.SLOT_WEAPON, 55504);
            weapon(player, false, "Necromancy with broad bolts");
            player.getInventory().getItems().set(0, null);

            equip(player, Equipment.SLOT_WEAPON, 9185); // Rune crossbow
            for (int ammo : new int[] {13280, 24336, 28465}) {
                equip(player, Equipment.SLOT_ARROWS, ammo);
                weapon(player, true, "crossbow / Slayer bolts " + ammo);
            }
            equip(player, Equipment.SLOT_ARROWS, 4160);
            weapon(player, false, "crossbow / broad arrows");
            equip(player, Equipment.SLOT_WEAPON, 861); // Magic shortbow
            weapon(player, true, "shortbow / broad arrows");
            equip(player, Equipment.SLOT_ARROWS, 13280);
            weapon(player, false, "shortbow / broad bolts");
            equip(player, Equipment.SLOT_WEAPON, 9185);
            equip(player, Equipment.SLOT_ARROWS, -1);
            player.getInventory().getItems().set(0, new Item(13280, 50));
            weapon(player, false, "crossbow / backpack bolts");
            player.getInventory().getItems().set(0, null);

            // A compatible fallback stack is accepted without switching the selected quiver slot.
            Item quiver = Native950PernixQuiver.copyWith(new Item(Native950PernixQuiver.USED, 1),
                    new Native950PernixQuiver.Data(4160, 10, 28465, 10, 0));
            player.getEquipment().getItems().set(Equipment.SLOT_ARROWS, quiver);
            weapon(player, true, "Pernix quiver compatible bolts");
            check(Native950PernixQuiver.data(player.getEquipment().getItem(Equipment.SLOT_ARROWS)).selected == 0,
                    "read-only eligibility changed the selected quiver slot");

            equip(player, Equipment.SLOT_ARROWS, -1);
            for (int staff : new int[] {4170, 15486, 34155}) {
                equip(player, Equipment.SLOT_WEAPON, staff);
                check(Native950Magic.setAutocast(player, Native950MagicSpecials.SLAYER_DART), "Slayer Dart selection");
                weapon(player, true, "Slayer Dart staff " + staff);
                Native950Magic.setAutocast(player, -1);
                weapon(player, false, "elemental spell with Slayer Dart staff " + staff);
            }
            equip(player, Equipment.SLOT_WEAPON, 30825);
            equip(player, Equipment.SLOT_SHIELD, 30828);
            Native950Magic.setAutocast(player, Native950MagicSpecials.SLAYER_DART);
            weapon(player, true, "abyssal wand and orb with Slayer Dart");
            equip(player, Equipment.SLOT_SHIELD, -1);
            weapon(player, false, "abyssal wand without orb");

            equip(player, Equipment.SLOT_HAT, 15492);
            check(Native950Slayer.equipmentRefusal(player, 1612) == null, "full helmet protects against banshees");
            check(Native950Slayer.equipmentRefusal(player, 1604) == null, "full helmet protects against spectres");
            check(Native950Slayer.equipmentRefusal(player, 4355) != null, "Slayer helmet incorrectly replaces witchwood icon");
            equip(player, Equipment.SLOT_HAT, -1);
            Native950Toolbelt.restore(player, new int[] {10952, 32644});
            check(Native950Slayer.equipmentRefusal(player, 5751) == null, "belted Slayer bell");
            check(Native950Slayer.equipmentRefusal(player, 6296) == null, "belted crystal chime");

            finalShot(player);
        } finally { channel.finishAndReleaseAll(); }
    }

    private static void finalShot(Player player) {
        Native950NpcCombatProfile profile = Native950NpcCombatCatalog.fromRunningCache(1623);
        check(profile != null, "Turoth native profile");
        NPC npc = NPC.createNative950(1623, new WorldTile(3219, 3258, 0), profile.size);
        npc.setNative950CombatProfile(profile);
        World.addNative950Npc(npc);
        try {
            equip(player, Equipment.SLOT_WEAPON, 9185);
            equip(player, Equipment.SLOT_ARROWS, 13280);
            player.getNative950Slayer().set(36, 8464, 10);
            check(Native950Slayer.attackRefusal(player, npc) == null, "last bolt launch allowed");
            // Model the ordinary firing transaction consuming its final bolt before the admitted hit kills.
            equip(player, Equipment.SLOT_ARROWS, -1);
            check(Native950Slayer.attackRefusal(player, npc) != null, "empty ammo prevents a new launch");
            double before = player.getSkills().getXp(Skills.SLAYER);
            npc.setHitpoints(0);
            npc.setNative950DeathVisible(true);
            Native950Slayer.onDeath(player, npc);
            check(player.getNative950Slayer().remaining() == 9, "final bolt kill lost task credit");
            check(Math.abs(player.getSkills().getXp(Skills.SLAYER) - before - Native950SlayerAssets.baseXp(1623)) < 1e-6,
                    "final bolt kill lost Slayer experience");
        } finally { World.removeNative950Npc(npc); }
    }

    private static void equip(Player p, int slot, int id) { p.getEquipment().getItems().set(slot, id < 0 ? null : new Item(id, 1)); }
    private static void weapon(Player p, boolean allowed, String message) {
        for (int npc : new int[] {1623, 1608})
            check((Native950Slayer.equipmentRefusal(p, npc) == null) == allowed, message + " against " + npc);
    }
    private static void check(boolean condition, String message) {
        if (!condition) throw new IllegalStateException(message);
        checks++;
    }
}
