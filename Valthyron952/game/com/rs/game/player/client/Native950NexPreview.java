package com.rs.game.player.client;

import com.rs.game.WorldTile;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

/**
 * BOSSAUTH zaros: live previews for the user's client check, {@code ;;nxt boss nexfx|aodfx|kreefx <role|list>}. Each role
 * replays one attack's presentation (boss sequence, boss spot, projectile to the caller, impact spot, voice) on the boss of
 * the battle the caller stands in, through the same allow-listed facade the fight uses. Nothing here deals damage.
 */
final class Native950NexPreview {
    private Native950NexPreview() { }
    /** role -> {sequence, boss spot, projectile, impact spot on the caller, voice}; -1 = none. */
    static final Map<String, int[]> NEX = new LinkedHashMap<String, int[]>(), AOD = new LinkedHashMap<String, int[]>(), KREE = new LinkedHashMap<String, int[]>();
    static {
        NEX.put("intro", new int[]{17412, 3353, -1, -1, 3295}); NEX.put("call", new int[]{17413, -1, 2244, -1, 3325});
        NEX.put("smoke", new int[]{17413, 1214, 3371, 3373, -1}); NEX.put("shadow", new int[]{17413, -1, 380, -1, -1});
        NEX.put("blood", new int[]{17414, 3375, 374, 376, -1}); NEX.put("ice", new int[]{17414, 3375, 362, 369, -1});
        NEX.put("virus", new int[]{17414, 3375, -1, -1, 3296}); NEX.put("noescape", new int[]{17411, 1216, -1, -1, 3294});
        NEX.put("darkness", new int[]{17412, 3353, -1, -1, 3322}); NEX.put("trap", new int[]{17407, 3362, -1, 383, 3314});
        NEX.put("siphon", new int[]{17409, 3370, -1, -1, 3317}); NEX.put("sacrifice", new int[]{17414, 3375, -1, -1, 3293});
        NEX.put("prison", new int[]{17414, 3375, 362, -1, 3308}); NEX.put("contain", new int[]{17407, 3362, -1, -1, 3316});
        NEX.put("zaros", new int[]{17410, 3376, -1, -1, 3312}); NEX.put("soulsplit", new int[]{-1, -1, 2263, 2264, -1});
        NEX.put("melee", new int[]{17453, -1, -1, -1, -1}); NEX.put("wrath", new int[]{17415, 2259, 2261, -1, 3323});
        AOD.put("arrival", new int[]{30122, -1, -1, -1, 21925}); AOD.put("lockdown", new int[]{30129, -1, -1, -1, 21946});
        AOD.put("landing", new int[]{30130, -1, -1, -1, -1}); AOD.put("siphon", new int[]{30134, -1, -1, 6532, 21949});
        AOD.put("orbs", new int[]{30140, -1, -1, 6533, 21944}); AOD.put("smokeblades", new int[]{30135, -1, -1, 6535, 21940});
        AOD.put("magic", new int[]{17413, -1, 3371, -1, -1}); AOD.put("melee", new int[]{17453, -1, -1, -1, -1});
        AOD.put("virus", new int[]{17414, 3375, -1, -1, -1}); AOD.put("icicle", new int[]{-1, -1, -1, 6536, 21937});
        AOD.put("death", new int[]{30137, 6530, -1, -1, -1});
        KREE.put("melee", new int[]{17396, -1, -1, -1, -1}); KREE.put("ranged", new int[]{17397, -1, 1197, -1, -1});
        KREE.put("magic", new int[]{17397, -1, 1198, 1196, -1}); KREE.put("death", new int[]{17398, 3350, -1, -1, -1});
        KREE.put("align", new int[]{15531, -1, -1, -1, -1});
    }
    private static boolean installed;
    static synchronized void install() {
        if (installed) return; installed = true;
        register("nexfx", "nex", NEX, new int[]{13447, 13448, 13449, 13450, 15776, 18880});
        register("aodfx", "nex-angel-of-death", AOD, new int[]{24004});
        register("kreefx", "kree-arra", KREE, new int[]{6222, 17095});
    }
    private static void register(String sub, String key, Map<String, int[]> roles, int[] bosses) {
        try { Native950BossDevCommand.register(sub, (p, args) -> preview(p, sub, key, roles, bosses, args)); } catch (IllegalStateException already) { }
    }
    static String preview(Player p, String sub, String key, Map<String, int[]> roles, int[] bosses, String[] args) {
        if (args == null || args.length == 0 || "list".equalsIgnoreCase(args[0].trim()))
            return key + " fx roles: " + roles.keySet() + ". Usage: ;;nxt boss " + sub + " <role> | voice <id>";
        Native950BossBattle b = Native950BossBattle.ofMember(p);
        NPC boss = null;
        if (b != null && b.owner() != null && key.equals(b.owner().key())) for (NPC n : b.npcs()) for (int id : bosses) if (n.getId() == id && !n.isDead()) boss = n;
        if (boss == null) return "Stand in a " + key + " fight with the boss present first (;;nxt boss " + key + " tp).";
        Native950BossFight f = b.fight(boss);
        String role = args[0].trim().toLowerCase(Locale.ROOT);
        if ("voice".equals(role) && args.length > 1) {
            try { int id = Integer.parseInt(args[1].trim()); return Native950BossPresentation.voice(p, id) ? "voice " + id : "voice " + id + " is not a SOUND row of " + key; }
            catch (NumberFormatException e) { return "The voice id must be an integer."; }
        }
        int[] fx = roles.get(role);
        if (fx == null) return "Unknown role \"" + role + "\". Roles: " + roles.keySet();
        if (fx[0] >= 0) Native950BossPresentation.animate(boss, fx[0], b);
        if (fx[1] >= 0) Native950BossPresentation.graphic(boss, fx[1], b);
        if (fx[2] >= 0) Native950BossPresentation.projectile(boss, p, fx[2], Native950BossPresentation.Geometry.DEFAULT);
        if (fx[3] >= 0) { if (f != null) f.graphic(p, fx[3]); else Native950BossPresentation.tileGraphic(new WorldTile(p), fx[3]); }
        if (fx[4] >= 0) Native950BossPresentation.voice(p, fx[4]);
        return key + " " + role + ": seq " + fx[0] + ", spot " + fx[1] + ", projectile " + fx[2] + ", impact " + fx[3] + ", voice " + fx[4] + " (refusals so far: " + Native950BossPresentation.refusalReasons(b) + ")";
    }
}
