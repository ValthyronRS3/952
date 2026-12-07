package com.rs.game.player.client;

import com.rs.game.Hit;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import java.util.*;

/**
 * SKILLS11P2 summoning: poison applied by Poisonous Blast and Swamp Plague ("The Stranger plant and Swamp titan scrolls now
 * poisons for up to 200 damage, up from 20" - update history of both scroll pages).
 * APPROX (wiki silent on the schedule): the engine's own creature-poison rhythm (game/com/rs/game/Poison: a hit every 30
 * ticks) starting at 200 life points and 20 less each hit, so 10 hits (200, 180 ... 20). A creature poisoned again keeps the
 * stronger poison. Only creatures the owner may fight are hit; the Necromancy pass's poison table is honoured.
 */
public final class Native950FamiliarPoison {
    private Native950FamiliarPoison() { }
    static final int INTERVAL_TICKS = 30, STEP_LP = 20;
    private static final Object KEY = new Object();
    static final class Victim { final NPC npc; int lp, countdown; Victim(NPC npc) { this.npc = npc; } }

    @SuppressWarnings("unchecked")
    static List<Victim> victims(Player p) {
        Object o = p.getTemporaryAttributtes().get(KEY);
        if (o instanceof List) return (List<Victim>) o;
        List<Victim> made = new ArrayList<>(); p.getTemporaryAttributtes().put(KEY, made); return made;
    }

    static void poison(Player p, NPC npc, int lp) {
        if (p == null || npc == null || npc.isDead() || !Native950Conjures.poisonSusceptible(npc.getId())) return;
        List<Victim> list = victims(p);
        Victim v = null;
        for (Victim existing : list) if (existing.npc == npc) v = existing;
        if (v == null) { v = new Victim(npc); list.add(v); }
        if (v.lp >= lp) return;
        v.lp = lp; v.countdown = INTERVAL_TICKS;
    }

    /** Remaining poison on {@code npc} in life points (0 when none) - for tests. */
    static int poisonOn(Player p, NPC npc) { for (Victim v : victims(p)) if (v.npc == npc) return v.lp; return 0; }

    static void tick(Player p) {
        Object o = p == null ? null : p.getTemporaryAttributtes().get(KEY);
        if (!(o instanceof List) || ((List<?>) o).isEmpty()) return;
        Native950MeleeCombat combat = p.getNative950Combat();
        for (Iterator<Victim> it = victims(p).iterator(); it.hasNext(); ) {
            Victim v = it.next();
            if (combat == null || v.npc.isDead() || v.npc.hasFinished() || v.lp <= 0) { it.remove(); continue; }
            if (--v.countdown > 0) continue;
            v.countdown = INTERVAL_TICKS;
            combat.abilityDotHit(p, v.npc, v.lp / 10, false, Hit.HitLook.POISON_DAMAGE, Native950CombatStyles.MAGIC);
            v.lp -= STEP_LP;
            if (v.lp <= 0) it.remove();
        }
    }

    static void reset(Player p) { if (p != null) p.getTemporaryAttributtes().remove(KEY); }
}
