package com.rs.game.player.client;

import com.rs.cache.Cache;
import java.nio.file.Paths;

/** Imp Catcher: which of the bowl conversions does the 950 engine already route? (read-only) */
public final class ImpCatcherHotWaterProbe {
    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]));
        for (int raw : new int[]{1921, 1923, 1929, 227})
            System.out.println("cookingTable.forRaw(" + raw + ") = " + Native950CookingTable.forRaw(raw).size() + " rows"
                + (Native950CookingTable.forRaw(raw).isEmpty() ? "" : " product=" + Native950CookingTable.forRaw(raw).get(0).product + " station=" + Native950CookingTable.forRaw(raw).get(0).station));
        System.out.println("water sources=" + Native950HerbloreWater.sources().size());
        for (Native950HerbloreWater.Source s : Native950HerbloreWater.sources()) if (Math.abs(s.x - 3208) < 60 && Math.abs(s.y - 3214) < 60) System.out.println("  source " + s.id + " " + s.name + " " + s.x + "," + s.y);
    }
}
