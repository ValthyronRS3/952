package com.rs.game.player.client;

import static org.junit.Assert.*;

import org.junit.Test;

/** SKILLS11P2 hunter: table checks against the current RS3 wiki (no cache needed). */
public class Native950HunterSkills11P2Test {
    /** Template:Big Game Hunter dinosaurs: tier, Hunter, Slayer, Hunter XP, Slayer XP. */
    static final Object[][] BGH = {
            {"Arcane apoterrasaur", 1, 75, 55, 6000, 800}, {"Scimitops", 1, 75, 55, 6000, 800}, {"Bagrada rex", 1, 75, 55, 6000, 800},
            {"Spicati apoterrasaur", 2, 80, 60, 12000, 2050}, {"Asciatops", 2, 85, 65, 12000, 2050}, {"Corbicula rex", 2, 90, 70, 12000, 2050},
            {"Oculi apoterrasaur", 3, 94, 74, 21000, 3800}, {"Malletops", 3, 95, 75, 21000, 3800}, {"Pavosaurus rex", 3, 96, 76, 21000, 3800}};

    @Test public void bigGameHunterDinosaurTableIsTheWiki() {
        assertEquals(9, Native950HunterBigGame.dinos().size());
        for (Object[] w : BGH) {
            Native950HunterBigGame.Dino d = Native950HunterBigGame.dinos().get(w[0]);
            assertNotNull((String) w[0], d);
            assertEquals(w[0] + " tier", w[1], d.tier);
            assertEquals(w[0] + " hunter", w[2], d.hunter);
            assertEquals(w[0] + " slayer", w[3], d.slayer);
            assertEquals(((Integer) w[4]).doubleValue(), d.hunterXp, 0);
            assertEquals(((Integer) w[5]).doubleValue(), d.slayerXp, 0);
        }
        Native950HunterBigGame.Dino a = Native950HunterBigGame.dinos().get("Arcane apoterrasaur");
        assertEquals(383, a.bait);           // raw shark
        assertEquals(47948, a.meat);         // raw arcane apoterrasaur meat
        assertEquals(a.meat, Native950HunterBigGame.dinos().get("Asciatops").bait); // "Its meat is used to bait the asciatops"
        assertTrue(a.playable());
        assertEquals(8, a.spots.size());     // 2 trees, 2 vines, 3 rubble, 1 plate
    }

    @Test public void bigGameHunterRulesAreTheWiki() {
        assertEquals(90000, Native950HunterBigGame.LIFE_POINTS);
        assertArrayEquals(new int[]{30000, 15000, 7500}, Native950HunterBigGame.POISON_DAMAGE);
        assertEquals(10, Native950HunterBigGame.DETECT_TICKS);       // "6 seconds (10 game ticks)"
        assertEquals(250, Native950HunterBigGame.TRAP_XP);
        assertEquals(10, Native950HunterBigGame.BUILD_TICKS);         // scorpion 10 ticks
        assertEquals(10, Native950HunterBigGame.ARM_TICKS);
        assertEquals(15, Native950HunterBigGame.PLATE_TICKS);         // pressure plate 15 ticks
        assertEquals(4, Native950HunterBigGame.BAIT_TICKS);
        assertEquals(10, Native950HunterBigGame.FLETCH_XP);           // wooden spear 10 Fletching XP
    }

    @Test public void arcaneLootRowsAndSkinMultiplier() {
        Native950HunterBigGame.Dino a = Native950HunterBigGame.dinos().get("Arcane apoterrasaur");
        java.util.List<com.rs.game.item.Item> one = Native950HunterBigGame.roll(a, 1, b -> b == 101 || b == 100 || b == 20 || b == 65 || b == 150 ? b - 1 : 0);
        java.util.List<com.rs.game.item.Item> two = Native950HunterBigGame.roll(a, 2, b -> b == 101 || b == 100 || b == 20 || b == 65 || b == 150 ? b - 1 : 0);
        assertEquals(5, one.size());
        assertEquals(48024, one.get(0).getId());                    // damaged hide 9/10
        assertEquals(50, one.get(3).getAmount());                   // dinosaur scale 50-100
        assertEquals(100, two.get(3).getAmount());                  // second dinosaur of a double: double loot
        java.util.List<com.rs.game.item.Item> mattock = Native950HunterBigGame.roll(a, 1, b -> 0);
        boolean found = false; for (com.rs.game.item.Item i : mattock) if (i.getId() == 49566) found = true;
        assertTrue("dragon mattock 1/101 row", found);
    }

    @Test public void charmSpriteTableIsTheWiki() {
        assertArrayEquals(new int[]{12342, 12343, 12344}, Native950HunterCharmSprites.SPRITES);
        assertArrayEquals(new double[]{145.5, 222, 400}, Native950HunterCharmSprites.XP, 0);
        assertEquals(72, Native950HunterCharmSprites.LEVEL);
        assertEquals(2000, Native950HunterCharmSprites.PRICE);
        assertEquals(1000, Native950HunterCharmSprites.UPGRADE_AT);
        // stat_random(-143,107) and (-156,94) at 72 and 99 (wiki "Number of sprites"; skilling success function)
        assertEquals(38, Native950HunterChance.interpolate(-143, 107, 72));
        assertEquals(107, Native950HunterChance.interpolate(-143, 107, 99));
        assertEquals(25, Native950HunterChance.interpolate(-156, 94, 72));
        assertTrue(Native950HunterCharmSprites.validSaved(java.nio.ByteBuffer.allocate(13).put((byte) 1).array()));
        assertFalse(Native950HunterCharmSprites.validSaved(new byte[9]));
        assertTrue(Native950HunterBigGame.validSaved(java.nio.ByteBuffer.allocate(9).put((byte) 1).array()));
    }

    @Test public void provokedRowsUseTheCacheStores() {
        assertEquals(384, Native950HunterProvoked.rows().get(5104).maxHitLp);
        assertEquals(336, Native950HunterProvoked.rows().get(5105).maxHitLp);
        assertEquals(403, Native950HunterProvoked.rows().get(5103).maxHitLp);
        assertEquals(60, Native950HunterProvoked.rows().get(5103).combatLevel);
    }
}
