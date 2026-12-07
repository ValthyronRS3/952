package com.rs.game.player.client;

import com.rs.game.WorldTile;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import java.io.IOException;
import java.io.InputStream;
import java.util.Properties;
import java.util.TreeSet;

/**
 * BOSSAUTH vorago: the Kings' attack effects and projectiles from the 950 Beasts ability guide (dagannoth-kings/fx.properties;
 * every id is a presentation.tsv row). The first pass played only the attack sequences.
 *
 * <ul>
 *   <li>Supreme (guide 30626): attack 29372 + effect spot 6358 on Supreme; spine projectile 6359 to each target, landing on the
 *       hit's tick.</li>
 *   <li>Prime (guide 30625): attack 29379 + effect spot 6355 on Prime; projectile 6356 landing on the hit's tick; impact 6357.</li>
 *   <li>Rex (guide 30624): attack 29367 only.</li>
 *   <li>Spinolyp (guide 30627): attack 2868.</li>
 * </ul>
 */
final class Native950BDagannothKingFx {
    static final Properties FX = new Properties();
    static {
        try (InputStream in = Native950BDagannothKingFx.class.getResourceAsStream(Native950BossDataTable.path(Native950BDagannothKings.KEY, "fx.properties"))) {
            if (in != null) FX.load(in);
        } catch (IOException e) { throw new IllegalStateException(e); }
        try { Native950BossDevCommand.register("dkfx", Native950BDagannothKingFx::command); } catch (IllegalStateException alreadyRegistered) { }
    }
    static int fx(String role) { return Integer.parseInt(FX.getProperty(role, "-1").trim()); }
    private Native950BDagannothKingFx() { }

    /** The attack's own effect spot on the King (Supreme 6358, Prime 6355; none for Rex). */
    static void attack(Native950BossFight f, int king) {
        int id = fx(king == 2881 ? "supremeLaunch" : king == 2882 ? "primeCast" : "rexEffect");
        if (id >= 0) f.graphic(id);
    }
    /** The projectile to one target, landing exactly {@code ticks} ticks from now (the hit's damage tick); Prime's impact then. */
    static void shot(Native950BossFight f, int king, Player target, int ticks) {
        if (target == null || king == 2883) return;
        int id = fx(king == 2881 ? "supremeProjectile" : "primeProjectile");
        NPC npc = f.npc(); int size = Math.max(1, npc.getSize());
        WorldTile from = new WorldTile(npc.getCoordFaceX(size), npc.getCoordFaceY(size), npc.getPlane());
        if (id >= 0) f.projectile(target, id, landing(from, new WorldTile(target), ticks, fx("projectileStartHeight"), fx("projectileEndHeight"), fx("launchDelay")));
        int impact = king == 2882 ? fx("primeImpact") : -1;
        if (impact >= 0) {
            final Native950BossBattle battle = f.battle();
            battle.after(Math.max(0, ticks), "Dagannoth Prime impact", b -> {
                if (target.isDead() || target.hasFinished() || battle.closed()) return;
                if (battle.roster().contains(target) || battle.participants().containsKey(target)) Native950BossPresentation.graphic(target, impact, battle);
                else Native950BossPresentation.tileGraphic(new WorldTile(target), impact);
            });
        }
    }
    /** The spinolyp's attack sequence (guide 30627). */
    static void spinolyp(Native950BossFight f) { int id = fx("spinolypAttack"); if (id >= 0) f.animate(id); }

    /**
     * Geometry that ends exactly {@code ticks} ticks after the tick it is sent, with the presentation's own duration formula
     * {@code launchDelay + distance*30/(speed/10)} on the same floored Euclidean distance (as Vorago's flights).
     */
    static Native950BossPresentation.Geometry landing(WorldTile from, WorldTile to, int ticks, int startHeight, int endHeight, int minDelay) {
        int dx = to.getX() - from.getX(), dy = to.getY() - from.getY(), distance = (int) Math.sqrt((double) dx * dx + (double) dy * dy);
        int total = Math.max(1, ticks) * 30;
        if (distance < 1) return new Native950BossPresentation.Geometry(startHeight, endHeight, total, 10);
        int wanted = Math.max(1, total - Math.max(0, minDelay));
        int perTile = Math.max(1, (distance * 30 + wanted - 1) / wanted);
        int flight = distance * 30 / perTile;
        return new Native950BossPresentation.Geometry(startHeight, endHeight, total - flight, perTile * 10);
    }

    // ------------------------------------------------------------------ live-check previews (;;nxt boss dkfx)
    static final String USAGE = "Usage: ;;nxt boss dkfx <role> | list";
    static String command(Player p, String[] args) {
        if (args == null || args.length == 0 || "list".equalsIgnoreCase(args[0].trim())) return "Dagannoth Kings fx roles: " + new TreeSet<>(FX.stringPropertyNames()) + ". " + USAGE;
        String role = args[0].trim(); int id = fx(role);
        if (id < 0 || role.endsWith("Height") || "launchDelay".equals(role)) return "Unknown or unbound role \"" + role + "\". " + USAGE;
        Native950BossBattle battle = Native950BossBattle.ofMember(p);
        if (battle == null) { Native950BossInstances.Session s = Native950BossInstances.of(p); battle = s != null && Native950BDagannothKings.KEY.equals(s.key()) ? s.battle() : null; }
        if (battle == null) return "Fight a Dagannoth King first (;;nxt boss dagannoth-kings tp).";
        for (NPC n : battle.npcs()) {
            Native950BossFight f = battle.fight(n); if (f == null) continue;
            boolean supreme = n.getId() == 2881, prime = n.getId() == 2882, spin = n.getId() == 2892 || n.getId() == 2894 || n.getId() == 2896;
            if (role.startsWith("supreme") && supreme || role.startsWith("prime") && prime) {
                if (role.endsWith("Projectile")) { shot(f, n.getId(), p, 2); return "Fired " + role + " = " + id + " at you (lands in 2 ticks)."; }
                if (role.endsWith("Impact")) { Native950BossPresentation.tileGraphic(new WorldTile(p), id); return "Played " + role + " = " + id + " on your tile."; }
                f.graphic(id); return "Played " + role + " = " + id + " on " + n.getName() + ".";
            }
            if (role.startsWith("spinolyp") && spin) { f.animate(id); return "Played " + role + " = " + id + " on a spinolyp."; }
        }
        return "No live NPC for role " + role + " in your encounter.";
    }
}
