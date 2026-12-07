package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.ItemDefinitions;
import com.rs.game.World;
import com.rs.game.WorldTile;
import java.nio.file.Paths;

/**
 * Stream r6-deathrules: prints resources/native950/deathrules-950.properties (raw item definition SHA-256
 * from index 19, file id&gt;&gt;&gt;8 / id&amp;255, the same reader Native950CacheItems uses) and checks the
 * Edgeville respawn tile on the 950 map. Read-only. Usage: DeathRulesPins &lt;950-flat-cache&gt;
 */
public final class DeathRulesPins {
    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]));
        System.out.println("# Round 6 follow-up stream deathrules: cache pins (tools/deathrules/DeathRulesPins.java).");
        System.out.println("# sample.never / sample.dropped: one item per wiki kept_on_death class this stream now acts on,");
        System.out.println("# name-checked and SHA-256 pinned (raw definition bytes, index 19). Verified by Native950DeathRules.");
        System.out.println("revision=950");
        int[][] samples = {{5509, 0}, {4037, 1}};
        for (int[] s : samples) {
            ItemDefinitions d = ItemDefinitions.getItemDefinitions(s[0]);
            byte[] raw = Cache.STORE.getIndexes()[19].getFile(s[0] >>> 8, s[0] & 255);
            System.out.println((s[1] == 0 ? "sample.never=" : "sample.dropped=") + s[0] + "," + d.getName());
            System.out.println("item." + s[0] + "=" + Native950KeptOnDeath.sha256(raw));
            System.out.println("#   rule on the live cache: " + Native950KeptOnDeath.rule(s[0]));
        }
        // verify-fix: the fury shark's skulled-death drop (wiki "Fury shark": "dropped as regular shark instead").
        System.out.println("drop.furyshark=" + Native950DeathRules.SHARK + "," + ItemDefinitions.getItemDefinitions(Native950DeathRules.SHARK).getName());
        System.out.println("item." + Native950DeathRules.SHARK + "=" + Native950KeptOnDeath.sha256(
                Cache.STORE.getIndexes()[19].getFile(Native950DeathRules.SHARK >>> 8, Native950DeathRules.SHARK & 255)));
        WorldTile tile = Native950DeathRules.EDGEVILLE;
        World.getRegion(tile.getRegionId(), true);
        System.out.println("# Edgeville " + tile.getX() + "," + tile.getY() + " floorFree=" + World.isFloorFree(tile.getPlane(), tile.getX(), tile.getY())
                + " clearFootprint=" + Native950MeleeReach.clearFootprint(tile, 1) + " wilderness=" + Native950Wilderness.contains(tile)
                + " mask=" + World.getMask(tile.getPlane(), tile.getX(), tile.getY()));
        // Map rows north (top) to south, columns west to east, over the wiki's r=2.5 respawn square and a margin.
        for (int dy = 4; dy >= -4; dy--) {
            StringBuilder row = new StringBuilder("#   y=" + (tile.getY() + dy) + " ");
            for (int dx = -4; dx <= 4; dx++) {
                int x = tile.getX() + dx, y = tile.getY() + dy;
                row.append(dx == 0 && dy == 0 ? (World.isFloorFree(0, x, y) ? 'C' : 'X') : World.isFloorFree(0, x, y) ? '.' : '#');
            }
            System.out.println(row);
        }
        for (int dy = -2; dy <= 2; dy++) for (int dx = -2; dx <= 2; dx++) {
            WorldTile t = new WorldTile(tile.getX() + dx, tile.getY() + dy, 0);
            for (int slot = 0; slot < 4; slot++) {
                com.rs.game.WorldObject o = World.getObjectWithSlot(t, slot);
                if (o != null) System.out.println("#   object " + o.getId() + " '" + o.getDefinitions().name + "' at " + o.getX() + "," + o.getY() + " slot " + slot);
            }
            if (World.isFloorFree(0, t.getX(), t.getY()) && Native950MeleeReach.clearFootprint(t, 1))
                System.out.println("#   clear " + t.getX() + "," + t.getY());
        }
    }
}
