package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.WorldTile;
import com.rs.game.player.Skills;
import java.nio.file.Paths;
import java.util.Arrays;
import java.util.concurrent.TimeUnit;

/** Saved per-species herd exhaustion and real-world cooldown, with actual encounter departure/failure behavior. */
public final class Native950HunterBigGameStateAcceptance {
    private static int checks;
    private static final long[] now = {1800000000000L};
    private static void check(boolean yes, String why) { checks++; if (!yes) throw new AssertionError(why); }
    public static void main(String[] args) throws Exception {
        System.setProperty(Native950World.SPAWNS_PROPERTY, "false"); System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY, "false");
        Cache.initFlatReadOnly(Paths.get(args[0]));
        Native950World.getInstance().execute(() -> { run(); return null; }).get(180, TimeUnit.SECONDS);
        System.out.println("PASS Big Game Hunter persistence: " + checks + " checks; active logout, detected failure, independent species, poison order, real-time hiding expiry, full save/relog, malformed/future preservation.");
        System.exit(0);
    }
    private static void run() throws Exception {
        Native950HunterBigGame.clock = () -> now[0];
        Native950HunterBigGame.rolls = n -> n == 160 ? 159 : 0;
        Native950QuestTestFixture f = new Native950QuestTestFixture("bgh-save-a", new WorldTile(5333, 2315, 0));
        Native950HunterBigGame.Dino dino = Native950HunterBigGame.dinos().get("Arcane apoterrasaur");
        Native950HunterBigGame.Dino other = Native950HunterBigGame.dinos().get("Scimitops");
        try {
            f.level(Skills.HUNTER, 99); f.level(Skills.SLAYER, 99); f.give(dino.bait, 2);
            check(Native950HunterBigGame.start(f.player, dino), "Actual encounter failed to start");
            Native950HunterBigGame.Session session = Native950HunterBigGame.session(f.player, dino);
            int[] poison = session.damage.clone();
            check(session.huntsLeft == 5 && session.hidingUntil == 0, "Fresh herd did not roll five hunts");
            f.give(Native950HunterBigGame.JUNGLE_LOGS, 2);
            Native950HunterBigGame.onLogout(f.player);
            check(Native950HunterBigGame.encounter(f.player) == null && f.amount(Native950HunterBigGame.JUNGLE_LOGS) == 0, "Logout did not clean encounter materials/private actors");
            f = f.relog("bgh-save-b"); session = Native950HunterBigGame.session(f.player, dino);
            check(session.huntsLeft == 4 && Arrays.equals(poison, session.damage), "Relog refreshed herd hunts or poison order");
            check(Native950HunterBigGame.session(f.player, other).huntsLeft == 5, "Independent species inherited other herd count");
            check(Native950HunterBigGame.start(f.player, dino), "Restart after login failed");
            Native950HunterBigGame.flee(Native950HunterBigGame.encounter(f.player)); Native950HunterBigGame.onLogout(f.player);
            f = f.relog("bgh-save-c");
            check(Native950HunterBigGame.session(f.player, dino).huntsLeft == 4, "Detected failure/departure spent a hunt");
            for (int left = 3; left >= 0; left--) {
                check(Native950HunterBigGame.start(f.player, dino), "Remaining hunt refused " + left);
                Native950HunterBigGame.onLogout(f.player);
                check(Native950HunterBigGame.session(f.player, dino).huntsLeft == left, "Departure did not spend exactly one hunt " + left);
            }
            long expiry = now[0] + Native950HunterBigGame.COOLDOWN_MS;
            check(Native950HunterBigGame.session(f.player, dino).hidingUntil == expiry && !Native950HunterBigGame.start(f.player, dino), "Exhausted herd did not enter exact one-hour hiding");
            now[0] += 1800000; Native950HunterBigGame.onLogout(f.player); f = f.relog("bgh-save-d");
            session = Native950HunterBigGame.session(f.player, dino);
            check(session.huntsLeft == 0 && session.hidingUntil == expiry && !Native950HunterBigGame.start(f.player, dino), "Offline half-hour reset/paused cooldown");
            check(Native950HunterBigGame.session(f.player, other).huntsLeft == 5, "Hiding blocked independent species");
            now[0] = expiry - 1;
            check(!Native950HunterBigGame.start(f.player, dino), "Cooldown ended before its deadline");
            Native950HunterBigGame.onLogout(f.player); now[0] = expiry; f = f.relog("bgh-save-e");
            Native950HunterBigGame.rolls = n -> n == 160 ? 159 : n - 1;
            session = Native950HunterBigGame.session(f.player, dino);
            check(session.huntsLeft == 6 && session.hidingUntil == 0 && !Arrays.equals(poison, session.damage), "Expired offline cooldown did not renew herd/poison exactly on deadline");
            check(Native950HunterBigGame.start(f.player, dino), "Renewed herd cannot be hunted");
            Native950HunterBigGame.onLogout(f.player);
            byte[] good = Native950FeatureState.stored(f.player).get(193);
            check(Native950HunterBigGameState.decode(good).valid, "Fresh serialized state invalid");
            byte[] malformed = good.clone(); malformed[4] = 7;
            check(!Native950HunterBigGameState.decode(malformed).valid, "Out-of-range hunt count accepted");
            Native950FeatureState.put(f.player, 193, new byte[]{9, 1, 2});
            check(!Native950HunterBigGame.start(f.player, dino) && Arrays.equals(new byte[]{9, 1, 2}, Native950FeatureState.stored(f.player).get(193)), "Unknown herd payload was reset for a free hunt");
            f = f.relog("bgh-save-f");
            check(Arrays.equals(new byte[]{9, 1, 2}, Native950FeatureState.stored(f.player).get(193)) && !Native950HunterBigGame.start(f.player, dino), "Full save dropped future herd data");
        } finally { Native950HunterBigGame.onLogout(f.player); f.close(); Native950HunterBigGame.clock = System::currentTimeMillis; Native950HunterBigGame.rolls = n -> java.util.concurrent.ThreadLocalRandom.current().nextInt(n); }
    }
}
