package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.npc.NPC;
import com.rs.game.player.Skills;
import java.nio.file.Paths;
import java.util.Arrays;
import java.util.concurrent.TimeUnit;

/** Real divine spirit collection, character codec/relogin and Player.reset(true) persistence regression. */
public final class Native950DivinationBoostStateAcceptance {
    private static int checks;
    private static void check(boolean ok, String why) { checks++; if (!ok) throw new AssertionError(why); }
    public static void main(String[] args) throws Exception {
        System.setProperty(Native950World.SPAWNS_PROPERTY, "false");
        System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY, "false");
        Cache.initFlatReadOnly(Paths.get(args[0]));
        Native950World.getInstance().execute(() -> { run(); return null; }).get(180, TimeUnit.SECONDS);
        System.out.println("PASS divine fire spirit state: " + checks + " checks; earned subsequent-log stacks survive teleport, full save/relogin and death; malformed/future fields preserved with no effects.");
        System.exit(0);
    }
    private static void run() throws Exception {
        Native950QuestTestFixture f = new Native950QuestTestFixture("div-stack-1", new WorldTile(3217, 3258, 0));
        java.util.function.DoubleSupplier old = Native950DivinationBuffs.random;
        try {
            f.level(Skills.DIVINATION, 99);
            check(Native950DivinationBuffs.divineLogs(f.player) == 0, "Legacy empty save has stacks");
            Native950DivinationBuffs.random = () -> 0.5;
            NPC spirit = Native950DivinationBuffs.spawnSpirit(f.player, new WorldObject(70755, 10, 0, f.player.getX() + 1, f.player.getY(), 0));
            check(spirit != null && spirit.getId() == 23912, "Actual divine fire spirit did not spawn");
            check(Native950DivinationBuffs.collectSpirit(f.player, spirit), "Divine spirit not collected");
            check(Native950DivinationBuffs.divineLogs(f.player) == 2 && spirit.hasFinished(), "Collection did not award two deterministic stacks");
            f.move(3220, 3260, 0);
            check(Native950DivinationBuffs.divineLogs(f.player) == 2, "Teleport lost stacks");
            f = f.relog("div-stack-2");
            check(Native950DivinationBuffs.divineLogs(f.player) == 2, "Full character codec/relogin lost stacks");
            Native950Containers containers = Native950Skilling.containers(f.player);
            f.player.reset(true, true);
            Native950Skilling.attach(f.player, containers); // Restore this fixture's transient container owner after the real reset.
            check(Native950DivinationBuffs.divineLogs(f.player) == 2, "Death reset lost stacks");
            double before = f.player.getSkills().getXp(Skills.DIVINATION);
            check(Native950DivinationBuffs.burned(f.player, 40) == 20, "Wrong Divination share");
            check(Math.abs(f.player.getSkills().getXp(Skills.DIVINATION) - before - 20) < 0.0001, "Wrong XP after restored stack");
            check(Native950DivinationBuffs.divineLogs(f.player) == 1, "One log did not consume exactly one stack");
            check(Native950DivinationBuffs.burned(f.player, 0) == 0 && Native950DivinationBuffs.burned(f.player, Double.NaN) == 0
                    && Native950DivinationBuffs.divineLogs(f.player) == 1, "Non-log consumed a stack");
            f = f.relog("div-stack-3");
            check(Native950DivinationBuffs.divineLogs(f.player) == 1, "Partly spent state did not persist");
            check(Native950DivinationBuffs.burned(f.player, 40) == 20 && Native950DivinationBuffs.divineLogs(f.player) == 0, "Last stack did not spend");
            check(Native950FeatureState.stored(f.player).get(Native950DivinationBoostState.TAG) == null, "Exhausted field not removed");
            check(Native950DivinationBuffs.burned(f.player, 40) == 0, "Exhausted stacks paid again");
            byte[] future = {2, 1, 2, 3, 4, 5};
            Native950FeatureState.put(f.player, Native950DivinationBoostState.TAG, future);
            Native950FeatureState.put(f.player, 65500, new byte[]{7, 9});
            check(!Native950DivinationBoostState.grant(f.player, 3) && !Native950DivinationBoostState.consume(f.player), "Future format granted effects");
            f = f.relog("div-stack-4");
            f.player.reset(true, true);
            check(Arrays.equals(future, Native950FeatureState.stored(f.player).get(Native950DivinationBoostState.TAG)), "Future payload overwritten");
            check(Arrays.equals(new byte[]{7, 9}, Native950FeatureState.stored(f.player).get(65500)), "Unrelated future tag lost");
            check(Native950DivinationBuffs.divineLogs(f.player) == 0, "Future state granted stacks");
            for (byte[] bad : new byte[][]{new byte[0], {1}, {1, -1, -1, -1, -1}, {1, 0, 0, 0, 1, 0}})
                check(!Native950DivinationBoostState.validSaved(bad), "Malformed data accepted");
            check(Native950DivinationBoostState.validSaved(Native950DivinationBoostState.encode(Integer.MAX_VALUE)), "Valid maximum count rejected");
            Native950FeatureState.put(f.player, Native950DivinationBoostState.TAG, Native950DivinationBoostState.encode(Integer.MAX_VALUE));
            check(Native950DivinationBoostState.grant(f.player, 3) && Native950DivinationBuffs.divineLogs(f.player) == Integer.MAX_VALUE, "Stack counter overflowed");
        } finally { Native950DivinationBuffs.random = old; f.close(); }
    }
}
