package com.rs.game.player.client;

import com.rs.game.WorldTile;
import java.util.*;
import org.junit.Test;
import static org.junit.Assert.*;

/** BOSSAV av-gwd2: the four Heart generals' visuals.tsv role tables against presentation.tsv and profiles.tsv (no cache). */
public class Native950BHeartVisualsTest {
    static final String[] KEYS = {"vindicta-gorvek", "helwyr", "twin-furies", "gregorovic"};

    static Set<String> presentation(String key) {
        Set<String> rows = new HashSet<String>();
        for (Map<String, String> r : Native950BossDataTable.load(key, "presentation.tsv")) rows.add(r.get("kind") + ":" + r.get("id"));
        return rows;
    }

    @Test public void everyRoleIsAPinnedPresentationRowOfItsKind() {
        for (String key : KEYS) {
            Set<String> rows = presentation(key);
            for (Native950BHeartVisuals.Role r : Native950BHeartVisuals.roles(key).values()) {
                assertTrue(key + " " + r.name + " " + r.presentationKind() + ":" + r.id, rows.contains(r.presentationKind() + ":" + r.id));
                if ("LOCSEQ".equals(r.kind)) assertTrue(key + " " + r.name + " loc " + r.actor, rows.contains("LOC:" + r.actor));
                assertFalse(key + " " + r.name + " evidence", r.evidence.isEmpty());
            }
        }
    }

    @Test public void unboundRolesAreCandidatesOnlyAndPlayNothing() {
        int unbound = 0;
        for (String key : KEYS)
            for (Native950BHeartVisuals.Role r : Native950BHeartVisuals.roles(key).values()) {
                assertEquals(key + " " + r.name, r.name.startsWith("cand."), !r.wired());
                if (!r.wired()) { unbound++; assertEquals(key + " " + r.name + " plays nothing", -1, Native950BHeartVisuals.id(key, r.name)); }
            }
        assertEquals("candidates listed for live checks (V&G 3, Helwyr 1, Furies 3, Gregorovic 3)", 10, unbound);
    }

    /** The 950 boss-guide structs (Beasts p4831 -> enums 10932-10935 -> p4835/p4836), the boss bar and the buff structs, and nothing else, are CACHE-PROVEN. */
    @Test public void cacheProvenRolesAreExactlyTheBossGuideIds() {
        Map<String, Integer> guide = new LinkedHashMap<String, Integer>();
        guide.put("vindicta-gorvek/v.call", 28260); guide.put("vindicta-gorvek/m.breath", 28277); guide.put("vindicta-gorvek/m.breathGfx", 6115);
        guide.put("helwyr/h.rake", 28214); guide.put("helwyr/h.rakeGfx", 6126); guide.put("helwyr/h.thrash", 28215);
        guide.put("helwyr/h.howl", 28213); guide.put("helwyr/h.howlGfx", 6127);
        guide.put("twin-furies/a.surge", 28504); guide.put("twin-furies/a.surgeGfx", 6146); guide.put("twin-furies/n.rain", 28518);
        guide.put("twin-furies/n.stalactite", 6145); guide.put("twin-furies/a.burn", 28508); guide.put("twin-furies/a.burnGfx", 6141);
        guide.put("twin-furies/a.explode", 28513); guide.put("twin-furies/burn.explosion", 6143);
        guide.put("gregorovic/g.melee", 28226); guide.put("gregorovic/g.shadowClones", 28234); guide.put("gregorovic/g.shadowRise", 6131);
        // the retail boss bar structs (8849 name, 8850 base life points, 8866 = the Beasts struct) and the buff structs the wiki names
        guide.put("vindicta-gorvek/hud.normal", 45405); guide.put("vindicta-gorvek/hud.hard", 45408);
        guide.put("helwyr/hud.normal", 45404); guide.put("helwyr/hud.hard", 45407); guide.put("helwyr/buff.bleeding", 33291); guide.put("helwyr/buff.prayersOff", 37423);
        guide.put("twin-furies/hud.normal", 45403); guide.put("twin-furies/hud.hard", 45406); guide.put("twin-furies/buff.prayersOff", 37423);
        guide.put("gregorovic/hud", 33225);
        Map<String, Integer> proven = new LinkedHashMap<String, Integer>();
        for (String key : KEYS)
            for (Native950BHeartVisuals.Role r : Native950BHeartVisuals.roles(key).values())
                if (Native950BHeartVisuals.CACHE_PROVEN.equals(r.grade)) proven.put(key + "/" + r.name, r.id);
        assertEquals(guide, proven);
    }

    @Test public void profileSequencesAgreeWithTheRoles() {
        check("helwyr", 22438, "h.claw", "h.block", "h.death");
        check("helwyr", 28182, "h.claw", "h.block", "h.death");
        check("helwyr", 22439, "a.bite", "a.block", "a.death");
        check("helwyr", 28183, "a.bite", "a.block", "a.death");
        check("vindicta-gorvek", 22459, "v.melee", "v.block", "m.death");
        check("vindicta-gorvek", 22460, "m.melee", "m.block", "m.death");
        check("vindicta-gorvek", 22462, "m.melee", "m.block", "m.death");
        check("vindicta-gorvek", 22463, "g.melee", "m.block", "m.death");
        check("twin-furies", 22453, "a.melee", "a.block", "a.death");
        check("twin-furies", 28185, "a.melee", "a.block", "a.death");
        check("twin-furies", 22454, "n.ranged", "n.block", "n.death");
        check("twin-furies", 28186, "n.ranged", "n.block", "n.death");
        check("gregorovic", 22442, "g.melee", "g.block", "g.death");
        check("gregorovic", 28184, "g.melee", "g.block", "g.death");
        check("gregorovic", 22444, "s.attack", "s.block", "s.death");
    }
    private static void check(String key, int npc, String attack, String block, String death) {
        Native950BossProfiles.Row row = Native950BossProfiles.row(key, npc);
        assertEquals(key + " " + npc + " attackAnim", Native950BHeartVisuals.id(key, attack), row.attackAnim);
        assertEquals(key + " " + npc + " blockAnim", Native950BHeartVisuals.id(key, block), row.blockAnim);
        assertEquals(key + " " + npc + " deathAnim", Native950BHeartVisuals.id(key, death), row.deathAnim);
    }

    @Test public void theFuriesNeverBorrowTheOtherSistersSequences() {
        // render 3690 (Avaryss) archives 28807-28812 hold 28244-28249; render 3689 (Nymora) 28813-28820 hold 28237-28243
        assertEquals(28247, Native950BossProfiles.row("twin-furies", 22453).blockAnim);
        assertEquals(28249, Native950BossProfiles.row("twin-furies", 22453).deathAnim);
        assertEquals(28241, Native950BossProfiles.row("twin-furies", 22454).blockAnim);
        assertEquals(28243, Native950BossProfiles.row("twin-furies", 22454).deathAnim);
    }

    @Test public void landingGeometryEndsExactlyOnTheRequestedTick() {
        WorldTile from = new WorldTile(3100, 7070, 1);
        for (int d = 0; d <= 20; d++) for (int ticks = 1; ticks <= 4; ticks++) {
            WorldTile to = new WorldTile(3100 + d, 7070 + d / 2, 1);
            Native950BossPresentation.Geometry g = Native950BHeartVisuals.landing(from, to, ticks, 40, 0);
            int dx = to.getX() - from.getX(), dy = to.getY() - from.getY(), distance = (int) Math.sqrt((double) dx * dx + (double) dy * dy);
            int end = g.launchDelay + distance * 30 / Math.max(1, g.speed / 10);
            assertEquals("distance " + distance + " ticks " + ticks, ticks * 30, distance < 1 ? g.launchDelay : end);
        }
    }

    @Test public void timedHitsLandOnTheTickTheyEnd() {
        WorldTile from = new WorldTile(3100, 7070, 1);
        for (int d = 0; d <= 25; d++) {
            WorldTile to = new WorldTile(3100 + d, 7070, 1);
            Native950BossPresentation.Geometry g = Native950BHeartVisuals.timed(from, to);
            int end = g.launchDelay + d * 30 / Math.max(1, g.speed / 10);
            assertEquals("distance " + d + " ends on a tick boundary", 0, end % 30);
            assertTrue("distance " + d + " leaves after the sequence starts", g.launchDelay >= 0);
            assertEquals("distance " + d + " projectileHit's damage tick is the landing cycle", end / 30, (end + 29) / 30);
        }
    }

    @Test public void aTeleportedBossReappearsTwoTicksLater() {
        assertEquals(2, Native950BHeartVisuals.REAPPEAR);
    }
}
