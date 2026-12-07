package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Skills;
import com.rs.game.player.client.Native950HunterCreatures.Row;
import com.rs.game.player.client.Native950HunterCreatures.Trap;
import com.rs.game.player.client.Native950HunterCreatures.TrapDef;
import java.nio.file.Paths;
import java.util.concurrent.TimeUnit;

/** Wiki-backed Catalyst and invisible Hunter level regression on actual 950 items and trap objects. */
public final class Native950HunterSupportAcceptance {
    private static int checks;
    private static void check(boolean ok, String why) { checks++; if (!ok) throw new AssertionError(why); }
    public static void main(String[] args) throws Exception {
        System.setProperty(Native950World.SPAWNS_PROPERTY, "false");
        System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY, "false");
        Cache.initFlatReadOnly(Paths.get(args[0]));
        Native950World.getInstance().execute(() -> {
            try (Native950HunterTrapsAcceptance.Fixture f = new Native950HunterTrapsAcceptance.Fixture()) { run(f); }
            return null;
        }).get(180, TimeUnit.SECONDS);
        System.out.println("PASS Hunter support: " + checks + " checks; named Catalyst fragments, five trap families, owned volcanic inheritance, no reward on failures and invisible Ring of Whispers levels.");
        System.exit(0);
    }
    private static void run(Native950HunterTrapsAcceptance.Fixture f) {
        check(Native950HunterBoosts.drifted().isEmpty(), "Hunter support cache names changed");
        f.level(Skills.HUNTER, 29); f.wear(39431);
        check(Native950HunterBoosts.effectiveLevel(f.player) == 32, "Ring of Whispers did not add three invisible levels");
        check(f.player.getSkills().getLevel(Skills.HUNTER) == 29, "Invisible ring changed displayed level");
        check(Native950HunterCreatures.maximumTraps(Trap.BOX, f.player.getSkills().getLevel(Skills.HUNTER)) == 2, "Invisible ring unlocked a third trap");
        long threshold = Native950HunterChance.threshold(56, 368, 32, 0);
        check(Native950HunterChance.roll(f.player, 56, 368, n -> (int)threshold - 1), "Ring missing from stat_random threshold");
        check(!Native950HunterChance.roll(f.player, 56, 368, n -> (int)threshold), "Stat_random threshold boundary incorrect");
        f.wear();
        check(Native950HunterBoosts.effectiveLevel(f.player) == 29, "Unworn ring still boosts");
        f.level(Skills.HUNTER, 99); f.level(Skills.SUMMONING, 99);
        f.give(39434, 1);
        check(!Native950HunterBoosts.catalystResets(f.player, Trap.BOX), "Carried fragment worked without volcanic outfit");
        f.wear(41023, 41024, 41025, 41026, 41027);
        check(Native950HunterBoosts.catalystResets(f.player, Trap.BOX), "Owned fragment did not inherit through volcanic");
        f.clear();
        check(!Native950HunterBoosts.catalystResets(f.player, Trap.BOX), "Volcanic invented an unowned fragment");
        f.wear(39434);
        for (Trap trap : new Trap[]{Trap.DEADFALL, Trap.NET, Trap.RABBIT_SNARE, Trap.FALCONRY})
            check(!Native950HunterBoosts.catalystResets(f.player, trap), "Catalyst supported undocumented family " + trap);
        for (int fragment : new int[]{39434, 39437}) {
            f.wear(fragment);
            for (Trap trap : new Trap[]{Trap.SNARE, Trap.BOX, Trap.MAGIC_BOX, Trap.TORTLE, Trap.MARASAMAW}) {
                f.clear(); f.despawnAll();
                TrapDef def = Native950HunterCreatures.forTrap(trap).get(0);
                f.give(def.trapItem, 1);
                WorldTile tile = f.layAt(f.freeTile(), def.trapItem);
                Native950HunterTraps.Laid laid = Native950HunterTraps.at(tile);
                check(laid != null && laid.armed(), "Real trap was not armed: " + trap);
                Row row = Native950HunterCreatures.catchableBy(trap).get(0);
                NPC npc = f.spawn(row.npcIds[0], tile.transform(1, 0, 0));
                int free = f.player.getInventory().getFreeSlots();
                double xp = f.player.getSkills().getXp(Skills.HUNTER);
                laid.remaining = 17;
                Native950HunterTraps.spring(laid, npc, row, bound -> bound - 1);
                check(laid.armed() && laid.caught == null && laid.remaining == Native950HunterTraps.LIFETIME_TICKS,
                        "Failed trap not reset by fragment " + fragment + ": " + trap);
                check(World.containsObjectWithId(tile, def.laid), "Reset lost the trap object");
                check(!npc.hasFinished() && f.player.getInventory().getFreeSlots() == free
                        && f.player.getSkills().getXp(Skills.HUNTER) == xp, "Failed reset paid loot/XP or consumed prey");
                check(!f.player.getInventory().containsItem(def.trapItem, 1), "Reset duplicated trap tool");
                f.despawnAll(); laid.remaining = 1; f.trapTick();
            }
        }
        // The original failure path remains when the fragment is removed after the trap was laid.
        f.clear(); f.wear(); f.give(10008, 1);
        WorldTile tile = f.layAt(f.freeTile(), 10008);
        Native950HunterTraps.Laid laid = Native950HunterTraps.at(tile);
        Row row = Native950HunterCreatures.catchableBy(Trap.BOX).get(0);
        NPC npc = f.spawn(row.npcIds[0], tile.transform(1, 0, 0));
        Native950HunterTraps.spring(laid, npc, row, bound -> bound - 1);
        check(laid.currentId == laid.def.failed && !laid.armed(), "Unequipped fragment still reset the trap");
    }
}
