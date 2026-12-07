package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.World;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import java.nio.file.Paths;
import java.util.concurrent.TimeUnit;

/**
 * For every registered quest: the kit's prerequisite row ({@link Native950QuestAcceptanceKit#finishedRow}) reads
 * complete AND owes nothing - the kit's own owed rule is false and the quest's real claim path pays nothing - while
 * the naive {first variable's completed value, flags 0} row is shown for contrast (status, owed, what a claim pays).
 * Claims: Vampyre Slayer, Goblin Diplomacy, The Restless Ghost and Ernest the Chicken through their claimRewards
 * (NPC null = the owner's own "claim now" path), Sheep Shearer through claimBonus beside a placed Fred.
 * Exit 1 when a kit row reads incomplete, is owed, or pays.
 */
public final class KitPrereqProbe {
    public static void main(String[] args) throws Exception {
        System.setProperty(Native950World.SPAWNS_PROPERTY, "false");
        Cache.initFlatReadOnly(Paths.get(args[0]));
        int bad = Native950World.getInstance().execute(() -> {
            int failures = 0;
            try (Native950QuestTestFixture f = new Native950QuestTestFixture("prereqprobe", new WorldTile(3222, 3218, 0))) {
                for (int key : Native950QuestRegistry.implementedKeys()) {
                    Native950QuestCatalog.Quest q = Native950QuestCatalog.get(key);
                    int done = Native950QuestAcceptanceKit.completedValue(q);
                    int[] row = Native950QuestAcceptanceKit.finishedRow(key);
                    String naive = describe(f, key, done, 0);
                    String kit = row == null ? "no row (the kit tries the module's devComplete, else fails loudly)" : describe(f, key, row[0], row[1]);
                    boolean ok = row == null || kit.startsWith("status=2 owed=false paid=nothing");
                    if (!ok) failures++;
                    System.out.println((ok ? "OK   " : "BAD  ") + "key " + key + " " + q.name + ": kit row " + (row == null ? "-" : row[0] + "/" + row[1]) + " -> " + kit
                            + " | {completed " + done + ", 0} -> " + naive);
                    Native950QuestProgress.set(f.player, key, 0, 0);
                }
            }
            return failures;
        }).get(180, TimeUnit.SECONDS);
        System.out.println(bad == 0 ? "PASS kit prerequisite rows: every registered quest's kit row reads complete and owes nothing" : "FAIL kit prerequisite rows: " + bad + " bad row(s)");
        System.exit(bad == 0 ? 0 : 1);
    }

    /** Writes the row, reports status and the kit's owed rule, then runs the quest's own claim with an empty backpack and reports what it paid. */
    private static String describe(Native950QuestTestFixture f, int key, int stage, int flags) {
        Player p = f.player;
        Native950QuestProgress.set(p, key, stage, flags); f.clearInventory(); f.run(2);
        int status = Native950QuestRegistry.status(p, key);
        boolean owed = Native950QuestAcceptanceKit.rewardsOwed(p, key);
        long pouch = p.getMoneyPouchValue();
        boolean claimed = claim(f, key); f.run(1);
        StringBuilder paid = new StringBuilder();
        for (Item i : p.getInventory().items.getItems()) if (i != null) paid.append(paid.length() == 0 ? "" : ", ").append(i.getAmount()).append(" x ").append(i.getId());
        if (p.getMoneyPouchValue() != pouch) paid.append(paid.length() == 0 ? "" : ", ").append("pouch +").append(p.getMoneyPouchValue() - pouch);
        String out = "status=" + status + " owed=" + owed + " paid=" + (paid.length() == 0 ? "nothing" : paid) + (claimed ? " (claim accepted)" : "");
        f.clearInventory(); return out;
    }

    private static boolean claim(Native950QuestTestFixture f, int key) {
        Player p = f.player;
        if (key == Native950VampyreSlayer.QUEST_KEY) return Native950VampyreSlayer.claimRewards(p, null);
        if (key == Native950GoblinDiplomacy.QUEST_KEY) return Native950GoblinDiplomacy.claimRewards(p, null);
        if (key == Native950RestlessGhost.QUEST_KEY) return Native950RestlessGhost.claimRewards(p, null);
        if (key == Native950ErnestTheChicken.QUEST_KEY) return Native950ErnestTheChicken.claimRewards(p, null);
        if (key == Native950SheepShearer.QUEST_KEY) {      // Fred on his authored farmhouse tile (Native950SheepShearer.isAuthoredRow), the player beside him
            WorldTile home = new WorldTile(3206, 3290, 0); World.getRegion(home.getRegionId(), true);
            NPC fred = NPC.createNative950(Native950SheepShearer.FRED, home, 1); World.addNative950Npc(fred); World.updateEntityRegion(fred);
            try { f.approachNpc(fred); return Native950SheepShearer.claimBonus(p, fred); }
            finally { World.removeNative950Npc(fred); f.move(3222, 3218, 0); }
        }
        return false;
    }
}
