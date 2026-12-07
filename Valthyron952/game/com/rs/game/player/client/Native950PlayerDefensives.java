package com.rs.game.player.client;

import com.rs.game.player.Player;
import com.rs.game.npc.NPC;

/** Damage seam installed by the native Defence ability owner at session attachment.
 * Attack interactions override normal defensive behaviour; source identity and prayer-only LP
 * are retained so Resonance and Reflect can use the correct damage basis. */
interface Native950PlayerDefensives {
    enum Interaction { RESONANCE_HEAL, RESONANCE_BLOCK, RESONANCE_NONE, BARRICADE, DEVOTION, REFLECT, DEBILITATE, FREEDOM_BREAKS }

    /** The LP left of a boss hit after the player's defensive abilities (step 8); {@code lp} is already a double LP. */
    double incoming(Player p, Native950BossAttack a, double lp);

    /** Source identity and the pre-Defence prayer-reduced LP are preserved for Reflect/Resonance. */
    default double incoming(Player p,NPC source,Native950BossAttack a,double lp,double prayerOnlyLp){return incoming(p,a,lp);}

    /** Neutral fallback used before session attachment and by isolated tests. */
    Native950PlayerDefensives IDENTITY = new Identity();

    /** The installed SPI ({@link #IDENTITY} until native session attachment). */
    static Native950PlayerDefensives active() { return Holder.active; }

    /** Installs an implementation (the defensive-abilities pre-step, or a test); {@code null} restores {@link #IDENTITY}. */
    static void install(Native950PlayerDefensives implementation) { Holder.active = implementation == null ? IDENTITY : implementation; }

    /** The identity implementation. */
    final class Identity implements Native950PlayerDefensives {
        private Identity() { }
        @Override public double incoming(Player p, Native950BossAttack a, double lp) { return lp; }
        @Override public String toString() { return "Native950PlayerDefensives.IDENTITY"; }
    }

    /** Holder of the installed SPI (an interface cannot hold a mutable field). */
    final class Holder {
        private Holder() { }
        static volatile Native950PlayerDefensives active = IDENTITY;
    }
}
