package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.player.Skills;
import com.rs.game.player.actions.firemaking.defs.Log;
import com.rs.network.protocol.modern950.Native950Protocol.ServerPacket;
import java.nio.file.Paths;
import java.util.concurrent.TimeUnit;

/** Cache-pinned spirit buff stacks published through actual native varps and the client's buff scripts. */
public final class Native950SpiritBuffBarAcceptance {
    private static int checks;
    private static void check(boolean ok, String why) { checks++; if (!ok) throw new AssertionError(why); }
    public static void main(String[] args) throws Exception {
        System.setProperty(Native950World.SPAWNS_PROPERTY, "false");
        System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY, "false");
        Cache.initFlatReadOnly(Paths.get(args[0]));
        Native950BuffBar.verifyCacheBindings();
        Native950World.getInstance().execute(() -> { run(); return null; }).get(180, TimeUnit.SECONDS);
        System.out.println("PASS spirit buff UI: " + checks + " checks; native varp8422/8423, no-countdown structs49132/49133, live log spending, collection refresh and stop/resume visibility without lost stacks.");
        System.exit(0);
    }
    private static void run() throws Exception {
        try (Native950QuestTestFixture f = new Native950QuestTestFixture("spirit-ui", new WorldTile(3217, 3258, 0))) {
            Native950BuffBar.attach(f.player); Native950BuffBar.bootstrap(f.player); f.drain(); f.frames.clear();
            for (int id : new int[]{49132, 49133}) check(Native950BuffBar.driven(id) && Native950BuffBar.route(id) == Native950BuffBar.ROUTE_NONE, "Wrong spirit row " + id);
            Native950FireSpirit.restoreBoost(f.player, 3); Native950DivinationBoostState.grant(f.player, 2); f.drain();
            check(Native950BuffBar.shown(f.player, 49132) == -1 && Native950BuffBar.shown(f.player, 49133) == -1, "Collection outside bonfire shows stacks");
            check(!toggle(f, 49132, 1) && !toggle(f, 49133, 1), "Hidden stacks toggled on the wire");
            f.level(Skills.FIREMAKING, 99); f.give(1511, 5);
            WorldObject fire = new WorldObject(Log.NORMAL.getFireId(), 10, 0, f.player.getX() + 1, f.player.getY(), 0);
            World.spawnObject(fire);
            try {
                check(Native950Firemaking.burnBonfireLog(f.player, Log.NORMAL, fire) > 0, "Actual bonfire log refused"); f.drain();
                check(Integer.valueOf(2).equals(f.varps.get(8422)) && Integer.valueOf(1).equals(f.varps.get(8423)), "Wrong remaining counts on native varps");
                check(toggle(f, 49132, 1) && toggle(f, 49133, 1), "Both native buff entries not shown after burning");
                check(Native950BuffBar.shown(f.player, 49132) == 0 && Native950BuffBar.shown(f.player, 49133) == 0, "Spirit buffs incorrectly show countdowns");
                f.frames.clear(); Native950DivinationBoostState.grant(f.player, 3); f.drain();
                check(Integer.valueOf(4).equals(f.varps.get(8423)), "New divine stacks did not refresh while burning");
                check(!toggle(f, 49133, 1), "Count refresh unnecessarily reinserted the buff");
                Native950Firemaking.stopBonfire(f.player); f.drain();
                check(toggle(f, 49132, 0) && toggle(f, 49133, 0), "Stopping did not hide both native entries");
                check(Native950FireSpirit.boostedLogs(f.player) == 2 && Native950DivinationBuffs.divineLogs(f.player) == 4, "Hiding consumed stored stacks");
                f.frames.clear(); check(Native950Firemaking.burnBonfireLog(f.player, Log.NORMAL, fire) > 0, "Resumed log refused"); f.drain();
                check(Integer.valueOf(1).equals(f.varps.get(8422)) && Integer.valueOf(3).equals(f.varps.get(8423)), "Resumed counts wrong");
                check(toggle(f, 49132, 1) && toggle(f, 49133, 1), "Resume did not show saved stacks");
                f.frames.clear(); Native950FireSpirit.consumeBoost(f.player); f.drain();
                check(toggle(f, 49132, 0) && Native950BuffBar.shown(f.player, 49133) == 0, "Exhausting normal stacks hid the wrong buff");
                Native950Firemaking.stopBonfire(f.player); f.drain(); f.frames.clear();
                Native950BuffBar.refreshFireSpiritStacks(f.player); f.drain();
                check(f.frames.isEmpty(), "Stable hidden state rewrites packets every refresh");
            } finally { World.removeObject(fire); Native950FireSpirit.forget(f.player); }
        }
    }
    private static boolean toggle(Native950QuestTestFixture f, int struct, int active) {
        for (Native950QuestTestFixture.Frame frame : f.frames) {
            byte[] b = frame.body;
            if (frame.kind != ServerPacket.RUNCLIENTSCRIPT || b.length != 15 || b[0] != 'i' || b[1] != 'i' || b[2] != 0) continue;
            if (Native950QuestTestFixture.be(b, 11) == 10624 && Native950QuestTestFixture.be(b, 7) == struct
                    && Native950QuestTestFixture.be(b, 3) == active) return true;
        }
        return false;
    }
}
