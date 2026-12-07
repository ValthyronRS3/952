package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.ItemDefinitions;
import com.rs.game.World;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import java.nio.file.Paths;

public final class VerifyDeathProbe {
    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]));
        World.getRegion(new WorldTile(3103, 3490, 0).getRegionId(), true);
        System.out.println("3103,3490 floorFree=" + World.isFloorFree(0, 3103, 3490) + " 3104,3490 floorFree=" + World.isFloorFree(0, 3104, 3490)
            + " wild3104=" + Native950Wilderness.contains(new WorldTile(3104,3490,0)));
        for (int id : new int[]{4151, 1187, 385, 20429, 15332, 563, 2577, 4585, 4586, 5509, 4037, 1265, 590, 995, 4976, 11694, 4728}) {
            ItemDefinitions d = Native950CacheItems.definition(id);
            Item it = new Item(id, 1);
            System.out.println(id + " '" + d.getName() + "' cache=" + d.getValue() + " guide=" + Native950DeathRules.guidePrice(id)
                + " unitValue=" + Native950DeathRules.unitValue(it) + " rule=" + Native950DeathRules.rule(it)
                + " tradeableNew=" + Native950DeathRules.tradeable(Native950DeathRules.valueId(it))
                + " legacyTradeable=" + com.rs.game.player.content.ItemConstants.isTradeable(it)
                + " drink=" + Native950DeathRules.drinkable(id) + " unnotedFlag=" + d.unnoted
                + " sha=" + Native950KeptOnDeath.sha256(Cache.STORE.getIndexes()[19].getFile(id >>> 8, id & 255)));
        }
        System.out.println("inSafeStrip 3100,3523=" + Native950Wilderness.inSafeStrip(new WorldTile(3100,3523,0)) + " 3100,3524=" + Native950Wilderness.inSafeStrip(new WorldTile(3100,3524,0))
            + " 3100,3525=" + Native950Wilderness.inSafeStrip(new WorldTile(3100,3525,0)) + " 3100,3526=" + Native950Wilderness.inSafeStrip(new WorldTile(3100,3526,0))
            + " contains3100,3523=" + Native950Wilderness.contains(new WorldTile(3100,3523,0)) + " 3100,3525=" + Native950Wilderness.contains(new WorldTile(3100,3525,0)));
        System.exit(0);
    }
}
