package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.AnimationDefinitions;
import com.rs.cache.loaders.RenderAnimDefinitions;
import com.rs.game.Entity;
import com.rs.game.WorldTile;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import java.util.*;

/**
 * av-araxxor (BOSS AV pass): the Araxxor / Araxxi presentation roles ({@code bosses/araxxor/fx.properties}), their
 * startup proof, the projectile geometry that lands on the damage tick, and the {@code ;;nxt boss araxxorfx} previews.
 * Every id is also a {@code presentation.tsv} row, so the battle-scoped facade admits it; this class only names roles.
 */
final class Native950BAraxxorVisuals {
    static final Properties FX = new Properties();
    static {
        try (java.io.InputStream in = Native950BAraxxorVisuals.class.getResourceAsStream(Native950BossDataTable.path(Native950BAraxxor.KEY, "fx.properties"))) {
            if (in != null) FX.load(in);
        } catch (java.io.IOException e) { throw new IllegalStateException(e); }
    }
    private Native950BAraxxorVisuals() { }

    static int fx(String role) { String v = FX.getProperty(role); return v == null ? -1 : Integer.parseInt(v.trim()); }

    /** Frame bases (legacy frames, cache index 48): Araxxor/Araxxi 4181, minions 4182, players 0. */
    static final int BOSS_BASE = 4181, MINION_BASE = 4182, PLAYER_BASE = 0;
    static final List<String> BOSS_SEQ = Arrays.asList("autoMelee", "autoRanged", "autoMagic", "cleave", "webShield", "cocoon", "eggBomb", "acidSpider",
            "summon", "carrier", "dropIn", "retreat", "devour", "chargeRight", "chargeLeft", "chargeDown", "chargeUp", "wallSmash",
            "araxxiMelee", "araxxiRanged", "araxxiMagic", "araxxiCleave");
    static final List<String> MINION_SEQ = Arrays.asList("minionSpawn", "minionSpawnAlt", "casterAttack", "acidExplode");
    static final List<String> PLAYER_SEQ = Arrays.asList("dodgeRight", "dodgeLeft", "dodgeDown", "dodgeUp", "rampJump");
    static final List<String> SELF_GFX = Arrays.asList("magicLaunch", "rangedLaunch", "cleaveGfx", "webGfx", "cocoonGfx", "eggGfx", "dropInGfx", "retreatGfx", "devourGfx", "healGfx");
    static final List<String> MINION_GFX = Arrays.asList("minionSpawnGfx", "minionSpawnAltGfx", "imbuedLaunch");
    static final List<String> PLAYER_GFX = Arrays.asList("magicImpact", "rangedImpact", "cocoonPlayerGfx", "reinforceImpact", "cocoonRelease", "sludgeWarn", "sludgeHit");
    static final List<String> TILE_GFX = Arrays.asList("eggImpact", "eggDrop", "eggHatch", "eggDestroyed", "acidOoze");
    static final List<String> PROJECTILES = Arrays.asList("magicProjectile", "rangedProjectile", "eggProjectile", "acidProjectile", "reinforceProjectile",
            "healProjectile", "sludgeProjectile", "imbuedProjectile", "spittingProjectile");
    static final List<String> HUD_ROWS = Arrays.asList("hudAraxxor", "hudAraxxi"), BARS = Arrays.asList("fuseBar");
    static final List<String> NUMBERS = Arrays.asList("projectileStartHeight", "projectileEndHeight", "ceilingStartHeight", "eggStartHeight", "eggFlightTicks", "chargeDialogueFallback");

    static String kind(String role) {
        if (BOSS_SEQ.contains(role) || MINION_SEQ.contains(role) || PLAYER_SEQ.contains(role)) return "SEQ";
        if (PROJECTILES.contains(role)) return "PROJ";
        if (SELF_GFX.contains(role) || MINION_GFX.contains(role) || PLAYER_GFX.contains(role) || TILE_GFX.contains(role)) return "SPOT";
        if (HUD_ROWS.contains(role)) return "HUD";
        if (BARS.contains(role)) return "BAR";
        return NUMBERS.contains(role) ? "NUMBER" : null;
    }

    /** The frame base of a legacy (frame-list) sequence: its first frame's file in cache index 48, bytes 1-2; -1 otherwise. */
    static int frameBase(int sequence) {
        byte[] raw = Cache.STORE.getIndexes()[20].getFile(sequence >>> 7, sequence & 127); if (raw == null) return -1;
        AnimationDefinitions d = AnimationDefinitions.decodeStrict947(sequence, raw, null);
        if (d.anIntArray2139 == null || d.anIntArray2139.length == 0) return -1;
        int frame = d.anIntArray2139[0];
        byte[] f = Cache.STORE.getIndexes()[48].getFile(frame >>> 16, frame & 0xffff);
        return f == null || f.length < 3 ? -1 : ((f[1] & 255) << 8) | (f[2] & 255);
    }
    static int standOf(int render) {
        RenderAnimDefinitions r = RenderAnimDefinitions.decodeStrict947(render, Cache.STORE.getIndexes()[2].getFile(32, render), null);
        return r.standAnimation;
    }

    /** Every bound role is a presentation.tsv row of its kind, and every sequence runs on its actor's own frame base. */
    static void verify() {
        int araxxor = frameBase(standOf(3195)), araxxi = frameBase(standOf(3198)), minion = frameBase(standOf(3196)), player = frameBase(808);
        if (araxxor != BOSS_BASE || araxxi != BOSS_BASE || minion != MINION_BASE || player != PLAYER_BASE)
            throw new IllegalStateException("Araxxor fx frame bases changed: " + araxxor + "/" + araxxi + "/" + minion + "/" + player);
        for (String role : FX.stringPropertyNames()) {
            String kind = kind(role);
            if (kind == null) throw new IllegalStateException("Araxxor fx role without a kind: " + role);
            int id = fx(role); if (id < 0 || "NUMBER".equals(kind)) continue;
            if (!Native950BossPresentation.allows(Native950BAraxxor.KEY, kind, id)) throw new IllegalStateException("Araxxor fx " + role + "=" + id + " is not a presentation.tsv " + kind + " row");
            int base = BOSS_SEQ.contains(role) ? BOSS_BASE : MINION_SEQ.contains(role) ? MINION_BASE : PLAYER_SEQ.contains(role) ? PLAYER_BASE : Integer.MIN_VALUE;
            if (base != Integer.MIN_VALUE && frameBase(id) != base) throw new IllegalStateException("Araxxor fx " + role + "=" + id + " is not on frame base " + base);
        }
        for (int form : new int[]{19457, 19462, 19463, 19464, 19465, 19466, 19467, 19458, 19459, 19460, 19468, 19469}) {
            Native950BossProfiles.Row row = Native950BossProfiles.row(Native950BAraxxor.KEY, form);
            int base = form >= 19458 && form <= 19460 || form >= 19468 ? MINION_BASE : BOSS_BASE;
            for (int seq : new int[]{row.attackAnim, row.blockAnim, row.deathAnim}) if (seq >= 0 && frameBase(seq) != base) throw new IllegalStateException("Araxxor profile sequence " + seq + " of " + form + " is not on frame base " + base);
        }
    }

    /** The tile the facade launches an NPC's projectile from (its face coordinate). */
    static WorldTile mouth(NPC npc) { int size = Math.max(1, npc.getSize()); return new WorldTile(npc.getCoordFaceX(size), npc.getCoordFaceY(size), npc.getPlane()); }

    /**
     * Projectile geometry that ends exactly {@code ticks} game ticks (30 client cycles each) after the packet, flying for
     * at most {@code flightCycles} of them: the facade's own duration is {@code delay + distance*30/(speed/10)} with the
     * floored Euclidean distance, so the speed is chosen first and the delay takes up the rest.
     */
    static Native950BossPresentation.Geometry landing(WorldTile from, WorldTile to, int ticks, int startHeight, int endHeight, int flightCycles) {
        int dx = to.getX() - from.getX(), dy = to.getY() - from.getY(), distance = (int) Math.sqrt((double) dx * dx + (double) dy * dy), total = Math.max(1, ticks) * 30;
        int start = Math.max(0, Math.min(127, startHeight)), end = Math.max(0, Math.min(127, endHeight));
        if (distance < 1) return new Native950BossPresentation.Geometry(start, end, total, 10);
        int wanted = Math.max(1, Math.min(total, flightCycles)), s = Math.max(1, (distance * 30 + wanted - 1) / wanted), flight = distance * 30 / s;
        return new Native950BossPresentation.Geometry(start, end, total - flight, s * 10);
    }

    // ------------------------------------------------------------------ ;;nxt boss araxxorfx <role>|list|seq <id>|spot <id>|dark|light|dodge|hide|bar ...
    static String command(Player p, String[] args) {
        if (args == null || args.length == 0 || "list".equalsIgnoreCase(args[0].trim()))
            return "Araxxor fx roles: " + new TreeSet<String>(FX.stringPropertyNames()) + ". Usage: ;;nxt boss araxxorfx <role> | seq <id> | spot <id> | dark | light | dodge | hide | bar burn|acid|wall|off | icons";
        Native950BossModule m = Native950BossRegistry.module(Native950BAraxxor.KEY);
        Native950BAraxxorEncounter e = m instanceof Native950BAraxxor ? ((Native950BAraxxor) m).encounter(p) : null;
        if (e == null || e.fight == null || e.npc == null || e.battle.closed()) return "Enter an Araxxor encounter first (;;nxt boss araxxor tp, then the webbed entrance) and wait for Araxxor.";
        String first = args[0].trim();
        try {
            switch (first.toLowerCase(Locale.ROOT)) {
                case "seq": { int id = Integer.parseInt(args[1].trim()); if (!Native950BossPresentation.allows(Native950BAraxxor.KEY, "SEQ", id)) return "Sequence " + id + " is not an Araxxor presentation.tsv row."; e.fight.animate(id); return "Played sequence " + id + " on Araxxor."; }
                case "spot": { int id = Integer.parseInt(args[1].trim()); if (!Native950BossPresentation.allows(Native950BAraxxor.KEY, "SPOT", id)) return "Spot animation " + id + " is not an Araxxor presentation.tsv row."; e.fight.graphic(id); return "Played spot animation " + id + " on Araxxor."; }
                case "dark": Native950BAraxxorHud.open(p); Native950BAraxxorHud.darkness(p, true); return "Darkness on (varc 4280 = 1).";
                case "light": Native950BAraxxorHud.darkness(p, false); return "Darkness off (varc 4280 = 0).";
                case "dodge": Native950BAraxxorHud.open(p); Native950BAraxxorHud.dodge(p, true); return "Dodge arrows shown (script 10098(0)); click one or press an arrow key.";
                case "hide": Native950BAraxxorHud.dodge(p, false); Native950BAraxxorHud.bar(p, 0, false); return "Dodge arrows and path bar hidden.";
                case "bar": {
                    Native950BAraxxorHud.open(p); String mode = args.length > 1 ? args[1].trim().toLowerCase(Locale.ROOT) : "burn";
                    if ("off".equals(mode)) { Native950BAraxxorHud.bar(p, 0, false); return "Path bar hidden."; }
                    if ("acid".equals(mode)) { Native950BAraxxorHud.varc(p, Native950BAraxxorHud.ACID_VARC, 50); Native950BAraxxorHud.bar(p, Native950BAraxxorHud.BAR_ACID, true); return "Acidity bar at 50% (varc 4274)."; }
                    if ("wall".equals(mode)) { Native950BAraxxorHud.varc(p, Native950BAraxxorHud.WALL_VARC, 50); Native950BAraxxorHud.bar(p, Native950BAraxxorHud.BAR_WALL, true); return "Wall health bar at 50% (varc 4275)."; }
                    Native950BAraxxorHud.bar(p, 60, true); return "Burn countdown bar (60 seconds).";
                }
                case "icons": Native950BAraxxorHud.open(p); Native950BAraxxorHud.varc(p, Native950BAraxxorHud.SPIDERS_VARC, 5); Native950BAraxxorHud.varc(p, Native950BAraxxorHud.POOL_VARC, 75); Native950BAraxxorHud.varc(p, Native950BAraxxorHud.ROOF_VARC, 4000);
                    for (int c : new int[]{Native950BAraxxorHud.SPIDERS_ICON, Native950BAraxxorHud.POOL_ICON, Native950BAraxxorHud.ROOF_ICON}) Native950BAraxxorHud.icon(p, c, true);
                    return "Buff row icons shown (hover them for the 10109 tooltips).";
                default: return e.preview(p, first);
            }
        } catch (NumberFormatException | ArrayIndexOutOfBoundsException bad) { return "Usage: ;;nxt boss araxxorfx seq <id> | spot <id>"; }
    }
}
