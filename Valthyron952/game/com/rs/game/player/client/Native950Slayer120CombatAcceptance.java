package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.NPCDefinitions;
import com.rs.game.World;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Equipment;
import com.rs.game.player.Skills;
import com.rs.utils.data.parsers.npcs.NPCCombatDefinitionsDataParser;
import com.rs.utils.data.parsers.npcs.NPCStatsDataParser;
import java.nio.file.Paths;
import java.util.concurrent.TimeUnit;

/** Paired-cache validation and a real attack/kill/Slayer-XP regression for newly admitted variants. */
public final class Native950Slayer120CombatAcceptance {
    private static int checks;
    private static void check(boolean value, String message) {
        checks++;
        if (!value) throw new AssertionError(message);
    }
    public static void main(String[] args) {
        try {
            System.setProperty(Native950World.SPAWNS_PROPERTY, "false");
            System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY, "false");
            Cache.initFlatReadOnly(Paths.get(args[0]));
            Native950World world = Native950World.getInstance();
            world.manualTicksForTest(true);
            world.execute(() -> { run(); return null; }).get(300, TimeUnit.SECONDS);
            System.out.println("PASS Native950Slayer120CombatAcceptance: " + checks + " checks");
            System.exit(0);
        } catch (Throwable failure) { failure.printStackTrace(); System.exit(1); }
    }
    private static void run() throws Exception {
        NPCCombatDefinitionsDataParser.init();
        NPCStatsDataParser.init();
        com.rs.utils.data.parsers.npcs.NPCDropsDataParser.init();
        com.rs.utils.data.parsers.npcs.NPCSpawnsDataParser.init();
        Native950NativeCombatRows.verifyCacheBindings();
        int additions = 0;
        for (Native950NativeCombatRows.Row row : Native950NativeCombatRows.rows().values()) {
            if (!row.notes.startsWith("Slayer120 2026-10-03:")) continue;
            additions++;
            Native950NpcCombatCatalog.Resolution resolved = Native950NpcCombatCatalog.inspectRunningCache(row.npcId);
            check(resolved.profile != null, "New variant " + row.npcId + " refused: " + resolved.reason);
            check(resolved.profile.hp * 10 == row.lifePoints, "Life-point conversion " + row.npcId);
            check(resolved.profile.maxHitLifePoints() == row.maxHitLifePoints, "Maximum hit units " + row.npcId);
            check(Native950PlacedCreatureIndex.placementCounts().containsKey(row.npcId), "Variant must be placed " + row.npcId);
        }
        check(additions > 0, "Missing Slayer120 combat additions");
        Native950MeleeCombat combat = Native950World.getInstance().nativeCombat();
        WorldTile tile = new WorldTile(3218, 3258, 0);
        try (Native950QuestTestFixture fixture = new Native950QuestTestFixture("slayer120", tile)) {
            for (int skill : new int[] {Skills.ATTACK, Skills.STRENGTH, Skills.DEFENCE, Skills.HITPOINTS}) fixture.level(skill, 99);
            fixture.level(Skills.SLAYER, 84);
            fixture.player.getEquipment().getItems().set(Equipment.SLOT_WEAPON, new Item(1305));
            fixture.player.setHitpoints(9900);
            combat.attach(fixture.player);
            combat.rollsForTest(new Native950MeleeCombat.Rolls() {
                public boolean accurate(long attack, long defence) { return true; }
                public int damage(int maximum) { return maximum; }
            });
            NPC demon = null;
            try {
                // A placed Wilderness variant previously refused for missing native combat data.
                int id = 29342, size = NPCDefinitions.getNPCDefinitions(id).size;
                WorldTile at = clearBlock(size);
                demon = NPC.createNative950(id, at, size);
                World.addNative950Npc(demon); World.updateEntityRegion(demon); combat.register(demon);
                check(combat.supports(demon), "Abyssal demon native combat");
                fixture.move(at.getX() - 1, at.getY(), 0);
                fixture.player.processMovement(); fixture.player.resetMasks();
                check(Native950Slayer.attackRefusal(fixture.player, demon) != null, "Level 84 cannot attack level-85 Slayer monster");
                fixture.level(Skills.SLAYER, 85);
                fixture.player.getNative950Slayer().set(180, 8466, 2);
                double before = fixture.player.getSkills().getXp(Skills.SLAYER);
                String refused = combat.attack(fixture.player, demon);
                check(refused == null, "Level 85 attack refused: " + refused);
                for (int tick = 0; tick < 400 && !demon.isDead(); tick++) {
                    combat.beforeMovement(); fixture.player.processMovement(); demon.processNative950Movement(); combat.afterMovement();
                    fixture.player.resetMasks(); demon.resetMasks(); fixture.drain(); fixture.player.setHitpoints(9900);
                }
                check(demon.isDead(), "New variant must die through native combat");
                check(fixture.player.getNative950Slayer().remaining() == 1, "Kill credits assigned family exactly once");
                check(Math.abs(fixture.player.getSkills().getXp(Skills.SLAYER) - before - 277.2) < 0.000001,
                        "Abyssal demon pays the Wiki's 277.2 Slayer XP");
            } finally {
                combat.detach(fixture.player); combat.rollsForTest(null);
                if (demon != null && !demon.hasFinished()) World.removeNative950Npc(demon);
            }
        }
    }
    private static WorldTile clearBlock(int size) {
        for (int y = 3240; y < 3260; y++) for (int x = 3200; x < 3240; x++)
            if (World.isFloorFree(0, x, y, size) && World.isFloorFree(0, x - 1, y, 1)) return new WorldTile(x, y, 0);
        throw new AssertionError("No clear combat fixture tile");
    }
}
