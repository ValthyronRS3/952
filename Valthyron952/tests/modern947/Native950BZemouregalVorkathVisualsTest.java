package com.rs.game.player.client;

import org.junit.Test;

import java.util.Map;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

/** Zemouregal & Vorkath visuals (bosses10 visuals pass): the role table and the projectile timing, without the cache. */
public class Native950BZemouregalVorkathVisualsTest {
    @Test public void everyScriptedRoleResolvesToItsPinnedId() {
        Map<String, Integer> roles = Native950BZemouregalVorkathVisuals.roles();
        String[][] expected = {
            {"vorkath.auto", "35693", "SEQ"}, {"vorkath.icebreath", "35699", "SEQ"}, {"vorkath.dragonfire", "35696", "SEQ"}, {"vorkath.pools", "35698", "SEQ"},
            {"vorkath.turn", "35695", "SEQ"}, {"vorkath.takeoff", "35702", "SEQ"}, {"vorkath.barrage", "35700", "SEQ"}, {"vorkath.shotdown", "35701", "SEQ"},
            {"vorkath.flee", "35703", "SEQ"}, {"zemouregal.necromancy", "35655", "SEQ"}, {"zemouregal.soulsap", "35656", "SEQ"}, {"zemouregal.fod", "35657", "SEQ"},
            {"zemouregal.soulstrike", "35658", "SEQ"}, {"zemouregal.deathskulls", "35659", "SEQ"}, {"zemouregal.volley", "35660", "SEQ"},
            {"zemouregal.bloodsiphon", "35661", "SEQ"}, {"giant.attack", "35613", "SEQ"}, {"giant.block", "35618", "SEQ"}, {"giant.death", "35617", "SEQ"},
            {"skeleton.block", "35212", "SEQ"}, {"skeleton.death", "35211", "SEQ"}, {"zombie.block", "35254", "SEQ"}, {"zombie.death", "35251", "SEQ"},
            {"zemouregal.necromancy.cast", "8067", "SPOT"}, {"zemouregal.necromancy.impact", "7854", "SPOT"}, {"zemouregal.soulsap.cast", "8068", "SPOT"},
            {"zemouregal.soulsap.impact", "8046", "SPOT"}, {"zemouregal.soulstrike.cast", "8053", "SPOT"}, {"zemouregal.soulstrike.impact", "8054", "SPOT"},
            {"zemouregal.soulstrike.projectile", "8055", "PROJ"}, {"zemouregal.volley.projectile", "8062", "PROJ"}, {"zemouregal.volley.impact", "8061", "SPOT"},
            {"zemouregal.fod.impact", "7862", "SPOT"}, {"zemouregal.deathskulls.cast", "8080", "SPOT"}, {"zemouregal.deathskulls.projectile", "8081", "PROJ"},
            {"zemouregal.bloodsiphon.cast", "8082", "SPOT"}, {"zemouregal.bonespikes.burst", "8065", "SPOT"},
            {"vorkath.pool.purple.appear", "8093", "SPOT"}, {"vorkath.pool.purple.loop", "8094", "SPOT"}, {"vorkath.pool.purple.vanish", "8095", "SPOT"},
            {"vorkath.pool.green.appear", "8110", "SPOT"}, {"vorkath.pool.green.loop", "8111", "SPOT"}, {"vorkath.pool.green.vanish", "8112", "SPOT"},
            {"vorkath.icespikes.first.warning", "8096", "SPOT"}, {"vorkath.icespikes.first.burst", "8097", "SPOT"}, {"vorkath.icespikes.first.shards", "8098", "SPOT"},
            {"vorkath.icespikes.second.warning", "8103", "SPOT"}, {"vorkath.icespikes.second.burst", "8101", "SPOT"}, {"vorkath.icespikes.second.shards", "8102", "SPOT"}};
        for (String[] e : expected) {
            assertEquals(e[0], Integer.valueOf(e[1]), roles.get(e[0]));
            assertEquals(e[0], e[2], Native950BZemouregalVorkathVisuals.kind(e[0]));
        }
        assertEquals("every role is scripted or pinned here", expected.length, roles.size());
        assertEquals(-1, Native950BZemouregalVorkathVisuals.id("vorkath.unknown"));
    }

    @Test public void projectilesLandByTheirDamageTick() {
        for (int ticks = 1; ticks <= 3; ticks++)
            for (int dx = 0; dx <= 12; dx++)
                for (int dy = 0; dy <= 12; dy++) {
                    Native950BossPresentation.Geometry g = Native950BZemouregalVorkathVisuals.geometry(dx, dy, ticks);
                    int distance = (int) Math.sqrt((double) dx * dx + (double) dy * dy);
                    int end = g.launchDelay + distance * 30 / Math.max(1, g.speed / 10);   // Native950BossPresentation's flight
                    assertTrue("lands by tick " + ticks + " from " + dx + "," + dy + " (end " + end + ")", end <= ticks * 30);
                    assertTrue("valid geometry", g.speed >= 10 && g.startHeight >= 0 && g.startHeight <= 127 && g.endHeight >= 0 && g.endHeight <= 127);
                }
    }

    @Test public void impactsKeepTheAttacksRules() {
        Native950BossAttack strike = Native950BossAttacks.load(Native950BZemouregalVorkath.KEY).attack("Soul Strike");
        Native950BossAttack shown = Native950BZemouregalVorkathVisuals.withLanding(strike, landing -> { });
        assertEquals(strike.maxLifePoints(), shown.maxLifePoints());
        assertEquals(strike.type(), shown.type());
        assertEquals(strike.telegraphTicks(), shown.telegraphTicks());
        assertEquals(strike.prayer(), shown.prayer(), 0);
        assertEquals(strike.effects().size(), shown.effects().size());   // the 3 s stun and bind still land
        assertEquals(strike.onLand().size() + 1, shown.onLand().size());
    }
}
