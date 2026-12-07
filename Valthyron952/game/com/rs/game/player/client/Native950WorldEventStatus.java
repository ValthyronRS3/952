package com.rs.game.player.client;

import com.rs.cache.loaders.GeneralRequirementMap;
import com.rs.game.player.Player;
import java.util.ArrayList;
import java.util.List;

/** Read-only presentation of the running event owners. Never invent a second event schedule in the UI. */
final class Native950WorldEventStatus {
    static final class Status {
        final String name, state, detail;
        Status(String name, String state, String detail) { this.name = name; this.state = state; this.detail = detail; }
        String line() { return name + ": " + state + (detail.isEmpty() ? "" : ". " + detail); }
    }
    static String countdown(long ms) {
        long seconds = ms <= 0 ? 0 : 1 + (ms - 1) / 1000;
        long minutes = seconds / 60, hours = minutes / 60;
        return hours > 0 ? hours + "h " + minutes % 60 + "m" : minutes > 0 ? minutes + "m " + seconds % 60 + "s" : seconds + "s";
    }
    static String ticks(long ticks) { return countdown(Math.max(0, ticks) * 600L); }
    static Status upcoming(String name, long remaining, String detail) {
        return new Status(name, remaining < 0 ? "Scheduling" : "Starts in " + ticks(remaining), detail);
    }
    static List<Status> events(Player p) {
        List<Status> out = new ArrayList<>();
        Native950DndEvilTree trees = Native950DndEvilTree.live();
        if (trees != null) out.add(tree(trees, p));
        Native950DndShootingStar stars = Native950DndShootingStar.live();
        if (stars != null) {
            Native950DndShootingStar.Star s = stars.star;
            out.add(s == null ? upcoming("Shooting Star", stars.nextFall < 0 ? -1 : stars.nextFall - stars.tick(), "Watch for a starfall.")
                    : new Status("Shooting Star", s.released() ? "Sprite: " + ticks(s.spriteUntil - stars.tick()) : "Landed - size " + s.size, s.site.region));
        }
        Native950DndFamiliarisation fam = Native950DndFamiliarisation.live();
        if (fam != null) out.add(fam.active() ? new Status("Familiarisation", "Open: " + ticks(fam.activeUntil - fam.tick), fam.hint())
                : upcoming("Familiarisation", fam.nextActive < 0 ? -1 : fam.nextActive - fam.tick, "Ask Pikkupstix about the active obelisk."));
        Native950DndGoblinRaids goblins = Native950BSysDistractions.activity(Native950DndGoblinRaids.class);
        if (goblins != null) out.add(goblins.active ? new Status("Goblin Raids", "Ends in " + ticks(goblins.fleeAt - goblins.tick), String.valueOf(Native950DndGoblinRaids.SITES[goblins.site][0]))
                : upcoming("Goblin Raids", goblins.nextRaid < 0 ? -1 : goblins.nextRaid - goblins.tick, "Watch for the goblin raid announcement."));
        Native950DndRunesphere sphere = Native950DndRunesphere.live();
        if (sphere != null) out.add(sphere.sphere == null ? upcoming("Runesphere", sphere.nextSpawn < 0 ? -1 : sphere.nextSpawn - sphere.tick, "Inside the Runespan.")
                : new Status("Runesphere", (sphere.energy() ? "Pure energy" : Native950DndRunesphere.NAMES[sphere.layer] + " layer") + ": " + ticks(sphere.spawnedAt + Native950DndRunesphere.LIFETIME - sphere.tick),
                Native950DndRunesphere.FLOORS[sphere.floor] + " floor" + (sphere.energy() ? ". Hand in rune dust." : "; next layer in " + ticks(sphere.layerEnds - sphere.tick))));
        long now = Native950Dnd.now();
        Native950DndBigChinchompa chin = Native950DndBigChinchompa.live();
        if (chin != null) out.add(chin.active ? new Status("Big Chinchompa", "Ends in " + ticks(chin.endsAt - chin.tick), Native950DndBigChinchompa.CAVE_NAMES[chin.cave])
                : new Status("Big Chinchompa", "Starts in " + countdown(nextHalfPast(now)), "At half past each hour (UTC)."));
        Native950DndSupplyRun supply = Native950DndSupplyRun.live();
        if (supply != null) out.add(supply.active ? new Status("Goebie Supply Runs", "Ends in " + countdown((supply.runIndex * 720L + Native950DndSupplyRun.START_MINUTE + Native950DndSupplyRun.RUN_MINUTES) * 60_000L - now), "Kanatah, Mazcab; " + supply.left + " supplies left.")
                : new Status("Goebie Supply Runs", "Starts in " + countdown(Native950DndSupplyRun.untilNext(now)), "00:05 and 12:05 UTC in Kanatah, Mazcab."));
        Native950BossModule demon = Native950BossRegistry.module(Native950BDemonFlashMob.KEY);
        if (demon instanceof Native950BDemonFlashMob) out.add(((Native950BDemonFlashMob) demon).status());
        Native950DndGuthixianCache cache = Native950DndGuthixianCache.live();
        if (cache != null && p != null) {
            Native950DndGuthixianCache.Visit visit = cache.visit(p);
            out.add(new Status("Guthixian Cache", visit != null ? "Inside: " + visit.points + " points" : "Memories: " + Native950DndGuthixianCache.counter(p) + "/" + Native950DndGuthixianCache.TARGET,
                    "Entry is earned by offering memories, with level 35 Divination required."));
        }
        for (Native950Dnd.Period period : new Native950Dnd.Period[]{Native950Dnd.Period.DAILY, Native950Dnd.Period.WEEKLY, Native950Dnd.Period.MONTHLY})
            out.add(new Status(period == Native950Dnd.Period.DAILY ? "Daily reset" : period == Native950Dnd.Period.WEEKLY ? "Weekly reset" : "Monthly reset",
                    "In " + countdown(Native950Dnd.untilReset(period, now)), period == Native950Dnd.Period.DAILY ? "00:00 UTC every day." : period == Native950Dnd.Period.WEEKLY ? "Wednesday at 00:00 UTC." : "The first of each month at 00:00 UTC."));
        return out;
    }
    static long nextHalfPast(long now) {
        long next = Math.floorDiv(now, 3_600_000L) * 3_600_000L + 1_800_000L;
        if (next <= now) next += 3_600_000L;
        return next - now;
    }
    static Status tree(Native950DndEvilTree m, Player p) {
        Native950DndEvilTree.Tree t = m.tree;
        if (t == null) return upcoming("Evil Tree", m.nextSprout < 0 ? -1 : m.nextSprout - m.tick(), "Ask a spirit tree for a location hint.");
        String state;
        switch (t.stage) {
            case GROWING: state = "Growing " + (t.growthStage + 1) + "/5: " + ticks(Native950DndEvilTree.STAGE_TICKS - t.growth); break;
            case ALIVE: state = "Health: " + t.hp * 100 / Native950DndEvilTree.HP + "%" + (p == null ? "" : " | Reward: " + t.percent(p.getUsername()) + "%"); break;
            default: state = "Rewards: " + ticks(t.fallenAt + Native950DndEvilTree.FALLEN_TICKS - m.tick());
        }
        String detail = t.type.name + ", " + t.site.hint;
        if (p != null) {
            Native950DndEvilTree.Share share = t.shares.get(p.getUsername());
            detail += ". Your reward: " + t.percent(p.getUsername()) + "%" + (share != null && share.claimed ? " (claimed)" : "");
        }
        if (t.stage == Native950DndEvilTree.Stage.ALIVE) detail += ". Expires in " + ticks(t.grownAt + Native950DndEvilTree.MAX_ALIVE - m.tick());
        return new Status("Evil Tree", state, detail);
    }
    static Status selected(Player p, int struct) {
        if (struct < 0) return null;
        String name = GeneralRequirementMap.getMap(struct).getStringValue(1266);
        for (Status s : events(p)) if (s.name.equalsIgnoreCase(name) || ("Demon Flashmobs".equals(name) && "Demon Flash Mobs".equals(s.name))) return s;
        for (Native950DndTracker.Entry e : Native950DndTracker.ENTRIES) if (e.name.equalsIgnoreCase(name)) {
            return new Status(name, "Reset in " + countdown(Native950Dnd.untilReset(e.period, Native950Dnd.now())),
                    e.period.name().toLowerCase(java.util.Locale.ROOT) + " reset (UTC). See the activity tracker for progress and entry requirements.");
        }
        return null;
    }
    private Native950WorldEventStatus() { }
}
